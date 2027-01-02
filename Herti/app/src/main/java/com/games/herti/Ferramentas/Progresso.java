package com.games.herti.Ferramentas;

import android.content.Context;
import android.content.SharedPreferences;

import com.games.herti.Baralho;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Random;

/**
 * Progressão do jogador: ouro (moeda persistente) e nível das cartas.
 *
 * Ouro: ganho ao terminar uma partida ({@link #OURO_VITORIA} na vitória, {@link #OURO_DERROTA} na derrota)
 * e gasto para evoluir as cartas ({@link #evoluir}): é a única coisa que a evolução pede.
 *
 * Bônus por nível acima do 1: cada nível soma o "por nível" da carta em dano e defesa
 * ({@link Baralho.CartaDados#porNivelCarta}): nível 2 = base + 1x, nível 3 = base + 2x...
 * A vida (força) da carta não muda com o nível.
 * Cartas do bot (unidades, magias, consumíveis) não têm nível.
 */
public final class Progresso {
    /**
     * Sistema de níveis das cartas (bônus, selo, barra de nível e botão "Evoluir" no detalhe).
     * Ligado: as cartas do jogador sobem de nível (mude para false para voltar aos status padrão).
     */
    public static final boolean NIVEIS_ATIVOS = true;

    public static final int NIVEL_MAXIMO = 6;
    /** XP que cada nível pedia no sistema antigo; só converte o progresso salvo naquela época. */
    private static final int[] XP_ANTIGO_POR_NIVEL = {100, 200, 350, 500, 700};
    /** Vitória na campanha: 50 na fase 1 e +10 a cada fase seguinte (fase 6 = 100). */
    public static final int OURO_VITORIA = 50;
    public static final int OURO_VITORIA_POR_FASE = 10;
    /** Sobrevivência: ouro por nível vencido (6 níveis = 120); nunca menos que a derrota. */
    public static final int OURO_SOBREVIVENCIA_POR_NIVEL = 20;
    public static final int OURO_DERROTA = 10;
    /** Ouro de boas-vindas na primeira vez que o jogo abre. */
    public static final int OURO_INICIAL = 100;

    private static final String ARQUIVO = "herti_progresso";
    private static final String CHAVE_OURO = "ouro";
    private static final String PREFIXO_XP = "xp_";

    private static SharedPreferences prefs;
    private static final List<Runnable> ouvintesOuro = new ArrayList<>();

    private Progresso() {
    }

    public static synchronized void iniciar(Context context) {
        if (appContext == null) appContext = context.getApplicationContext();
        if (prefs != null) return;
        prefs = context.getApplicationContext().getSharedPreferences(ARQUIVO, Context.MODE_PRIVATE);
        converterCartasRenomeadas(context.getApplicationContext());
        if (!prefs.contains(CHAVE_OURO)) {
            prefs.edit().putInt(CHAVE_OURO, OURO_INICIAL).apply();
        }
    }

    /** Cartas que mudaram de nome (antigo, novo): o que estava salvo com o antigo passa para o novo. */
    private static final String[][] CARTAS_RENOMEADAS = {
            {"carta_trovao", Baralho.CARTA_GUME_DO_TROVAO},
            {"cajado", Baralho.CARTA_CETRO_VAMPIRICO},
            // Padrão "carta_<nome>" nas cartas do jogador.
            {"gume_do_trovao", Baralho.CARTA_GUME_DO_TROVAO},
            {"cetro_vampirico", Baralho.CARTA_CETRO_VAMPIRICO},
            {"bola_fogo", Baralho.CARTA_BOLA_FOGO},
            {"clava", "carta_clava"},
            {"fantasma", "carta_fantasma"},
            {"machado", "carta_machado"},
            {"baunica_b", "carta_baunica_b"},
            {"souzar_a", "carta_souzar_a"},
            {"magia3", "carta_magia3"},
            {"pocao", "carta_pocao"},
            {"anel", "carta_anel"},
            {"veneno", "carta_veneno"},
            {"reforco", "carta_reforco"},
            {"mana", "carta_mana"}
    };

    /** Nome atual da carta: troca o antigo pelo novo e devolve os outros como vieram. */
    static String nomeAtualCarta(String nome) {
        for (String[] par : CARTAS_RENOMEADAS) {
            if (par[0].equalsIgnoreCase(nome)) return par[1];
        }
        return nome;
    }

