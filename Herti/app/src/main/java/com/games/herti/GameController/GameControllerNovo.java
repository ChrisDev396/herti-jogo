package com.games.herti.GameController;

import android.content.Context;
import android.os.Handler;
import android.os.Looper;
import android.view.View;

import com.games.herti.Baralho;
import com.games.herti.Ferramentas.Animacao;
import com.games.herti.Ferramentas.Suporte;
import com.games.herti.GameController.Efeitos.PassivaNova;
import com.games.herti.GameController.Efeitos.Tipo;
import com.games.herti.R;

import java.util.ArrayList;
import java.util.ArrayDeque;
import java.util.Collections;
import java.util.Deque;
import java.util.HashMap;
import java.util.IdentityHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Random;
import java.util.Set;

public class GameControllerNovo {
    private static final int QTD_CARTAS_MAO_TURNO = 3;
    private static final int QTD_COMPRA_TALENTO_6 = 1;
    private static final int QTD_COMPRA_CARTA_POCAO_BOT = 1;
    private static final String CARTA_POCAO_BOT = "pocao_bot";
    private static final String TALENTO_DOBRA_OURO_ABATE_ASSET = "talento3";
    private static final String TALENTO_RECUPERA_MANA_ABATE_ASSET = "talento4";
    private static final String TALENTO_COMPRA_CARTA_ASSET = "talento6";
    private static final String TALENTO_REDUZ_MANA_ASSET = "talento5";
    private static final String TALENTO_DUPLICA_EFEITO_ASSET = "talento1";
    private static final long ESPERA_PASSAR_TURNO = 700L;
    private static final long TEMPO_PREPARAR_ATAQUE_BOT = 240L;
    private static final long DURACAO_ANIM_CARTA = 600L;
    private static final long DELAY_ENTRE_CARTAS = 70L;
    private static final int QTD_ORBES_MAGIA = 4;
    private static final int ARMADURA_HEROI_PADRAO = 40;

    private final Context context;
    private final Animacao animacao;
    private final Handler handler = new Handler(Looper.getMainLooper());
    private final CartaBase heroiJogador;
    private final List<CartaBase> maoJogador;
    private final List<CartaBase> inimigos;
    private final List<String> cartasCompra;
    private final List<String> cartasUsadas = new ArrayList<>();
    private final Deque<AcaoCartaPendente> filaAcoesCarta = new ArrayDeque<>();
    private final Set<String> cartasDesbloqueadasMelhoria = new LinkedHashSet<>();
    private final Map<String, Baralho.TalentoDados> talentosPorCopiaDeck = new HashMap<>();
    private final Map<String, Deque<String>> copiasDisponiveisPorNome = new HashMap<>();
    /** Usos restantes na partida das cartas com limite (mana, reforço), por nome. */
    private final Map<String, Integer> usosRestantesPorNome = new HashMap<>();
    private int proximoIdCopiaDeck;
    private final Random random = new Random();
    private final RegraCampo regraCampo;
    private final MaoListener maoListener;
    private final HordaListener hordaListener;
    private final EncontroNivel encontroNivel;
    private int turnosBotIniciados;
    private com.games.herti.SalaNovoModoMao maoBotVisual;
    private final ResultadoListener resultadoListener;
    private final MoedaListener moedaListener;
    private final VidaHeroiListener vidaHeroiListener;
    private EstadoInteracaoListener estadoInteracaoListener;
    private DropCartaListener dropCartaListener;
    private final EstadoCombateNovo estadoCombate = new EstadoCombateNovo();
    private CartaBase alvoJogadaPendente;
    private final Set<CartaBase> inimigosComMoedaNotificada = Collections.newSetFromMap(new IdentityHashMap<>());
    private final int manaMaximaHeroi;
    private final int nivelPartida;

    public final PassivaNova passivaNova;

    private boolean turnoJogador = false;
    private boolean botAtacando = false;
    private boolean partidaEncerrada = false;
    private boolean primeiroTurnoJogador = true;
    private boolean entradaHordaPendente = false;
    private boolean ataqueBotAguardandoEntradaHorda = false;
    private boolean aguardandoEscolhaMelhoria = false;
    private boolean finalizarTurnoAposEscolhaMelhoria = false;
    private boolean heroiAtacando = false;
    private int passivasPendentes;
    private int ataquesBotEmAnimacao;
    private int armaduraHeroiPendenteTurnoBot;
    /**
     * Reforço: bônus somado ao dano/cura/defesa de cada carta jogada depois dele, até o fim do
     * turno do jogador (efeito da carta, já com o nível). Dois Reforços no turno somam.
     */
    private int bonusEfeitoReforcoTurno;
    private int armaduraHeroiAplicadaTurnoBot;
    private int cartasJogadasTurnoJogador;
    private AcaoCartaPendente acaoCartaEmExecucao;
    private final ReflexosPendentes reflexosPendentes = new ReflexosPendentes();
    /** Pausa entre o fim do efeito da carta e o dano devolvido (dá tempo de ver a cura). */
    private static final long PAUSA_ANTES_REFLEXO_MS = 450L;
    private static final long PAUSA_DEPOIS_REFLEXO_MS = 350L;
    private boolean aguardandoFimAtaquesBot;
    private List<CartaBase> botsAcaoTurno = new ArrayList<>();
    private int indiceBotAcaoTurno;

    public interface RegraCampo {
        boolean podeJogarArmadura();
    }

    public interface MaoListener {
        void aoMaoAlterada(boolean animar);

        default void aoManaHeroiAlterada(int manaAtual) {
        }

        default void aoGarantirSlotsMao(int quantidade) {
        }

        default void aoCartasCompradas(List<CartaBase> cartasCompradas) {
        }

        /** O turno acabou e a mão inteira vai para o descarte agora. */
        default void aoDescartarMao() {
        }

        /** A pilha de compra ou a de descarte mudou (contadores da partida). */
        default void aoPilhasAlteradas() {
        }
    }

    /** Cópia das cartas na pilha de compra. */
    public List<String> getCartasPilhaCompra() {
        return new ArrayList<>(cartasCompra);
    }

    /** Cópia das cartas na pilha de descarte. */
    public List<String> getCartasPilhaDescarte() {
        return new ArrayList<>(cartasUsadas);
    }

    private void notificarPilhas() {
        if (maoListener != null) {
            maoListener.aoPilhasAlteradas();
        }
    }

    public interface ResultadoListener {
        void aoResultado(boolean vitoria);
    }

    public interface HordaListener {
        boolean aoWaveConcluida();

        default boolean aoFileiraFrenteConcluida() {
            return false;
        }
    }

    public interface MoedaListener {
        void aoMoedaGanha(CartaBase carta);
    }

    public interface VidaHeroiListener {
        int aoDanoHeroi(int dano);

        boolean heroiVivo();
    }

    public interface EstadoInteracaoListener {
        void aoEstadoInteracaoAlterado(boolean jogadorPodeAgir);
    }

    public interface DropCartaListener {
        void aoDropCartaBot(CartaBase bot, String nomeCarta, Runnable onComplete);
    }

    public GameControllerNovo(Context context, Animacao animacao, CartaBase heroiJogador,
                              List<CartaBase> maoJogador, List<CartaBase> inimigos,
                              List<String> cartasCompra) {
        this(context, animacao, heroiJogador, maoJogador, inimigos, cartasCompra, null, null);
    }

    public GameControllerNovo(Context context, Animacao animacao, CartaBase heroiJogador,
                              List<CartaBase> maoJogador, List<CartaBase> inimigos,
                              List<String> cartasCompra, RegraCampo regraCampo) {
        this(context, animacao, heroiJogador, maoJogador, inimigos, cartasCompra, regraCampo, null);
    }

    public GameControllerNovo(Context context, Animacao animacao, CartaBase heroiJogador,
                              List<CartaBase> maoJogador, List<CartaBase> inimigos,
                              List<String> cartasCompra, RegraCampo regraCampo,
                              MaoListener maoListener) {
        this(context, animacao, heroiJogador, maoJogador, inimigos, cartasCompra, regraCampo, maoListener, null);
    }

    public GameControllerNovo(Context context, Animacao animacao, CartaBase heroiJogador,
                              List<CartaBase> maoJogador, List<CartaBase> inimigos,
                              List<String> cartasCompra, RegraCampo regraCampo,
                              MaoListener maoListener, ResultadoListener resultadoListener) {
        this(context, animacao, heroiJogador, maoJogador, inimigos, cartasCompra, regraCampo, maoListener, null, resultadoListener);
    }

    public GameControllerNovo(Context context, Animacao animacao, CartaBase heroiJogador,
                              List<CartaBase> maoJogador, List<CartaBase> inimigos,
                              List<String> cartasCompra, RegraCampo regraCampo,
                              MaoListener maoListener, HordaListener hordaListener,
                              ResultadoListener resultadoListener) {
        this(context, animacao, heroiJogador, maoJogador, inimigos, cartasCompra, regraCampo,
                maoListener, hordaListener, resultadoListener, null);
    }

    public GameControllerNovo(Context context, Animacao animacao, CartaBase heroiJogador,
                              List<CartaBase> maoJogador, List<CartaBase> inimigos,
                              List<String> cartasCompra, RegraCampo regraCampo,
                              MaoListener maoListener, HordaListener hordaListener,
                              ResultadoListener resultadoListener, MoedaListener moedaListener) {
        this(context, animacao, heroiJogador, maoJogador, inimigos, cartasCompra, regraCampo,
                maoListener, hordaListener, resultadoListener, moedaListener, null);
    }

    public GameControllerNovo(Context context, Animacao animacao, CartaBase heroiJogador,
                              List<CartaBase> maoJogador, List<CartaBase> inimigos,
                              List<String> cartasCompra, RegraCampo regraCampo,
                              MaoListener maoListener, HordaListener hordaListener,
                              ResultadoListener resultadoListener, MoedaListener moedaListener,
                              VidaHeroiListener vidaHeroiListener) {
        this.context = context;
        this.animacao = animacao;
        this.heroiJogador = heroiJogador;
        this.maoJogador = maoJogador;
        this.inimigos = inimigos;
        this.cartasCompra = cartasCompra;
        this.regraCampo = regraCampo;
        this.maoListener = maoListener;
        this.hordaListener = hordaListener;
        this.resultadoListener = resultadoListener;
        this.moedaListener = moedaListener;
        this.vidaHeroiListener = vidaHeroiListener;
        this.manaMaximaHeroi = Math.max(Math.max(0, heroiJogador.mana), menorCustoMaoInicial());
        this.nivelPartida = GerenciadorNivelBot.getNivelSelecionado(context);
        this.encontroNivel = new EncontroNivel(nivelPartida);
        this.passivaNova = new PassivaNova(animacao, estadoCombate);
        this.passivaNova.setMorteCartaListener(this::notificarMoedaInimigoDestruido);
        this.passivaNova.setEfeitosMinionListener(new PassivaNova.EfeitosMinionListener() {
            @Override
            public boolean curaViraDano(int cura) {
                return inverterCuraOuEscudo(cura, Collections.emptyList());
            }

            @Override
            public void aoDanoRefletido(CartaBase origem, int dano) {
                if (acaoCartaEmExecucao != null) {
                    // A carta ainda está fazendo efeito: o minion só devolve quando ela terminar.
                    reflexosPendentes.registrarReflexo(origem, dano);
                } else {
                    devolverDanoAoJogador(dano);
                }
            }

            @Override
            public void aoPoluidorFerido(CartaBase origem) {
                reflexosPendentes.registrarPoluicao(origem);
                // Dano fora de uma carta: não há fim de efeito para esperar.
                if (acaoCartaEmExecucao == null) poluirDeck(Collections.emptyList());
            }
        });
        for (String nomeCarta : cartasCompra) {
            registrarCopiaDisponivel(nomeCarta);
        }
        // Talentos equipados no baralho (aba Coleção) valem para todas as cópias da carta.
        for (CartaBase carta : maoJogador) {
            aplicarTalentoVisual(carta);
        }
    }

    public void iniciar() {
        if (partidaEncerrada) {
            return;
        }

        turnoJogador = true;
        botAtacando = false;
        cartasJogadasTurnoJogador = 0;
        removerArmaduraHeroiTurnoBot();

        if (primeiroTurnoJogador) {
            primeiroTurnoJogador = false;
        } else if (aoIniciarTurnoJogador != null) {
            // Com a escolha de talento no início do turno, as cartas só são compradas depois dela.
            compraTurnoAposTalento = true;
        } else {
            comprarCartasDoTurno();
        }

        resetarManaHeroi();
        mostrarTurno(true);
        if (animacao != null && !entradaHordaPendente) {
            animacao.iniciarMovimentoBotParado(inimigos);
        }
        atualizarVisualAcoesBots();
        notificarEstadoInteracao();
        if (aoIniciarTurnoJogador != null) {
            aoIniciarTurnoJogador.run();
        }
    }

