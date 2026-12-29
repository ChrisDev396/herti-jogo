package com.games.herti.Fragment;

import android.content.Intent;
import android.app.Activity;
import android.graphics.ColorMatrix;
import android.graphics.ColorMatrixColorFilter;
import android.graphics.Typeface;
import android.graphics.drawable.Drawable;
import android.os.Bundle;
import android.util.TypedValue;
import android.view.LayoutInflater;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewTreeObserver;
import android.view.ViewGroup;
import android.graphics.drawable.GradientDrawable;
import android.view.Gravity;
import android.view.ViewOutlineProvider;
import android.widget.Button;
import android.widget.FrameLayout;
import android.widget.HorizontalScrollView;
import android.widget.CheckBox;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.constraintlayout.widget.ConstraintLayout;
import androidx.core.content.ContextCompat;
import androidx.core.content.res.ResourcesCompat;
import androidx.core.widget.TextViewCompat;
import androidx.fragment.app.Fragment;

import com.games.herti.Baralho;
import com.games.herti.Ferramentas.EstiloUI;
import com.games.herti.Ferramentas.Animacao;
import com.games.herti.Ferramentas.ConfiguracoesUsuario;
import com.games.herti.Ferramentas.FonteIdioma;
import com.games.herti.Ferramentas.SharedPrefUtil;
import com.games.herti.Ferramentas.Suporte;
import com.games.herti.Ferramentas.TamanhoUI;
import com.games.herti.Ferramentas.Textos;
import com.games.herti.GameController.CartaBase;
import com.games.herti.GameController.EncontroNivel;
import com.games.herti.GameController.GerenciadorNivelBot;
import com.games.herti.MenuActivity;
import com.games.herti.R;
import com.games.herti.SalaNovoModoActivity;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Random;

public class HomeFragment extends Fragment {
    private Button btnJogar;
    private TextView txtTipoNormal;
    private TextView txtTipoDuelo;
    private View viewBau;
    private View view;
    private Button btnAbrirBau;
    private Button btnFecharBau;
    private ImageView imgCaixaPrimaria;
    private LinearLayout viewPrincipal;
    private View viewCaixaPrimaria;
    private ImageView imgPack;
    private TextView txtCaixaPrimaria;
    private TextView txtCaixaTitulo;

    private ConstraintLayout viewItemDrop;

    private ConstraintLayout viewItemDrop1;
    private ConstraintLayout viewItemDrop2;
    private ConstraintLayout viewItemDrop3;
    private CheckBox chkFase;
    private CheckBox chkSobrevivencia;

    private boolean packIndex = false;
    private View viewModoGuardioes;
    private View viewModoCaos;
    private LinearLayout viewCartasDeck;
    private TextView txtAbaCampanha;
    private TextView txtAbaSobrevivencia;
    private TextView txtDeckNome;
    /** Abas Campanha/Sobrevivência ocultas por enquanto: só a Campanha fica ativa. Mude para true para reativar. */
    private static final boolean MODO_SOBREVIVENCIA_DISPONIVEL = true;
    private static final String TAG_ESCOLHA_DECK = "escolha_deck";
    /** Com a escolha de deck aberta, o Voltar fecha a janela em vez de sair do menu. */
    private final androidx.activity.OnBackPressedCallback voltarFechaEscolhaDeck =
            new androidx.activity.OnBackPressedCallback(false) {
                @Override
                public void handleOnBackPressed() {
                    View overlay = view != null ? view.findViewWithTag(TAG_ESCOLHA_DECK) : null;
                    if (overlay != null) {
                        fecharEscolhaDeck(overlay);
                    } else {
                        setEnabled(false);
                    }
                }
            };
    private View viewSeletorDeck;
    private View viewGeral;
    private FrameLayout viewSeletorFases;
    private HorizontalScrollView scrollFases;
    // Geometria do carrossel montado e a fase destacada nele (para trocar o destaque sem remontar).
    private int larguraCartaFase, alturaCartaFase, espacoCartaFase, faseDestacadaCarrossel;
    private int larguraSeletorConstruido;
    private int alturaSeletorConstruido;

    Animacao animacao;
    int res;

    String[] item = null;
    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        // Inflate the layout for this fragment
        view = inflater.inflate(R.layout.fragment_menu, container, false);
        TamanhoUI.aplicarLayout(view);

        getUI();

        getClicks();
        requireActivity().getOnBackPressedDispatcher().addCallback(getViewLifecycleOwner(), voltarFechaEscolhaDeck);

        logicasEspeciais();