    /** Passa nível, XP, talento equipado e baralho salvos com o nome antigo para o nome novo. */
    private static void converterCartasRenomeadas(Context context) {
        java.util.Map<String, ?> salvos = prefs.getAll();
        SharedPreferences.Editor editor = prefs.edit();
        boolean mudou = false;
        for (String[] par : CARTAS_RENOMEADAS) {
            for (String prefixo : new String[]{PREFIXO_XP, PREFIXO_NIVEL, PREFIXO_TALENTO_EQUIPADO}) {
                Object valor = salvos.get(prefixo + par[0]);
                if (valor == null) continue;
                String chaveNova = prefixo + par[1];
                if (!salvos.containsKey(chaveNova)) {
                    if (valor instanceof Integer) editor.putInt(chaveNova, (Integer) valor);
                    else if (valor instanceof String) editor.putString(chaveNova, (String) valor);
                }
                editor.remove(prefixo + par[0]);
                mudou = true;
            }
        }
        if (mudou) editor.apply();

        String[] baralho = SharedPrefUtil.loadStringArray(context, SharedPrefUtil.PREF_BARALHO, null);
        if (baralho == null) return;
        boolean baralhoMudou = false;
        for (int i = 0; i < baralho.length; i++) {
            String atual = nomeAtualCarta(baralho[i]);
            if (!atual.equals(baralho[i])) {
                baralho[i] = atual;
                baralhoMudou = true;
            }
        }
        if (baralhoMudou) SharedPrefUtil.saveStringArray(context, baralho, SharedPrefUtil.PREF_BARALHO);
    }

    private static Context appContext;

    /**
     * Modo desenvolvedor (Configurações > Desenvolvedor), só no build de teste: libera cópias da mesma
     * carta no deck, não abre o Starter Pack sozinho e as cartas não gastam mana na partida.
     */
    public static boolean modoDev() {
        Context c = appContext;
        if (c == null) return false;
        if ((c.getApplicationInfo().flags & android.content.pm.ApplicationInfo.FLAG_DEBUGGABLE) == 0) return false;
        return SharedPrefUtil.loadBoolean(c, SharedPrefUtil.PREF_MODO_DEV, false);
    }

    private static boolean pronto() {
        return prefs != null;
    }

    // ---------------------------------------------------------------- ouro

    public static int getOuro() {
        return pronto() ? prefs.getInt(CHAVE_OURO, 0) : 0;
    }

    public static void adicionarOuro(int quantidade) {
        if (!pronto() || quantidade <= 0) return;
        prefs.edit().putInt(CHAVE_OURO, getOuro() + quantidade).apply();
        notificarOuro();
    }

    public static boolean gastarOuro(int quantidade) {
        if (!pronto() || quantidade < 0 || getOuro() < quantidade) return false;
        prefs.edit().putInt(CHAVE_OURO, getOuro() - quantidade).apply();
        notificarOuro();
        return true;
    }

    // ---------------------------------------------------------------- reset

    /** Chaves das antigas cartas diamante compradas (sistema removido); o reset as limpa. */
    private static final String PREFIXO_CARTA_DIAMANTE_ANTIGA = "cd_";
    /** XP por nível e saldo de cristais, de sistemas removidos: não valem mais nada e o reset os limpa. */
    private static final String PREFIXO_XP_NIVEL_ANTIGO = "xpn_";
    private static final String CHAVE_CRISTAIS_ANTIGA = "cristais";

    /** Zera o nível de todas as cartas e o ouro. Talentos ficam. */
    public static void resetarCartas() {
        if (!pronto()) return;
        SharedPreferences.Editor editor = prefs.edit();
        editor.putInt(CHAVE_OURO, 0);
        editor.remove(CHAVE_CRISTAIS_ANTIGA);
        for (String chave : new ArrayList<>(prefs.getAll().keySet())) {
            if (chave.startsWith(PREFIXO_NIVEL) || chave.startsWith(PREFIXO_XP_NIVEL_ANTIGO)
                    || chave.startsWith(PREFIXO_XP) || chave.startsWith(PREFIXO_CARTA_DIAMANTE_ANTIGA)) {
                editor.remove(chave);
            }
        }
        editor.apply();
        ouroParaAnimar = 0;
        notificarOuro();
    }