    /** Chamado no começo de cada turno do jogador (inclusive o primeiro). */
    private Runnable aoIniciarTurnoJogador;

    public void setAoIniciarTurnoJogador(Runnable listener) {
        aoIniciarTurnoJogador = listener;
    }

    /** Segura o turno do jogador enquanto ele escolhe o talento do turno. */
    public void bloquearParaEscolhaTalento() {
        aguardandoEscolhaMelhoria = true;
        mostrarTurno(turnoJogador);
        notificarEstadoInteracao();
    }

    private boolean compraTurnoAposTalento;

    private void comprarCartasDoTurno() {
        List<CartaBase> cartasCompradas = comprarCartasAteCompletarMao();
        if (!cartasCompradas.isEmpty() && maoListener != null) {
            maoListener.aoCartasCompradas(cartasCompradas);
        }
    }

    /** Libera o turno depois da escolha do talento (e só então compra as cartas do turno). */
    public void liberarEscolhaTalento() {
        if (compraTurnoAposTalento) {
            compraTurnoAposTalento = false;
            if (!partidaEncerrada) {
                comprarCartasDoTurno();
            }
        }
        resolverDepoisEscolhaMelhoria(Collections.emptyList());
    }

    public Baralho.TalentoDados getTalentoDaCarta(CartaBase carta) {
        return getTalentoCarta(carta);
    }

    public void bloquearEntradaHorda() {
        entradaHordaPendente = true;
        mostrarTurno(turnoJogador);
        notificarEstadoInteracao();
    }

    public void liberarEntradaHorda() {
        if (!entradaHordaPendente) {
            return;
        }

        entradaHordaPendente = false;
        mostrarTurno(turnoJogador);
        if (!botAtacando) {
            atualizarVisualAcoesBots();
        }
        notificarEstadoInteracao();
        processarProximaAcaoCarta();
        if (ataqueBotAguardandoEntradaHorda && !partidaEncerrada) {
            ataqueBotAguardandoEntradaHorda = false;
            handler.post(this::iniciarAtaquesBot);
        } else if (!turnoJogador && !botAtacando && !partidaEncerrada) {
            handler.post(this::iniciarAtaquesBot);
        }
    }

    public void setEstadoInteracaoListener(EstadoInteracaoListener estadoInteracaoListener) {
        this.estadoInteracaoListener = estadoInteracaoListener;
        notificarEstadoInteracao();
    }

    public void setDropCartaListener(DropCartaListener dropCartaListener) {
        this.dropCartaListener = dropCartaListener;
    }

    /** É o turno do jogador (mesmo com o efeito de uma carta ainda na tela). */
    public boolean vezDoJogador() {
        return turnoJogador && !partidaEncerrada;
    }

    public boolean jogadorPodeAgir() {
        return turnoJogador
                && !partidaEncerrada
                && !botAtacando
                && !heroiAtacando
                && !entradaHordaPendente
                && !aguardandoEscolhaMelhoria
                && passivasPendentes <= 0;
    }

    public void atualizarAcoesBots() {
        if (botAtacando) {
            return;
        }
        atualizarVisualAcoesBots();
    }

    public void atualizarTurnoVisual() {
        mostrarTurno(turnoJogador);
    }

    public void liberarAguardandoEscolhaSemAtualizarMao() {
        aguardandoEscolhaMelhoria = false;
        finalizarTurnoAposEscolhaMelhoria = false;
        mostrarTurno(turnoJogador);
        notificarEstadoInteracao();
    }

    public CartaBase adicionarCartaEscolhidaNaMao(String nomeCarta) {
        if (nomeCarta == null || nomeCarta.trim().isEmpty()) {
            return null;
        }

        CartaBase slotLivre = getSlotMaoLivre();
        if (slotLivre == null) {
            garantirSlotsMao(maoJogador.size() + 1);
            slotLivre = getSlotMaoLivre();
        }

        if (slotLivre == null) {
            return null;
        }

        registrarCartaDesbloqueadaMelhoria(nomeCarta);
        configurarCartaPartida(slotLivre, nomeCarta);
        if (maoListener != null) {
            maoListener.aoCartasCompradas(Collections.singletonList(slotLivre));
        }
        return slotLivre;
    }

    public static class CopiaCartaTalento {
        public final String id;
        public final String nome;

        CopiaCartaTalento(String id, String nome) {
            this.id = id;
            this.nome = nome;
        }
    }

    public List<CopiaCartaTalento> getCopiasCartasDeckJogador() {
        List<CopiaCartaTalento> copias = new ArrayList<>();
        for (CartaBase carta : maoJogador) {
            if (cartaDisponivel(carta) && !"heroi".equals(carta.tipo) && !ehCartaEfemera(carta.nome)) {
                garantirIdCopiaDeck(carta);
                copias.add(new CopiaCartaTalento(carta.idCopiaDeck, carta.nome));
            }
        }
        for (Map.Entry<String, Deque<String>> entrada : copiasDisponiveisPorNome.entrySet()) {
            for (String id : entrada.getValue()) {
                copias.add(new CopiaCartaTalento(id, entrada.getKey()));
            }
        }
        return copias;
    }

    /** Carta de uma pilha (compra ou descarte) com o talento que ela leva nesta partida (null = nenhum). */
    public static class CartaPilha {
        public final String nome;
        public final Baralho.TalentoDados talento;

        CartaPilha(String nome, Baralho.TalentoDados talento) {
            this.nome = nome;
            this.talento = talento;
        }
    }

    /**
     * Cartas da pilha com os talentos. As cópias fora da mão ficam numa fila por nome: as primeiras
     * (tantas quantas há na compra) estão na compra e o resto no descarte, porque o descarte entra no
     * fim da fila e só volta para a compra quando ela acaba.
     */
    public List<CartaPilha> getCartasPilhaComTalento(boolean compra) {
        Map<String, Integer> naCompra = new HashMap<>();
        for (String nome : cartasCompra) {
            naCompra.merge(normalizarNomePilha(nome), 1, Integer::sum);
        }
        Map<String, Integer> usadosPorNome = new HashMap<>();
        List<CartaPilha> resultado = new ArrayList<>();
        for (String nome : compra ? cartasCompra : cartasUsadas) {
            String chave = normalizarNomePilha(nome);
            int usados = usadosPorNome.merge(chave, 1, Integer::sum) - 1;
            int posicao = compra ? usados : naCompra.getOrDefault(chave, 0) + usados;
            String id = null;
            Deque<String> copias = copiasDisponiveisPorNome.get(chave);
            if (copias != null && posicao < copias.size()) {
                int i = 0;
                for (String idCopia : copias) {
                    if (i++ == posicao) {
                        id = idCopia;
                        break;
                    }
                }
            }
            Baralho.TalentoDados talento = id != null ? talentosPorCopiaDeck.get(id) : null;
            if (talento == null && !ehCartaEfemera(chave)) {
                talento = com.games.herti.Ferramentas.Progresso.getTalentoEquipado(chave);
            }
            resultado.add(new CartaPilha(nome, talento));
        }
        return resultado;
    }

    private static String normalizarNomePilha(String nome) {
        return nome == null ? "" : nome.trim().toLowerCase(Locale.ROOT);
    }

    /** A cópia já ganhou um talento nesta partida? */
    public boolean copiaTemTalentoPartida(String idCopiaDeck) {
        return idCopiaDeck != null && talentosPorCopiaDeck.containsKey(idCopiaDeck);
    }

    /** A carta tem talento equipado fora da partida (aba do deck)? */
    public static boolean temTalentoEquipado(String nomeCarta) {
        return com.games.herti.Ferramentas.Progresso.getTalentoEquipado(nomeCarta) != null;
    }

    public void aplicarTalentoNaCarta(String idCopiaDeck, Baralho.TalentoDados talento) {
        if (talento == null || idCopiaDeck == null || idCopiaDeck.trim().isEmpty()) {
            return;
        }
        talentosPorCopiaDeck.put(idCopiaDeck, talento);
        for (CartaBase carta : maoJogador) {
            aplicarTalentoVisual(carta);
        }
        notificarEstadoManaMao();
    }

    public void aplicarTalentoVisual(CartaBase carta) {
        if (!cartaDisponivel(carta) || "heroi".equals(carta.tipo)) {
            return;
        }

        carta.mana = Math.max(0, Baralho.buscarPorNome(carta.nome).mana);
        Baralho.TalentoDados talento = getTalentoCarta(carta);
        if (talento != null) {
            aplicarEfeitoTalento(carta, talento);
            Suporte.mostrarTalento(carta, talento);
        }

        Tipo.atualizarMana(carta);
    }

    public void resolverDepoisEscolhaMelhoria(List<CartaBase> cartasCompradas) {
        aguardandoEscolhaMelhoria = false;
        mostrarTurno(turnoJogador);
        notificarEstadoInteracao();

        if (partidaEncerrada || botAtacando || !turnoJogador) {
            return;
        }

        if (finalizarTurnoAposEscolhaMelhoria) {
            finalizarTurnoAposEscolhaMelhoria = false;
            finalizarTurnoJogador();
            return;
        }

        notificarMaoAlterada(true);
    }

    public void finalizarPartidaAposEscolhaMelhoria(List<CartaBase> cartasCompradas) {
        aguardandoEscolhaMelhoria = false;
        finalizarTurnoAposEscolhaMelhoria = false;
        if (partidaEncerrada) {
            return;
        }
        notificarEstadoInteracao();

        finalizarPartidaComVitoria();
    }

    private void registrarCartaDesbloqueadaMelhoria(String nomeCarta) {
        if (nomeCarta == null || nomeCarta.trim().isEmpty()) {
            return;
        }

        String nomeNormalizado = nomeCarta.trim().toLowerCase(Locale.ROOT);
        if (ehCartaEfemera(nomeNormalizado) || "heroi".equals(Baralho.buscarPorNome(nomeNormalizado).tipo)) {
            return;
        }

        cartasDesbloqueadasMelhoria.add(nomeNormalizado);
    }

    public void limparEstadoLogicoHorda() {
        estadoCombate.limparTudo();
        inimigosComMoedaNotificada.clear();
        passivaNova.limparDestruicoesVisuaisPendentes();
    }

    public void parar() {
        handler.removeCallbacksAndMessages(null);
        if (maoBotVisual != null) {
            maoBotVisual.setOnEntradaCartaConcluida(null);
            maoBotVisual.cancelarEntradasPendentes();
        }
        filaAcoesCarta.clear();
        acaoCartaEmExecucao = null;
        reflexosPendentes.limpar();
        if (animacao != null) {
            animacao.limparBuffDefesaMagia();
        }
    }

    public boolean jogarCarta(int indiceMao) {
        return jogarCarta(indiceMao, Float.NaN, Float.NaN);
    }

    public boolean jogarCarta(int indiceMao, float origemHitX, float origemHitY) {
        return jogarCarta(indiceMao, origemHitX, origemHitY, true, false);
    }

    /** A carta da mão neste índice precisa de alvo (flecha de mira)? */
    public boolean cartaExigeAlvo(int indiceMao) {
        return indiceMao >= 0 && indiceMao < maoJogador.size()
                && maoJogador.get(indiceMao) != null
                && Baralho.exigeAlvo(maoJogador.get(indiceMao).nome);
    }

    /** Alvo válido para cartas de alvo único: unidade inimiga viva e visível no campo. */
    public boolean alvoValidoParaCarta(CartaBase alvo) {
        if (alvo == null || !inimigos.contains(alvo) || !estadoCombate.cartaVivaLogica(alvo)) {
            return false;
        }
        View viewAlvo = alvo.view(CartaBase.VIEW_CARTA);
        return viewAlvo != null && viewAlvo.getVisibility() == View.VISIBLE && viewAlvo.isAttachedToWindow();
    }

    /**
     * Joga uma carta de alvo único no alvo escolhido. Se o alvo não for válido,
     * nada é jogado (sem gastar mana) e retorna false.
     */
    public boolean jogarCartaNoAlvo(int indiceMao, float origemHitX, float origemHitY, CartaBase alvo) {
        if (!cartaExigeAlvo(indiceMao) || !alvoValidoParaCarta(alvo)) {
            return false;
        }
        alvoJogadaPendente = alvo;
        try {
            return jogarCarta(indiceMao, origemHitX, origemHitY, true, false);
        } finally {
            alvoJogadaPendente = null;
        }
    }

