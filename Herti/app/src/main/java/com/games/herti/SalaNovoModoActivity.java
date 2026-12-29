package com.games.herti;

import android.animation.Animator;
import android.animation.AnimatorListenerAdapter;
import android.animation.AnimatorSet;
import android.animation.ObjectAnimator;
import android.animation.ValueAnimator;
import android.content.Intent;
import android.graphics.Color;
import android.graphics.Path;
import android.graphics.PointF;
import android.graphics.RectF;
import android.graphics.Typeface;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.text.TextUtils;
import android.util.DisplayMetrics;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;
import android.view.ViewConfiguration;
import android.view.Window;
import android.view.animation.AccelerateDecelerateInterpolator;
import android.widget.Button;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;
import androidx.constraintlayout.widget.ConstraintLayout;
import androidx.core.content.ContextCompat;
import androidx.core.content.res.ResourcesCompat;
import androidx.core.widget.TextViewCompat;

import com.games.herti.Ferramentas.EstiloDrawable;
import com.games.herti.Ferramentas.EstiloUI;
import com.games.herti.Ferramentas.Animacao;
import com.games.herti.Ferramentas.FonteIdioma;
import com.games.herti.Ferramentas.PainelMenu;
import com.games.herti.Ferramentas.Sons;
import com.games.herti.Ferramentas.ArrasteCartaFx;
import com.games.herti.Ferramentas.MiraFlechaView;
import com.games.herti.Ferramentas.SharedPrefUtil;
import com.games.herti.Ferramentas.Suporte;
import com.games.herti.Ferramentas.TamanhoUI;
import com.games.herti.Ferramentas.Textos;
import com.games.herti.GameController.AcoesBot;
import com.games.herti.GameController.CartaBase;
import com.games.herti.GameController.DueloRegras;
import com.games.herti.GameController.Efeitos.Tipo;
import com.games.herti.GameController.GerenciadorHordaMasmorra;
import com.games.herti.GameController.EncontroNivel;
import com.games.herti.GameController.GerenciadorNivelBot;
import com.games.herti.GameController.GameControllerNovo;
import com.games.herti.StrokeTextView;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Random;
import java.util.Set;

public class SalaNovoModoActivity extends AppCompatActivity {
    public static final String EXTRA_MODO_FLORESTA_CAOS = "EXTRA_MODO_FLORESTA_CAOS";
    /** Modo Sobrevivência: minions aleatórios em sequência, do nível 1 ao máximo. */
    public static final String EXTRA_MODO_SOBREVIVENCIA = "EXTRA_MODO_SOBREVIVENCIA";
    public static final String EXTRA_MODO_DUELO = "EXTRA_MODO_DUELO";
    /** Abre a mesa do tutorial antes da partida pedida nos outros extras. */
    public static final String EXTRA_TUTORIAL = "EXTRA_TUTORIAL";
    /** Tutorial aberto pelas configurações: no fim volta para o menu, sem partida. */
    public static final String EXTRA_TUTORIAL_AVULSO = "EXTRA_TUTORIAL_AVULSO";
    public static String DECK_PLAYER_STRING = "";

    private ConstraintLayout viewPrincipal;
    private GameControllerNovo gameController;
    private Animacao animacao;
    private SalaNovoModoMao maoView;
    private SalaNovoModoCampoAnimador campoAnimador;
    private SalaNovoModoArmadura armaduraView;
    private ConstraintLayout viewCartaDetalheBg;
    private View viewResultado;
    private TextView txtResultado;
    private Button btnContinuar;
    private ConstraintLayout viewMoedasPartida;
    private TextView txtMoedasPartida;
    private ImageView imgMoedaPartida;
    private ConstraintLayout viewVidaHeroiPartida;
    private StrokeTextView txtVidaHeroiPartida;
    private ConstraintLayout viewUnidadesRestantesPartida;
    private TextView txtUnidadesRestantesPartida;
    private ImageView btnLojaPartida;
    private View imgTurnoSalaPartida;
    private View glowLojaPartida;
    private View viewLojaPartida;
    private AnimatorSet animacaoGlowLojaPartida;
    private boolean entradaInicialMaoPendente;
    private static final int QTD_CARTAS_MAO_INICIAL = 3;
    private static final int MOEDAS_POR_CARTA_DESTRUIDA = 1;
    private static final int CUSTO_TALENTO_LOJA = 3;
    private static final int TAMANHO_BOTAO_LOJA_DP = 58;
    private static final int MARGEM_GLOW_LOJA_DP = 4;
    private static final int ESPACO_UI_LOJA_TURNO_DP = 6;
    private static final int TAMANHO_MOEDA_ANIM_DP = 30;
    private static final int LARGURA_BARRA_TOPO_PARTIDA_DP = 75;
    private static final int MARGEM_TOPO_PARTIDA_DP = 16;
    private static final int TAMANHO_FILEIRA_HORDA = 3;
    private static final int MAX_SLOTS_HORDA = TAMANHO_FILEIRA_HORDA * 2;
    private static final float ESCALA_RESERVA_HORDA = 0.90f;
    private static final float ALPHA_RESERVA_HORDA = 0.75f;
    private static final float ESCALA_GLOW_LOJA_MIN = 0.96f;
    private static final float ESCALA_GLOW_LOJA_MAX = 1.03f;
    private static final long DURACAO_ANIM_MOEDA_MS = 560L;
    private static final long DURACAO_GLOW_LOJA_MS = 900L;
    public static String[] DROP_MELHORIA = {"carta_clava", "talento5"};

    private CartaBase heroiJogador;
    private final List<CartaBase> maoJogador = new ArrayList<>();
    private final List<CartaBase> inimigos = new ArrayList<>();
    private final List<String> filaEntradaHorda = new ArrayList<>();
    private final List<List<String>> filasEntradaHordaPorColuna = new ArrayList<>();
    private final List<String> chefesPendentesHorda = new ArrayList<>();
    private final Set<CartaBase> inimigosHordaComMorteRegistrada = new LinkedHashSet<>();
    private final List<String> cartasCompra = new ArrayList<>();
    private final Handler handlerLongClick = new Handler(Looper.getMainLooper());
    private GerenciadorHordaMasmorra gerenciadorHorda;
    private boolean entradaHordaEmAndamento;
    private View viewEscolhaMelhoria;
    private boolean escolhaMelhoriaAberta;
    private boolean escolhaMelhoriaRetomaHordaAtual;
    private boolean chefeFinalAguardandoDrop;
    private boolean encerrarPartidaAposEscolhaMelhoria;
    private boolean modoFlorestaCaos;
    private boolean modoSobrevivencia;
    /** Campanha: as 3 rodadas de drop de talento ainda vão aparecer antes do primeiro turno. */
    private boolean dropTalentosCampanhaPendente;
    private static final int RODADAS_DROP_TALENTO_CAMPANHA = 3;
    /** Cartas do deck do jogador (para sortear o drop da sobrevivência). */
    private final List<String> deckPartidaNomes = new ArrayList<>();
    private boolean transicaoNivelSobrevivencia;
    private boolean modoDuelo;
    private boolean jogadorPodeAgirPartida;
    private boolean reservasHordaLiberadas;
    private final Random randomMelhoria = new Random();
    private int moedasPartida;
    private int versaoInteracaoMao;
    private int versaoAutoPassarTurno;
    private int indiceEntradaHorda;
    private CartaBase cartaArrastadaMao;

    private enum TipoOpcaoMelhoria {
        CARTA,
        TALENTO
    }

    private static class OpcaoMelhoria {
        final TipoOpcaoMelhoria tipo;
        final String nomeCarta;
        final Baralho.TalentoDados talento;

        private OpcaoMelhoria(TipoOpcaoMelhoria tipo, String nomeCarta, Baralho.TalentoDados talento) {
            this.tipo = tipo;
            this.nomeCarta = nomeCarta;
            this.talento = talento;
        }

        static OpcaoMelhoria carta(String nomeCarta) {
            return new OpcaoMelhoria(TipoOpcaoMelhoria.CARTA, nomeCarta, null);
        }

        static OpcaoMelhoria talento(Baralho.TalentoDados talento) {
            return new OpcaoMelhoria(TipoOpcaoMelhoria.TALENTO, null, talento);
        }
    }

    /** Fundo desenhado com a cara do guardião atual (substitui o lotr5 na campanha e na sobrevivência). */
    private com.games.herti.Ferramentas.FundoGuardiaoView fundoGuardiao;

    /**
     * Troca o fundo da mesa pelo do guardião informado ("minion1".."minion6"). O novo fundo entra
     * com fade por cima do anterior, que só é removido quando o novo fica pronto.
     */
    /**
     * Fundos dinâmicos por guardião desligados por enquanto (17/12/2026): a mesa fica sempre com o
     * lotr5 do layout. Troque para {@code true} para voltar a usá-los.
     */
    private static final boolean FUNDOS_DINAMICOS_ATIVOS = false;

    /**
     * Guardiões que usam o fundo em imagem mesmo com os fundos dinâmicos desligados
     * (ver FundoGuardiaoView.imagemDoGuardiao): minion2 = bg_lava, minion5 (gelo) = bg_gelo,
     * minion6 (último) = bg_mistico (18/12/2026).
     */
    private static final java.util.Set<String> FUNDOS_IMAGEM_SEMPRE =
            new java.util.HashSet<>(java.util.Arrays.asList("minion2", "minion5", "minion6"));

    private void aplicarFundoGuardiao(String guardiao) {
        if (!FUNDOS_DINAMICOS_ATIVOS && !FUNDOS_IMAGEM_SEMPRE.contains(guardiao)) return;
        if (guardiao == null || !guardiao.startsWith("minion")) return;
        if (fundoGuardiao != null && guardiao.equals(fundoGuardiao.getGuardiao())) return;
        ViewGroup raiz = findViewById(R.id.viewMain);
        View imagemPadrao = findViewById(R.id.imgBackground);
        if (raiz == null || imagemPadrao == null) return;
        final View anterior = fundoGuardiao;
        final com.games.herti.Ferramentas.FundoGuardiaoView[] novo = new com.games.herti.Ferramentas.FundoGuardiaoView[1];
        novo[0] = new com.games.herti.Ferramentas.FundoGuardiaoView(this, guardiao, () -> {
            imagemPadrao.setVisibility(View.GONE);
            if (anterior != null && anterior.getParent() == raiz) raiz.removeView(anterior);
        });
        fundoGuardiao = novo[0];
        // Logo acima do fundo atual (imagem padrão ou fundo do guardião anterior).
        int indice = raiz.indexOfChild(anterior != null ? anterior : imagemPadrao) + 1;
        raiz.addView(novo[0], indice,
                new ViewGroup.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
    }

    @Override
    protected void attachBaseContext(android.content.Context base) {
        super.attachBaseContext(com.games.herti.Ferramentas.EstiloUI.aplicar(base));
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_sala_novo_modo);
        com.games.herti.Ferramentas.Progresso.iniciar(this);
        // A vitória já seleciona a próxima fase: guarda aqui a fase enfrentada (para as moedas do menu).
        faseDaPartida = com.games.herti.GameController.GerenciadorNivelBot.getNivelSelecionado(this);
        boolean vemDoPortal = getIntent().getBooleanExtra(com.games.herti.Ferramentas.PortalTransicao.EXTRA_PORTAL, false);
        SalaNovoModoCampoAnimador.atrasoAbertura = vemDoPortal ? ATRASO_DISTRIBUICAO_PORTAL_MS : 0L;
        com.games.herti.Ferramentas.PortalTransicao.revelar(this);
        modoFlorestaCaos = getIntent().getBooleanExtra(EXTRA_MODO_FLORESTA_CAOS, false);
        modoSobrevivencia = getIntent().getBooleanExtra(EXTRA_MODO_SOBREVIVENCIA, false);
        modoTutorial = getIntent().getBooleanExtra(EXTRA_TUTORIAL, false);
        if (modoTutorial) {
            // A mesa do tutorial é sempre a mesma; o modo escolhido só vale para a partida seguinte.
            modoFlorestaCaos = false;
            modoSobrevivencia = false;
            faseDaPartida = 1;
        }
        if (modoSobrevivencia) {
            com.games.herti.GameController.ModoSobrevivencia.iniciar(System.nanoTime());
            // Sem fase da campanha: o menu não anima moedas saindo de uma carta de fase.
            faseDaPartida = 0;
        } else {
            com.games.herti.GameController.ModoSobrevivencia.encerrar();
        }
        // O modo Duelo foi removido do jogo: toda partida é no modo Normal.
        modoDuelo = false;
        dropTalentosCampanhaPendente = !modoSobrevivencia && !modoFlorestaCaos && !modoTutorial;
        // Fundo com a cara do guardião (o modo Floresta do Caos mantém o fundo padrão).
        if (!modoFlorestaCaos) {
            aplicarFundoGuardiao(modoSobrevivencia
                    ? com.games.herti.GameController.ModoSobrevivencia.getMinionAtual()
                    : com.games.herti.GameController.EncontroNivel.getGuardiaoDaFase(faseDaPartida));
        }

        Window window = getWindow();
        window.getDecorView().setBackgroundColor(getColor(R.color.black));
        getWindow().getDecorView().setSystemUiVisibility(
                View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN |
                        View.SYSTEM_UI_FLAG_LAYOUT_STABLE |
                        View.SYSTEM_UI_FLAG_HIDE_NAVIGATION |
                        View.SYSTEM_UI_FLAG_FULLSCREEN |
                        View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY
        );

        garantirTamanhoTela();
        TamanhoUI.inicializar(this);
        TamanhoUI.aplicarLayout(findViewById(android.R.id.content));
        getUi();
        FonteIdioma.aplicarFonteSistemaQuandoNecessario(getWindow().getDecorView());
        configurarResultado();
        // Ordem da abertura: cartas principais no campo, depois a mão e por fim a UI e o rótulo de turno.
        animacao.bloquearTurno();
        if (modoDuelo) {
            configurarPartidaDuelo();
        } else {
            configurarPartida();
        }
        esconderUiAbertura();
        animarAberturaMesa();
        if (modoTutorial) iniciarTutorial();
        configurarBotaoVoltar();
        // Depois da distribuição inicial, as próximas entradas (novas waves) voltam ao ritmo normal.
        new Handler(Looper.getMainLooper()).postDelayed(
                () -> SalaNovoModoCampoAnimador.atrasoAbertura = 0L, ATRASO_DISTRIBUICAO_PORTAL_MS + 200L);
    }

    private static final long ATRASO_DISTRIBUICAO_PORTAL_MS = 480L;
    /** A mão começa quando as cartas do campo já pousaram (ordem × 70ms na mão). */
    private static final int ORDEM_ENTRADA_MAO_APOS_CAMPO = 8;
    private static final long DURACAO_ENTRADA_UI_MS = 320L;
    /** Segurança: libera a UI mesmo se a entrada da mão não avisar. */
    private static final long LIMITE_LIBERAR_UI_MS = 2600L;
    /** Campanha: tempo para as cartas do campo pousarem antes do primeiro drop de talento. */
    private static final long ATRASO_UI_ANTES_DROP_TALENTO_MS = 1100L;
    /** Depois dos drops de talento, a faixa do turno espera a mão terminar de entrar. */
    private boolean liberarTurnoAposEntradaMao;
    private boolean uiAberturaPendente;
    /** Durante a horda inicial o bot entra sem o atraso extra das waves. */
    private boolean entradaHordaAbertura;

    /** UI do topo e orbes ficam transparentes até a mão terminar de entrar. */
    private void esconderUiAbertura() {
        uiAberturaPendente = true;
        for (View v : getViewsUiAbertura()) {
            v.animate().cancel();
            v.setAlpha(0f);
        }
        // Com os drops da Campanha a mão espera: a UI entra assim que o campo pousar.
        long limite = dropTalentosCampanhaPendente ? ATRASO_UI_ANTES_DROP_TALENTO_MS : LIMITE_LIBERAR_UI_MS;
        new Handler(Looper.getMainLooper()).postDelayed(this::liberarUiAbertura,
                SalaNovoModoCampoAnimador.atrasoAbertura + limite);
    }

    private void liberarUiAbertura() {
        if (!uiAberturaPendente || isFinishing()) {
            return;
        }
        uiAberturaPendente = false;
        int i = 0;
        for (View v : getViewsUiAbertura()) {
            // A HUD sobe de baixo (vem "de trás" da mão); o resto desce de leve.
            v.setTranslationY(v == hudJogador || v == brasaoVidaHud || viewsExtrasHud.contains(v)
                    ? getDp(18) : -getDp(6));
            v.animate().alpha(1f).translationY(0f)
                    .setStartDelay(i++ * 40L)
                    .setDuration(DURACAO_ENTRADA_UI_MS)
                    .setInterpolator(new android.view.animation.DecelerateInterpolator())
                    .start();
        }
        if (dropTalentosCampanhaPendente) {
            // Campanha: os 3 drops de talento vêm antes do primeiro turno; a faixa do turno espera.
            dropTalentosCampanhaPendente = false;
            new Handler(Looper.getMainLooper()).postDelayed(() -> iniciarDropTalentosCampanha(() -> {
                if (maoView != null && entradaInicialMaoPendente) {
                    // Só agora a mão entra; a faixa do turno vem quando ela terminar.
                    liberarTurnoAposEntradaMao = true;
                    maoView.retomarEntrada();
                } else if (animacao != null) {
                    animacao.liberarTurno(this, true);
                }
            }), DURACAO_ENTRADA_UI_MS + 150L);
        } else if (animacao != null) {
            // No modo normal o turno é atualizado logo em seguida pelo controlador; no duelo repete o pendente.
            animacao.liberarTurno(this, modoDuelo);
        }
        if (modoSobrevivencia) {
            mostrarBannerNivelSobrevivencia(null);
        }
    }

    // ===================== HUD do jogador (barra acima da mão) =====================

    /** Medidas da HUD em "unidades" (1u = 1% da largura), para escalar com qualquer tela. */
    private static final float HUD_ALTURA_U = 24f;
    private static final float HUD_BARRA_U = 13.5f;
    private static final float HUD_MARGEM_U = 2.5f;
    /** Estilo central: deslocamento do conjunto armadura/vida/mana em relação ao meio da tela. */
    private static final float HUD_CENTRAL_DESLOCAMENTO_U = 0f;
    private static final float HUD_CENTRAL_TURNO_U = 15.5f;
    private static final float HUD_PILHA_MARGEM_U = 2.5f;
    private static final float HUD_PILHA_LARGURA_U = 13f;
    /** Na barra de cima a pilha é menor, para caber inteira dentro da faixa. */
    private static final float HUD_PILHA_LARGURA_BARRA_U = 8.4f;
    private static final float HUD_VIDA_U = 18f;
    private static final float HUD_MANA_U = 11f;
    private static final float HUD_ARMADURA_U = 11f;
    private static final float HUD_TURNO_U = 18.5f;
    private static final float HUD_ESPACO_U = 1.5f;
    /**
     * Visual da HUD: 1 = barra com textura (atual), 2 = painel flutuante arredondado,
     * 3 = brasão central (vida no meio, mana e armadura nas laterais),
     * 4 = painel do menu (mesmo formato dos painéis do menu/loja/deck, botão laranja de turno).
     */
    private static final int ESTILO_HUD = 3;
    /** Cores da HUD (fundo da barra, medalhão, bandeja e linha). Ver TEMAS_HUD. */
    private static final int TEMA_HUD = 5;

    /** Paleta de um tema da HUD. */
    private static final class TemaHud {
        final String nome;
        final int fundoTopo, fundoBase, linha, medalhaoTopo, medalhaoBase, bandejaTopo, bandejaBase;
        final int alphaTextura;

        TemaHud(String nome, int alphaTextura, int fundoTopo, int fundoBase, int linha,
                int medalhaoTopo, int medalhaoBase, int bandejaTopo, int bandejaBase) {
            this.nome = nome;
            this.alphaTextura = alphaTextura;
            this.fundoTopo = fundoTopo;
            this.fundoBase = fundoBase;
            this.linha = linha;
            this.medalhaoTopo = medalhaoTopo;
            this.medalhaoBase = medalhaoBase;
            this.bandejaTopo = bandejaTopo;
            this.bandejaBase = bandejaBase;
        }
    }

    private static final TemaHud[] TEMAS_HUD = {
            // 0: bronze (atual) — textura marrom com linha dourada.
            new TemaHud("bronze", 255, 0x5A000000, 0xBE000000, 0xFFE0A24A,
                    0xFF2E241A, 0xFF0C0906, 0xCD080604, 0xF0040302),
            // 1: obsidiana — grafite azulado com linha prateada.
            new TemaHud("obsidiana", 90, 0xE6232A34, 0xF50D1116, 0xFFC9D4E0,
                    0xFF2A323D, 0xFF0B0E12, 0xEB0E1218, 0xF805070A),
            // 2: arcano — roxo profundo com linha violeta.
            new TemaHud("arcano", 90, 0xE62A1A3E, 0xF5110A1C, 0xFFB98BFF,
                    0xFF35204D, 0xFF100818, 0xEB140C20, 0xF808040E),
            // 3: esmeralda — verde escuro com linha jade.
            new TemaHud("esmeralda", 90, 0xE6143026, 0xF5061410, 0xFF6FE3A8,
                    0xFF1A3A2E, 0xFF06120D, 0xEB0A1A14, 0xF8030A07),
            // 4: carmesim — vinho com linha dourada clara.
            new TemaHud("carmesim", 90, 0xE63A1418, 0xF5170609, 0xFFF4CE7A,
                    0xFF46181D, 0xFF140507, 0xEB1C080B, 0xF80B0304),
            // 5: azul do menu — mesmo azul dos painéis do menu/loja/deck (ui_painel_topo ->
            // ui_painel_base), sem textura, com filete dourado (ui_destaque).
            new TemaHud("azul_menu", 0, 0xF524384C, 0xFA12202E, 0xFFF2C14E,
                    0xFF2D4560, 0xFF0E1A26, 0xE012202E, 0xF5080F18),
    };

    private boolean temaAzulMenu() {
        return "azul_menu".equals(temaHud().nome);
    }

