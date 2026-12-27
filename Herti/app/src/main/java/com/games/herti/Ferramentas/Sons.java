package com.games.herti.Ferramentas;

import android.content.Context;
import android.content.res.AssetFileDescriptor;
import android.media.AudioAttributes;
import android.media.AudioFocusRequest;
import android.media.AudioManager;
import android.media.MediaPlayer;
import android.media.SoundPool;
import android.os.Build;
import android.os.Handler;
import android.os.Looper;
import android.os.SystemClock;
import android.util.Log;

import com.games.herti.R;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Gerenciador de áudio do jogo: músicas de fundo e efeitos tocando ao mesmo tempo.
 *
 * <h3>Canais</h3>
 * Cada som pertence a um {@link Canal} com volume próprio (multiplicado pelo volume geral):
 * <ul>
 *   <li>{@link Canal#MUSICA}: loops de fundo (MediaPlayer, um por vez, com crossfade).</li>
 *   <li>{@link Canal#EFEITO}: sons da partida (cartas, dano, magias).</li>
 *   <li>{@link Canal#INTERFACE}: cliques, moedas, loja.</li>
 *   <li>{@link Canal#DESTAQUE}: vitória, derrota e transições — abaixam a música enquanto tocam.</li>
 * </ul>
 *
 * <h3>Mixagem dos efeitos (SoundPool)</h3>
 * Cada efeito tem uma {@link Regra}: prioridade, máximo de cópias simultâneas e intervalo mínimo
 * entre disparos. Isso evita "parede de som" quando vários danos acontecem no mesmo frame: o
 * mesmo som repetido em poucos ms é ignorado, cópias extras derrubam a mais antiga e cada cópia
 * a mais entra um pouco mais baixa. Se o limite total de vozes estoura, a de menor prioridade
 * (e mais antiga) é cortada.
 *
 * <h3>Música</h3>
 * O volume real é acompanhado, então fades partem sempre do nível atual (sem saltos). Pedir a
 * mesma música enquanto ela some reverte o fade; trocar de música faz crossfade. Sons de
 * destaque "abaixam" (ducking) a música e ela volta sozinha. {@link #tocarFimDePartida} corta os
 * efeitos em andamento, tira a música rápido e toca o resultado na hora.
 *
 * Todos os sons são próprios (gerados por ferramentas_audio/sintetizar_sons.py) e ficam em res/raw
 * com prefixo "som_" (efeitos) e "musica_" (loops). Respeita {@link ConfiguracoesUsuario#desativarSom}.
 */
public final class Sons {
    private static final String TAG = "Sons";

    public enum Canal { MUSICA, EFEITO, INTERFACE, DESTAQUE }

    // ---------------------------------------------------------------- volumes

    private static float volumeGeral = 1f;
    private static final Map<Canal, Float> VOLUME_CANAL = new HashMap<>();

    static {
        VOLUME_CANAL.put(Canal.MUSICA, 1f);
        VOLUME_CANAL.put(Canal.EFEITO, 0.85f);
        VOLUME_CANAL.put(Canal.INTERFACE, 0.75f);
        VOLUME_CANAL.put(Canal.DESTAQUE, 0.9f);
    }

    /** Menu: ambiente quase imperceptível; partida: combate suave. */
    private static final float VOLUME_MUSICA_MENU = 0.16f;
    private static final float VOLUME_MUSICA_PARTIDA = 0.26f;
    /** Nível da música (fração) enquanto um som de destaque toca. */
    private static final float NIVEL_DUCKING = 0.35f;

    private static final long FADE_ENTRADA_MS = 900L;
    private static final long FADE_PAUSA_MS = 450L;
    private static final long FADE_CROSSFADE_MS = 500L;
    private static final long FADE_FIM_PARTIDA_MS = 220L;
    private static final long FADE_DUCKING_MS = 160L;

    /** Limite total de vozes simultâneas de efeito. */
    private static final int MAX_VOZES = 12;
    /** Pedido feito antes do som terminar de carregar: ainda toca se carregar dentro deste prazo. */
    private static final long PRAZO_PENDENTE_MS = 350L;

    // ---------------------------------------------------------------- recursos

    public static final int CARTA_JOGAR = R.raw.som_carta_jogar;
    public static final int CARTA_COMPRAR = R.raw.som_carta_comprar;
    public static final int DANO = R.raw.som_dano;
    public static final int CURA = R.raw.som_cura;
    public static final int ATAQUE = R.raw.som_ataque;
    public static final int DESTRUIR = R.raw.som_destruir;
    public static final int TURNO = R.raw.som_turno;
    public static final int VITORIA = R.raw.som_vitoria;
    public static final int DERROTA = R.raw.som_derrota;
    public static final int CLIQUE = R.raw.som_clique;
    public static final int MOEDA = R.raw.som_moeda;
    public static final int BOLA_FOGO_EXPLOSAO = R.raw.som_carta_bola_fogo_explosao;
    public static final int TRANSICAO_BARALHO = R.raw.som_transicao_baralho;
    public static final int TRANSICAO_PORTAS = R.raw.som_transicao_portas;
    /** Brilho mágico das partículas da espiral na entrada da partida (sintetizado por código). */
    public static final int TRANSICAO_PARTICULAS = R.raw.som_transicao_particulas;
    /** Segurar a carta e abrir o detalhe (sintetizado por código). */
    public static final int CARTA_DETALHE = R.raw.som_carta_detalhe;
    public static final int MAGIA_BOT = R.raw.som_magia_bot;

    public static final int MUSICA_MENU = R.raw.musica_menu;
    /** Música do menu (ambiente no clima da do AstroBlitz). Mude para false para o menu ficar só com efeitos. */
    public static final boolean MUSICA_MENU_ATIVA = true;
    public static final int MUSICA_PARTIDA = R.raw.musica_partida;
    /** Alternativa "Taverna" (folk de combate, bem baixinha), escolhida nas configurações. */
    public static final int MUSICA_PARTIDA_TAVERNA = R.raw.musica_partida_taverna;
    public static final String MUSICA_PARTIDA_OPCAO_CLASSICA = "classica";
    public static final String MUSICA_PARTIDA_OPCAO_TAVERNA = "taverna";

    /** Opção salva da música da partida ("classica" se nunca foi escolhida). */
    public static String opcaoMusicaPartida(Context context) {
        return SharedPrefUtil.loadString(context.getApplicationContext(),
                SharedPrefUtil.PREF_MUSICA_PARTIDA, MUSICA_PARTIDA_OPCAO_CLASSICA);
    }

    /** Recurso da música da partida conforme a escolha nas configurações. */
    public static int musicaPartida(Context context) {
        return MUSICA_PARTIDA_OPCAO_TAVERNA.equals(opcaoMusicaPartida(context))
                ? MUSICA_PARTIDA_TAVERNA : MUSICA_PARTIDA;
    }

    /** Efeito de cada carta com habilidade (nome da carta -> som). */
    private static final Map<String, Integer> SOM_POR_CARTA = new HashMap<>();

    static {
        SOM_POR_CARTA.put("carta_bola_fogo", R.raw.som_carta_bola_fogo);
        SOM_POR_CARTA.put("kit", R.raw.som_carta_machado);
        SOM_POR_CARTA.put("lufor_a", R.raw.som_carta_fantasma);
        SOM_POR_CARTA.put("livro", R.raw.som_carta_mana);
        SOM_POR_CARTA.put("carta_gume_do_trovao", R.raw.som_carta_souzar_b);
        SOM_POR_CARTA.put("carta_lua", R.raw.som_carta_fantasma);
        SOM_POR_CARTA.put("carta_solar", R.raw.som_carta_baunica_a);
        SOM_POR_CARTA.put("carta_luz", R.raw.som_carta_souzar_b);
        SOM_POR_CARTA.put("toxico", R.raw.som_carta_sedenta);
        SOM_POR_CARTA.put("carta_sedenta", R.raw.som_carta_sedenta);
        SOM_POR_CARTA.put("baunica_a", R.raw.som_carta_baunica_a);
        SOM_POR_CARTA.put("carta_baunica_b", R.raw.som_carta_baunica_b);
        SOM_POR_CARTA.put("belia_a", R.raw.som_carta_belia_a);
        SOM_POR_CARTA.put("belia_b", R.raw.som_carta_belia_b);
        SOM_POR_CARTA.put("dalcur_a", R.raw.som_carta_dalcur_a);
        SOM_POR_CARTA.put("dalcur_b", R.raw.som_carta_dalcur_b);
        SOM_POR_CARTA.put("carta_souzar_a", R.raw.som_carta_souzar_a);
        SOM_POR_CARTA.put("carta_cetro_vampirico", R.raw.som_carta_veigar_a);
        SOM_POR_CARTA.put("souzar_b", R.raw.som_carta_souzar_b);
        SOM_POR_CARTA.put("carta_machado", R.raw.som_carta_machado);
        SOM_POR_CARTA.put("carta_clava", R.raw.som_carta_clava);
        SOM_POR_CARTA.put("carta_fantasma", R.raw.som_carta_fantasma);
        SOM_POR_CARTA.put("carta_mana", R.raw.som_carta_mana);
        SOM_POR_CARTA.put("sentinela", R.raw.som_carta_mana);
        SOM_POR_CARTA.put("carta_pocao", R.raw.som_carta_pocao);
        SOM_POR_CARTA.put("injecao", R.raw.som_carta_injecao);
        SOM_POR_CARTA.put("veigar_a", R.raw.som_carta_veigar_a);
        SOM_POR_CARTA.put("veigar_b", R.raw.som_carta_veigar_b);
    }

    // ---------------------------------------------------------------- regras de mixagem

    /** Como um efeito se comporta quando toca junto com outros. */
    private static final class Regra {
        final Canal canal;
        final int prioridade;      // maior = mais importante (não é cortado primeiro)
        final int maxCopias;       // cópias simultâneas do mesmo som
        final long intervaloMinMs; // disparos mais próximos que isso são ignorados
        final float volume;        // ganho próprio do som

        Regra(Canal canal, int prioridade, int maxCopias, long intervaloMinMs, float volume) {
            this.canal = canal;
            this.prioridade = prioridade;
            this.maxCopias = maxCopias;
            this.intervaloMinMs = intervaloMinMs;
            this.volume = volume;
        }
    }

    private static final Regra REGRA_CARTA = new Regra(Canal.EFEITO, 3, 2, 60, 1f);
    private static final Map<Integer, Regra> REGRAS = new HashMap<>();

    static {
        REGRAS.put(CLIQUE, new Regra(Canal.INTERFACE, 1, 2, 40, 1f));
        REGRAS.put(CARTA_DETALHE, new Regra(Canal.INTERFACE, 2, 1, 250, 0.85f));
        REGRAS.put(MOEDA, new Regra(Canal.INTERFACE, 2, 3, 45, 1f));
        REGRAS.put(CARTA_JOGAR, new Regra(Canal.EFEITO, 2, 2, 50, 1f));
        REGRAS.put(CARTA_COMPRAR, new Regra(Canal.EFEITO, 1, 3, 35, 0.9f));
        REGRAS.put(DANO, new Regra(Canal.EFEITO, 2, 3, 45, 0.9f));
        REGRAS.put(CURA, new Regra(Canal.EFEITO, 2, 2, 60, 1f));
        REGRAS.put(ATAQUE, new Regra(Canal.EFEITO, 2, 3, 45, 1f));
        REGRAS.put(DESTRUIR, new Regra(Canal.EFEITO, 2, 3, 45, 1f));
        REGRAS.put(MAGIA_BOT, new Regra(Canal.EFEITO, 3, 2, 60, 1f));
        REGRAS.put(TURNO, new Regra(Canal.EFEITO, 4, 1, 300, 1f));
        REGRAS.put(BOLA_FOGO_EXPLOSAO, new Regra(Canal.EFEITO, 3, 2, 60, 1f));
        REGRAS.put(TRANSICAO_BARALHO, new Regra(Canal.DESTAQUE, 4, 1, 500, 1f));
        REGRAS.put(TRANSICAO_PORTAS, new Regra(Canal.DESTAQUE, 4, 1, 500, 1f));
        // Leve, por baixo do som do baralho.
        REGRAS.put(TRANSICAO_PARTICULAS, new Regra(Canal.DESTAQUE, 3, 1, 500, 0.55f));
        REGRAS.put(VITORIA, new Regra(Canal.DESTAQUE, 5, 1, 1000, 1f));
        REGRAS.put(DERROTA, new Regra(Canal.DESTAQUE, 5, 1, 1000, 1f));
    }

    private static Regra regra(int res) {
        Regra r = REGRAS.get(res);
        return r != null ? r : REGRA_CARTA;
    }

    // ---------------------------------------------------------------- estado dos efeitos

    /** Uma cópia tocando agora. */
    private static final class Voz {
        final int stream;
        final int res;
        final int prioridade;
        final long inicio;
        final long fim;

        Voz(int stream, int res, int prioridade, long inicio, long fim) {
            this.stream = stream;
            this.res = res;
            this.prioridade = prioridade;
            this.inicio = inicio;
            this.fim = fim;
        }
    }

    private static final class Pendente {
        final int res;
        final float tom;
        final long pedido;

        Pendente(int res, float tom, long pedido) {
            this.res = res;
            this.tom = tom;
            this.pedido = pedido;
        }
    }

    private static SoundPool pool;
    private static Context appContext;
    private static final Map<Integer, Integer> idsCarregados = new HashMap<>();
    private static final Map<Integer, Boolean> prontos = new HashMap<>();
    private static final Map<Integer, Long> duracaoMs = new HashMap<>();
    private static final Map<Integer, Long> ultimoDisparo = new HashMap<>();
    private static final List<Voz> vozes = new ArrayList<>();
    private static final List<Pendente> pendentes = new ArrayList<>();

    private static final Handler handler = new Handler(Looper.getMainLooper());

    private Sons() {
    }

    /** Carrega os efeitos uma vez (pode ser chamado em qualquer Activity). */
    public static synchronized void iniciar(Context context) {
        if (pool != null) return;
        appContext = context.getApplicationContext();
        AudioAttributes atributos = new AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_GAME)
                .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                .build();
        pool = new SoundPool.Builder().setMaxStreams(MAX_VOZES + 2).setAudioAttributes(atributos).build();
        pool.setOnLoadCompleteListener((soundPool, sampleId, status) -> {
            Integer res = null;
            for (Map.Entry<Integer, Integer> e : idsCarregados.entrySet()) {
                if (e.getValue() == sampleId) {
                    res = e.getKey();
                    break;
                }
            }
            if (res == null) return;
            prontos.put(res, status == 0);
            tocarPendentes(res);
        });
        // Os sons da partida e do resultado primeiro (são os que precisam sair sem atraso).
        int[] gerais = {DERROTA, VITORIA, TRANSICAO_BARALHO, TRANSICAO_PORTAS, TRANSICAO_PARTICULAS, CARTA_JOGAR, DANO, ATAQUE,
                DESTRUIR, CURA, TURNO, MAGIA_BOT, BOLA_FOGO_EXPLOSAO, CARTA_COMPRAR, CLIQUE, MOEDA, CARTA_DETALHE};
        for (int res : gerais) carregar(res);
        for (int res : SOM_POR_CARTA.values()) carregar(res);
    }

    private static void carregar(int res) {
        if (idsCarregados.containsKey(res)) return;
        try {
            idsCarregados.put(res, pool.load(appContext, res, 1));
            duracaoMs.put(res, medirDuracao(res));
        } catch (Exception e) {
            Log.w(TAG, "Falha ao carregar som " + res, e);
        }
    }

    /** Duração do wav (16 bits, mono, 22050 Hz) pelo tamanho; usado para saber quando a voz acaba. */
    private static long medirDuracao(int res) {
        try (AssetFileDescriptor fd = appContext.getResources().openRawResourceFd(res)) {
            long bytes = Math.max(0, fd.getLength() - 44);
            return Math.max(120L, bytes * 1000L / (22050L * 2L));
        } catch (Exception e) {
            return 1500L;
        }
    }

    private static boolean mudo() {
        return ConfiguracoesUsuario.desativarSom;
    }

    // ---------------------------------------------------------------- efeitos

    public static void tocar(int res) {
        tocar(res, 1f);
    }

    /** Toca um efeito; {@code tom} altera levemente a afinação (1 = original). */
    public static void tocar(int res, float tom) {
        if (mudo() || pool == null) return;
        if (!idsCarregados.containsKey(res)) carregar(res);
        if (!Boolean.TRUE.equals(prontos.get(res))) {
            // Ainda carregando: guarda o pedido e toca assim que ficar pronto (se ainda fizer sentido).
            pendentes.add(new Pendente(res, tom, SystemClock.uptimeMillis()));
            return;
        }
        disparar(res, tom);
    }

    /** Toca o som da habilidade da carta, se ela tiver um. Retorna true se tocou. */
    public static boolean tocarEfeitoCarta(String nomeCarta) {
        if (nomeCarta == null) return false;
        Integer res = SOM_POR_CARTA.get(nomeCarta.trim().toLowerCase(Locale.ROOT));
        if (res == null) return false;
        tocar(res);
        return true;
    }

    private static void tocarPendentes(int res) {
        long agora = SystemClock.uptimeMillis();
        Iterator<Pendente> it = pendentes.iterator();
        while (it.hasNext()) {
            Pendente p = it.next();
            if (agora - p.pedido > PRAZO_PENDENTE_MS) {
                it.remove();
            } else if (p.res == res) {
                it.remove();
                if (!mudo()) disparar(p.res, p.tom);
            }
        }
    }

    private static void disparar(int res, float tom) {
        Integer id = idsCarregados.get(res);
        if (id == null) return;
        Regra r = regra(res);
        long agora = SystemClock.uptimeMillis();
        limparVozesTerminadas(agora);

        // Mesmo som disparado de novo quase no mesmo instante: soma volume e embola, ignora.
        Long ultimo = ultimoDisparo.get(res);
        if (ultimo != null && agora - ultimo < r.intervaloMinMs) return;

        // Cópias demais do mesmo som: corta a mais antiga.
        int copias = 0;
        Voz maisAntigaDoMesmo = null;
        for (Voz v : vozes) {
            if (v.res != res) continue;
            copias++;
            if (maisAntigaDoMesmo == null || v.inicio < maisAntigaDoMesmo.inicio) maisAntigaDoMesmo = v;
        }
        if (copias >= r.maxCopias && maisAntigaDoMesmo != null) {
            pararVoz(maisAntigaDoMesmo);
            copias--;
        }

        // Limite total: corta a voz menos importante (e mais antiga) se ela vale menos que esta.
        if (vozes.size() >= MAX_VOZES) {
            Voz vitima = null;
            for (Voz v : vozes) {
                if (vitima == null || v.prioridade < vitima.prioridade
                        || (v.prioridade == vitima.prioridade && v.inicio < vitima.inicio)) {
                    vitima = v;
                }
            }
            if (vitima == null || vitima.prioridade > r.prioridade) return;
            pararVoz(vitima);
        }

        // Cada cópia simultânea a mais entra um pouco mais baixa.
        float atenuacao = (float) Math.pow(0.8, copias);
        float vol = Math.max(0f, Math.min(1f, volumeGeral * volumeCanal(r.canal) * r.volume * atenuacao));
        float taxa = Math.max(.5f, Math.min(2f, tom));
        int stream = pool.play(id, vol, vol, r.prioridade, 0, taxa);
        if (stream == 0) return;
        ultimoDisparo.put(res, agora);
        Long dur = duracaoMs.get(res);
        long duracao = Math.round((dur != null ? dur : 1500L) / taxa);
        vozes.add(new Voz(stream, res, r.prioridade, agora, agora + duracao));

        if (r.canal == Canal.DESTAQUE) abaixarMusica(duracao);
    }

    private static void limparVozesTerminadas(long agora) {
        Iterator<Voz> it = vozes.iterator();
        while (it.hasNext()) {
            if (it.next().fim <= agora) it.remove();
        }
    }

    private static void pararVoz(Voz v) {
        try {
            pool.stop(v.stream);
        } catch (Exception ignorado) {
        }
        vozes.remove(v);
    }

    /** Corta todos os efeitos em andamento (ex.: ao sair da partida). */
    public static void pararEfeitos() {
        pendentes.clear();
        if (pool == null) return;
        for (Voz v : new ArrayList<>(vozes)) pararVoz(v);
    }

    /** Corta os efeitos comuns, mantendo transições e resultado. */
    private static void pararEfeitosComuns() {
        pendentes.clear();
        if (pool == null) return;
        for (Voz v : new ArrayList<>(vozes)) {
            if (regra(v.res).canal != Canal.DESTAQUE) pararVoz(v);
        }
    }

    /**
     * Fim de partida: corta os efeitos que ainda tocam, tira a música rápido (sem disputar com o
     * resultado) e toca vitória/derrota na hora.
     */
    public static void tocarFimDePartida(boolean vitoria) {
        pararEfeitosComuns();
        silenciarMusica(FADE_FIM_PARTIDA_MS);
        tocar(vitoria ? VITORIA : DERROTA);
    }

    // ---------------------------------------------------------------- volumes públicos

    public static void definirVolumeGeral(float volume) {
        volumeGeral = Math.max(0f, Math.min(1f, volume));
        aplicarVolumeMusica();
    }

    public static void definirVolumeCanal(Canal canal, float volume) {
        VOLUME_CANAL.put(canal, Math.max(0f, Math.min(1f, volume)));
        if (canal == Canal.MUSICA) aplicarVolumeMusica();
    }

    private static float volumeCanal(Canal canal) {
        Float v = VOLUME_CANAL.get(canal);
        return v != null ? v : 1f;
    }

    // ---------------------------------------------------------------- música

    /** Uma faixa de música com o próprio volume (0..1 do alvo) e o próprio fade. */
    private static final class Faixa {
        final MediaPlayer player;
        final int res;
        float nivel; // 0..1, multiplicado pelo volume da música e pelo ducking
        Runnable fade;

        Faixa(MediaPlayer player, int res) {
            this.player = player;
            this.res = res;
        }
    }

    private static Faixa faixa;
    /** Música que a tela atual quer tocando (0 = nenhuma). */
    private static int musicaDesejada;
    private static float ducking = 1f;
    private static Runnable fadeDucking;
    private static Runnable voltarDucking;

    /** Começa (ou mantém) a música indicada em loop, com fade de entrada; troca com crossfade. */
    public static void tocarMusica(Context context, int res) {
        if (appContext == null) appContext = context.getApplicationContext();
        musicaDesejada = res;
        if (mudo() || (res == MUSICA_MENU && !MUSICA_MENU_ATIVA)) {
            pararMusica();
            musicaDesejada = res;
            return;
        }
        if (faixa != null && faixa.res == res) {
            // Mesma música: se estava pausada ou sumindo, volta do nível atual.
            try {
                if (!faixa.player.isPlaying()) faixa.player.start();
            } catch (IllegalStateException e) {
                liberar(faixa);
                faixa = null;
                tocarMusica(context, res);
                return;
            }
            pedirFoco();
            fadeFaixa(faixa, 1f, FADE_ENTRADA_MS, null);
            return;
        }
        // Outra música: a atual sai em fade enquanto a nova entra.
        if (faixa != null) {
            Faixa antiga = faixa;
            fadeFaixa(antiga, 0f, FADE_CROSSFADE_MS, () -> liberar(antiga));
        }
        try {
            // Atributos definidos na criação (depois de preparado o MediaPlayer recusa a mudança).
            AudioManager am = (AudioManager) appContext.getSystemService(Context.AUDIO_SERVICE);
            int sessao = am != null ? am.generateAudioSessionId() : AudioManager.AUDIO_SESSION_ID_GENERATE;
            MediaPlayer player = MediaPlayer.create(context.getApplicationContext(), res,
                    new AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_GAME)
                            .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                            .build(), sessao);
            if (player == null) {
                faixa = null;
                return;
            }
            player.setLooping(true);
            Faixa nova = new Faixa(player, res);
            nova.nivel = 0f;
            aplicarVolume(nova);
            player.start();
            faixa = nova;
            pedirFoco();
            fadeFaixa(nova, 1f, FADE_ENTRADA_MS, null);
        } catch (Exception e) {
            Log.w(TAG, "Falha ao tocar música", e);
            faixa = null;
        }
    }

    /** Pausa com fade (ao sair da tela); {@link #tocarMusica} retoma do mesmo ponto. */
    public static void pausarMusica() {
        silenciarMusica(FADE_PAUSA_MS);
    }

    private static void silenciarMusica(long duracao) {
        Faixa alvo = faixa;
        if (alvo == null) return;
        try {
            if (!alvo.player.isPlaying()) return;
        } catch (IllegalStateException e) {
            return;
        }
        fadeFaixa(alvo, 0f, duracao, () -> {
            try {
                if (alvo.player.isPlaying()) alvo.player.pause();
            } catch (IllegalStateException ignorado) {
            }
        });
    }

    public static void pararMusica() {
        musicaDesejada = 0;
        if (faixa != null) liberar(faixa);
        faixa = null;
        cancelarDucking();
        largarFoco();
    }

    /** Liga/desliga todo o som (botão das configurações). */
    public static void definirSomAtivo(Context context, boolean ativo, int musicaDaTela) {
        ConfiguracoesUsuario.desativarSom = !ativo;
        if (ativo) {
            tocarMusica(context, musicaDaTela);
        } else {
            pararMusica();
            pararEfeitos();
        }
    }

    /** Abaixa a música enquanto um som de destaque toca e volta sozinha depois. */
    private static void abaixarMusica(long duracao) {
        if (faixa == null) return;
        if (voltarDucking != null) handler.removeCallbacks(voltarDucking);
        animarDucking(NIVEL_DUCKING);
        voltarDucking = () -> animarDucking(1f);
        handler.postDelayed(voltarDucking, Math.max(200L, duracao - 250L));
    }

    private static void animarDucking(float alvo) {
        if (fadeDucking != null) handler.removeCallbacks(fadeDucking);
        final float de = ducking;
        final long inicio = SystemClock.uptimeMillis();
        final long dur = alvo < de ? FADE_DUCKING_MS : FADE_DUCKING_MS * 4;
        fadeDucking = new Runnable() {
            @Override public void run() {
                float t = Math.min(1f, (SystemClock.uptimeMillis() - inicio) / (float) dur);
                ducking = de + (alvo - de) * t;
                if (faixa != null) aplicarVolume(faixa);
                if (t < 1f) handler.postDelayed(this, 20);
            }
        };
        handler.post(fadeDucking);
    }

    private static void cancelarDucking() {
        if (fadeDucking != null) handler.removeCallbacks(fadeDucking);
        if (voltarDucking != null) handler.removeCallbacks(voltarDucking);
        fadeDucking = null;
        voltarDucking = null;
        ducking = 1f;
    }

    private static float volumeAlvoMusica(int res) {
        float base = res == MUSICA_MENU ? VOLUME_MUSICA_MENU : VOLUME_MUSICA_PARTIDA;
        return base * volumeCanal(Canal.MUSICA) * volumeGeral;
    }

    private static void aplicarVolume(Faixa f) {
        float v = volumeAlvoMusica(f.res) * f.nivel * (f == faixa ? ducking : 1f);
        try {
            f.player.setVolume(v, v);
        } catch (IllegalStateException ignorado) {
        }
    }

    private static void aplicarVolumeMusica() {
        if (faixa != null) aplicarVolume(faixa);
    }

    /** Fade do nível da faixa a partir do nível atual (nunca salta). */
    private static void fadeFaixa(Faixa f, float alvo, long duracaoTotal, Runnable aoTerminar) {
        if (f.fade != null) handler.removeCallbacks(f.fade);
        final float de = f.nivel;
        // Proporcional à distância: sair de 0,5 para 0 leva metade do tempo.
        final long dur = Math.max(1L, (long) (duracaoTotal * Math.abs(alvo - de)));
        final long inicio = SystemClock.uptimeMillis();
        f.fade = new Runnable() {
            @Override public void run() {
                float t = Math.min(1f, (SystemClock.uptimeMillis() - inicio) / (float) dur);
                f.nivel = de + (alvo - de) * t;
                aplicarVolume(f);
                if (t < 1f) {
                    handler.postDelayed(this, 20);
                } else {
                    f.fade = null;
                    if (aoTerminar != null) aoTerminar.run();
                }
            }
        };
        handler.post(f.fade);
    }

    private static void liberar(Faixa f) {
        if (f.fade != null) handler.removeCallbacks(f.fade);
        f.fade = null;
        try {
            f.player.stop();
        } catch (IllegalStateException ignorado) {
        }
        f.player.release();
    }

    // ---------------------------------------------------------------- foco de áudio

    private static AudioFocusRequest pedidoFoco;
    private static boolean pausadoPorFoco;

    private static final AudioManager.OnAudioFocusChangeListener ouvinteFoco = mudanca -> {
        if (mudanca == AudioManager.AUDIOFOCUS_LOSS || mudanca == AudioManager.AUDIOFOCUS_LOSS_TRANSIENT) {
            // Ligação, outro app tocando: pausa a música e os efeitos.
            if (faixa != null) {
                try {
                    if (faixa.player.isPlaying()) {
                        faixa.player.pause();
                        pausadoPorFoco = true;
                    }
                } catch (IllegalStateException ignorado) {
                }
            }
            if (pool != null) pool.autoPause();
        } else if (mudanca == AudioManager.AUDIOFOCUS_LOSS_TRANSIENT_CAN_DUCK) {
            animarDucking(NIVEL_DUCKING);
        } else if (mudanca == AudioManager.AUDIOFOCUS_GAIN) {
            if (pool != null) pool.autoResume();
            animarDucking(1f);
            if (pausadoPorFoco && faixa != null && !mudo() && faixa.res == musicaDesejada) {
                try {
                    faixa.player.start();
                } catch (IllegalStateException ignorado) {
                }
            }
            pausadoPorFoco = false;
        }
    };

    private static void pedirFoco() {
        if (appContext == null) return;
        AudioManager am = (AudioManager) appContext.getSystemService(Context.AUDIO_SERVICE);
        if (am == null) return;
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            if (pedidoFoco == null) {
                pedidoFoco = new AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN)
                        .setAudioAttributes(new AudioAttributes.Builder()
                                .setUsage(AudioAttributes.USAGE_GAME)
                                .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                                .build())
                        .setOnAudioFocusChangeListener(ouvinteFoco, handler)
                        .build();
            }
            am.requestAudioFocus(pedidoFoco);
        } else {
            am.requestAudioFocus(ouvinteFoco, AudioManager.STREAM_MUSIC, AudioManager.AUDIOFOCUS_GAIN);
        }
    }

    private static void largarFoco() {
        if (appContext == null) return;
        AudioManager am = (AudioManager) appContext.getSystemService(Context.AUDIO_SERVICE);
        if (am == null) return;
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            if (pedidoFoco != null) am.abandonAudioFocusRequest(pedidoFoco);
        } else {
            am.abandonAudioFocus(ouvinteFoco);
        }
        pausadoPorFoco = false;
    }
}