    public boolean jogarCarta(int indiceMao, float origemHitX, float origemHitY,
                              boolean descartarAoJogar, boolean ignorarLimiteArmadura) {
        if (partidaEncerrada || botAtacando || heroiAtacando
                || aguardandoEscolhaMelhoria || !turnoJogador
                || indiceMao < 0 || indiceMao >= maoJogador.size()) {
            return false;
        }

        if (cancelarJogarCartaSeWaveJaLimpa()) {
            return false;
        }

        CartaBase carta = maoJogador.get(indiceMao);
        if (!cartaAtiva(carta)) {
            return false;
        }

        if (!temManaParaJogar(carta, ignorarLimiteArmadura)) {
            return false;
        }

        // Cartas de alvo único só são jogadas pela flecha de mira, com alvo válido.
        CartaBase alvoSelecionado = alvoJogadaPendente;
        if (Baralho.exigeAlvo(carta.nome) && !alvoValidoParaCarta(alvoSelecionado)) {
            return false;
        }

        String nomeCartaUsada = carta.nome;
        View visualCarta = carta.view(CartaBase.VIEW_CARTA);
        if (visualCarta != null && (!Float.isFinite(origemHitX) || !Float.isFinite(origemHitY))) {
            origemHitX = visualCarta.getX() + visualCarta.getWidth() / 2f;
            origemHitY = visualCarta.getY() + visualCarta.getHeight() / 2f;
        }
        Baralho.TalentoDados talentoCartaUsada = getTalentoCarta(carta);
        CartaBase cartaEfeito = criarCopiaCartaParaEfeito(carta);
        cartaEfeito.alvoSelecionado = Baralho.exigeAlvo(carta.nome) ? alvoSelecionado : null;
        cartaEfeito.manaHeroiAntesDeAtivar = heroiJogador != null
                ? Math.max(0, heroiJogador.mana)
                : 0;
        // Lua: multiplica pela mana antes dos bônus de turno, que somam uma vez só (como nas outras cartas).
        cartaEfeito.dano = Baralho.danoPorMana(carta.nome, cartaEfeito.dano, cartaEfeito.manaHeroiAntesDeAtivar);
        int bonusEfeitoVeigarA = Math.max(0, carta.bonusEfeitoVeigarA);
        // Mana Pura e Reforço: o efeito é mana/compra (fora da escala 10×), então a Bênção soma 1/10.
        int bonusDanoVeigarA = Baralho.buscarPorNome(carta.nome).temLimiteUsos()
                ? bonusEfeitoVeigarA / Baralho.ESCALA : bonusEfeitoVeigarA;
        cartaEfeito.dano += bonusDanoVeigarA;
        cartaEfeito.armadura += bonusEfeitoVeigarA;
        carta.bonusEfeitoVeigarA = 0;
        aplicarBonusReforco(cartaEfeito);
        if (animacao != null) {
            animacao.removerBuffMaoVeigarA(carta.view(CartaBase.VIEW_CARTA));
        }
        int custoCartaUsada = custoMana(carta);
        com.games.herti.Ferramentas.Sons.tocar(com.games.herti.Ferramentas.Sons.CARTA_JOGAR);
        consumirMana(custoCartaUsada);
        List<CartaBase> alvosSemAcao = getAlvosSemAcao(cartaEfeito);
        aplicarEfeitoDefensivoCarta(cartaEfeito, alvosSemAcao);
        int cartasJogadasAntesDaCarta = cartasJogadasTurnoJogador;
        cartasJogadasTurnoJogador += ehTalentoDuplicaEfeito(talentoCartaUsada) ? 2 : 1;

        // Carta com usos limitados: vai ao descarte com 1 uso a menos; no último uso some da partida.
        boolean ultimoUso = consumirUsoCarta(nomeCartaUsada);
        if (descartarAoJogar && !ehCartaDestruidaAoJogar(nomeCartaUsada) && !ultimoUso) {
            descartarCarta(carta);
        }
        limparSlotMao(carta);
        List<CartaBase> cartasCompradas = comprarCartasAoAtivar(
                nomeCartaUsada,
                cartaEfeito.dano,
                talentoCartaUsada
        );
        filaAcoesCarta.addLast(new AcaoCartaPendente(
                cartaEfeito,
                nomeCartaUsada,
                talentoCartaUsada,
                custoCartaUsada,
                cartasJogadasAntesDaCarta,
                origemHitX,
                origemHitY,
                !cartasCompradas.isEmpty()
        ));
        if (!cartasCompradas.isEmpty() && maoListener != null) {
            maoListener.aoCartasCompradas(cartasCompradas);
        } else {
            notificarMaoAlterada(true);
        }
        processarProximaAcaoCarta();
        return true;
    }

    // ===================== Modo dev: testar animação de carta =====================

    private final java.util.Map<CartaBase, Integer> devVidaInicial = new java.util.WeakHashMap<>();

    /**
     * Modo desenvolvedor: joga o efeito da carta {@code nome} como se viesse da mão (sem custo e
     * sem precisar tê-la), para gravar as animações. Antes, devolve a vida dos inimigos ao valor
     * em que estavam no primeiro teste, para ninguém morrer entre gravações.
     */
    public boolean devTestarCarta(String nome) {
        if (!com.games.herti.Ferramentas.Progresso.modoDev() || nome == null || partidaEncerrada
                || !turnoJogador || botAtacando || acaoCartaEmExecucao != null) {
            return false;
        }
        CartaBase doadora = null;
        for (CartaBase c : maoJogador) {
            if (c != null) {
                doadora = c;
                break;
            }
        }
        if (doadora == null) return false;
        CartaBase alvo = null;
        for (CartaBase inimigo : inimigos) {
            if (inimigo == null || !estadoCombate.cartaVivaLogica(inimigo)) continue;
            Integer vida = devVidaInicial.get(inimigo);
            if (vida == null) {
                devVidaInicial.put(inimigo, inimigo.vida);
            } else if (inimigo.vida != vida) {
                inimigo.vida = vida;
                if (inimigo.txt(CartaBase.TXT_PODER) != null) {
                    inimigo.txt(CartaBase.TXT_PODER).setText(String.valueOf(vida));
                    com.games.herti.Ferramentas.BarraVidaView.atualizar(inimigo.txt(CartaBase.TXT_PODER), vida);
                }
            }
            if (alvo == null && alvoValidoParaCarta(inimigo)) alvo = inimigo;
        }
        CartaBase efeito = criarCopiaCartaParaEfeito(doadora);
        efeito.nome = nome;
        // Dano fixo e baixo no teste: ninguém morre e as cartas de área sempre têm vários alvos.
        efeito.dano = 10;
        efeito.armadura = Baralho.buscarPorNome(nome).armadura;
        efeito.alvoSelecionado = Baralho.exigeAlvo(nome) ? alvo : null;
        efeito.manaHeroiAntesDeAtivar = heroiJogador != null ? Math.max(0, heroiJogador.mana) : 0;
        // Origem como numa jogada de verdade: o centro de uma carta da mão.
        View visual = doadora.view(CartaBase.VIEW_CARTA);
        float ox = visual != null ? visual.getX() + visual.getWidth() / 2f : Float.NaN;
        float oy = visual != null ? visual.getY() + visual.getHeight() / 2f : Float.NaN;
        filaAcoesCarta.addLast(new AcaoCartaPendente(efeito, nome, null, 0, 0, ox, oy, false, false, false));
        processarProximaAcaoCarta();
        return true;
    }

    private void processarProximaAcaoCarta() {
        if (acaoCartaEmExecucao != null || filaAcoesCarta.isEmpty()
                || partidaEncerrada || botAtacando || entradaHordaPendente
                || aguardandoEscolhaMelhoria || !turnoJogador) {
            return;
        }

        AcaoCartaPendente acao = filaAcoesCarta.removeFirst();
        acaoCartaEmExecucao = acao;
        if (acao.aplicarDefesaAoIniciar) {
            aplicarEfeitoDefensivoCarta(acao.cartaEfeito, Collections.emptyList());
        }
        if (!passivaNova.temHabilidade(acao.cartaEfeito)) {
            if (ehTalentoDuplicaEfeito(acao.talento) && !partidaEncerrada) {
                enfileirarCopiaTalento(acao);
            }
            finalizarAcaoCarta(acao);
            return;
        }

        passivasPendentes += 1;
        mostrarTurno(turnoJogador);
        notificarEstadoInteracao();

        boolean passivaAtivada = passivaNova.aoJogarCarta(
                acao.cartaEfeito,
                heroiJogador,
                inimigos,
                criarMaoContextoPassiva(null),
                context,
                null,
                criarCallbackFimEfeitoCarta(acao),
                criarCallbackTalentoAbate(acao.talento, acao.custoMana, acao.manaRecuperadaPorTalento),
                acao.cartasJogadasAntesNoTurno,
                acao.origemHitX,
                acao.origemHitY
        );
        if (!passivaAtivada) {
            finalizarAcaoCarta(acao);
        }
    }

    private void finalizarAcaoCarta(AcaoCartaPendente acao) {
        if (acao == null || acao.finalizada) {
            return;
        }

        acao.finalizada = true;
        if (acao.copiaPendente) {
            // Efeito duplicado por talento: os minions só reagem depois da cópia.
            encerrarEfeitoCarta(acao);
        } else {
            reagirMinions(acao, () -> encerrarEfeitoCarta(acao));
        }
    }

    /**
     * Reação dos minions à carta, sempre depois de ela fazer todo o efeito (dano, cura, ações
     * removidas): primeiro a armadura de fogo (minion 2) devolve o dano, depois o minion 3 polui o deck
     * se perdeu vida e, por fim, os efeitos "a cada carta jogada" (minions 5 e 6).
     */
    private void reagirMinions(AcaoCartaPendente acao, Runnable aoTerminar) {
        int reflexo = partidaEncerrada ? 0 : reflexosPendentes.resolver();
        Runnable efeitosPorCarta = () -> {
            poluirDeck(getAlvosSemAcao(null));
            if (acao.jogadaDaMao) {
                aplicarEfeitosMinionAoJogarCarta(getAlvosSemAcao(null));
            }
            aoTerminar.run();
        };
        if (reflexo <= 0) {
            efeitosPorCarta.run();
            return;
        }
        if (animacao == null) {
            devolverDanoAoJogador(reflexo);
            efeitosPorCarta.run();
            return;
        }
        handler.postDelayed(() -> {
            devolverDanoAoJogador(reflexo);
            handler.postDelayed(efeitosPorCarta,
                    com.games.herti.Ferramentas.RelogioAnim.ms(PAUSA_DEPOIS_REFLEXO_MS));
        }, com.games.herti.Ferramentas.RelogioAnim.ms(PAUSA_ANTES_REFLEXO_MS));
    }

    /** O dano devolvido é um dano normal: a armadura do jogador absorve antes da vida. */
    private void devolverDanoAoJogador(int dano) {
        if (dano > 0 && !partidaEncerrada && heroiJogador != null) {
            aplicarDanoConfrontoHeroi(dano);
        }
    }

    private void encerrarEfeitoCarta(AcaoCartaPendente acao) {
        if (passivaNova.temHabilidade(acao.cartaEfeito)) {
            passivasPendentes = Math.max(0, passivasPendentes - 1);
        }
        if (acao.consomeOrbeMagia) {
            resolverMagiasDepoisDaCarta(() -> concluirFinalizacaoAcaoCarta(acao));
        } else {
            concluirFinalizacaoAcaoCarta(acao);
        }
    }

    private void concluirFinalizacaoAcaoCarta(AcaoCartaPendente acao) {
        acaoCartaEmExecucao = null;
        mostrarTurno(turnoJogador);
        notificarEstadoInteracao();
        atualizarManaHeroi();

        resolverDepoisDeJogarCarta(Collections.emptyList(), !acao.compraAnimada);
        if (partidaEncerrada) {
            filaAcoesCarta.clear();
            return;
        }
        processarProximaAcaoCarta();
    }

    private void resolverMagiasDepoisDaCarta(Runnable onComplete) {
        List<CartaBase> magiasAtivas = new ArrayList<>();
        for (CartaBase inimigo : inimigos) {
            if (estaNaFileiraAtiva(inimigo)
                    && cartaDisponivel(inimigo)
                    && !inimigo.ehApoioInimigo()
                    && !inimigo.acaoCancelada
                    && AcoesBot.tem(inimigo, HabilidadeUnidade.MAGIA)) {
                magiasAtivas.add(inimigo);
            }
        }
        resolverProximaMagiaDepoisDaCarta(magiasAtivas, 0, onComplete);
    }