        return view;
    }

    @Override
    public void onResume() {
        super.onResume();
        if (view != null) {
            logicasEspeciais();
            criarSeletorFases(true);
            atualizarBotoesOferta();
            atualizarBotaoRanking(isModoFlorestaCaos());
        }
    }

    private void getUI() {
        animacao = new Animacao();
        animacao.viewCP = view.findViewById(R.id.viewCP);

        imgCaixaPrimaria = view.findViewById(R.id.imgCaixaPrimaria);
        viewCaixaPrimaria = view.findViewById(R.id.viewCaixaPrimaria);
        txtCaixaPrimaria = view.findViewById(R.id.txtCaixaPrimaria);
        txtCaixaTitulo = view.findViewById(R.id.txtCaixaTitulo);
        viewBau = view.findViewById(R.id.viewBau);
        btnAbrirBau = view.findViewById(R.id.btnAbrirBau);
        btnFecharBau = view.findViewById(R.id.btnFecharBau);
        btnJogar = view.findViewById(R.id.btnJogar);
        viewPrincipal = view.findViewById(R.id.viewPrincipal);
        chkFase = view.findViewById(R.id.chkFase);
        chkSobrevivencia = view.findViewById(R.id.chkSobrevivencia);

        viewItemDrop = view.findViewById(R.id.viewItemDrop);
        viewItemDrop1 = view.findViewById(R.id.viewItemDrop1);
        viewItemDrop2 = view.findViewById(R.id.viewItemDrop2);
        viewItemDrop3 = view.findViewById(R.id.viewItemDrop3);

        imgPack = view.findViewById(R.id.imgPack);

        viewModoGuardioes = view.findViewById(R.id.viewInfoFase);
        viewModoCaos = view.findViewById(R.id.viewInfoSobrevivencia);
        viewCartasDeck = view.findViewById(R.id.viewCartasDeck);
        txtDeckNome = view.findViewById(R.id.txtDeckNome);
        viewSeletorDeck = view.findViewById(R.id.viewSeletorDeck);
        txtAbaCampanha = view.findViewById(R.id.txtAbaCampanha);
        txtAbaSobrevivencia = view.findViewById(R.id.txtAbaSobrevivencia);
        txtTipoNormal = view.findViewById(R.id.txtTipoNormal);
        txtTipoDuelo = view.findViewById(R.id.txtTipoDuelo);
        if (!MODO_SOBREVIVENCIA_DISPONIVEL) {
            view.findViewById(R.id.viewAbasModo).setVisibility(View.GONE);
            SharedPrefUtil.saveBoolean(requireContext(), SharedPrefUtil.PREF_MODO_FLORESTA_CAOS, false);
        }
        viewGeral = view.findViewById(R.id.viewGeral);
        viewSeletorFases = view.findViewById(R.id.viewSeletorFases);
        configurarResponsividade();

    }

    private void visualizarBau(int res) {
        viewBau.setVisibility(View.VISIBLE);

        imgPack.setImageResource(res);
        imgPack.setVisibility(View.VISIBLE);

        viewItemDrop.removeAllViews();
        viewItemDrop.setVisibility(View.GONE);

        animacao.viewCP.setVisibility(View.GONE);

        if (packIndex){
            viewItemDrop1.addView(criarCartaPreview("carta_pocao", true));
            viewItemDrop2.addView(criarCartaPreview("minion2", true));
            viewItemDrop3.addView(criarCartaPreview("dalcur", true));
        }
        else{
            viewItemDrop1.addView(criarCartaPreview("carta_pocao", true));
            viewItemDrop2.addView(criarCartaPreview("minion2", true));
            viewItemDrop3.addView(criarCartaPreview("dalcur", true));
        }
    }

    private ConstraintLayout criarCartaPreview(String nomeCarta, boolean itemInfoDrop) {
        ConstraintLayout.LayoutParams params = TamanhoUI.getParamsCartaPreview(itemInfoDrop, requireContext());
        CartaBase cartaBase = Suporte.criarCarta(
                nomeCarta,
                requireContext(),
                params,
                params,
                Suporte.ModoCarta.PADRAO
        );

        return (ConstraintLayout) cartaBase.view(CartaBase.VIEW_CARTA);
    }

    private void getClicks() {
        viewCaixaPrimaria.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                btnAbrirBau.setVisibility(View.VISIBLE);
                if(ConfiguracoesUsuario.caixaPrimaria < 1){
                    btnAbrirBau.setVisibility(View.GONE);
                }
                packIndex = true;
                visualizarBau(R.drawable.bau);

            }
        });

        btnAbrirBau.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {

                btnAbrirBau.setVisibility(View.INVISIBLE);
                abrirBau();
            }
        });
        btnFecharBau.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                viewBau.setVisibility(View.GONE);
            }
        });
        configurarBotaoResetar();
        chkFase.setOnClickListener(v -> selecionarModoJogo(false));
        chkSobrevivencia.setOnClickListener(v -> selecionarModoJogo(true));
        viewModoGuardioes.setOnClickListener(v -> selecionarModoJogo(false));
        viewModoCaos.setOnClickListener(v -> selecionarModoJogo(true));

        btnJogar.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                Activity activity = getActivity();
                if (activity == null) return;
                // A partida só começa com o deck completo (8 cartas); senão vai para a Coleção.
                if (Baralho.contarCartas(getDeckSelecionado()) < Baralho.MAX_CARTAS_DECK) {
                    if (activity instanceof com.games.herti.MenuActivity) {
                        ((com.games.herti.MenuActivity) activity).abrirDeckComAlertaSlotsVazios();
                    } else {
                        Suporte.mensagem(activity, Textos.t(Textos.DECK_INCOMPLETO, Baralho.MAX_CARTAS_DECK));
                    }
                    return;
                }
                ViewGroup raiz = activity.findViewById(android.R.id.content);
                com.games.herti.Ferramentas.PortalTransicao.abrir(raiz, () -> {
                    if (!isAdded() || activity.isFinishing()) return;
                    Intent intent = new Intent(activity, SalaNovoModoActivity.class);
                    intent.putExtra(com.games.herti.Ferramentas.PortalTransicao.EXTRA_PORTAL, true);
                    // A sobrevivência nova substitui a antiga "Floresta do Caos" (waves).
                    intent.putExtra(SalaNovoModoActivity.EXTRA_MODO_FLORESTA_CAOS, false);
                    intent.putExtra(SalaNovoModoActivity.EXTRA_MODO_SOBREVIVENCIA, isModoFlorestaCaos());
                    intent.putExtra(SalaNovoModoActivity.EXTRA_MODO_DUELO, isModoDuelo());
                    // Primeira vez: o tutorial vem antes e segue direto para esta partida.
                    intent.putExtra(SalaNovoModoActivity.EXTRA_TUTORIAL,
                            !SharedPrefUtil.loadBoolean(activity, SharedPrefUtil.PREF_TUTORIAL_FEITO, false));
                    startActivityForResult(intent, 111);
                    activity.overridePendingTransition(0, 0);
                });
            }
        });

        configurarBotoesOferta();

        // Sem heróis para escolher: o painel só mostra o deck (montado na aba Coleção).
        viewSeletorDeck.setClickable(false);
        View imgTrocarDeck = view.findViewById(R.id.imgTrocarDeck);
        if (imgTrocarDeck != null) imgTrocarDeck.setVisibility(View.GONE);
        txtAbaCampanha.setOnClickListener(v -> trocarModo(false));
        txtAbaSobrevivencia.setOnClickListener(v -> trocarModo(true));
        // Sem modo Duelo: as abas Normal/Duelo não aparecem mais.
        View viewAbasTipoJogo = view.findViewById(R.id.viewAbasTipoJogo);
        if (viewAbasTipoJogo != null) viewAbasTipoJogo.setVisibility(View.GONE);
    }

    private void retornarViews(){
        btnFecharBau.setVisibility(View.VISIBLE);
        logicasEspeciais();
    }

    private void abrirBau(){
        btnAbrirBau.setVisibility(View.GONE);
        btnFecharBau.setVisibility(View.GONE);

        Random randomGenerator = new Random();

        String[][] pack = packIndex ? Baralho.pack1 : Baralho.pack2;
        String caixaDb = packIndex ? ConfiguracoesUsuario.caixaPrimariaDb : ConfiguracoesUsuario.caixaDoHeroiDb;

        String[] item;

        while (true) {
            int random = randomGenerator.nextInt(400);

            if (random == 0) {
                item = pack[0];
            } else if (random < 5) {
                item = pack[1];
            } else if (random < 25) {
                item = pack[2];
            } else {
                item = null; // CP
            }

            // se for CP, aceita
            if (item == null) break;

            // se NÃO possui a carta, aceita
            if (!ConfiguracoesUsuario.cartas.contains(item[0])) break;

            // senão, repete o loop (reroll)
        }

        if (item != null) {
            String cartaId = item[0];
            String cartaDesbloqueada = item[1];

            ConfiguracoesUsuario.abrirCaixa(cartaId, caixaDb, () ->
                    animacao.animAbrirBau(imgPack, viewItemDrop, cartaDesbloqueada, this::retornarViews));
        }
        else {
            ConfiguracoesUsuario.salvarCP(100, caixaDb,() ->
                    animacao.animAbrirBau(imgPack, viewItemDrop, null, this::retornarViews));
        }
    }

    public void logicasEspeciais() {

        btnJogar.setText(Textos.t(Textos.HOME_JOGAR));
        chkFase.setText(Textos.t(Textos.HOME_FASE));
        chkSobrevivencia.setText(Textos.t(Textos.HOME_SOBREVIVENCIA));

        txtCaixaTitulo.setText(Textos.t(Textos.HOME_CAIXA_CONTEM));
        btnAbrirBau.setText(Textos.t(Textos.HOME_ABRIR));
        btnFecharBau.setText(Textos.t(Textos.HOME_FECHAR));

        txtCaixaPrimaria.setText(ConfiguracoesUsuario.caixaPrimaria + "x");

        ColorMatrix colorMatrix = new ColorMatrix();
        colorMatrix.setSaturation(0);
        ColorMatrixColorFilter filter = new ColorMatrixColorFilter(colorMatrix);

        if (ConfiguracoesUsuario.caixaPrimaria < 1) {
            imgCaixaPrimaria.setColorFilter(filter);
        }

        atualizarModoJogoSelecionado();
        atualizarTipoJogo();
        atualizarSeletorDeck();
        FonteIdioma.aplicarFonteSistemaQuandoNecessario(view);
    }

    private int getDp(float valor) {
        return TamanhoUI.px(requireContext(), valor);
    }

    // ===================== Layout responsivo =====================

    private void configurarResponsividade() {
        if (viewGeral != null) {
            viewGeral.addOnLayoutChangeListener((v, l, t, r, b, ol, ot, or, ob) -> {
                if ((r - l) != (or - ol) || (b - t) != (ob - ot)) {
                    v.post(this::ajustarLayoutResponsivo);
                }
            });
        }

        if (viewSeletorFases != null) {
            viewSeletorFases.addOnLayoutChangeListener((v, l, t, r, b, ol, ot, or, ob) -> {
                int largura = r - l;
                int altura = b - t;
                if (largura > 0 && altura > 0
                        && (largura != larguraSeletorConstruido || altura != alturaSeletorConstruido)) {
                    boolean primeiraVez = larguraSeletorConstruido == 0;
                    v.post(() -> criarSeletorFases(primeiraVez));
                }
            });
        }
    }

    /** Limita a largura do Jogar e do seletor de deck em tablets. */
    private void ajustarLayoutResponsivo() {
        if (!isAdded() || viewGeral == null || btnJogar == null) {
            return;
        }

        int larguraTotal = viewGeral.getWidth();
        if (larguraTotal <= 0) {
            return;
        }

        int paddingInferior = getDp(14);
        if (viewGeral.getPaddingBottom() != paddingInferior) {
            viewGeral.setPadding(viewGeral.getPaddingLeft(), viewGeral.getPaddingTop(),
                    viewGeral.getPaddingRight(), paddingInferior);
        }

        int larguraUtil = Math.max(1, larguraTotal - (2 * getDp(16)));
        int larguraBotao = Math.min(larguraUtil, getDp(400));
        for (View item : new View[]{btnJogar}) {
            if (item == null) continue;
            ConstraintLayout.LayoutParams params = (ConstraintLayout.LayoutParams) item.getLayoutParams();
            if (params.width != larguraBotao) {
                params.width = larguraBotao;
                item.setLayoutParams(params);
            }
        }
    }

    // ===================== Ofertas: Premium e Starter Pack =====================

    /** O Starter Pack abre sozinho uma vez a cada vez que o app é aberto (enquanto não for comprado). */
    private static boolean vezDoStarterPackJaPassou = false;

    private void configurarBotoesOferta() {
        View btnPremium = view.findViewById(R.id.btnPremium);
        View btnStarter = view.findViewById(R.id.btnStarterPack);
        if (btnPremium == null || btnStarter == null) return;
        ((TextView) view.findViewById(R.id.txtBotaoPremium)).setText(Textos.t(Textos.OFERTA_PREMIUM));
        ((TextView) view.findViewById(R.id.txtBotaoStarterPack)).setText(Textos.t(Textos.OFERTA_STARTER));
        btnPremium.setOnClickListener(v -> {
            if (requireActivity() instanceof com.games.herti.MenuActivity) {
                ((com.games.herti.MenuActivity) requireActivity()).abrirPremium(this::atualizarBotoesOferta);
            }
        });
        btnStarter.setOnClickListener(v -> abrirStarterPack());
        View btnRanking = view.findViewById(R.id.btnRanking);
        if (btnRanking != null) {
            montarBotaoRanking();
            btnRanking.setOnClickListener(v -> {
                if (requireActivity() instanceof com.games.herti.MenuActivity) {
                    ((com.games.herti.MenuActivity) requireActivity()).abrirRanking();
                }
            });
        }
        atualizarBotoesOferta();
        // A vez do popup é só a primeira tela depois de abrir o app, mesmo que ele não apareça (modo dev
        // ligado ou já comprado): senão ele abriria depois, ao voltar da Coleção com o modo dev desligado.
        boolean primeiraTelaDaAbertura = !vezDoStarterPackJaPassou;
        vezDoStarterPackJaPassou = true;
        if (primeiraTelaDaAbertura && !com.games.herti.Ferramentas.Progresso.starterPackComprado()
                && !com.games.herti.Ferramentas.Progresso.modoDev()) {
            btnStarter.postDelayed(() -> {
                if (isAdded() && !isHidden()) abrirStarterPack();
            }, 700);
        }
    }

    private void abrirStarterPack() {
        if (!isAdded() || !(requireActivity() instanceof com.games.herti.MenuActivity)) return;
        ((com.games.herti.MenuActivity) requireActivity()).abrirStarterPack(this::atualizarBotoesOferta);
    }

    /**
     * Depois de comprado, o botão do Starter Pack some. O Premium tem dois estados: ativo (coroa fixa,
     * aro forte) e inativo (aro normal); nos dois só a coroa, sem animação.
     */
    private void atualizarBotoesOferta() {
        if (view == null) return;
        View btnStarter = view.findViewById(R.id.btnStarterPack);
        if (btnStarter != null) {
            btnStarter.setVisibility(com.games.herti.Ferramentas.Progresso.starterPackComprado() ? View.GONE : View.VISIBLE);
        }
        View fundo = view.findViewById(R.id.viewIconePremium);
        View coroa = view.findViewById(R.id.imgPremiumCoroa);
        View semAnuncio = view.findViewById(R.id.imgPremiumSemAnuncio);
        if (fundo == null || coroa == null || semAnuncio == null) return;
        boolean premium = com.games.herti.Ferramentas.Progresso.isPremium();
        fundo.setBackgroundResource(premium ? R.drawable.bg_botao_oferta_ativo : R.drawable.bg_botao_oferta);
        // Só a coroa, parada (sem alternar com o "sem anúncios").
        coroa.setAlpha(1f);
        coroa.setScaleX(1f);
        coroa.setScaleY(1f);
        semAnuncio.setVisibility(View.GONE);
    }

    // ===================== Resetar progresso =====================

    private void configurarBotaoResetar() {
        TextView btn = view.findViewById(R.id.btnResetarProgresso);
        if (btn == null) return;
        // O reset foi para Configurações > Desenvolvedor (só no build de teste).
        btn.setVisibility(View.GONE);
    }

    private void confirmarResetarProgresso() {
        new android.app.AlertDialog.Builder(requireContext(),
                android.R.style.Theme_DeviceDefault_Dialog_Alert)
                .setTitle(Textos.t(Textos.HOME_RESETAR))
                .setMessage(Textos.t(Textos.HOME_RESETAR_CONFIRMAR))
                .setNegativeButton(Textos.t(Textos.HOME_RESETAR_NAO), null)
                .setPositiveButton(Textos.t(Textos.HOME_RESETAR_SIM), (d, w) -> resetarProgresso())
                .show();
    }

    private void resetarProgresso() {
        if (!isAdded()) return;
        GerenciadorNivelBot.resetarFases(requireContext());
        com.games.herti.Ferramentas.Progresso.resetarCartas();
        requireActivity().recreate();
    }

    // ===================== Fases =====================

    /** Carrossel com uma carta por fase (cada fase tem um único nível). */
    /** Tamanho das cartas de fase (Campanha); o banner de Sobrevivência usa o mesmo. */
    private int[] getTamanhoCartaFase(int larguraArea, int alturaArea) {
        float proporcao = 0.68f;
        int folgaVertical = getDp(6);
        int alturaCarta = Math.max(getDp(120), alturaArea - (2 * folgaVertical));
        int larguraCarta = Math.round(alturaCarta * proporcao);
        // Limita a ~42% da largura para mostrar parte da próxima carta (indica rolagem).
        int larguraMaxima = Math.min(getDp(230), Math.round(larguraArea * 0.42f));
        larguraCarta = Math.max(getDp(92), Math.min(larguraMaxima, larguraCarta));
        // Com a largura limitada, a carta pode ficar um pouco mais alta para ocupar o espaço.
        alturaCarta = Math.min(alturaCarta, Math.round(larguraCarta / 0.58f));
        return new int[]{larguraCarta, alturaCarta};
    }

    private void criarSeletorFases(boolean focarSelecao) {
        criarSeletorFasesInterno(focarSelecao);
    }

    /** Depois das moedas da vitória: rola do minion derrotado até a fase selecionada. */
    public void avancarParaFaseSelecionada() {
        if (isAdded() && view != null) {
            trocarFaseDestacada(GerenciadorNivelBot.getNivelSelecionado(requireContext()));
        }
    }

    /**
     * Move o destaque para outra fase sem remontar o carrossel: troca só as duas cartas
     * afetadas e desliza até a nova. Remontar tudo travava um quadro (~120 ms), a rolagem
     * começava já adiantada e parecia uma piscada seguida de um pulo.
     */
    private void trocarFaseDestacada(int novaFase) {
        HorizontalScrollView scroll = scrollFases;
        if (scroll == null || scroll.getChildCount() == 0 || !(scroll.getChildAt(0) instanceof LinearLayout)
                || larguraCartaFase <= 0) {
            criarSeletorFases(false);
            return;
        }
        LinearLayout linha = (LinearLayout) scroll.getChildAt(0);
        int anterior = faseDestacadaCarrossel;
        faseDestacadaCarrossel = novaFase;
        substituirCartaFase(linha, anterior, novaFase);
        if (novaFase != anterior) {
            substituirCartaFase(linha, novaFase, novaFase);
        }
        int alvo = Math.max(0, novaFase - 1) * (larguraCartaFase + espacoCartaFase);
        // Começa a deslizar no próximo quadro, depois que as cartas novas foram desenhadas.
        scroll.postOnAnimation(() -> {
            if (scroll instanceof CarrosselFases) {
                ((CarrosselFases) scroll).animarPara(alvo);
            } else {
                scroll.smoothScrollTo(alvo, 0);
            }
        });
    }

    private void substituirCartaFase(LinearLayout linha, int fase, int selecionada) {
        if (fase < 1 || fase > linha.getChildCount()) {
            return;
        }
        int liberada = GerenciadorNivelBot.getNivelMaximoSelecionavel(requireContext());
        View nova = criarCartaFase(fase, larguraCartaFase, alturaCartaFase, fase == selecionada,
                fase > liberada, GerenciadorNivelBot.faseConcluida(requireContext(), fase));
        ViewGroup.LayoutParams params = linha.getChildAt(fase - 1).getLayoutParams();
        linha.removeViewAt(fase - 1);
        linha.addView(nova, fase - 1, params);
    }

    private void criarSeletorFasesInterno(boolean focarSelecaoPedido) {
        boolean focarInstantaneo = focarSelecaoPedido;
        if (!isAdded() || viewSeletorFases == null) {
            return;
        }

        int larguraArea = viewSeletorFases.getWidth();
        int alturaArea = viewSeletorFases.getHeight();
        if (larguraArea <= 0 || alturaArea <= 0) {
            return;
        }
        larguraSeletorConstruido = larguraArea;
        alturaSeletorConstruido = alturaArea;

        int posicaoAnterior = scrollFases != null ? scrollFases.getScrollX() : 0;
        viewSeletorFases.removeAllViews();

        if (isModoFlorestaCaos()) {
            scrollFases = null;
            criarBannerSobrevivencia(larguraArea, alturaArea);
            return;
        }

        int selecionada = GerenciadorNivelBot.getNivelSelecionado(requireContext());
        int liberada = GerenciadorNivelBot.getNivelMaximoSelecionavel(requireContext());
        int total = GerenciadorNivelBot.NIVEL_MAXIMO;
        // Voltando de uma vitória: as moedas saem do minion derrotado, então o carrossel
        // abre nele (destacado) e só avança para a próxima fase depois das moedas.
        int faseMoedas = com.games.herti.Ferramentas.Progresso.getOuroParaAnimar() > 0
                ? com.games.herti.Ferramentas.Progresso.getFaseOuroParaAnimar() : 0;
        if (faseMoedas >= 1 && faseMoedas <= total && faseMoedas != selecionada) {
            selecionada = faseMoedas;
            focarInstantaneo = true;
        }

        int espaco = getDp(12);
        int[] tamanhoCarta = getTamanhoCartaFase(larguraArea, alturaArea);
        int larguraCarta = tamanhoCarta[0];
        int alturaCarta = tamanhoCarta[1];
        // Margem de meia tela: assim qualquer fase (inclusive a primeira e a última)
        // pode ficar no centro quando estiver selecionada.
        int margemLateral = Math.max(getDp(16), (larguraArea - larguraCarta) / 2);

        scrollFases = new CarrosselFases(requireContext(), larguraCarta + espaco, total);
        scrollFases.setHorizontalScrollBarEnabled(false);
        scrollFases.setOverScrollMode(View.OVER_SCROLL_NEVER);
        scrollFases.setFillViewport(true);
        scrollFases.setClipToPadding(false);
        scrollFases.setClipChildren(false);
        scrollFases.setPadding(margemLateral, 0, margemLateral, 0);

        LinearLayout linha = new LinearLayout(requireContext());
        linha.setOrientation(LinearLayout.HORIZONTAL);
        linha.setGravity(Gravity.CENTER);
        linha.setClipChildren(false);
        linha.setClipToPadding(false);
        scrollFases.addView(linha, new FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.WRAP_CONTENT, FrameLayout.LayoutParams.MATCH_PARENT));

        larguraCartaFase = larguraCarta;
        alturaCartaFase = alturaCarta;
        espacoCartaFase = espaco;
        faseDestacadaCarrossel = selecionada;
        for (int fase = 1; fase <= total; fase++) {
            boolean bloqueada = fase > liberada;
            boolean concluida = GerenciadorNivelBot.faseConcluida(requireContext(), fase);
            View carta = criarCartaFase(fase, larguraCarta, alturaCarta,
                    fase == selecionada, bloqueada, concluida);
            LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(larguraCarta, alturaCarta);
            if (fase > 1) {
                params.setMarginStart(espaco);
            }
            linha.addView(carta, params);
        }

        viewSeletorFases.addView(scrollFases, new FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT));

        // Centraliza a fase selecionada. Com margem de meia tela, a posição de rolagem
        // que põe a carta i no centro é exatamente i * (largura + espaço).
        int indiceSelecionado = Math.max(0, Math.min(total - 1, selecionada - 1));
        int alvo = indiceSelecionado * (larguraCarta + espaco);
        HorizontalScrollView scroll = scrollFases;
        boolean focarSelecao = focarInstantaneo;
        Runnable centralizar = () -> {
            if (focarSelecao) {
                scroll.scrollTo(alvo, 0);
            } else {
                scroll.scrollTo(posicaoAnterior, 0);
                // Mesma animação do encaixe do carrossel (o smoothScrollTo era atropelado
                // pelo encaixe agendado no scrollTo acima e pulava direto para a fase).
                if (scroll instanceof CarrosselFases) {
                    ((CarrosselFases) scroll).animarPara(alvo);
                } else {
                    scroll.smoothScrollTo(alvo, 0);
                }
            }
        };
        // Posiciona antes do primeiro desenho (depois do layout, senão a largura é 0 e o scroll
        // é descartado). Rolar num post deixava um quadro do carrossel novo na posição 0,
        // o que aparecia como uma piscada ao tocar numa fase.
        scroll.getViewTreeObserver().addOnPreDrawListener(new ViewTreeObserver.OnPreDrawListener() {
            @Override
            public boolean onPreDraw() {
                if (scroll.getWidth() <= 0) return true;
                ViewTreeObserver observador = scroll.getViewTreeObserver();
                if (observador.isAlive()) observador.removeOnPreDrawListener(this);
                centralizar.run();
                return true;
            }
        });
    }

    /** Carta da fase no carrossel (1 = primeira), ou null se o carrossel não estiver montado. */
    @Nullable
    public View getCartaFase(int fase) {
        if (scrollFases == null || scrollFases.getChildCount() == 0
                || !(scrollFases.getChildAt(0) instanceof ViewGroup)) {
            return null;
        }
        ViewGroup linha = (ViewGroup) scrollFases.getChildAt(0);
        return fase >= 1 && fase <= linha.getChildCount() ? linha.getChildAt(fase - 1) : null;
    }

    /** Rola o carrossel até a carta ficar no centro (usado ao tocar numa fase bloqueada). */
    private void centralizarCartaFase(View carta) {
        HorizontalScrollView scroll = scrollFases;
        if (scroll == null || carta == null || scroll.getWidth() <= 0) {
            return;
        }
        int alvo = carta.getLeft() + carta.getWidth() / 2 + scroll.getPaddingLeft() - scroll.getWidth() / 2;
        scroll.smoothScrollTo(Math.max(0, alvo), 0);
    }

    /** Véu escuro por cima da arte, na cor do estilo, com as opacidades pedidas. */
    private int[] coresVeu(int... alfas) {
        int veu = ContextCompat.getColor(requireContext(), R.color.ui_veu);
        int[] cores = new int[alfas.length];
        for (int i = 0; i < alfas.length; i++) cores[i] = EstiloUI.alfa(veu, alfas[i]);
        return cores;
    }

    private View criarCartaFase(int fase, int largura, int altura,
                                boolean selecionada, boolean bloqueada, boolean concluida) {
        int corOuro = ContextCompat.getColor(requireContext(), R.color.menu_ouro);
        int corCreme = ContextCompat.getColor(requireContext(), R.color.menu_creme);
        int raio = getDp(14);
        int borda = selecionada ? getDp(3) : Math.max(1, getDp(1));

        FrameLayout carta = new FrameLayout(requireContext());
        GradientDrawable fundo = new GradientDrawable();
        fundo.setCornerRadius(raio);
        fundo.setColor(ContextCompat.getColor(requireContext(), R.color.ui_fundo_escuro));
        fundo.setStroke(borda, selecionada ? corOuro
                : bloqueada ? ContextCompat.getColor(requireContext(), R.color.ui_fase_bloqueada)
                : concluida ? EstiloUI.alfa(corOuro, 0x99) : ContextCompat.getColor(requireContext(), R.color.ui_fase_borda));
        carta.setBackground(fundo);
        carta.setPadding(borda, borda, borda, borda);
        carta.setElevation(selecionada ? getDp(10) : getDp(3));
        if (!selecionada) {
            carta.setScaleX(0.94f);
            carta.setScaleY(0.94f);
        }

        // Miolo com cantos arredondados para recortar a arte.
        FrameLayout miolo = new FrameLayout(requireContext());
        GradientDrawable formaMiolo = new GradientDrawable();
        formaMiolo.setCornerRadius(Math.max(0, raio - borda));
        formaMiolo.setColor(ContextCompat.getColor(requireContext(), R.color.ui_fundo_escuro));
        miolo.setBackground(formaMiolo);
        miolo.setOutlineProvider(ViewOutlineProvider.BACKGROUND);
        miolo.setClipToOutline(true);
        carta.addView(miolo, new FrameLayout.LayoutParams(-1, -1));

        ImageView arte = new ImageView(requireContext());
        String guardiao = EncontroNivel.getGuardiaoDaFase(fase);
        int resArte = getResources().getIdentifier(guardiao, "drawable", requireContext().getPackageName());
        com.games.herti.Ferramentas.CacheImagensCartas.aplicarAsync(arte, resArte != 0 ? resArte : R.drawable.minion1);
        arte.setScaleType(ImageView.ScaleType.MATRIX);
        arte.addOnLayoutChangeListener((v, l, t, r, b, ol, ot, or, ob) -> {
            Drawable imagem = arte.getDrawable();
            if (imagem == null || imagem.getIntrinsicWidth() <= 0) {
                return;
            }
            // As cartas têm uma faixa decorativa no topo e na base.
            float margemArte = imagem.getIntrinsicHeight() * .022f;
            float escala = Math.max((float) (r - l) / imagem.getIntrinsicWidth(),
                    (b - t) / (imagem.getIntrinsicHeight() - 2 * margemArte));
            android.graphics.Matrix matriz = new android.graphics.Matrix();
            matriz.setScale(escala, escala);
            matriz.postTranslate(((r - l) - imagem.getIntrinsicWidth() * escala) / 2f, -margemArte * escala);
            arte.setImageMatrix(matriz);
        });
        if (bloqueada) {
            ColorMatrix cinza = new ColorMatrix();
            cinza.setSaturation(0f);
            ColorMatrix escuro = new ColorMatrix();
            escuro.setScale(0.45f, 0.45f, 0.5f, 1f);
            cinza.postConcat(escuro);
            arte.setColorFilter(new ColorMatrixColorFilter(cinza));
        } else if (!selecionada) {
            ColorMatrix suave = new ColorMatrix();
            suave.setScale(0.8f, 0.8f, 0.8f, 1f);
            arte.setColorFilter(new ColorMatrixColorFilter(suave));
        }
        miolo.addView(arte, new FrameLayout.LayoutParams(-1, -1));

        // Degradê para legibilidade do título.
        View scrim = new View(requireContext());
        scrim.setBackground(new GradientDrawable(GradientDrawable.Orientation.BOTTOM_TOP,
                coresVeu(0xF2, 0x99, 0x00)));
        miolo.addView(scrim, new FrameLayout.LayoutParams(-1, Math.round(altura * 0.5f), Gravity.BOTTOM));

        // Número da fase (selo).
        int tamanhoSelo = Math.max(getDp(22), Math.round(largura * 0.2f));
        TextView selo = new TextView(requireContext());
        selo.setText(String.valueOf(fase));
        selo.setGravity(Gravity.CENTER);
        selo.setIncludeFontPadding(false);
        selo.setTypeface(ResourcesCompat.getFont(requireContext(), R.font.lugate_regular), Typeface.BOLD);
        selo.setTextSize(TypedValue.COMPLEX_UNIT_PX, tamanhoSelo * 0.55f);
        selo.setTextColor(bloqueada ? 0xFFB7C3CC : ContextCompat.getColor(requireContext(), R.color.ui_selo_texto));
        GradientDrawable fundoSelo = new GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM,
                bloqueada ? new int[]{0xFF4A5966, 0xFF2A3640} : new int[]{ContextCompat.getColor(requireContext(), R.color.ui_selo_topo),
                            ContextCompat.getColor(requireContext(), R.color.ui_selo_base)});
        fundoSelo.setShape(GradientDrawable.OVAL);
        fundoSelo.setStroke(Math.max(1, getDp(1)), bloqueada ? 0xFF6D7C88 : ContextCompat.getColor(requireContext(), R.color.ui_selo_borda));
        selo.setBackground(fundoSelo);
        // Número de carta: mantém a Lugate em qualquer idioma (a troca de fonte da tela não mexe nele,
        // senão as cartas recriadas ao trocar de fase ficavam com fonte diferente das outras).
        com.games.herti.Ferramentas.Suporte.marcarViewCarta(selo);
        FrameLayout.LayoutParams paramsSelo = new FrameLayout.LayoutParams(tamanhoSelo, tamanhoSelo, Gravity.TOP | Gravity.START);
        paramsSelo.setMargins(getDp(8), getDp(8), 0, 0);
        miolo.addView(selo, paramsSelo);

        // Selo de fase concluída (check dourado).
        if (concluida && !bloqueada) {
            ImageView check = new ImageView(requireContext());
            check.setImageResource(R.drawable.check_on);
            check.setColorFilter(ContextCompat.getColor(requireContext(), R.color.ui_selo_texto), android.graphics.PorterDuff.Mode.SRC_IN);
            GradientDrawable fundoCheck = new GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM,
                    new int[]{ContextCompat.getColor(requireContext(), R.color.ui_selo_topo),
                            ContextCompat.getColor(requireContext(), R.color.ui_selo_base)});
            fundoCheck.setShape(GradientDrawable.OVAL);
            fundoCheck.setStroke(Math.max(1, getDp(1)), ContextCompat.getColor(requireContext(), R.color.ui_selo_borda));
            check.setBackground(fundoCheck);
            int folga = Math.round(tamanhoSelo * 0.2f);
            check.setPadding(folga, folga, folga, folga);
            check.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
            FrameLayout.LayoutParams paramsCheck = new FrameLayout.LayoutParams(
                    tamanhoSelo, tamanhoSelo, Gravity.TOP | Gravity.END);
            paramsCheck.setMargins(0, getDp(8), getDp(8), 0);
            miolo.addView(check, paramsCheck);
        }

        // Cadeado central para fases bloqueadas.
        if (bloqueada) {
            ImageView cadeado = new ImageView(requireContext());
            cadeado.setImageResource(R.drawable.cadeado);
            cadeado.setColorFilter(0xFFDCE3E8, android.graphics.PorterDuff.Mode.SRC_IN);
            cadeado.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
            int tamanhoCadeado = Math.round(largura * 0.3f);
            miolo.addView(cadeado, new FrameLayout.LayoutParams(tamanhoCadeado, tamanhoCadeado, Gravity.CENTER));
        }

        // Título "Fase N".
        TextView titulo = new TextView(requireContext());
        titulo.setText(Textos.t(Textos.HOME_FASE) + " " + fase);
        titulo.setGravity(Gravity.CENTER_HORIZONTAL);
        titulo.setMaxLines(1);
        titulo.setTypeface(ResourcesCompat.getFont(requireContext(), R.font.berkshireswash_regular));
        titulo.setTextSize(TypedValue.COMPLEX_UNIT_PX, largura * 0.15f);
        titulo.setTextColor(bloqueada ? 0xFF9DAAB4 : selecionada ? corOuro : corCreme);
        titulo.setShadowLayer(getDp(3), 0, getDp(1), 0xCC000000);
        FrameLayout.LayoutParams paramsTitulo = new FrameLayout.LayoutParams(-1, -2, Gravity.BOTTOM);
        paramsTitulo.setMargins(getDp(6), 0, getDp(6), Math.round(altura * 0.06f));
        miolo.addView(titulo, paramsTitulo);

        carta.setContentDescription(Textos.t(Textos.HOME_FASE) + " " + fase
                + (bloqueada ? " 🔒" : concluida ? " ★" : ""));
        carta.setOnClickListener(v -> {
            if (bloqueada) {
                // Bloqueada: não seleciona, mas vem para o centro (com o "não" balançando).
                centralizarCartaFase(v);
                Suporte.mensagem(requireContext(), Textos.t(Textos.MAPA_NIVEL_BLOQUEADO));
                v.animate().translationX(getDp(6)).setDuration(60)
                        .withEndAction(() -> v.animate().translationX(-getDp(6)).setDuration(60)
                                .withEndAction(() -> v.animate().translationX(0).setDuration(60).start())
                                .start())
                        .start();
                return;
            }
            if (selecionada) {
                return;
            }
            selecionarModoJogo(false);
            GerenciadorNivelBot.selecionarNivel(requireContext(), fase);
            logicasEspeciais();
            trocarFaseDestacada(fase);
        });
        return carta;
    }

    private void selecionarModoJogo(boolean sobrevivencia) {
        SharedPrefUtil.saveBoolean(requireContext(), SharedPrefUtil.PREF_MODO_FLORESTA_CAOS, sobrevivencia);
        atualizarModoJogoSelecionado();
    }

    private void atualizarModoJogoSelecionado() {
        boolean modoCaos = isModoFlorestaCaos();
        atualizarAbasModo(modoCaos);
        atualizarBotaoRanking(modoCaos);
        chkFase.setChecked(!modoCaos);
        chkSobrevivencia.setChecked(modoCaos);
        if (viewModoGuardioes != null) {
            viewModoGuardioes.setBackgroundResource(!modoCaos ? R.drawable.gradient_raro : 0);
            viewModoGuardioes.setAlpha(modoCaos ? 0.45f : 1f);
        }
        if (viewModoCaos != null) {
            viewModoCaos.setBackgroundResource(modoCaos ? R.drawable.gradient_raro : 0);
            viewModoCaos.setAlpha(modoCaos ? 1f : 0.45f);
        }
    }

    /** Botão do Ranking no formato em uso, com a posição do jogador (pelo recorde da Sobrevivência). */
    private void montarBotaoRanking() {
        if (view == null) return;
        View btnRanking = view.findViewById(R.id.btnRanking);
        if (!(btnRanking instanceof LinearLayout)) return;
        int posicao = com.games.herti.Ferramentas.RankingMock.posicao(
                com.games.herti.GameController.ModoSobrevivencia.getRecorde(requireContext()));
        com.games.herti.Ferramentas.RankingUI.montarBotao((LinearLayout) btnRanking, posicao);
    }

    /** O Ranking (botão entre Premium e Starter Pack) só aparece no modo Sobrevivência. */
    private void atualizarBotaoRanking(boolean sobrevivencia) {
        View btnRanking = view != null ? view.findViewById(R.id.btnRanking) : null;
        if (btnRanking == null) return;
        if (sobrevivencia) montarBotaoRanking();
        boolean visivel = btnRanking.getVisibility() == View.VISIBLE;
        if (visivel == sobrevivencia) return;
        btnRanking.animate().cancel();
        if (sobrevivencia) {
            btnRanking.setVisibility(View.VISIBLE);
            btnRanking.setAlpha(0f);
            btnRanking.setScaleX(0.8f);
            btnRanking.setScaleY(0.8f);
            btnRanking.animate().alpha(1f).scaleX(1f).scaleY(1f).setDuration(180).start();
        } else {
            btnRanking.animate().alpha(0f).scaleX(0.8f).scaleY(0.8f).setDuration(140)
                    .withEndAction(() -> btnRanking.setVisibility(View.GONE)).start();
        }
    }

    private boolean isModoFlorestaCaos() {
        return MODO_SOBREVIVENCIA_DISPONIVEL && SharedPrefUtil.loadBoolean(requireContext(), SharedPrefUtil.PREF_MODO_FLORESTA_CAOS, false);
    }

    // ===================== Tipo de jogo (Normal / Duelo) =====================

    /** Normal: o bot age pelas próprias habilidades. Duelo: herói rival jogando cartas do próprio deck. */
    private boolean isModoDuelo() {
        // O modo Duelo foi removido: toda partida é no modo Normal.
        return false;
    }

    private void selecionarTipoJogo(boolean duelo) {
        SharedPrefUtil.saveBoolean(requireContext(), SharedPrefUtil.PREF_MODO_DUELO, duelo);
        atualizarTipoJogo();
    }

    private void atualizarTipoJogo() {
        if (txtTipoNormal == null || txtTipoDuelo == null) {
            return;
        }
        boolean duelo = isModoDuelo();
        txtTipoNormal.setText(Textos.t(Textos.HOME_TIPO_NORMAL));
        txtTipoDuelo.setText(Textos.t(Textos.HOME_TIPO_DUELO));
        estilizarAbaModo(txtTipoNormal, !duelo);
        estilizarAbaModo(txtTipoDuelo, duelo);
    }

    // ===================== Sobrevivência =====================

    private static final String[] MINIONS_BANNER_SOBREVIVENCIA = {
            "minion1", "minion2", "minion3", "minion4", "minion5", "minion6"
    };

    /** Abas do topo: a ativa fica dourada, a outra apagada. */
    private void atualizarAbasModo(boolean sobrevivencia) {
        if (txtAbaCampanha == null || txtAbaSobrevivencia == null) {
            return;
        }
        txtAbaCampanha.setText(Textos.t(Textos.HOME_CAMPANHA));
        txtAbaSobrevivencia.setText(Textos.t(Textos.HOME_SOBREVIVENCIA));
        estilizarAbaModo(txtAbaCampanha, !sobrevivencia);
        estilizarAbaModo(txtAbaSobrevivencia, sobrevivencia);
    }

    private void estilizarAbaModo(TextView aba, boolean ativa) {
        aba.setBackgroundResource(ativa ? R.drawable.bg_aba_modo_ativa : 0);
        aba.setTextColor(ContextCompat.getColor(requireContext(), ativa ? R.color.ui_texto : R.color.ui_texto_apagado));
        com.games.herti.Ferramentas.PainelMenu.aplicarLosango(aba, ativa);
        aba.setSelected(ativa);
        // O losango fica no lugar de sempre (perto da borda) e o texto vem logo ao lado dele.
        aba.setGravity(Gravity.CENTER_VERTICAL | Gravity.START);
    }

    private void trocarModo(boolean sobrevivencia) {
        if (isModoFlorestaCaos() == sobrevivencia) {
            return;
        }
        selecionarModoJogo(sobrevivencia);
        if (viewSeletorFases != null) {
            viewSeletorFases.animate().alpha(0f).setDuration(110).withEndAction(() -> {
                criarSeletorFases(true);
                viewSeletorFases.animate().alpha(1f).setDuration(160).start();
            }).start();
        }
    }

    /** Modo Sobrevivência: um único banner centralizado, montado com uma fita de cada minion. */
    private void criarBannerSobrevivencia(int larguraArea, int alturaArea) {
        int[] tamanhoCarta = getTamanhoCartaFase(larguraArea, alturaArea);
        int altura = tamanhoCarta[1];
        // Mesma largura do botão Jogar e do painel do baralho (margem de 16dp de cada lado).
        View btnJogarRef = getView() != null ? getView().findViewById(R.id.btnJogar) : null;
        int largura = btnJogarRef != null && btnJogarRef.getWidth() > 0
                ? Math.min(larguraArea, btnJogarRef.getWidth())
                : larguraArea - 2 * getDp(16);

        int corOuro = ContextCompat.getColor(requireContext(), R.color.menu_ouro);
        int raio = getDp(14);
        int borda = getDp(3);

        // Mesma borda da carta de fase selecionada: contorno dourado liso sobre o fundo escuro.
        FrameLayout carta = new FrameLayout(requireContext());
        GradientDrawable fundo = new GradientDrawable();
        fundo.setCornerRadius(raio);
        fundo.setColor(ContextCompat.getColor(requireContext(), R.color.ui_fundo_escuro));
        fundo.setStroke(borda, corOuro);
        carta.setBackground(fundo);
        carta.setPadding(borda, borda, borda, borda);
        carta.setElevation(getDp(10));

        FrameLayout miolo = new FrameLayout(requireContext());
        GradientDrawable formaMiolo = new GradientDrawable();
        formaMiolo.setCornerRadius(raio - borda);
        formaMiolo.setColor(ContextCompat.getColor(requireContext(), R.color.ui_fundo_escuro));
        miolo.setBackground(formaMiolo);
        miolo.setOutlineProvider(ViewOutlineProvider.BACKGROUND);
        miolo.setClipToOutline(true);
        carta.addView(miolo, new FrameLayout.LayoutParams(-1, -1));

        miolo.addView(new FitasMinionsView(requireContext(), MINIONS_BANNER_SOBREVIVENCIA),
                new FrameLayout.LayoutParams(-1, -1));

        // Degradês para leitura do selo (topo) e do título (base).
        View scrimTopo = new View(requireContext());
        scrimTopo.setBackground(new GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM,
                coresVeu(0x99, 0x00)));
        miolo.addView(scrimTopo, new FrameLayout.LayoutParams(-1, Math.round(altura * 0.22f), Gravity.TOP));
        View scrim = new View(requireContext());
        scrim.setBackground(new GradientDrawable(GradientDrawable.Orientation.BOTTOM_TOP,
                coresVeu(0xF2, 0xB3, 0x00)));
        miolo.addView(scrim, new FrameLayout.LayoutParams(-1, Math.round(altura * 0.46f), Gravity.BOTTOM));

        // Selo "∞" no lugar do número da fase.
        int tamanhoSelo = Math.max(getDp(22), Math.round(tamanhoCarta[0] * 0.2f));
        TextView selo = new TextView(requireContext());
        selo.setText("∞");
        selo.setGravity(Gravity.CENTER);
        selo.setIncludeFontPadding(false);
        selo.setTypeface(Typeface.DEFAULT_BOLD);
        selo.setTextSize(TypedValue.COMPLEX_UNIT_PX, tamanhoSelo * 0.62f);
        selo.setTextColor(ContextCompat.getColor(requireContext(), R.color.ui_selo_texto));
        GradientDrawable fundoSelo = new GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM,
                new int[]{ContextCompat.getColor(requireContext(), R.color.ui_selo_topo),
                            ContextCompat.getColor(requireContext(), R.color.ui_selo_base)});
        fundoSelo.setShape(GradientDrawable.OVAL);
        fundoSelo.setStroke(Math.max(1, getDp(1)), ContextCompat.getColor(requireContext(), R.color.ui_selo_borda));
        selo.setBackground(fundoSelo);
        FrameLayout.LayoutParams paramsSelo = new FrameLayout.LayoutParams(tamanhoSelo, tamanhoSelo,
                Gravity.TOP | Gravity.CENTER_HORIZONTAL);
        paramsSelo.topMargin = getDp(10);
        miolo.addView(selo, paramsSelo);

        LinearLayout textos = new LinearLayout(requireContext());
        textos.setOrientation(LinearLayout.VERTICAL);
        textos.setGravity(Gravity.CENTER_HORIZONTAL);

        TextView titulo = new TextView(requireContext());
        titulo.setText(Textos.t(Textos.HOME_SOBREVIVENCIA));
        titulo.setGravity(Gravity.CENTER);
        titulo.setMaxLines(1);
        titulo.setTypeface(ResourcesCompat.getFont(requireContext(), R.font.berkshireswash_regular));
        titulo.setTextColor(corOuro);
        titulo.setShadowLayer(getDp(3), 0, getDp(1), 0xCC000000);
        // "Sobrevivência" é longo: encolhe até caber na largura da carta de fase.
        TextViewCompat.setAutoSizeTextTypeUniformWithConfiguration(titulo,
                Math.max(1, getDp(9)), Math.max(getDp(10), Math.round(tamanhoCarta[0] * 0.15f)), 1,
                TypedValue.COMPLEX_UNIT_PX);
        textos.addView(titulo, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, Math.round(tamanhoCarta[0] * 0.19f)));

        int recorde = com.games.herti.GameController.ModoSobrevivencia.getRecorde(requireContext());
        if (recorde > 0) {
            TextView txtRecorde = new TextView(requireContext());
            txtRecorde.setText(Textos.t(Textos.HOME_RECORDE) + " · " + Textos.t(Textos.HOME_NIVEL).trim() + " " + recorde);
            txtRecorde.setGravity(Gravity.CENTER);
            txtRecorde.setMaxLines(1);
            txtRecorde.setTypeface(FonteIdioma.getTypefaceComFallback(requireContext(),
                    R.font.averiaseriflibre_regular, Typeface.BOLD));
            txtRecorde.setTextSize(TypedValue.COMPLEX_UNIT_PX, tamanhoCarta[0] * 0.075f);
            txtRecorde.setTextColor(ContextCompat.getColor(requireContext(), R.color.menu_creme));
            txtRecorde.setShadowLayer(getDp(2), 0, getDp(1), 0xCC000000);
            textos.addView(txtRecorde);
        }
        FrameLayout.LayoutParams paramsTextos = new FrameLayout.LayoutParams(-1, -2, Gravity.BOTTOM);
        paramsTextos.setMargins(getDp(8), 0, getDp(8), Math.round(altura * 0.06f));
        miolo.addView(textos, paramsTextos);

        carta.setContentDescription(Textos.t(Textos.HOME_SOBREVIVENCIA));
        FonteIdioma.aplicarFonteSistemaQuandoNecessario(textos);
        viewSeletorFases.addView(carta, new FrameLayout.LayoutParams(largura, altura, Gravity.CENTER));
    }

    /**
     * Carrossel das fases: acompanha o dedo livremente e, ao parar, desliza suave até a
     * fase mais próxima do centro. No arremesso, projeta onde a rolagem pararia e já
     * desacelera até a carta mais próxima desse ponto (sem parar e "pular" depois).
     * Com a margem de meia tela, a fase i fica centralizada exatamente em scrollX = i * passo.
     */
    private static class CarrosselFases extends HorizontalScrollView {
        private static final long ESPERA_FIM_ROLAGEM_MS = 80L;
        private final int passo;
        private final int total;
        private boolean dedoNaTela;
        private android.animation.ValueAnimator animacao;
        private final Runnable encaixar = this::encaixarNaFaseMaisProxima;

        CarrosselFases(android.content.Context context, int passo, int total) {
            super(context);
            this.passo = Math.max(1, passo);
            this.total = Math.max(1, total);
        }

        // dispatchTouchEvent vê todos os toques; onTouchEvent não recebe o DOWN quando
        // o toque começa numa carta (clicável), e aí o encaixe disparava no meio do arrasto.
        @Override
        public boolean dispatchTouchEvent(MotionEvent ev) {
            int acao = ev.getActionMasked();
            if (acao == MotionEvent.ACTION_DOWN) {
                dedoNaTela = true;
                cancelarAnimacao();
                removeCallbacks(encaixar);
            }
            boolean consumido = super.dispatchTouchEvent(ev);
            if (acao == MotionEvent.ACTION_UP || acao == MotionEvent.ACTION_CANCEL) {
                dedoNaTela = false;
                // Se não houve arremesso (fling), encaixa a partir de onde o dedo soltou.
                if (animacao == null) {
                    agendarEncaixe();
                }
            }
            return consumido;
        }

        @Override
        public void fling(int velocidadeX) {
            // Projeta o ponto final do arremesso com a mesma física do scroll e anima
            // direto até a fase mais próxima dele.
            android.widget.OverScroller projecao = new android.widget.OverScroller(getContext());
            projecao.fling(getScrollX(), 0, velocidadeX, 0, 0, getRolagemMaxima(), 0, 0);
            int indice = indiceMaisProximo(projecao.getFinalX());
            removeCallbacks(encaixar);
            animarPara(indice * passo);
        }

        @Override
        protected void onScrollChanged(int l, int t, int oldl, int oldt) {
            super.onScrollChanged(l, t, oldl, oldt);
            if (!dedoNaTela && animacao == null) {
                agendarEncaixe();
            }
        }

        private void agendarEncaixe() {
            removeCallbacks(encaixar);
            postDelayed(encaixar, ESPERA_FIM_ROLAGEM_MS);
        }

        private void encaixarNaFaseMaisProxima() {
            if (dedoNaTela || animacao != null) {
                return;
            }
            animarPara(indiceMaisProximo(getScrollX()) * passo);
        }

        private int indiceMaisProximo(int x) {
            return Math.max(0, Math.min(total - 1, Math.round(x / (float) passo)));
        }

        private int getRolagemMaxima() {
            if (getChildCount() == 0) return 0;
            return Math.max(0, getChildAt(0).getWidth() - (getWidth() - getPaddingLeft() - getPaddingRight()));
        }

        /** Desliza até x desacelerando; duração proporcional à distância. */
        private void animarPara(int x) {
            cancelarAnimacao();
            int inicio = getScrollX();
            int distancia = Math.abs(x - inicio);
            if (distancia <= 1) {
                return;
            }
            float densidade = getResources().getDisplayMetrics().density;
            long duracao = Math.max(220L, Math.min(650L, (long) (distancia / densidade * 1.4f)));
            android.animation.ValueAnimator animador = android.animation.ValueAnimator.ofInt(inicio, x);
            animador.setDuration(duracao);
            animador.setInterpolator(new android.view.animation.DecelerateInterpolator(1.6f));
            animador.addUpdateListener(a -> scrollTo((int) a.getAnimatedValue(), 0));
            animador.addListener(new android.animation.AnimatorListenerAdapter() {
                @Override
                public void onAnimationEnd(android.animation.Animator a) {
                    if (animacao == a) animacao = null;
                }

                @Override
                public void onAnimationCancel(android.animation.Animator a) {
                    if (animacao == a) animacao = null;
                }
            });
            animacao = animador;
            animador.start();
        }

        private void cancelarAnimacao() {
            if (animacao != null) {
                android.animation.ValueAnimator atual = animacao;
                animacao = null;
                atual.cancel();
            }
        }

        @Override
        protected void onDetachedFromWindow() {
            removeCallbacks(encaixar);
            cancelarAnimacao();
            super.onDetachedFromWindow();
        }
    }

    /**
     * Arte do banner de Sobrevivência: cada minion vira uma fita diagonal,
     * lado a lado, separadas por filetes dourados.
     */
    private static class FitasMinionsView extends View {
        private final List<android.graphics.Bitmap> artes = new ArrayList<>();
        /** Onde fica o rosto na largura da arte (0 = esquerda, 1 = direita); padrão no centro. */
        private final List<Float> focos = new ArrayList<>();
        private final android.graphics.Paint pintura = new android.graphics.Paint(
                android.graphics.Paint.FILTER_BITMAP_FLAG | android.graphics.Paint.ANTI_ALIAS_FLAG);
        private final android.graphics.Paint filete = new android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG);
        private final android.graphics.Paint sombraFilete = new android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG);
        private final android.graphics.Path caminho = new android.graphics.Path();
        private final android.graphics.Rect origem = new android.graphics.Rect();
        private final android.graphics.RectF destino = new android.graphics.RectF();

        FitasMinionsView(android.content.Context context, String[] minions) {
            super(context);
            android.graphics.BitmapFactory.Options opcoes = new android.graphics.BitmapFactory.Options();
            opcoes.inPreferredConfig = android.graphics.Bitmap.Config.RGB_565;
            for (String minion : minions) {
                int res = context.getResources().getIdentifier(minion, "drawable", context.getPackageName());
                if (res == 0) continue;
                android.graphics.Bitmap arte = android.graphics.BitmapFactory.decodeResource(
                        context.getResources(), res, opcoes);
                if (arte != null) {
                    artes.add(arte);
                    focos.add(focoRosto(minion));
                }
            }
            float densidade = context.getResources().getDisplayMetrics().density;
            // Divisórias discretas: fio dourado fino e meio transparente, com sombra suave.
            filete.setColor(EstiloUI.alfa(EstiloUI.de(getContext()) == EstiloUI.ATUAL ? 0xFFF2C766
                    : ContextCompat.getColor(getContext(), R.color.ui_destaque), 0xB3));
            filete.setStrokeWidth(1f * densidade);
            sombraFilete.setColor(0x55000000);
            sombraFilete.setStrokeWidth(3f * densidade);
            setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_NO);
        }

        /**
         * Rosto do minion de fogo e do de gelo fica à direita do centro da arte. O de madeira é a
         * primeira fita, que passa da borda esquerda do card: o foco vai para a esquerda para o
         * rosto cair no meio da parte visível.
         */
        private static float focoRosto(String minion) {
            switch (minion) {
                case "minion1":
                    return 0.45f;
                case "minion2":
                    return 0.6f;
                case "minion5":
                    return 0.63f;
                default:
                    return 0.5f;
            }
        }

        @Override
        protected void onDraw(android.graphics.Canvas canvas) {
            int total = artes.size();
            float w = getWidth();
            float h = getHeight();
            if (total == 0 || w <= 0 || h <= 0) return;

            float faixa = w / total;
            float inclinacao = faixa * 0.35f;  // deslocamento horizontal entre topo e base
            for (int i = 0; i < total; i++) {
                float esquerdaTopo = i == 0 ? -inclinacao : i * faixa + inclinacao / 2f;
                float esquerdaBase = i == 0 ? -inclinacao : i * faixa - inclinacao / 2f;
                float direitaTopo = i == total - 1 ? w + inclinacao : (i + 1) * faixa + inclinacao / 2f;
                float direitaBase = i == total - 1 ? w + inclinacao : (i + 1) * faixa - inclinacao / 2f;

                caminho.reset();
                caminho.moveTo(esquerdaTopo, 0);
                caminho.lineTo(direitaTopo, 0);
                caminho.lineTo(direitaBase, h);
                caminho.lineTo(esquerdaBase, h);
                caminho.close();

                destino.set(Math.min(esquerdaTopo, esquerdaBase), 0, Math.max(direitaTopo, direitaBase), h);
                android.graphics.Bitmap arte = artes.get(i);
                // Recorte central da arte (sem as faixas decorativas de topo/base da carta).
                int margem = Math.round(arte.getHeight() * 0.022f);
                int alturaUtil = arte.getHeight() - 2 * margem;
                float proporcao = destino.width() / destino.height();
                int larguraOrigem = Math.min(arte.getWidth(), Math.round(alturaUtil * proporcao));
                int alturaOrigem = Math.round(larguraOrigem / proporcao);
                // Centraliza o recorte no rosto, sem sair da arte.
                int x = Math.round(arte.getWidth() * focos.get(i) - larguraOrigem / 2f);
                x = Math.max(0, Math.min(arte.getWidth() - larguraOrigem, x));
                int y = margem + Math.max(0, (alturaUtil - alturaOrigem) / 3);
                origem.set(x, y, x + larguraOrigem, y + alturaOrigem);

                canvas.save();
                canvas.clipPath(caminho);
                canvas.drawBitmap(arte, origem, destino, pintura);
                canvas.restore();
            }

            for (int i = 1; i < total; i++) {
                float xTopo = i * faixa + inclinacao / 2f;
                float xBase = i * faixa - inclinacao / 2f;
                canvas.drawLine(xTopo, 0, xBase, h, sombraFilete);
                canvas.drawLine(xTopo, 0, xBase, h, filete);
            }
        }
    }

    // ===================== Seletor de deck =====================

    /** Decks de heróis ativos e já liberados (Baunica/Veigar exigem a fase 4). */
    private List<String[]> getDecksLiberados() {
        List<String[]> decks = new ArrayList<>();
        for (String[] deck : Baralho.getDecksSelecionaveis()) {
            if (Baralho.heroiLiberado(requireContext(), deck[0])) {
                decks.add(deck);
            }
        }
        if (decks.isEmpty()) {
            decks.add(Arrays.copyOf(Baralho.DECK_PADRAO, Baralho.DECK_PADRAO.length));
        }
        return decks;
    }

    private int getIndiceDeck(List<String[]> decks, String[] deck) {
        for (int i = 0; i < decks.size(); i++) {
            if (decks.get(i)[0].equals(deck[0])) {
                return i;
            }
        }
        return -1;
    }

    /** Deck salvo (o mesmo que a partida carrega), trocado pelo primeiro liberado se for inválido. */
    private String[] getDeckSelecionado() {
        String[] salvo = Baralho.normalizarDeck(SharedPrefUtil.loadStringArray(
                requireContext(), SharedPrefUtil.PREF_BARALHO, Baralho.deck));
        List<String[]> decks = getDecksLiberados();
        return getIndiceDeck(decks, salvo) >= 0 ? salvo : Baralho.trocarHeroi(salvo, decks.get(0)[0]);
    }

    private void salvarDeck(String[] deck) {
        Baralho.deck = Arrays.copyOf(deck, deck.length);
        SharedPrefUtil.saveStringArray(requireContext(), Baralho.deck, SharedPrefUtil.PREF_BARALHO);
    }

    /** Painel abaixo do Jogar: nome do herói e as cartas do deck (uma cópia de cada). */
    private void atualizarSeletorDeck() {
        if (viewSeletorDeck == null) {
            return;
        }

        String[] deck = getDeckSelecionado();
        String[] salvo = SharedPrefUtil.loadStringArray(requireContext(), SharedPrefUtil.PREF_BARALHO, null);
        if (salvo == null || !Arrays.equals(salvo, deck)) {
            salvarDeck(deck);
        } else {
            Baralho.deck = Arrays.copyOf(deck, deck.length);
        }

        txtDeckNome.setText(Textos.t(Textos.DECK_BARALHO));
        viewSeletorDeck.setContentDescription(Textos.t(Textos.DECK_BARALHO));

        if (viewCartasDeck != null) {
            montarCartasDeck(deck);
        }
    }

    /** Cartas do deck, na ordem: herói primeiro, depois as escolhidas na tab Deck. */
    /** Deck que já está desenhado no painel; evita refazer as cartas a cada onResume. */
    private String deckMontado;

    private void montarCartasDeck(String[] deck) {
        StringBuilder talentos = new StringBuilder();
        for (String carta : deck) {
            Baralho.TalentoDados talento = com.games.herti.Ferramentas.Progresso.getTalentoEquipado(carta);
            talentos.append(talento != null ? talento.asset : "-").append(',');
        }
        String assinatura = Arrays.toString(deck) + "|" + talentos + "|" + getResources().getDisplayMetrics().widthPixels;
        if (assinatura.equals(deckMontado) && viewCartasDeck.getChildCount() > 0) {
            return;
        }
        // Sempre os 8 slots do deck (posições 1..8): carta ou espaço vazio.
        List<String> slots = new ArrayList<>();
        List<String> cartas = new ArrayList<>();
        for (int i = 1; i <= Baralho.MAX_CARTAS_DECK; i++) {
            String carta = i < deck.length ? deck[i] : null;
            boolean valida = carta != null && !carta.trim().isEmpty() && !Baralho.isJogador(carta);
            slots.add(valida ? carta : null);
            if (valida) cartas.add(carta);
        }

        // As artes são decodificadas fora da thread principal; o painel é montado quando ficam prontas
        // (decodificar na abertura do menu chegou a travar o app em celular ocupado).
        List<Integer> artes = new ArrayList<>();
        boolean faltaArte = false;
        for (String carta : cartas) {
            int id = com.games.herti.Ferramentas.CacheImagensCartas.resIdCarta(requireContext(), carta);
            artes.add(id);
            if (!com.games.herti.Ferramentas.CacheImagensCartas.emCache(id)) faltaArte = true;
        }
        if (faltaArte) {
            deckMontado = null;
            String[] copia = Arrays.copyOf(deck, deck.length);
            com.games.herti.Ferramentas.CacheImagensCartas.preCarregar(requireContext(), artes, () -> {
                if (isAdded() && viewCartasDeck != null) montarCartasDeck(copia);
            });
            return;
        }
        deckMontado = assinatura;
        viewCartasDeck.removeAllViews();

        int total = slots.size();
        int espaco = getDp(8);
        int divisoria = 0;
        int disponivel = getResources().getDisplayMetrics().widthPixels
                - 2 * getDp(16) - 2 * getDp(14) - divisoria;
        int largura = Math.min(getDp(62), (disponivel - espaco * (total - 1)) / Math.max(1, total));
        int altura = Math.round(largura * 1.456f);

        int indice = 0;
        for (String carta : slots) {
            FrameLayout moldura = new FrameLayout(requireContext());
            moldura.setClipChildren(false);
            moldura.setClipToPadding(false);
            moldura.addView(carta != null ? criarCartaHeroi(carta, largura, altura) : criarSlotVazioDeck(),
                    new FrameLayout.LayoutParams(largura, altura));

            LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(largura, altura);
            if (indice > 0) params.setMarginStart(espaco);
            viewCartasDeck.addView(moldura, params);

            // Filete dourado separando o herói das demais cartas (sem herói, não há filete).
            if (divisoria > 0 && indice == 0 && total > 1) {
                View filete = new View(requireContext());
                filete.setBackground(new GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM,
                        new int[]{EstiloUI.alfa(ContextCompat.getColor(requireContext(), R.color.menu_ouro), 0),
                                EstiloUI.alfa(ContextCompat.getColor(requireContext(), R.color.menu_ouro), 0xCC), EstiloUI.alfa(ContextCompat.getColor(requireContext(), R.color.menu_ouro), 0)}));
                LinearLayout.LayoutParams paramsFilete = new LinearLayout.LayoutParams(
                        Math.max(1, getDp(1)), Math.round(altura * 0.8f));
                paramsFilete.gravity = Gravity.CENTER_VERTICAL;
                paramsFilete.setMargins(divisoria / 2, 0, divisoria / 2 - espaco, 0);
                viewCartasDeck.addView(filete, paramsFilete);
            }
            indice++;
        }
    }

    /** Espaço vazio do deck: contorno tracejado com "+" (mesmo visual da Coleção). */
    private View criarSlotVazioDeck() {
        TextView vazio = new TextView(requireContext());
        vazio.setText("+");
        vazio.setGravity(Gravity.CENTER);
        vazio.setTextSize(android.util.TypedValue.COMPLEX_UNIT_SP, 18);
        vazio.setTextColor(EstiloUI.alfa(ContextCompat.getColor(requireContext(), R.color.ui_destaque), 0x66));
        GradientDrawable fundo = new GradientDrawable();
        fundo.setColor(ContextCompat.getColor(requireContext(), R.color.ui_fundo_item));
        fundo.setCornerRadius(getDp(5));
        fundo.setStroke(Math.max(1, getDp(1.2f)), EstiloUI.alfa(ContextCompat.getColor(requireContext(), R.color.ui_destaque), 0x66), getDp(4), getDp(3));
        vazio.setBackground(fundo);
        vazio.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
        return vazio;
    }

    private View criarCartaHeroi(String heroi, int largura, int altura) {
        ConstraintLayout.LayoutParams params = new ConstraintLayout.LayoutParams(largura, altura);
        CartaBase carta = Suporte.criarCarta(heroi, requireContext(), params, params, Suporte.ModoCarta.DECK);
        Baralho.TalentoDados talento = com.games.herti.Ferramentas.Progresso.getTalentoEquipado(heroi);
        if (talento != null) {
            Suporte.mostrarTalento(carta, talento);
        }
        // Só exibição: a carta tem listeners próprios (Suporte.criarCarta) que engoliriam o toque;
        // este invólucro intercepta e deixa o clique subir para o painel/opção.
        FrameLayout envolucro = new FrameLayout(requireContext()) {
            @Override
            public boolean onInterceptTouchEvent(MotionEvent ev) {
                return true;
            }
        };
        envolucro.addView(carta.view(CartaBase.VIEW_CARTA), new FrameLayout.LayoutParams(largura, altura));
        return envolucro;
    }

    private static final int COLUNAS_ESCOLHA_DECK = 3;

    /** Janela de escolha: os decks em grade, com a carta e o nome de cada herói. */
    private void abrirEscolhaDeck() {
        if (!isAdded() || !(view instanceof ViewGroup) || view.findViewWithTag(TAG_ESCOLHA_DECK) != null) {
            return;
        }
        ViewGroup raiz = (ViewGroup) view;

        FrameLayout overlay = new FrameLayout(requireContext());
        overlay.setTag(TAG_ESCOLHA_DECK);
        overlay.setBackgroundColor(0xD905080C);
        overlay.setClickable(true);
        overlay.setElevation(getDp(20));

        int larguraPainel = Math.min(raiz.getWidth() - 2 * getDp(16), getDp(440));
        int padding = getDp(15);
        LinearLayout painel = com.games.herti.Ferramentas.PainelMenu.criar(
                requireContext(), Textos.t(Textos.HOME_ESCOLHA_DECK));
        LinearLayout conteudo = com.games.herti.Ferramentas.PainelMenu.conteudo(painel);
        overlay.addView(painel, new FrameLayout.LayoutParams(larguraPainel,
                FrameLayout.LayoutParams.WRAP_CONTENT, Gravity.CENTER));

        List<String[]> decks = Baralho.getDecksSelecionaveis();
        String heroiAtual = getDeckSelecionado()[0];
        int espaco = getDp(10);
        // Grade de até 3 colunas: com muitos heróis as cartas não ficam minúsculas.
        int colunas = Math.max(1, Math.min(COLUNAS_ESCOLHA_DECK, decks.size()));
        int larguraOpcao = (larguraPainel - 2 * padding - getDp(2) - (colunas - 1) * espaco) / colunas;
        int larguraCarta = larguraOpcao - 2 * getDp(8);
        int alturaCarta = Math.round(larguraCarta * 1.456f);

        LinearLayout linha = null;
        for (int i = 0; i < decks.size(); i++) {
            if (i % colunas == 0) {
                linha = new LinearLayout(requireContext());
                linha.setOrientation(LinearLayout.HORIZONTAL);
                LinearLayout.LayoutParams paramsLinha = new LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
                if (i > 0) paramsLinha.topMargin = espaco;
                conteudo.addView(linha, paramsLinha);
            }
            String[] deck = decks.get(i);
            boolean liberado = Baralho.heroiLiberado(requireContext(), deck[0]);
            boolean selecionado = deck[0].equals(heroiAtual);
            View opcao = criarOpcaoDeck(deck[0], larguraCarta, alturaCarta, selecionado, liberado);
            opcao.setOnClickListener(v -> {
                if (!liberado) {
                    Suporte.mensagem(requireContext(), Textos.t(Textos.MAPA_NIVEL_BLOQUEADO));
                    return;
                }
                // Troca só o herói: as genéricas escolhidas na tab Deck continuam.
                salvarDeck(Baralho.trocarHeroi(getDeckSelecionado(), deck[0]));
                atualizarSeletorDeck();
                fecharEscolhaDeck(overlay);
            });
            opcao.setOnLongClickListener(v -> {
                if (getActivity() instanceof MenuActivity) {
                    ((MenuActivity) getActivity()).exibirCartaDetalhe(deck[0]);
                }
                return true;
            });
            LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(0,
                    LinearLayout.LayoutParams.WRAP_CONTENT, 1f);
            if (i % colunas > 0) params.setMarginStart(espaco);
            linha.addView(opcao, params);
        }
        // Completa a última linha para as opções manterem a mesma largura.
        int sobra = decks.size() % colunas;
        for (int i = sobra == 0 ? colunas : sobra; i < colunas && linha != null; i++) {
            LinearLayout.LayoutParams vazio = new LinearLayout.LayoutParams(0, 1, 1f);
            vazio.setMarginStart(espaco);
            linha.addView(new View(requireContext()), vazio);
        }

        TextView fechar = com.games.herti.Ferramentas.PainelMenu.criarRodape(
                requireContext(), Textos.t(Textos.HOME_FECHAR));
        fechar.setOnClickListener(v -> fecharEscolhaDeck(overlay));
        conteudo.addView(fechar, com.games.herti.Ferramentas.PainelMenu.paramsRodape(requireContext()));

        overlay.setOnClickListener(v -> fecharEscolhaDeck(overlay));
        FonteIdioma.aplicarFonteSistemaQuandoNecessario(overlay);
        raiz.addView(overlay, new FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT));

        voltarFechaEscolhaDeck.setEnabled(true);
        overlay.setAlpha(0f);
        painel.setScaleX(0.92f);
        painel.setScaleY(0.92f);
        overlay.animate().alpha(1f).setDuration(160).start();
        painel.animate().scaleX(1f).scaleY(1f).setDuration(200)
                .setInterpolator(new android.view.animation.OvershootInterpolator(1.4f)).start();
    }

    private View criarOpcaoDeck(String heroi, int larguraCarta, int alturaCarta,
                                boolean selecionado, boolean liberado) {
        LinearLayout opcao = new LinearLayout(requireContext());
        opcao.setOrientation(LinearLayout.VERTICAL);
        opcao.setGravity(Gravity.CENTER_HORIZONTAL);
        opcao.setBackgroundResource(R.drawable.bg_opcao_menu);
        opcao.setSelected(selecionado);
        opcao.setPadding(getDp(8), getDp(8), getDp(8), getDp(10));
        opcao.setClickable(true);

        FrameLayout moldura = new FrameLayout(requireContext());
        View carta = criarCartaHeroi(heroi, larguraCarta, alturaCarta);
        moldura.addView(carta, new FrameLayout.LayoutParams(larguraCarta, alturaCarta));
        if (!liberado) {
            ColorMatrix cinza = new ColorMatrix();
            cinza.setSaturation(0f);
            carta.setAlpha(0.6f);
            if (carta instanceof ViewGroup) {
                aplicarFiltroImagens((ViewGroup) carta, new ColorMatrixColorFilter(cinza));
            }
            ImageView cadeado = new ImageView(requireContext());
            cadeado.setImageResource(R.drawable.cadeado);
            cadeado.setColorFilter(0xFFDCE3E8, android.graphics.PorterDuff.Mode.SRC_IN);
            int tamanho = Math.round(larguraCarta * 0.36f);
            moldura.addView(cadeado, new FrameLayout.LayoutParams(tamanho, tamanho, Gravity.CENTER));
        }
        opcao.addView(moldura, new LinearLayout.LayoutParams(larguraCarta, alturaCarta));

        TextView nome = new TextView(requireContext());
        nome.setText(getNomeHeroi(heroi));
        nome.setGravity(Gravity.CENTER);
        nome.setMaxLines(2);
        nome.setTypeface(FonteIdioma.getTypefaceComFallback(requireContext(),
                R.font.averiaseriflibre_regular, Typeface.BOLD));
        TamanhoUI.aplicarTexto(nome, 16);
        TextViewCompat.setAutoSizeTextTypeUniformWithConfiguration(nome,
                TamanhoUI.sp(10), TamanhoUI.sp(16), 1, TypedValue.COMPLEX_UNIT_SP);
        nome.setTextColor(ContextCompat.getColor(requireContext(),
                selecionado ? R.color.ui_destaque_claro : liberado ? R.color.ui_texto : R.color.ui_texto_apagado));
        LinearLayout.LayoutParams paramsNome = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, getDp(40));
        paramsNome.topMargin = getDp(6);
        opcao.addView(nome, paramsNome);

        if (selecionado) {
            // Losango amarelo aceso, como o item selecionado da lista de referência.
            ImageView marcador = new ImageView(requireContext());
            marcador.setImageResource(R.drawable.ic_losango_ativo);
            FrameLayout.LayoutParams paramsMarcador = new FrameLayout.LayoutParams(
                    getDp(22), getDp(22), Gravity.TOP | Gravity.END);
            paramsMarcador.topMargin = -getDp(9);
            paramsMarcador.rightMargin = -getDp(9);
            moldura.setClipChildren(false);
            opcao.setClipChildren(false);
            moldura.addView(marcador, paramsMarcador);
        }
        return opcao;
    }

    private void aplicarFiltroImagens(ViewGroup grupo, ColorMatrixColorFilter filtro) {
        for (int i = 0; i < grupo.getChildCount(); i++) {
            View filho = grupo.getChildAt(i);
            if (filho instanceof ImageView) {
                ((ImageView) filho).setColorFilter(filtro);
            } else if (filho instanceof ViewGroup) {
                aplicarFiltroImagens((ViewGroup) filho, filtro);
            }
        }
    }

    private void fecharEscolhaDeck(View overlay) {
        voltarFechaEscolhaDeck.setEnabled(false);
        overlay.setTag(null);
        overlay.setOnClickListener(null);
        overlay.animate().alpha(0f).setDuration(140).withEndAction(() -> {
            if (overlay.getParent() instanceof ViewGroup) {
                ((ViewGroup) overlay.getParent()).removeView(overlay);
            }
        }).start();
    }

    /** Nome do herói no idioma atual (ex.: "Souzar"). */
    private String getNomeHeroi(String nome) {
        Object[][] cartas = Textos.cartas();
        if (cartas != null) {
            for (Object[] item : cartas) {
                if (item != null && item.length >= 2 && nome.equals(item[0]) && item[1] instanceof String
                        && !((String) item[1]).trim().isEmpty()) {
                    return (String) item[1];
                }
            }
        }
        return nome.isEmpty() ? "" : nome.substring(0, 1).toUpperCase(java.util.Locale.ROOT) + nome.substring(1);
    }
}
