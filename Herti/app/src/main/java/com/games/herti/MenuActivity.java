package com.games.herti;

import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.res.ResourcesCompat;
import androidx.fragment.app.Fragment;

import android.app.Activity;
import android.app.Dialog;
import android.content.Intent;
import android.graphics.Typeface;
import android.graphics.Insets;
import android.os.Build;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.util.DisplayMetrics;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.view.WindowInsets;
import android.view.WindowManager;
import android.view.WindowMetrics;
import android.widget.ImageView;
import android.view.Gravity;
import android.util.TypedValue;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.TextView;

import androidx.constraintlayout.widget.ConstraintLayout;
import com.games.herti.Ferramentas.AdMobHelper;
import com.games.herti.Ferramentas.Animacao;
import com.games.herti.Ferramentas.ConfiguracoesUsuario;
import com.games.herti.Ferramentas.DetalheCartaUI;
import com.games.herti.Ferramentas.EstiloUI;
import com.games.herti.Ferramentas.FonteIdioma;
import com.games.herti.Ferramentas.GerenciadorRemoveAds;
import com.games.herti.Ferramentas.Idioma;
import com.games.herti.Ferramentas.IdiomaManager;
import com.games.herti.Ferramentas.PainelMenu;
import com.games.herti.Ferramentas.SharedPrefUtil;
import com.games.herti.Ferramentas.Sons;
import com.games.herti.Ferramentas.Suporte;
import com.games.herti.Ferramentas.TamanhoUI;
import com.games.herti.Ferramentas.Progresso;
import com.games.herti.Ferramentas.Textos;
import com.games.herti.Fragment.DeckFragment;
import com.games.herti.Fragment.HomeFragment;
import androidx.core.content.ContextCompat;

public class MenuActivity extends AppCompatActivity {

    public View viewFragment;
    // Barra inferior: Menu (HomeFragment) e Deck (DeckFragment)
    public View viewTab;
    private View viewHome;
    private View viewBaralho;
    private ImageView imgMenu;
    private ImageView imgBaralho;
    private TextView txtHome;
    private TextView txtColecao;
    private View viewLoja;
    private ImageView imgLoja;
    private TextView txtLoja;
    public int fragmentSelecionada = 0;
    public ProgressBar loadingMenu;
    // Barra superior (Menu e Deck): recompensa diária e configurações
    private View viewNavTopo;
    private View btnRecompensaDiaria;
    private TextView txtOuroNavbar;
    private final Runnable atualizarOuroNavbar = this::atualizarOuroNavbar;
    private View viewBadgeRecompensa;
    private TextView txtRecompensaDiaria;
    private ConstraintLayout viewCartaSelecionada;
    private ConstraintLayout viewCartaSelecionadaView;
    public Animacao animacao = new Animacao();
    @Override
    protected void attachBaseContext(android.content.Context base) {
        super.attachBaseContext(com.games.herti.Ferramentas.EstiloUI.aplicar(base));
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        com.games.herti.Ferramentas.Progresso.iniciar(this);
        setContentView(R.layout.activity_menu);
        ajustarMostradorMoedas(findViewById(R.id.viewOuroNavbar), EstiloUI.moedasDe(this));

        Window window = getWindow();
        window.getDecorView().setBackgroundColor(getColor(R.color.black));
        getWindow().getDecorView().setSystemUiVisibility(
                View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN |
                        View.SYSTEM_UI_FLAG_LAYOUT_STABLE |
                        View.SYSTEM_UI_FLAG_HIDE_NAVIGATION |
                        View.SYSTEM_UI_FLAG_FULLSCREEN |
                        View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY
        );

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            WindowMetrics windowMetrics = getWindowManager().getCurrentWindowMetrics();
            WindowInsets windowInsets = windowMetrics.getWindowInsets();

            Insets insets = windowInsets.getInsetsIgnoringVisibility(WindowInsets.Type.systemBars());
            int insetsWidth = insets.left + insets.right;
            int insetsHeight = insets.top + insets.bottom;

            int width = windowMetrics.getBounds().width() - insetsWidth;
            int height = windowMetrics.getBounds().height() - insetsHeight;

            TamanhoUI.displayMetrics = new DisplayMetrics();
            TamanhoUI.displayMetrics.widthPixels = width;
            TamanhoUI.displayMetrics.heightPixels = height;
        } else {
            DisplayMetrics realMetrics = new DisplayMetrics();
            getWindowManager().getDefaultDisplay().getRealMetrics(realMetrics);

            int statusBarHeight = 0;
            int resourceId = getResources().getIdentifier("status_bar_height", "dimen", "android");
            if (resourceId > 0) {
                statusBarHeight = getResources().getDimensionPixelSize(resourceId);
            }

            int navigationBarHeight = 0;
            resourceId = getResources().getIdentifier("navigation_bar_height", "dimen", "android");
            if (resourceId > 0) {
                navigationBarHeight = getResources().getDimensionPixelSize(resourceId);
            }

            int width = realMetrics.widthPixels;
            int height = realMetrics.heightPixels - statusBarHeight - navigationBarHeight;

            TamanhoUI.displayMetrics = new DisplayMetrics();
            TamanhoUI.displayMetrics.widthPixels = width;
            TamanhoUI.displayMetrics.heightPixels = height;

        }

        TamanhoUI.calcularCartas(TamanhoUI.displayMetrics.widthPixels, TamanhoUI.displayMetrics.heightPixels);
        TamanhoUI.inicializar(this);
        TamanhoUI.aplicarLayout(findViewById(android.R.id.content));

        getTela();

        abrirHome();

        logicasEspeciais();