    private void resolverProximaMagiaDepoisDaCarta(List<CartaBase> magiasAtivas, int indice,
                                                    Runnable onComplete) {
        if (indice >= magiasAtivas.size()) {
            if (onComplete != null) onComplete.run();
            return;
        }

        CartaBase bot = magiasAtivas.get(indice);
        if (!cartaDisponivel(bot) || !AcoesBot.tem(bot, HabilidadeUnidade.MAGIA)) {
            resolverProximaMagiaDepoisDaCarta(magiasAtivas, indice + 1, onComplete);
            return;
        }

        consumirOrbeMagia(bot,
                () -> resolverProximaMagiaDepoisDaCarta(magiasAtivas, indice + 1, onComplete));
    }

    private void consumirOrbeMagia(CartaBase bot, Runnable onComplete) {
        bot.orbesMagiaRestantes = Math.max(0, bot.orbesMagiaRestantes - 1);
        Suporte.removerOrbeAcaoMagia(bot, () -> {
            if (bot.orbesMagiaRestantes > 0) {
                if (onComplete != null) onComplete.run();
                return;
            }

            executarMagiaBot(bot, () -> {
                avancarHabilidadeUnidade(bot);
                if (!botAtacando) {
                    atualizarVisualAcaoBot(bot);
                }
                if (onComplete != null) onComplete.run();
            });
        });
    }

    private void executarMagiaBot(CartaBase bot, Runnable onComplete) {
        int danoMagia = Math.max(0, bot != null ? bot.dano : 0);
        Runnable aplicarDano = () -> {
            aplicarDanoConfrontoHeroi(danoMagia);
            verificarFimPartida();
        };

        if (animacao == null) {
            aplicarDano.run();
            if (onComplete != null && !partidaEncerrada) onComplete.run();
            return;
        }

        com.games.herti.Ferramentas.Sons.tocar(com.games.herti.Ferramentas.Sons.MAGIA_BOT);
        animacao.animMagiaBot(bot, heroiJogador, aplicarDano, () -> {
            if (onComplete != null && !partidaEncerrada) onComplete.run();
        });
    }

    public boolean devePassarTurnoAutomaticamente(boolean existeCompraDisponivel) {
        return turnoJogador
                && !partidaEncerrada
                && !botAtacando
                && !heroiAtacando
                && !entradaHordaPendente
                && !aguardandoEscolhaMelhoria
                && passivasPendentes <= 0
                && acaoCartaEmExecucao == null
                && filaAcoesCarta.isEmpty()
                && !existeCartaJogavel()
                && !existeCompraDisponivel;
    }

    private void aplicarDanoConfrontoHeroi(int dano) {
        int danoBruto = Math.max(0, dano);
        if (danoBruto <= 0) {
            return;
        }

        // Orbes podem causar dano no turno do jogador, antes do turno dos bots ativar a armadura pendente.
        aplicarArmaduraHeroiTurnoBot();
        int danoBloqueado = Math.min(Math.max(0, heroiJogador.defesaBotAtual), danoBruto);
        if (danoBloqueado > 0) {
            heroiJogador.defesaBotAtual = Math.max(0, heroiJogador.defesaBotAtual - danoBloqueado);
            armaduraHeroiAplicadaTurnoBot = Math.max(0, armaduraHeroiAplicadaTurnoBot - danoBloqueado);
            atualizarVisualArmaduraHeroi();
        }

        int danoVida = Math.max(0, danoBruto - danoBloqueado);
        if (danoVida <= 0) {
            return;
        }

        if (vidaHeroiListener != null) {
            vidaHeroiListener.aoDanoHeroi(danoVida);
        }
        if (animacao != null) {
            animacao.animText(heroiJogador, danoVida, "vermelho", null, false);
        }
    }

    private int getPoderAtaqueConfronto(CartaBase carta) {
        return Math.max(0, carta != null ? carta.dano : 0);
    }

    private boolean cancelarJogarCartaSeWaveJaLimpa() {
        if (entradaHordaPendente
                || acaoCartaEmExecucao != null
                || passivasPendentes > 0
                || passivaNova.temDestruicoesVisuaisPendentes()) {
            return false;
        }

        if (!estadoCombate.hordaDestruidaLogica(inimigos)) {
            return false;
        }

        verificarFimPartida();
        return true;
    }

    public static void configurarCarta(Context context, CartaBase carta, String nomeCarta) {
        carta.nome = nomeCarta.trim().toLowerCase(Locale.ROOT);
        carta.cemiterio = false;
        carta.aguardandoEntradaHorda = false;
        carta.noBaralho = false;
        carta.ataque = false;
        carta.botAcaoAtaque = false;
        carta.botAtaqueVerdadeiro = false;
        carta.ataqueDesarmado = false;
        carta.acaoCancelada = false;
        carta.botAcaoAtual = "";
        carta.habilidadeUnidade = HabilidadeUnidade.SEM_ACAO.getId();
        carta.habilidadesUnidade.clear();
        carta.habilidadesUnidade.add(HabilidadeUnidade.SEM_ACAO.getId());
        carta.indiceHabilidadeUnidade = 0;
        carta.acoesTurno.clear();
        carta.congelada = false;
        carta.orbesMagiaRestantes = -1;
        carta.bonusEfeitoVeigarA = 0;
        carta.usosRestantes = -1;
        carta.defesaBotAtual = 0;
        carta.defesaBotPlanejada = 0;
        carta.talento = "";
        carta.imgView.clearColorFilter();
        View viewCarta = carta.view(CartaBase.VIEW_CARTA);
        viewCarta.setVisibility(View.VISIBLE);
        viewCarta.setAlpha(1f);
        viewCarta.setScaleX(1f);
        viewCarta.setScaleY(1f);
        Suporte.resetarAnimUso(carta);
        Suporte.ocultarAcaoBot(carta);

        Tipo.imagemCarta(carta, context, true);
        carta.orbesMagiaRestantes = HabilidadeUnidade.fromId(carta.habilidadeUnidade)
                == HabilidadeUnidade.MAGIA ? QTD_ORBES_MAGIA : -1;
        Suporte.configRuna(
                carta.view(CartaBase.VIEW_TIPO),
                carta.view(CartaBase.VIEW_COOLDOWN),
                carta.view(CartaBase.VIEW_PODER),
                carta.tipo,
                false,
                carta.view(CartaBase.VIEW_MANA),
                carta.nome
        );
        // Unidades inimigas: barra de vida "atual/máximo" acima da carta no lugar do círculo de vida.
        com.games.herti.Ferramentas.BarraVidaView.configurar(carta);
    }

    public static void limparCarta(CartaBase carta) {
        carta.nome = "";
        carta.tipo = "";
        carta.mana = 0;
        carta.armadura = 0;
        carta.nivel = 0;
        carta.talento = "";
        carta.botAcaoAtaque = false;
        carta.botAtaqueVerdadeiro = false;
        carta.ataqueDesarmado = false;
        carta.acaoCancelada = false;
        carta.botAcaoAtual = "";
        carta.habilidadeUnidade = HabilidadeUnidade.SEM_ACAO.getId();
        carta.habilidadesUnidade.clear();
        carta.habilidadesUnidade.add(HabilidadeUnidade.SEM_ACAO.getId());
        carta.indiceHabilidadeUnidade = 0;
        carta.acoesTurno.clear();
        carta.congelada = false;
        carta.orbesMagiaRestantes = -1;
        carta.bonusEfeitoVeigarA = 0;
        carta.usosRestantes = -1;
        carta.defesaBotAtual = 0;
        carta.defesaBotPlanejada = 0;
        carta.cemiterio = true;
        carta.aguardandoEntradaHorda = false;
        carta.imgView.setImageDrawable(null);
        carta.imgView.clearColorFilter();
        View viewCarta = carta.view(CartaBase.VIEW_CARTA);
        viewCarta.animate().cancel();
        viewCarta.clearAnimation();
        viewCarta.setAlpha(1f);
        viewCarta.setTranslationX(0f);
        viewCarta.setTranslationY(0f);
        viewCarta.setTranslationZ(0f);
        viewCarta.setScaleX(1f);
        viewCarta.setScaleY(1f);
        viewCarta.setVisibility(View.GONE);
        carta.view(CartaBase.VIEW_MANA).setVisibility(View.GONE);
        Suporte.resetarAnimUso(carta);
        Suporte.ocultarAcaoBot(carta);

        carta.txt(CartaBase.TXT_COOLDOWN).setText("");
        carta.txt(CartaBase.TXT_PODER).setText("");
        com.games.herti.Ferramentas.BarraVidaView.ocultar(carta);
        carta.txt(CartaBase.TXT_ANIM).setText("");
        carta.txt(CartaBase.TXT_MANA).setText("");
        if (carta.txt(CartaBase.TXT_NIVEL) != null) {
            carta.txt(CartaBase.TXT_NIVEL).setText("");
        }
    }

    private List<CartaBase> comprarCartasAteCompletarMao() {
        List<CartaBase> cartasCompradas = new ArrayList<>();
        garantirSlotsMao(QTD_CARTAS_MAO_TURNO);

        while (contarCartasAtivasMao() < QTD_CARTAS_MAO_TURNO) {
            CartaBase slotLivre = getSlotMaoLivre();
            if (slotLivre == null) {
                garantirSlotsMao(maoJogador.size() + 1);
                slotLivre = getSlotMaoLivre();
            }

            if (slotLivre == null) {
                break;
            }

            String nomeCarta = comprarNomeAleatorio();
            if (nomeCarta == null) {
                break;
            }

            configurarCartaPartida(slotLivre, nomeCarta);
            cartasCompradas.add(slotLivre);
        }

        return cartasCompradas;
    }

    private int contarCartasAtivasMao() {
        int quantidade = 0;
        for (CartaBase carta : maoJogador) {
            if (cartaDisponivel(carta)) {
                quantidade += 1;
            }
        }
        return quantidade;
    }

    private List<CartaBase> comprarCartasAoAtivar(String nomeCartaUsada, int efeitoCarta,
                                                  Baralho.TalentoDados talentoCartaUsada) {
        int quantidadeCompra = 0;
        if (ehCartaReforco(nomeCartaUsada)) {
            int multiplicadorTalento = ehTalentoDuplicaEfeito(talentoCartaUsada) ? 2 : 1;
            quantidadeCompra += COMPRA_REFORCO * multiplicadorTalento;
        }

        if (ehCartaPocaoBot(nomeCartaUsada)) {
            quantidadeCompra += QTD_COMPRA_CARTA_POCAO_BOT;
        }

        if (ehTalentoCompraCarta(talentoCartaUsada)) {
            quantidadeCompra += QTD_COMPRA_TALENTO_6;
        }

        if (quantidadeCompra <= 0) {
            return Collections.emptyList();
        }

        return comprarCartasExtras(quantidadeCompra);
    }

    private Baralho.TalentoDados getTalentoCarta(CartaBase carta) {
        if (!cartaDisponivel(carta) || carta.nome == null) {
            return null;
        }

        Baralho.TalentoDados talento = talentosPorCopiaDeck.get(carta.idCopiaDeck);
        if (talento == null && !ehCartaEfemera(carta.nome) && inimigos != null && !inimigos.contains(carta)) {
            talento = com.games.herti.Ferramentas.Progresso.getTalentoEquipado(carta.nome);
        }
        return talento;
    }

    private boolean ehTalentoCompraCarta(Baralho.TalentoDados talento) {
        return talento != null
                && talento.asset != null
                && TALENTO_COMPRA_CARTA_ASSET.equalsIgnoreCase(talento.asset.trim());
    }

    private boolean ehTalentoDuplicaEfeito(Baralho.TalentoDados talento) {
        return talento != null
                && talento.asset != null
                && TALENTO_DUPLICA_EFEITO_ASSET.equalsIgnoreCase(talento.asset.trim());
    }

    private Runnable criarCallbackFimEfeitoCarta(AcaoCartaPendente acao) {
        boolean[] efeitoDuplicado = {false};
        Runnable finalizarEfeito = () -> finalizarAcaoCarta(acao);

        return () -> {
            if (ehTalentoDuplicaEfeito(acao.talento) && !efeitoDuplicado[0] && !partidaEncerrada) {
                efeitoDuplicado[0] = true;
                enfileirarCopiaTalento(acao);
            }

            finalizarEfeito.run();
        };
    }