    // ---------------------------------------------------------------- Premium e Starter Pack

    private static final String CHAVE_PREMIUM = "premium";
    private static final String CHAVE_STARTER_PACK = "starter_pack";

    /** Premium: compra única. Vantagens: sem anúncios, recompensa diária em dobro e +50% de ouro nas partidas. */
    public static final int PREMIUM_PRECO_CENTAVOS = 1990;
    public static final int PREMIUM_BONUS_PARTIDA_PORCENTO = 50;
    public static final int PREMIUM_MULTIPLICADOR_DIARIA = 2;

    /** Starter Pack: oferta única de boas-vindas com ouro. */
    public static final int STARTER_PACK_PRECO_CENTAVOS = 990;
    public static final int STARTER_PACK_OURO = 5000;

    public static boolean isPremium() {
        return pronto() && prefs.getBoolean(CHAVE_PREMIUM, false);
    }

    /**
     * Ativa o Premium. Ainda sem cobrança real (Google Play Billing), como as ofertas de moedas:
     * quando a cobrança entrar, chamar isto só depois da compra confirmada.
     */
    public static void ativarPremium(Context context) {
        if (!pronto()) return;
        prefs.edit().putBoolean(CHAVE_PREMIUM, true).apply();
        if (context != null) {
            SharedPrefUtil.saveBoolean(context, SharedPrefUtil.PREF_REMOVE_ADS, true);
        }
        notificarOuro();
    }

    /** Só para teste (janela Desenvolvedor): volta Premium e Starter Pack para "não comprados". */
    public static void resetarOfertas(Context context) {
        if (!pronto()) return;
        prefs.edit().remove(CHAVE_PREMIUM).remove(CHAVE_STARTER_PACK).apply();
        if (context != null) {
            SharedPrefUtil.saveBoolean(context, SharedPrefUtil.PREF_REMOVE_ADS, false);
        }
    }

    public static boolean starterPackComprado() {
        return pronto() && prefs.getBoolean(CHAVE_STARTER_PACK, false);
    }

    /**
     * Compra o Starter Pack (só uma vez): credita o ouro.
     * Sem cobrança real por enquanto (ver {@link #ativarPremium}). Retorna false se já comprado.
     */
    public static boolean comprarStarterPack() {
        if (!pronto() || starterPackComprado()) return false;
        prefs.edit().putBoolean(CHAVE_STARTER_PACK, true).apply();
        adicionarOuro(STARTER_PACK_OURO);
        return true;
    }

    /** Moedas da recompensa diária (em dobro no Premium). */
    public static int getOuroRecompensaDiaria() {
        return OURO_RECOMPENSA_DIARIA * (isPremium() ? PREMIUM_MULTIPLICADOR_DIARIA : 1);
    }

    /** Preço em reais formatado (ex.: "R$ 9,90"). */
    public static String formatarPreco(int centavos) {
        return java.text.NumberFormat.getCurrencyInstance(new Locale("pt", "BR"))
                .format(centavos / 100.0).replace('\u00A0', ' ');
    }

    /** Ouro da campanha, sem o bônus do Premium: a vitória paga mais nas fases mais altas. */
    public static int ouroCampanha(boolean vitoria, int fase) {
        return vitoria ? OURO_VITORIA + (Math.max(1, fase) - 1) * OURO_VITORIA_POR_FASE : OURO_DERROTA;
    }

    /** Ouro da Sobrevivência, sem o bônus do Premium, pelos níveis vencidos na corrida. */
    public static int ouroSobrevivencia(int niveisVencidos) {
        return Math.max(OURO_DERROTA, niveisVencidos * OURO_SOBREVIVENCIA_POR_NIVEL);
    }

    /** Credita o ouro do fim da partida (com o bônus do Premium) e retorna quanto foi ganho. */
    public static int recompensarPartida(int ouroBase) {
        int ganho = ouroBase;
        if (isPremium()) ganho += ganho * PREMIUM_BONUS_PARTIDA_PORCENTO / 100;
        adicionarOuro(ganho);
        return ganho;
    }

    // Ouro da partida que o menu ainda vai animar (moedas voando do minion até a navbar).
    private static int ouroParaAnimar;
    private static int faseOuroParaAnimar;