        AdMobHelper.initializeAdMob(getApplicationContext());

    }

    /** O menu tem uma única tela (HomeFragment); não há mais barra de abas. */
    public void abrirHome() {
        fragmentSelecionada(0);
    }

    /** Deck incompleto ao dar play: vai para a Coleção e destaca em vermelho os slots vazios. */
    public void abrirDeckComAlertaSlotsVazios() {
        fragmentSelecionada = 1;
        atualizarAbas(1);
        openFragment(DeckFragment.comAlertaSlotsVazios());
    }

    /** 0 = Menu (HomeFragment), 1 = Deck (DeckFragment), 2 = Loja (LojaFragment). */
    public void fragmentSelecionada(int selecao) {
        fragmentSelecionada = selecao;
        atualizarAbas(selecao);
        openFragment(selecao == 1 ? new DeckFragment()
                : selecao == 2 ? new com.games.herti.Fragment.LojaFragment() : new HomeFragment());
    }

    /** Aba ativa: ícone "_selecionado" (branco) e texto branco; as outras ficam cinza. */
    private void atualizarAbas(int selecao) {
        imgMenu.setImageResource(selecao == 0 ? R.drawable.tab_menu_selecionado : R.drawable.tab_menu);
        imgBaralho.setImageResource(selecao == 1 ? R.drawable.tab_baralho_selecionado : R.drawable.tab_baralho);
        int corAtiva = ContextCompat.getColor(this, R.color.white);
        int corInativa = ContextCompat.getColor(this, R.color.tab_inativa);
        txtHome.setTextColor(selecao == 0 ? corAtiva : corInativa);
        txtColecao.setTextColor(selecao == 1 ? corAtiva : corInativa);
        txtLoja.setTextColor(selecao == 2 ? corAtiva : corInativa);
        imgLoja.setImageResource(selecao == 2 ? R.drawable.tab_loja_selecionado : R.drawable.tab_loja);
    }

    public void processandoRequests(boolean esconder){
        int visaoConteudo = esconder ? View.GONE : View.VISIBLE;
        int visaoLoading = esconder ? View.VISIBLE : View.GONE;

        viewFragment.setVisibility(visaoConteudo);
        viewTab.setVisibility(visaoConteudo);
        if (viewNavTopo != null) viewNavTopo.setVisibility(visaoConteudo);
        loadingMenu.setVisibility(visaoLoading);
    }

    private void openFragment(Fragment fragment) {
        getSupportFragmentManager()
                .beginTransaction()
                .replace(R.id.fragmentContainerView, fragment)
                .commit();
    }

    private void getTela(){
        viewFragment = findViewById(R.id.fragmentContainerView);
        loadingMenu = findViewById(R.id.loadingMenu);
        viewTab = findViewById(R.id.viewTab);
        viewHome = findViewById(R.id.viewHome);
        viewBaralho = findViewById(R.id.viewBaralho);
        imgMenu = findViewById(R.id.imgMenu);
        imgBaralho = findViewById(R.id.imgBaralho);
        txtHome = findViewById(R.id.txtHome);
        txtColecao = findViewById(R.id.txtColecao);
        viewLoja = findViewById(R.id.viewLoja);
        imgLoja = findViewById(R.id.imgLoja);
        txtLoja = findViewById(R.id.txtLoja);
        viewNavTopo = findViewById(R.id.viewNavTopo);
        btnRecompensaDiaria = findViewById(R.id.btnRecompensaDiaria);
        viewBadgeRecompensa = findViewById(R.id.viewBadgeRecompensa);
        txtRecompensaDiaria = null; // botão redondo, sem rótulo
        txtOuroNavbar = findViewById(R.id.txtOuroNavbar);
        // Valor do ouro na fonte dos números (lugate); a marcação impede a troca de fonte por idioma.
        txtOuroNavbar.setTypeface(ResourcesCompat.getFont(this, R.font.lugate_regular));
        Suporte.marcarViewCarta(txtOuroNavbar);
        btnRecompensaDiaria.setOnClickListener(v -> resgatarRecompensaDiaria());
        findViewById(R.id.btnConfiguracoes).setOnClickListener(v -> abrirConfiguracoes());
        viewHome.setOnClickListener(v -> fragmentSelecionada(0));
        viewBaralho.setOnClickListener(v -> fragmentSelecionada(1));
        viewLoja.setOnClickListener(v -> fragmentSelecionada(2));
        viewCartaSelecionada = findViewById(R.id.viewCartaSelecionada);
        viewCartaSelecionadaView = findViewById(R.id.viewCartaSelecionadaView);

        if (viewCartaSelecionada != null) {
            viewCartaSelecionada.setOnClickListener(v -> viewCartaSelecionada.setVisibility(View.GONE));
        }
    }

    public void exibirCartaDetalhe(String nomeCarta) {
        if (!nomeCartaValido(nomeCarta) || viewCartaSelecionada == null || viewCartaSelecionadaView == null) {
            return;
        }
        Sons.tocar(Sons.CARTA_DETALHE);
        Runnable fechar = () -> viewCartaSelecionada.setVisibility(View.GONE);
        DetalheCartaUI.mostrarNoMenu(viewCartaSelecionadaView, nomeCarta, new DetalheCartaUI.AcoesMenu() {
            @Override
            public boolean modoDev() {
                return isModoDev();
            }

            @Override
            public void aoEvoluir() {
                atualizarCartasAbertas();
            }

            @Override
            public void desequiparTalento() {
                Progresso.desequiparTalento(nomeCarta);
                fechar.run();
                atualizarCartasAbertas();
            }
        }, fechar);
        viewCartaSelecionada.setVisibility(View.VISIBLE);
        viewCartaSelecionada.bringToFront();
    }

    /** Recarrega as cartas visíveis no Menu/Deck para mostrar os atributos do novo nível. */
    private void atualizarCartasAbertas() {
        for (androidx.fragment.app.Fragment f : getSupportFragmentManager().getFragments()) {
            if (f instanceof com.games.herti.Fragment.DeckFragment && f.isVisible()) {
                ((com.games.herti.Fragment.DeckFragment) f).atualizarNiveisCartas();
            }
        }
    }

    private boolean nomeCartaValido(String nomeCarta) {
        return nomeCarta != null
                && !nomeCarta.trim().isEmpty()
                && !"null".equalsIgnoreCase(nomeCarta.trim());
    }

    public void logicasEspeciais(){

        ConfiguracoesUsuario.cp = 100000;

        ConfiguracoesUsuario.desativarSom = SharedPrefUtil.loadBoolean(getApplicationContext(), SharedPrefUtil.PREF_SOM, false);
        txtHome.setText(Textos.t(Textos.MENU_INICIO));
        txtColecao.setText(Textos.t(Textos.MENU_COLECAO));
        txtLoja.setText(Textos.t(Textos.MENU_LOJA));
        atualizarRecompensaDiaria();
        FonteIdioma.aplicarFonteSistemaQuandoNecessario(getWindow().getDecorView());
    }

    // ===================== Recompensa diária (barra superior) =====================

    @Override
    protected void onResume() {
        super.onResume();
        atualizarRecompensaDiaria();
        com.games.herti.Ferramentas.Progresso.adicionarOuvinteOuro(atualizarOuroNavbar);
        atualizarOuroNavbar();
        agendarMoedasRecompensa();
        com.games.herti.Ferramentas.Sons.iniciar(this);
        com.games.herti.Ferramentas.Sons.tocarMusica(this, com.games.herti.Ferramentas.Sons.MUSICA_MENU);
    }

    @Override
    protected void onPause() {
        super.onPause();
        com.games.herti.Ferramentas.Progresso.removerOuvinteOuro(atualizarOuroNavbar);
        com.games.herti.Ferramentas.Sons.pausarMusica();
    }

    /** Ouro das moedas que já chegaram na animação (o resto ainda está voando). */
    private int ouroMoedasChegadas;
    private boolean animandoMoedas;

    private void atualizarOuroNavbar() {
        if (txtOuroNavbar != null) {
            // Enquanto as moedas da partida não chegam, a navbar mostra o saldo sem elas.
            int pendente = com.games.herti.Ferramentas.Progresso.getOuroParaAnimar();
            int mostrado = com.games.herti.Ferramentas.Progresso.getOuro() - Math.max(0, pendente - ouroMoedasChegadas);
            txtOuroNavbar.setText(java.text.NumberFormat.getIntegerInstance().format(Math.max(0, mostrado)));
        }
    }

    // ===================== Moedas da partida voando até a navbar =====================

    private void agendarMoedasRecompensa() {
        if (animandoMoedas || com.games.herti.Ferramentas.Progresso.getOuroParaAnimar() <= 0) {
            return;
        }
        animandoMoedas = true;
        // Espera o loading do menu sumir e o carrossel de fases estar montado.
        esperarMenuProntoParaMoedas(0);
    }

    private void esperarMenuProntoParaMoedas(int tentativas) {
        if (isFinishing()) { concluirMoedasRecompensa(); return; }
        boolean carregando = loadingMenu != null && loadingMenu.getVisibility() == View.VISIBLE;
        View carta = null;
        for (androidx.fragment.app.Fragment f : getSupportFragmentManager().getFragments()) {
            if (f instanceof HomeFragment && f.isVisible()) {
                carta = ((HomeFragment) f).getCartaFase(
                        com.games.herti.Ferramentas.Progresso.getFaseOuroParaAnimar());
            }
        }
        boolean pronto = !carregando && viewTab.getVisibility() == View.VISIBLE
                && (carta == null || carta.getWidth() > 0);
        boolean homeAberta = carta != null;
        if ((!pronto || (!homeAberta && tentativas < 10)) && tentativas < 60) {
            viewTab.postDelayed(() -> esperarMenuProntoParaMoedas(tentativas + 1), 150);
            return;
        }
        // Pequena folga para o carrossel terminar de centralizar a fase.
        viewTab.postDelayed(this::animarMoedasRecompensa, 450);
    }

    private void animarMoedasRecompensa() {
        int ganho = com.games.herti.Ferramentas.Progresso.getOuroParaAnimar();
        int fase = com.games.herti.Ferramentas.Progresso.getFaseOuroParaAnimar();
        ViewGroup raiz = findViewById(R.id.viewMenu);
        View alvo = findViewById(R.id.viewOuroNavbar);
        View origem = null;
        for (androidx.fragment.app.Fragment f : getSupportFragmentManager().getFragments()) {
            if (f instanceof HomeFragment && f.isVisible()) {
                origem = ((HomeFragment) f).getCartaFase(fase);
            }
        }
        if (ganho <= 0 || raiz == null || alvo == null || isFinishing()) {
            concluirMoedasRecompensa();
            return;
        }

        int[] pRaiz = new int[2];
        raiz.getLocationInWindow(pRaiz);
        float origemX, origemY;
        if (origem != null && origem.getWidth() > 0) {
            int[] p = new int[2];
            origem.getLocationInWindow(p);
            origemX = p[0] - pRaiz[0] + origem.getWidth() / 2f;
            origemY = p[1] - pRaiz[1] + origem.getHeight() / 2f;
        } else {
            // Sem a carta (outra aba aberta): sai do centro da tela.
            origemX = raiz.getWidth() / 2f;
            origemY = raiz.getHeight() / 2f;
        }
        // Destino: o ícone da moeda dentro da cápsula de ouro.
        View iconeAlvo = alvo instanceof ViewGroup && ((ViewGroup) alvo).getChildCount() > 0
                ? ((ViewGroup) alvo).getChildAt(0) : alvo;
        int[] pAlvo = new int[2];
        iconeAlvo.getLocationInWindow(pAlvo);
        float destinoX = pAlvo[0] - pRaiz[0] + iconeAlvo.getWidth() / 2f;
        float destinoY = pAlvo[1] - pRaiz[1] + iconeAlvo.getHeight() / 2f;

        int quantidade = Math.max(5, Math.min(12, ganho / 5));
        int tamanho = TamanhoUI.px(this, 34);
        java.util.Random random = new java.util.Random();
        final int[] chegaram = {0};
        ouroMoedasChegadas = 0;
        for (int i = 0; i < quantidade; i++) {
            ImageView moeda = new ImageView(this);
            moeda.setImageResource(R.drawable.ic_nav_moeda);
            moeda.setElevation(TamanhoUI.px(this, 40));
            raiz.addView(moeda, new ViewGroup.LayoutParams(tamanho, tamanho));
            moeda.setX(origemX - tamanho / 2f);
            moeda.setY(origemY - tamanho / 2f);
            moeda.setScaleX(0f);
            moeda.setScaleY(0f);

            // 1) Explode do centro do minion; 2) sobe em curva até a moeda da navbar.
            double angulo = random.nextDouble() * Math.PI * 2;
            float raio = TamanhoUI.px(this, 40 + random.nextInt(50));
            float espalhaX = origemX + (float) Math.cos(angulo) * raio;
            float espalhaY = origemY + (float) Math.sin(angulo) * raio;
            long atraso = i * 55L;
            final int indice = i;
            android.animation.ValueAnimator explosao = android.animation.ValueAnimator.ofFloat(0f, 1f);
            explosao.setDuration(260);
            explosao.setStartDelay(atraso);
            explosao.setInterpolator(new android.view.animation.DecelerateInterpolator());
            explosao.addUpdateListener(a -> {
                float t = (float) a.getAnimatedValue();
                moeda.setX(origemX + (espalhaX - origemX) * t - tamanho / 2f);
                moeda.setY(origemY + (espalhaY - origemY) * t - tamanho / 2f);
                moeda.setScaleX(t);
                moeda.setScaleY(t);
                moeda.setRotation(t * 180f);
            });
            android.animation.ValueAnimator voo = android.animation.ValueAnimator.ofFloat(0f, 1f);
            voo.setDuration(620 + random.nextInt(160));
            voo.setStartDelay(120);
            voo.setInterpolator(new android.view.animation.AccelerateInterpolator(1.3f));
            // Ponto de controle da curva: puxa para o lado, para as moedas não subirem em linha reta.
            float controleX = espalhaX + (random.nextBoolean() ? 1 : -1) * TamanhoUI.px(this, 60 + random.nextInt(80));
            float controleY = (espalhaY + destinoY) / 2f;
            voo.addUpdateListener(a -> {
                float t = (float) a.getAnimatedValue();
                float u = 1f - t;
                float x = u * u * espalhaX + 2 * u * t * controleX + t * t * destinoX;
                float y = u * u * espalhaY + 2 * u * t * controleY + t * t * destinoY;
                moeda.setX(x - tamanho / 2f);
                moeda.setY(y - tamanho / 2f);
                float escala = 1f - 0.35f * t;
                moeda.setScaleX(escala);
                moeda.setScaleY(escala);
            });
            voo.addListener(new android.animation.AnimatorListenerAdapter() {
                @Override
                public void onAnimationEnd(android.animation.Animator animation) {
                    raiz.removeView(moeda);
                    chegaram[0]++;
                    // Cada moeda que chega soma a sua parte no valor da navbar.
                    ouroMoedasChegadas = Math.round(ganho * (chegaram[0] / (float) quantidade));
                    atualizarOuroNavbar();
                    pulsarOuroNavbar(alvo);
                    if (indice == 0 || chegaram[0] == quantidade) {
                        Sons.tocar(Sons.MOEDA);
                    }
                    if (chegaram[0] == quantidade) {
                        concluirMoedasRecompensa();
                    }
                }
            });
            android.animation.AnimatorSet conjunto = new android.animation.AnimatorSet();
            conjunto.playSequentially(explosao, voo);
            conjunto.start();
        }
    }

    private void pulsarOuroNavbar(View alvo) {
        alvo.animate().cancel();
        alvo.setScaleX(1.08f);
        alvo.setScaleY(1.08f);
        alvo.animate().scaleX(1f).scaleY(1f).setDuration(140).start();
    }

    private void concluirMoedasRecompensa() {
        boolean avancarFase = com.games.herti.Ferramentas.Progresso.getOuroParaAnimar() > 0
                && com.games.herti.Ferramentas.Progresso.getFaseOuroParaAnimar()
                != com.games.herti.GameController.GerenciadorNivelBot.getNivelSelecionado(this);
        com.games.herti.Ferramentas.Progresso.limparOuroParaAnimar();
        ouroMoedasChegadas = 0;
        animandoMoedas = false;
        atualizarOuroNavbar();
        if (avancarFase && !isFinishing()) {
            // Moedas entregues: agora o carrossel passa para o próximo minion.
            viewTab.postDelayed(() -> {
                for (androidx.fragment.app.Fragment f : getSupportFragmentManager().getFragments()) {
                    if (f instanceof HomeFragment && f.isVisible()) {
                        ((HomeFragment) f).avancarParaFaseSelecionada();
                    }
                }
            }, 350);
        }
    }

    private String getHoje() {
        return new java.text.SimpleDateFormat("yyyy-MM-dd", java.util.Locale.US).format(new java.util.Date());
    }

    private boolean recompensaDiariaDisponivel() {
        return !getHoje().equals(SharedPrefUtil.loadString(
                getApplicationContext(), SharedPrefUtil.PREF_RECOMPENSA_DIARIA, ""));
    }

    private void atualizarRecompensaDiaria() {
        if (btnRecompensaDiaria == null) {
            return;
        }
        boolean disponivel = recompensaDiariaDisponivel();
        btnRecompensaDiaria.setEnabled(true);
        btnRecompensaDiaria.setAlpha(disponivel ? 1f : 0.6f);
        btnRecompensaDiaria.setContentDescription(Textos.t(Textos.MENU_RECOMPENSA_DIARIA));
        if (txtRecompensaDiaria != null) {
            txtRecompensaDiaria.setText(Textos.t(Textos.MENU_RECOMPENSA_DIARIA));
        }
        if (viewBadgeRecompensa != null) {
            viewBadgeRecompensa.setVisibility(disponivel ? View.VISIBLE : View.GONE);
        }
    }

    /**
     * O botão de recompensa sempre abre esta janela: a recompensa diária de moedas
     * (uma vez por dia) e um anúncio premiado que vale moedas (algumas vezes por dia).
     */
    private void resgatarRecompensaDiaria() {
        LinearLayout lista = new LinearLayout(this);
        lista.setOrientation(LinearLayout.VERTICAL);
        Dialog dialog = criarDialogPainel(Textos.t(Textos.MENU_RECOMPENSA_DIARIA), lista);
        preencherRecompensas(lista, dialog);
        dialog.show();
    }

    private void preencherRecompensas(LinearLayout lista, Dialog dialog) {
        lista.removeAllViews();
        boolean diariaDisponivel = recompensaDiariaDisponivel();
        lista.addView(criarLinhaRecompensa(R.drawable.ic_nav_moeda,
                Textos.t(Textos.RECOMPENSA_MOEDAS, Progresso.getOuroRecompensaDiaria()),
                Textos.t(Textos.RECOMPENSA_DIARIA_DESC),
                Textos.t(diariaDisponivel ? Textos.RECOMPENSA_PEGAR : Textos.RECOMPENSA_AMANHA),
                diariaDisponivel,
                v -> {
                    if (!recompensaDiariaDisponivel()) return;
                    SharedPrefUtil.saveString(getApplicationContext(),
                            SharedPrefUtil.PREF_RECOMPENSA_DIARIA, getHoje());
                    creditarMoedasRecompensa(Progresso.getOuroRecompensaDiaria(),
                            Textos.t(Textos.MENU_RECOMPENSA_RECEBIDA, Progresso.getOuroRecompensaDiaria()));
                    atualizarRecompensaDiaria();
                    preencherRecompensas(lista, dialog);
                }));

        int restantes = anunciosRestantesHoje();
        lista.addView(criarLinhaRecompensa(R.drawable.ic_anuncio_premiado,
                Textos.t(Textos.RECOMPENSA_MOEDAS, Progresso.OURO_ANUNCIO),
                Textos.t(Textos.RECOMPENSA_ANUNCIO) + " · " + Textos.t(Textos.RECOMPENSA_ANUNCIO_RESTANTES,
                        restantes, Progresso.ANUNCIOS_POR_DIA),
                Textos.t(restantes > 0 ? Textos.RECOMPENSA_ASSISTIR : Textos.RECOMPENSA_AMANHA),
                restantes > 0,
                v -> {
                    if (anunciosRestantesHoje() <= 0) return;
                    if (!ConfiguracoesUsuario.internetDisponivel(this)) {
                        Suporte.mensagem(this, Textos.t(Textos.RECOMPENSA_ANUNCIO_FALHOU));
                        return;
                    }
                    // A janela sai da frente para o carregamento e o anúncio; volta depois do prêmio.
                    dialog.dismiss();
                    AdMobHelper.mostrarAnuncioPremiado(this, () -> {
                        if (isFinishing() || isDestroyed()) return;
                        registrarAnuncioAssistido();
                        creditarMoedasRecompensa(Progresso.OURO_ANUNCIO,
                                Textos.t(Textos.PROGRESSO_OURO_GANHO, Progresso.OURO_ANUNCIO));
                        resgatarRecompensaDiaria();
                    }, () -> {
                        if (isFinishing() || isDestroyed()) return;
                        Suporte.mensagem(this, Textos.t(Textos.RECOMPENSA_ANUNCIO_FALHOU));
                        resgatarRecompensaDiaria();
                    });
                }));
        FonteIdioma.aplicarFonteSistemaQuandoNecessario(lista);
    }

    private void creditarMoedasRecompensa(int moedas, String mensagem) {
        Progresso.adicionarOuro(moedas);
        com.games.herti.Ferramentas.Sons.tocar(com.games.herti.Ferramentas.Sons.MOEDA);
        Suporte.mensagem(this, mensagem);
    }

    private int anunciosRestantesHoje() {
        String dia = SharedPrefUtil.loadString(getApplicationContext(), SharedPrefUtil.PREF_ANUNCIO_MOEDAS_DIA, "");
        int vistos = getHoje().equals(dia)
                ? SharedPrefUtil.loadInt(getApplicationContext(), SharedPrefUtil.PREF_ANUNCIO_MOEDAS_QTD, 0) : 0;
        return Math.max(0, Progresso.ANUNCIOS_POR_DIA - vistos);
    }

    private void registrarAnuncioAssistido() {
        int vistos = Progresso.ANUNCIOS_POR_DIA - anunciosRestantesHoje();
        SharedPrefUtil.saveString(getApplicationContext(), SharedPrefUtil.PREF_ANUNCIO_MOEDAS_DIA, getHoje());
        SharedPrefUtil.saveInt(getApplicationContext(), SharedPrefUtil.PREF_ANUNCIO_MOEDAS_QTD, vistos + 1);
    }

    /** Linha da janela de recompensa: ícone, valor em moedas, descrição e botão de ação. */
    private View criarLinhaRecompensa(int icone, String valor, String descricao, String textoBotao,
                                      boolean ativo, View.OnClickListener click) {
        LinearLayout linha = new LinearLayout(this);
        linha.setOrientation(LinearLayout.HORIZONTAL);
        linha.setGravity(android.view.Gravity.CENTER_VERTICAL);
        linha.setPadding(getDp(12), getDp(10), getDp(12), getDp(10));
        linha.setBackgroundResource(R.drawable.bg_opcao_menu);

        ImageView img = new ImageView(this);
        img.setImageResource(icone);
        img.setScaleType(ImageView.ScaleType.FIT_CENTER);
        img.setAlpha(ativo ? 1f : 0.5f);
        linha.addView(img, new LinearLayout.LayoutParams(getDp(44), getDp(44)));

        LinearLayout textos = new LinearLayout(this);
        textos.setOrientation(LinearLayout.VERTICAL);
        TextView txtValor = new TextView(this);
        txtValor.setText(valor);
        txtValor.setMaxLines(1);
        txtValor.setTextColor(ContextCompat.getColor(this, ativo ? R.color.ui_destaque_claro : R.color.ui_texto_apagado));
        txtValor.setTypeface(FonteIdioma.getTypefaceComFallback(this,
                R.font.averiaseriflibre_regular, Typeface.BOLD));
        TamanhoUI.aplicarTexto(txtValor, 18);
        textos.addView(txtValor);
        TextView txtDesc = new TextView(this);
        txtDesc.setText(descricao);
        txtDesc.setMaxLines(2);
        txtDesc.setTextColor(ContextCompat.getColor(this, R.color.ui_texto_apagado));
        txtDesc.setTypeface(FonteIdioma.getTypefaceComFallback(this,
                R.font.averiaseriflibre_regular, Typeface.NORMAL));
        TamanhoUI.aplicarTexto(txtDesc, 13);
        textos.addView(txtDesc);
        LinearLayout.LayoutParams paramsTextos = new LinearLayout.LayoutParams(
                0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f);
        paramsTextos.setMarginStart(getDp(12));
        paramsTextos.setMarginEnd(getDp(8));
        linha.addView(textos, paramsTextos);

        // Botão laranja do app (btn_jogar_compacto, o mesmo da Loja e do "Evoluir").
        TextView botao = new TextView(this);
        botao.setText(textoBotao);
        botao.setGravity(android.view.Gravity.CENTER);
        botao.setMaxLines(1);
        botao.setMinWidth(getDp(96));
        botao.setPadding(getDp(14), 0, getDp(14), getDp(2));
        botao.setBackgroundResource(R.drawable.btn_jogar_compacto);
        botao.setTextColor(getColor(R.color.ui_botao_texto));
        botao.setTypeface(ResourcesCompat.getFont(this, R.font.berkshireswash_regular));
        botao.setIncludeFontPadding(false);
        botao.setShadowLayer(2f, 0f, 1f, 0xAA000000);
        TamanhoUI.aplicarTexto(botao, 17);
        if (ativo) {
            botao.setOnClickListener(click);
        } else {
            botao.setEnabled(false);
            botao.setAlpha(0.45f);
        }
        linha.addView(botao, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT, getDp(38)));

        LinearLayout.LayoutParams paramsLinha = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        paramsLinha.setMargins(0, getDp(4), 0, getDp(4));
        linha.setLayoutParams(paramsLinha);
        return linha;
    }

    // ===================== Ofertas: Premium e Starter Pack =====================

    /** Janela do Premium: vantagens e o botão de ativar (ou "Premium ativo"). */
    public void abrirPremium(@Nullable Runnable aoAtivar) {
        LinearLayout lista = new LinearLayout(this);
        lista.setOrientation(LinearLayout.VERTICAL);
        Dialog dialog = criarDialogPainel(Textos.t(Textos.OFERTA_PREMIUM_TITULO), lista);
        lista.addView(criarIconeOferta(R.drawable.ic_premium_coroa));
        lista.addView(criarLinhaVantagem(R.drawable.ic_anuncio_premiado,
                Textos.t(Textos.OFERTA_PREMIUM_SEM_ANUNCIOS), Textos.t(Textos.OFERTA_PREMIUM_SEM_ANUNCIOS_DESC)));
        lista.addView(criarLinhaVantagem(R.drawable.ic_nav_presente,
                Textos.t(Textos.OFERTA_PREMIUM_DIARIA), Textos.t(Textos.OFERTA_PREMIUM_DIARIA_DESC,
                        Progresso.OURO_RECOMPENSA_DIARIA * Progresso.PREMIUM_MULTIPLICADOR_DIARIA)));
        lista.addView(criarLinhaVantagem(R.drawable.ic_nav_moeda,
                Textos.t(Textos.OFERTA_PREMIUM_PARTIDA, Progresso.PREMIUM_BONUS_PARTIDA_PORCENTO),
                Textos.t(Textos.OFERTA_PREMIUM_PARTIDA_DESC)));
        if (Progresso.isPremium()) {
            lista.addView(criarSeloOferta(Textos.t(Textos.OFERTA_PREMIUM_ATIVO)));
        } else {
            lista.addView(criarBotaoCompraOferta(
                    Textos.t(Textos.OFERTA_PREMIUM_COMPRAR, Progresso.formatarPreco(Progresso.PREMIUM_PRECO_CENTAVOS)),
                    v -> {
                        Progresso.ativarPremium(getApplicationContext());
                        com.games.herti.Ferramentas.Sons.tocar(com.games.herti.Ferramentas.Sons.MOEDA);
                        Suporte.mensagem(this, Textos.t(Textos.OFERTA_PREMIUM_ATIVADO));
                        dialog.dismiss();
                        if (aoAtivar != null) aoAtivar.run();
                    }));
        }
        FonteIdioma.aplicarFonteSistemaQuandoNecessario(lista);
        dialog.show();
    }

    /**
     * Ranking geral da Sobrevivência (por enquanto com dados de teste): posição, jogador e maior
     * nível alcançado. Os 3 primeiros ganham medalha (ouro, prata, bronze) e a linha do jogador
     * fica destacada; a lista já abre rolada até ela.
     */
    public void abrirRanking() {
        LinearLayout conteudo = new LinearLayout(this);
        conteudo.setOrientation(LinearLayout.VERTICAL);
        Dialog dialog = criarDialogPainel(Textos.t(Textos.RANKING), conteudo);

        // Mesmo padrão do Starter Pack: ícone grande em cima e o texto de apoio embaixo.
        conteudo.addView(criarIconeOferta(R.drawable.ic_ranking_trofeu_grande));
        TextView sub = new TextView(this);
        sub.setGravity(android.view.Gravity.CENTER);
        sub.setTextColor(ContextCompat.getColor(this, R.color.ui_texto_apagado));
        sub.setTypeface(FonteIdioma.getTypefaceComFallback(this, R.font.averiaseriflibre_regular, Typeface.NORMAL));
        TamanhoUI.aplicarTexto(sub, 14);
        conteudo.addView(sub, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT));

        TextView teste = new TextView(this);
        teste.setText(Textos.t(Textos.RANKING_TESTE));
        teste.setGravity(android.view.Gravity.CENTER);
        teste.setTextColor(0x99FFD86B);
        teste.setTypeface(FonteIdioma.getTypefaceComFallback(this, R.font.averiaseriflibre_regular, Typeface.ITALIC));
        TamanhoUI.aplicarTexto(teste, 11);
        conteudo.addView(teste, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT));

        // Abas Geral / Semana / Diário, no estilo das abas do menu (Campanha / Sobrevivência).
        LinearLayout abas = new LinearLayout(this);
        abas.setOrientation(LinearLayout.HORIZONTAL);
        abas.setBackgroundResource(R.drawable.bg_abas_modo);
        int px3 = getDp(3);
        abas.setPadding(px3, px3, px3, px3);
        LinearLayout.LayoutParams paramsAbas = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, getDp(42));
        paramsAbas.setMargins(0, getDp(10), 0, getDp(8));
        conteudo.addView(abas, paramsAbas);

        android.widget.ScrollView rolagem = new android.widget.ScrollView(this);
        rolagem.setVerticalScrollBarEnabled(false);
        rolagem.setOverScrollMode(View.OVER_SCROLL_NEVER);
        LinearLayout lista = new LinearLayout(this);
        lista.setOrientation(LinearLayout.VERTICAL);
        rolagem.addView(lista, new android.widget.FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        int alturaLista = Math.min(getDp(300), Math.round(getResources().getDisplayMetrics().heightPixels * 0.36f));
        conteudo.addView(rolagem, new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, alturaLista));

        String[] nomesAbas = {Textos.t(Textos.RANKING_ABA_GERAL), Textos.t(Textos.RANKING_ABA_SEMANA),
                Textos.t(Textos.RANKING_ABA_DIARIO)};
        String[] subtitulos = {Textos.t(Textos.RANKING_SUB), Textos.t(Textos.RANKING_SUB_SEMANA),
                Textos.t(Textos.RANKING_SUB_DIARIO)};
        TextView[] txtAbas = new TextView[3];
        java.util.function.IntConsumer mostrar = periodo -> {
            for (int k = 0; k < 3; k++) {
                boolean ativa = k == periodo;
                txtAbas[k].setBackgroundResource(ativa ? R.drawable.bg_aba_modo_ativa : 0);
                txtAbas[k].setTextColor(ContextCompat.getColor(this, ativa ? R.color.ui_texto : R.color.ui_texto_apagado));
                PainelMenu.aplicarLosango(txtAbas[k], ativa);
                txtAbas[k].setCompoundDrawablePadding(getDp(6));
                txtAbas[k].setSelected(ativa);
            }
            sub.setText(subtitulos[periodo]);
            int recorde = periodo == com.games.herti.Ferramentas.RankingMock.SEMANA
                    ? com.games.herti.GameController.ModoSobrevivencia.getRecordeSemana(this)
                    : periodo == com.games.herti.Ferramentas.RankingMock.DIARIO
                    ? com.games.herti.GameController.ModoSobrevivencia.getRecordeDia(this)
                    : com.games.herti.GameController.ModoSobrevivencia.getRecorde(this);
            lista.removeAllViews();
            View linhaVoce = null;
            for (com.games.herti.Ferramentas.RankingMock.Linha linha
                    : com.games.herti.Ferramentas.RankingMock.ranking(periodo, Textos.t(Textos.RANKING_VOCE), recorde)) {
                View v = criarLinhaRanking(linha);
                lista.addView(v);
                if (linha.voce) linhaVoce = v;
            }
            View alvoVoce = linhaVoce;
            rolagem.scrollTo(0, 0);
            rolagem.post(() -> {
                if (alvoVoce != null) {
                    int alvo = alvoVoce.getTop() - (rolagem.getHeight() - alvoVoce.getHeight()) / 2;
                    rolagem.scrollTo(0, Math.max(0, alvo));
                }
            });
        };
        for (int k = 0; k < 3; k++) {
            TextView aba = new TextView(this);
            aba.setText(nomesAbas[k]);
            aba.setGravity(android.view.Gravity.CENTER);
            aba.setMaxLines(1);
            aba.setIncludeFontPadding(false);
            aba.setTypeface(FonteIdioma.getTypefaceComFallback(this, R.font.averiaseriflibre_regular, Typeface.BOLD));
            TamanhoUI.aplicarTexto(aba, 14);
            aba.setPadding(getDp(6), 0, getDp(6), 0);
            final int periodo = k;
            aba.setOnClickListener(v -> mostrar.accept(periodo));
            txtAbas[k] = aba;
            abas.addView(aba, new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.MATCH_PARENT, 1f));
        }
        mostrar.accept(com.games.herti.Ferramentas.RankingMock.GERAL);
        FonteIdioma.aplicarFonteSistemaQuandoNecessario(conteudo);
        dialog.show();
    }

    private View criarLinhaRanking(com.games.herti.Ferramentas.RankingMock.Linha dados) {
        LinearLayout linha = new LinearLayout(this);
        linha.setOrientation(LinearLayout.HORIZONTAL);
        linha.setGravity(android.view.Gravity.CENTER_VERTICAL);
        linha.setPadding(getDp(10), getDp(6), getDp(14), getDp(6));
        linha.setMinimumHeight(getDp(48));
        linha.setBackgroundResource(R.drawable.bg_opcao_menu);
        linha.setSelected(dados.voce);

        // Posição: medalha nos 3 primeiros, número simples no resto.
        TextView posicao = new TextView(this);
        posicao.setText(String.valueOf(dados.posicao));
        posicao.setGravity(android.view.Gravity.CENTER);
        posicao.setIncludeFontPadding(false);
        posicao.setTypeface(FonteIdioma.getTypefaceComFallback(this, R.font.averiaseriflibre_regular, Typeface.BOLD));
        TamanhoUI.aplicarTexto(posicao, 14);
        int[] medalhas = {0xFFFFD86B, 0xFFCBD5DE, 0xFFD58C4F};
        if (dados.posicao <= 3) {
            android.graphics.drawable.GradientDrawable medalha = new android.graphics.drawable.GradientDrawable();
            medalha.setShape(android.graphics.drawable.GradientDrawable.OVAL);
            medalha.setColor(medalhas[dados.posicao - 1]);
            medalha.setStroke(getDp(2), 0xFFFFF6DA);
            posicao.setBackground(medalha);
            posicao.setTextColor(0xFF2A1C04);
        } else {
            posicao.setTextColor(ContextCompat.getColor(this, R.color.ui_texto_apagado));
        }
        linha.addView(posicao, new LinearLayout.LayoutParams(getDp(30), getDp(30)));

        TextView nome = new TextView(this);
        nome.setText(dados.nome);
        nome.setSingleLine(true);
        nome.setEllipsize(android.text.TextUtils.TruncateAt.END);
        nome.setTextColor(ContextCompat.getColor(this, dados.voce ? R.color.ui_destaque_claro : R.color.ui_texto));
        nome.setTypeface(FonteIdioma.getTypefaceComFallback(this, R.font.averiaseriflibre_regular,
                dados.voce ? Typeface.BOLD : Typeface.NORMAL));
        TamanhoUI.aplicarTexto(nome, 15);
        LinearLayout.LayoutParams paramsNome = new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f);
        paramsNome.setMarginStart(getDp(12));
        linha.addView(nome, paramsNome);

        TextView nivel = new TextView(this);
        nivel.setText(dados.nivel > 0 ? Textos.t(Textos.RANKING_NIVEL, dados.nivel) : "—");
        nivel.setTextColor(ContextCompat.getColor(this, R.color.ui_destaque_claro));
        nivel.setTypeface(FonteIdioma.getTypefaceComFallback(this, R.font.averiaseriflibre_regular, Typeface.BOLD));
        TamanhoUI.aplicarTexto(nivel, 14);
        linha.addView(nivel);

        LinearLayout.LayoutParams paramsLinha = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        paramsLinha.setMargins(0, getDp(3), 0, getDp(3));
        linha.setLayoutParams(paramsLinha);
        return linha;
    }

    /** Janela do Starter Pack: o que vem na oferta e o botão de comprar (some depois de comprado). */
    public void abrirStarterPack(@Nullable Runnable aoComprar) {
        if (Progresso.starterPackComprado()) return;
        LinearLayout lista = new LinearLayout(this);
        lista.setOrientation(LinearLayout.VERTICAL);
        Dialog dialog = criarDialogPainel(Textos.t(Textos.OFERTA_STARTER_TITULO), lista);
        lista.addView(criarIconeOferta(R.drawable.ic_starter_pack));
        TextView sub = new TextView(this);
        sub.setText(Textos.t(Textos.OFERTA_STARTER_SUB));
        sub.setGravity(android.view.Gravity.CENTER);
        sub.setTextColor(ContextCompat.getColor(this, R.color.ui_texto_apagado));
        sub.setTypeface(FonteIdioma.getTypefaceComFallback(this, R.font.averiaseriflibre_regular, Typeface.NORMAL));
        TamanhoUI.aplicarTexto(sub, 14);
        LinearLayout.LayoutParams paramsSub = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        paramsSub.bottomMargin = getDp(8);
        lista.addView(sub, paramsSub);
        lista.addView(criarLinhaVantagem(R.drawable.ic_nav_moeda,
                Textos.t(Textos.OFERTA_STARTER_OURO, String.format(new java.util.Locale("pt", "BR"), "%,d",
                        Progresso.STARTER_PACK_OURO)),
                Textos.t(Textos.OFERTA_STARTER_OURO_DESC)));
        lista.addView(criarLinhaVantagem(R.drawable.ic_pilha_compra,
                Textos.t(Textos.OFERTA_STARTER_CARTAS, Progresso.getQtdCartasStarterPack()),
                Textos.t(Textos.OFERTA_STARTER_CARTAS_DESC)));
        lista.addView(criarBotaoCompraOferta(
                Textos.t(Textos.OFERTA_STARTER_COMPRAR, Progresso.formatarPreco(Progresso.STARTER_PACK_PRECO_CENTAVOS)),
                v -> {
                    if (Progresso.comprarStarterPack() == null) return;
                    com.games.herti.Ferramentas.Sons.tocar(com.games.herti.Ferramentas.Sons.MOEDA);
                    Suporte.mensagem(this, Textos.t(Textos.OFERTA_STARTER_COMPRADO));
                    dialog.dismiss();
                    if (aoComprar != null) aoComprar.run();
                }));
        FonteIdioma.aplicarFonteSistemaQuandoNecessario(lista);
        dialog.show();
    }

    private View criarIconeOferta(int icone) {
        ImageView img = new ImageView(this);
        img.setImageResource(icone);
        img.setScaleType(ImageView.ScaleType.FIT_CENTER);
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(getDp(84), getDp(84));
        params.gravity = android.view.Gravity.CENTER_HORIZONTAL;
        params.topMargin = getDp(4);
        params.bottomMargin = getDp(8);
        img.setLayoutParams(params);
        return img;
    }

    /** Linha de vantagem/conteúdo da oferta: ícone, título dourado e descrição. */
    private View criarLinhaVantagem(int icone, String titulo, String descricao) {
        LinearLayout linha = new LinearLayout(this);
        linha.setOrientation(LinearLayout.HORIZONTAL);
        linha.setGravity(android.view.Gravity.CENTER_VERTICAL);
        linha.setPadding(getDp(12), getDp(8), getDp(12), getDp(8));
        linha.setBackgroundResource(R.drawable.bg_opcao_menu);
        ImageView img = new ImageView(this);
        img.setImageResource(icone);
        img.setScaleType(ImageView.ScaleType.FIT_CENTER);
        linha.addView(img, new LinearLayout.LayoutParams(getDp(36), getDp(36)));
        LinearLayout textos = new LinearLayout(this);
        textos.setOrientation(LinearLayout.VERTICAL);
        TextView txtTitulo = new TextView(this);
        txtTitulo.setText(titulo);
        txtTitulo.setTextColor(ContextCompat.getColor(this, R.color.ui_destaque_claro));
        txtTitulo.setTypeface(FonteIdioma.getTypefaceComFallback(this, R.font.averiaseriflibre_regular, Typeface.BOLD));
        TamanhoUI.aplicarTexto(txtTitulo, 16);
        textos.addView(txtTitulo);
        TextView txtDesc = new TextView(this);
        txtDesc.setText(descricao);
        txtDesc.setTextColor(ContextCompat.getColor(this, R.color.ui_texto_apagado));
        txtDesc.setTypeface(FonteIdioma.getTypefaceComFallback(this, R.font.averiaseriflibre_regular, Typeface.NORMAL));
        TamanhoUI.aplicarTexto(txtDesc, 13);
        textos.addView(txtDesc);
        LinearLayout.LayoutParams paramsTextos = new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f);
        paramsTextos.setMarginStart(getDp(12));
        linha.addView(textos, paramsTextos);
        LinearLayout.LayoutParams paramsLinha = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        paramsLinha.setMargins(0, getDp(4), 0, getDp(4));
        linha.setLayoutParams(paramsLinha);
        return linha;
    }

    /** Botão laranja de compra (mesmo estilo dos preços da Loja). */
    private View criarBotaoCompraOferta(String texto, View.OnClickListener click) {
        TextView botao = new TextView(this);
        botao.setText(texto);
        botao.setGravity(android.view.Gravity.CENTER);
        botao.setBackgroundResource(R.drawable.btn_jogar_compacto);
        botao.setTextColor(getColor(R.color.ui_botao_texto));
        botao.setTypeface(ResourcesCompat.getFont(this, R.font.berkshireswash_regular));
        botao.setIncludeFontPadding(false);
        botao.setTextSize(TypedValue.COMPLEX_UNIT_SP, 22);
        botao.setShadowLayer(2f, 0f, 1f, 0xAA000000);
        botao.setPadding(getDp(12), 0, getDp(12), getDp(4));
        botao.setOnClickListener(click);
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, getDp(52));
        params.topMargin = getDp(14);
        botao.setLayoutParams(params);
        return botao;
    }

    private View criarSeloOferta(String texto) {
        TextView selo = new TextView(this);
        selo.setText("✦ " + texto + " ✦");
        selo.setGravity(android.view.Gravity.CENTER);
        selo.setTextColor(ContextCompat.getColor(this, R.color.menu_ouro));
        selo.setTypeface(ResourcesCompat.getFont(this, R.font.berkshireswash_regular));
        selo.setTextSize(TypedValue.COMPLEX_UNIT_SP, 22);
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, getDp(52));
        params.topMargin = getDp(10);
        selo.setLayoutParams(params);
        return selo;
    }

    // ===================== Configurações =====================

    /** Botão de configurações do topo: idioma e som, no painel dourado do menu. */
    public void abrirConfiguracoes() {
        LinearLayout lista = new LinearLayout(this);
        lista.setOrientation(LinearLayout.VERTICAL);
        Dialog dialog = criarDialogPainel(Textos.t(Textos.MENU_CONFIG), lista);

        lista.addView(criarLinhaOpcao(
                getEmojiBandeiraIdioma(IdiomaManager.getIdioma()), null,
                Textos.t(Textos.CONFIG_IDIOMA),
                getNomeNativoIdioma(IdiomaManager.getIdioma()),
                false,
                v -> {
                    dialog.dismiss();
                    abrirPickerIdioma();
                }));
        lista.addView(criarLinhaOpcao(
                null, somDesligado() ? R.drawable.som_nao : R.drawable.som_sim,
                getTextoSom(), null, false,
                v -> {
                    boolean somSalvo = somDesligado();
                    SharedPrefUtil.saveBoolean(getApplicationContext(), SharedPrefUtil.PREF_SOM, !somSalvo);
                    ConfiguracoesUsuario.desativarSom = !somSalvo;
                    com.games.herti.Ferramentas.Sons.definirSomAtivo(
                            this, somSalvo, com.games.herti.Ferramentas.Sons.MUSICA_MENU);
                    ((ImageView) v.findViewWithTag(TAG_ICONE_OPCAO)).setImageResource(
                            somDesligado() ? R.drawable.som_nao : R.drawable.som_sim);
                    ((TextView) v.findViewWithTag(TAG_TEXTO_OPCAO)).setText(getTextoSom());
                }));
        lista.addView(criarLinhaOpcao(
                null, R.drawable.ic_tutorial, Textos.t(Textos.CONFIG_TUTORIAL), null, false,
                v -> {
                    dialog.dismiss();
                    abrirTutorial();
                }));
        if (isBuildTeste()) {
            lista.addView(criarLinhaOpcao(
                    "🎨", null, "Estilo visual", EstiloUI.NOMES[EstiloUI.de(this)], false,
                    v -> {
                        dialog.dismiss();
                        abrirPickerEstilo();
                    }));
            lista.addView(criarLinhaOpcao(
                    "🔶", null, "Botões",
                    EstiloUI.de(this) == EstiloUI.ARCANO_AZUL
                            ? EstiloUI.NOMES_BOTAO[EstiloUI.formatoEscolhido(this)] : "Arcano azul", false,
                    v -> {
                        dialog.dismiss();
                        abrirPickerBotao();
                    }));
            lista.addView(criarLinhaOpcao(
                    "🪙", null, "Moedas",
                    EstiloUI.de(this) == EstiloUI.ARCANO_AZUL
                            ? EstiloUI.NOMES_MOEDAS[EstiloUI.moedasDe(this)] : "Arcano azul", false,
                    v -> {
                        dialog.dismiss();
                        abrirPickerMoedas();
                    }));
            lista.addView(criarLinhaOpcao(
                    "🛠", null, Textos.t(Textos.CONFIG_DEV), null, false,
                    v -> {
                        dialog.dismiss();
                        abrirDesenvolvedor();
                    }));
        }

        dialog.show();
    }

    /** Escolha do estilo visual (teste): cada opção mostra um painel e um botão no próprio estilo. */
    private void abrirPickerEstilo() {
        LinearLayout lista = new LinearLayout(this);
        lista.setOrientation(LinearLayout.VERTICAL);
        Dialog dialog = criarDialogPainel("Estilo visual", lista);
        int atual = EstiloUI.de(this);
        for (int estilo = 0; estilo < EstiloUI.NOMES.length; estilo++) {
            int opcao = estilo;
            android.content.Context contexto = EstiloUI.contexto(getApplicationContext(), opcao);
            lista.addView(criarAmostraEstilo(contexto, EstiloUI.NOMES[opcao], opcao == atual, v -> {
                dialog.dismiss();
                if (opcao == atual) return;
                EstiloUI.escolher(getApplicationContext(), opcao);
                recreate();
            }));
        }
        dialog.show();
    }

    /** Escolha do formato dos botões do Arcano azul (teste); escolher um já liga o Arcano azul. */
    private void abrirPickerBotao() {
        LinearLayout lista = new LinearLayout(this);
        lista.setOrientation(LinearLayout.VERTICAL);
        Dialog dialog = criarDialogPainel("Botões", lista);
        int atual = EstiloUI.de(this) == EstiloUI.ARCANO_AZUL ? EstiloUI.formatoEscolhido(this) : -1;
        for (int formato = 0; formato < EstiloUI.NOMES_BOTAO.length; formato++) {
            int opcao = formato;
            android.content.Context contexto = EstiloUI.contexto(
                    getApplicationContext(), EstiloUI.ARCANO_AZUL, opcao, EstiloUI.MOEDAS_CRISTAL);
            lista.addView(criarAmostraEstilo(contexto, EstiloUI.NOMES_BOTAO[opcao], opcao == atual, v -> {
                dialog.dismiss();
                if (opcao == atual) return;
                EstiloUI.escolherFormato(getApplicationContext(), opcao);
                recreate();
            }));
        }
        dialog.show();
    }

    /** Escolha do mostrador de moedas do Arcano azul (teste); escolher um já liga o Arcano azul. */
    private void abrirPickerMoedas() {
        LinearLayout lista = new LinearLayout(this);
        lista.setOrientation(LinearLayout.VERTICAL);
        Dialog dialog = criarDialogPainel("Moedas", lista);
        int atual = EstiloUI.de(this) == EstiloUI.ARCANO_AZUL ? EstiloUI.moedasDe(this) : -1;
        for (int moedas = 0; moedas < EstiloUI.NOMES_MOEDAS.length; moedas++) {
            int opcao = moedas;
            android.content.Context contexto = EstiloUI.contexto(getApplicationContext(),
                    EstiloUI.ARCANO_AZUL, EstiloUI.formatoEscolhido(this), opcao);
            String titulo = EstiloUI.NOMES_MOEDAS[opcao] + (opcao == atual ? "\nEm uso" : "");
            lista.addView(criarAmostra(contexto, titulo, opcao == atual, criarAmostraMoedas(contexto, opcao), v -> {
                dialog.dismiss();
                if (opcao == atual) return;
                EstiloUI.escolherMoedas(getApplicationContext(), opcao);
                recreate();
            }));
        }
        dialog.show();
    }

    /** Cópia do mostrador da barra do topo, com o saldo de agora. */
    private View criarAmostraMoedas(android.content.Context contexto, int moedas) {
        LinearLayout mostrador = new LinearLayout(this);
        mostrador.setGravity(android.view.Gravity.CENTER_VERTICAL);
        mostrador.setBackground(contexto.getDrawable(R.drawable.bg_ouro_navbar));
        mostrador.setPadding(getDp(6), 0, getDp(16), 0);
        ImageView moeda = new ImageView(this);
        moeda.setImageResource(R.drawable.ic_nav_moeda);
        mostrador.addView(moeda, new LinearLayout.LayoutParams(getDp(36), getDp(36)));
        TextView valor = new TextView(this);
        valor.setText(txtOuroNavbar.getText());
        valor.setGravity(android.view.Gravity.END);
        valor.setIncludeFontPadding(false);
        valor.setTextColor(contexto.getColor(R.color.menu_creme));
        valor.setTypeface(ResourcesCompat.getFont(this, R.font.lugate_regular));
        valor.setShadowLayer(2f, 0f, 1.5f, 0xAA000000);
        TamanhoUI.aplicarTexto(valor, 22);
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f);
        params.setMarginStart(getDp(8));
        mostrador.addView(valor, params);
        ajustarMostradorMoedas(mostrador, moedas);
        mostrador.setLayoutParams(new LinearLayout.LayoutParams(getDp(130), getDp(48)));
        return mostrador;
    }

    /** Acerta a moeda e o texto ao fundo escolhido; as medidas partem da moeda de 36dp do layout. */
    private static void ajustarMostradorMoedas(LinearLayout mostrador, int moedas) {
        View moeda = mostrador.getChildAt(0);
        ViewGroup.LayoutParams params = moeda.getLayoutParams();
        int lado = params.width;
        int fim = mostrador.getPaddingEnd();
        if (moedas == EstiloUI.MOEDAS_SALTADO) {
            // Moeda na altura toda da barra, por cima da ponta do encaixe.
            params.width = params.height = lado * 48 / 36;
            moeda.setLayoutParams(params);
            mostrador.setPaddingRelative(0, 0, fim * 12 / 16, 0);
        } else if (moedas == EstiloUI.MOEDAS_PLACA) {
            // Centraliza na face da placa, acima da base escura.
            mostrador.setPaddingRelative(lado * 7 / 36, 0, fim * 14 / 16, lado * 3 / 36);
        } else if (moedas == EstiloUI.MOEDAS_EMBUTIDO) {
            mostrador.setPaddingRelative(lado * 7 / 36, 0, fim * 14 / 16, 0);
        }
    }

    private View criarAmostraEstilo(android.content.Context contexto, String titulo, boolean emUso,
                                    View.OnClickListener click) {
        TextView botao = new TextView(this);
        botao.setText(emUso ? "Em uso" : "Usar");
        botao.setGravity(android.view.Gravity.CENTER);
        botao.setTextColor(contexto.getColor(R.color.ui_botao_texto));
        botao.setTypeface(ResourcesCompat.getFont(this, R.font.berkshireswash_regular));
        botao.setShadowLayer(2f, 0f, 1f, 0xAA000000);
        botao.setBackground(contexto.getDrawable(R.drawable.btn_jogar_compacto));
        TamanhoUI.aplicarTexto(botao, 17);
        botao.setLayoutParams(new LinearLayout.LayoutParams(getDp(130), getDp(44)));
        return criarAmostra(contexto, titulo, emUso, botao, click);
    }

    /** Painel com o nome da opção e a peça de exemplo ao lado. */
    private View criarAmostra(android.content.Context contexto, String titulo, boolean emUso, View peca,
                              View.OnClickListener click) {
        LinearLayout amostra = new LinearLayout(this);
        amostra.setGravity(android.view.Gravity.CENTER_VERTICAL);
        amostra.setBackground(contexto.getDrawable(R.drawable.bg_painel_menu));
        amostra.setPadding(getDp(20), getDp(12), getDp(16), getDp(12));
        amostra.setMinimumHeight(getDp(72));
        amostra.setOnClickListener(click);

        TextView nome = new TextView(this);
        nome.setText(titulo);
        nome.setTextColor(contexto.getColor(emUso ? R.color.ui_destaque_claro : R.color.ui_texto));
        nome.setTypeface(FonteIdioma.getTypefaceComFallback(this, R.font.averiaseriflibre_regular, Typeface.BOLD));
        TamanhoUI.aplicarTexto(nome, 18);
        amostra.addView(nome, new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));

        amostra.addView(peca);

        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        params.bottomMargin = getDp(10);
        amostra.setLayoutParams(params);
        return amostra;
    }

    /** Repete o tutorial da primeira partida; no fim volta para o menu. */
    private void abrirTutorial() {
        com.games.herti.Ferramentas.PortalTransicao.abrir(findViewById(android.R.id.content), () -> {
            if (isFinishing()) return;
            Intent intent = new Intent(this, SalaNovoModoActivity.class);
            intent.putExtra(com.games.herti.Ferramentas.PortalTransicao.EXTRA_PORTAL, true);
            intent.putExtra(SalaNovoModoActivity.EXTRA_TUTORIAL, true);
            intent.putExtra(SalaNovoModoActivity.EXTRA_TUTORIAL_AVULSO, true);
            startActivity(intent);
            overridePendingTransition(0, 0);
        });
    }

    /** Linha "Modo dev": liga/desliga na hora, trocando só a própria linha (a janela fica aberta). */
    private View criarLinhaModoDev(LinearLayout lista) {
        return criarLinhaOpcao(
                "🧪", null, Textos.t(Textos.CONFIG_DEV_MODO), getTextoModoDev(), isModoDev(),
                v -> {
                    SharedPrefUtil.saveBoolean(getApplicationContext(), SharedPrefUtil.PREF_MODO_DEV, !isModoDev());
                    int indice = lista.indexOfChild(v);
                    if (indice < 0) return;
                    View nova = criarLinhaModoDev(lista);
                    FonteIdioma.aplicarFonteSistemaQuandoNecessario(nova);
                    lista.removeViewAt(indice);
                    lista.addView(nova, indice);
                });
    }

    /** Modo desenvolvedor: ligado na janela Desenvolvedor e só no build de teste. */
    private boolean isModoDev() {
        return isBuildTeste() && SharedPrefUtil.loadBoolean(getApplicationContext(), SharedPrefUtil.PREF_MODO_DEV, false);
    }

    private String getTextoModoDev() {
        return Textos.t(isModoDev() ? Textos.CONFIG_DEV_MODO_ON : Textos.CONFIG_DEV_MODO_OFF);
    }

    /** Build de teste (debuggable): só nele aparece a janela de desenvolvedor. */
    private boolean isBuildTeste() {
        return (getApplicationInfo().flags & android.content.pm.ApplicationInfo.FLAG_DEBUGGABLE) != 0;
    }

    /** Configurações > Desenvolvedor: +1000 moedas, música da partida e resetar progresso. */
    private void abrirDesenvolvedor() {
        if (!isBuildTeste()) return;
        LinearLayout lista = new LinearLayout(this);
        lista.setOrientation(LinearLayout.VERTICAL);
        Dialog dialog = criarDialogPainel(Textos.t(Textos.CONFIG_DEV), lista);

        lista.addView(criarLinhaModoDev(lista));
        lista.addView(criarLinhaOpcao(
                "🪙", null, Textos.t(Textos.CONFIG_DEV_OURO), null, false,
                v -> {
                    com.games.herti.Ferramentas.Progresso.adicionarOuro(1000);
                    com.games.herti.Ferramentas.Sons.tocar(com.games.herti.Ferramentas.Sons.MOEDA);
                }));
        lista.addView(criarLinhaOpcao(
                "🎵", null,
                Textos.t(Textos.CONFIG_MUSICA_PARTIDA),
                getNomeMusicaPartida(com.games.herti.Ferramentas.Sons.opcaoMusicaPartida(this)),
                false,
                v -> {
                    dialog.dismiss();
                    abrirPickerMusicaPartida();
                }));
        lista.addView(criarLinhaOpcao(
                "👑", null, Textos.t(Textos.CONFIG_DEV_RESETAR_OFERTAS), null, false,
                v -> {
                    Progresso.resetarOfertas(getApplicationContext());
                    dialog.dismiss();
                    recreate();
                }));
        lista.addView(criarLinhaOpcao(
                "♻", null, Textos.t(Textos.HOME_RESETAR), null, false,
                v -> {
                    // Sem confirmação: reseta direto (janela só de teste).
                    dialog.dismiss();
                    com.games.herti.GameController.GerenciadorNivelBot.resetarFases(this);
                    com.games.herti.Ferramentas.Progresso.resetarCartas();
                    SharedPrefUtil.saveInt(getApplicationContext(),
                            SharedPrefUtil.PREF_SOBREVIVENCIA_RECORDE, 0);
                    recreate();
                }));
        dialog.show();
    }

    private String getNomeMusicaPartida(String opcao) {
        return Textos.t(com.games.herti.Ferramentas.Sons.MUSICA_PARTIDA_OPCAO_TAVERNA.equals(opcao)
                ? Textos.CONFIG_MUSICA_TAVERNA : Textos.CONFIG_MUSICA_CLASSICA);
    }

    /** Escolha da música de fundo da partida: a clássica ou a "Taverna". */
    private void abrirPickerMusicaPartida() {
        LinearLayout lista = new LinearLayout(this);
        lista.setOrientation(LinearLayout.VERTICAL);
        Dialog dialog = criarDialogPainel(Textos.t(Textos.CONFIG_MUSICA_PARTIDA), lista);
        String atual = com.games.herti.Ferramentas.Sons.opcaoMusicaPartida(this);
        for (String opcao : new String[]{
                com.games.herti.Ferramentas.Sons.MUSICA_PARTIDA_OPCAO_CLASSICA,
                com.games.herti.Ferramentas.Sons.MUSICA_PARTIDA_OPCAO_TAVERNA}) {
            lista.addView(criarLinhaOpcao(
                    "🎵", null, getNomeMusicaPartida(opcao), null,
                    opcao.equals(atual),
                    v -> {
                        SharedPrefUtil.saveString(getApplicationContext(),
                                SharedPrefUtil.PREF_MUSICA_PARTIDA, opcao);
                        dialog.dismiss();
                        abrirDesenvolvedor();
                    }));
        }
        dialog.show();
    }

    private static final String TAG_ICONE_OPCAO = "icone_opcao";
    private static final String TAG_TEXTO_OPCAO = "texto_opcao";

    private boolean somDesligado() {
        return SharedPrefUtil.loadBoolean(getApplicationContext(), SharedPrefUtil.PREF_SOM, false);
    }

    private String getTextoSom() {
        return Textos.t(somDesligado() ? Textos.CONFIG_AUDIO_OFF : Textos.CONFIG_AUDIO_ON);
    }

    /**
     * Janela no estilo escuro do menu (PainelMenu): faixa de título, filete laranja,
     * itens com losango e "Fechar" no rodapé.
     */
    private Dialog criarDialogPainel(String tituloTexto, View conteudoPainel) {
        Dialog dialog = new Dialog(this);
        dialog.requestWindowFeature(Window.FEATURE_NO_TITLE);

        LinearLayout painel = PainelMenu.criar(this, tituloTexto);
        LinearLayout conteudo = PainelMenu.conteudo(painel);
        conteudo.addView(conteudoPainel, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT));

        TextView fechar = PainelMenu.criarRodape(this, Textos.t(Textos.HOME_FECHAR));
        fechar.setOnClickListener(v -> dialog.dismiss());
        conteudo.addView(fechar, PainelMenu.paramsRodape(this));

        FonteIdioma.aplicarFonteSistemaQuandoNecessario(painel);
        dialog.setContentView(painel);

        Window janela = dialog.getWindow();
        if (janela != null) {
            janela.setBackgroundDrawable(new android.graphics.drawable.ColorDrawable(android.graphics.Color.TRANSPARENT));
            int largura = Math.min(getResources().getDisplayMetrics().widthPixels - 2 * getDp(20), getDp(400));
            janela.setLayout(largura, ViewGroup.LayoutParams.WRAP_CONTENT);
            janela.setDimAmount(0.75f);
            janela.addFlags(WindowManager.LayoutParams.FLAG_DIM_BEHIND);
        }
        return dialog;
    }

    /** Linha de opção: losango (laranja se selecionada), ícone ou bandeira, texto, valor e seta. */
    private View criarLinhaOpcao(@Nullable String emoji, @Nullable Integer icone, String texto,
                                 @Nullable String valor, boolean selecionada, View.OnClickListener click) {
        LinearLayout linha = new LinearLayout(this);
        linha.setOrientation(LinearLayout.HORIZONTAL);
        linha.setGravity(android.view.Gravity.CENTER_VERTICAL);
        linha.setPadding(getDp(12), getDp(6), getDp(14), getDp(6));
        linha.setMinimumHeight(getDp(52));
        linha.setBackgroundResource(R.drawable.bg_opcao_menu);
        linha.setSelected(selecionada);

        ImageView losango = new ImageView(this);
        losango.setImageResource(selecionada ? R.drawable.ic_losango_ativo : R.drawable.ic_losango);
        linha.addView(losango, new LinearLayout.LayoutParams(getDp(16), getDp(16)));

        LinearLayout.LayoutParams paramsIcone = new LinearLayout.LayoutParams(getDp(26), getDp(26));
        paramsIcone.setMarginStart(getDp(12));
        if (icone != null) {
            ImageView img = new ImageView(this);
            img.setTag(TAG_ICONE_OPCAO);
            img.setImageResource(icone);
            img.setColorFilter(ContextCompat.getColor(this, R.color.ui_texto), android.graphics.PorterDuff.Mode.SRC_IN);
            img.setScaleType(ImageView.ScaleType.FIT_CENTER);
            int folga = getDp(3);
            img.setPadding(folga, folga, folga, folga);
            linha.addView(img, paramsIcone);
        } else if (emoji != null) {
            TextView bandeira = new TextView(this);
            bandeira.setGravity(android.view.Gravity.CENTER);
            bandeira.setText(emoji);
            TamanhoUI.aplicarTexto(bandeira, 18);
            bandeira.setTypeface(FonteIdioma.getTypefaceSistema(bandeira.getTypeface()));
            bandeira.setIncludeFontPadding(false);
            linha.addView(bandeira, paramsIcone);
        }

        TextView txt = new TextView(this);
        txt.setTag(TAG_TEXTO_OPCAO);
        txt.setText(texto);
        txt.setMaxLines(1);
        txt.setEllipsize(android.text.TextUtils.TruncateAt.END);
        txt.setTextColor(ContextCompat.getColor(this, selecionada ? R.color.ui_destaque_claro : R.color.ui_texto));
        txt.setTypeface(FonteIdioma.getTypefaceComFallback(this,
                R.font.averiaseriflibre_regular, Typeface.BOLD));
        TamanhoUI.aplicarTexto(txt, 17);
        LinearLayout.LayoutParams paramsTexto = new LinearLayout.LayoutParams(
                0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f);
        paramsTexto.setMarginStart(getDp(12));
        linha.addView(txt, paramsTexto);

        if (valor != null) {
            TextView txtValor = new TextView(this);
            txtValor.setText(valor);
            txtValor.setMaxLines(1);
            txtValor.setTextColor(ContextCompat.getColor(this, R.color.ui_texto_apagado));
            txtValor.setTypeface(FonteIdioma.getTypefaceComFallback(this,
                    R.font.averiaseriflibre_regular, Typeface.NORMAL));
            TamanhoUI.aplicarTexto(txtValor, 15);
            linha.addView(txtValor);

            TextView seta = new TextView(this);
            seta.setText("›");
            seta.setTextColor(ContextCompat.getColor(this, R.color.ui_texto_apagado));
            TamanhoUI.aplicarTexto(seta, 22);
            seta.setIncludeFontPadding(false);
            LinearLayout.LayoutParams paramsSeta = new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT);
            paramsSeta.setMarginStart(getDp(8));
            linha.addView(seta, paramsSeta);
        }

        LinearLayout.LayoutParams paramsLinha = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        paramsLinha.setMargins(0, getDp(4), 0, getDp(4));
        linha.setLayoutParams(paramsLinha);
        linha.setOnClickListener(click);
        return linha;
    }

    private void abrirPickerIdioma() {
        LinearLayout lista = new LinearLayout(this);
        lista.setOrientation(LinearLayout.VERTICAL);

        android.widget.ScrollView rolagem = new android.widget.ScrollView(this) {
            @Override
            protected void onMeasure(int widthMeasureSpec, int heightMeasureSpec) {
                int alturaMaxima = Math.round(getResources().getDisplayMetrics().heightPixels * 0.55f);
                super.onMeasure(widthMeasureSpec,
                        MeasureSpec.makeMeasureSpec(alturaMaxima, MeasureSpec.AT_MOST));
            }
        };
        rolagem.setVerticalScrollBarEnabled(false);
        rolagem.setOverScrollMode(View.OVER_SCROLL_NEVER);
        rolagem.addView(lista);

        Dialog dialog = criarDialogPainel(Textos.t(Textos.CONFIG_IDIOMA), rolagem);
        for (Idioma idioma : Idioma.values()) {
            lista.addView(criarLinhaOpcao(
                    getEmojiBandeiraIdioma(idioma), null,
                    getNomeNativoIdioma(idioma), null,
                    idioma == IdiomaManager.getIdioma(),
                    v -> {
                        IdiomaManager.setIdioma(this, idioma);
                        logicasEspeciais();
                        abrirHome();
                        dialog.dismiss();
                    }));
        }
        dialog.show();
    }

    private String getEmojiBandeiraIdioma(Idioma idioma) {
        if (idioma == Idioma.PT_BR) return "🇧🇷";
        if (idioma == Idioma.DE) return "🇩🇪";
        if (idioma == Idioma.EN) return "🇺🇸";
        if (idioma == Idioma.ES) return "🇪🇸";
        if (idioma == Idioma.JA) return "🇯🇵";
        if (idioma == Idioma.KO) return "🇰🇷";
        if (idioma == Idioma.ZH_CN) return "🇨🇳";
        if (idioma == Idioma.RU) return "🇷🇺";
        if (idioma == Idioma.TR) return "🇹🇷";
        if (idioma == Idioma.ID) return "🇮🇩";
        if (idioma == Idioma.TH) return "🇹🇭";
        if (idioma == Idioma.HI) return "🇮🇳";
        return "🇺🇸";
    }

    private String getNomeNativoIdioma(Idioma idioma) {
        if (idioma == Idioma.PT_BR) return "Português";
        if (idioma == Idioma.DE) return "Deutsch";
        if (idioma == Idioma.EN) return "English";
        if (idioma == Idioma.ES) return "Español";
        if (idioma == Idioma.JA) return "日本語";
        if (idioma == Idioma.KO) return "한국어";
        if (idioma == Idioma.ZH_CN) return "简体中文";
        if (idioma == Idioma.RU) return "Русский";
        if (idioma == Idioma.TR) return "Türkçe";
        if (idioma == Idioma.ID) return "Bahasa Indonesia";
        if (idioma == Idioma.TH) return "ไทย";
        if (idioma == Idioma.HI) return "हिन्दी";
        return idioma.codigo;
    }

    private int getDp(int valor) {
        return TamanhoUI.px(this, valor);
    }

    @Override
    public void onWindowFocusChanged(boolean hasFocus) {
        super.onWindowFocusChanged(hasFocus);
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, @Nullable Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (resultCode == Activity.RESULT_OK) {
            int anunciosCount = SharedPrefUtil.loadInt(getApplicationContext(), SharedPrefUtil.PREF_ANUNCIOS_COUNT, 0);
            int tarefaCount = SharedPrefUtil.loadInt(getApplicationContext(), SharedPrefUtil.PREF_TAREFA_PACK, 0);
            boolean vaiCarregarCaixa = tarefaCount > 4;
            boolean solicitouAd = false;
            boolean removeAdsComprado = GerenciadorRemoveAds.temRemoveAds(getApplicationContext());
            // Modo dev: sem anúncio (nem a espera no lugar dele) e sem mexer no contador.
            boolean modoDev = Progresso.modoDev();

            if (!modoDev && !removeAdsComprado) {
                if(anunciosCount >= 5){
                    if(ConfiguracoesUsuario.internetDisponivel(getApplicationContext())){
                        SharedPrefUtil.saveInt(getApplicationContext(), SharedPrefUtil.PREF_ANUNCIOS_COUNT, 0);
                        AdMobHelper.loadInterstitialAd(this);
                        solicitouAd = true;
                    }
                }
                else{
                    SharedPrefUtil.saveInt(getApplicationContext(), SharedPrefUtil.PREF_ANUNCIOS_COUNT, anunciosCount+1);
                }
            } else if (removeAdsComprado && anunciosCount != 0) {
                SharedPrefUtil.saveInt(getApplicationContext(), SharedPrefUtil.PREF_ANUNCIOS_COUNT, 0);
            }

            if (!modoDev && !removeAdsComprado && !solicitouAd && !vaiCarregarCaixa) {
                AdMobHelper.mostrarLoadingSemAd(this);
            }

            int recompensaCount = SharedPrefUtil.loadInt(getApplicationContext(), SharedPrefUtil.PREF_ANUNCIO_REWARDED, 0);
            SharedPrefUtil.saveInt(getApplicationContext(), SharedPrefUtil.PREF_ANUNCIO_REWARDED, recompensaCount+1);

            if(vaiCarregarCaixa){
                SharedPrefUtil.saveInt(getApplicationContext(), SharedPrefUtil.PREF_TAREFA_PACK, 0);
                processandoRequests(true);
                ConfiguracoesUsuario.comprarCaixa("caixaDoHeroi", ()->{
                    processandoRequests(false);
                    abrirHome();
                });
            }
            else{
                abrirHome();
            }

        }
    }

}