    private void enfileirarCopiaTalento(AcaoCartaPendente acaoOriginal) {
        CartaBase copiaEfeito = criarCopiaCartaParaEfeito(acaoOriginal.cartaEfeito);
        copiaEfeito.manaHeroiAntesDeAtivar = acaoOriginal.cartaEfeito.manaHeroiAntesDeAtivar;
        AcaoCartaPendente copia = new AcaoCartaPendente(
                copiaEfeito,
                acaoOriginal.nomeCarta,
                null,
                acaoOriginal.custoMana,
                acaoOriginal.cartasJogadasAntesNoTurno + 1,
                acaoOriginal.origemHitX,
                acaoOriginal.origemHitY,
                false,
                true,
                false
        );
        copia.jogadaDaMao = acaoOriginal.jogadaDaMao;
        acaoOriginal.copiaPendente = true;
        filaAcoesCarta.addFirst(copia);
    }

    private List<CartaBase> criarMaoContextoPassiva(CartaBase cartaUsada) {
        List<CartaBase> cartas = new ArrayList<>();
        for (CartaBase carta : maoJogador) {
            if (carta != null && carta != cartaUsada && cartaAtiva(carta)) {
                cartas.add(carta);
            }
        }
        return cartas;
    }

    private PassivaNova.MorteCartaListener criarCallbackTalentoAbate(
            Baralho.TalentoDados talento, int custoCarta, boolean[] manaRecuperada) {
        boolean recuperaMana = ehTalentoRecuperaManaAoAbater(talento) && custoCarta > 0;
        boolean dobraOuro = ehTalentoDobraOuroAoAbater(talento);
        if (!recuperaMana && !dobraOuro) {
            return null;
        }

        return cartaDestruida -> {
            if (recuperaMana
                    && manaRecuperada != null
                    && manaRecuperada.length > 0
                    && !manaRecuperada[0]) {
                manaRecuperada[0] = true;
                heroiJogador.mana += Math.max(0, custoCarta);
                atualizarManaHeroi();
            }

            if (dobraOuro) {
                notificarMoedaExtraTalento(cartaDestruida);
            }
        };
    }

    private boolean ehTalentoDobraOuroAoAbater(Baralho.TalentoDados talento) {
        return talento != null
                && talento.asset != null
                && TALENTO_DOBRA_OURO_ABATE_ASSET.equalsIgnoreCase(talento.asset.trim());
    }

    private boolean ehTalentoRecuperaManaAoAbater(Baralho.TalentoDados talento) {
        return talento != null
                && talento.asset != null
                && TALENTO_RECUPERA_MANA_ABATE_ASSET.equalsIgnoreCase(talento.asset.trim());
    }

    private void notificarMoedaExtraTalento(CartaBase inimigo) {
        if (inimigo == null
                || !ehInimigoCombate(inimigo)
                || !inimigos.contains(inimigo)
                || moedaListener == null) {
            return;
        }

        moedaListener.aoMoedaGanha(inimigo);
    }

    private void aplicarEfeitoTalento(CartaBase carta, Baralho.TalentoDados talento) {
        if (ehTalentoReduzMana(talento)) {
            carta.mana = Math.max(0, carta.mana - 1);
        }
    }

    private boolean ehTalentoReduzMana(Baralho.TalentoDados talento) {
        return talento != null
                && talento.asset != null
                && TALENTO_REDUZ_MANA_ASSET.equalsIgnoreCase(talento.asset.trim());
    }

    private List<CartaBase> comprarCartasExtras(int quantidade) {
        List<CartaBase> cartasCompradas = new ArrayList<>();

        for (int i = 0; i < quantidade; i++) {
            CartaBase slotLivre = getSlotMaoLivre();
            if (slotLivre == null) {
                garantirSlotsMao(maoJogador.size() + 1);
                slotLivre = getSlotMaoLivre();
            }

            if (slotLivre == null) {
                return cartasCompradas;
            }

            String nomeCarta = comprarNomeAleatorio();
            if (nomeCarta == null) {
                return cartasCompradas;
            }

            configurarCartaPartida(slotLivre, nomeCarta);
            cartasCompradas.add(slotLivre);
        }

        return cartasCompradas;
    }

    private CartaBase getSlotMaoLivre() {
        for (CartaBase carta : maoJogador) {
            if (!cartaDisponivel(carta)) {
                return carta;
            }
        }

        return null;
    }

    private void garantirSlotsMao(int quantidade) {
        if (maoJogador.size() >= quantidade || maoListener == null) {
            return;
        }

        maoListener.aoGarantirSlotsMao(quantidade);
    }

    private String comprarNomeAleatorio() {
        recarregarDeckSeNecessario();

        if (cartasCompra.isEmpty()) {
            return null;
        }

        int indice = random.nextInt(cartasCompra.size());
        String nomeCarta = cartasCompra.remove(indice);
        notificarPilhas();
        return nomeCarta;
    }

    private void recarregarDeckSeNecessario() {
        if (!cartasCompra.isEmpty() || cartasUsadas.isEmpty()) {
            return;
        }

        Collections.shuffle(cartasUsadas);
        cartasCompra.addAll(cartasUsadas);
        cartasUsadas.clear();
        notificarPilhas();
    }

    private int descartarMao() {
        if (maoListener != null) maoListener.aoDescartarMao();
        int cartasAnimadas = 0;
        List<CartaBase> cartasParaDescartar = new ArrayList<>();

        for (CartaBase carta : maoJogador) {
            if (cartaDisponivel(carta)) {
                cartasParaDescartar.add(carta);
            } else {
                limparSlotMao(carta);
            }
        }

        cartasParaDescartar.sort((cartaA, cartaB) ->
                Float.compare(getPosicaoVisualMao(cartaA), getPosicaoVisualMao(cartaB)));

        for (CartaBase carta : cartasParaDescartar) {
            descartarCarta(carta);
            animarSaidaCartaMao(carta, cartasAnimadas);
            cartasAnimadas += 1;
        }

        return cartasAnimadas;
    }

    private float getPosicaoVisualMao(CartaBase carta) {
        if (carta == null) {
            return Float.MAX_VALUE;
        }

        View viewCarta = carta.view(CartaBase.VIEW_CARTA);
        if (viewCarta == null) {
            return Float.MAX_VALUE;
        }

        return viewCarta.getX() + viewCarta.getTranslationX();
    }

    private void animarSaidaCartaMao(CartaBase carta, int ordem) {
        if (animacao == null) {
            limparCarta(carta);
            return;
        }

        handler.postDelayed(
                () -> {
                    if (!partidaEncerrada) {
                        animacao.animEsconderHeroi(carta, false, () -> limparCarta(carta));
                    }
                },
                getDelayCarta(ordem)
        );
    }

    private long getDelayCarta(int ordem) {
        return Math.max(0, ordem) * DELAY_ENTRE_CARTAS;
    }

    private long getDuracaoSequenciaCartas(int quantidade) {
        if (quantidade <= 0) {
            return 0L;
        }

        return DURACAO_ANIM_CARTA + getDelayCarta(quantidade - 1);
    }

    private void limparSlotMao(CartaBase carta) {
        limparCarta(carta);
    }

    private void configurarCartaPartida(CartaBase carta, String nomeCarta) {
        configurarCarta(context, carta, nomeCarta);
        carta.idCopiaDeck = retirarCopiaDisponivel(nomeCarta);
        carta.usosRestantes = getUsosRestantes(nomeCarta);
        aplicarTalentoVisual(carta);
    }

    private void garantirIdCopiaDeck(CartaBase carta) {
        if (carta != null && (carta.idCopiaDeck == null || carta.idCopiaDeck.trim().isEmpty())) {
            carta.idCopiaDeck = criarIdCopiaDeck();
        }
    }

    private void registrarCopiaDisponivel(String nomeCarta) {
        if (nomeCarta == null || nomeCarta.trim().isEmpty()) {
            return;
        }
        String nomeNormalizado = nomeCarta.trim().toLowerCase(Locale.ROOT);
        copiasDisponiveisPorNome
                .computeIfAbsent(nomeNormalizado, chave -> new ArrayDeque<>())
                .addLast(criarIdCopiaDeck());
    }

    private String retirarCopiaDisponivel(String nomeCarta) {
        String nomeNormalizado = nomeCarta != null ? nomeCarta.trim().toLowerCase(Locale.ROOT) : "";
        Deque<String> copias = copiasDisponiveisPorNome.get(nomeNormalizado);
        if (copias == null || copias.isEmpty()) {
            return criarIdCopiaDeck();
        }
        return copias.removeFirst();
    }

    private String criarIdCopiaDeck() {
        proximoIdCopiaDeck += 1;
        return "copia_" + proximoIdCopiaDeck;
    }

    private CartaBase criarCopiaCartaParaEfeito(CartaBase carta) {
        CartaBase copia = new CartaBase(
                carta.nome,
                carta.imgView,
                carta.imgAnim,
                carta.viewMarcadores,
                carta.txtMarcadores,
                context
        );
        copia.vida = carta.vida;
        copia.dano = carta.dano;
        copia.mana = carta.mana;
        copia.armadura = carta.armadura;
        copia.nivel = carta.nivel;
        copia.defesaBotAtual = carta.defesaBotAtual;
        copia.defesaBotPlanejada = carta.defesaBotPlanejada;
        copia.recarga = carta.recarga;
        copia.ataque = carta.ataque;
        copia.botAcaoAtaque = carta.botAcaoAtaque;
        copia.botAtaqueVerdadeiro = carta.botAtaqueVerdadeiro;
        copia.botAcaoAtual = carta.botAcaoAtual;
        copia.acaoCancelada = carta.acaoCancelada;
        copia.habilidadeUnidade = carta.habilidadeUnidade;
        copia.habilidadesUnidade.clear();
        copia.habilidadesUnidade.addAll(carta.habilidadesUnidade);
        copia.indiceHabilidadeUnidade = carta.indiceHabilidadeUnidade;
        copia.acoesTurno.clear();
        copia.acoesTurno.addAll(carta.acoesTurno);
        copia.bonusEfeitoVeigarA = carta.bonusEfeitoVeigarA;
        copia.tipo = carta.tipo;
        copia.cemiterio = carta.cemiterio;
        copia.aguardandoEntradaHorda = carta.aguardandoEntradaHorda;
        copia.noBaralho = carta.noBaralho;
        copia.passiva = carta.passiva;
        copia.talento = carta.talento;
        copia.idCopiaDeck = carta.idCopiaDeck;
        copia.alvoSelecionado = carta.alvoSelecionado;
        return copia;
    }

    private void notificarMaoAlterada(boolean animar) {
        if (maoListener != null) {
            maoListener.aoMaoAlterada(animar);
        }
    }

    private void notificarEstadoManaMao() {
        if (maoListener != null) {
            maoListener.aoManaHeroiAlterada(heroiJogador != null ? heroiJogador.mana : 0);
        }
    }

    private void resolverDepoisDeJogarCarta() {
        resolverDepoisDeJogarCarta(Collections.emptyList());
    }

    private void resolverDepoisDeJogarCarta(List<CartaBase> cartasCompradas) {
        resolverDepoisDeJogarCarta(cartasCompradas, true);
    }

    private void resolverDepoisDeJogarCarta(List<CartaBase> cartasCompradas, boolean atualizarMao) {
        if (verificarFimPartida()) {
            return;
        }

        if (aguardandoEscolhaMelhoria) {
            return;
        }

        boolean temCartasCompradas = cartasCompradas != null && !cartasCompradas.isEmpty();
        if (temCartasCompradas && maoListener != null) {
            maoListener.aoCartasCompradas(cartasCompradas);
            return;
        }

        if (atualizarMao) {
            notificarMaoAlterada(true);
        }
    }

    private void descartarCarta(CartaBase carta) {
        if (carta != null && carta.nome != null && !carta.nome.trim().isEmpty()) {
            String nomeCarta = carta.nome.trim().toLowerCase(Locale.ROOT);
            garantirIdCopiaDeck(carta);
            cartasUsadas.add(nomeCarta);
            notificarPilhas();
            copiasDisponiveisPorNome
                    .computeIfAbsent(nomeCarta, chave -> new ArrayDeque<>())
                    .addLast(carta.idCopiaDeck);
        }
    }

    /** Usos que restam da carta nesta partida; -1 se ela não tem limite. */
    public int getUsosRestantes(String nomeCarta) {
        if (nomeCarta == null || nomeCarta.trim().isEmpty()) return -1;
        String nome = nomeCarta.trim().toLowerCase(Locale.ROOT);
        Baralho.CartaDados dados = Baralho.buscarPorNome(nome);
        if (!dados.temLimiteUsos()) return -1;
        Integer restantes = usosRestantesPorNome.get(nome);
        return restantes != null ? restantes
                : dados.usosNoNivel(com.games.herti.Ferramentas.Progresso.getNivel(nome));
    }