    /** Guarda o ouro ganho na partida para o menu animar ao voltar. */
    public static void registrarOuroParaAnimar(int ganho, int fase) {
        if (ganho <= 0) return;
        ouroParaAnimar += ganho;
        faseOuroParaAnimar = fase;
    }

    /** Ouro ainda não animado (a navbar mostra o saldo sem ele até as moedas chegarem). */
    public static int getOuroParaAnimar() {
        return ouroParaAnimar;
    }

    public static int getFaseOuroParaAnimar() {
        return faseOuroParaAnimar;
    }

    public static void limparOuroParaAnimar() {
        ouroParaAnimar = 0;
        faseOuroParaAnimar = 0;
    }

    /** Avisado quando mudam as moedas. */
    public static void adicionarOuvinteOuro(Runnable ouvinte) {
        if (ouvinte != null && !ouvintesOuro.contains(ouvinte)) ouvintesOuro.add(ouvinte);
    }

    public static void removerOuvinteOuro(Runnable ouvinte) {
        ouvintesOuro.remove(ouvinte);
    }

    private static void notificarOuro() {
        for (Runnable ouvinte : new ArrayList<>(ouvintesOuro)) ouvinte.run();
    }

    // ---------------------------------------------------------------- nível das cartas

    /** Só as cartas do jogador sobem de nível. */
    public static boolean temNivel(String nomeCarta) {
        if (!NIVEIS_ATIVOS || nomeCarta == null || Baralho.isJogador(nomeCarta)) return false;
        Baralho.CartaDados dados = Baralho.buscarPorNome(nomeCarta);
        return dados != Baralho.CARTA_VAZIA
                && (dados.isTipo("heroi") || dados.isTipo("arma") || dados.isTipo("armadura") || dados.isTipo("habilidade"));
    }

    private static String chave(String nomeCarta) {
        return PREFIXO_XP + nomeCarta.trim().toLowerCase(Locale.ROOT);
    }

    // A carta não sobe de nível sozinha: o jogador paga ouro para evoluir.
    private static final String PREFIXO_NIVEL = "nv_";

    private static String chaveNivel(String nomeCarta) {
        return PREFIXO_NIVEL + nomeCarta.trim().toLowerCase(Locale.ROOT);
    }

    /** Nível equivalente ao XP total do sistema antigo (que subia sozinho). */
    static int nivelDoXpAntigo(int xp) {
        int nivel = 1;
        for (int necessario : XP_ANTIGO_POR_NIVEL) {
            if (xp < necessario) break;
            xp -= necessario;
            nivel++;
        }
        return Math.min(NIVEL_MAXIMO, nivel);
    }

    /** Quem só tem o XP do sistema antigo entra no nível que já tinha. */
    private static void migrarSeNecessario(String nomeCarta) {
        if (prefs.contains(chaveNivel(nomeCarta))) return;
        prefs.edit().putInt(chaveNivel(nomeCarta), nivelDoXpAntigo(prefs.getInt(chave(nomeCarta), 0))).apply();
    }

    public static int getNivel(String nomeCarta) {
        if (!pronto() || nomeCarta == null || !temNivel(nomeCarta)) return 1;
        migrarSeNecessario(nomeCarta);
        return Math.max(1, Math.min(NIVEL_MAXIMO, prefs.getInt(chaveNivel(nomeCarta), 1)));
    }

    public static boolean nivelMaximo(String nomeCarta) {
        return getNivel(nomeCarta) >= NIVEL_MAXIMO;
    }

    /** Ouro para evoluir do nível N para o N+1 (índice N-1). */
    public static final int[] CUSTO_EVOLUIR = {50, 100, 150, 200, 250};

    public static int getCustoEvoluir(String nomeCarta) {
        int nivel = getNivel(nomeCarta);
        return nivel >= NIVEL_MAXIMO ? 0 : CUSTO_EVOLUIR[nivel - 1];
    }

    /** Dá para evoluir agora: há ouro para o próximo nível. */
    public static boolean prontaParaEvoluir(String nomeCarta) {
        return temNivel(nomeCarta) && !nivelMaximo(nomeCarta) && getOuro() >= getCustoEvoluir(nomeCarta);
    }

    public enum ResultadoEvolucao { EVOLUIU, OURO_INSUFICIENTE, NIVEL_MAXIMO, SEM_NIVEL }