    /**
     * Fundo no padrão dos painéis do app, de ponta a ponta e opaco: degradê azul-ardósia, linha de
     * borda em cima e embaixo (sem bordas laterais), faixa clara de cabeçalho e filete amarelo.
     */
    private Drawable criarFundoPainelMenuHud() {
        int estilo = EstiloUI.de(this);
        if (estilo != EstiloUI.ATUAL) return new EstiloDrawable(getResources(), estilo, "hud_barra");
        int borda = Math.max(1, getDp(1));
        GradientDrawable linhaBorda = new GradientDrawable();
        linhaBorda.setColor(getColor(R.color.ui_borda));
        GradientDrawable corpo = new GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM,
                new int[]{getColor(R.color.ui_painel_topo), getColor(R.color.ui_painel_base)});
        // Faixa clara no topo, como o cabeçalho dos painéis (opaca, sobre o corpo).
        GradientDrawable cabecalho = new GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM,
                new int[]{0xFF34506B, getColor(R.color.ui_painel_topo)});
        Drawable filete = getDrawable(R.drawable.bg_filete_destaque);
        android.graphics.drawable.LayerDrawable camadas = new android.graphics.drawable.LayerDrawable(
                new Drawable[]{linhaBorda, corpo, cabecalho, filete});
        camadas.setLayerInset(1, 0, borda, 0, borda);
        camadas.setLayerInset(2, 0, borda, 0, 0);
        camadas.setLayerHeight(2, u(4.5f));
        camadas.setLayerInset(3, 0, borda, 0, 0);
        camadas.setLayerHeight(3, Math.max(2, getDp(2)));
        return camadas;
    }

    private TemaHud temaHud() {
        return TEMAS_HUD[Math.max(0, Math.min(TEMAS_HUD.length - 1, TEMA_HUD))];
    }

    /** Espessura da linha de cima da barra. */
    private int espessuraLinhaHud() {
        return Math.max(2, u(0.45f));
    }
    private FrameLayout hudJogador;
    private TextView txtHudMana;
    private View orbeHudMana;
    private View anelHudTurno;
    private ObjectAnimator animacaoAnelTurno;
    private int hudTopo;

    private float unidadeHud() {
        int largura = TamanhoUI.displayMetrics.widthPixels;
        int altura = TamanhoUI.displayMetrics.heightPixels;
        // Em telas largas (tablet) a HUD não cresce além do que cabe na altura.
        return Math.min(largura, altura * 0.5f) / 100f;
    }

    private int u(float valor) {
        return Math.round(unidadeHud() * valor);
    }

    /** Topo da HUD: logo acima da carta mais alta do leque da mão. */
    private int calcularTopoHud() {
        int alturaCartaMao = TamanhoUI.getTamanhoCarta(true).height;
        int topoMao = TamanhoUI.displayMetrics.heightPixels - (int) (alturaCartaMao * 0.90f);
        return topoMao - u(3.5f) - u(HUD_ALTURA_U);
    }

    /** Onde fica a orbe de vida do jogador: ponta esquerda da HUD, saltando da barra. */
    private ConstraintLayout.LayoutParams getParamsVidaHud() {
        if (ESTILO_HUD == 4) {
            int tamanho = u(PAINEL_ORBE_VIDA_U);
            ConstraintLayout.LayoutParams params = new ConstraintLayout.LayoutParams(tamanho, tamanho);
            params.startToStart = ConstraintLayout.LayoutParams.PARENT_ID;
            params.topToTop = ConstraintLayout.LayoutParams.PARENT_ID;
            float esquerdaChip = PAINEL_MARGEM_U + PAINEL_RESPIRO_U;
            params.leftMargin = u(esquerdaChip + (PAINEL_CHIP_VIDA_U - PAINEL_ORBE_VIDA_U) / 2f);
            // Centro da orbe na linha do meio do conteúdo do painel.
            params.topMargin = hudTopo + u(HUD_ALTURA_U) - u(painelBaseLinhaU()) - tamanho / 2;
            return params;
        }
        boolean central = ESTILO_HUD == 3;
        int tamanho = u(central ? 19f : HUD_VIDA_U);
        ConstraintLayout.LayoutParams params = new ConstraintLayout.LayoutParams(tamanho, tamanho);
        params.startToStart = ConstraintLayout.LayoutParams.PARENT_ID;
        params.topToTop = ConstraintLayout.LayoutParams.PARENT_ID;
        params.leftMargin = central
                ? (TamanhoUI.displayMetrics.widthPixels - tamanho) / 2 - u(HUD_CENTRAL_DESLOCAMENTO_U)
                : u(HUD_MARGEM_U);
        params.topMargin = hudTopo + u(HUD_ALTURA_U) - tamanho - u(central ? 2f : 1f);
        return params;
    }

    private void criarHudJogador() {
        hudTopo = calcularTopoHud();
        hudJogador = new FrameLayout(this);
        // Mesma regra das cartas: os números da HUD mantêm a fonte das cartas em qualquer idioma.
        Suporte.marcarViewCarta(hudJogador);
        hudJogador.setClipChildren(false);
        hudJogador.setClipToPadding(false);
        ConstraintLayout.LayoutParams paramsHud = new ConstraintLayout.LayoutParams(
                ConstraintLayout.LayoutParams.MATCH_PARENT, u(HUD_ALTURA_U));
        paramsHud.startToStart = ConstraintLayout.LayoutParams.PARENT_ID;
        paramsHud.endToEnd = ConstraintLayout.LayoutParams.PARENT_ID;
        paramsHud.topToTop = ConstraintLayout.LayoutParams.PARENT_ID;
        paramsHud.topMargin = hudTopo;

        switch (ESTILO_HUD) {
            case 2:
                montarHudFlutuante();
                break;
            case 3:
                montarHudCentral();
                break;
            case 4:
                montarHudPainel();
                break;
            default:
                montarHudBarra();
                break;
        }

        // Sem loja na partida: a HUD não tem mais botão de loja nem o ouro da partida.

        aplicarEstadoBotaoHud(imgTurnoSalaPartida, false);

        // Bandeja atrás da mão: da barra até a borda de baixo, para o campo não parecer cortado.
        View bandejaMao = new View(this);
        bandejaMao.setBackground(criarFundoBandejaMao());
        bandejaMao.setClickable(false);
        // 70% de opacidade (o campo aparece atrás da mão); no tema azul do menu, opaca.
        bandejaMao.setAlpha(temaAzulMenu() ? 1f : 0.7f);
        ConstraintLayout.LayoutParams paramsBandeja = new ConstraintLayout.LayoutParams(
                ConstraintLayout.LayoutParams.MATCH_PARENT, 0);
        paramsBandeja.startToStart = ConstraintLayout.LayoutParams.PARENT_ID;
        paramsBandeja.endToEnd = ConstraintLayout.LayoutParams.PARENT_ID;
        paramsBandeja.topToTop = ConstraintLayout.LayoutParams.PARENT_ID;
        paramsBandeja.bottomToBottom = ConstraintLayout.LayoutParams.PARENT_ID;
        paramsBandeja.topMargin = hudTopo + u(HUD_ALTURA_U) - u(HUD_BARRA_U * 0.5f);
        viewPrincipal.addView(bandejaMao, paramsBandeja);
        viewPrincipal.addView(hudJogador, paramsHud);
        if (brasaoVidaHud != null) {
            viewPrincipal.addView(brasaoVidaHud);
        }
        criarPilhasPartida();
    }

    // ---------- Pilhas de compra e descarte ----------
    // Descarte à esquerda e compra à direita, na bandeja da mão. Tocar abre as cartas da pilha.

    private TextView txtPilhaCompra;
    /** Pilhas e passar turno (fora da HUD): entram junto com ela na abertura da partida. */
    private final List<View> viewsExtrasHud = new ArrayList<>();
    private TextView txtPilhaDescarte;
    private FrameLayout overlayPilha;

    private void criarPilhasPartida() {
        txtPilhaDescarte = adicionarPilhaPartida(R.drawable.ic_pilha_descarte, true,
                v -> abrirPilhaPartida(false));
        txtPilhaCompra = adicionarPilhaPartida(R.drawable.ic_pilha_compra, false,
                v -> abrirPilhaPartida(true));
        atualizarPilhasPartida();
    }

    private TextView adicionarPilhaPartida(int icone, boolean esquerda, View.OnClickListener clique) {
        boolean naBarra = ESTILO_HUD == 3;
        int largura = u(naBarra ? HUD_PILHA_LARGURA_BARRA_U : HUD_PILHA_LARGURA_U);
        int altura = Math.round(largura * 1.25f);
        int badge = u(naBarra ? 5.5f : 7.5f);
        FrameLayout pilha = new FrameLayout(this);
        pilha.setClipChildren(false);
        pilha.setClickable(true);
        pilha.setOnClickListener(clique);

        ImageView img = new ImageView(this);
        img.setImageResource(icone);
        img.setScaleType(ImageView.ScaleType.FIT_CENTER);
        pilha.addView(img, new FrameLayout.LayoutParams(largura, altura, Gravity.TOP | Gravity.CENTER_HORIZONTAL));

        // Contador: círculo escuro com borda dourada na base da pilha.
        StrokeTextView contador = new StrokeTextView(this);
        configurarTextoNumeroHud(contador);
        contador.setGravity(Gravity.CENTER);
        int respiro = Math.round(badge * 0.2f);
        contador.setPadding(respiro, respiro, respiro, respiro);
        GradientDrawable fundo = new GradientDrawable();
        fundo.setShape(GradientDrawable.OVAL);
        fundo.setColor(getColor(R.color.ui_painel_base));
        fundo.setStroke(Math.max(2, u(0.5f)), getColor(R.color.ui_destaque));
        contador.setBackground(fundo);
        FrameLayout.LayoutParams paramsContador = new FrameLayout.LayoutParams(badge, badge,
                Gravity.BOTTOM | Gravity.CENTER_HORIZONTAL);
        pilha.addView(contador, paramsContador);

        ConstraintLayout.LayoutParams params = new ConstraintLayout.LayoutParams(
                largura, altura + badge / 2);
        params.topToTop = ConstraintLayout.LayoutParams.PARENT_ID;
        float margem = 3f;
        if (ESTILO_HUD == 3) {
            // Na barra de cima, inteira dentro da faixa e centrada nela.
            // Descarte na ponta esquerda, compra na ponta direita.
            float barra = temaAzulMenu() ? 16f : 13f;
            params.topMargin = hudTopo + u(HUD_ALTURA_U) - u(barra) / 2 - (altura + badge / 2) / 2;
            margem = HUD_PILHA_MARGEM_U;
        } else {
            params.topMargin = hudTopo + u(HUD_ALTURA_U) + u(4f);
        }
        if (esquerda) {
            params.startToStart = ConstraintLayout.LayoutParams.PARENT_ID;
            params.leftMargin = u(margem);
        } else {
            params.endToEnd = ConstraintLayout.LayoutParams.PARENT_ID;
            params.rightMargin = u(margem);
        }
        // Abaixo das cartas da mão (que ficam por cima se o leque abrir até aqui).
        pilha.setTranslationZ(getDp(2));
        viewPrincipal.addView(pilha, params);
        viewsExtrasHud.add(pilha);
        return contador;
    }

    private void atualizarPilhasPartida() {
        if (txtPilhaCompra == null || txtPilhaDescarte == null) return;
        int compra = gameController != null ? gameController.getCartasPilhaCompra().size() : cartasCompra.size();
        int descarte = gameController != null ? gameController.getCartasPilhaDescarte().size() : 0;
        txtPilhaCompra.setText(String.valueOf(compra));
        txtPilhaDescarte.setText(String.valueOf(descarte));
    }

    /** Mostra as cartas de uma pilha (compra em ordem alfabética, para não revelar a ordem). */
    private void abrirPilhaPartida(boolean compra) {
        if (overlayPilha != null || gameController == null) return;
        // Cada carta vem com o talento da cópia (drop da partida ou equipado no baralho).
        List<GameControllerNovo.CartaPilha> cartas = gameController.getCartasPilhaComTalento(compra);
        cartas.sort((a, b) -> a.nome.compareTo(b.nome));
        Sons.tocar(Sons.CLIQUE);

        overlayPilha = new FrameLayout(this);
        overlayPilha.setBackgroundColor(0xD9000000);
        overlayPilha.setClickable(true);
        overlayPilha.setTranslationZ(getDp(80));
        overlayPilha.setOnClickListener(v -> fecharPilhaPartida());

        int larguraTela = TamanhoUI.displayMetrics.widthPixels;
        int larguraPainel = Math.min(larguraTela - 2 * getDp(16), getDp(460));
        String titulo = Textos.t(compra ? Textos.PARTIDA_PILHA_COMPRA : Textos.PARTIDA_PILHA_DESCARTE)
                + " (" + cartas.size() + ")";
        LinearLayout painel = PainelMenu.criar(this, titulo);
        PainelMenu.aplicarLosango((TextView) painel.getChildAt(0), true);
        painel.setOnClickListener(v -> fecharPilhaPartida());
        LinearLayout conteudo = PainelMenu.conteudo(painel);

        if (cartas.isEmpty()) {
            TextView vazio = new TextView(this);
            vazio.setText(Textos.t(Textos.PARTIDA_PILHA_VAZIA));
            vazio.setTextColor(getColor(R.color.ui_texto_apagado));
            vazio.setTextSize(TypedValue.COMPLEX_UNIT_SP, 15);
            vazio.setGravity(Gravity.CENTER);
            vazio.setPadding(0, getDp(18), 0, getDp(18));
            conteudo.addView(vazio, new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT));
        } else {
            int colunas = 4;
            int espaco = getDp(8);
            int larguraUtil = larguraPainel - getDp(30);
            int larguraCarta = (larguraUtil - espaco * (colunas - 1)) / colunas;
            int alturaCarta = Math.round(larguraCarta * 1.456f);
            LinearLayout linha = null;
            for (int i = 0; i < cartas.size(); i++) {
                if (i % colunas == 0) {
                    linha = new LinearLayout(this);
                    linha.setOrientation(LinearLayout.HORIZONTAL);
                    LinearLayout.LayoutParams paramsLinha = new LinearLayout.LayoutParams(
                            LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
                    if (i > 0) paramsLinha.topMargin = espaco;
                    conteudo.addView(linha, paramsLinha);
                }
                ConstraintLayout.LayoutParams paramsCarta = new ConstraintLayout.LayoutParams(larguraCarta, alturaCarta);
                CartaBase carta = Suporte.criarCarta(cartas.get(i).nome, this, paramsCarta, paramsCarta,
                        Suporte.ModoCarta.DECK);
                if (cartas.get(i).talento != null) {
                    Suporte.mostrarTalento(carta, cartas.get(i).talento);
                }
                View viewCarta = carta.view(CartaBase.VIEW_CARTA);
                FrameLayout envolucro = new FrameLayout(this) {
                    @Override
                    public boolean onInterceptTouchEvent(MotionEvent ev) {
                        return true;
                    }
                };
                envolucro.addView(viewCarta, new FrameLayout.LayoutParams(larguraCarta, alturaCarta));
                LinearLayout.LayoutParams paramsEnv = new LinearLayout.LayoutParams(larguraCarta, alturaCarta);
                if (i % colunas > 0) paramsEnv.leftMargin = espaco;
                linha.addView(envolucro, paramsEnv);
            }
        }

        TextView dica = new TextView(this);
        dica.setText(Textos.t(Textos.PARTIDA_TOQUE_FECHAR));
        dica.setTextColor(getColor(R.color.ui_texto_apagado));
        dica.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13);
        dica.setGravity(Gravity.CENTER);
        dica.setPadding(0, getDp(10), 0, getDp(4));
        conteudo.addView(dica, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT));

        ScrollView rolagem = new ScrollView(this);
        rolagem.setFillViewport(false);
        rolagem.setClipToPadding(false);
        rolagem.setPadding(0, getDp(40), 0, getDp(40));
        FrameLayout centro = new FrameLayout(this);
        centro.setMinimumHeight(TamanhoUI.displayMetrics.heightPixels - getDp(80));
        centro.setOnClickListener(v -> fecharPilhaPartida());
        centro.addView(painel, new FrameLayout.LayoutParams(larguraPainel,
                FrameLayout.LayoutParams.WRAP_CONTENT, Gravity.CENTER));
        rolagem.addView(centro, new ScrollView.LayoutParams(
                ScrollView.LayoutParams.MATCH_PARENT, ScrollView.LayoutParams.WRAP_CONTENT));
        overlayPilha.addView(rolagem, new FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT));

        ConstraintLayout.LayoutParams paramsOverlay = new ConstraintLayout.LayoutParams(
                ConstraintLayout.LayoutParams.MATCH_PARENT, ConstraintLayout.LayoutParams.MATCH_PARENT);
        viewPrincipal.addView(overlayPilha, paramsOverlay);
        overlayPilha.setAlpha(0f);
        overlayPilha.animate().alpha(1f).setDuration(160).start();
        painel.setScaleX(0.92f);
        painel.setScaleY(0.92f);
        painel.animate().scaleX(1f).scaleY(1f).setDuration(200)
                .setInterpolator(new android.view.animation.DecelerateInterpolator()).start();
    }

    private void fecharPilhaPartida() {
        FrameLayout overlay = overlayPilha;
        if (overlay == null) return;
        overlayPilha = null;
        overlay.animate().alpha(0f).setDuration(140).withEndAction(() -> viewPrincipal.removeView(overlay)).start();
    }

    // ---------- Estilo 1: barra com textura (atual) ----------

    private void montarHudBarra() {
        // Sombra suave acima da barra para destacá-la do campo.
        View sombra = new View(this);
        sombra.setBackground(new GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM,
                new int[]{Color.TRANSPARENT, Color.argb(120, 0, 0, 0)}));
        FrameLayout.LayoutParams paramsSombra = new FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT, u(5f), Gravity.BOTTOM);
        paramsSombra.bottomMargin = u(HUD_BARRA_U);
        hudJogador.addView(sombra, paramsSombra);

        View barra = new View(this);
        barra.setBackground(criarFundoBarraHud(u(HUD_BARRA_U)));
        hudJogador.addView(barra, new FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT, u(HUD_BARRA_U), Gravity.BOTTOM));

        // Mana e armadura ao lado da vida (a vida é a carta do jogador, posicionada por cima da HUD).
        float esquerdaMana = HUD_MARGEM_U + HUD_VIDA_U + HUD_ESPACO_U * 0.5f;
        adicionarOrbeManaHud(HUD_MANA_U, esquerdaMana, (HUD_BARRA_U - HUD_MANA_U) / 2f);
        adicionarOrbeArmaduraHud(HUD_ARMADURA_U, esquerdaMana + HUD_MANA_U + HUD_ESPACO_U * 0.6f,
                (HUD_BARRA_U - HUD_ARMADURA_U) / 2f);
        adicionarBotaoTurnoHud(HUD_TURNO_U, HUD_MARGEM_U, 1.5f, false);
    }

    // ---------- Estilo 2: painel flutuante arredondado ----------

    private void montarHudFlutuante() {
        float altura = 12.5f;
        float orbe = 10f;
        float esquerdaPainel = HUD_MARGEM_U + HUD_VIDA_U * 0.5f;
        float esquerdaMana = HUD_MARGEM_U + HUD_VIDA_U + 2f;
        float esquerdaArmadura = esquerdaMana + orbe + 1.5f;
        float fimPainel = esquerdaArmadura + orbe + 3f;
        float base = 2.2f;

        // Cápsula escura com filete dourado; a vida encaixa na ponta esquerda.
        View painel = new View(this);
        GradientDrawable fundo = new GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM,
                new int[]{Color.argb(235, 34, 28, 22), Color.argb(240, 10, 8, 6)});
        fundo.setCornerRadius(u(altura) / 2f);
        fundo.setStroke(Math.max(2, u(0.45f)), Color.parseColor("#FFE0A24A"));
        painel.setBackground(fundo);
        painel.setElevation(u(1.2f));
        FrameLayout.LayoutParams paramsPainel = new FrameLayout.LayoutParams(
                u(fimPainel - esquerdaPainel), u(altura), Gravity.BOTTOM | Gravity.START);
        paramsPainel.leftMargin = u(esquerdaPainel);
        paramsPainel.bottomMargin = u(base);
        hudJogador.addView(painel, paramsPainel);

        float meio = base + (altura - orbe) / 2f;
        adicionarOrbeManaHud(orbe, esquerdaMana, meio).setElevation(u(1.3f));
        adicionarOrbeArmaduraHud(orbe, esquerdaArmadura, meio).setElevation(u(1.3f));

        // Passar turno flutuando sozinho à direita, com sombra.
        adicionarBotaoTurnoHud(17f, HUD_MARGEM_U + 0.5f, 1.5f, true);
    }

    // ---------- Estilo 3: brasão central ----------

    private void montarHudCentral() {
        // Faixa mais alta: vida, mana, armadura e turno ficam apoiados dentro dela.
        // No tema azul a barra é mais alta para mana e armadura respirarem em cima e embaixo.
        float barra = temaAzulMenu() ? 16f : 13f;
        View faixa = new View(this);
        // Campo da Flor Vital nasce na borda de cima desta faixa (ver Animacao.ativarCampoFlor).
        Animacao.faixaHud = new java.lang.ref.WeakReference<>(faixa);
        Animacao.hudJogador = new java.lang.ref.WeakReference<>(hudJogador);
        if (temaAzulMenu()) {
            // Fundo no formato dos painéis do app (menu/loja/deck): cartão arredondado azul-ardósia,
            // borda fina e filete amarelo no topo. Só o fundo muda: as peças ficam onde estavam.
            faixa.setBackground(criarFundoPainelMenuHud());
            hudJogador.addView(faixa, new FrameLayout.LayoutParams(
                    FrameLayout.LayoutParams.MATCH_PARENT, u(barra), Gravity.BOTTOM));
        } else {
            faixa.setBackground(criarFundoBarraHud(u(barra)));
            // Mesma leve transparência (90%) da bandeja atrás das cartas.
            faixa.setAlpha(0.9f);
            hudJogador.addView(faixa, new FrameLayout.LayoutParams(
                    FrameLayout.LayoutParams.MATCH_PARENT, u(barra), Gravity.BOTTOM));
        }

        // Brasão: medalhão atrás da vida. Fica no campo (não na HUD) e usa a mesma conta da orbe
        // de vida, para os dois ficarem exatamente concêntricos.
        float medalhao = 23.5f;
        criarBrasaoVidaHud(medalhao);

        // Orbes laterais apoiadas na faixa.
        float orbe = 12f;
        // Meio da tela em unidades da HUD: no tablet a unidade é limitada pela altura, então
        // 50u não é o meio da tela (escudo e mana ficavam deslocados para a esquerda).
        float centro = TamanhoUI.displayMetrics.widthPixels / 2f / unidadeHud() - HUD_CENTRAL_DESLOCAMENTO_U;
        float baseOrbe = (barra - orbe) / 2f;
        // Armadura à esquerda e mana à direita do brasão.
        adicionarOrbeArmaduraHud(orbe, centro - medalhao / 2f - 1f - orbe, baseOrbe);
        adicionarOrbeManaHud(orbe, centro + medalhao / 2f + 1f, baseOrbe);

        // Base acima de 1,5u: o anel que pulsa (1,5u maior em volta) não pode sair da HUD.
        // Passar turno flutuando acima da barra, na direita (a ponta da barra é da pilha de compra).
        adicionarBotaoTurnoAcimaBarra(HUD_CENTRAL_TURNO_U, barra);
    }

    private View brasaoVidaHud;

    private void criarBrasaoVidaHud(float medalhao) {
        TemaHud tema = temaHud();
        brasaoVidaHud = new View(this);
        GradientDrawable fundo = new GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM,
                new int[]{tema.medalhaoTopo, tema.medalhaoBase});
        fundo.setShape(GradientDrawable.OVAL);
        fundo.setStroke(Math.max(3, u(0.7f)), tema.linha);
        int estilo = EstiloUI.de(this);
        brasaoVidaHud.setBackground(estilo == EstiloUI.ATUAL ? fundo
                : new EstiloDrawable(getResources(), estilo, "brasao"));
        ConstraintLayout.LayoutParams vida = getParamsVidaHud();
        int tamanho = u(medalhao);
        ConstraintLayout.LayoutParams params = new ConstraintLayout.LayoutParams(tamanho, tamanho);
        params.startToStart = ConstraintLayout.LayoutParams.PARENT_ID;
        params.topToTop = ConstraintLayout.LayoutParams.PARENT_ID;
        params.leftMargin = vida.leftMargin + (vida.width - tamanho) / 2;
        params.topMargin = vida.topMargin + (vida.height - tamanho) / 2;
        // Entra no campo logo depois da HUD (por cima da barra, por baixo da orbe de vida).
        brasaoVidaHud.setLayoutParams(params);
    }

    // ---------- Estilo 4: painel do menu ----------
    // Mesmo formato dos painéis do app: cartão arredondado azul-ardósia com borda fina, faixa de
    // título com losango, filete amarelo, "opções" para vida/mana/defesa e o botão laranja do Jogar.

    private static final float PAINEL_MARGEM_U = 2.5f;   // lateral da tela até o painel
    private static final float PAINEL_BASE_U = 1.2f;     // fundo da HUD até o painel
    private static final float PAINEL_TITULO_U = 5.6f;   // faixa de título
    private static final float PAINEL_CONTEUDO_U = 13.6f;
    private static final float PAINEL_RESPIRO_U = 1.6f;  // borda do painel até os itens
    private static final float PAINEL_CHIP_VIDA_U = 14f;
    private static final float PAINEL_CHIP_U = 12.5f;
    private static final float PAINEL_ALTURA_CHIP_U = 11.6f;
    private static final float PAINEL_ORBE_VIDA_U = 10.6f;
    private static final float PAINEL_ORBE_U = 9.4f;
    private static final float PAINEL_BOTAO_LARGURA_U = 31f;
    private static final float PAINEL_BOTAO_ALTURA_U = 10.6f;

    private TextView txtTituloPainelHud;

    /** Altura (a partir do fundo da HUD) da linha do meio do conteúdo do painel. */
    private float painelBaseLinhaU() {
        return PAINEL_BASE_U + PAINEL_CONTEUDO_U / 2f;
    }

    private void montarHudPainel() {
        int borda = Math.max(1, getDp(1));
        float alturaPainel = PAINEL_TITULO_U + PAINEL_CONTEUDO_U;

        // Cartão do painel (bg_painel_menu em código, para casar as medidas com a HUD).
        FrameLayout painel = new FrameLayout(this);
        GradientDrawable fundo = new GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM,
                new int[]{getColor(R.color.ui_painel_topo), getColor(R.color.ui_painel_base)});
        fundo.setCornerRadius(getDp(8));
        fundo.setStroke(borda, getColor(R.color.ui_borda));
        painel.setBackground(fundo);
        painel.setPadding(borda, borda, borda, borda);
        FrameLayout.LayoutParams paramsPainel = new FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT, u(alturaPainel), Gravity.BOTTOM);
        paramsPainel.leftMargin = u(PAINEL_MARGEM_U);
        paramsPainel.rightMargin = u(PAINEL_MARGEM_U);
        paramsPainel.bottomMargin = u(PAINEL_BASE_U);

        // Sombra suave embaixo do cartão (sem elevation, para as peças ficarem por cima).
        View sombra = new View(this);
        GradientDrawable fundoSombra = new GradientDrawable();
        fundoSombra.setCornerRadius(getDp(10));
        fundoSombra.setColor(Color.argb(110, 0, 0, 0));
        sombra.setBackground(fundoSombra);
        FrameLayout.LayoutParams paramsSombra = new FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT, u(alturaPainel), Gravity.BOTTOM);
        paramsSombra.leftMargin = u(PAINEL_MARGEM_U) - getDp(2);
        paramsSombra.rightMargin = u(PAINEL_MARGEM_U) - getDp(2);
        paramsSombra.bottomMargin = u(PAINEL_BASE_U) - getDp(3);
        hudJogador.addView(sombra, paramsSombra);
        hudJogador.addView(painel, paramsPainel);

        // Faixa de título (bg_cabecalho_painel) com losango + "SEU TURNO"/"TURNO DO OPONENTE".
        txtTituloPainelHud = new TextView(this);
        txtTituloPainelHud.setBackgroundResource(R.drawable.bg_cabecalho_painel);
        txtTituloPainelHud.setTextColor(getColor(R.color.ui_texto));
        txtTituloPainelHud.setTypeface(FonteIdioma.getTypefaceComFallback(this,
                R.font.averiaseriflibre_regular, android.graphics.Typeface.BOLD));
        txtTituloPainelHud.setTextSize(TypedValue.COMPLEX_UNIT_PX, u(3.1f));
        txtTituloPainelHud.setIncludeFontPadding(false);
        txtTituloPainelHud.setGravity(Gravity.CENTER_VERTICAL | Gravity.START);
        txtTituloPainelHud.setPadding(u(3f), 0, u(3f), 0);
        txtTituloPainelHud.setSingleLine(true);
        painel.addView(txtTituloPainelHud, new FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT, u(PAINEL_TITULO_U) - borda, Gravity.TOP));
        View filete = PainelMenu.criarFileteDestaque(this);
        FrameLayout.LayoutParams paramsFilete = new FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT, Math.max(2, getDp(2)), Gravity.TOP);
        paramsFilete.topMargin = u(PAINEL_TITULO_U) - borda;
        painel.addView(filete, paramsFilete);
        atualizarTituloPainelHud(false);

        // Itens do conteúdo: "opções" do menu (vida destacada em amarelo, mana e defesa neutras).
        float linha = painelBaseLinhaU();
        float esquerda = PAINEL_MARGEM_U + PAINEL_RESPIRO_U;
        adicionarChipPainelHud(esquerda, PAINEL_CHIP_VIDA_U, true);
        float esquerdaMana = esquerda + PAINEL_CHIP_VIDA_U + PAINEL_RESPIRO_U;
        adicionarChipPainelHud(esquerdaMana, PAINEL_CHIP_U, false);
        adicionarOrbeManaHud(PAINEL_ORBE_U, esquerdaMana + (PAINEL_CHIP_U - PAINEL_ORBE_U) / 2f,
                linha - PAINEL_ORBE_U / 2f);
        float esquerdaDefesa = esquerdaMana + PAINEL_CHIP_U + PAINEL_RESPIRO_U;
        adicionarChipPainelHud(esquerdaDefesa, PAINEL_CHIP_U, false);
        adicionarOrbeArmaduraHud(PAINEL_ORBE_U, esquerdaDefesa + (PAINEL_CHIP_U - PAINEL_ORBE_U) / 2f,
                linha - PAINEL_ORBE_U / 2f);

        adicionarBotaoTurnoPainelHud(linha);
    }

    /** Caixa de opção do menu (bg_opcao_menu): neutra ou selecionada (brilho amarelo). */
    private void adicionarChipPainelHud(float esquerda, float largura, boolean destaque) {
        View chip = new View(this);
        GradientDrawable fundo;
        if (destaque) {
            fundo = new GradientDrawable(GradientDrawable.Orientation.LEFT_RIGHT,
                    new int[]{0x40F2C14E, 0x0DF2C14E});
            fundo.setStroke(Math.max(1, getDp(1)), 0xB3F2C14E);
        } else {
            fundo = new GradientDrawable();
            fundo.setColor(0x0FFFFFFF);
            fundo.setStroke(Math.max(1, getDp(1)), 0x2EFFFFFF);
        }
        fundo.setCornerRadius(getDp(6));
        chip.setBackground(fundo);
        FrameLayout.LayoutParams params = new FrameLayout.LayoutParams(
                u(largura), u(PAINEL_ALTURA_CHIP_U), Gravity.BOTTOM | Gravity.START);
        params.leftMargin = u(esquerda);
        params.bottomMargin = u(painelBaseLinhaU() - PAINEL_ALTURA_CHIP_U / 2f);
        hudJogador.addView(chip, params);
    }

    /** Botão laranja do app (btn_jogar_compacto) com "Passar turno"; o contorno dourado pulsa na vez. */
    private void adicionarBotaoTurnoPainelHud(float linha) {
        float folga = 0.9f; // espaço do contorno que pulsa, dentro do painel
        float direita = PAINEL_MARGEM_U + PAINEL_RESPIRO_U + folga;
        float base = linha - PAINEL_BOTAO_ALTURA_U / 2f;

        anelHudTurno = new View(this);
        GradientDrawable anel = new GradientDrawable();
        anel.setCornerRadius(getDp(18));
        anel.setColor(0x33F2C14E);
        anel.setStroke(Math.max(2, getDp(2)), getColor(R.color.ui_destaque));
        anelHudTurno.setBackground(anel);
        anelHudTurno.setAlpha(0f);
        FrameLayout.LayoutParams paramsAnel = new FrameLayout.LayoutParams(
                u(PAINEL_BOTAO_LARGURA_U + 2 * folga), u(PAINEL_BOTAO_ALTURA_U + 2 * folga),
                Gravity.BOTTOM | Gravity.END);
        paramsAnel.rightMargin = u(direita - folga);
        paramsAnel.bottomMargin = u(base - folga);
        hudJogador.addView(anelHudTurno, paramsAnel);

        TextView botao = new TextView(this);
        botao.setBackgroundResource(R.drawable.btn_jogar_compacto);
        botao.setText(Textos.t(Textos.DUELO_PASSAR));
        botao.setTextColor(getColor(R.color.white));
        botao.setTypeface(FonteIdioma.getTypefaceComFallback(this,
                R.font.averiaseriflibre_regular, android.graphics.Typeface.BOLD));
        botao.setGravity(Gravity.CENTER);
        botao.setIncludeFontPadding(false);
        botao.setMaxLines(1);
        botao.setShadowLayer(getDp(2), 0, getDp(1), 0x80000000);
        botao.setPadding(u(2f), 0, u(2f), 0);
        TextViewCompat.setAutoSizeTextTypeUniformWithConfiguration(botao, 8, 22, 1, TypedValue.COMPLEX_UNIT_SP);
        botao.setOnClickListener(v -> {
            if (podePassarTurno()) {
                gameController.passarTurnoJogador();
            }
        });
        imgTurnoSalaPartida = botao;
        FrameLayout.LayoutParams params = new FrameLayout.LayoutParams(
                u(PAINEL_BOTAO_LARGURA_U), u(PAINEL_BOTAO_ALTURA_U), Gravity.BOTTOM | Gravity.END);
        params.rightMargin = u(direita);
        params.bottomMargin = u(base);
        hudJogador.addView(botao, params);
    }

    /** Título do painel: "SEU TURNO" com losango amarelo, ou "TURNO DO OPONENTE" com losango vazado. */
    private void atualizarTituloPainelHud(boolean vezDoJogador) {
        if (txtTituloPainelHud == null) return;
        txtTituloPainelHud.setText(Textos.t(vezDoJogador ? Textos.TURNO_SEU : Textos.TURNO_OPONENTE));
        PainelMenu.aplicarLosango(txtTituloPainelHud, vezDoJogador);
        txtTituloPainelHud.setTextColor(getColor(vezDoJogador ? R.color.ui_destaque_claro : R.color.ui_texto_apagado));
    }

    // ---------- Peças comuns ----------

    private FrameLayout adicionarOrbeManaHud(float tamanho, float esquerda, float base) {
        FrameLayout mana = criarOrbePainel(R.drawable.icone_mana, u(tamanho), 0f);
        orbeHudMana = mana;
        Animacao.orbeManaHud = new java.lang.ref.WeakReference<>(mana);
        txtHudMana = (TextView) mana.getChildAt(0);
        txtHudMana.setText("0");
        FrameLayout.LayoutParams params = new FrameLayout.LayoutParams(
                u(tamanho), u(tamanho), Gravity.BOTTOM | Gravity.START);
        params.leftMargin = u(esquerda);
        params.bottomMargin = u(base);
        hudJogador.addView(mana, params);
        return mana;
    }

    private FrameLayout adicionarOrbeArmaduraHud(float tamanho, float esquerda, float base) {
        // Mesmo ícone da defesa dos bots, sempre visível.
        FrameLayout armadura = criarOrbePainel(R.drawable.defesa2, u(tamanho), 0f);
        orbePainelDefesa = armadura;
        txtPainelDefesa = (TextView) armadura.getChildAt(0);
        txtPainelDefesa.setText("0");
        FrameLayout.LayoutParams params = new FrameLayout.LayoutParams(
                u(tamanho), u(tamanho), Gravity.BOTTOM | Gravity.START);
        params.leftMargin = u(esquerda);
        params.bottomMargin = u(base);
        hudJogador.addView(armadura, params);
        return armadura;
    }

    /**
     * Passar turno acima da barra, na direita. Fica no campo (fora da HUD) para o toque funcionar
     * fora da altura da HUD; entra junto com ela na abertura.
     */
    private void adicionarBotaoTurnoAcimaBarra(float tamanho, float barra) {
        adicionarBotaoTurnoHud(tamanho, 1.5f, 1.5f, true);
        hudJogador.removeView(anelHudTurno);
        hudJogador.removeView(imgTurnoSalaPartida);

        int lado = u(tamanho + 3f);
        FrameLayout caixa = new FrameLayout(this);
        caixa.setClipChildren(false);
        caixa.addView(anelHudTurno, new FrameLayout.LayoutParams(lado, lado, Gravity.CENTER));
        caixa.addView(imgTurnoSalaPartida, new FrameLayout.LayoutParams(u(tamanho), u(tamanho), Gravity.CENTER));
        ConstraintLayout.LayoutParams params = new ConstraintLayout.LayoutParams(lado, lado);
        params.endToEnd = ConstraintLayout.LayoutParams.PARENT_ID;
        params.topToTop = ConstraintLayout.LayoutParams.PARENT_ID;
        params.rightMargin = u(HUD_MARGEM_U - 1.5f);
        params.topMargin = hudTopo + u(HUD_ALTURA_U) - u(barra) - u(1.2f) - lado;
        caixa.setTranslationZ(getDp(3));
        viewPrincipal.addView(caixa, params);
        viewsExtrasHud.add(caixa);
    }

    /** Passar turno na ponta direita, com o anel dourado que pulsa na sua vez. */
    private void adicionarBotaoTurnoHud(float tamanho, float direita, float base, boolean comSombra) {
        anelHudTurno = new View(this);
        anelHudTurno.setBackground(criarFundoAnelTurnoHud());
        anelHudTurno.setAlpha(0f);
        int tamanhoAnel = u(tamanho + 3f);
        FrameLayout.LayoutParams paramsAnel = new FrameLayout.LayoutParams(
                tamanhoAnel, tamanhoAnel, Gravity.BOTTOM | Gravity.END);
        paramsAnel.rightMargin = u(direita - 1.5f);
        paramsAnel.bottomMargin = u(base - 1.5f);
        hudJogador.addView(anelHudTurno, paramsAnel);

        ImageView imgTurno = new ImageView(this);
        imgTurno.setImageResource(R.drawable.turno_passar);
        imgTurno.setScaleType(ImageView.ScaleType.FIT_CENTER);
        imgTurnoSalaPartida = imgTurno;
        imgTurnoSalaPartida.setOnClickListener(v -> {
            if (podePassarTurno()) {
                gameController.passarTurnoJogador();
                concluirPassoTutorial();
            }
        });
        if (comSombra) {
            imgTurnoSalaPartida.setOutlineProvider(new android.view.ViewOutlineProvider() {
                @Override
                public void getOutline(View view, android.graphics.Outline outline) {
                    outline.setOval(0, 0, view.getWidth(), view.getHeight());
                }
            });
            imgTurnoSalaPartida.setElevation(u(1.5f));
        }
        FrameLayout.LayoutParams paramsTurno = new FrameLayout.LayoutParams(
                u(tamanho), u(tamanho), Gravity.BOTTOM | Gravity.END);
        paramsTurno.rightMargin = u(direita);
        paramsTurno.bottomMargin = u(base);
        hudJogador.addView(imgTurnoSalaPartida, paramsTurno);
    }

    /** Barra: textura da navbar escurecida, filete dourado em cima e brilho leve. */
    private Drawable criarFundoBarraHud(int alturaBarra) {
        int estilo = EstiloUI.de(this);
        if (estilo != EstiloUI.ATUAL) return new EstiloDrawable(getResources(), estilo, "hud_barra");
        TemaHud tema = temaHud();
        int linha = espessuraLinhaHud();
        GradientDrawable ouro = new GradientDrawable();
        ouro.setColor(tema.linha);
        Drawable textura = getDrawable(R.drawable.textura5).mutate();
        if (textura instanceof android.graphics.drawable.BitmapDrawable) {
            ((android.graphics.drawable.BitmapDrawable) textura).setGravity(Gravity.FILL);
        }
        textura.setAlpha(tema.alphaTextura);
        GradientDrawable escurecer = new GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM,
                new int[]{tema.fundoTopo, tema.fundoBase});
        // Tema azul do menu: brilho azul-claro (como o topo dos painéis), não dourado.
        int corBrilho = temaAzulMenu() ? 0x553F5A75 : (tema.linha & 0x00FFFFFF) | 0x46000000;
        GradientDrawable brilho = new GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM,
                new int[]{corBrilho, Color.TRANSPARENT});
        android.graphics.drawable.LayerDrawable camadas = new android.graphics.drawable.LayerDrawable(
                new Drawable[]{ouro, textura, escurecer, brilho});
        camadas.setLayerInset(1, 0, linha, 0, 0);
        camadas.setLayerInset(2, 0, linha, 0, 0);
        camadas.setLayerInset(3, 0, linha, 0, Math.round(alturaBarra * 0.55f));
        return camadas;
    }

    /** Fundo da mão: a mesma textura da barra, bem escurecida, com sombra interna no topo. */
    private Drawable criarFundoBandejaMao() {
        int estilo = EstiloUI.de(this);
        if (estilo != EstiloUI.ATUAL) return new EstiloDrawable(getResources(), estilo, "hud_bandeja");
        Drawable textura = getDrawable(R.drawable.textura5).mutate();
        if (textura instanceof android.graphics.drawable.BitmapDrawable) {
            ((android.graphics.drawable.BitmapDrawable) textura).setGravity(Gravity.FILL);
        }
        TemaHud tema = temaHud();
        textura.setAlpha(tema.alphaTextura);
        GradientDrawable escurecer = new GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM,
                new int[]{tema.bandejaTopo, tema.bandejaBase});
        GradientDrawable sombraTopo = new GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM,
                new int[]{Color.argb(150, 0, 0, 0), Color.TRANSPARENT});
        android.graphics.drawable.LayerDrawable camadas = new android.graphics.drawable.LayerDrawable(
                new Drawable[]{textura, escurecer, sombraTopo});
        camadas.setLayerInset(2, 0, u(HUD_BARRA_U * 0.5f), 0, 0);
        camadas.setLayerHeight(2, u(6f));
        return camadas;
    }

    private GradientDrawable criarFundoPilulaHud(int altura) {
        GradientDrawable fundo = new GradientDrawable();
        fundo.setCornerRadius(altura / 2f);
        fundo.setColor(Color.argb(230, 0, 0, 0));
        fundo.setStroke(Math.max(2, u(0.4f)), Color.argb(217, 255, 255, 255));
        return fundo;
    }

    private GradientDrawable criarFundoAnelTurnoHud() {
        int ouro = EstiloUI.de(this) != EstiloUI.ATUAL ? getColor(R.color.ui_destaque)
                : ESTILO_HUD == 3 ? temaHud().linha : getColor(R.color.ouro);
        GradientDrawable anel = new GradientDrawable();
        anel.setShape(GradientDrawable.OVAL);
        anel.setColor(Color.argb(50, Color.red(ouro), Color.green(ouro), Color.blue(ouro)));
        anel.setStroke(Math.max(2, u(0.7f)), ouro);
        return anel;
    }

    /** Na HUD os botões não somem fora da vez: ficam apagados e sem toque. */
    private void aplicarEstadoBotaoHud(View botao, boolean ativo) {
        if (botao == null || botao.getVisibility() == View.GONE) {
            return;
        }
        botao.setVisibility(View.VISIBLE);
        botao.setEnabled(ativo);
        botao.animate().cancel();
        botao.animate().alpha(ativo ? 1f : 0.4f).setDuration(180).start();
        if (botao == imgTurnoSalaPartida) {
            atualizarTituloPainelHud(ativo);
            atualizarAnelTurnoHud(ativo);
        }
    }

    /** O anel em volta do botão de passar turno não pisca mais: fica sempre apagado. */
    private void atualizarAnelTurnoHud(boolean ativo) {
        if (anelHudTurno == null) {
            return;
        }
        if (animacaoAnelTurno != null) {
            animacaoAnelTurno.cancel();
            animacaoAnelTurno = null;
        }
        anelHudTurno.setAlpha(0f);
    }

    // ===================== Desistir =====================

    private static final float DESISTIR_U = 12f;
    private ImageView btnDesistirPartida;
    private ConstraintLayout viewConfirmarDesistir;
    private View viewEscolhaTalento;

    /** Bandeira branca no canto superior direito; abre a confirmação. */
    private void criarBotaoDesistir() {
        btnDesistirPartida = new ImageView(this);
        btnDesistirPartida.setImageResource(R.drawable.surrender);
        btnDesistirPartida.setScaleType(ImageView.ScaleType.FIT_CENTER);
        btnDesistirPartida.setContentDescription(Textos.t(Textos.PARTIDA_DESISTIR_CONFIRMAR));
        btnDesistirPartida.setOnClickListener(v -> exibirConfirmacaoDesistir());
        ConstraintLayout.LayoutParams params = new ConstraintLayout.LayoutParams(u(DESISTIR_U), u(DESISTIR_U));
        params.endToEnd = ConstraintLayout.LayoutParams.PARENT_ID;
        params.topToTop = ConstraintLayout.LayoutParams.PARENT_ID;
        params.rightMargin = u(3f);
        params.topMargin = u(3f);
        viewPrincipal.addView(btnDesistirPartida, params);
        // Acima dos efeitos de tela (60dp, ex.: mel da Colmeia) para continuar visível e clicável.
        // dp reais (TypedValue), não getDp(): getDp escala pela tela e em celular pequeno ficaria abaixo dos 60dp do mel.
        btnDesistirPartida.setTranslationZ(dpReal(61));
    }

    /**
     * Modo desenvolvedor: botão ao lado da bandeira de desistir que pausa/retoma o brilho da lava
     * do fundo (Fase 2, minion2), para testar. Só aparece com o modo dev ligado e com o fundo de lava.
     */
    private void criarBotaoPausarLavaDev() {
        if (!com.games.herti.Ferramentas.Progresso.modoDev() || btnDesistirPartida == null
                || fundoGuardiao == null || !fundoGuardiao.temLava()) {
            return;
        }
        TextView botao = new TextView(this);
        botao.setGravity(android.view.Gravity.CENTER);
        botao.setTextColor(0xFFFFE2B0);
        botao.setTextSize(android.util.TypedValue.COMPLEX_UNIT_PX, u(2.6f));
        botao.setTypeface(botao.getTypeface(), android.graphics.Typeface.BOLD);
        android.graphics.drawable.GradientDrawable fundo = new android.graphics.drawable.GradientDrawable();
        fundo.setShape(android.graphics.drawable.GradientDrawable.OVAL);
        fundo.setColor(0xCC1A1410);
        fundo.setStroke(Math.max(1, u(0.4f)), 0xFFFF9A3C);
        botao.setBackground(fundo);
        Runnable atualizarTexto = () -> botao.setText(fundoGuardiao != null && fundoGuardiao.isLavaPausada()
                ? "▶\nLava" : "⏸\nLava");
        atualizarTexto.run();
        botao.setOnClickListener(v -> {
            if (fundoGuardiao == null) return;
            fundoGuardiao.setLavaPausada(!fundoGuardiao.isLavaPausada());
            atualizarTexto.run();
        });
        ConstraintLayout.LayoutParams params = new ConstraintLayout.LayoutParams(u(DESISTIR_U), u(DESISTIR_U));
        params.endToStart = btnDesistirPartida.getId() != View.NO_ID ? btnDesistirPartida.getId() : View.NO_ID;
        params.topToTop = ConstraintLayout.LayoutParams.PARENT_ID;
        params.rightMargin = u(2f);
        params.topMargin = u(3f);
        if (params.endToStart == View.NO_ID) {
            params.endToEnd = ConstraintLayout.LayoutParams.PARENT_ID;
            params.rightMargin = u(3f + DESISTIR_U + 2f);
        }
        viewPrincipal.addView(botao, params);
        botao.setTranslationZ(dpReal(61));
    }

    /**
     * Centro vertical (em coordenadas de tela) do espaço entre a base do botão de desistir e o
     * topo da unidade inimiga mais alta (contando a barra de vida). NaN se não der para medir.
     */
    private float ultimoCentroFaixaTurno = Float.NaN;

    private float centroFaixaTurnoNaTela() {
        if (btnDesistirPartida == null || btnDesistirPartida.getHeight() <= 0) {
            return Float.NaN;
        }
        int[] pos = new int[2];
        btnDesistirPartida.getLocationOnScreen(pos);
        float topo = pos[1] + btnDesistirPartida.getHeight() * btnDesistirPartida.getScaleY();
        float base = Float.MAX_VALUE;
        for (CartaBase inimigo : inimigos) {
            View v = inimigo != null ? inimigo.view(CartaBase.VIEW_CARTA) : null;
            if (v == null || v.getVisibility() != View.VISIBLE || !v.isAttachedToWindow() || v.getHeight() <= 0) {
                continue;
            }
            v.getLocationOnScreen(pos);
            base = Math.min(base, pos[1]);
            TextView txtVida = inimigo.txt(CartaBase.TXT_PODER);
            Object barra = txtVida != null ? txtVida.getTag(R.id.tag_barra_vida) : null;
            if (barra instanceof View && ((View) barra).getVisibility() == View.VISIBLE
                    && ((View) barra).isAttachedToWindow()) {
                ((View) barra).getLocationOnScreen(pos);
                base = Math.min(base, pos[1]);
            }
        }
        if (base == Float.MAX_VALUE || base <= topo) {
            return ultimoCentroFaixaTurno;
        }
        ultimoCentroFaixaTurno = (topo + base) / 2f;
        return ultimoCentroFaixaTurno;
    }

    /** O voltar nunca sai direto da partida: fecha o que estiver aberto ou pede a confirmação. */
    private void configurarBotaoVoltar() {
        getOnBackPressedDispatcher().addCallback(this, new androidx.activity.OnBackPressedCallback(true) {
            @Override
            public void handleOnBackPressed() {
                if (viewResultado.getVisibility() == View.VISIBLE) {
                    btnContinuar.performClick();
                } else if (viewConfirmarDesistir != null) {
                    fecharConfirmacaoDesistir();
                } else if (viewCartaDetalheBg.getVisibility() == View.VISIBLE) {
                    viewCartaDetalheBg.setVisibility(View.GONE);
                } else if (overlayPilha != null) {
                    fecharPilhaPartida();
                } else if (viewLojaPartida != null) {
                    viewLojaPartida.performClick();   // mesmo que tocar fora do painel
                } else {
                    exibirConfirmacaoDesistir();
                }
            }
        });
    }

    private void exibirConfirmacaoDesistir() {
        if (gameController == null || gameController.isPartidaEncerrada() || viewConfirmarDesistir != null) {
            return;
        }
        Sons.tocar(Sons.CLIQUE);
        ConstraintLayout overlay = criarOverlayPainelPartida(v -> fecharConfirmacaoDesistir());
        LinearLayout painel = PainelMenu.criar(this, Textos.t(Textos.PARTIDA_DESISTIR_TITULO));
        LinearLayout conteudo = PainelMenu.conteudo(painel);
        // Toques no painel não fecham a confirmação.
        painel.setClickable(true);

        TextView mensagem = new TextView(this);
        mensagem.setText(Textos.t(Textos.PARTIDA_DESISTIR_MENSAGEM));
        mensagem.setTextColor(getColor(R.color.white));
        mensagem.setTypeface(FonteIdioma.getTypefaceComFallback(this, R.font.averiaseriflibre_regular, Typeface.NORMAL));
        TamanhoUI.aplicarTexto(mensagem, 15);
        mensagem.setGravity(Gravity.CENTER);
        LinearLayout.LayoutParams paramsMensagem = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        paramsMensagem.topMargin = getDp(6);
        paramsMensagem.bottomMargin = getDp(16);
        // No tutorial não há partida para perder: fica só a pergunta.
        if (!modoTutorial) conteudo.addView(mensagem, paramsMensagem);

        TextView confirmar = new TextView(this);
        confirmar.setText(Textos.t(Textos.PARTIDA_DESISTIR_CONFIRMAR));
        confirmar.setBackgroundResource(R.drawable.btn_jogar);
        confirmar.setTextColor(getColor(R.color.white));
        confirmar.setTypeface(FonteIdioma.getTypefaceComFallback(this, R.font.berkshireswash_regular, Typeface.NORMAL));
        TamanhoUI.aplicarTexto(confirmar, 22);
        confirmar.setGravity(Gravity.CENTER);
        confirmar.setOnClickListener(v -> confirmarDesistir());
        LinearLayout.LayoutParams paramsConfirmar = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, getDp(52));
        conteudo.addView(confirmar, paramsConfirmar);

        TextView cancelar = PainelMenu.criarRodape(this, Textos.t(Textos.PARTIDA_DESISTIR_CANCELAR));
        cancelar.setOnClickListener(v -> fecharConfirmacaoDesistir());
        conteudo.addView(cancelar, PainelMenu.paramsRodape(this));

        overlay.addView(painel, getParamsPainelPartida());
        viewConfirmarDesistir = overlay;
        viewPrincipal.addView(overlay);
        // Cobre o próprio botão de desistir (61dp) e a camada do tutorial (getDp(90)).
        overlay.setTranslationZ(Math.max(dpReal(62), getDp(91)));
        overlay.bringToFront();
        overlay.setAlpha(0f);
        overlay.animate().alpha(1f).setDuration(160).start();
    }

    private void fecharConfirmacaoDesistir() {
        if (viewConfirmarDesistir == null) {
            return;
        }
        View overlay = viewConfirmarDesistir;
        viewConfirmarDesistir = null;
        overlay.animate().alpha(0f).setDuration(140).withEndAction(() -> viewPrincipal.removeView(overlay)).start();
    }

    private void confirmarDesistir() {
        fecharConfirmacaoDesistir();
        if (modoTutorial) {
            // Sai sem resultado nem ouro; o tutorial continua pendente para a próxima vez.
            finish();
            return;
        }
        if (btnDesistirPartida != null) btnDesistirPartida.setEnabled(false);
        if (gameController != null) {
            // Desistir ainda no primeiro turno não dá ouro (evita farmar moedas desistindo).
            desistiuNoPrimeiroTurno = !gameController.isPartidaEncerrada() && gameController.isPrimeiroTurno();
            gameController.desistir();
        }
    }

    // ===================== Painel do jogador (sem herói) =====================

    private static final long INTERVALO_PAINEL_JOGADOR_MS = 120L;
    private final List<View> filhosOcultosJogador = new ArrayList<>();
    private FrameLayout painelJogador;
    private TextView txtPainelVida;
    private TextView txtPainelDefesa;
    private View orbePainelVida;
    private View orbePainelDefesa;
    private int ultimaVidaPainel = Integer.MIN_VALUE;
    private int ultimaManaPainel = Integer.MIN_VALUE;
    private int ultimaDefesaPainel = Integer.MIN_VALUE;
    private final Runnable atualizarPainelJogadorLoop = new Runnable() {
        @Override
        public void run() {
            if (isFinishing() || heroiJogador == null || painelJogador == null) {
                return;
            }
            atualizarPainelJogador();
            handlerLongClick.postDelayed(this, INTERVALO_PAINEL_JOGADOR_MS);
        }
    };

    /**
     * A carta do jogador continua existindo (alvo dos ataques e dos números de dano), mas sem arte:
     * vira a orbe de vida da HUD (com a defesa como selo), encaixada na ponta esquerda da barra.
     */
    private void transformarEmPainelJogador(CartaBase jogador) {
        ConstraintLayout viewCarta = (ConstraintLayout) jogador.view(CartaBase.VIEW_CARTA);
        filhosOcultosJogador.clear();
        for (int i = 0; i < viewCarta.getChildCount(); i++) {
            View filho = viewCarta.getChildAt(i);
            filhosOcultosJogador.add(filho);
            filho.setVisibility(View.INVISIBLE);
        }
        viewCarta.setBackground(null);
        viewCarta.setClipChildren(false);
        viewCarta.setVisibility(View.VISIBLE);
        viewCarta.setAlpha(0f);
        viewCarta.setOnLongClickListener(null);
        viewCarta.setLongClickable(false);
        viewCarta.setOnClickListener(null);
        viewCarta.setClickable(false);
        viewCarta.setLayoutParams(getParamsVidaHud());

        int tamanhoVida = getParamsVidaHud().width;

        painelJogador = new FrameLayout(this);
        painelJogador.setClipChildren(false);

        FrameLayout vida = criarOrbePainel(R.drawable.icone_vida, tamanhoVida, 0.40f);
        orbePainelVida = vida;
        txtPainelVida = (TextView) vida.getChildAt(0);
        painelJogador.addView(vida, new FrameLayout.LayoutParams(tamanhoVida, tamanhoVida));


        ConstraintLayout.LayoutParams paramsPainel = new ConstraintLayout.LayoutParams(tamanhoVida, tamanhoVida);
        paramsPainel.startToStart = ConstraintLayout.LayoutParams.PARENT_ID;
        paramsPainel.topToTop = ConstraintLayout.LayoutParams.PARENT_ID;
        viewCarta.addView(painelJogador, paramsPainel);

        ultimaVidaPainel = ultimaManaPainel = ultimaDefesaPainel = Integer.MIN_VALUE;
        atualizarPainelJogador();
        handlerLongClick.removeCallbacks(atualizarPainelJogadorLoop);
        handlerLongClick.postDelayed(atualizarPainelJogadorLoop, INTERVALO_PAINEL_JOGADOR_MS);
    }

    /**
     * Orbe da HUD: o número ocupa o miolo da orbe e o tamanho do texto se ajusta sozinho ao
     * espaço (como a vida das cartas), com a mesma fonte em todas.
     */
    private FrameLayout criarOrbePainel(int fundo, int tamanho, float ignorado) {
        FrameLayout orbe = new FrameLayout(this);
        orbe.setBackgroundResource(fundo);
        orbe.setClipChildren(false);
        StrokeTextView texto = new StrokeTextView(this);
        configurarTextoNumeroHud(texto);
        texto.setGravity(Gravity.CENTER);
        FrameLayout.LayoutParams paramsTexto = new FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT);
        int margem = Math.round(tamanho * 0.2f);
        paramsTexto.setMargins(margem, margem, margem, margem);
        orbe.addView(texto, paramsTexto);
        return orbe;
    }

    private void configurarTextoNumeroHud(TextView texto) {
        texto.setTypeface(ResourcesCompat.getFont(this, R.font.lugate_regular));
        texto.setTextColor(getColor(R.color.white));
        texto.setIncludeFontPadding(false);
        texto.setMaxLines(1);
        TextViewCompat.setAutoSizeTextTypeUniformWithConfiguration(
                texto, 6, 200, 1, TypedValue.COMPLEX_UNIT_SP);
    }

    private void atualizarPainelJogador() {
        if (heroiJogador == null || painelJogador == null) {
            return;
        }
        // Algumas rotinas antigas reexibem partes da carta; o jogador nunca aparece como carta.
        for (View filho : filhosOcultosJogador) {
            if (filho.getVisibility() == View.VISIBLE) filho.setVisibility(View.INVISIBLE);
        }
        int vida = Math.max(0, heroiJogador.vida);
        int mana = Math.max(0, heroiJogador.mana);
        int defesa = gameController != null ? gameController.getDefesaVisualJogador() : 0;
        if (vida != ultimaVidaPainel) {
            if (ultimaVidaPainel != Integer.MIN_VALUE) {
                pulsarOrbePainel(orbePainelVida);
                int delta = vida - ultimaVidaPainel;
                mostrarNumeroHud(orbePainelVida, delta, delta > 0 ? COR_NUMERO_CURA : COR_NUMERO_DANO);
            }
            ultimaVidaPainel = vida;
            txtPainelVida.setText(String.valueOf(vida));
        }
        if (mana != ultimaManaPainel && txtHudMana != null) {
            if (ultimaManaPainel != Integer.MIN_VALUE) pulsarOrbePainel(orbeHudMana);
            ultimaManaPainel = mana;
            txtHudMana.setText(String.valueOf(mana));
        }
        if (defesa != ultimaDefesaPainel) {
            if (ultimaDefesaPainel != Integer.MIN_VALUE && txtPainelDefesa != null) {
                pulsarOrbePainel(orbePainelDefesa);
                int delta = defesa - ultimaDefesaPainel;
                // O escudo que acaba sozinho no começo do turno não é dano: só some, sem "-N".
                boolean expirou = delta < 0 && gameController != null && gameController.consumirArmaduraExpirada();
                if (!expirou) {
                    mostrarNumeroHud(orbePainelDefesa, delta, delta > 0 ? COR_NUMERO_ESCUDO : COR_NUMERO_DANO);
                }
            }
            ultimaDefesaPainel = defesa;
            if (txtPainelDefesa != null) txtPainelDefesa.setText(String.valueOf(defesa));
        }
    }

    private static final int COR_NUMERO_CURA = Color.rgb(158, 225, 49);
    private static final int COR_NUMERO_ESCUDO = Color.rgb(196, 168, 255);
    private static final int COR_NUMERO_DANO = Color.rgb(235, 72, 72);
    private static final long NUMERO_HUD_MS = 950L;
    /** Até esta fração da animação o número ainda está inteiro e pode receber mais valor. */
    private static final float NUMERO_HUD_SOMA_ATE = 0.62f;

    /** Número flutuante que está saindo de uma orbe agora (um por orbe). */
    private static final class NumeroHud {
        StrokeTextView view;
        ValueAnimator anim;
        int total;
        int cor;
    }

    private final java.util.Map<View, NumeroHud> numerosHud = new java.util.HashMap<>();

    /**
     * Número flutuante da HUD do jogador ("+20", "-15"): sai do centro do topo da orbe, sobe e
     * some. É o mesmo para toda mudança de vida e escudo do jogador (cura, dano, armadura,
     * reflexo...), não importa qual carta ou animação causou. Cada orbe tem um número só, sempre
     * centralizado: mudanças seguidas do mesmo tipo somam nele ("+6" vira "+12", "+18"...) e
     * ele pula de novo; um tipo diferente (cura depois de dano) troca o número na hora. Fica numa
     * camada por cima da tela inteira, então nunca é cortado pela barra.
     */
    private void mostrarNumeroHud(View orbe, int delta, int cor) {
        if (orbe == null || delta == 0 || !orbe.isAttachedToWindow() || orbe.getWidth() <= 0) return;
        ViewGroup raiz = findViewById(android.R.id.content);
        if (!(raiz instanceof FrameLayout)) return;

        NumeroHud atual = numerosHud.get(orbe);
        boolean podeSomar = atual != null && atual.cor == cor
                && Integer.signum(atual.total) == Integer.signum(delta)
                && atual.anim != null && atual.anim.getAnimatedFraction() < NUMERO_HUD_SOMA_ATE;
        NumeroHud numero;
        if (podeSomar) {
            numero = atual;
            numero.anim.removeAllListeners();
            numero.anim.cancel();
            numero.total += delta;
        } else {
            if (atual != null) encerrarNumeroHud(raiz, atual);
            numero = new NumeroHud();
            numero.total = delta;
            numero.cor = cor;
            numero.view = new StrokeTextView(this);
            numero.view.setTypeface(ResourcesCompat.getFont(this, R.font.lugate_regular));
            numero.view.setIncludeFontPadding(false);
            numero.view.setTextColor(cor);
            numero.view.setTextSize(TypedValue.COMPLEX_UNIT_PX, Math.max(1f, orbe.getHeight()) * 0.62f);
            numero.view.setGravity(Gravity.CENTER);
            numero.view.setClickable(false);
            numero.view.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
            numero.view.setTranslationZ(getResources().getDisplayMetrics().density * 400f);
            ((FrameLayout) raiz).addView(numero.view, new FrameLayout.LayoutParams(
                    ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT));
            numerosHud.put(orbe, numero);
        }
        StrokeTextView txt = numero.view;
        txt.setText((numero.total > 0 ? "+" : "-") + Math.abs(numero.total));
        txt.setAlpha(1f);

        // Centro da orbe sem contar o pulso de escala dela (o pivô é o centro).
        int[] posOrbe = new int[2];
        int[] posRaiz = new int[2];
        orbe.getLocationOnScreen(posOrbe);
        raiz.getLocationOnScreen(posRaiz);
        float tamanho = orbe.getHeight();
        float centroX = posOrbe[0] - posRaiz[0] + orbe.getWidth() * orbe.getScaleX() / 2f;
        float topo = posOrbe[1] - posRaiz[1] + orbe.getHeight() * (orbe.getScaleY() - 1f) / 2f;

        txt.measure(View.MeasureSpec.UNSPECIFIED, View.MeasureSpec.UNSPECIFIED);
        float w = txt.getMeasuredWidth();
        float h = txt.getMeasuredHeight();
        float x0 = centroX - w / 2f;
        float y0 = topo - h * 0.95f;   // nasce logo acima da orbe, sem cobrir o valor dela
        float subida = tamanho * 0.6f;
        txt.setPivotX(w / 2f);
        txt.setPivotY(h);
        txt.setX(x0);
        txt.setY(y0);

        // Somando: pula de novo, mas sem voltar para a orbe (segue de onde estava).
        final float yInicio = podeSomar ? txt.getY() : y0;
        final float escalaInicio = podeSomar ? 0.85f : 0.5f;
        txt.setScaleX(escalaInicio);
        txt.setScaleY(escalaInicio);
        final NumeroHud alvo = numero;
        ValueAnimator anim = ValueAnimator.ofFloat(0f, 1f);
        anim.setDuration(com.games.herti.Ferramentas.RelogioAnim.ms(NUMERO_HUD_MS));
        anim.addUpdateListener(a -> {
            float p = (float) a.getAnimatedValue();
            float sobe = 1f - (1f - p) * (1f - p) * (1f - p);
            float yFim = y0 - subida;
            txt.setY(yInicio + (yFim - yInicio) * sobe);
            float escala = p < 0.16f ? escalaInicio + (1.2f - escalaInicio) * (p / 0.16f)
                    : p < 0.32f ? 1.2f - 0.2f * ((p - 0.16f) / 0.16f) : 1f;
            txt.setScaleX(escala);
            txt.setScaleY(escala);
            txt.setAlpha(p < NUMERO_HUD_SOMA_ATE ? 1f : Math.max(0f, 1f - (p - NUMERO_HUD_SOMA_ATE) / (1f - NUMERO_HUD_SOMA_ATE)));
        });
        anim.addListener(new android.animation.AnimatorListenerAdapter() {
            @Override
            public void onAnimationEnd(android.animation.Animator animation) {
                raiz.removeView(txt);
                if (numerosHud.get(orbe) == alvo) numerosHud.remove(orbe);
            }
        });
        numero.anim = anim;
        anim.start();
    }

    /** Some rápido com o número antigo da orbe quando outro tipo de número toma o lugar dele. */
    private void encerrarNumeroHud(ViewGroup raiz, NumeroHud numero) {
        if (numero.anim != null) {
            numero.anim.removeAllListeners();
            numero.anim.cancel();
        }
        StrokeTextView txt = numero.view;
        txt.animate().alpha(0f).translationYBy(-txt.getHeight() * 0.3f).setDuration(140)
                .withEndAction(() -> raiz.removeView(txt)).start();
    }

    private void pulsarOrbePainel(View orbe) {
        orbe.animate().cancel();
        orbe.setScaleX(1.18f);
        orbe.setScaleY(1.18f);
        orbe.animate().scaleX(1f).scaleY(1f).setDuration(260)
                .setInterpolator(new android.view.animation.OvershootInterpolator(2f)).start();
    }

    private List<View> getViewsUiAbertura() {
        List<View> views = new ArrayList<>();
        View painel = heroiJogador != null && painelJogador != null ? heroiJogador.view(CartaBase.VIEW_CARTA) : null;
        View[] candidatas = {hudJogador, brasaoVidaHud, btnDesistirPartida, viewUnidadesRestantesPartida,
                viewVidaHeroiPartida, viewVidaBotDuelo, painel};
        for (View v : candidatas) {
            if (v != null) views.add(v);
        }
        views.addAll(viewsExtrasHud);
        return views;
    }

    /** A mesa "assenta" com um leve zoom enquanto o portal se abre e as cartas são distribuídas. */
    private void animarAberturaMesa() {
        if (viewPrincipal == null) {
            return;
        }
        viewPrincipal.setScaleX(1.08f);
        viewPrincipal.setScaleY(1.08f);
        viewPrincipal.animate()
                .scaleX(1f)
                .scaleY(1f)
                .setStartDelay(60)
                .setDuration(850)
                .setInterpolator(new android.view.animation.DecelerateInterpolator(2f))
                .start();
    }

    private void getUi() {
        animacao = new Animacao();
        animacao.activity = this;
        Animacao.aoMudarStatusJogador = this::atualizarPainelJogador;
        animacao.centroFaixaTurno = this::centroFaixaTurnoNaTela;
        viewPrincipal = findViewById(R.id.viewPrincipal);
        animacao.viewPrincipal = viewPrincipal;
        animacao.txtTurno = findViewById(R.id.txtTurno);
        animacao.animTurnoLinhaComTexto("...");

        viewCartaDetalheBg = findViewById(R.id.viewCartaDetalheBg);
        viewCartaDetalheBg.setOnClickListener(v -> viewCartaDetalheBg.setVisibility(View.GONE));
        campoAnimador = new SalaNovoModoCampoAnimador(handlerLongClick);

        viewResultado = findViewById(R.id.viewResultado);
        txtResultado = findViewById(R.id.txtResultado);
        btnContinuar = findViewById(R.id.btnContinuar);
        configurarUiLojaPartida();
    }

    private void configurarUiLojaPartida() {
        adicionarSlotsCampo();

        // Ouro, loja e passar turno ficam na HUD acima da mão.
        criarHudJogador();
        criarBotaoDesistir();
        criarBotaoPausarLavaDev();

        viewUnidadesRestantesPartida = new ConstraintLayout(this);
        ConstraintLayout.LayoutParams paramsUnidades = new ConstraintLayout.LayoutParams(
                ConstraintLayout.LayoutParams.WRAP_CONTENT,
                ConstraintLayout.LayoutParams.WRAP_CONTENT
        );
        paramsUnidades.startToStart = ConstraintLayout.LayoutParams.PARENT_ID;
        paramsUnidades.topToTop = ConstraintLayout.LayoutParams.PARENT_ID;
        paramsUnidades.leftMargin = getDp(20);
        paramsUnidades.topMargin = getDp(20);

        ImageView imgUnidades = new ImageView(this);
        imgUnidades.setImageResource(R.drawable.minion_info);
        ConstraintLayout.LayoutParams paramsImgUnidades = new ConstraintLayout.LayoutParams(getDp(30), getDp(30));
        paramsImgUnidades.startToStart = ConstraintLayout.LayoutParams.PARENT_ID;
        paramsImgUnidades.topToTop = ConstraintLayout.LayoutParams.PARENT_ID;
        paramsImgUnidades.bottomToBottom = ConstraintLayout.LayoutParams.PARENT_ID;
        viewUnidadesRestantesPartida.addView(imgUnidades, paramsImgUnidades);

        LinearLayout barraUnidades = new LinearLayout(this);
        barraUnidades.setId(View.generateViewId());
        barraUnidades.setOrientation(LinearLayout.HORIZONTAL);
        barraUnidades.setGravity(Gravity.START);
        barraUnidades.setPadding(getDp(20), getDp(5), getDp(5), getDp(5));
        barraUnidades.setBackgroundResource(R.drawable.view_popup_r4);
        txtUnidadesRestantesPartida = new TextView(this);
        txtUnidadesRestantesPartida.setTypeface(FonteIdioma.getTypefaceComFallback(
                this,
                R.font.averiaseriflibre_regular,
                Typeface.BOLD
        ));
        txtUnidadesRestantesPartida.setTextColor(getColor(R.color.white));
        TamanhoUI.aplicarTexto(txtUnidadesRestantesPartida, 16);
        txtUnidadesRestantesPartida.setMaxLines(1);
        txtUnidadesRestantesPartida.setEllipsize(TextUtils.TruncateAt.END);
        txtUnidadesRestantesPartida.setText("0");
        barraUnidades.addView(txtUnidadesRestantesPartida, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
        ));
        ConstraintLayout.LayoutParams paramsBarraUnidades = new ConstraintLayout.LayoutParams(
                getDp(LARGURA_BARRA_TOPO_PARTIDA_DP),
                ConstraintLayout.LayoutParams.WRAP_CONTENT
        );
        paramsBarraUnidades.startToStart = ConstraintLayout.LayoutParams.PARENT_ID;
        paramsBarraUnidades.topToTop = ConstraintLayout.LayoutParams.PARENT_ID;
        paramsBarraUnidades.bottomToBottom = ConstraintLayout.LayoutParams.PARENT_ID;
        paramsBarraUnidades.leftMargin = getDp(15);
        viewUnidadesRestantesPartida.addView(barraUnidades, paramsBarraUnidades);
        imgUnidades.bringToFront();
        viewPrincipal.addView(viewUnidadesRestantesPartida, paramsUnidades);


        viewVidaHeroiPartida = new ConstraintLayout(this);
        viewVidaHeroiPartida.setBackgroundResource(R.drawable.icone_vida);
        txtVidaHeroiPartida = new StrokeTextView(this);
        txtVidaHeroiPartida.setTypeface(ResourcesCompat.getFont(this, R.font.lugate_regular));
        txtVidaHeroiPartida.setTextColor(getColor(R.color.white));
        txtVidaHeroiPartida.setGravity(Gravity.CENTER);
        txtVidaHeroiPartida.setTextAlignment(View.TEXT_ALIGNMENT_CENTER);
        txtVidaHeroiPartida.setIncludeFontPadding(false);
        int tamanhoVidaHeroi = getDp(TAMANHO_BOTAO_LOJA_DP);
        configurarTextoVidaHeroiPartida(tamanhoVidaHeroi);
        viewVidaHeroiPartida.addView(txtVidaHeroiPartida, getParamsTextoVidaHeroiPartida(tamanhoVidaHeroi));
        viewPrincipal.addView(viewVidaHeroiPartida, getParamsVidaHeroiAoLadoHeroi());
        viewVidaHeroiPartida.setVisibility(View.GONE);

        atualizarMoedasPartida();
        atualizarUnidadesRestantesPartida();
        atualizarVidaHeroiPartida();
        FonteIdioma.aplicarFonteSistemaQuandoNecessario(viewPrincipal);
    }

    /** Campo: 6 espaços com borda branca para cada lado (onde as cartas ficam). Só no Duelo. */
    private void adicionarSlotsCampo() {
        if (viewPrincipal == null || !modoDuelo) {
            return;
        }
        for (int lado = 0; lado < 2; lado++) {
            boolean jogador = lado == 1;
            for (int posicao = 0; posicao < 6; posicao++) {
                ConstraintLayout.LayoutParams params = getParamsCartaTabuleiroNovoModo(posicao, jogador);
                View slot = new View(this);
                slot.setBackground(criarFundoSlotCampo());
                slot.setClickable(false);
                slot.setFocusable(false);
                slot.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
                // Índice 0: fica sempre atrás das cartas e da interface
                viewPrincipal.addView(slot, 0, params);
            }
        }
    }

    private GradientDrawable criarFundoSlotCampo() {
        GradientDrawable fundo = new GradientDrawable();
        fundo.setCornerRadius(getDp(3));
        fundo.setColor(Color.argb(40, 0, 0, 0));
        fundo.setStroke(Math.max(1, getDp(1.5f)), Color.argb(200, 255, 255, 255));
        return fundo;
    }

    private GradientDrawable criarFundoGlowLoja() {
        int ouro = getColor(R.color.ouro);
        GradientDrawable glow = new GradientDrawable();
        glow.setShape(GradientDrawable.OVAL);
        glow.setColor(Color.argb(42, Color.red(ouro), Color.green(ouro), Color.blue(ouro)));
        glow.setStroke(getDp(2), ouro);
        return glow;
    }

    private ConstraintLayout.LayoutParams getParamsVidaHeroiAoLadoHeroi() {
        int tamanhoBotao = getDp(TAMANHO_BOTAO_LOJA_DP);
        ConstraintLayout.LayoutParams paramsSlotVida = TamanhoUI.getParamsBaralho(3, true, true);
        ConstraintLayout.LayoutParams paramsVida = new ConstraintLayout.LayoutParams(tamanhoBotao, tamanhoBotao);
        paramsVida.startToStart = ConstraintLayout.LayoutParams.PARENT_ID;
        paramsVida.topToTop = ConstraintLayout.LayoutParams.PARENT_ID;
        paramsVida.leftMargin = paramsSlotVida.leftMargin + ((paramsSlotVida.width - tamanhoBotao) / 2);
        paramsVida.topMargin = paramsSlotVida.topMargin + ((paramsSlotVida.height - tamanhoBotao) / 2);
        return paramsVida;
    }

    private void configurarTextoVidaHeroiPartida(int tamanhoViewPx) {
        int minSp = pxParaSp(tamanhoViewPx * 0.35f);
        int maxSp = pxParaSp(tamanhoViewPx * 0.72f);

        TextViewCompat.setAutoSizeTextTypeUniformWithConfiguration(
                txtVidaHeroiPartida,
                minSp,
                Math.max(minSp, maxSp),
                1,
                TypedValue.COMPLEX_UNIT_SP
        );
    }

    private ConstraintLayout.LayoutParams getParamsTextoVidaHeroiPartida(int tamanhoViewPx) {
        int margemTexto = Math.max(1, Math.round(tamanhoViewPx * 0.033f));
        ConstraintLayout.LayoutParams paramsTexto = new ConstraintLayout.LayoutParams(
                ConstraintLayout.LayoutParams.MATCH_PARENT,
                ConstraintLayout.LayoutParams.MATCH_PARENT
        );
        paramsTexto.startToStart = ConstraintLayout.LayoutParams.PARENT_ID;
        paramsTexto.endToEnd = ConstraintLayout.LayoutParams.PARENT_ID;
        paramsTexto.topToTop = ConstraintLayout.LayoutParams.PARENT_ID;
        paramsTexto.bottomToBottom = ConstraintLayout.LayoutParams.PARENT_ID;
        // Fonte lugate centrada nos números: mesma área de antes, agora com margens iguais.
        int margemVertical = Math.round(margemTexto * 2.5f);
        paramsTexto.setMargins(margemTexto, margemVertical, margemTexto, margemVertical);
        return paramsTexto;
    }

    private int pxParaSp(float pixels) {
        return Math.max(1, Math.round(pixels / getResources().getDisplayMetrics().scaledDensity));
    }

    private void trazerUiLojaPartidaParaFrente() {
        if (viewUnidadesRestantesPartida != null) {
            viewUnidadesRestantesPartida.bringToFront();
        }
        if (viewMoedasPartida != null) {
            viewMoedasPartida.bringToFront();
        }
        if (glowLojaPartida != null) {
            glowLojaPartida.bringToFront();
        }
        if (btnLojaPartida != null) {
            btnLojaPartida.bringToFront();
        }
        if (imgTurnoSalaPartida != null) {
            imgTurnoSalaPartida.bringToFront();
        }
    }

    private void trazerIndicadoresPartidaParaFrente() {
        if (viewUnidadesRestantesPartida != null) {
            viewUnidadesRestantesPartida.bringToFront();
        }
        if (viewMoedasPartida != null) {
            viewMoedasPartida.bringToFront();
        }
    }

    private void atualizarMoedasPartida() {
        if (txtMoedasPartida != null) {
            txtMoedasPartida.setText(String.valueOf(moedasPartida));
        }
        atualizarAnimacaoLojaDisponivel();
        agendarPassagemAutomaticaTurno();
    }

    private void atualizarAnimacaoLojaDisponivel() {
        if (moedasPartida >= CUSTO_TALENTO_LOJA) {
            iniciarAnimacaoLojaDisponivel();
        } else {
            pararAnimacaoLojaDisponivel();
        }
    }

    /**
     * O turno só passa com a mão parada: nem carta chegando (a entrada brigaria com o descarte e as
     * cartas sumiriam e voltariam), nem carta no dedo do jogador.
     */
    private boolean podePassarTurno() {
        return gameController != null && jogadorPodeAgirPartida && !maoEmMovimento()
                && (!modoTutorial || passoTutorial == PassoTutorial.TURNO);
    }

    private boolean maoEmMovimento() {
        return (maoView != null && maoView.temEntradaCartaPendente()) || getIndiceMaoAtual(cartaArrastadaMao) >= 0;
    }

    /** A ampulheta fica apagada enquanto há carta chegando na mão, como já fica durante o efeito de uma carta. */
    private void atualizarBotaoPassarTurno() {
        aplicarEstadoBotaoHud(imgTurnoSalaPartida,
                jogadorPodeAgirPartida && (maoView == null || !maoView.temEntradaCartaPendente()));
    }

    private void agendarPassagemAutomaticaTurno() {
        if (viewPrincipal == null || gameController == null || modoTutorial) {
            return;
        }

        int versao = ++versaoAutoPassarTurno;
        viewPrincipal.postDelayed(() -> {
            if (versao != versaoAutoPassarTurno || gameController == null) {
                return;
            }

            // Com carta chegando ou no dedo, espera: o fim da entrada e o fim do toque agendam de novo.
            if (maoEmMovimento()) {
                return;
            }

            if (gameController.devePassarTurnoAutomaticamente(existeCompraDisponivelLojaPartida())) {
                gameController.passarTurnoJogador();
            }
        }, 120L);
    }

    private boolean existeCompraDisponivelLojaPartida() {
        // A loja saiu da partida: nunca segura a passagem automática de turno.
        return false;
    }

    private void atualizarEstadoInteracaoJogador(boolean jogadorPodeAgir) {
        jogadorPodeAgirPartida = jogadorPodeAgir;
        if (jogadorPodeAgir) {
            reservasHordaLiberadas = true;
        }
        aplicarEstadoBotaoHud(btnLojaPartida, jogadorPodeAgir);
        atualizarBotaoPassarTurno();
        atualizarVisibilidadeReservasHorda();
        atualizarAnimacaoLojaDisponivel();
    }

    private void atualizarVisibilidadeReservasHorda() {
        for (int i = TAMANHO_FILEIRA_HORDA; i < MAX_SLOTS_HORDA && i < inimigos.size(); i++) {
            CartaBase carta = inimigos.get(i);
            if (carta == null || !carta.aguardandoEntradaHorda) {
                continue;
            }
            View viewCarta = carta.view(CartaBase.VIEW_CARTA);
            if (viewCarta != null) {
                viewCarta.setVisibility(reservasHordaLiberadas ? View.VISIBLE : View.INVISIBLE);
            }
        }
    }

    private void iniciarAnimacaoLojaDisponivel() {
        if (!jogadorPodeAgirPartida) {
            pararAnimacaoLojaDisponivel();
            return;
        }
        if (glowLojaPartida == null || animacaoGlowLojaPartida != null) {
            return;
        }

        glowLojaPartida.setVisibility(View.VISIBLE);
        ObjectAnimator alpha = ObjectAnimator.ofFloat(glowLojaPartida, View.ALPHA, 0.12f, 0.65f, 0.12f);
        ObjectAnimator scaleX = ObjectAnimator.ofFloat(glowLojaPartida, View.SCALE_X,
                ESCALA_GLOW_LOJA_MIN, ESCALA_GLOW_LOJA_MAX, ESCALA_GLOW_LOJA_MIN);
        ObjectAnimator scaleY = ObjectAnimator.ofFloat(glowLojaPartida, View.SCALE_Y,
                ESCALA_GLOW_LOJA_MIN, ESCALA_GLOW_LOJA_MAX, ESCALA_GLOW_LOJA_MIN);
        alpha.setRepeatCount(ValueAnimator.INFINITE);
        scaleX.setRepeatCount(ValueAnimator.INFINITE);
        scaleY.setRepeatCount(ValueAnimator.INFINITE);
        alpha.setRepeatMode(ValueAnimator.RESTART);
        scaleX.setRepeatMode(ValueAnimator.RESTART);
        scaleY.setRepeatMode(ValueAnimator.RESTART);

        animacaoGlowLojaPartida = new AnimatorSet();
        animacaoGlowLojaPartida.playTogether(alpha, scaleX, scaleY);
        animacaoGlowLojaPartida.setDuration(DURACAO_GLOW_LOJA_MS);
        animacaoGlowLojaPartida.setInterpolator(new AccelerateDecelerateInterpolator());
        animacaoGlowLojaPartida.start();
        trazerUiLojaPartidaParaFrente();
    }

    private void pararAnimacaoLojaDisponivel() {
        if (animacaoGlowLojaPartida != null) {
            animacaoGlowLojaPartida.cancel();
            animacaoGlowLojaPartida = null;
        }
        if (glowLojaPartida != null) {
            glowLojaPartida.setAlpha(0f);
            glowLojaPartida.setScaleX(ESCALA_GLOW_LOJA_MIN);
            glowLojaPartida.setScaleY(ESCALA_GLOW_LOJA_MIN);
            glowLojaPartida.setVisibility(View.INVISIBLE);
        }
    }

    private void atualizarVidaHeroiPartida() {
        if (heroiJogador != null) {
            Tipo.getTxt(
                    heroiJogador.tipo,
                    heroiJogador.recarga,
                    heroiJogador.vida,
                    heroiJogador.txt(CartaBase.TXT_COOLDOWN),
                    heroiJogador.txt(CartaBase.TXT_PODER),
                    heroiJogador.view(CartaBase.VIEW_COOLDOWN)
            );
            Tipo.atualizarMana(heroiJogador);
        }
        if (viewVidaHeroiPartida != null) {
            viewVidaHeroiPartida.setVisibility(View.GONE);
        }
    }

    private int aplicarDanoVidaHeroi(int dano) {
        if (heroiJogador != null) {
            heroiJogador.vida = Math.max(0, heroiJogador.vida - Math.max(0, dano));
        }
        atualizarVidaHeroiPartida();
        trazerUiLojaPartidaParaFrente();
        return Math.max(0, heroiJogador != null ? heroiJogador.vida : 0);
    }

    private void atualizarUnidadesRestantesPartida() {
        if (viewUnidadesRestantesPartida != null) {
            viewUnidadesRestantesPartida.setVisibility(View.GONE);
        }
    }

    private void adicionarMoedasPartida(CartaBase carta) {
        if (carta == null) {
            return;
        }

        // Sem loja na partida, o ouro da partida não é mais usado (nem mostrado).
        moedasPartida += MOEDAS_POR_CARTA_DESTRUIDA;
    }

    private void animarMoedaBotDestruido(CartaBase carta) {
        if (viewPrincipal == null || carta == null) {
            return;
        }

        View destino = imgMoedaPartida != null ? imgMoedaPartida : viewMoedasPartida;
        PointF origemCentro = getCentroBotDestruido(carta);
        PointF destinoCentro = getCentroViewRelativoAoPrincipal(destino);
        if (origemCentro == null || destinoCentro == null) {
            return;
        }

        int tamanhoMoeda = getDp(TAMANHO_MOEDA_ANIM_DP);
        float origemX = origemCentro.x - (tamanhoMoeda / 2f);
        float origemY = origemCentro.y - (tamanhoMoeda / 2f);
        float destinoX = destinoCentro.x - (tamanhoMoeda / 2f);
        float destinoY = destinoCentro.y - (tamanhoMoeda / 2f);

        ImageView moedaAnimada = new ImageView(this);
        moedaAnimada.setImageResource(R.drawable.coin);
        moedaAnimada.setScaleType(ImageView.ScaleType.FIT_CENTER);
        moedaAnimada.setClickable(false);

        ConstraintLayout.LayoutParams paramsMoeda = new ConstraintLayout.LayoutParams(tamanhoMoeda, tamanhoMoeda);
        paramsMoeda.leftToLeft = ConstraintLayout.LayoutParams.PARENT_ID;
        paramsMoeda.topToTop = ConstraintLayout.LayoutParams.PARENT_ID;
        paramsMoeda.leftMargin = Math.round(origemX);
        paramsMoeda.topMargin = Math.round(origemY);
        viewPrincipal.addView(moedaAnimada, paramsMoeda);
        moedaAnimada.setAlpha(0f);
        moedaAnimada.setTranslationZ(getDp(40));
        moedaAnimada.bringToFront();

        Path caminho = new Path();
        caminho.moveTo(origemX, origemY);
        float controleX = (origemX + destinoX) / 2f;
        float controleY = Math.min(origemY, destinoY) - getDp(70);
        caminho.quadTo(controleX, controleY, destinoX, destinoY);

        ObjectAnimator movimento = ObjectAnimator.ofFloat(moedaAnimada, View.X, View.Y, caminho);
        ObjectAnimator alpha = ObjectAnimator.ofFloat(moedaAnimada, View.ALPHA, 0f, 0.95f, 0.25f);
        ObjectAnimator scaleX = ObjectAnimator.ofFloat(moedaAnimada, View.SCALE_X, 1f, 0.65f);
        ObjectAnimator scaleY = ObjectAnimator.ofFloat(moedaAnimada, View.SCALE_Y, 1f, 0.65f);

        AnimatorSet animacaoMoeda = new AnimatorSet();
        animacaoMoeda.playTogether(movimento, alpha, scaleX, scaleY);
        animacaoMoeda.setDuration(DURACAO_ANIM_MOEDA_MS);
        animacaoMoeda.setInterpolator(new AccelerateDecelerateInterpolator());
        animacaoMoeda.addListener(new AnimatorListenerAdapter() {
            @Override
            public void onAnimationEnd(Animator animation) {
                removerViewAnimacaoMoeda(moedaAnimada);
            }

            @Override
            public void onAnimationCancel(Animator animation) {
                removerViewAnimacaoMoeda(moedaAnimada);
            }
        });
        animacaoMoeda.start();
    }

    private PointF getCentroBotDestruido(CartaBase carta) {
        int posicao = inimigos.indexOf(carta);
        if (posicao >= 0) {
            ConstraintLayout.LayoutParams paramsCarta = getParamsCartaTabuleiroNovoModo(posicao, false);
            return new PointF(
                    paramsCarta.leftMargin + (paramsCarta.width / 2f),
                    paramsCarta.topMargin + (paramsCarta.height / 2f)
            );
        }

        return getCentroViewRelativoAoPrincipal(carta.view(CartaBase.VIEW_CARTA));
    }

    private PointF getCentroViewRelativoAoPrincipal(View view) {
        if (viewPrincipal == null || view == null) {
            return null;
        }

        int largura = view.getWidth() > 0 ? view.getWidth() : view.getLayoutParams().width;
        int altura = view.getHeight() > 0 ? view.getHeight() : view.getLayoutParams().height;
        if (largura <= 0 || altura <= 0) {
            return null;
        }

        int[] posicaoPrincipal = new int[2];
        int[] posicaoView = new int[2];
        viewPrincipal.getLocationOnScreen(posicaoPrincipal);
        view.getLocationOnScreen(posicaoView);
        return new PointF(
                posicaoView[0] - posicaoPrincipal[0] + (largura / 2f),
                posicaoView[1] - posicaoPrincipal[1] + (altura / 2f)
        );
    }

    private void removerViewAnimacaoMoeda(View viewMoeda) {
        if (viewMoeda == null) {
            return;
        }

        ViewGroup parent = (ViewGroup) viewMoeda.getParent();
        if (parent != null) {
            parent.removeView(viewMoeda);
        }
    }

    private void configurarResultado() {
        btnContinuar.setOnClickListener(v -> {
            Intent returnIntent = new Intent();
            setResult(RESULT_OK, returnIntent);
            finish();
        });
    }

    private void configurarPartida() {
        moedasPartida = 0;
        atualizarMoedasPartida();
        atualizarVidaHeroiPartida();
        // Encontro único: não há fila de inimigos nem chefe após o combate.
        gerenciadorHorda = null;

        String[] deckAtual = obterDeckPlayer();

        List<String> cartasNaoHeroi = new ArrayList<>();
        String nomeHeroi = "";

        for (String nomeCarta : deckAtual) {
            if (!nomeCartaValido(nomeCarta)) {
                continue;
            }

            String tipo = getTipoCarta(nomeCarta);
            if ("heroi".equals(tipo)) {
                nomeHeroi = nomeCarta;
            } else {
                cartasNaoHeroi.add(nomeCarta);
            }
        }

        if (!nomeCartaValido(nomeHeroi)) {
            nomeHeroi = Baralho.deck[0];
        }

        if (!deckPlayerTesteAtivo() && !modoTutorial) {
            Collections.shuffle(cartasNaoHeroi);
        }
        cartasCompra.clear();
        cartasCompra.addAll(cartasNaoHeroi);
        deckPartidaNomes.clear();
        deckPartidaNomes.addAll(cartasNaoHeroi);
        maoView = new SalaNovoModoMao(this, maoJogador, handlerLongClick);
        maoView.setOnEntradaCartaConcluida(() -> {
            atualizarTurnoAposEntradaMao();
            if (!maoView.temEntradaCartaPendente()) atualizarBotaoPassarTurno();
            agendarPassagemAutomaticaTurno();
        });
        armaduraView = new SalaNovoModoArmadura(this, maoView, this::criarCartaArmaduraCampo, animacao);

        heroiJogador = criarCartaTabuleiro(4, true);
        GameControllerNovo.configurarCarta(this, heroiJogador, nomeHeroi);
        // Sem herói: a carta do jogador vira só o painel de vida/mana/defesa (entra com a UI).
        transformarEmPainelJogador(heroiJogador);

        garantirSlotsMao(QTD_CARTAS_MAO_INICIAL);
        for (int i = 0; i < QTD_CARTAS_MAO_INICIAL; i++) {
            CartaBase cartaMao = maoJogador.get(i);

            if (cartasCompra.isEmpty()) {
                GameControllerNovo.limparCarta(cartaMao);
            } else {
                GameControllerNovo.configurarCarta(this, cartaMao, cartasCompra.remove(0));
            }
        }
        entradaInicialMaoPendente = true;
        if (dropTalentosCampanhaPendente) {
            // Campanha: a mão só entra depois dos 3 drops de talento (as cartas ficam ocultas até lá).
            maoView.pausarEntrada();
        }
        maoView.animarEntrada(ORDEM_ENTRADA_MAO_APOS_CAMPO);

        for (int i = 0; i < MAX_SLOTS_HORDA; i++) {
            CartaBase inimigo = criarSlotHorda(i);
            inimigos.add(inimigo);
        }
        configurarHordaInicial();

        gameController = new GameControllerNovo(
                this,
                animacao,
                heroiJogador,
                maoJogador,
                inimigos,
                cartasCompra,
                armaduraView::existeSlotLivre,
                new GameControllerNovo.MaoListener() {
                    @Override
                    public void aoMaoAlterada(boolean animar) {
                        ajustarLequeMao(animar);
                        agendarPassagemAutomaticaTurno();
                    }

                    @Override
                    public void aoManaHeroiAlterada(int manaAtual) {
                        atualizarEstadoManaMao(manaAtual);
                        agendarPassagemAutomaticaTurno();
                    }

                    @Override
                    public void aoGarantirSlotsMao(int quantidade) {
                        garantirSlotsMao(quantidade);
                    }

                    @Override
                    public void aoCartasCompradas(List<CartaBase> cartasCompradas) {
                        ajustarLequeMaoComCompra(cartasCompradas);
                        atualizarBotaoPassarTurno();
                        agendarPassagemAutomaticaTurno();
                    }

                    @Override
                    public void aoDescartarMao() {
                        maoView.encerrarEntradas();
                    }

                    @Override
                    public void aoPilhasAlteradas() {
                        atualizarPilhasPartida();
                    }
                },
                // Tutorial: mesmo sem inimigos em pé não há vitória, prêmio nem progresso.
                modoTutorial ? () -> true : modoSobrevivencia ? this::aoMinionSobrevivenciaDerrotado : null,
                this::exibirResultado,
                this::adicionarMoedasPartida,
                new GameControllerNovo.VidaHeroiListener() {
                    @Override
                    public int aoDanoHeroi(int dano) {
                        return aplicarDanoVidaHeroi(dano);
                    }

                    @Override
                    public boolean heroiVivo() {
                        return heroiJogador != null && heroiJogador.vida > 0;
                    }
                }
        );
        gameController.setEstadoInteracaoListener(this::atualizarEstadoInteracaoJogador);
        gameController.setDropCartaListener(this::animarDropCartaBot);
        atualizarPilhasPartida();

        if (entradaHordaEmAndamento) {
            gameController.bloquearEntradaHorda();
        }
        gameController.iniciar();
        atualizarTurnoAposEntradaMao();
        trazerUiLojaPartidaParaFrente();
    }

    // ===================== Modo Duelo (estilo Yu-Gi-Oh) =====================
    // Mesma tela do modo Normal; só as regras (DueloRegras) e as orbes de vida mudam.
    // O campo começa vazio. Cada lado tem 5 zonas; o 6º espaço guarda a orbe de vida.

    private static final long PASSO_BOT_DUELO_MS = 650L;
    /** Zonas do jogador: fileira da frente (centro primeiro) e depois a de trás. */
    private static final int[] POSICOES_CAMPO_JOGADOR_DUELO = {4, 3, 5, 0, 1, 2};
    private DueloRegras duelo;
    private int[] posicoesCampoBotDuelo;
    private final CartaBase[] campoDueloJogador = new CartaBase[DueloRegras.SLOTS_CAMPO];
    private final CartaBase[] campoDueloBot = new CartaBase[DueloRegras.SLOTS_CAMPO];
    private ConstraintLayout viewVidaBotDuelo;
    private StrokeTextView txtVidaBotDuelo;
    private boolean dueloAnimando;
    private boolean dueloEncerrado;

    private void configurarPartidaDuelo() {
        duelo = new DueloRegras(carregarDeckDuelo());

        // Bot: fileira da frente (centro primeiro) e depois a de trás.
        posicoesCampoBotDuelo = new int[]{1, 0, 2, 3, 4, 5};

        for (int i = 0; i < DueloRegras.SLOTS_CAMPO; i++) {
            campoDueloJogador[i] = criarCartaTabuleiro(POSICOES_CAMPO_JOGADOR_DUELO[i], true, true);
            campoDueloBot[i] = criarCartaTabuleiro(posicoesCampoBotDuelo[i], false, true);
            GameControllerNovo.limparCarta(campoDueloJogador[i]);
            GameControllerNovo.limparCarta(campoDueloBot[i]);
            configurarAtaqueDuelo(campoDueloJogador[i], i);
        }

        // Orbes de vida (20) no meio do campo: jogador à direita, bot à esquerda.
        // As duas são criadas do mesmo jeito para ficarem com a mesma fonte.
        viewPrincipal.removeView(viewVidaHeroiPartida);
        viewVidaHeroiPartida = new ConstraintLayout(this);
        txtVidaHeroiPartida = new StrokeTextView(this);
        configurarOrbeVidaDuelo(viewVidaHeroiPartida, txtVidaHeroiPartida, true);
        viewVidaBotDuelo = new ConstraintLayout(this);
        txtVidaBotDuelo = new StrokeTextView(this);
        configurarOrbeVidaDuelo(viewVidaBotDuelo, txtVidaBotDuelo, false);

        if (viewUnidadesRestantesPartida != null) viewUnidadesRestantesPartida.setVisibility(View.GONE);
        if (btnLojaPartida != null) btnLojaPartida.setVisibility(View.GONE);
        imgTurnoSalaPartida.setOnClickListener(v -> {
            if (dueloJogadorPodeInteragir()) iniciarTurnoBotDuelo();
        });

        maoView = new SalaNovoModoMao(this, maoJogador, handlerLongClick);
        maoView.setOnEntradaCartaConcluida(() -> {
            if (uiAberturaPendente && !maoView.temEntradaCartaPendente()) liberarUiAbertura();
        });
        iniciarTurnoJogadorDuelo();
        sincronizarMaoDuelo(true);
        trazerUiLojaPartidaParaFrente();
    }

    /** Deck salvo na aba Coleção; aqui o herói também é uma carta jogável. */
    private List<String> carregarDeckDuelo() {
        String[] deck = Baralho.normalizarDeck(SharedPrefUtil.loadStringArray(
                getApplicationContext(), SharedPrefUtil.PREF_BARALHO, Baralho.deck));
        List<String> cartas = new ArrayList<>();
        for (String carta : deck) {
            if (nomeCartaValido(carta) && !Baralho.isJogador(carta)
                    && Baralho.buscarPorNome(carta) != Baralho.CARTA_VAZIA) {
                cartas.add(carta.trim());
            }
        }
        return cartas;
    }

    private void configurarOrbeVidaDuelo(ConstraintLayout orbe, StrokeTextView texto, boolean jogador) {
        int tamanho = jogador ? u(HUD_VIDA_U) : getDp(TAMANHO_BOTAO_LOJA_DP);
        orbe.setBackgroundResource(R.drawable.icone_vida);
        texto.setTypeface(ResourcesCompat.getFont(this, R.font.lugate_regular));
        texto.setTextColor(getColor(R.color.white));
        texto.setGravity(Gravity.CENTER);
        texto.setTextAlignment(View.TEXT_ALIGNMENT_CENTER);
        texto.setIncludeFontPadding(false);
        int minSp = pxParaSp(tamanho * 0.35f);
        TextViewCompat.setAutoSizeTextTypeUniformWithConfiguration(texto,
                minSp, Math.max(minSp, pxParaSp(tamanho * 0.72f)), 1, TypedValue.COMPLEX_UNIT_SP);
        orbe.addView(texto, getParamsTextoVidaHeroiPartida(tamanho));
        viewPrincipal.addView(orbe, getParamsVidaDuelo(jogador));
        orbe.setVisibility(View.VISIBLE);
    }

    /** Orbe no meio do espaço entre os dois campos, encostada na lateral das zonas. */
    private ConstraintLayout.LayoutParams getParamsVidaDuelo(boolean jogador) {
        if (jogador) {
            return getParamsVidaHud();
        }
        int tamanho = getDp(TAMANHO_BOTAO_LOJA_DP);
        int esquerda = Integer.MAX_VALUE;
        int direita = Integer.MIN_VALUE;
        int fundoBot = Integer.MIN_VALUE;
        int topoJogador = Integer.MAX_VALUE;
        for (int p = 0; p < 6; p++) {
            ConstraintLayout.LayoutParams j = TamanhoUI.getParamsBaralho(p, true, true);
            ConstraintLayout.LayoutParams b = TamanhoUI.getParamsBaralho(p, false, true);
            esquerda = Math.min(esquerda, Math.min(j.leftMargin, b.leftMargin));
            direita = Math.max(direita, Math.max(j.leftMargin + j.width, b.leftMargin + b.width));
            fundoBot = Math.max(fundoBot, b.topMargin + b.height);
            topoJogador = Math.min(topoJogador, j.topMargin);
        }
        ConstraintLayout.LayoutParams params = new ConstraintLayout.LayoutParams(tamanho, tamanho);
        params.startToStart = ConstraintLayout.LayoutParams.PARENT_ID;
        params.topToTop = ConstraintLayout.LayoutParams.PARENT_ID;
        params.leftMargin = jogador ? direita - tamanho : esquerda;
        params.topMargin = ((fundoBot + topoJogador) / 2) - (tamanho / 2);
        return params;
    }

    private RectF rectSlotDuelo(int posicao, boolean jogador) {
        ConstraintLayout.LayoutParams p = TamanhoUI.getParamsBaralho(posicao, jogador, true);
        return new RectF(p.leftMargin, p.topMargin, p.leftMargin + p.width, p.topMargin + p.height);
    }

    private boolean dueloJogadorPodeInteragir() {
        return duelo != null && duelo.isTurnoJogador() && !dueloAnimando && !dueloEncerrado;
    }

    /** Toda carta que vai ao campo mostra a vida (força de combate), até as armas. */
    private void configurarCartaDuelo(CartaBase carta, String nome) {
        GameControllerNovo.configurarCarta(this, carta, nome);
        // No Duelo o círculo da carta mostra a força de combate, não a vida: sem barra.
        com.games.herti.Ferramentas.BarraVidaView.remover(carta);
        if (!DueloRegras.isMagia(nome)) {
            carta.view(CartaBase.VIEW_PODER).setVisibility(View.VISIBLE);
            carta.txt(CartaBase.TXT_PODER).setText(String.valueOf(DueloRegras.forca(nome)));
        }
    }

    private void renderizarDuelo() {
        txtVidaHeroiPartida.setText(String.valueOf(duelo.jogador.vida));
        txtVidaBotDuelo.setText(String.valueOf(duelo.bot.vida));
        if (txtHudMana != null) txtHudMana.setText(String.valueOf(Math.max(0, duelo.jogador.mana)));
        for (int i = 0; i < DueloRegras.SLOTS_CAMPO; i++) {
            renderizarZonaDuelo(campoDueloJogador[i], duelo.jogador.campo[i]);
            renderizarZonaDuelo(campoDueloBot[i], duelo.bot.campo[i]);
        }
        boolean vez = dueloJogadorPodeInteragir();
        aplicarEstadoBotaoHud(imgTurnoSalaPartida, vez);
        trazerUiLojaPartidaParaFrente();
    }

    private void renderizarZonaDuelo(CartaBase carta, String nome) {
        if (nome.isEmpty()) {
            if (!carta.nome.isEmpty()) GameControllerNovo.limparCarta(carta);
            return;
        }
        if (!nome.equals(carta.nome)) {
            configurarCartaDuelo(carta, nome);
            View view = carta.view(CartaBase.VIEW_CARTA);
            view.setScaleX(0.7f);
            view.setScaleY(0.7f);
            view.setAlpha(0f);
            view.animate().scaleX(1f).scaleY(1f).alpha(1f).setDuration(220).start();
        }
    }

    /** Ajusta os slots da mão às cartas da mão do jogador e reorganiza o leque. */
    private void sincronizarMaoDuelo(boolean entrada) {
        List<String> mao = duelo.jogador.mao;
        garantirSlotsMao(Math.max(1, mao.size()));
        boolean mudou = false;
        for (int i = 0; i < maoJogador.size(); i++) {
            CartaBase carta = maoJogador.get(i);
            String nome = i < mao.size() ? mao.get(i) : "";
            if (nome.equals(carta.nome)) continue;
            mudou = true;
            if (nome.isEmpty()) {
                GameControllerNovo.limparCarta(carta);
            } else {
                configurarCartaDuelo(carta, nome);
            }
        }
        if (entrada) {
            maoView.animarEntrada(0);
        } else if (mudou) {
            maoView.ajustarLeque(true);
        }
        maoView.atualizarEstadoMana(duelo.isTurnoJogador() ? duelo.jogador.mana : 0);
    }

    private View.OnTouchListener criarListenerArrasteDuelo(ConstraintLayout viewCarta, int indiceMao) {
        return new View.OnTouchListener() {
            private float toqueOffsetX, toqueOffsetY, origemX, origemY, origemRotacao, downRawX, downRawY;
            private boolean ativo, longClickExecutado;
            private Runnable longClick;
            private ArrasteCartaFx fxArraste;

            private void pararFxArraste() {
                if (fxArraste != null) fxArraste.parar();
                fxArraste = null;
            }

            @Override
            public boolean onTouch(View v, MotionEvent event) {
                switch (event.getActionMasked()) {
                    case MotionEvent.ACTION_DOWN:
                        ativo = viewCarta.getVisibility() == View.VISIBLE && !maoView.temEntradaCartaPendente()
                                && indiceMao < duelo.jogador.mao.size();
                        if (!ativo) return true;
                        CartaBase carta = maoJogador.get(indiceMao);
                        maoView.cancelarAnimacao(viewCarta);
                        origemX = viewCarta.getX();
                        origemY = viewCarta.getY();
                        origemRotacao = viewCarta.getRotation();
                        downRawX = event.getRawX();
                        downRawY = event.getRawY();
                        toqueOffsetX = event.getRawX() - origemX;
                        toqueOffsetY = event.getRawY() - origemY;
                        longClickExecutado = false;
                        pararFxArraste();
                        longClick = () -> {
                            longClickExecutado = true;
                            pararFxArraste();
                            voltarCartaParaOrigem(viewCarta, origemX, origemY, origemRotacao, 0f, false);
                            exibirCartaDetalhe(carta);
                        };
                        handlerLongClick.postDelayed(longClick, ViewConfiguration.getLongPressTimeout());
                        if (dueloJogadorPodeInteragir()) {
                            viewCarta.setTranslationZ(getDp(18));
                            viewCarta.setRotation(0f);
                            viewCarta.setScaleX(SalaNovoModoMao.ESCALA_CARTA_ARRASTE);
                            viewCarta.setScaleY(SalaNovoModoMao.ESCALA_CARTA_ARRASTE);
                        }
                        return true;
                    case MotionEvent.ACTION_MOVE:
                        if (!ativo || longClickExecutado) return true;
                        if (movimentoCancelouLongClick(event, downRawX, downRawY)) {
                            handlerLongClick.removeCallbacks(longClick);
                        }
                        if (!dueloJogadorPodeInteragir()) return true;
                        if (fxArraste == null && viewPrincipal != null
                                && movimentoCancelouLongClick(event, downRawX, downRawY)) {
                            fxArraste = new ArrasteCartaFx(viewPrincipal, viewCarta, downRawX, downRawY);
                        }
                        if (fxArraste != null) {
                            fxArraste.mover(event.getRawX(), event.getRawY());
                        } else {
                            viewCarta.setX(event.getRawX() - toqueOffsetX);
                            viewCarta.setY(event.getRawY() - toqueOffsetY);
                        }
                        return true;
                    case MotionEvent.ACTION_UP:
                    case MotionEvent.ACTION_CANCEL:
                        handlerLongClick.removeCallbacks(longClick);
                        pararFxArraste();
                        if (!ativo || longClickExecutado) return true;
                        ativo = false;
                        int zona = event.getActionMasked() == MotionEvent.ACTION_UP && dueloJogadorPodeInteragir()
                                ? zonaJogadorSoltura(viewCarta, origemY) : -1;
                        if (zona >= 0 && invocarDuelo(indiceMao, zona)) {
                            return true;
                        }
                        voltarCartaParaOrigem(viewCarta, origemX, origemY, origemRotacao, 0f, true);
                        return true;
                    default:
                        return false;
                }
            }
        };
    }

    /** Zona livre sob a carta solta; se só passou da mão para o campo, a primeira zona livre. */
    private int zonaJogadorSoltura(View viewCarta, float origemY) {
        float cx = viewCarta.getX() + viewCarta.getWidth() / 2f;
        float cy = viewCarta.getY() + viewCarta.getHeight() / 2f;
        for (int i = 0; i < DueloRegras.SLOTS_CAMPO; i++) {
            if (duelo.jogador.campo[i].isEmpty()
                    && rectSlotDuelo(POSICOES_CAMPO_JOGADOR_DUELO[i], true).contains(cx, cy)) {
                return i;
            }
        }
        return passouAcimaDaMargemTop(viewCarta, origemY) ? duelo.jogador.slotLivre() : -1;
    }

    private boolean invocarDuelo(int indiceMao, int zona) {
        String nome = duelo.jogador.mao.get(indiceMao);
        if (DueloRegras.custo(nome) > duelo.jogador.mana) {
            Suporte.mensagem(this, Textos.t(Textos.DUELO_SEM_MANA));
            return false;
        }
        if (duelo.invocar(duelo.jogador, indiceMao, zona) == null) return false;
        Sons.tocar(Sons.CARTA_JOGAR);
        // A carta da mão some e entra no campo; o leque se reorganiza.
        GameControllerNovo.limparCarta(maoJogador.get(indiceMao));
        renderizarDuelo();
        reconfigurarMaoDuelo();
        return true;
    }

    /** Depois de tirar uma carta do meio da mão, renomeia os slots na nova ordem. */
    private void reconfigurarMaoDuelo() {
        for (CartaBase carta : maoJogador) GameControllerNovo.limparCarta(carta);
        sincronizarMaoDuelo(false);
        maoView.ajustarLeque(true);
    }

    private void configurarAtaqueDuelo(CartaBase carta, int zona) {
        View.OnTouchListener ataque = new View.OnTouchListener() {
            private MiraFlechaView mira;
            private int alvo = Integer.MIN_VALUE;

            @Override
            public boolean onTouch(View v, MotionEvent event) {
                switch (event.getActionMasked()) {
                    case MotionEvent.ACTION_DOWN:
                        removerMira();
                        if (!dueloJogadorPodeInteragir() || carta.nome.isEmpty()) return true;
                        if (!duelo.jogadorPodeAtacarNesteTurno()) {
                            Suporte.mensagem(SalaNovoModoActivity.this, Textos.t(Textos.DUELO_PRIMEIRO_TURNO));
                            return true;
                        }
                        if (!duelo.podeAtacar(duelo.jogador, zona)) {
                            Suporte.mensagem(SalaNovoModoActivity.this, Textos.t(Textos.DUELO_JA_ATACOU));
                            return true;
                        }
                        mira = criarMiraFlecha(carta.view(CartaBase.VIEW_CARTA));
                        alvo = Integer.MIN_VALUE;
                        return true;
                    case MotionEvent.ACTION_MOVE:
                        if (mira == null) return true;
                        PointF ponta = rawParaPrincipal(event.getRawX(), event.getRawY());
                        mira.setPonta(ponta.x, ponta.y);
                        alvo = alvoDueloNoPonto(ponta);
                        if (alvo == Integer.MIN_VALUE) {
                            mira.setAlvo(null, false);
                        } else {
                            mira.setAlvo(alvo < 0 ? rectNoPrincipal(viewVidaBotDuelo)
                                    : rectNoPrincipal(campoDueloBot[alvo].view(CartaBase.VIEW_CARTA)), true);
                        }
                        return true;
                    case MotionEvent.ACTION_UP:
                    case MotionEvent.ACTION_CANCEL:
                        boolean atacar = mira != null && event.getActionMasked() == MotionEvent.ACTION_UP
                                && alvo != Integer.MIN_VALUE;
                        removerMira();
                        if (atacar) executarAtaqueDuelo(duelo.jogador, zona, alvo, this::semAcao);
                        return true;
                    default:
                        return false;
                }
            }

            private void semAcao() { }

            private void removerMira() {
                if (mira != null) viewPrincipal.removeView(mira);
                mira = null;
            }
        };
        carta.view(CartaBase.VIEW_CARTA).setOnTouchListener(ataque);
        carta.imgView.setOnTouchListener(ataque);
    }

    /** Zona do bot sob o ponto, -1 = ataque direto (campo do bot vazio), MIN_VALUE = nada. */
    private int alvoDueloNoPonto(PointF ponto) {
        for (int i = 0; i < DueloRegras.SLOTS_CAMPO; i++) {
            if (!duelo.bot.campo[i].isEmpty()) {
                RectF r = rectNoPrincipal(campoDueloBot[i].view(CartaBase.VIEW_CARTA));
                if (r != null && r.contains(ponto.x, ponto.y)) return i;
            }
        }
        if (!duelo.bot.temCartaNoCampo()) {
            float limite = rectSlotDuelo(1, false).bottom;
            if (ponto.y <= limite) return -1;
        }
        return Integer.MIN_VALUE;
    }

    private void executarAtaqueDuelo(DueloRegras.Lado atacante, int zona, int alvo, Runnable depois) {
        Sons.tocar(Sons.ATAQUE);
        CartaBase[] meus = atacante.jogador ? campoDueloJogador : campoDueloBot;
        CartaBase[] deles = atacante.jogador ? campoDueloBot : campoDueloJogador;
        View viewAtacante = meus[zona].view(CartaBase.VIEW_CARTA);
        RectF origem = rectNoPrincipal(viewAtacante);
        RectF destino = alvo < 0
                ? rectNoPrincipal(atacante.jogador ? viewVidaBotDuelo : viewVidaHeroiPartida)
                : rectNoPrincipal(deles[alvo].view(CartaBase.VIEW_CARTA));
        DueloRegras.Combate combate = duelo.atacar(atacante, zona, alvo);
        if (combate == null || origem == null || destino == null) {
            depois.run();
            return;
        }

        dueloAnimando = true;
        renderizarBotaoTurnoDuelo();
        viewAtacante.setTranslationZ(getDp(20));
        float dx = (destino.centerX() - origem.centerX()) * 0.8f;
        float dy = (destino.centerY() - origem.centerY()) * 0.8f;
        viewAtacante.animate().translationX(dx).translationY(dy).setDuration(200).withEndAction(() -> {
            View defensora = alvo >= 0 ? deles[alvo].view(CartaBase.VIEW_CARTA) : null;
            if (combate.defensoraDestruida && defensora != null) animarDestruicaoDuelo(defensora);
            if (combate.atacanteDestruida) animarDestruicaoDuelo(viewAtacante);
            DueloRegras.Lado defensor = duelo.rival(atacante);
            if (combate.danoDonoDefensora > 0) {
                mostrarDanoVidaDuelo(defensor.jogador, combate.danoDonoDefensora);
            }
            if (combate.danoDonoAtacante > 0) {
                mostrarDanoVidaDuelo(atacante.jogador, combate.danoDonoAtacante);
            }
            if (!combate.atacanteDestruida) {
                viewAtacante.animate().translationX(0).translationY(0).setDuration(180)
                        .withEndAction(() -> viewAtacante.setTranslationZ(0f)).start();
            }
            handlerLongClick.postDelayed(() -> {
                dueloAnimando = false;
                renderizarDuelo();
                if (combate.defensoraVoltouMao || combate.atacanteVoltouMao) reconfigurarMaoDuelo();
                if (!verificarFimDuelo()) depois.run();
            }, 440);
        }).start();
    }

    private void animarDestruicaoDuelo(View view) {
        view.animate().alpha(0f).scaleX(0.6f).scaleY(0.6f).setDuration(320).start();
    }

    /** "-N" vermelho subindo da orbe de vida, com um tremor na orbe. */
    private void mostrarDanoVidaDuelo(boolean doJogador, int dano) {
        View orbe = doJogador ? viewVidaHeroiPartida : viewVidaBotDuelo;
        StrokeTextView txt = new StrokeTextView(this);
        txt.setText("-" + dano);
        txt.setTextColor(getColor(R.color.vermelho));
        txt.setTypeface(ResourcesCompat.getFont(this, R.font.lugate_regular));
        txt.setTextSize(TypedValue.COMPLEX_UNIT_SP, 30);
        txt.setGravity(Gravity.CENTER);
        ConstraintLayout.LayoutParams base = (ConstraintLayout.LayoutParams) orbe.getLayoutParams();
        ConstraintLayout.LayoutParams params = new ConstraintLayout.LayoutParams(base.width, getDp(48));
        params.startToStart = ConstraintLayout.LayoutParams.PARENT_ID;
        params.topToTop = ConstraintLayout.LayoutParams.PARENT_ID;
        params.leftMargin = base.leftMargin;
        params.topMargin = base.topMargin + (base.height - getDp(48)) / 2;
        txt.setTranslationZ(getDp(30));
        viewPrincipal.addView(txt, params);
        txt.animate().translationYBy(-getDp(46)).alpha(0f).setDuration(950)
                .withEndAction(() -> viewPrincipal.removeView(txt)).start();
        orbe.animate().translationX(getDp(5)).setDuration(50).withEndAction(() ->
                orbe.animate().translationX(-getDp(5)).setDuration(60).withEndAction(() ->
                        orbe.animate().translationX(0).setDuration(50).start()).start()).start();
    }

    private void renderizarBotaoTurnoDuelo() {
        boolean vez = dueloJogadorPodeInteragir();
        aplicarEstadoBotaoHud(imgTurnoSalaPartida, vez);
    }

    private void iniciarTurnoJogadorDuelo() {
        if (dueloEncerrado) return;
        duelo.iniciarTurno(true);
        animacao.animTurno(true, this);
        renderizarDuelo();
        if (duelo.getTurnoNumero() > 1) sincronizarMaoDuelo(false);
    }

    private void iniciarTurnoBotDuelo() {
        if (dueloEncerrado) return;
        duelo.iniciarTurno(false);
        animacao.animTurno(false, this);
        renderizarDuelo();
        maoView.atualizarEstadoMana(0);
        Set<Integer> semAlvo = new java.util.HashSet<>();
        handlerLongClick.postDelayed(() -> proximoPassoBotDuelo(semAlvo), PASSO_BOT_DUELO_MS + 300);
    }

    /** IA simples: invoca, usa magias e ataca quando destrói (ou direto, se o campo do jogador estiver vazio). */
    private void proximoPassoBotDuelo(Set<Integer> semAlvo) {
        if (dueloEncerrado) return;
        DueloRegras.Lado bot = duelo.bot;
        Runnable continuar = () -> handlerLongClick.postDelayed(() -> proximoPassoBotDuelo(semAlvo), PASSO_BOT_DUELO_MS);

        int zonaLivre = bot.slotLivre();
        for (int i = 0; i < bot.mao.size() && zonaLivre >= 0; i++) {
            if (duelo.podeInvocar(bot, i, zonaLivre)) {
                duelo.invocar(bot, i, zonaLivre);
                Sons.tocar(Sons.CARTA_JOGAR);
                renderizarDuelo();
                continuar.run();
                return;
            }
        }

        for (int i = 0; i < bot.mao.size(); i++) {
            if (duelo.podeUsarMagia(bot, i)) {
                int indice = i;
                animarMagiaBotDuelo(bot.mao.get(i), () -> {
                    int dano = duelo.usarMagia(bot, indice);
                    renderizarDuelo();
                    if (dano > 0) mostrarDanoVidaDuelo(true, dano);
                    if (!verificarFimDuelo()) continuar.run();
                });
                return;
            }
        }

        for (int zona = 0; zona < DueloRegras.SLOTS_CAMPO; zona++) {
            if (semAlvo.contains(zona) || !duelo.podeAtacar(bot, zona)) continue;
            int alvo = escolherAlvoBotDuelo(zona);
            if (alvo == Integer.MIN_VALUE) {
                semAlvo.add(zona);
                continue;
            }
            executarAtaqueDuelo(bot, zona, alvo, continuar);
            return;
        }

        handlerLongClick.postDelayed(this::iniciarTurnoJogadorDuelo, 350);
    }

    private int escolherAlvoBotDuelo(int zona) {
        if (!duelo.jogador.temCartaNoCampo()) return -1;
        int forca = DueloRegras.forca(duelo.bot.campo[zona]);
        int melhor = Integer.MIN_VALUE;
        int melhorForca = -1;
        for (int i = 0; i < DueloRegras.SLOTS_CAMPO; i++) {
            String carta = duelo.jogador.campo[i];
            if (carta.isEmpty()) continue;
            int defesa = DueloRegras.forca(carta);
            if (defesa <= forca && defesa > melhorForca) {
                melhor = i;
                melhorForca = defesa;
            }
        }
        return melhor;
    }

    /** A magia do bot aparece no centro do campo e voa até a vida do jogador. */
    private void animarMagiaBotDuelo(String magia, Runnable aoAcertar) {
        Sons.tocar(Sons.MAGIA_BOT);
        dueloAnimando = true;
        renderizarBotaoTurnoDuelo();
        ConstraintLayout.LayoutParams params = getParamsCartaTabuleiroNovoModo(1, false);
        CartaBase carta = Suporte.criarCarta("", this, params, TamanhoUI.getTamanhoCarta(false),
                Suporte.ModoCarta.SALA_BOT);
        GameControllerNovo.configurarCarta(this, carta, magia);
        View view = carta.view(CartaBase.VIEW_CARTA);
        view.setTranslationZ(getDp(30));
        viewPrincipal.addView(view);
        RectF origem = rectSlotDuelo(1, false);
        RectF alvo = rectNoPrincipal(viewVidaHeroiPartida);
        view.setAlpha(0f);
        view.setScaleX(0.6f);
        view.setScaleY(0.6f);
        view.animate().alpha(1f).scaleX(1.1f).scaleY(1.1f).setDuration(260).withEndAction(() ->
                handlerLongClick.postDelayed(() -> view.animate()
                        .translationX(alvo.centerX() - origem.centerX())
                        .translationY(alvo.centerY() - origem.centerY())
                        .scaleX(0.3f).scaleY(0.3f).alpha(0.2f).setDuration(320)
                        .withEndAction(() -> {
                            viewPrincipal.removeView(view);
                            dueloAnimando = false;
                            aoAcertar.run();
                        }).start(), 450)).start();
    }

    private boolean verificarFimDuelo() {
        Boolean venceu = duelo.vencedorJogador();
        if (venceu == null || dueloEncerrado) return dueloEncerrado;
        dueloEncerrado = true;
        handlerLongClick.removeCallbacksAndMessages(null);
        renderizarDuelo();
        exibirResultado(venceu);
        return true;
    }

    private void atualizarTurnoAposEntradaMao() {
        if (animacao == null || maoView == null) {
            return;
        }

        if (!entradaInicialMaoPendente) {
            return;
        }

        if (maoView.temEntradaCartaPendente()) {
            animacao.animTurnoLinhaComTexto("...");
            return;
        }

        entradaInicialMaoPendente = false;
        liberarUiAbertura();
        if (liberarTurnoAposEntradaMao) {
            liberarTurnoAposEntradaMao = false;
            animacao.liberarTurno(this, true);
        }
        if (gameController != null) {
            gameController.atualizarTurnoVisual();
        }
    }

    private String[] obterDeckPlayer() {
        if (modoTutorial) {
            return new String[]{Baralho.JOGADOR, CARTA_TUTORIAL_ALVO, CARTA_TUTORIAL_ESCUDO, CARTA_TUTORIAL_AREA};
        }
        if (deckPlayerTesteAtivo()) {
            String[] deckTeste = parseDeckPlayerString(DECK_PLAYER_STRING);
            if (deckTeste.length > 0) {
                return garantirHeroiDeckTeste(deckTeste);
            }
        }

        return Baralho.normalizarDeck(SharedPrefUtil.loadStringArray(
                getApplicationContext(),
                SharedPrefUtil.PREF_BARALHO,
                Baralho.deck
        ));
    }

    private String[] parseDeckPlayerString(String deckPlayerString) {
        List<String> cartas = new ArrayList<>();
        String[] nomes = deckPlayerString.trim().split("[,;|\\s]+");
        for (String nomeCarta : nomes) {
            if (!nomeCartaValido(nomeCarta)) {
                continue;
            }

            String nomeNormalizado = nomeCarta.trim().toLowerCase();
            if (Baralho.buscarPorNome(nomeNormalizado) != Baralho.CARTA_VAZIA) {
                cartas.add(nomeNormalizado);
            }
        }

        return cartas.toArray(new String[0]);
    }

    private String[] garantirHeroiDeckTeste(String[] deckTeste) {
        for (String nomeCarta : deckTeste) {
            if ("heroi".equals(getTipoCarta(nomeCarta))) {
                return deckTeste;
            }
        }

        String[] deckComHeroi = new String[deckTeste.length + 1];
        deckComHeroi[0] = Baralho.deck[0];
        System.arraycopy(deckTeste, 0, deckComHeroi, 1, deckTeste.length);
        return deckComHeroi;
    }

    private boolean deckPlayerTesteAtivo() {
        return nomeCartaValido(DECK_PLAYER_STRING);
    }

    private void configurarWaveHorda(List<String> unidadesBot, boolean animarEntrada) {
        if (animacao != null) {
            animacao.pararMovimentoBotParado(inimigos);
        }
        if (gameController != null) {
            gameController.limparEstadoLogicoHorda();
        }

        prepararFilaEntradaHorda(unidadesBot);
        prepararFilasEntradaHordaPorColuna();
        inimigosHordaComMorteRegistrada.clear();

        int totalSlots = MAX_SLOTS_HORDA;
        int ultimoIndiceEntrada = getUltimoIndiceEntradaHorda();
        if (animarEntrada) {
            entradaHordaEmAndamento = ultimoIndiceEntrada >= 0;
            reservasHordaLiberadas = !entradaHordaEmAndamento;
            if (entradaHordaEmAndamento && gameController != null) {
                gameController.bloquearEntradaHorda();
            }
        }

        for (int i = 0; i < totalSlots; i++) {
            boolean reserva = isPosicaoReservaHorda(i);
            configurarProximaCartaHorda(
                    i,
                    reserva,
                    animarEntrada && !reserva,
                    false,
                    i == ultimoIndiceEntrada ? this::iniciarMovimentoHorda : null
            );
        }

        aplicarSobreposicaoHorda();
        atualizarAcoesBotsHorda();
        if (animarEntrada && !entradaHordaEmAndamento && gameController != null) {
            gameController.liberarEntradaHorda();
            agendarPassagemAutomaticaTurno();
        }
        if (!animarEntrada && animacao != null) {
            animacao.iniciarMovimentoBotParado(inimigos);
        }
        atualizarUnidadesRestantesPartida();
        registrarWaveFlorestaCaos();
        trazerUiLojaPartidaParaFrente();
    }

    private void configurarHordaInicial() {
        EncontroNivel encontro = new EncontroNivel(modoTutorial ? 1 : GerenciadorNivelBot.getNivelSelecionado(this));
        List<String> cartasEncontro = new ArrayList<>(encontro.getCartas());
        if (modoTutorial) {
            // Três inimigos na mesa: dá para escolher um alvo e ver o dano em área pegar todos.
            cartasEncontro.set(0, SUBMINION_TUTORIAL);
            cartasEncontro.set(2, SUBMINION_TUTORIAL);
        }
        if (modoSobrevivencia) {
            cartasEncontro.set(EncontroNivel.POSICAO_PRINCIPAL,
                    com.games.herti.GameController.ModoSobrevivencia.getMinionAtual());
        }
        entradaHordaEmAndamento = true;
        reservasHordaLiberadas = true;
        int ultimo = EncontroNivel.SENTINELAS_ATIVAS || modoTutorial ? 2 : EncontroNivel.POSICAO_PRINCIPAL;
        entradaHordaAbertura = true;
        for (int i = 0; i < MAX_SLOTS_HORDA; i++) {
            configurarCartaHorda(cartasEncontro.get(i), i, false, true, false,
                    i == ultimo ? this::iniciarMovimentoHorda : null);
        }
        entradaHordaAbertura = false;
        if (modoTutorial) {
            for (CartaBase inimigo : inimigos) {
                if (!nomeCartaValido(inimigo.nome)) continue;
                // Só o do meio ataca: a defesa da carta do tutorial segura o golpe inteiro.
                AcoesBot.fixar(inimigo, inimigo == inimigos.get(EncontroNivel.POSICAO_PRINCIPAL)
                        ? com.games.herti.GameController.HabilidadeUnidade.ATAQUE
                        : com.games.herti.GameController.HabilidadeUnidade.SEM_ACAO);
            }
        }
        aplicarSobreposicaoHorda();
        atualizarUnidadesRestantesPartida();
    }

    private void registrarWaveFlorestaCaos() {
        if (!modoFlorestaCaos || gerenciadorHorda == null) {
            return;
        }

        int waveAtual = Math.max(1, gerenciadorHorda.getNumeroWaveAtual());
        int maiorWave = SharedPrefUtil.loadInt(this, SharedPrefUtil.PREF_FLORESTA_CAOS_MAX_WAVE, 0);
        if (waveAtual > maiorWave) {
            SharedPrefUtil.saveInt(this, SharedPrefUtil.PREF_FLORESTA_CAOS_MAX_WAVE, waveAtual);
        }
    }

    private boolean entradaChefeFinalSePossivel() {
        if (entradaHordaEmAndamento || escolhaMelhoriaAberta || chefesPendentesHorda.isEmpty()
                || temUnidadeComumPendenteHorda()) {
            return false;
        }

        CartaBase slotCentral = getInimigoPorPosicao(1);
        if (slotCentral == null) {
            return false;
        }

        String nomeChefe = chefesPendentesHorda.remove(0);
        entradaHordaEmAndamento = true;
        if (animacao != null) {
            animacao.pararMovimentoBotParado(inimigos);
        }
        if (gameController != null) {
            gameController.liberarAguardandoEscolhaSemAtualizarMao();
            gameController.bloquearEntradaHorda();
        }

        ConstraintLayout.LayoutParams paramsDestino = getParamsCartaTabuleiroNovoModo(1, false);
        prepararViewHordaParaConfiguracao(slotCentral, paramsDestino);
        GameControllerNovo.configurarCarta(this, slotCentral, nomeChefe);
        configurarLongClickCarta(slotCentral);
        configurarClickInimigoAtaque(slotCentral);
        prepararCartaAtivaHorda(slotCentral);
        atualizarAcoesBotsHorda();
        atualizarUnidadesRestantesPartida();
        campoAnimador.animarEntrada(
                slotCentral,
                false,
                campoAnimador.getOrdemEntradaBot(1) + 4,
                this::iniciarMovimentoHorda
        );
        return true;
    }

    private boolean temUnidadeComumPendenteHorda() {
        if (gerenciadorHorda != null && gerenciadorHorda.getQuantidadeUnidadesRestantesParaEntrar() > 0) {
            return true;
        }

        for (List<String> filaColuna : filasEntradaHordaPorColuna) {
            for (String nomeCarta : filaColuna) {
                if ("unidade".equals(getTipoCarta(GerenciadorHordaMasmorra.getNomeUnidade(nomeCarta)))) {
                    return true;
                }
            }
        }

        for (CartaBase inimigo : inimigos) {
            if (cartaHordaViva(inimigo) && "unidade".equals(inimigo.tipo)) {
                return true;
            }
        }
        return false;
    }

    private void exibirEscolhaMelhoria(List<String> proximaWave) {
        exibirEscolhaMelhoria(proximaWave, false);
    }

    private void exibirEscolhaMelhoria(List<String> proximaWave, boolean retomarHordaAtual) {
        escolhaMelhoriaRetomaHordaAtual = retomarHordaAtual;
        List<OpcaoMelhoria> opcoes = sortearOpcoesMelhoria();
        if (opcoes.isEmpty()) {
            finalizarEscolhaMelhoria(proximaWave);
            return;
        }

        escolhaMelhoriaAberta = true;
        removerEscolhaMelhoria();

        ConstraintLayout overlay = new ConstraintLayout(this);
        overlay.setClickable(true);
        overlay.setBackgroundColor(getColor(R.color.preto_transparente));
        overlay.setLayoutParams(new ConstraintLayout.LayoutParams(
                ConstraintLayout.LayoutParams.MATCH_PARENT,
                ConstraintLayout.LayoutParams.MATCH_PARENT
        ));

        LinearLayout conteudo = new LinearLayout(this);
        conteudo.setOrientation(LinearLayout.VERTICAL);
        conteudo.setGravity(Gravity.CENTER);
        conteudo.setId(View.generateViewId());

        ConstraintLayout.LayoutParams paramsConteudo = new ConstraintLayout.LayoutParams(
                ConstraintLayout.LayoutParams.MATCH_PARENT,
                ConstraintLayout.LayoutParams.WRAP_CONTENT
        );
        paramsConteudo.startToStart = ConstraintLayout.LayoutParams.PARENT_ID;
        paramsConteudo.endToEnd = ConstraintLayout.LayoutParams.PARENT_ID;
        paramsConteudo.topToTop = ConstraintLayout.LayoutParams.PARENT_ID;
        paramsConteudo.bottomToBottom = ConstraintLayout.LayoutParams.PARENT_ID;
        overlay.addView(conteudo, paramsConteudo);

        TextView titulo = new TextView(this);
        titulo.setText(Textos.t(Textos.PARTIDA_ESCOLHA_MELHORIA));
        titulo.setTextColor(getColor(R.color.white));
        TamanhoUI.aplicarTexto(titulo, 28);
        titulo.setGravity(Gravity.CENTER);
        titulo.setIncludeFontPadding(false);
        conteudo.addView(titulo, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
        ));

        LinearLayout linhaCartas = new LinearLayout(this);
        linhaCartas.setOrientation(LinearLayout.HORIZONTAL);
        linhaCartas.setGravity(Gravity.CENTER);
        LinearLayout.LayoutParams paramsLinha = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
        );
        paramsLinha.topMargin = getDp(24);
        conteudo.addView(linhaCartas, paramsLinha);

        for (OpcaoMelhoria opcao : opcoes) {
            View viewCarta = criarViewOpcaoMelhoria(opcao, proximaWave);
            LinearLayout.LayoutParams paramsCarta = new LinearLayout.LayoutParams(
                    viewCarta.getLayoutParams().width,
                    viewCarta.getLayoutParams().height
            );
            paramsCarta.leftMargin = getDp(14);
            paramsCarta.rightMargin = getDp(14);
            linhaCartas.addView(viewCarta, paramsCarta);
        }

        viewEscolhaMelhoria = overlay;
        viewPrincipal.addView(overlay);
        overlay.bringToFront();
        trazerIndicadoresPartidaParaFrente();
    }

    private List<OpcaoMelhoria> sortearOpcoesMelhoria() {
        List<OpcaoMelhoria> dropDefinido = getDropMelhoriaDefinido();
        if (dropDefinido.size() == 2) {
            return dropDefinido;
        }

        Set<String> opcoes = new LinkedHashSet<>();

        for (Baralho.CartaDados carta : Baralho.colecao) {
            if (carta != null && ("arma".equals(carta.tipo) || "armadura".equals(carta.tipo))) {
                opcoes.add(carta.nome);
            }
        }

        String nomeHeroi = heroiJogador != null && heroiJogador.nome != null
                ? heroiJogador.nome.trim().toLowerCase()
                : "";
        for (Baralho.CartaDados carta : Baralho.horda) {
            if (carta != null
                    && carta.nome != null
                    && !nomeHeroi.isEmpty()
                    && carta.nome.toLowerCase().startsWith(nomeHeroi + "_")
                    && "habilidade".equals(carta.tipo)) {
                opcoes.add(carta.nome);
            }
        }

        List<OpcaoMelhoria> lista = new ArrayList<>();
        for (String nomeCarta : opcoes) {
            lista.add(OpcaoMelhoria.carta(nomeCarta));
        }
        for (Baralho.TalentoDados talento : Baralho.talentos) {
            if (talento != null) {
                lista.add(OpcaoMelhoria.talento(talento));
            }
        }

        Collections.shuffle(lista, randomMelhoria);
        if (lista.size() > 2) {
            return new ArrayList<>(lista.subList(0, 2));
        }
        return lista;
    }

    private void exibirLojaPartida() {
        removerLojaPartida();

        ConstraintLayout overlay = criarOverlayPainelPartida(v -> removerLojaPartida());

        // Painel no mesmo estilo do Deck e das Configurações (PainelMenu).
        LinearLayout painel = PainelMenu.criar(this, Textos.t(Textos.PARTIDA_LOJA));
        LinearLayout conteudo = PainelMenu.conteudo(painel);

        LinearLayout listaItens = new LinearLayout(this);
        listaItens.setOrientation(LinearLayout.VERTICAL);
        for (Baralho.TalentoDados talento : Baralho.talentos) {
            if (talento == null) {
                continue;
            }
            LinearLayout.LayoutParams paramsItem = new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT
            );
            paramsItem.bottomMargin = getDp(8);
            listaItens.addView(criarViewTalentoLoja(talento), paramsItem);
        }
        ScrollView scroll = criarScrollLimitadoPartida(0.6f);
        scroll.addView(listaItens, new ScrollView.LayoutParams(
                ScrollView.LayoutParams.MATCH_PARENT,
                ScrollView.LayoutParams.WRAP_CONTENT
        ));
        conteudo.addView(scroll, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
        ));

        TextView fechar = PainelMenu.criarRodape(this, Textos.t(Textos.HOME_FECHAR));
        fechar.setOnClickListener(v -> removerLojaPartida());
        conteudo.addView(fechar, PainelMenu.paramsRodape(this));

        overlay.addView(painel, getParamsPainelPartida());

        viewLojaPartida = overlay;
        viewPrincipal.addView(overlay);
        overlay.bringToFront();
        trazerIndicadoresPartidaParaFrente();
    }

    /** Fundo escurecido que fecha ao tocar fora do painel. */
    private ConstraintLayout criarOverlayPainelPartida(View.OnClickListener aoTocarFora) {
        ConstraintLayout overlay = new ConstraintLayout(this);
        overlay.setClickable(true);
        overlay.setBackgroundColor(getColor(R.color.ui_background));
        overlay.setLayoutParams(new ConstraintLayout.LayoutParams(
                ConstraintLayout.LayoutParams.MATCH_PARENT,
                ConstraintLayout.LayoutParams.MATCH_PARENT
        ));
        overlay.setOnClickListener(aoTocarFora);
        return overlay;
    }

    /** Painel centralizado com margem lateral de 16dp. */
    private ConstraintLayout.LayoutParams getParamsPainelPartida() {
        ConstraintLayout.LayoutParams params = new ConstraintLayout.LayoutParams(
                0, ConstraintLayout.LayoutParams.WRAP_CONTENT);
        params.startToStart = ConstraintLayout.LayoutParams.PARENT_ID;
        params.endToEnd = ConstraintLayout.LayoutParams.PARENT_ID;
        params.topToTop = ConstraintLayout.LayoutParams.PARENT_ID;
        params.bottomToBottom = ConstraintLayout.LayoutParams.PARENT_ID;
        params.leftMargin = getDp(16);
        params.rightMargin = getDp(16);
        return params;
    }

    /** ScrollView que cresce com o conteúdo até uma fração da altura da tela. */
    private ScrollView criarScrollLimitadoPartida(float fracaoAltura) {
        int alturaMaxima = (int) (getResources().getDisplayMetrics().heightPixels * fracaoAltura);
        ScrollView scroll = new ScrollView(this) {
            @Override
            protected void onMeasure(int widthMeasureSpec, int heightMeasureSpec) {
                super.onMeasure(widthMeasureSpec,
                        View.MeasureSpec.makeMeasureSpec(alturaMaxima, View.MeasureSpec.AT_MOST));
            }
        };
        scroll.setVerticalScrollBarEnabled(false);
        scroll.setOverScrollMode(View.OVER_SCROLL_NEVER);
        return scroll;
    }

    /** Linha do talento: ícone em círculo, nome + descrição e o preço à direita. */
    private View criarViewTalentoLoja(Baralho.TalentoDados talento) {
        return criarViewItemTalento(talento, true);
    }

    /** Linha do talento (ícone, nome e descrição); {@code loja} acrescenta o preço e a compra. */
    private View criarViewItemTalento(Baralho.TalentoDados talento, boolean loja) {
        LinearLayout item = new LinearLayout(this);
        item.setOrientation(LinearLayout.HORIZONTAL);
        item.setGravity(Gravity.CENTER_VERTICAL);
        item.setBackgroundResource(R.drawable.bg_opcao_menu);
        item.setPadding(getDp(10), getDp(10), getDp(12), getDp(10));
        if (loja) {
            item.setClickable(true);
            item.setOnClickListener(v -> comprarTalentoLoja(talento));
        }
        boolean podeComprar = moedasPartida >= CUSTO_TALENTO_LOJA;

        int tamanhoIcone = getDp(52);
        FrameLayout circulo = new FrameLayout(this);
        circulo.setBackgroundResource(R.drawable.bg_circulo_menu);
        ImageView imagem = new ImageView(this);
        imagem.setScaleType(ImageView.ScaleType.FIT_CENTER);
        int resId = getResources().getIdentifier(talento.asset, "drawable", getPackageName());
        imagem.setImageResource(resId != 0 ? resId : R.drawable.talento1);
        int respiro = getDp(6);
        FrameLayout.LayoutParams paramsImagem = new FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT);
        paramsImagem.setMargins(respiro, respiro, respiro, respiro);
        circulo.addView(imagem, paramsImagem);
        item.addView(circulo, new LinearLayout.LayoutParams(tamanhoIcone, tamanhoIcone));

        LinearLayout textos = new LinearLayout(this);
        textos.setOrientation(LinearLayout.VERTICAL);
        LinearLayout.LayoutParams paramsTextos = new LinearLayout.LayoutParams(
                0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f);
        paramsTextos.leftMargin = getDp(12);
        paramsTextos.rightMargin = getDp(10);
        item.addView(textos, paramsTextos);

        TextView nome = criarTextoPainelPartida(talento.nome, 16, true);
        nome.setTextColor(getColor(R.color.ui_texto));
        textos.addView(nome);

        TextView descricao = criarTextoPainelPartida(talento.descricao, 13, false);
        descricao.setTextColor(getColor(R.color.ui_texto_apagado));
        descricao.setMaxLines(4);
        descricao.setEllipsize(TextUtils.TruncateAt.END);
        LinearLayout.LayoutParams paramsDescricao = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        paramsDescricao.topMargin = getDp(4);
        textos.addView(descricao, paramsDescricao);

        if (loja) {
            item.addView(criarViewPrecoLoja(CUSTO_TALENTO_LOJA, podeComprar));
        }
        return item;
    }

    private TextView criarTextoPainelPartida(String texto, int tamanhoSp, boolean negrito) {
        TextView textView = new TextView(this);
        textView.setText(texto);
        textView.setTypeface(FonteIdioma.getTypefaceComFallback(this,
                R.font.averiaseriflibre_regular, negrito ? Typeface.BOLD : Typeface.NORMAL));
        TamanhoUI.aplicarTexto(textView, tamanhoSp);
        textView.setIncludeFontPadding(false);
        return textView;
    }

    /** Selo de preço: moeda + valor, amarelo quando dá para comprar. */
    private LinearLayout criarViewPrecoLoja(int custo, boolean podeComprar) {
        LinearLayout valor = new LinearLayout(this);
        valor.setOrientation(LinearLayout.HORIZONTAL);
        valor.setGravity(Gravity.CENTER);
        valor.setBackgroundResource(R.drawable.bg_nav_chip);
        valor.setPadding(getDp(8), getDp(5), getDp(10), getDp(5));
        valor.setAlpha(podeComprar ? 1f : 0.55f);

        ImageView imgMoeda = new ImageView(this);
        imgMoeda.setImageResource(R.drawable.coin);
        valor.addView(imgMoeda, new LinearLayout.LayoutParams(getDp(18), getDp(18)));

        TextView txtValor = criarTextoPainelPartida(String.valueOf(custo), 15, true);
        txtValor.setTextColor(getColor(podeComprar ? R.color.ui_destaque : R.color.ui_texto_apagado));
        LinearLayout.LayoutParams paramsValor = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        paramsValor.leftMargin = getDp(5);
        valor.addView(txtValor, paramsValor);
        return valor;
    }

    private void comprarTalentoLoja(Baralho.TalentoDados talento) {
        if (talento == null) {
            return;
        }

        if (moedasPartida < CUSTO_TALENTO_LOJA) {
            Suporte.mensagem(this, Textos.t(Textos.PARTIDA_MOEDAS_INSUFICIENTES));
            return;
        }

        exibirEscolhaCartaParaTalentoLoja(talento, CUSTO_TALENTO_LOJA);
    }

    private void exibirEscolhaCartaParaTalentoLoja(Baralho.TalentoDados talento, int custo) {
        List<GameControllerNovo.CopiaCartaTalento> cartasElegiveis = getCartasElegiveisTalento();
        if (cartasElegiveis.isEmpty()) {
            Suporte.mensagem(this, Textos.t(Textos.PARTIDA_NENHUMA_CARTA));
            return;
        }

        removerLojaPartida();

        ConstraintLayout overlay = criarOverlayPainelPartida(v -> cancelarAplicacaoTalentoLoja());
        LinearLayout painel = PainelMenu.criar(this, Textos.t(Textos.PARTIDA_ESCOLHA_CARTA));
        LinearLayout conteudo = PainelMenu.conteudo(painel);

        TextView subtitulo = criarTextoPainelPartida(talento.nome, 15, true);
        subtitulo.setTextColor(getColor(R.color.ui_destaque));
        subtitulo.setGravity(Gravity.CENTER);
        conteudo.addView(subtitulo, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
        ));

        ScrollView scroll = criarScrollLimitadoPartida(0.6f);
        scroll.setClipToPadding(false);
        scroll.setClipChildren(false);
        LinearLayout.LayoutParams paramsScroll = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
        );
        paramsScroll.topMargin = getDp(12);
        conteudo.addView(scroll, paramsScroll);

        LinearLayout listaCartas = new LinearLayout(this);
        listaCartas.setOrientation(LinearLayout.VERTICAL);
        listaCartas.setGravity(Gravity.CENTER);
        listaCartas.setClipToPadding(false);
        listaCartas.setClipChildren(false);
        scroll.addView(listaCartas, new ScrollView.LayoutParams(
                ScrollView.LayoutParams.MATCH_PARENT,
                ScrollView.LayoutParams.WRAP_CONTENT
        ));

        LinearLayout linhaAtual = null;
        for (int i = 0; i < cartasElegiveis.size(); i++) {
            if (i % 3 == 0) {
                linhaAtual = criarLinhaCartasTalento();
                listaCartas.addView(linhaAtual);
            }

            GameControllerNovo.CopiaCartaTalento copiaCarta = cartasElegiveis.get(i);
            CartaBase cartaOpcao = criarCartaOpcaoMelhoria(copiaCarta.nome);
            cartaOpcao.idCopiaDeck = copiaCarta.id;
            if (gameController != null) {
                gameController.aplicarTalentoVisual(cartaOpcao);
            }
            View viewCarta = cartaOpcao.view(CartaBase.VIEW_CARTA);
            LinearLayout.LayoutParams paramsCarta = new LinearLayout.LayoutParams(
                    viewCarta.getLayoutParams().width,
                    viewCarta.getLayoutParams().height
            );
            paramsCarta.leftMargin = getDp(4);
            paramsCarta.rightMargin = getDp(4);
            paramsCarta.bottomMargin = getDp(10);
            linhaAtual.addView(viewCarta, paramsCarta);
            viewCarta.setOnClickListener(v -> selecionarCartaParaTalentoLoja(copiaCarta.id, talento, custo));
            cartaOpcao.imgView.setOnClickListener(v -> selecionarCartaParaTalentoLoja(copiaCarta.id, talento, custo));
            configurarLongClickCarta(cartaOpcao);
        }

        TextView cancelar = PainelMenu.criarRodape(this, Textos.t(Textos.LOJA_CANCELAR));
        cancelar.setOnClickListener(v -> cancelarAplicacaoTalentoLoja());
        conteudo.addView(cancelar, PainelMenu.paramsRodape(this));
        overlay.addView(painel, getParamsPainelPartida());

        viewLojaPartida = overlay;
        viewPrincipal.addView(overlay);
        overlay.bringToFront();
        trazerIndicadoresPartidaParaFrente();
    }

    private void cancelarAplicacaoTalentoLoja() {
        removerLojaPartida();
        trazerUiLojaPartidaParaFrente();
    }

    private void selecionarCartaParaTalentoLoja(String idCopiaDeck, Baralho.TalentoDados talento, int custo) {
        if (moedasPartida < custo) {
            Suporte.mensagem(this, Textos.t(Textos.PARTIDA_MOEDAS_INSUFICIENTES));
            return;
        }

        if (gameController != null) {
            gameController.aplicarTalentoNaCarta(idCopiaDeck, talento);
        }
        gastarMoedasPartida(custo);
        removerLojaPartida();
        trazerUiLojaPartidaParaFrente();
        agendarPassagemAutomaticaTurno();
    }

    private void gastarMoedasPartida(int custo) {
        Sons.tocar(Sons.MOEDA);
        moedasPartida = Math.max(0, moedasPartida - Math.max(0, custo));
        atualizarMoedasPartida();
    }

    private void removerLojaPartida() {
        if (viewLojaPartida == null) {
            return;
        }

        ViewGroup parent = (ViewGroup) viewLojaPartida.getParent();
        if (parent != null) {
            parent.removeView(viewLojaPartida);
        }
        viewLojaPartida = null;
        agendarPassagemAutomaticaTurno();
    }

    private List<OpcaoMelhoria> getDropMelhoriaDefinido() {
        List<OpcaoMelhoria> opcoes = new ArrayList<>();
        if (DROP_MELHORIA == null || DROP_MELHORIA.length == 0) {
            return opcoes;
        }

        for (String valor : DROP_MELHORIA) {
            OpcaoMelhoria opcao = criarOpcaoMelhoriaPorNome(valor);
            if (opcao != null) {
                opcoes.add(opcao);
            }

            if (opcoes.size() == 2) {
                return opcoes;
            }
        }

        opcoes.clear();
        return opcoes;
    }

    private OpcaoMelhoria criarOpcaoMelhoriaPorNome(String valor) {
        if (valor == null || valor.trim().isEmpty()) {
            return null;
        }

        String valorNormalizado = valor.trim().toLowerCase();
        Baralho.CartaDados carta = Baralho.buscarPorNome(valorNormalizado);
        if (carta != Baralho.CARTA_VAZIA) {
            return OpcaoMelhoria.carta(carta.nome);
        }

        for (Baralho.TalentoDados talento : Baralho.talentos) {
            if (talento == null) {
                continue;
            }

            boolean mesmoAsset = talento.asset != null
                    && talento.asset.trim().equalsIgnoreCase(valorNormalizado);
            boolean mesmoNome = talento.nome != null
                    && talento.nome.trim().equalsIgnoreCase(valor.trim());
            if (mesmoAsset || mesmoNome) {
                return OpcaoMelhoria.talento(talento);
            }
        }

        return null;
    }

    private View criarViewOpcaoMelhoria(OpcaoMelhoria opcao, List<String> proximaWave) {
        if (opcao.tipo == TipoOpcaoMelhoria.TALENTO) {
            View viewTalento = criarViewOpcaoTalento(opcao.talento);
            viewTalento.setOnClickListener(v -> exibirEscolhaCartaParaTalento(opcao.talento, proximaWave));
            return viewTalento;
        }

        CartaBase cartaOpcao = criarCartaOpcaoMelhoria(opcao.nomeCarta);
        View viewCarta = cartaOpcao.view(CartaBase.VIEW_CARTA);
        viewCarta.setOnClickListener(v -> selecionarCartaMelhoria(opcao.nomeCarta, proximaWave));
        cartaOpcao.imgView.setOnClickListener(v -> selecionarCartaMelhoria(opcao.nomeCarta, proximaWave));
        configurarLongClickCarta(cartaOpcao);
        return viewCarta;
    }

    private CartaBase criarCartaOpcaoMelhoria(String nomeCarta) {
        ConstraintLayout.LayoutParams paramsCampo = TamanhoUI.getParamsBaralho(4, false, true);
        LinearLayout.LayoutParams paramsCarta = new LinearLayout.LayoutParams(paramsCampo.width, paramsCampo.height);
        return criarCartaOpcaoMelhoria(nomeCarta, paramsCarta);
    }

    private CartaBase criarCartaOpcaoMelhoria(String nomeCarta, ViewGroup.LayoutParams tamanhoCarta) {
        CartaBase carta = Suporte.criarCarta(
                nomeCarta,
                this,
                new LinearLayout.LayoutParams(tamanhoCarta.width, tamanhoCarta.height),
                new LinearLayout.LayoutParams(tamanhoCarta.width, tamanhoCarta.height),
                Suporte.ModoCarta.SALA_BOT
        );

        View viewCarta = carta.view(CartaBase.VIEW_CARTA);
        viewCarta.setScaleX(1f);
        viewCarta.setScaleY(1f);
        viewCarta.setRotation(0f);
        viewCarta.setTranslationZ(getDp(18));
        return carta;
    }

    private View criarViewOpcaoTalento(Baralho.TalentoDados talento) {
        ConstraintLayout.LayoutParams paramsCampo = TamanhoUI.getParamsBaralho(4, false, true);
        return criarViewOpcaoTalento(talento, new LinearLayout.LayoutParams(paramsCampo.width, paramsCampo.height));
    }

    private View criarViewOpcaoTalento(Baralho.TalentoDados talento, ViewGroup.LayoutParams tamanhoView) {
        ConstraintLayout viewTalento = new ConstraintLayout(this);
        viewTalento.setLayoutParams(new LinearLayout.LayoutParams(tamanhoView.width, tamanhoView.height));
        viewTalento.setBackgroundColor(getColor(R.color.black));
        viewTalento.setClickable(true);
        viewTalento.setTranslationZ(getDp(18));

        ImageView borda = new ImageView(this);
        borda.setImageResource(R.drawable.borda_padrao);
        borda.setScaleType(ImageView.ScaleType.FIT_XY);
        borda.setLayoutParams(new ConstraintLayout.LayoutParams(
                ConstraintLayout.LayoutParams.MATCH_PARENT,
                ConstraintLayout.LayoutParams.MATCH_PARENT
        ));
        viewTalento.addView(borda);

        ImageView imagem = new ImageView(this);
        imagem.setId(View.generateViewId());
        imagem.setScaleType(ImageView.ScaleType.FIT_CENTER);
        int resId = getResources().getIdentifier(talento.asset, "drawable", getPackageName());
        imagem.setImageResource(resId != 0 ? resId : R.drawable.talento1);
        ConstraintLayout.LayoutParams paramsImagem = new ConstraintLayout.LayoutParams(
                (tamanhoView.width * 45) / 100,
                (tamanhoView.height * 34) / 100
        );
        paramsImagem.startToStart = ConstraintLayout.LayoutParams.PARENT_ID;
        paramsImagem.endToEnd = ConstraintLayout.LayoutParams.PARENT_ID;
        paramsImagem.topToTop = ConstraintLayout.LayoutParams.PARENT_ID;
        paramsImagem.topMargin = getDp(12);
        viewTalento.addView(imagem, paramsImagem);

        TextView titulo = criarTextoTituloTalento(talento.nome, 15, Gravity.CENTER);
        titulo.setId(View.generateViewId());
        ConstraintLayout.LayoutParams paramsTitulo = new ConstraintLayout.LayoutParams(
                ConstraintLayout.LayoutParams.MATCH_PARENT,
                ConstraintLayout.LayoutParams.WRAP_CONTENT
        );
        paramsTitulo.startToStart = ConstraintLayout.LayoutParams.PARENT_ID;
        paramsTitulo.endToEnd = ConstraintLayout.LayoutParams.PARENT_ID;
        paramsTitulo.topToBottom = imagem.getId();
        paramsTitulo.leftMargin = getDp(10);
        paramsTitulo.rightMargin = getDp(10);
        paramsTitulo.topMargin = getDp(8);
        viewTalento.addView(titulo, paramsTitulo);

        TextView descricao = criarTextoDescricaoTalento(talento.descricao, 10, Gravity.CENTER);
        descricao.setMaxLines(4);
        ConstraintLayout.LayoutParams paramsDescricao = new ConstraintLayout.LayoutParams(
                ConstraintLayout.LayoutParams.MATCH_PARENT,
                ConstraintLayout.LayoutParams.WRAP_CONTENT
        );
        paramsDescricao.startToStart = ConstraintLayout.LayoutParams.PARENT_ID;
        paramsDescricao.endToEnd = ConstraintLayout.LayoutParams.PARENT_ID;
        paramsDescricao.topToBottom = titulo.getId();
        paramsDescricao.leftMargin = getDp(10);
        paramsDescricao.rightMargin = getDp(10);
        paramsDescricao.topMargin = getDp(6);
        viewTalento.addView(descricao, paramsDescricao);

        return viewTalento;
    }

    private TextView criarTextoTalento(String texto, int tamanhoSp, int gravity) {
        TextView textView = new TextView(this);
        textView.setText(texto);
        textView.setTextColor(getColor(R.color.white));
        TamanhoUI.aplicarTexto(textView, tamanhoSp);
        textView.setGravity(gravity);
        textView.setIncludeFontPadding(false);
        return textView;
    }

    private TextView criarTextoTituloTalento(String texto, int tamanhoSp, int gravity) {
        TextView textView = criarTextoTalento(texto, tamanhoSp, gravity);
        textView.setTypeface(FonteIdioma.getTypefaceComFallback(
                this,
                R.font.berkshireswash_regular,
                Typeface.NORMAL
        ));
        return textView;
    }

    private TextView criarTextoDescricaoTalento(String texto, int tamanhoSp, int gravity) {
        TextView textView = criarTextoTalento(texto, tamanhoSp, gravity);
        textView.setTypeface(FonteIdioma.getTypefaceComFallback(
                this,
                R.font.averiaseriflibre_regular,
                Typeface.NORMAL
        ));
        return textView;
    }

    private void exibirEscolhaCartaParaTalento(Baralho.TalentoDados talento, List<String> proximaWave) {
        if (!escolhaMelhoriaAberta) {
            return;
        }

        List<GameControllerNovo.CopiaCartaTalento> cartasElegiveis = getCartasElegiveisTalento();
        if (cartasElegiveis.isEmpty()) {
            finalizarEscolhaMelhoria(proximaWave);
            return;
        }

        removerEscolhaMelhoria();

        ConstraintLayout overlay = new ConstraintLayout(this);
        overlay.setClickable(true);
        overlay.setBackgroundColor(getColor(R.color.preto_transparente));
        overlay.setLayoutParams(new ConstraintLayout.LayoutParams(
                ConstraintLayout.LayoutParams.MATCH_PARENT,
                ConstraintLayout.LayoutParams.MATCH_PARENT
        ));

        LinearLayout conteudo = new LinearLayout(this);
        conteudo.setOrientation(LinearLayout.VERTICAL);
        conteudo.setGravity(Gravity.CENTER);
        conteudo.setId(View.generateViewId());

        ConstraintLayout.LayoutParams paramsConteudo = new ConstraintLayout.LayoutParams(
                ConstraintLayout.LayoutParams.MATCH_PARENT,
                ConstraintLayout.LayoutParams.WRAP_CONTENT
        );
        paramsConteudo.startToStart = ConstraintLayout.LayoutParams.PARENT_ID;
        paramsConteudo.endToEnd = ConstraintLayout.LayoutParams.PARENT_ID;
        paramsConteudo.topToTop = ConstraintLayout.LayoutParams.PARENT_ID;
        paramsConteudo.bottomToBottom = ConstraintLayout.LayoutParams.PARENT_ID;
        overlay.addView(conteudo, paramsConteudo);

        TextView titulo = new TextView(this);
        titulo.setText(Textos.t(Textos.PARTIDA_ESCOLHA_CARTA));
        titulo.setTextColor(getColor(R.color.white));
        TamanhoUI.aplicarTexto(titulo, 28);
        titulo.setGravity(Gravity.CENTER);
        titulo.setIncludeFontPadding(false);
        conteudo.addView(titulo, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
        ));

        TextView subtitulo = criarTextoTalento(talento.nome, 16, Gravity.CENTER);
        LinearLayout.LayoutParams paramsSubtitulo = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
        );
        paramsSubtitulo.topMargin = getDp(8);
        conteudo.addView(subtitulo, paramsSubtitulo);

        ScrollView scroll = new ScrollView(this);
        scroll.setVerticalScrollBarEnabled(false);
        scroll.setClipToPadding(false);
        scroll.setClipChildren(false);
        LinearLayout.LayoutParams paramsScroll = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                (int) (TamanhoUI.height * 0.62f)
        );
        paramsScroll.topMargin = getDp(20);
        conteudo.addView(scroll, paramsScroll);

        LinearLayout listaCartas = new LinearLayout(this);
        listaCartas.setOrientation(LinearLayout.VERTICAL);
        listaCartas.setGravity(Gravity.CENTER);
        listaCartas.setClipToPadding(false);
        listaCartas.setClipChildren(false);
        listaCartas.setPadding(0, getDp(10), 0, getDp(10));
        scroll.addView(listaCartas, new ScrollView.LayoutParams(
                ScrollView.LayoutParams.MATCH_PARENT,
                ScrollView.LayoutParams.WRAP_CONTENT
        ));

        LinearLayout linhaAtual = null;
        for (int i = 0; i < cartasElegiveis.size(); i++) {
            if (i % 3 == 0) {
                linhaAtual = criarLinhaCartasTalento();
                listaCartas.addView(linhaAtual);
            }

            GameControllerNovo.CopiaCartaTalento copiaCarta = cartasElegiveis.get(i);
            CartaBase cartaOpcao = criarCartaOpcaoMelhoria(copiaCarta.nome);
            cartaOpcao.idCopiaDeck = copiaCarta.id;
            if (gameController != null) {
                gameController.aplicarTalentoVisual(cartaOpcao);
            }
            View viewCarta = cartaOpcao.view(CartaBase.VIEW_CARTA);
            LinearLayout.LayoutParams paramsCarta = new LinearLayout.LayoutParams(
                    viewCarta.getLayoutParams().width,
                    viewCarta.getLayoutParams().height
            );
            paramsCarta.leftMargin = getDp(8);
            paramsCarta.rightMargin = getDp(8);
            paramsCarta.bottomMargin = getDp(12);
            linhaAtual.addView(viewCarta, paramsCarta);
            viewCarta.setOnClickListener(v -> selecionarCartaParaTalento(copiaCarta.id, talento, proximaWave));
            cartaOpcao.imgView.setOnClickListener(v -> selecionarCartaParaTalento(copiaCarta.id, talento, proximaWave));
            configurarLongClickCarta(cartaOpcao);
        }

        viewEscolhaMelhoria = overlay;
        viewPrincipal.addView(overlay);
        overlay.bringToFront();
        trazerIndicadoresPartidaParaFrente();
    }

    private LinearLayout criarLinhaCartasTalento() {
        LinearLayout linha = new LinearLayout(this);
        linha.setOrientation(LinearLayout.HORIZONTAL);
        linha.setGravity(Gravity.CENTER);
        linha.setLayoutParams(new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
        ));
        return linha;
    }

    private List<GameControllerNovo.CopiaCartaTalento> getCartasElegiveisTalento() {
        List<GameControllerNovo.CopiaCartaTalento> cartas = gameController != null
                ? gameController.getCopiasCartasDeckJogador()
                : new ArrayList<>();
        List<GameControllerNovo.CopiaCartaTalento> elegiveis = new ArrayList<>();

        for (GameControllerNovo.CopiaCartaTalento copia : cartas) {
            if (copia != null && nomeCartaValido(copia.nome) && !"heroi".equals(getTipoCarta(copia.nome))) {
                elegiveis.add(copia);
            }
        }

        return elegiveis;
    }

    private void selecionarCartaMelhoria(String nomeCarta, List<String> proximaWave) {
        if (!escolhaMelhoriaAberta) {
            return;
        }

        CartaBase cartaComprada = null;
        if (gameController != null) {
            cartaComprada = gameController.adicionarCartaEscolhidaNaMao(nomeCarta);
        }

        finalizarEscolhaMelhoria(
                proximaWave,
                cartaComprada != null ? Collections.singletonList(cartaComprada) : Collections.emptyList()
        );
    }

    private void selecionarCartaParaTalento(String idCopiaDeck, Baralho.TalentoDados talento, List<String> proximaWave) {
        if (!escolhaMelhoriaAberta) {
            return;
        }

        if (gameController != null) {
            gameController.aplicarTalentoNaCarta(idCopiaDeck, talento);
        }

        finalizarEscolhaMelhoria(proximaWave);
    }

    private void finalizarEscolhaMelhoria(List<String> proximaWave) {
        finalizarEscolhaMelhoria(proximaWave, Collections.emptyList());
    }

    private void finalizarEscolhaMelhoria(List<String> proximaWave, List<CartaBase> cartasCompradas) {
        boolean retomarHordaAtual = escolhaMelhoriaRetomaHordaAtual;
        boolean encerrarPartida = encerrarPartidaAposEscolhaMelhoria;
        escolhaMelhoriaAberta = false;
        escolhaMelhoriaRetomaHordaAtual = false;
        encerrarPartidaAposEscolhaMelhoria = false;
        removerEscolhaMelhoria();
        if (encerrarPartida) {
            if (gameController != null) {
                gameController.finalizarPartidaAposEscolhaMelhoria(cartasCompradas);
            }
            return;
        }
        if (retomarHordaAtual) {
            retomarHordaAposEscolhaMelhoria();
        } else {
            iniciarProximaWave(proximaWave);
        }
        if (gameController != null) {
            gameController.resolverDepoisEscolhaMelhoria(cartasCompradas);
        }
    }

    private void iniciarProximaWave(List<String> proximaWave) {
        configurarWaveHorda(proximaWave, true);
    }

    private void retomarHordaAposEscolhaMelhoria() {
        if (chefeFinalAguardandoDrop) {
            chefeFinalAguardandoDrop = false;
            entradaHordaEmAndamento = false;
            if (entradaChefeFinalSePossivel()) {
                return;
            }
        }
        iniciarMovimentoHorda();
    }

    private void removerEscolhaMelhoria() {
        if (viewEscolhaMelhoria == null) {
            return;
        }

        ViewGroup parent = (ViewGroup) viewEscolhaMelhoria.getParent();
        if (parent != null) {
            parent.removeView(viewEscolhaMelhoria);
        }
        viewEscolhaMelhoria = null;
    }

    private int getUltimoIndiceEntradaHorda() {
        int ultimoIndice = -1;
        int maiorOrdem = -1;
        int total = Math.min(TAMANHO_FILEIRA_HORDA, filaEntradaHorda.size());

        for (int i = 0; i < total; i++) {
            if (!nomeCartaValido(GerenciadorHordaMasmorra.getNomeUnidade(filaEntradaHorda.get(i)))) {
                continue;
            }

            int ordem = campoAnimador.getOrdemEntradaBot(i) + 4;
            if (ordem > maiorOrdem) {
                maiorOrdem = ordem;
                ultimoIndice = i;
            }
        }

        return ultimoIndice;
    }

    private void configurarProximaCartaHorda(int posicao, boolean reserva,
                                             boolean animarEntradaAtiva,
                                             boolean animarEntradaReserva,
                                             Runnable onComplete) {
        configurarCartaHorda(getProximaUnidadeHorda(), posicao, reserva,
                animarEntradaAtiva, animarEntradaReserva, onComplete);
    }

    private void configurarCartaHorda(String unidade, int posicao, boolean reserva,
                                     boolean animarEntradaAtiva, boolean animarEntradaReserva,
                                     Runnable onComplete) {
        CartaBase inimigo = getInimigoPorPosicao(posicao);
        if (inimigo == null) {
            if (onComplete != null) {
                onComplete.run();
            }
            return;
        }

        String nomeUnidade = GerenciadorHordaMasmorra.getNomeUnidade(unidade);
        if (!nomeCartaValido(nomeUnidade)
                || (!EncontroNivel.SENTINELAS_ATIVAS && "sentinela".equals(getTipoCarta(nomeUnidade)))) {
            GameControllerNovo.limparCarta(inimigo);
            if (onComplete != null) {
                onComplete.run();
            }
            return;
        }

        ConstraintLayout.LayoutParams paramsDestino = getParamsCartaTabuleiroNovoModo(posicao, false);
        prepararViewHordaParaConfiguracao(inimigo, paramsDestino);
        GameControllerNovo.configurarCarta(this, inimigo, nomeUnidade);
        if (!modoFlorestaCaos) {
            // Cada fase tem um único nível, então não há bônus por nível dentro da fase.
            int dificuldade = 0;
            inimigo.vida += dificuldade * 4 * Baralho.ESCALA;
            inimigo.dano += dificuldade * Baralho.ESCALA;
            Tipo.getTxt(inimigo.tipo, inimigo.recarga, inimigo.vida,
                    inimigo.txt(CartaBase.TXT_COOLDOWN), inimigo.txt(CartaBase.TXT_PODER),
                    inimigo.view(CartaBase.VIEW_COOLDOWN));
        }
        configurarLongClickCarta(inimigo);
        configurarClickInimigoAtaque(inimigo);

        if (reserva) {
            prepararCartaReservaHorda(inimigo);
            if (animarEntradaReserva) {
                campoAnimador.animarEntrada(
                        inimigo,
                        false,
                        getOrdemEntradaReserva(posicao),
                        ESCALA_RESERVA_HORDA,
                        ALPHA_RESERVA_HORDA,
                        onComplete
                );
            } else if (onComplete != null) {
                onComplete.run();
            }
            return;
        }

        prepararCartaAtivaHorda(inimigo);
        if (animarEntradaAtiva) {
            campoAnimador.animarEntrada(
                    inimigo,
                    false,
                    campoAnimador.getOrdemEntradaBot(posicao) + (entradaHordaAbertura ? 0 : 4),
                    onComplete
            );
        } else if (onComplete != null) {
            onComplete.run();
        }
    }

    private void prepararViewHordaParaConfiguracao(CartaBase carta, ConstraintLayout.LayoutParams paramsDestino) {
        if (carta == null || paramsDestino == null) {
            return;
        }

        View viewCarta = carta.view(CartaBase.VIEW_CARTA);
        if (viewCarta == null) {
            return;
        }

        viewCarta.animate().cancel();
        viewCarta.clearAnimation();
        viewCarta.setVisibility(View.INVISIBLE);
        viewCarta.setAlpha(0f);
        viewCarta.setLayoutParams(paramsDestino);
        viewCarta.setX(paramsDestino.leftMargin);
        viewCarta.setY(paramsDestino.topMargin);
        viewCarta.setTranslationX(0f);
        viewCarta.setTranslationY(0f);
        viewCarta.setTranslationZ(0f);
    }

    private String getProximaUnidadeHorda() {
        while (indiceEntradaHorda < filaEntradaHorda.size()) {
            String unidade = filaEntradaHorda.get(indiceEntradaHorda);
            indiceEntradaHorda += 1;
            if (nomeCartaValido(GerenciadorHordaMasmorra.getNomeUnidade(unidade))) {
                return unidade;
            }
        }

        return "";
    }

    private void prepararFilasEntradaHordaPorColuna() {
        filasEntradaHordaPorColuna.clear();
        for (int coluna = 0; coluna < TAMANHO_FILEIRA_HORDA; coluna++) {
            filasEntradaHordaPorColuna.add(new ArrayList<>());
        }
    }

    private void prepararCartaReservaHorda(CartaBase carta) {
        carta.aguardandoEntradaHorda = true;
        View viewCarta = carta.view(CartaBase.VIEW_CARTA);
        viewCarta.setAlpha(ALPHA_RESERVA_HORDA);
        viewCarta.setScaleX(ESCALA_RESERVA_HORDA);
        viewCarta.setScaleY(ESCALA_RESERVA_HORDA);
        viewCarta.setVisibility(reservasHordaLiberadas ? View.VISIBLE : View.INVISIBLE);
        Suporte.ocultarAcaoBot(carta);
    }

    private void prepararCartaAtivaHorda(CartaBase carta) {
        carta.aguardandoEntradaHorda = false;
        View viewCarta = carta.view(CartaBase.VIEW_CARTA);
        viewCarta.setAlpha(1f);
        viewCarta.setScaleX(1f);
        viewCarta.setScaleY(1f);
        viewCarta.setVisibility(View.VISIBLE);
    }

    private void atualizarAcoesBotsHorda() {
        if (gameController != null) {
            gameController.atualizarAcoesBots();
        }
    }

    private void prepararFilaEntradaHorda(List<String> unidades) {
        filaEntradaHorda.clear();
        if (unidades != null) {
            filaEntradaHorda.addAll(unidades);
        }
        indiceEntradaHorda = 0;
    }

    private CartaBase criarSlotHorda(int posicao) {
        return criarSlotHorda(posicao, false);
    }

    private CartaBase criarSlotHorda(int posicao, boolean oculto) {
        CartaBase inimigo = criarCartaTabuleiro(posicao, false, oculto);
        configurarLongClickCarta(inimigo);
        return inimigo;
    }

    private boolean cartaHordaViva(CartaBase carta) {
        return carta != null
                && nomeCartaValido(carta.nome)
                && !carta.cemiterio
                && carta.vida > 0;
    }

    private boolean isPosicaoReservaHorda(int posicao) {
        return posicao >= TAMANHO_FILEIRA_HORDA;
    }

    private int getOrdemEntradaReserva(int posicao) {
        return Math.max(0, posicao - TAMANHO_FILEIRA_HORDA);
    }

    // ===================== Modo Sobrevivência =====================

    /**
     * Chamado pelo controlador quando o minion (e os subminions) caem. Com nível seguinte:
     * mostra o drop de cartas, sobe o nível e traz o próximo minion; devolve true para a
     * partida continuar. No último nível devolve false e a partida termina em vitória.
     */
    private boolean aoMinionSobrevivenciaDerrotado() {
        if (transicaoNivelSobrevivencia) {
            return true;
        }
        if (!com.games.herti.GameController.ModoSobrevivencia.temProximoNivel()) {
            return false;
        }
        transicaoNivelSobrevivencia = true;
        if (gameController != null) {
            gameController.bloquearEntradaHorda();
        }
        // Espera a carta do minion terminar de sumir antes do drop.
        new Handler(Looper.getMainLooper()).postDelayed(() -> {
            if (isFinishing()) return;
            Runnable avancarNivel = () -> {
                com.games.herti.GameController.ModoSobrevivencia.avancarNivel();
                com.games.herti.GameController.ModoSobrevivencia.registrarNivelAlcancado(this);
                mostrarBannerNivelSobrevivencia(this::entrarProximoMinionSobrevivencia);
            };
            if (!dropTalentoSobrevivencia(avancarNivel)) {
                avancarNivel.run();
            }
        }, 650L);
        return true;
    }

    // ===================== Talento da sobrevivência =====================

    /**
     * O minion derrotado deixa 1 talento aleatório e o jogador escolhe em qual carta equipá-lo
     * (só cartas sem talento). Devolve false se não houver drop (nenhuma carta livre).
     */
    private boolean dropTalentoSobrevivencia(Runnable aoConcluir) {
        if (gameController == null || viewPrincipal == null) {
            return false;
        }
        List<GameControllerNovo.CopiaCartaTalento> livres = getCartasLivresTalento();
        Baralho.TalentoDados talento = com.games.herti.GameController.ModoSobrevivencia.sortearTalento();
        if (livres.isEmpty() || talento == null) {
            return false;
        }
        exibirEscolhaCartaTalento(Textos.t(Textos.SOBREVIVENCIA_TALENTO_TITULO), talento, livres, aoConcluir);
        return true;
    }

    /** Cópias do deck sem talento (nem da partida nem equipado na aba do deck). */
    private List<GameControllerNovo.CopiaCartaTalento> getCartasLivresTalento() {
        List<GameControllerNovo.CopiaCartaTalento> livres = new ArrayList<>();
        if (gameController == null) {
            return livres;
        }
        for (GameControllerNovo.CopiaCartaTalento copia : getCartasElegiveisTalento()) {
            if (!gameController.copiaTemTalentoPartida(copia.id) && !GameControllerNovo.temTalentoEquipado(copia.nome)) {
                livres.add(copia);
            }
        }
        return livres;
    }

    // ===================== Drop de talentos da campanha =====================

    /**
     * Antes do primeiro turno da campanha: 3 rodadas, cada uma com 3 talentos sorteados. O jogador
     * escolhe 1 e equipa numa carta livre (vale até o fim da partida). Sem cartas livres, encerra.
     */
    private void iniciarDropTalentosCampanha(Runnable aoConcluir) {
        exibirRodadaDropTalentoCampanha(1, aoConcluir);
    }

    private void exibirRodadaDropTalentoCampanha(int rodada, Runnable aoConcluir) {
        if (isFinishing()) {
            return;
        }
        List<GameControllerNovo.CopiaCartaTalento> livres = getCartasLivresTalento();
        // Um talento por vez (pode repetir entre as rodadas): o jogador só escolhe a carta.
        Baralho.TalentoDados talento = com.games.herti.GameController.ModoSobrevivencia.sortearTalento();
        if (rodada > RODADAS_DROP_TALENTO_CAMPANHA || viewPrincipal == null || livres.isEmpty() || talento == null) {
            trazerUiLojaPartidaParaFrente();
            aoConcluir.run();
            return;
        }
        String titulo = Textos.t(Textos.CAMPANHA_TALENTO_TITULO, rodada, RODADAS_DROP_TALENTO_CAMPANHA);
        exibirEscolhaCartaTalento(titulo, talento, livres,
                () -> exibirRodadaDropTalentoCampanha(rodada + 1, aoConcluir));
    }

    /**
     * Painel do jogo (mesmo da loja): talento no topo e as cartas embaixo. Só aparecem as cartas
     * livres: as que já têm talento ficam ocultas.
     */
    private void exibirEscolhaCartaTalento(String titulo, Baralho.TalentoDados talento,
                                           List<GameControllerNovo.CopiaCartaTalento> livres,
                                           Runnable aoConcluir) {
        // Desistiu antes de o painel aparecer: ele não pode abrir junto com o resultado.
        if (gameController == null || gameController.isPartidaEncerrada()) return;
        ConstraintLayout overlay = criarOverlayPainelPartida(v -> { });
        LinearLayout painel = PainelMenu.criar(this, titulo);
        LinearLayout conteudo = PainelMenu.conteudo(painel);

        conteudo.addView(criarViewItemTalento(talento, false), new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT));

        TextView subtitulo = criarTextoPainelPartida(Textos.t(Textos.SOBREVIVENCIA_TALENTO_SUB), 14, false);
        subtitulo.setTextColor(getColor(R.color.ui_texto_apagado));
        subtitulo.setGravity(Gravity.CENTER);
        LinearLayout.LayoutParams paramsSub = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        paramsSub.topMargin = getDp(12);
        conteudo.addView(subtitulo, paramsSub);

        // Grade padrão de 4 colunas (igual às pilhas de compra/descarte): 8 cartas = 4 x 2, sem rolagem.
        int larguraTela = TamanhoUI.displayMetrics.widthPixels;
        int larguraPainel = Math.min(larguraTela - 2 * getDp(16), getDp(460));
        int colunas = 4;
        int espaco = getDp(8);
        int larguraCarta = (larguraPainel - getDp(30) - espaco * (colunas - 1)) / colunas;
        int alturaCarta = Math.round(larguraCarta * 1.456f);

        final boolean[] escolhido = {false};
        List<GameControllerNovo.CopiaCartaTalento> todas = new ArrayList<>(livres);
        LinearLayout linha = null;
        for (int i = 0; i < todas.size(); i++) {
            if (i % colunas == 0) {
                linha = new LinearLayout(this);
                linha.setOrientation(LinearLayout.HORIZONTAL);
                linha.setGravity(Gravity.CENTER_HORIZONTAL);
                LinearLayout.LayoutParams paramsLinha = new LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
                paramsLinha.topMargin = i == 0 ? getDp(12) : espaco;
                conteudo.addView(linha, paramsLinha);
            }
            GameControllerNovo.CopiaCartaTalento copia = todas.get(i);
            ConstraintLayout.LayoutParams paramsCarta = new ConstraintLayout.LayoutParams(larguraCarta, alturaCarta);
            CartaBase cartaOpcao = Suporte.criarCarta(copia.nome, this, paramsCarta, paramsCarta,
                    Suporte.ModoCarta.DECK);
            cartaOpcao.idCopiaDeck = copia.id;
            gameController.aplicarTalentoVisual(cartaOpcao);
            View viewCarta = cartaOpcao.view(CartaBase.VIEW_CARTA);
            // O envoltório recebe o toque (as cartas de exibição têm listeners vazios que engolem toques).
            FrameLayout envolucro = new FrameLayout(this) {
                @Override
                public boolean onInterceptTouchEvent(MotionEvent ev) {
                    return true;
                }
            };
            envolucro.addView(viewCarta, new FrameLayout.LayoutParams(larguraCarta, alturaCarta));
            LinearLayout.LayoutParams paramsEnv = new LinearLayout.LayoutParams(larguraCarta, alturaCarta);
            if (i % colunas > 0) paramsEnv.leftMargin = espaco;
            linha.addView(envolucro, paramsEnv);
            envolucro.setOnClickListener(v -> {
                if (escolhido[0]) return;
                escolhido[0] = true;
                Sons.tocar(Sons.CLIQUE);
                gameController.aplicarTalentoNaCarta(copia.id, talento);
                viewPrincipal.removeView(overlay);
                viewEscolhaTalento = null;
                trazerUiLojaPartidaParaFrente();
                aoConcluir.run();
            });
        }

        overlay.addView(painel, getParamsPainelPartida());
        // Acima da HUD (botão de passar turno, pilhas e orbes), como o overlay das pilhas.
        overlay.setTranslationZ(getDp(80));
        viewEscolhaTalento = overlay;
        viewPrincipal.addView(overlay);
        overlay.bringToFront();
        Sons.tocar(Sons.CARTA_DETALHE);
    }

    /**
     * Faixa "Nível N" na mesma posição e estilo da faixa de turno. Em seguida aparece a faixa
     * do turno atual; depois só a de turno troca, até o próximo nível.
     */
    private void mostrarBannerNivelSobrevivencia(Runnable aoConcluir) {
        if (viewPrincipal == null || animacao == null) {
            if (aoConcluir != null) aoConcluir.run();
            return;
        }
        animacao.animNivel(Textos.t(Textos.SOBREVIVENCIA_NIVEL,
                com.games.herti.GameController.ModoSobrevivencia.getNivel()), this);
        if (aoConcluir != null) {
            new Handler(Looper.getMainLooper()).postDelayed(aoConcluir, 700L);
        }
    }

    /** Próximo minion (aleatório) desce no centro com a animação de entrada do bot. */
    private void entrarProximoMinionSobrevivencia() {
        CartaBase slotCentral = getInimigoPorPosicao(EncontroNivel.POSICAO_PRINCIPAL);
        if (slotCentral == null || isFinishing()) {
            transicaoNivelSobrevivencia = false;
            return;
        }
        String nomeMinion = com.games.herti.GameController.ModoSobrevivencia.getMinionAtual();
        aplicarFundoGuardiao(nomeMinion);
        entradaHordaEmAndamento = true;
        if (animacao != null) {
            animacao.pararMovimentoBotParado(inimigos);
        }
        if (gameController != null) {
            gameController.liberarAguardandoEscolhaSemAtualizarMao();
            gameController.bloquearEntradaHorda();
        }
        ConstraintLayout.LayoutParams paramsDestino =
                getParamsCartaTabuleiroNovoModo(EncontroNivel.POSICAO_PRINCIPAL, false);
        prepararViewHordaParaConfiguracao(slotCentral, paramsDestino);
        GameControllerNovo.configurarCarta(this, slotCentral, nomeMinion);
        configurarLongClickCarta(slotCentral);
        configurarClickInimigoAtaque(slotCentral);
        prepararCartaAtivaHorda(slotCentral);
        atualizarAcoesBotsHorda();
        atualizarUnidadesRestantesPartida();
        campoAnimador.animarEntrada(
                slotCentral,
                false,
                campoAnimador.getOrdemEntradaBot(EncontroNivel.POSICAO_PRINCIPAL) + 4,
                () -> {
                    transicaoNivelSobrevivencia = false;
                    iniciarMovimentoHorda();
                }
        );
    }

    /** Título do resultado + "Nível alcançado N" menor embaixo. */
    private CharSequence textoResultadoSobrevivencia(CharSequence titulo) {
        String linha = Textos.t(Textos.SOBREVIVENCIA_NIVEL_ALCANCADO,
                com.games.herti.GameController.ModoSobrevivencia.getNivel());
        android.text.SpannableStringBuilder sb = new android.text.SpannableStringBuilder(titulo);
        int inicio = sb.length();
        sb.append("\n").append(linha);
        sb.setSpan(new android.text.style.RelativeSizeSpan(0.42f), inicio, sb.length(),
                android.text.Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
        return sb;
    }

    private void iniciarMovimentoHorda() {
        entradaHordaEmAndamento = false;
        if (animacao != null) {
            animacao.iniciarMovimentoBotParado(inimigos);
        }
        Runnable liberarFilaAposLayout = () -> {
            if (gameController != null) {
                gameController.liberarEntradaHorda();
            }
            agendarPassagemAutomaticaTurno();
        };
        if (viewPrincipal != null) {
            viewPrincipal.postOnAnimation(liberarFilaAposLayout);
        } else {
            liberarFilaAposLayout.run();
        }
    }

    private boolean ouroPartidaCreditado;
    private boolean desistiuNoPrimeiroTurno;
    private int ouroGanhoResultado = -1;
    private int faseDaPartida = 1;
    private LinearLayout viewRecompensaOuro;

    private void exibirResultado(boolean vitoria) {
        runOnUiThread(() -> {
            if (viewResultado.getVisibility() == View.VISIBLE) {
                return;
            }
            // A partida acabou com a pergunta aberta: ela não pode ficar por cima do resultado.
            fecharConfirmacaoDesistir();
            // Desistiu durante a escolha de talento: o painel sai de trás do resultado.
            if (viewEscolhaTalento != null) {
                viewPrincipal.removeView(viewEscolhaTalento);
                viewEscolhaTalento = null;
            }
            // Corta efeitos e música na hora e toca o resultado sem disputar volume.
            Sons.tocarFimDePartida(vitoria);

            CharSequence texto = Textos.t(vitoria ? Textos.RESULTADO_VITORIA : Textos.RESULTADO_DERROTA);
            if (modoSobrevivencia) {
                com.games.herti.GameController.ModoSobrevivencia.registrarNivelAlcancado(this);
                texto = textoResultadoSobrevivencia(texto);
            }
            // Ouro da partida: mais na vitória, pouco na derrota.
            if (!ouroPartidaCreditado) {
                ouroPartidaCreditado = true;
                ouroGanhoResultado = desistiuNoPrimeiroTurno
                        ? -1 // sem ouro e sem a linha "+N" no resultado
                        : com.games.herti.Ferramentas.Progresso.recompensarPartida(vitoria);
                com.games.herti.Ferramentas.Progresso.registrarOuroParaAnimar(ouroGanhoResultado, faseDaPartida);
            }
            btnContinuar.setText(Textos.t(Textos.GERAL_CONTINUAR));
            txtResultado.setText(texto);
            mostrarFaixaResultado(vitoria);
            mostrarRecompensaOuro(ouroGanhoResultado);
            viewResultado.setAlpha(0f);
            viewResultado.setVisibility(View.VISIBLE);
            viewResultado.bringToFront();
            viewResultado.animate()
                    .alpha(1f)
                    .setDuration(450)
                    .start();
        });
    }

    // ===================== Tutorial da primeira partida =====================

    private static final String CARTA_TUTORIAL_ALVO = "carta_clava";
    private static final String CARTA_TUTORIAL_ESCUDO = "carta_anel";
    private static final String CARTA_TUTORIAL_AREA = "carta_machado";
    private static final String SUBMINION_TUTORIAL = "subminion1";
    private static final long INTERVALO_ESPERA_TUTORIAL_MS = 120L;
    /** Tempo da faixa "Seu turno" antes do primeiro passo. */
    private static final long ATRASO_PRIMEIRO_PASSO_MS = 1300L;
    /** Tempo para ver o resultado da carta antes do passo seguinte. */
    private static final long ATRASO_PROXIMO_PASSO_MS = 700L;

    /**
     * Passos na ordem. A Clava (1) e o Anel (2) gastam a mana do primeiro turno; por isso o
     * dano em área vem depois do turno do inimigo, com a mana recarregada.
     */
    private enum PassoTutorial { MANA, ALVO, ACOES, ESCUDO, TURNO, AREA }

    private boolean modoTutorial;
    private com.games.herti.Ferramentas.TutorialPartidaView tutorialView;
    /** O que o jogador tem que fazer agora; null enquanto a mesa se mexe. */
    private PassoTutorial passoTutorial;

    private void iniciarTutorial() {
        btnDesistirPartida.setVisibility(View.GONE);
        tutorialView = new com.games.herti.Ferramentas.TutorialPartidaView(
                this, Textos.t(Textos.TUTORIAL_PULAR), this::concluirTutorial);
        // Acima da HUD e dos efeitos, como os painéis da partida.
        tutorialView.setTranslationZ(getDp(90));
        viewPrincipal.addView(tutorialView, new ConstraintLayout.LayoutParams(
                ConstraintLayout.LayoutParams.MATCH_PARENT, ConstraintLayout.LayoutParams.MATCH_PARENT));
        aoLiberarMesaTutorial(ATRASO_PRIMEIRO_PASSO_MS, () -> mostrarPassoTutorial(PassoTutorial.MANA));
    }

    /** Espera a mesa ficar parada na vez do jogador (sem entrada de cartas nem efeito) e mais {@code atraso}. */
    private void aoLiberarMesaTutorial(long atraso, Runnable acao) {
        viewPrincipal.postDelayed(() -> {
            if (isFinishing()) return;
            if (uiAberturaPendente || !gameController.jogadorPodeAgir() || maoView.temEntradaCartaPendente()) {
                aoLiberarMesaTutorial(atraso, acao);
                return;
            }
            viewPrincipal.postDelayed(() -> {
                if (!isFinishing()) acao.run();
            }, atraso);
        }, INTERVALO_ESPERA_TUTORIAL_MS);
    }

    private void mostrarPassoTutorial(PassoTutorial passo) {
        passoTutorial = passo;
        com.games.herti.Ferramentas.TutorialPartidaView.Cena cena =
                new com.games.herti.Ferramentas.TutorialPartidaView.Cena() {
                    @Override
                    public RectF origem() {
                        return passo == PassoTutorial.TURNO ? rectNoPrincipal(imgTurnoSalaPartida)
                                : rectCartaMaoTutorial(cartaDoPassoTutorial(passo));
                    }

                    @Override
                    public List<RectF> alvos() {
                        return alvosDoPassoTutorial(passo);
                    }

                    @Override
                    public boolean arrastando() {
                        return cartaArrastadaMao != null;
                    }
                };
        Runnable entendi = this::concluirPassoTutorial;
        switch (passo) {
            case MANA:
                tutorialView.mostrarExplicacao(Textos.t(Textos.TUTORIAL_MANA_TITULO),
                        Textos.t(Textos.TUTORIAL_MANA_TEXTO, Baralho.MANA_JOGADOR), cena,
                        Textos.t(Textos.GERAL_CONTINUAR), entendi);
                break;
            case ACOES:
                tutorialView.mostrarExplicacao(Textos.t(Textos.TUTORIAL_ACOES_TITULO),
                        Textos.t(Textos.TUTORIAL_ACOES_TEXTO,
                                Math.max(0, inimigos.get(EncontroNivel.POSICAO_PRINCIPAL).dano)), cena,
                        Textos.t(Textos.GERAL_CONTINUAR), entendi);
                break;
            case ALVO:
                tutorialView.mostrarPasso(Textos.t(Textos.TUTORIAL_ALVO_TITULO), Textos.t(Textos.TUTORIAL_ALVO_TEXTO),
                        cena, com.games.herti.Ferramentas.TutorialPartidaView.Gesto.MIRAR);
                break;
            case ESCUDO:
                tutorialView.mostrarPasso(Textos.t(Textos.TUTORIAL_ESCUDO_TITULO), Textos.t(Textos.TUTORIAL_ESCUDO_TEXTO),
                        cena, com.games.herti.Ferramentas.TutorialPartidaView.Gesto.SOLTAR_NO_CAMPO);
                break;
            case TURNO:
                tutorialView.mostrarPasso(Textos.t(Textos.TUTORIAL_TURNO_TITULO), Textos.t(Textos.TUTORIAL_TURNO_TEXTO),
                        cena, com.games.herti.Ferramentas.TutorialPartidaView.Gesto.TOCAR);
                break;
            case AREA:
                tutorialView.mostrarPasso(Textos.t(Textos.TUTORIAL_AREA_TITULO), Textos.t(Textos.TUTORIAL_AREA_TEXTO),
                        cena, com.games.herti.Ferramentas.TutorialPartidaView.Gesto.SOLTAR_NO_CAMPO);
                break;
        }
    }

    /** Carta que o passo pede para jogar; "" nos passos sem carta. */
    private String cartaDoPassoTutorial(PassoTutorial passo) {
        if (passo == PassoTutorial.ALVO) return CARTA_TUTORIAL_ALVO;
        if (passo == PassoTutorial.ESCUDO) return CARTA_TUTORIAL_ESCUDO;
        if (passo == PassoTutorial.AREA) return CARTA_TUTORIAL_AREA;
        return "";
    }

    private RectF rectCartaMaoTutorial(String nome) {
        for (CartaBase carta : maoJogador) {
            if (!nome.isEmpty() && nome.equals(carta.nome)) return rectNoPrincipal(carta.view(CartaBase.VIEW_CARTA));
        }
        return null;
    }

    private List<RectF> alvosDoPassoTutorial(PassoTutorial passo) {
        List<RectF> alvos = new ArrayList<>();
        CartaBase principal = inimigos.get(EncontroNivel.POSICAO_PRINCIPAL);
        if (passo == PassoTutorial.MANA) {
            if (orbeHudMana != null) alvos.add(rectNoPrincipal(orbeHudMana));
            for (CartaBase carta : maoJogador) {
                View custo = nomeCartaValido(carta.nome) ? carta.view(CartaBase.VIEW_MANA) : null;
                if (custo != null && custo.isShown()) alvos.add(rectNoPrincipal(custo));
            }
        } else if (passo == PassoTutorial.ACOES) {
            RectF r = rectNoPrincipal(principal.view(CartaBase.VIEW_CARTA));
            View acao = com.games.herti.Ferramentas.AcaoBotChip.pilulaVisivel(principal);
            if (acao != null) r.union(rectNoPrincipal(acao));
            alvos.add(r);
        } else if (passo == PassoTutorial.ALVO || passo == PassoTutorial.AREA) {
            for (CartaBase inimigo : inimigos) {
                if (!gameController.alvoValidoParaCarta(inimigo)) continue;
                // O do meio primeiro: é para ele que o dedo de exemplo aponta.
                alvos.add(inimigo == principal ? 0 : alvos.size(),
                        rectNoPrincipal(inimigo.view(CartaBase.VIEW_CARTA)));
            }
        }
        return alvos;
    }

    private boolean cartaLiberadaTutorial(int indiceMao) {
        return !modoTutorial || (passoTutorial != null && indiceMao >= 0 && indiceMao < maoJogador.size()
                && cartaDoPassoTutorial(passoTutorial).equals(maoJogador.get(indiceMao).nome));
    }

    /** O jogador fez o que o passo pedia: espera a mesa parar e mostra o próximo (ou o painel final). */
    private void concluirPassoTutorial() {
        if (!modoTutorial || passoTutorial == null) return;
        PassoTutorial feito = passoTutorial;
        boolean explicacao = feito == PassoTutorial.MANA || feito == PassoTutorial.ACOES;
        passoTutorial = null;
        tutorialView.esconder();
        aoLiberarMesaTutorial(explicacao ? 0L : ATRASO_PROXIMO_PASSO_MS, () -> {
            if (feito == PassoTutorial.AREA) {
                tutorialView.mostrarFim(Textos.t(Textos.TUTORIAL_FIM_TITULO), Textos.t(Textos.TUTORIAL_FIM_TEXTO),
                        Textos.t(Textos.GERAL_CONTINUAR), this::concluirTutorial);
            } else {
                mostrarPassoTutorial(PassoTutorial.values()[feito.ordinal() + 1]);
            }
        });
    }

    /** Fim ou "Pular": não aparece mais sozinho e segue para a partida que o jogador pediu. */
    private void concluirTutorial() {
        SharedPrefUtil.saveBoolean(this, SharedPrefUtil.PREF_TUTORIAL_FEITO, true);
        Sons.tocar(Sons.CLIQUE);
        if (getIntent().getBooleanExtra(EXTRA_TUTORIAL_AVULSO, false)) {
            finish();
            return;
        }
        com.games.herti.Ferramentas.PortalTransicao.abrir(findViewById(android.R.id.content), () -> {
            if (isFinishing()) return;
            Intent partida = new Intent(getIntent());
            partida.removeExtra(EXTRA_TUTORIAL);
            partida.putExtra(com.games.herti.Ferramentas.PortalTransicao.EXTRA_PORTAL, true);
            // O menu recebe o resultado da partida, como se ela tivesse sido aberta por ele.
            partida.addFlags(Intent.FLAG_ACTIVITY_FORWARD_RESULT);
            startActivity(partida);
            finish();
            overridePendingTransition(0, 0);
        });
    }

    private View faixaResultado;

    /**
     * Título do resultado na faixa translúcida com filetes (mesmo estilo do aviso de turno):
     * azul na vitória, carmim na derrota. Fonte Averia Serif, com a fonte do sistema nos idiomas
     * que ela não cobre. Ocupa o lugar do txtResultado (que fica escondido).
     */
    private void mostrarFaixaResultado(boolean vitoria) {
        if (faixaResultado != null || !(txtResultado.getParent() instanceof LinearLayout)) {
            return;
        }
        LinearLayout coluna = (LinearLayout) txtResultado.getParent();
        String titulo = Textos.t(vitoria ? Textos.RESULTADO_VITORIA : Textos.RESULTADO_DERROTA).toUpperCase(java.util.Locale.getDefault());
        String subtitulo = null;
        if (modoSobrevivencia) {
            subtitulo = Textos.t(Textos.SOBREVIVENCIA_NIVEL_ALCANCADO,
                    com.games.herti.GameController.ModoSobrevivencia.getNivel());
        }
        android.graphics.Typeface fonte = FonteIdioma.getTypefaceParaTextos(this,
                R.font.averiaseriflibre_regular, android.graphics.Typeface.NORMAL, titulo,
                subtitulo != null ? subtitulo : "");
        com.games.herti.Ferramentas.TurnoBannerView faixa =
                com.games.herti.Ferramentas.TurnoBannerView.resultado(this, titulo, subtitulo, vitoria, fonte, -1f);
        Suporte.marcarViewCarta(faixa);
        int indice = coluna.indexOfChild(txtResultado);
        txtResultado.setVisibility(View.GONE);
        coluna.addView(faixa, indice, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, faixa.alturaFixa()));
        faixaResultado = faixa;
    }

    /**
     * Recompensa entre o título e o "Continuar": só a moeda (com brilho) e o "+N" dourado,
     * que conta de 0 até o ouro ganho.
     */
    private void mostrarRecompensaOuro(int ganhoPartida) {
        // Sem ouro na partida (ex.: desistiu no primeiro turno) a linha aparece com "+0".
        final int ganho = Math.max(0, ganhoPartida);
        if (viewRecompensaOuro != null || !(txtResultado.getParent() instanceof LinearLayout)) {
            return;
        }
        LinearLayout coluna = (LinearLayout) txtResultado.getParent();

        LinearLayout linha = new LinearLayout(this);
        linha.setOrientation(LinearLayout.HORIZONTAL);
        linha.setGravity(Gravity.CENTER_VERTICAL);
        linha.setClipChildren(false);
        Suporte.marcarViewCarta(linha);

        // Moeda com um brilho dourado pulsando atrás.
        FrameLayout moedaBox = new FrameLayout(this);
        moedaBox.setClipChildren(false);
        View brilho = new View(this);
        GradientDrawable halo = new GradientDrawable();
        halo.setShape(GradientDrawable.OVAL);
        halo.setGradientType(GradientDrawable.RADIAL_GRADIENT);
        halo.setGradientRadius(getDp(22));
        halo.setColors(new int[]{EstiloUI.alfa(getColor(R.color.menu_ouro), 0x99), EstiloUI.alfa(getColor(R.color.menu_ouro), 0)});
        brilho.setBackground(halo);
        moedaBox.addView(brilho, new FrameLayout.LayoutParams(getDp(46), getDp(46), Gravity.CENTER));
        ImageView moeda = new ImageView(this);
        moeda.setImageResource(R.drawable.ic_nav_moeda);
        moedaBox.addView(moeda, new FrameLayout.LayoutParams(getDp(32), getDp(32), Gravity.CENTER));
        StrokeTextView valor = new StrokeTextView(this);
        valor.setTypeface(ResourcesCompat.getFont(this, R.font.lugate_regular));
        valor.setTextColor(Color.WHITE);
        valor.setTextSize(TypedValue.COMPLEX_UNIT_SP, 28);
        valor.setIncludeFontPadding(false);
        valor.setText("+0");
        // "+N" vem antes da moeda.
        linha.addView(valor, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT));
        linha.addView(moedaBox, new LinearLayout.LayoutParams(getDp(46), getDp(46)));

        View bloco = envolverRecompensa(linha);
        LinearLayout.LayoutParams paramsLinha = new LinearLayout.LayoutParams(
                bloco == linha ? LinearLayout.LayoutParams.WRAP_CONTENT : LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT);
        paramsLinha.topMargin = getDp(10);
        coluna.addView(bloco, Math.min(1, coluna.getChildCount()), paramsLinha);
        viewRecompensaOuro = linha;

        // Entrada: a linha aparece, a moeda salta, o número conta e a moeda dá um "pulso".
        bloco.setAlpha(0f);
        bloco.setTranslationY(getDp(12));
        bloco.animate().alpha(1f).translationY(0f).setStartDelay(380).setDuration(320).start();
        moeda.setScaleX(0f);
        moeda.setScaleY(0f);
        moeda.setRotation(-25f);
        moeda.animate().scaleX(1f).scaleY(1f).rotation(0f).setStartDelay(500).setDuration(420)
                .setInterpolator(new android.view.animation.OvershootInterpolator(2.2f)).start();
        ObjectAnimator pulsoBrilho = ObjectAnimator.ofFloat(brilho, View.ALPHA, 0.35f, 1f);
        pulsoBrilho.setDuration(900);
        pulsoBrilho.setRepeatMode(ValueAnimator.REVERSE);
        pulsoBrilho.setRepeatCount(ValueAnimator.INFINITE);
        pulsoBrilho.start();

        ValueAnimator contagem = ValueAnimator.ofInt(0, ganho);
        contagem.setStartDelay(700);
        contagem.setDuration(Math.min(900, 300 + ganho * 30L));
        contagem.setInterpolator(new android.view.animation.DecelerateInterpolator());
        contagem.addUpdateListener(a -> valor.setText("+" + a.getAnimatedValue()));
        contagem.addListener(new AnimatorListenerAdapter() {
            @Override
            public void onAnimationEnd(Animator animation) {
                valor.setText("+" + ganho);
                if (ganho <= 0) return;
                Sons.tocar(Sons.MOEDA);
                moeda.animate().scaleX(1.2f).scaleY(1.2f).setStartDelay(0).setDuration(120)
                        .withEndAction(() -> moeda.animate().scaleX(1f).scaleY(1f).setDuration(180).start())
                        .start();
            }
        });
        contagem.start();
    }

    /**
     * Fundo da recompensa: faixa escura que some nas pontas, com filetes dourados em cima e
     * embaixo, e dentro dela linhas douradas com losangos dos dois lados da moeda e do número.
     */
    private View envolverRecompensa(LinearLayout linha) {
        int ouro = getColor(R.color.menu_ouro);
        int semOuro = EstiloUI.alfa(ouro, 0);

        LinearLayout conteudo = new LinearLayout(this);
        conteudo.setOrientation(LinearLayout.HORIZONTAL);
        conteudo.setGravity(Gravity.CENTER);
        conteudo.addView(criarLinhaLosango(false), new LinearLayout.LayoutParams(getDp(64), getDp(12)));
        LinearLayout.LayoutParams paramsMeio = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        paramsMeio.leftMargin = getDp(10);
        paramsMeio.rightMargin = getDp(10);
        conteudo.addView(linha, paramsMeio);
        conteudo.addView(criarLinhaLosango(true), new LinearLayout.LayoutParams(getDp(64), getDp(12)));

        // Faixa e filetes no fundo, para a faixa ter só a altura do conteúdo.
        FrameLayout faixa = new FrameLayout(this);
        int filete = Math.max(2, getDp(1.2f));
        GradientDrawable banda = new GradientDrawable(GradientDrawable.Orientation.LEFT_RIGHT,
                new int[]{0x00000000, 0xD9100804, 0xD9100804, 0x00000000});
        GradientDrawable linhaCima = new GradientDrawable(GradientDrawable.Orientation.LEFT_RIGHT,
                new int[]{semOuro, ouro, semOuro});
        GradientDrawable linhaBaixo = new GradientDrawable(GradientDrawable.Orientation.LEFT_RIGHT,
                new int[]{semOuro, ouro, semOuro});
        android.graphics.drawable.LayerDrawable camadas = new android.graphics.drawable.LayerDrawable(
                new Drawable[]{banda, linhaCima, linhaBaixo});
        camadas.setLayerGravity(1, Gravity.TOP | Gravity.FILL_HORIZONTAL);
        camadas.setLayerHeight(1, filete);
        camadas.setLayerGravity(2, Gravity.BOTTOM | Gravity.FILL_HORIZONTAL);
        camadas.setLayerHeight(2, filete);
        faixa.setBackground(camadas);
        faixa.setPadding(0, getDp(6), 0, getDp(6));
        faixa.addView(conteudo, new FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.WRAP_CONTENT, FrameLayout.LayoutParams.WRAP_CONTENT, Gravity.CENTER));
        return faixa;
    }

    /** Linha dourada que some para fora, com um losango na ponta de dentro. */
    private View criarLinhaLosango(boolean direita) {
        FrameLayout box = new FrameLayout(this);
        View linhaOuro = new View(this);
        linhaOuro.setBackground(new GradientDrawable(GradientDrawable.Orientation.LEFT_RIGHT,
                direita ? new int[]{getColor(R.color.menu_ouro), EstiloUI.alfa(getColor(R.color.menu_ouro), 0)}
                        : new int[]{EstiloUI.alfa(getColor(R.color.menu_ouro), 0), getColor(R.color.menu_ouro)}));
        FrameLayout.LayoutParams paramsLinha = new FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT, Math.max(2, getDp(1.5f)), Gravity.CENTER_VERTICAL);
        if (direita) paramsLinha.leftMargin = getDp(6); else paramsLinha.rightMargin = getDp(6);
        box.addView(linhaOuro, paramsLinha);
        View losango = new View(this);
        GradientDrawable forma = new GradientDrawable();
        forma.setColor(getColor(R.color.menu_ouro));
        losango.setBackground(forma);
        losango.setRotation(45f);
        box.addView(losango, new FrameLayout.LayoutParams(getDp(8), getDp(8),
                Gravity.CENTER_VERTICAL | (direita ? Gravity.START : Gravity.END)));
        return box;
    }

    private void garantirSlotsMao(int quantidade) {
        while (maoJogador.size() < quantidade) {
            int indice = maoJogador.size();
            CartaBase cartaMao = criarCartaMao(indice);
            maoJogador.add(cartaMao);
            configurarArrasteCartaMao(cartaMao, indice);
            GameControllerNovo.limparCarta(cartaMao);
        }
    }

    private void configurarArrasteCartaMao(CartaBase carta, int indiceMao) {
        ConstraintLayout viewCarta = (ConstraintLayout) carta.view(CartaBase.VIEW_CARTA);

        View.OnTouchListener arrasteCarta = modoDuelo
                ? criarListenerArrasteDuelo(viewCarta, indiceMao)
                : criarListenerArrasteCarta(viewCarta, indiceMao);
        viewCarta.setOnTouchListener(arrasteCarta);
        carta.imgView.setOnTouchListener(arrasteCarta);
    }

    private View.OnTouchListener criarListenerArrasteCarta(ConstraintLayout viewCarta, int indiceMao) {
        return new View.OnTouchListener() {
            private float toqueOffsetX;
            private float toqueOffsetY;
            private float origemX;
            private float origemY;
            private float origemRotacao;
            private float origemTranslationZ;
            private float downRawX;
            private float downRawY;
            private boolean longClickExecutado;
            private Runnable longClickRunnable;
            private CartaBase cartaAoIniciarToque;
            private String nomeCartaAoIniciarToque;
            private boolean toqueBloqueadoPorEntrada;
            // Cartas de alvo único (bola de fogo, clava): a carta fica parada, com a chama azul, e uma flecha segue o dedo.
            private boolean modoMira;
            private MiraFlechaView miraFlecha;
            private CartaBase alvoMirado;
            // Carta acima do dedo, inclinação no movimento e chama azul (ver ArrasteCartaFx).
            private ArrasteCartaFx fxArraste;

            @Override
            public boolean onTouch(View v, MotionEvent event) {
                boolean fimDoToque = event.getActionMasked() == MotionEvent.ACTION_UP
                        || event.getActionMasked() == MotionEvent.ACTION_CANCEL;
                if (fimDoToque) {
                    // A passagem automática do turno espera a carta sair do dedo.
                    viewPrincipal.post(SalaNovoModoActivity.this::agendarPassagemAutomaticaTurno);
                }
                if (viewCarta.getVisibility() != View.VISIBLE) {
                    // A carta saiu da mão com o dedo em cima dela: solta o arraste, senão a mão fica travada.
                    if (fimDoToque && cartaArrastadaMao != null && cartaArrastadaMao == cartaAoIniciarToque) {
                        handlerLongClick.removeCallbacks(longClickRunnable);
                        pararFxArraste();
                        removerMiraFlecha();
                        cartaArrastadaMao = null;
                    }
                    toqueBloqueadoPorEntrada = toqueBloqueadoPorEntrada && !fimDoToque;
                    return true;
                }

                // Carta chegando na mão, ou já indo para o descarte (o turno passou): não dá para pegar.
                if (event.getActionMasked() == MotionEvent.ACTION_DOWN
                        && (maoView.temEntradaCartaPendente() || !cartaLiberadaTutorial(indiceMao)
                        || (gameController != null && !gameController.vezDoJogador()))) {
                    toqueBloqueadoPorEntrada = true;
                    return true;
                }

                if (toqueBloqueadoPorEntrada) {
                    if (event.getActionMasked() == MotionEvent.ACTION_UP
                            || event.getActionMasked() == MotionEvent.ACTION_CANCEL) {
                        toqueBloqueadoPorEntrada = false;
                    }
                    return true;
                }

                switch (event.getActionMasked()) {
                    case MotionEvent.ACTION_DOWN:
                        if (indiceMao < 0 || indiceMao >= maoJogador.size()) {
                            return true;
                        }

                        cartaAoIniciarToque = maoJogador.get(indiceMao);
                        nomeCartaAoIniciarToque = cartaAoIniciarToque != null ? cartaAoIniciarToque.nome : "";
                        cartaArrastadaMao = cartaAoIniciarToque;

                        maoView.cancelarAnimacao(viewCarta);
                        viewCarta.animate().cancel();
                        origemX = viewCarta.getX();
                        origemY = viewCarta.getY();
                        origemRotacao = viewCarta.getRotation();
                        origemTranslationZ = 0f;
                        downRawX = event.getRawX();
                        downRawY = event.getRawY();
                        longClickExecutado = false;
                        viewCarta.setX(origemX);
                        viewCarta.setY(origemY);
                        viewCarta.setRotation(origemRotacao);
                        toqueOffsetX = event.getRawX() - origemX;
                        toqueOffsetY = event.getRawY() - origemY;
                        viewCarta.setTranslationZ(getDp(18));
                        viewCarta.setRotation(0f);
                        viewCarta.setScaleX(SalaNovoModoMao.ESCALA_CARTA_ARRASTE);
                        viewCarta.setScaleY(SalaNovoModoMao.ESCALA_CARTA_ARRASTE);
                        animacao.atualizarBuffMaoVeigarA(viewCarta);
                        pararFxArraste();
                        longClickRunnable = () -> {
                            longClickExecutado = true;
                            cartaArrastadaMao = null;
                            pararFxArraste();
                            voltarCartaParaOrigem(viewCarta, origemX, origemY, origemRotacao, origemTranslationZ, false);
                            if (toqueMaoAindaValido(cartaAoIniciarToque, nomeCartaAoIniciarToque)) {
                                exibirCartaDetalhe(cartaAoIniciarToque);
                            }
                        };
                        if (!modoTutorial) {
                            handlerLongClick.postDelayed(longClickRunnable, ViewConfiguration.getLongPressTimeout());
                        }
                        modoMira = gameController != null
                                && gameController.cartaExigeAlvo(getIndiceMaoAtual(cartaAoIniciarToque));
                        alvoMirado = null;
                        removerMiraFlecha();
                        return true;

                    case MotionEvent.ACTION_MOVE:
                        if (!toqueMaoAindaValido(cartaAoIniciarToque, nomeCartaAoIniciarToque)) {
                            handlerLongClick.removeCallbacks(longClickRunnable);
                            return true;
                        }

                        if (longClickExecutado) {
                            return true;
                        }

                        if (movimentoCancelouLongClick(event, downRawX, downRawY)) {
                            handlerLongClick.removeCallbacks(longClickRunnable);
                        }

                        if (modoMira) {
                            if (miraFlecha == null && movimentoCancelouLongClick(event, downRawX, downRawY)) {
                                miraFlecha = criarMiraFlecha(viewCarta);
                                // Mesma chama azul do arrasto; a carta fica parada (sem fxArraste.mover).
                                if (fxArraste == null && viewPrincipal != null) {
                                    fxArraste = new ArrasteCartaFx(viewPrincipal, viewCarta, downRawX, downRawY);
                                }
                            }
                            if (miraFlecha != null) {
                                // A ponta fica à frente do dedo; o alvo é o que está sob a ponta.
                                PointF dedo = rawParaPrincipal(event.getRawX(), event.getRawY());
                                PointF ponta = miraFlecha.pontaAFrenteDoDedo(dedo.x, dedo.y);
                                miraFlecha.setPonta(ponta.x, ponta.y);
                                alvoMirado = buscarInimigoNoPonto(event.getRawX() + (ponta.x - dedo.x),
                                        event.getRawY() + (ponta.y - dedo.y));
                                RectF rectAlvo = alvoMirado != null ? rectNoPrincipal(alvoMirado.view(CartaBase.VIEW_CARTA)) : null;
                                boolean valido = alvoMirado != null && gameController.alvoValidoParaCarta(alvoMirado);
                                miraFlecha.setAlvo(rectAlvo, valido);
                                if (!valido) {
                                    alvoMirado = null;
                                }
                            }
                            return true;
                        }

                        if (fxArraste == null && viewPrincipal != null
                                && movimentoCancelouLongClick(event, downRawX, downRawY)) {
                            fxArraste = new ArrasteCartaFx(viewPrincipal, viewCarta, downRawX, downRawY);
                        }
                        if (fxArraste != null) {
                            fxArraste.mover(event.getRawX(), event.getRawY());
                        } else {
                            viewCarta.setX(event.getRawX() - toqueOffsetX);
                            viewCarta.setY(event.getRawY() - toqueOffsetY);
                        }
                        animacao.atualizarBuffMaoVeigarA(viewCarta);
                        return true;

                    case MotionEvent.ACTION_UP:
                        handlerLongClick.removeCallbacks(longClickRunnable);
                        pararFxArraste();
                        boolean estavaMirando = modoMira && miraFlecha != null;
                        CartaBase alvoFinal = null;
                        if (estavaMirando) {
                            PointF dedo = rawParaPrincipal(event.getRawX(), event.getRawY());
                            PointF ponta = miraFlecha.pontaAFrenteDoDedo(dedo.x, dedo.y);
                            alvoFinal = buscarInimigoNoPonto(event.getRawX() + (ponta.x - dedo.x),
                                    event.getRawY() + (ponta.y - dedo.y));
                        }
                        removerMiraFlecha();

                        if (!toqueMaoAindaValido(cartaAoIniciarToque, nomeCartaAoIniciarToque)) {
                            cartaArrastadaMao = null;
                            voltarCartaParaOrigem(viewCarta, origemX, origemY, origemRotacao, origemTranslationZ, true);
                            ajustarLequeMao(true);
                            return true;
                        }

                        if (longClickExecutado) {
                            cartaArrastadaMao = null;
                            voltarCartaParaOrigem(viewCarta, origemX, origemY, origemRotacao, origemTranslationZ, false);
                            ajustarLequeMao(true);
                            return true;
                        }

                        if (modoMira) {
                            int indiceAtualMao = getIndiceMaoAtual(cartaAoIniciarToque);
                            cartaArrastadaMao = null;
                            boolean cartaUsada = false;
                            String nomeCartaUsada = indiceAtualMao >= 0 ? maoJogador.get(indiceAtualMao).nome : "";
                            if (estavaMirando && indiceAtualMao >= 0 && alvoFinal != null) {
                                PointF origemBola = pontoNoPrincipal(viewCarta, 0.5f, 0.3f);
                                cartaUsada = gameController.jogarCartaNoAlvo(
                                        indiceAtualMao, origemBola.x, origemBola.y, alvoFinal);
                            }
                            if (cartaUsada) {
                                animarCartaUsadaNoPonto(nomeCartaUsada, viewCarta.getX(), viewCarta.getY(), viewCarta.getRotation());
                                concluirPassoTutorial();
                            } else {
                                voltarCartaParaOrigem(viewCarta, origemX, origemY, origemRotacao, origemTranslationZ, true);
                                ajustarLequeMao(true);
                            }
                            return true;
                        }

                        if (passouAcimaDaMargemTop(viewCarta, origemY)) {
                            int indiceAtualMao = getIndiceMaoAtual(cartaAoIniciarToque);
                            if (indiceAtualMao < 0) {
                                cartaArrastadaMao = null;
                                ajustarLequeMao(true);
                                return true;
                            }
                            CartaBase cartaMao = maoJogador.get(indiceAtualMao);
                            String nomeCartaUsada = cartaMao.nome;
                            float soltarX = viewCarta.getX();
                            float soltarY = viewCarta.getY();
                            float origemHitX = soltarX + (viewCarta.getWidth() / 2f);
                            float origemHitY = soltarY + (viewCarta.getHeight() / 2f);
                            float soltarRotacao = viewCarta.getRotation();

                            cartaArrastadaMao = null;
                            boolean cartaUsada = gameController.jogarCarta(indiceAtualMao, origemHitX, origemHitY);

                            if (cartaUsada) {
                                animarCartaUsadaNoPonto(nomeCartaUsada, soltarX, soltarY, soltarRotacao);
                                concluirPassoTutorial();
                            } else {
                                voltarCartaParaOrigem(viewCarta, origemX, origemY, origemRotacao, origemTranslationZ, true);
                            }
                        } else {
                            cartaArrastadaMao = null;
                            voltarCartaParaOrigem(viewCarta, origemX, origemY, origemRotacao, origemTranslationZ, true);
                            ajustarLequeMao(true);
                        }
                        return true;

                    case MotionEvent.ACTION_CANCEL:
                        handlerLongClick.removeCallbacks(longClickRunnable);
                        pararFxArraste();
                        removerMiraFlecha();
                        cartaArrastadaMao = null;
                        if (!toqueMaoAindaValido(cartaAoIniciarToque, nomeCartaAoIniciarToque)) {
                            ajustarLequeMao(true);
                            return true;
                        }
                        voltarCartaParaOrigem(viewCarta, origemX, origemY, origemRotacao, origemTranslationZ, true);
                        ajustarLequeMao(true);
                        return true;

                    default:
                        return false;
                }
            }

            private void removerMiraFlecha() {
                if (miraFlecha != null && viewPrincipal != null) {
                    viewPrincipal.removeView(miraFlecha);
                }
                miraFlecha = null;
            }

            private void pararFxArraste() {
                if (fxArraste != null) fxArraste.parar();
                fxArraste = null;
            }
        };
    }

    private MiraFlechaView criarMiraFlecha(View viewCarta) {
        if (viewPrincipal == null) {
            return null;
        }
        MiraFlechaView mira = new MiraFlechaView(this);
        mira.setLayoutParams(new ConstraintLayout.LayoutParams(
                ConstraintLayout.LayoutParams.MATCH_PARENT, ConstraintLayout.LayoutParams.MATCH_PARENT));
        mira.setTranslationZ(getDp(40));
        PointF origem = pontoNoPrincipal(viewCarta, 0.5f, 0.18f);
        mira.setOrigem(origem.x, origem.y);
        viewPrincipal.addView(mira);
        return mira;
    }

    /** Converte coordenadas de tela (raw) para o espaço local do viewPrincipal. */
    private PointF rawParaPrincipal(float rawX, float rawY) {
        int[] loc = new int[2];
        if (viewPrincipal != null) {
            viewPrincipal.getLocationOnScreen(loc);
        }
        return new PointF(rawX - loc[0], rawY - loc[1]);
    }

    /** Ponto relativo (fx, fy em 0..1) de uma view, no espaço do viewPrincipal. */
    private PointF pontoNoPrincipal(View view, float fx, float fy) {
        int[] loc = new int[2];
        view.getLocationOnScreen(loc);
        return rawParaPrincipal(loc[0] + view.getWidth() * view.getScaleX() * fx,
                loc[1] + view.getHeight() * view.getScaleY() * fy);
    }

    private RectF rectNoPrincipal(View view) {
        if (view == null) {
            return null;
        }
        PointF a = pontoNoPrincipal(view, 0f, 0f);
        PointF b = pontoNoPrincipal(view, 1f, 1f);
        return new RectF(a.x, a.y, b.x, b.y);
    }

    /** Inimigo (visível no campo) sob o ponto de tela; prefere o de centro mais próximo. */
    private CartaBase buscarInimigoNoPonto(float rawX, float rawY) {
        CartaBase melhor = null;
        float melhorDist = Float.MAX_VALUE;
        float tolerancia = getDp(6);
        int[] loc = new int[2];
        for (CartaBase inimigo : inimigos) {
            View v = inimigo != null ? inimigo.view(CartaBase.VIEW_CARTA) : null;
            if (v == null || v.getVisibility() != View.VISIBLE || !v.isAttachedToWindow() || v.getWidth() <= 0) {
                continue;
            }
            v.getLocationOnScreen(loc);
            float w = v.getWidth() * v.getScaleX();
            float h = v.getHeight() * v.getScaleY();
            if (rawX < loc[0] - tolerancia || rawX > loc[0] + w + tolerancia
                    || rawY < loc[1] - tolerancia || rawY > loc[1] + h + tolerancia) {
                continue;
            }
            float dist = (float) Math.hypot(rawX - (loc[0] + w / 2f), rawY - (loc[1] + h / 2f));
            if (dist < melhorDist) {
                melhorDist = dist;
                melhor = inimigo;
            }
        }
        if (melhor != null && gameController != null && !gameController.alvoValidoParaCarta(melhor)) {
            // Prefere um alvo válido sobreposto, se houver.
            for (CartaBase inimigo : inimigos) {
                if (inimigo != melhor && gameController.alvoValidoParaCarta(inimigo)) {
                    RectF r = rectNoPrincipal(inimigo.view(CartaBase.VIEW_CARTA));
                    PointF p = rawParaPrincipal(rawX, rawY);
                    if (r != null && r.contains(p.x, p.y)) {
                        return inimigo;
                    }
                }
            }
        }
        return melhor;
    }

    private boolean toqueMaoAindaValido(CartaBase cartaInicial, String nomeCartaInicial) {
        int indiceAtual = getIndiceMaoAtual(cartaInicial);
        if (indiceAtual < 0) {
            return false;
        }

        String nomeAtual = maoJogador.get(indiceAtual).nome;
        return TextUtils.equals(nomeAtual, nomeCartaInicial);
    }

    private int getIndiceMaoAtual(CartaBase carta) {
        if (carta == null) {
            return -1;
        }

        for (int i = 0; i < maoJogador.size(); i++) {
            if (maoJogador.get(i) == carta) {
                return i;
            }
        }
        return -1;
    }

    private boolean movimentoCancelouLongClick(MotionEvent event, float downRawX, float downRawY) {
        int touchSlop = ViewConfiguration.get(this).getScaledTouchSlop();
        return Math.abs(event.getRawX() - downRawX) > touchSlop
                || Math.abs(event.getRawY() - downRawY) > touchSlop;
    }

    private void animarCartaUsadaNoPonto(String nomeCarta, float x, float y, float rotacao) {
        if (!nomeCartaValido(nomeCarta)) {
            return;
        }

        ConstraintLayout.LayoutParams paramsCarta = maoView.getParamsCarta(1);
        paramsCarta.leftMargin = 0;
        paramsCarta.topMargin = 0;

        CartaBase cartaAnimacao = Suporte.criarCarta(
                "",
                this,
                paramsCarta,
                maoView.getTamanhoStatusCarta(),
                Suporte.ModoCarta.SALA_BOT
        );

        GameControllerNovo.configurarCarta(this, cartaAnimacao, nomeCarta);
        if (gameController != null) {
            gameController.aplicarTalentoVisual(cartaAnimacao);
        }

        ConstraintLayout viewCartaAnimacao = (ConstraintLayout) cartaAnimacao.view(CartaBase.VIEW_CARTA);
        viewCartaAnimacao.setPivotX(paramsCarta.width / 2f);
        viewCartaAnimacao.setPivotY(paramsCarta.height);
        viewCartaAnimacao.setX(x);
        viewCartaAnimacao.setY(y);
        viewCartaAnimacao.setRotation(rotacao);
        viewCartaAnimacao.setScaleX(SalaNovoModoMao.ESCALA_CARTA_ARRASTE);
        viewCartaAnimacao.setScaleY(SalaNovoModoMao.ESCALA_CARTA_ARRASTE);
        viewCartaAnimacao.setTranslationZ(getDp(24));
        viewCartaAnimacao.setClickable(false);
        viewCartaAnimacao.setEnabled(false);

        viewPrincipal.addView(viewCartaAnimacao);
        animacao.animUsarCarta(cartaAnimacao, () -> viewPrincipal.removeView(viewCartaAnimacao));
    }

    private void animarDropCartaBot(CartaBase bot, String nomeCarta, Runnable onComplete) {
        if (viewPrincipal == null || bot == null || !nomeCartaValido(nomeCarta)) {
            if (onComplete != null) {
                onComplete.run();
            }
            return;
        }

        View viewBot = bot.view(CartaBase.VIEW_CARTA);
        if (viewBot == null || viewBot.getWidth() <= 0 || viewBot.getHeight() <= 0) {
            if (onComplete != null) {
                onComplete.run();
            }
            return;
        }

        ConstraintLayout.LayoutParams paramsCarta = new ConstraintLayout.LayoutParams(
                viewBot.getWidth(),
                viewBot.getHeight()
        );
        paramsCarta.topToTop = ConstraintLayout.LayoutParams.PARENT_ID;
        paramsCarta.startToStart = ConstraintLayout.LayoutParams.PARENT_ID;

        CartaBase cartaDrop = Suporte.criarCarta(
                "",
                this,
                paramsCarta,
                paramsCarta,
                Suporte.ModoCarta.SALA_BOT
        );

        GameControllerNovo.configurarCarta(this, cartaDrop, nomeCarta);
        if (gameController != null) {
            gameController.aplicarTalentoVisual(cartaDrop);
        }

        ConstraintLayout viewCartaDrop = (ConstraintLayout) cartaDrop.view(CartaBase.VIEW_CARTA);
        viewCartaDrop.setX(viewBot.getX());
        viewCartaDrop.setY(viewBot.getY());
        viewCartaDrop.setAlpha(1f);
        viewCartaDrop.setScaleX(1f);
        viewCartaDrop.setScaleY(1f);
        viewCartaDrop.setTranslationZ(getDp(28));
        viewCartaDrop.setClickable(false);
        viewCartaDrop.setEnabled(false);

        viewPrincipal.addView(viewCartaDrop);
        viewCartaDrop.bringToFront();
        trazerUiLojaPartidaParaFrente();

        float destinoX = viewPrincipal.getWidth() - (viewCartaDrop.getWidth() * 0.35f);
        float destinoY = viewPrincipal.getHeight() - (viewCartaDrop.getHeight() * 0.35f);
        viewCartaDrop.animate()
                .x(destinoX)
                .y(destinoY)
                .alpha(0f)
                .scaleX(0.25f)
                .scaleY(0.25f)
                .setDuration(620L)
                .setInterpolator(new AccelerateDecelerateInterpolator())
                .withEndAction(() -> {
                    ViewGroup parent = (ViewGroup) viewCartaDrop.getParent();
                    if (parent != null) {
                        parent.removeView(viewCartaDrop);
                    }
                    if (onComplete != null) {
                        onComplete.run();
                    }
                })
                .start();
    }

    private CartaBase criarCartaArmaduraCampo(String nomeCarta, ConstraintLayout.LayoutParams paramsCarta) {
        CartaBase cartaCampo = Suporte.criarCarta(
                "",
                this,
                paramsCarta,
                TamanhoUI.getTamanhoCarta(false),
                Suporte.ModoCarta.SALA_BOT
        );

        GameControllerNovo.configurarCarta(this, cartaCampo, nomeCarta);
        if (gameController != null) {
            gameController.aplicarTalentoVisual(cartaCampo);
        }
        configurarLongClickCarta(cartaCampo);

        ConstraintLayout viewCartaCampo = (ConstraintLayout) cartaCampo.view(CartaBase.VIEW_CARTA);
        viewCartaCampo.setClickable(true);
        viewCartaCampo.setEnabled(true);
        viewPrincipal.addView(viewCartaCampo);

        return cartaCampo;
    }

    private void configurarLongClickCarta(CartaBase carta) {
        if (carta == null) {
            return;
        }

        View.OnLongClickListener listener = v -> {
            exibirCartaDetalhe(carta);
            return true;
        };

        carta.view(CartaBase.VIEW_CARTA).setOnLongClickListener(listener);
        carta.imgView.setOnLongClickListener(listener);
    }

    private void configurarClickInimigoAtaque(CartaBase inimigo) {
        inimigo.view(CartaBase.VIEW_CARTA).setOnClickListener(null);
        inimigo.imgView.setOnClickListener(null);
    }

    private void exibirCartaDetalhe(CartaBase carta) {
        if (carta == null || !nomeCartaValido(carta.nome)) {
            return;
        }
        // Minion que acabou de cair (ainda saindo da mesa): não abre para fechar em seguida.
        if ("unidade".equals(carta.tipo) && carta.cemiterio) {
            return;
        }

        // Mana e reforço: o detalhe mostra quantos usos ainda restam nesta partida.
        carta.usosRestantes = gameController != null ? gameController.getUsosRestantes(carta.nome) : -1;
        com.games.herti.Ferramentas.Sons.tocar(com.games.herti.Ferramentas.Sons.CARTA_DETALHE);
        com.games.herti.Ferramentas.DetalheCartaUI.mostrarNaPartida(viewCartaDetalheBg, carta,
                gameController != null ? gameController.getTalentoDaCarta(carta) : null,
                () -> viewCartaDetalheBg.setVisibility(View.GONE));
        viewCartaDetalheBg.setVisibility(View.VISIBLE);
    }

    private boolean passouAcimaDaMargemTop(View viewCarta, float origemY) {
        return viewCarta.getY() + viewCarta.getHeight() <= origemY;
    }

    private void voltarCartaParaOrigem(View viewCarta, float origemX, float origemY,
                                       float origemRotacao, float origemTranslationZ, boolean animar) {
        if (animar) {
            float inicioX = viewCarta.getX();
            float inicioY = viewCarta.getY();
            float inicioRotacao = viewCarta.getRotation();
            float inicioScaleX = viewCarta.getScaleX();
            float inicioScaleY = viewCarta.getScaleY();

            ValueAnimator retorno = ValueAnimator.ofFloat(0f, 1f);
            retorno.setDuration(180);
            retorno.addUpdateListener(animation -> {
                float progresso = (float) animation.getAnimatedValue();
                viewCarta.setX(inicioX + ((origemX - inicioX) * progresso));
                viewCarta.setY(inicioY + ((origemY - inicioY) * progresso));
                viewCarta.setRotation(inicioRotacao + ((origemRotacao - inicioRotacao) * progresso));
                viewCarta.setScaleX(inicioScaleX + ((1f - inicioScaleX) * progresso));
                viewCarta.setScaleY(inicioScaleY + ((1f - inicioScaleY) * progresso));
                animacao.atualizarBuffMaoVeigarA(viewCarta);
            });
            retorno.addListener(new AnimatorListenerAdapter() {
                @Override
                public void onAnimationEnd(Animator animation) {
                    viewCarta.setX(origemX);
                    viewCarta.setY(origemY);
                    viewCarta.setRotation(origemRotacao);
                    viewCarta.setScaleX(1f);
                    viewCarta.setScaleY(1f);
                    viewCarta.setTranslationZ(origemTranslationZ);
                    animacao.atualizarBuffMaoVeigarA(viewCarta);
                }
            });
            retorno.start();
            return;
        }

        viewCarta.setX(origemX);
        viewCarta.setY(origemY);
        viewCarta.setRotation(origemRotacao);
        viewCarta.setScaleX(1f);
        viewCarta.setScaleY(1f);
        viewCarta.setTranslationZ(origemTranslationZ);
        animacao.atualizarBuffMaoVeigarA(viewCarta);
    }

    private void ajustarLequeMao(boolean animar) {
        if (getIndiceMaoAtual(cartaArrastadaMao) >= 0) {
            return;
        }
        versaoInteracaoMao += 1;
        maoView.ajustarLeque(animar);
        atualizarEstadoManaMao(heroiJogador != null ? heroiJogador.mana : 0);
    }

    private void ajustarLequeMaoComCompra(List<CartaBase> cartasCompradas) {
        if (getIndiceMaoAtual(cartaArrastadaMao) >= 0) {
            return;
        }
        versaoInteracaoMao += 1;
        maoView.ajustarLequeComEntradaNovas(cartasCompradas);
        atualizarEstadoManaMao(heroiJogador != null ? heroiJogador.mana : 0);
    }

    private void atualizarEstadoManaMao(int manaAtual) {
        if (maoView != null) {
            maoView.atualizarEstadoMana(manaAtual);
        }
    }

    private CartaBase criarCartaMao(int indice) {
        ConstraintLayout.LayoutParams paramsCarta = maoView.getParamsCarta(indice);

        CartaBase carta = Suporte.criarCarta(
                "",
                this,
                paramsCarta,
                maoView.getTamanhoStatusCarta(),
                Suporte.ModoCarta.SALA_BOT
        );

        ConstraintLayout viewCarta = (ConstraintLayout) carta.view(CartaBase.VIEW_CARTA);
        viewCarta.setPivotX(paramsCarta.width / 2f);
        viewCarta.setPivotY(paramsCarta.height);
        viewCarta.setRotation(maoView.getRotacaoCarta(indice));
        viewCarta.setTranslationZ(0f);

        viewPrincipal.addView(viewCarta);
        return carta;
    }

    /** dp de verdade (sem a escala de TamanhoUI), para comparar com o Z dos overlays da Animacao. */
    private float dpReal(float valor) {
        return android.util.TypedValue.applyDimension(android.util.TypedValue.COMPLEX_UNIT_DIP, valor,
                getResources().getDisplayMetrics());
    }

    private int getDp(float valor) {
        return TamanhoUI.px(this, valor);
    }

    private ConstraintLayout.LayoutParams getParamsCartaTabuleiroNovoModo(int posicao, boolean jogador) {
        if (jogador) {
            return TamanhoUI.getParamsBaralho(posicao, true, true);
        }
        if (modoDuelo || modoFlorestaCaos || posicao > 2) {
            return TamanhoUI.getParamsBaralho(posicao, false, true);
        }
        return getParamsCampoChefe(posicao);
    }

    /**
     * Tamanho de referência dos marcadores (vida, ação, defesa) dentro da carta do campo.
     * No chefe ampliado eles crescem na mesma proporção da carta, como nos subminions.
     */
    private ConstraintLayout.LayoutParams getParamsStatusCartaTabuleiro(int posicao, boolean jogador) {
        ConstraintLayout.LayoutParams status = TamanhoUI.getTamanhoCarta(false);
        if (jogador || posicao != 1 || modoDuelo || modoFlorestaCaos) {
            return status;
        }
        float escala = getParamsCampoChefe(1).width / (float) Math.max(1, TamanhoUI.getTamanhoCarta(true).width);
        return new ConstraintLayout.LayoutParams(
                Math.round(status.width * escala), Math.round(status.height * escala));
    }

    /** Tamanho do chefe em relação a uma carta normal do campo. */
    private static final float ESCALA_CHEFE_CAMPO = 1.45f;
    /** Onde o conjunto fica na sobra vertical da área (0 = colado no topo, 1 = colado na HUD). */
    private static final float POSICAO_VERTICAL_CHEFE = 0.58f;

    /**
     * Campo do bot: o chefe (posição 1) grande no centro e os subminions (0 à direita, 2 à
     * esquerda) no tamanho normal, um de cada lado, centralizados na altura do chefe.
     */
    private ConstraintLayout.LayoutParams getParamsCampoChefe(int posicao) {
        ConstraintLayout.LayoutParams base = TamanhoUI.getTamanhoCarta(true);
        int larguraTela = TamanhoUI.displayMetrics.widthPixels;
        int margem = u(2f);
        int espaco = u(2f);

        int topoArea = u(5f);
        int fundoArea = calcularTopoHud();
        int alturaArea = Math.max(base.height, fundoArea - topoArea);

        float escalaLargura = (larguraTela - (2f * margem) - (2f * (base.width + espaco))) / base.width;
        float escalaAltura = (alturaArea * 0.95f) / base.height;
        float escala = Math.max(1f, Math.min(ESCALA_CHEFE_CAMPO, Math.min(escalaLargura, escalaAltura)));
        int larguraChefe = Math.round(base.width * escala);
        int alturaChefe = Math.round(base.height * escala);

        // A fileira (subminion, chefe, subminion) fica bem abaixo do centro da área livre.
        int topoChefe = topoArea + Math.max(0, Math.round((alturaArea - alturaChefe) * POSICAO_VERTICAL_CHEFE));
        int esquerdaChefe = (larguraTela - larguraChefe) / 2;

        ConstraintLayout.LayoutParams params;
        if (posicao == 1) {
            params = new ConstraintLayout.LayoutParams(larguraChefe, alturaChefe);
            params.leftMargin = esquerdaChefe;
            params.topMargin = topoChefe;
        } else {
            params = new ConstraintLayout.LayoutParams(base.width, base.height);
            params.leftMargin = posicao == 0
                    ? esquerdaChefe + larguraChefe + espaco
                    : esquerdaChefe - espaco - base.width;
            params.topMargin = topoChefe + ((alturaChefe - base.height) / 2);
        }
        params.startToStart = ConstraintLayout.LayoutParams.PARENT_ID;
        params.topToTop = ConstraintLayout.LayoutParams.PARENT_ID;
        return params;
    }

    private CartaBase criarCartaTabuleiro(int posicao, boolean jogador) {
        return criarCartaTabuleiro(posicao, jogador, false);
    }

    private CartaBase criarCartaTabuleiro(int posicao, boolean jogador, boolean oculto) {
        CartaBase carta = Suporte.criarCarta(
                "",
                this,
                getParamsCartaTabuleiroNovoModo(posicao, jogador),
                getParamsStatusCartaTabuleiro(posicao, jogador),
                Suporte.ModoCarta.SALA_BOT
        );

        ConstraintLayout viewCarta = (ConstraintLayout) carta.view(CartaBase.VIEW_CARTA);
        if (oculto) {
            viewCarta.setVisibility(View.INVISIBLE);
            viewCarta.setAlpha(0f);
        }
        viewPrincipal.addView(viewCarta);
        return carta;
    }

    private void aplicarSobreposicaoHorda() {
        if (!modoDuelo && !modoFlorestaCaos) {
            // Chefe atrás, subminions (guardas) na frente dos cantos dele.
            int[] ordem = {5, 4, 3, 1, 2, 0};
            for (int posicao : ordem) {
                CartaBase inimigo = getInimigoPorPosicao(posicao);
                if (inimigo != null) inimigo.view(CartaBase.VIEW_CARTA).bringToFront();
            }
            return;
        }
        for (int posicao = 5; posicao >= 0; posicao--) {
            CartaBase inimigo = getInimigoPorPosicao(posicao);
            if (inimigo == null) {
                continue;
            }

            inimigo.view(CartaBase.VIEW_CARTA).bringToFront();
        }
    }

    private CartaBase getInimigoPorPosicao(int posicao) {
        if (posicao < 0 || posicao >= inimigos.size()) {
            return null;
        }

        return inimigos.get(posicao);
    }

    private String getTipoCarta(String nomeCarta) {
        return Suporte.buscarPorNome(nomeCarta.trim()).tipo;
    }

    private boolean nomeCartaValido(String nomeCarta) {
        return nomeCarta != null
                && !nomeCarta.trim().isEmpty()
                && !"null".equalsIgnoreCase(nomeCarta.trim());
    }

    private void garantirTamanhoTela() {
        if (TamanhoUI.width > 0 && TamanhoUI.height > 0) {
            return;
        }

        DisplayMetrics displayMetrics = new DisplayMetrics();
        getWindowManager().getDefaultDisplay().getRealMetrics(displayMetrics);
        TamanhoUI.displayMetrics = displayMetrics;
        TamanhoUI.calcularCartas(displayMetrics.widthPixels, displayMetrics.heightPixels);
    }

    // ===================== Modo dev: gatilho de animação por adb =====================
    // adb shell am broadcast -a com.games.herti.DEV_ANIM --es carta carta_clava --ei variante 1
    private android.content.BroadcastReceiver receptorDevAnim;

    private void registrarReceptorDevAnim() {
        if (receptorDevAnim != null || !com.games.herti.Ferramentas.Progresso.modoDev()) return;
        receptorDevAnim = new android.content.BroadcastReceiver() {
            @Override
            public void onReceive(android.content.Context context, android.content.Intent intent) {
                String carta = intent.getStringExtra("carta");
                int variante = intent.getIntExtra("variante", 0);
                if (carta == null || gameController == null) return;
                com.games.herti.Ferramentas.VariacoesDano.definirSomente(carta, variante);
                boolean ok = gameController.devTestarCarta(carta);
                android.util.Log.i("HertiDevAnim", "carta=" + carta + " variante=" + variante + " ok=" + ok);
                // "depois": outra carta jogada em seguida (ex.: Colmeia + Clava para soltar as abelhas).
                String depois = intent.getStringExtra("depois");
                if (depois != null) jogarDepoisDev(depois, 0);
            }
        };
        androidx.core.content.ContextCompat.registerReceiver(this, receptorDevAnim,
                new android.content.IntentFilter("com.games.herti.DEV_ANIM"),
                androidx.core.content.ContextCompat.RECEIVER_EXPORTED);
    }

    private void jogarDepoisDev(String carta, int tentativa) {
        if (tentativa > 30 || gameController == null) return;
        new android.os.Handler(android.os.Looper.getMainLooper()).postDelayed(() -> {
            if (gameController == null) return;
            if (!gameController.devTestarCarta(carta)) {
                jogarDepoisDev(carta, tentativa + 1);
            } else {
                android.util.Log.i("HertiDevAnim", "depois=" + carta + " ok=true");
            }
        }, com.games.herti.Ferramentas.RelogioAnim.ms(tentativa == 0 ? 900L : 300L));
    }

    @Override
    protected void onResume() {
        super.onResume();
        registrarReceptorDevAnim();
        Sons.iniciar(this);
        if (viewResultado == null || viewResultado.getVisibility() != View.VISIBLE) {
            Sons.tocarMusica(this, Sons.musicaPartida(this));
        }
    }

    @Override
    protected void onPause() {
        super.onPause();
        Sons.pausarMusica();
    }

    @Override
    protected void onDestroy() {
        if (receptorDevAnim != null) {
            try {
                unregisterReceiver(receptorDevAnim);
            } catch (IllegalArgumentException ignorado) {
            }
            receptorDevAnim = null;
        }
        if (modoSobrevivencia) {
            com.games.herti.GameController.ModoSobrevivencia.encerrar();
        }
        pararAnimacaoLojaDisponivel();
        atualizarAnelTurnoHud(false);
        if (gameController != null) {
            gameController.parar();
        }
        if (animacao != null) {
            animacao.pararMovimentoBotParado(inimigos);
            animacao.pararMovimentoBotParado(heroiJogador);
        }
        if (Animacao.aoMudarStatusJogador != null) Animacao.aoMudarStatusJogador = null;
        super.onDestroy();
    }
}