    /** Gasta 1 uso da carta; true se foi o último (a carta não volta ao descarte). */
    private boolean consumirUsoCarta(String nomeCarta) {
        int restantes = getUsosRestantes(nomeCarta);
        if (restantes < 0) return false;
        restantes = Math.max(0, restantes - 1);
        usosRestantesPorNome.put(nomeCarta.trim().toLowerCase(Locale.ROOT), restantes);
        return restantes <= 0;
    }

    private boolean ehCartaDestruidaAoJogar(String nomeCarta) {
        return ehCartaPocaoBot(nomeCarta);
    }

    private boolean ehCartaEfemera(String nomeCarta) {
        return ehCartaPocaoBot(nomeCarta);
    }

    private boolean ehCartaPocaoBot(String nomeCarta) {
        return nomeCarta != null
                && CARTA_POCAO_BOT.equalsIgnoreCase(nomeCarta.trim());
    }

    private boolean cartaAtiva(CartaBase carta) {
        return cartaDisponivel(carta)
                && carta.view(CartaBase.VIEW_CARTA).getVisibility() == View.VISIBLE;
    }

    private boolean cartaDisponivel(CartaBase carta) {
        return carta != null
                && carta.nome != null
                && !carta.nome.trim().isEmpty()
                && !carta.cemiterio
                && !carta.aguardandoEntradaHorda;
    }

    private boolean temManaParaJogar(CartaBase carta) {
        return temManaParaJogar(carta, false);
    }

    private boolean temManaParaJogar(CartaBase carta, boolean ignorarLimiteArmadura) {
        if (!cartaDisponivel(carta)) {
            return false;
        }

        // Carta congelada (minion 5) não pode ser jogada neste turno.
        return cartaDisponivel(carta) && !carta.congelada && custoMana(carta) <= heroiJogador.mana;
    }

    // ===================== Ações próprias dos minions (20/12/2026) =====================

    /** Dano direto na vida do jogador (cura/escudo invertido do minion 4): não passa pela defesa. */
    private void danoDiretoHeroi(int dano) {
        if (dano <= 0 || partidaEncerrada || heroiJogador == null) {
            return;
        }
        if (vidaHeroiListener != null) {
            vidaHeroiListener.aoDanoHeroi(dano);
        }
        if (animacao != null) {
            animacao.animText(heroiJogador, dano, "vermelho", null, false);
        }
    }

    /** Minion 4 ativo: cura/escudo de {@code valor} vira dano no jogador. Devolve true se virou. */
    private boolean inverterCuraOuEscudo(int valor, List<CartaBase> alvosSemAcao) {
        if (valor <= 0 || partidaEncerrada || AcoesBot.ativaNaFileira(
                inimigos, HabilidadeUnidade.INVERTER_CURA, alvosSemAcao) == null) {
            return false;
        }
        danoDiretoHeroi(valor);
        return true;
    }

    /** Alvos dos Vórtices jogados e ainda não resolvidos (fila, em execução e a carta de agora). */
    private List<CartaBase> getAlvosSemAcao(CartaBase cartaDeAgora) {
        List<CartaBase> jogadas = new ArrayList<>();
        if (acaoCartaEmExecucao != null) jogadas.add(acaoCartaEmExecucao.cartaEfeito);
        for (AcaoCartaPendente acao : filaAcoesCarta) jogadas.add(acao.cartaEfeito);
        if (cartaDeAgora != null) jogadas.add(cartaDeAgora);
        return AcoesBot.alvosSemAcao(jogadas);
    }

    /**
     * Minion 3 que perdeu vida põe uma Poção do Bot na pilha de compra, uma por carta. Quem é alvo de
     * um Vórtice já jogado ({@code alvosSemAcao}) não faz nada.
     */
    private void poluirDeck(List<CartaBase> alvosSemAcao) {
        CartaBase poluidor = reflexosPendentes.resolverPoluicao();
        if (poluidor == null || partidaEncerrada || alvosSemAcao.contains(poluidor)) {
            return;
        }
        Runnable adicionar = () -> {
            if (partidaEncerrada) return;
            cartasCompra.add(CARTA_POCAO_BOT);
            registrarCopiaDisponivel(CARTA_POCAO_BOT);
            notificarPilhas();
        };
        if (dropCartaListener != null) {
            dropCartaListener.aoDropCartaBot(poluidor, CARTA_POCAO_BOT, adicionar);
        } else {
            adicionar.run();
        }
    }

    /**
     * Depois que a carta do jogador faz todo o efeito: minion 5 congela uma carta aleatória
     * da mão e minion 6 encarece uma em 1 de mana. Minion que é alvo de um Vórtice já jogado
     * ({@code alvosSemAcao}) não faz nada.
     */
    private void aplicarEfeitosMinionAoJogarCarta(List<CartaBase> alvosSemAcao) {
        if (partidaEncerrada) {
            return;
        }

        boolean mudouMao = false;
        if (AcoesBot.ativaNaFileira(inimigos, HabilidadeUnidade.CONGELAR_MAO, alvosSemAcao) != null) {
            CartaBase alvo = cartaAleatoriaMao(true);
            if (alvo != null) {
                alvo.congelada = true;
                mudouMao = true;
            }
        }
        if (AcoesBot.ativaNaFileira(inimigos, HabilidadeUnidade.TAXA_MANA, alvosSemAcao) != null) {
            CartaBase alvo = cartaAleatoriaMao(false);
            if (alvo != null) {
                alvo.mana += 1;
                Tipo.atualizarMana(alvo);
                mudouMao = true;
            }
        }
        if (mudouMao) {
            notificarEstadoManaMao();
        }
    }

    /** Carta aleatória da mão do jogador (as congeladas ficam de fora se {@code soDescongeladas}). */
    private CartaBase cartaAleatoriaMao(boolean soDescongeladas) {
        List<CartaBase> candidatas = new ArrayList<>();
        for (CartaBase carta : maoJogador) {
            if (cartaAtiva(carta) && !"unidade".equals(carta.tipo)
                    && (!soDescongeladas || !carta.congelada)) {
                candidatas.add(carta);
            }
        }
        return candidatas.isEmpty() ? null : candidatas.get(random.nextInt(candidatas.size()));
    }

    private boolean ehCartaArmadura(CartaBase carta) {
        if (!cartaDisponivel(carta)) {
            return false;
        }

        return "armadura".equals(carta.tipo)
                || "armadura".equals(carta.nome)
                || "carta_anel".equals(carta.nome)
                || "carta_veneno".equals(carta.nome);
    }

    private void aplicarEfeitoDefensivoCarta(CartaBase carta, List<CartaBase> alvosSemAcao) {
        if (ehCartaArmadura(carta)) {
            int valorEscudo = carta.armadura > 0 ? carta.armadura : ARMADURA_HEROI_PADRAO;
            if (inverterCuraOuEscudo(valorEscudo, alvosSemAcao)) {
                return;
            }
            reservarArmaduraHeroiTurnoBot(carta);
        } else if (carta != null && ehCartaReforco(carta.nome)) {
            // Reforço: não dá armadura; até o fim do turno, as próximas cartas ganham o efeito dele.
            bonusEfeitoReforcoTurno += Math.max(0, carta.dano);
        }
    }

    /**
     * Campo do Reforço ativo: a carta jogada ganha o bônus no dano/cura (dano) e na defesa
     * (armadura), só no que ela já tem. Não vale para o próprio Reforço, unidades nem cartas de
     * usos limitados (mana).
     */
    private void aplicarBonusReforco(CartaBase cartaEfeito) {
        if (bonusEfeitoReforcoTurno <= 0 || cartaEfeito == null || ehCartaReforco(cartaEfeito.nome)
                || "unidade".equals(cartaEfeito.tipo)
                || Baralho.buscarPorNome(cartaEfeito.nome).temLimiteUsos()) {
            return;
        }
        boolean aplicou = false;
        if (cartaEfeito.dano > 0) {
            cartaEfeito.dano += bonusEfeitoReforcoTurno;
            aplicou = true;
        }
        if (cartaEfeito.armadura > 0) {
            cartaEfeito.armadura += bonusEfeitoReforcoTurno;
            aplicou = true;
        }
        if (aplicou && animacao != null) {
            animacao.pulsarCampoReforco();
        }
    }

    /** Reforço compra sempre 1 carta; o nível só aumenta a armadura. */
    private static final int COMPRA_REFORCO = 1;

    private static boolean ehCartaReforco(String nome) {
        return "carta_reforco".equalsIgnoreCase(nome != null ? nome.trim() : "");
    }

    private int custoMana(CartaBase carta) {
        if (carta == null || "unidade".equals(carta.tipo)) {
            return 0;
        }

        return Math.max(0, carta.mana);
    }

    private int menorCustoMaoInicial() {
        int menorCusto = Integer.MAX_VALUE;

        for (CartaBase carta : maoJogador) {
            if (cartaDisponivel(carta)) {
                menorCusto = Math.min(menorCusto, custoMana(carta));
            }
        }

        return menorCusto == Integer.MAX_VALUE ? 0 : menorCusto;
    }

    private boolean existeCartaJogavel() {
        if (partidaEncerrada || botAtacando || !turnoJogador) {
            return false;
        }

        for (CartaBase carta : maoJogador) {
            if (temManaParaJogar(carta)) {
                return true;
            }
        }

        return false;
    }

    private void consumirMana(int custo) {
        if (com.games.herti.Ferramentas.Progresso.modoDev()) {
            // Modo desenvolvedor: as cartas não gastam mana na partida.
            atualizarManaHeroi();
            return;
        }
        heroiJogador.mana = Math.max(0, heroiJogador.mana - Math.max(0, custo));
        atualizarManaHeroi();
    }

    private void resetarManaHeroi() {
        heroiJogador.mana = manaMaximaHeroi;
        atualizarManaHeroi();
    }

    private void reservarArmaduraHeroiTurnoBot(CartaBase carta) {
        int valorArmadura = carta != null && carta.armadura > 0
                ? carta.armadura
                : ARMADURA_HEROI_PADRAO;
        armaduraHeroiPendenteTurnoBot += Math.max(0, valorArmadura);
        atualizarVisualArmaduraHeroi();
    }

    private void aplicarArmaduraHeroiTurnoBot() {
        if (armaduraHeroiPendenteTurnoBot <= 0) {
            return;
        }

        heroiJogador.defesaBotAtual += armaduraHeroiPendenteTurnoBot;
        armaduraHeroiAplicadaTurnoBot += armaduraHeroiPendenteTurnoBot;
        armaduraHeroiPendenteTurnoBot = 0;
        atualizarVisualArmaduraHeroi();
    }

    /** Escudo que acabou no começo do turno (não foi dano): a HUD não mostra "-N" nesse caso. */
    private boolean armaduraExpirou;

    /** True uma vez depois que o escudo do jogador acabou sozinho no começo do turno. */
    public boolean consumirArmaduraExpirada() {
        boolean expirou = armaduraExpirou;
        armaduraExpirou = false;
        return expirou;
    }

    private void removerArmaduraHeroiTurnoBot() {
        if (getDefesaVisualJogador() > 0) armaduraExpirou = true;
        armaduraHeroiPendenteTurnoBot = 0;
        armaduraHeroiAplicadaTurnoBot = 0;
        heroiJogador.defesaBotAtual = 0;
        atualizarVisualArmaduraHeroi();
    }

    /** Defesa do jogador para o painel (atual + a que entra no turno do bot). */
    public int getDefesaVisualJogador() {
        return heroiJogador == null ? 0 : heroiJogador.defesaBotAtual + armaduraHeroiPendenteTurnoBot;
    }

    private void atualizarVisualArmaduraHeroi() {
        int valorVisual = heroiJogador.defesaBotAtual + armaduraHeroiPendenteTurnoBot;
        if (valorVisual > 0) {
            Suporte.mostrarAcaoBot(
                    heroiJogador,
                    R.drawable.defesa,
                    valorVisual
            );
        } else {
            Suporte.ocultarAcaoBot(heroiJogador);
        }
        Animacao.notificarStatusJogador();
    }

    private void atualizarManaHeroi() {
        Tipo.atualizarMana(heroiJogador);
        notificarEstadoManaMao();
    }