    /** Paga o ouro e sobe a carta um nível. */
    public static ResultadoEvolucao evoluir(String nomeCarta) {
        if (!pronto() || !temNivel(nomeCarta)) return ResultadoEvolucao.SEM_NIVEL;
        if (nivelMaximo(nomeCarta)) return ResultadoEvolucao.NIVEL_MAXIMO;
        int novoNivel = Math.min(NIVEL_MAXIMO, getNivel(nomeCarta) + 1);
        if (!gastarOuro(getCustoEvoluir(nomeCarta))) return ResultadoEvolucao.OURO_INSUFICIENTE;
        prefs.edit().putInt(chaveNivel(nomeCarta), novoNivel).apply();
        return ResultadoEvolucao.EVOLUIU;
    }

    // ---------------------------------------------------------------- bônus de atributos

    /** As cartas evoluem no dano e na defesa: a vida (força) fica a do nível 1. */
    public static int bonusVida(String nomeCarta) {
        return 0;
    }

    /** Dano extra pelo nível: (nível - 1) x dano por nível da carta. */
    public static int bonusEfeito(String nomeCarta) {
        if (!temNivel(nomeCarta)) return 0;
        return Baralho.buscarPorNome(nomeCarta).bonusDanoNivel(getNivel(nomeCarta));
    }

    /** Defesa extra pelo nível (anel, veneno...): (nível - 1) x defesa por nível da carta. */
    public static int bonusDefesa(String nomeCarta) {
        if (!temNivel(nomeCarta)) return 0;
        return Baralho.buscarPorNome(nomeCarta).bonusDefesaNivel(getNivel(nomeCarta));
    }
    // ---------------------------------------------------------------- loja: pacotes

    /** Pacote da loja: quantos itens vêm e o preço em ouro. */
    public static final class Pacote {
        public final int quantidade;
        public final int custo;

        Pacote(int quantidade, int custo) {
            this.quantidade = quantidade;
            this.custo = custo;
        }
    }

    /** Pacote de talentos aleatórios. */
    public static final Pacote PACOTE_TALENTOS = new Pacote(4, 150);

    // ---------------------------------------------------------------- loja: moedas

    /** Oferta de moedas: quantidade de ouro e preço em centavos (cada uma rende mais por real). */
    public static final class OfertaOuro {
        public final int ouro;
        public final int precoCentavos;

        OfertaOuro(int ouro, int precoCentavos) {
            this.ouro = ouro;
            this.precoCentavos = precoCentavos;
        }

        /** Quanto ouro a mais por real em relação à oferta base, em %. */
        public int bonusSobre(OfertaOuro base) {
            double porReal = ouro / (double) precoCentavos;
            double porRealBase = base.ouro / (double) base.precoCentavos;
            return (int) Math.round((porReal / porRealBase - 1.0) * 100.0);
        }
    }

    /** Moedas da recompensa diária (uma vez por dia). */
    public static final int OURO_RECOMPENSA_DIARIA = 100;
    /** Moedas por anúncio premiado assistido até o fim. */
    public static final int OURO_ANUNCIO = 50;
    /** Quantos anúncios premiados valem moedas por dia. */
    public static final int ANUNCIOS_POR_DIA = 3;

    public static final OfertaOuro[] OFERTAS_OURO = {
            new OfertaOuro(1000, 490),
            new OfertaOuro(2500, 990),
            new OfertaOuro(6000, 1990)
    };

    /**
     * Compra de moedas. Ainda sem cobrança real (Google Play Billing): por enquanto só credita o ouro.
     * Quando a cobrança entrar, chamar isto só depois da compra confirmada.
     */
    public static void comprarOfertaOuro(int indice) {
        if (indice < 0 || indice >= OFERTAS_OURO.length) return;
        adicionarOuro(OFERTAS_OURO[indice].ouro);
    }

    private static final Random random = new Random();