    private void limparAcaoBot(CartaBase carta) {
        if (carta == null) {
            return;
        }

        carta.botAcaoAtaque = false;
        carta.botAtaqueVerdadeiro = false;
        carta.ataqueDesarmado = false;
        carta.acaoCancelada = false;
        carta.botAcaoAtual = "";
        carta.defesaBotAtual = 0;
        carta.defesaBotPlanejada = 0;
        Suporte.ocultarAcaoBot(carta);
    }

    private List<CartaBase> getInimigosComAcaoDoTurno() {
        List<CartaBase> inimigosComAcao = new ArrayList<>();
        for (CartaBase inimigo : inimigos) {
            if (estaNaFileiraAtiva(inimigo)
                    && cartaDisponivel(inimigo)
                    && ehInimigoCombate(inimigo)) {
                inimigosComAcao.add(inimigo);
            }
        }

        return inimigosComAcao;
    }

    private boolean deveAtacarBot(CartaBase carta) {
        return cartaDisponivel(carta)
                && ehInimigoCombate(carta)
                && AcoesBot.tem(carta, HabilidadeUnidade.ATAQUE);
    }

    /** Troca as ações da unidade pelas do próximo turno e liga/desliga a defesa conforme elas. */
    private void avancarHabilidadeUnidade(CartaBase carta) {
        if (carta == null || carta.habilidadesUnidade == null || carta.habilidadesUnidade.isEmpty()) {
            return;
        }

        AcoesBot.avancar(carta);
        carta.orbesMagiaRestantes = AcoesBot.tem(carta, HabilidadeUnidade.MAGIA)
                ? QTD_ORBES_MAGIA : -1;
        // Defesa vale só no turno em que foi sorteada: zera e, se saiu de novo, volta cheia.
        removerDefesaBot(carta);
        ativarDefesaBot(carta);
    }

    public void passarTurnoJogador() {
        if (partidaEncerrada || botAtacando || heroiAtacando
                || entradaHordaPendente || aguardandoEscolhaMelhoria || acaoCartaEmExecucao != null
                || !filaAcoesCarta.isEmpty() || !turnoJogador) {
            return;
        }

        finalizarTurnoJogador();
    }

    private void finalizarTurnoJogador() {
        if (partidaEncerrada || botAtacando || passivasPendentes > 0) {
            return;
        }

        if (aguardandoEscolhaMelhoria) {
            finalizarTurnoAposEscolhaMelhoria = true;
            return;
        }

        bonusEfeitoReforcoTurno = 0;
        passivaNova.aoFimTurnoJogador(heroiJogador, inimigos, context);
        if (verificarFimPartida()) {
            return;
        }

        if (animacao != null) {
            animacao.limparBuffsMaoVeigarA();
            animacao.limparRunaInjecao();
        }
        int cartasDescartadas = descartarMao();
        long esperaDescarte = getDuracaoSequenciaCartas(cartasDescartadas);
        turnoJogador = false;
        mostrarTurno(false);
        notificarEstadoInteracao();
        handler.postDelayed(this::iniciarAtaquesBot, ESPERA_PASSAR_TURNO + esperaDescarte);
    }

    private void iniciarAtaquesBot() {
        if (partidaEncerrada || botAtacando) {
            return;
        }

        if (entradaHordaPendente) {
            ataqueBotAguardandoEntradaHorda = true;
            return;
        }

        turnoJogador = false;
        botAtacando = true;
        ataquesBotEmAnimacao = 0;
        aguardandoFimAtaquesBot = false;
        mostrarTurno(false);
        notificarEstadoInteracao();
        aplicarArmaduraHeroiTurnoBot();
        botsAcaoTurno = getInimigosComAcaoDoTurno();
        indiceBotAcaoTurno = 0;
        atualizarVisualAcoesBots();
        comprarMaoBot();
    }

    private static final int PRIMEIRO_SLOT_MAO_BOT = 3;

    private void comprarMaoBot() {
        List<String> mao = encontroNivel.comprarMaoBot(turnosBotIniciados++);
        List<CartaBase> compradas = new ArrayList<>();
        for (int i = 0; i < mao.size() && PRIMEIRO_SLOT_MAO_BOT + i < inimigos.size(); i++) {
            CartaBase carta = inimigos.get(PRIMEIRO_SLOT_MAO_BOT + i);
            if (carta == null) continue;
            configurarCarta(context, carta, mao.get(i));
            View visual = carta.view(CartaBase.VIEW_CARTA);
            visual.setRotationY(0f);
            visual.setOnLongClickListener(null);
            carta.imgView.setOnLongClickListener(null);
            android.widget.ImageView verso = Suporte.getImgAnimUso(carta);
            verso.setImageResource(com.games.herti.R.drawable.skin_verde);
            verso.setScaleType(android.widget.ImageView.ScaleType.FIT_XY);
            verso.setVisibility(View.VISIBLE);
            verso.bringToFront();
            compradas.add(carta);
        }
        if (compradas.isEmpty()) {
            executarProximaAcaoBot();
            return;
        }
        maoBotVisual = new com.games.herti.SalaNovoModoMao(context, compradas, handler, true);
        maoBotVisual.setOnEntradaCartaConcluida(() -> {
            if (maoBotVisual.temEntradaCartaPendente()) return;
            maoBotVisual.setOnEntradaCartaConcluida(null);
            handler.postDelayed(() -> jogarCartaMaoBot(0), 200L);
        });
        maoBotVisual.animarEntrada(0);
    }

    private void jogarCartaMaoBot(int indice) {
        if (partidaEncerrada) return;
        int posicao = PRIMEIRO_SLOT_MAO_BOT + indice;
        if (indice >= EncontroNivel.TAMANHO_MAO_BOT || posicao >= inimigos.size()) {
            descartarMaoBot(this::executarProximaAcaoBot);
            return;
        }
        CartaBase carta = inimigos.get(posicao);
        if (!cartaDisponivel(carta)) {
            jogarCartaMaoBot(indice + 1);
            return;
        }
        View visual = carta.view(CartaBase.VIEW_CARTA);
        visual.animate().rotationY(90f).setStartDelay(0L).setDuration(100L).withEndAction(() -> {
            if (partidaEncerrada) return;
            Suporte.resetarAnimUso(carta);
            visual.setRotationY(-90f);
            visual.animate().rotationY(0f).setDuration(120L).withEndAction(() ->
                    executarMagiaBot(carta, () -> {
                        limparCarta(carta);
                        maoBotVisual.ajustarLeque(true);
                        jogarCartaMaoBot(indice + 1);
                    })).start();
        }).start();
    }

    private void descartarMaoBot(Runnable onComplete) {
        List<CartaBase> restantes = new ArrayList<>();
        for (int i = PRIMEIRO_SLOT_MAO_BOT; i < inimigos.size()
                && i < PRIMEIRO_SLOT_MAO_BOT + EncontroNivel.TAMANHO_MAO_BOT; i++) {
            CartaBase carta = inimigos.get(i);
            if (cartaDisponivel(carta) && "magia".equals(carta.tipo)) restantes.add(carta);
        }
        if (restantes.isEmpty() || animacao == null) {
            for (CartaBase carta : restantes) limparCarta(carta);
            onComplete.run();
            return;
        }
        int[] faltam = {restantes.size()};
        for (int i = 0; i < restantes.size(); i++) {
            CartaBase carta = restantes.get(i);
            handler.postDelayed(() -> animacao.animEsconderHeroi(carta, false, true, () -> {
                limparCarta(carta);
                if (--faltam[0] == 0) onComplete.run();
            }), getDelayCarta(i));
        }
    }

    private void gerarSubminion(CartaBase bot, Runnable onComplete) {
        String nome = bot.nome.startsWith("minion") ? "sub" + bot.nome : "";
        CartaBase slot = procurarSlotSubminion();
        if (slot != null && Baralho.buscarPorNome(nome).isTipo("unidade")) {
            configurarCarta(context, slot, nome);
            atualizarVisualAcaoBot(slot);
            if (animacao != null) {
                View visual = slot.view(CartaBase.VIEW_CARTA);
                visual.setAlpha(0f);
                visual.setScaleX(.8f);
                visual.setScaleY(.8f);
                visual.animate().alpha(1f).scaleX(1f).scaleY(1f)
                        .setStartDelay(0).setDuration(230L).start();
                handler.postDelayed(onComplete, 240L);
                return;
            }
        }
        onComplete.run();
    }

    private CartaBase procurarSlotSubminion() {
        // No tabuleiro do bot, o índice 0 aparece à direita do minion central.
        for (int posicao = 0; posicao <= 2 && posicao < inimigos.size(); posicao += 2) {
            CartaBase slot = inimigos.get(posicao);
            if (slot != null && !cartaDisponivel(slot) && !slot.aguardandoEntradaHorda) return slot;
        }
        return null;
    }

    private void executarProximaAcaoBot() {
        if (partidaEncerrada) {
            return;
        }

        if (indiceBotAcaoTurno >= botsAcaoTurno.size()) {
            finalizarAtaquesBot();
            return;
        }

        CartaBase bot = botsAcaoTurno.get(indiceBotAcaoTurno);
        indiceBotAcaoTurno += 1;

        if (!cartaDisponivel(bot) || !ehInimigoCombate(bot)) {
            executarProximaAcaoBot();
            return;
        }

        if (bot.acaoCancelada) {
            // Livro Arcano: as ações desta vez foram removidas; a unidade segue para as próximas.
            bot.acaoCancelada = false;
            Suporte.ocultarAcaoBot(bot);
            avancarHabilidadeUnidade(bot);
            executarProximaAcaoBot();
            return;
        }

        if (AcoesBot.tem(bot, HabilidadeUnidade.MAGIA)) {
            consumirOrbeMagia(bot, this::executarProximaAcaoBot);
            return;
        }

        executarAcoesDoBot(bot, AcoesBot.acoes(bot), 0);
    }

    /**
     * Executa as ações do turno da unidade em ordem (minions têm até 2). Ataque e invocar agem
     * agora; defesa e as ações próprias dos minions já valeram no turno do jogador.
     */
    private void executarAcoesDoBot(CartaBase bot, List<HabilidadeUnidade> acoes, int indice) {
        if (partidaEncerrada) {
            return;
        }

        if (indice >= acoes.size() || !cartaDisponivel(bot)) {
            avancarHabilidadeUnidade(bot);
            executarProximaAcaoBot();
            return;
        }

        HabilidadeUnidade habilidade = acoes.get(indice);
        Runnable proxima = () -> executarAcoesDoBot(bot, acoes, indice + 1);

        if (habilidade == HabilidadeUnidade.GERAR_BOT) {
            Suporte.ocultarAcaoBot(bot, habilidade);
            gerarSubminion(bot, proxima);
            return;
        }

        if (habilidade == HabilidadeUnidade.DROP_CARTA) {
            Suporte.ocultarAcaoBot(bot, habilidade);
            executarDropCartaBot(bot, proxima);
            return;
        }

        if (habilidade != HabilidadeUnidade.ATAQUE) {
            Suporte.ocultarAcaoBot(bot, habilidade);
            proxima.run();
            return;
        }

        if (bot.ataqueDesarmado) {
            // Martelo/Garra: este ataque foi cancelado.
            bot.ataqueDesarmado = false;
            Suporte.ocultarAcaoBot(bot, habilidade);
            proxima.run();
            return;
        }

        if (!deveAtacarBot(bot)) {
            proxima.run();
            return;
        }

        Suporte.ocultarAcaoBot(bot, habilidade);
        if (animacao != null) {
            animacao.animPrepararAtaqueBot(Collections.singletonList(bot), heroiJogador);
        }
        handler.postDelayed(() -> atacarComBot(bot, proxima), TEMPO_PREPARAR_ATAQUE_BOT);
    }

    private void atacarComBot(CartaBase atacante, Runnable onComplete) {
        if (partidaEncerrada) {
            return;
        }

        if (!deveAtacarBot(atacante)) {
            if (onComplete != null) {
                onComplete.run();
            }
            return;
        }

        ataquesBotEmAnimacao += 1;
        Runnable aplicarDano = () -> {
            aplicarDanoConfrontoHeroi(getPoderAtaqueConfronto(atacante));
            verificarFimPartida();
        };

        if (animacao == null) {
            aplicarDano.run();
            ataquesBotEmAnimacao = Math.max(0, ataquesBotEmAnimacao - 1);
            if (!partidaEncerrada && onComplete != null) {
                onComplete.run();
            }
            return;
        }

        animacao.animAtaqueBot(
                atacante,
                heroiJogador,
                aplicarDano,
                () -> {
                    ataquesBotEmAnimacao = Math.max(0, ataquesBotEmAnimacao - 1);
                    if (!partidaEncerrada && onComplete != null) {
                        onComplete.run();
                    }
                }
        );
    }

    private void finalizarAtaquesBot() {
        if (animacao == null) {
            encerrarTurnoBot();
            return;
        }

        animacao.animFinalizarAtaqueBot(inimigos, this::encerrarTurnoBot);
    }

    private void encerrarTurnoBot() {
        botAtacando = false;
        if (verificarFimPartida()) {
            return;
        }
        atualizarVisualAcoesBots();
        iniciar();
    }

    private void aplicarDefesaBot(CartaBase bot) {
        ativarDefesaBot(bot);
    }

    private void ativarDefesaBot(CartaBase bot) {
        if (!cartaDisponivel(bot) || !AcoesBot.tem(bot, HabilidadeUnidade.DEFESA)
                || bot.defesaBotPlanejada > 0 || bot.acaoCancelada) {
            return;
        }

        int defesa = getDefesaBaseBot(bot);
        if (defesa <= 0) {
            return;
        }

        bot.defesaBotAtual = defesa;
        bot.defesaBotPlanejada = defesa;
    }

    private void removerDefesaBot(CartaBase bot) {
        if (bot == null) {
            return;
        }

        bot.defesaBotAtual = 0;
        bot.defesaBotPlanejada = 0;
    }

    private void executarDropCartaBot(CartaBase bot, Runnable onComplete) {
        if (!cartaDisponivel(bot) || !estaNaFileiraAtiva(bot)) {
            onComplete.run();
            return;
        }

        Runnable concluirDrop = () -> {
            aplicarDropCartaBot(bot);
            onComplete.run();
        };

        if (dropCartaListener != null) {
            dropCartaListener.aoDropCartaBot(bot, CARTA_POCAO_BOT, concluirDrop);
        } else {
            concluirDrop.run();
        }
    }

    /** Cartas extras (drop da sobrevivência) entram na pilha de compra só nesta partida. */
    public void adicionarCartasPilhaCompra(List<String> nomes) {
        if (nomes == null || partidaEncerrada) {
            return;
        }
        for (String nome : nomes) {
            if (nome == null || nome.trim().isEmpty()) {
                continue;
            }
            cartasCompra.add(nome);
            registrarCopiaDisponivel(nome);
        }
        notificarPilhas();
    }

    private void aplicarDropCartaBot(CartaBase bot) {
        if (!cartaDisponivel(bot) || !estaNaFileiraAtiva(bot)) {
            return;
        }

        cartasCompra.add(CARTA_POCAO_BOT);
        registrarCopiaDisponivel(CARTA_POCAO_BOT);
        notificarPilhas();
    }

    private void atualizarVisualAcoesBots() {
        for (CartaBase inimigo : inimigos) {
            if (estaNaFileiraAtiva(inimigo)) {
                ativarDefesaBot(inimigo);
            }
            atualizarVisualAcaoBot(inimigo);
        }
    }

    private void atualizarVisualAcaoBot(CartaBase bot) {
        if (cartaDisponivel(bot) && bot.ehApoioInimigo()) {
            Suporte.mostrarAcaoBot(bot, com.games.herti.R.drawable.acao_magia, Math.max(0, bot.dano));
            return;
        }
        if (!cartaDisponivel(bot) || !ehInimigoCombate(bot)) {
            Suporte.ocultarAcaoBot(bot);
            return;
        }

        if (bot.acaoCancelada) {
            Suporte.ocultarAcaoBot(bot);
            return;
        }

        // Até 2 ações (minions): uma pílula embaixo da outra. Defesa já quebrada e ataque
        // cancelado não aparecem.
        List<HabilidadeUnidade> visiveis = new ArrayList<>();
        List<Integer> valores = new ArrayList<>();
        for (HabilidadeUnidade habilidade : AcoesBot.acoes(bot)) {
            if (habilidade == HabilidadeUnidade.DEFESA && bot.defesaBotAtual <= 0) continue;
            if (habilidade == HabilidadeUnidade.ATAQUE && bot.ataqueDesarmado) continue;
            visiveis.add(habilidade);
            valores.add(getValorVisualAcaoBot(bot, habilidade));
        }
        Suporte.mostrarAcoesBot(bot, visiveis, valores, bot.orbesMagiaRestantes);
    }

    private int getValorVisualAcaoBot(CartaBase bot, HabilidadeUnidade habilidade) {
        if (habilidade == HabilidadeUnidade.GERAR_BOT) {
            return procurarSlotSubminion() == null ? 0 : 1;
        }
        if (habilidade == HabilidadeUnidade.ATAQUE) {
            return Math.max(0, getPoderAtaqueConfronto(bot));
        }

        if (habilidade == HabilidadeUnidade.DEFESA) {
            return Math.max(0, bot != null ? bot.defesaBotAtual : 0);
        }

        if (habilidade == HabilidadeUnidade.DROP_CARTA) {
            return QTD_COMPRA_CARTA_POCAO_BOT;
        }

        if (habilidade == HabilidadeUnidade.MAGIA) {
            return Math.max(0, bot != null ? bot.dano : 0);
        }

        return 0;
    }

    private int getDefesaBaseBot(CartaBase bot) {
        return Math.max(0, bot != null ? bot.armadura : 0);
    }

    private boolean estaNaFileiraAtiva(CartaBase carta) {
        int indice = inimigos.indexOf(carta);
        return indice >= 0 && indice < Math.min(3, inimigos.size());
    }

    private boolean ehInimigoCombate(CartaBase carta) {
        return carta != null
                && ("unidade".equals(carta.tipo)
                || "chefe".equals(carta.tipo));
    }

    private boolean verificarFimPartida() {
        if (partidaEncerrada) {
            return true;
        }

        if (vidaHeroiListener != null && !vidaHeroiListener.heroiVivo()) {
            finalizarVisualAtaqueBotSeNecessario();
            partidaEncerrada = true;
            turnoJogador = false;
            botAtacando = false;
            parar();
            notificarEstadoInteracao();
            notificarResultado(false);
            return true;
        }

        if (acaoCartaEmExecucao != null
                || passivasPendentes > 0
                || passivaNova.temDestruicoesVisuaisPendentes()) {
            return false;
        }

        notificarMoedasInimigosDestruidos();

        if (hordaDestruida()) {
            aguardandoEscolhaMelhoria = hordaListener != null;
            mostrarTurno(turnoJogador);
            notificarEstadoInteracao();
            if (hordaListener != null && hordaListener.aoWaveConcluida()) {
                if (animacao != null && !entradaHordaPendente) {
                    animacao.iniciarMovimentoBotParado(inimigos);
                }
                return false;
            }

            aguardandoEscolhaMelhoria = false;
            notificarEstadoInteracao();
            finalizarPartidaComVitoria();
            return true;
        }

        if (hordaListener != null && hordaListener.aoFileiraFrenteConcluida()) {
            if (animacao != null && !entradaHordaPendente) {
                animacao.iniciarMovimentoBotParado(inimigos);
            }
            return false;
        }

        return false;
    }

    /** O jogador desistiu: a partida termina como derrota. */
    public void desistir() {
        if (partidaEncerrada) {
            return;
        }
        finalizarVisualAtaqueBotSeNecessario();
        partidaEncerrada = true;
        turnoJogador = false;
        botAtacando = false;
        parar();
        notificarEstadoInteracao();
        // Sem esperar a animação de descarte da mão do bot: o resultado (e o som) sai na hora.
        if (resultadoListener != null) resultadoListener.aoResultado(false);
    }

    /** Ainda no primeiro turno do jogador (o bot nunca começou um turno). */
    public boolean isPrimeiroTurno() {
        return turnosBotIniciados == 0;
    }

    public boolean isPartidaEncerrada() {
        return partidaEncerrada;
    }

    private void finalizarPartidaComVitoria() {
        finalizarVisualAtaqueBotSeNecessario();
        partidaEncerrada = true;
        turnoJogador = false;
        botAtacando = false;
        parar();
        notificarEstadoInteracao();
        if (!ModoSobrevivencia.isAtivo()) {
            // A sobrevivência não mexe no progresso da campanha.
            GerenciadorNivelBot.registrarVitoria(
                    context,
                    GerenciadorNivelBot.getDungeonSelecionada(context),
                    nivelPartida
            );
        }
        notificarResultado(true);
    }

    private void notificarMoedasInimigosDestruidos() {
        for (CartaBase inimigo : inimigos) {
            notificarMoedaInimigoDestruido(inimigo);
        }
    }

    private void notificarMoedaInimigoDestruido(CartaBase inimigo) {
        if (inimigo == null
                || inimigosComMoedaNotificada.contains(inimigo)
                || !inimigo.cemiterio
                || inimigo.vida > 0
                || !ehInimigoCombate(inimigo)
                || !inimigos.contains(inimigo)) {
            return;
        }

        inimigosComMoedaNotificada.add(inimigo);
        limparAcaoBot(inimigo);
        if (moedaListener != null) {
            moedaListener.aoMoedaGanha(inimigo);
        }
    }

    private void notificarResultado(boolean vitoria) {
        descartarMaoBot(() -> {
            if (resultadoListener != null) resultadoListener.aoResultado(vitoria);
        });
    }

    private void finalizarVisualAtaqueBotSeNecessario() {
        if (botAtacando && animacao != null) {
            animacao.animFinalizarAtaqueBot(inimigos, null);
        }
    }

    private boolean hordaDestruida() {
        if (inimigos.isEmpty()) {
            return false;
        }

        for (CartaBase inimigo : inimigos) {
            if (inimigo != null && !inimigo.ehApoioInimigo()
                    && !inimigo.cemiterio && inimigo.vida > 0) {
                return false;
            }
        }

        return true;
    }

    private void mostrarTurno(boolean turnoDoJogador) {
        if (animacao != null && animacao.txtTurno != null) {
            if (turnoDoJogador && aguardandoLiberacaoEntradaJogador()) {
                animacao.animTurnoAguardandoJogador();
            } else {
                animacao.animTurno(turnoDoJogador, context);
            }
        }
    }

    private boolean aguardandoLiberacaoEntradaJogador() {
        return entradaHordaPendente || aguardandoEscolhaMelhoria;
    }

    private void notificarEstadoInteracao() {
        if (estadoInteracaoListener != null) {
            estadoInteracaoListener.aoEstadoInteracaoAlterado(jogadorPodeAgir());
        }
    }

    private static class AcaoCartaPendente {
        final CartaBase cartaEfeito;
        final String nomeCarta;
        final Baralho.TalentoDados talento;
        final int custoMana;
        final int cartasJogadasAntesNoTurno;
        final float origemHitX;
        final float origemHitY;
        final boolean compraAnimada;
        final boolean aplicarDefesaAoIniciar;
        final boolean consomeOrbeMagia;
        final boolean[] manaRecuperadaPorTalento = {false};
        boolean finalizada;
        /** Um talento duplicou o efeito e a cópia ainda vai rodar: os minions reagem só depois dela. */
        boolean copiaPendente;
        /** Veio da mão do jogador (conta como "carta jogada" para os minions 3, 5 e 6). */
        boolean jogadaDaMao;

        AcaoCartaPendente(CartaBase cartaEfeito, String nomeCarta, Baralho.TalentoDados talento,
                           int custoMana, int cartasJogadasAntesNoTurno,
                           float origemHitX, float origemHitY, boolean compraAnimada) {
            this(cartaEfeito, nomeCarta, talento, custoMana, cartasJogadasAntesNoTurno,
                    origemHitX, origemHitY, compraAnimada, false, true);
        }

        AcaoCartaPendente(CartaBase cartaEfeito, String nomeCarta, Baralho.TalentoDados talento,
                           int custoMana, int cartasJogadasAntesNoTurno,
                           float origemHitX, float origemHitY, boolean compraAnimada,
                           boolean aplicarDefesaAoIniciar, boolean consomeOrbeMagia) {
            this.cartaEfeito = cartaEfeito;
            this.nomeCarta = nomeCarta;
            this.talento = talento;
            this.custoMana = custoMana;
            this.cartasJogadasAntesNoTurno = cartasJogadasAntesNoTurno;
            this.origemHitX = origemHitX;
            this.origemHitY = origemHitY;
            this.compraAnimada = compraAnimada;
            this.aplicarDefesaAoIniciar = aplicarDefesaAoIniciar;
            this.consomeOrbeMagia = consomeOrbeMagia;
            this.jogadaDaMao = consomeOrbeMagia;
        }
    }
}