    /** Paga e abre o pacote de talentos. Retorna quantos de cada talento (asset), ou null sem ouro. */
    public static Map<String, Integer> abrirPacoteTalentos() {
        if (!pronto() || Baralho.talentos.length == 0 || !gastarOuro(PACOTE_TALENTOS.custo)) return null;
        Map<String, Integer> saiu = new LinkedHashMap<>();
        for (int i = 0; i < PACOTE_TALENTOS.quantidade; i++) {
            String asset = Baralho.talentos[random.nextInt(Baralho.talentos.length)].asset;
            Integer atual = saiu.get(asset);
            saiu.put(asset, atual == null ? 1 : atual + 1);
        }
        for (Map.Entry<String, Integer> entrada : saiu.entrySet()) {
            adicionarTalento(entrada.getKey(), entrada.getValue());
        }
        return ordenarPorQuantidade(saiu);
    }

    private static Map<String, Integer> ordenarPorQuantidade(Map<String, Integer> mapa) {
        List<Map.Entry<String, Integer>> itens = new ArrayList<>(mapa.entrySet());
        Collections.sort(itens, (a, b) -> b.getValue() - a.getValue());
        Map<String, Integer> ordenado = new LinkedHashMap<>();
        for (Map.Entry<String, Integer> item : itens) ordenado.put(item.getKey(), item.getValue());
        return ordenado;
    }

    // ---------------------------------------------------------------- talentos do jogador

    // Inventário sem limite por tipo. Equipar numa carta gasta 1 do inventário; desequipar devolve.
    private static final String PREFIXO_TALENTO_QTD = "tq_";
    private static final String PREFIXO_TALENTO_EQUIPADO = "te_";

    public static Baralho.TalentoDados buscarTalento(String asset) {
        if (asset == null) return null;
        for (Baralho.TalentoDados talento : Baralho.talentos) {
            if (talento.asset.equalsIgnoreCase(asset.trim())) return talento;
        }
        return null;
    }

    public static int getQtdTalento(String asset) {
        return pronto() && asset != null ? Math.max(0, prefs.getInt(PREFIXO_TALENTO_QTD + asset, 0)) : 0;
    }

    public static void adicionarTalento(String asset, int quantidade) {
        if (!pronto() || buscarTalento(asset) == null || quantidade == 0) return;
        prefs.edit().putInt(PREFIXO_TALENTO_QTD + asset, Math.max(0, getQtdTalento(asset) + quantidade)).apply();
    }

    private static String chaveTalentoEquipado(String nomeCarta) {
        return PREFIXO_TALENTO_EQUIPADO + nomeCarta.trim().toLowerCase(Locale.ROOT);
    }

    /**
     * Talentos fora da partida (comprar na Loja e equipar no baralho). Desligado: os talentos só
     * aparecem durante a gameplay. Os equipados antes ficam salvos, mas não valem nem aparecem.
     */
    public static final boolean TALENTOS_NO_MENU = false;

    /** Talento equipado na carta (vale para todas as cópias dela na partida), ou null. */
    public static Baralho.TalentoDados getTalentoEquipado(String nomeCarta) {
        if (!TALENTOS_NO_MENU) return null;
        if (!pronto() || nomeCarta == null || nomeCarta.trim().isEmpty()) return null;
        return buscarTalento(prefs.getString(chaveTalentoEquipado(nomeCarta), null));
    }

    public static boolean podeReceberTalento(String nomeCarta) {
        if (nomeCarta == null || nomeCarta.trim().isEmpty() || Baralho.isJogador(nomeCarta)) return false;
        Baralho.CartaDados dados = Baralho.buscarPorNome(nomeCarta);
        return dados != Baralho.CARTA_VAZIA && !dados.isTipo("heroi");
    }

    /** Equipa um talento do inventário na carta; o que estava nela volta ao inventário. */
    public static boolean equiparTalento(String nomeCarta, String asset) {
        if (!TALENTOS_NO_MENU) return false;
        if (!pronto() || !podeReceberTalento(nomeCarta) || buscarTalento(asset) == null
                || getQtdTalento(asset) <= 0) return false;
        desequiparTalento(nomeCarta);
        adicionarTalento(asset, -1);
        prefs.edit().putString(chaveTalentoEquipado(nomeCarta), asset).apply();
        return true;
    }

    /** Tira o talento da carta e devolve ao inventário. */
    public static void desequiparTalento(String nomeCarta) {
        Baralho.TalentoDados atual = getTalentoEquipado(nomeCarta);
        if (atual == null) return;
        prefs.edit().remove(chaveTalentoEquipado(nomeCarta)).apply();
        adicionarTalento(atual.asset, 1);
    }
}
