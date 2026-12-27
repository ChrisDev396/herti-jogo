package com.games.herti;

import android.animation.Animator;
import android.animation.AnimatorListenerAdapter;
import android.animation.AnimatorSet;
import android.animation.ObjectAnimator;
import android.content.Context;
import android.graphics.ColorFilter;
import android.graphics.ColorMatrix;
import android.graphics.ColorMatrixColorFilter;
import android.graphics.Path;
import android.graphics.drawable.Drawable;
import android.os.Handler;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;

import androidx.constraintlayout.widget.ConstraintLayout;

import com.games.herti.Ferramentas.ItemValor;
import com.games.herti.Ferramentas.TamanhoUI;
import com.games.herti.GameController.CartaBase;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

public class SalaNovoModoMao {
    public static final float ESCALA_CARTA_ARRASTE = 1.1f;

    private static final long DELAY_ENTRE_CARTAS = 70L;
    private static final long DURACAO_ENTRADA = 600L;
    private static final long DURACAO_AJUSTE_LEQUE = 180L;
    // Leque em arco: giro entre cartas vizinhas, abertura total máxima e espaçamento ideal (fração da largura).
    private static final float PASSO_ROTACAO_MAXIMO_LEQUE = 6f;
    private static final float ABERTURA_MAXIMA_LEQUE = 36f;
    private static final float ESPACAMENTO_IDEAL_LEQUE = 0.62f;
    private static final float MARGEM_LATERAL_LEQUE_DP = 6f;
    private static final ColorFilter FILTRO_SEM_MANA = criarFiltroSemMana();
    /** Carta congelada (minion 5): azul-gelo e mais clara. */
    private static final ColorFilter FILTRO_CONGELADA = new android.graphics.ColorMatrixColorFilter(new float[]{
            0.45f, 0.10f, 0.05f, 0, 40,
            0.10f, 0.55f, 0.10f, 0, 70,
            0.10f, 0.15f, 0.70f, 0, 120,
            0, 0, 0, 1, 0});

    private final Context context;
    private final List<CartaBase> maoJogador;
    private final Handler handler;
    private final boolean maoInimiga;
    private final Map<View, AnimatorSet> animacoesEntrada = new HashMap<>();
    private final Map<CartaBase, EntradaPendente> entradasPendentes = new HashMap<>();
    private final List<CartaBase> novasCartasAguardandoEntrada = new ArrayList<>();
    private final List<CartaBase> ordemVisualMao = new ArrayList<>();

    private int versaoEntrada;
    private Runnable onEntradaCartaConcluida;
    /** Entrada em espera (ex.: drops de talento da Campanha): as cartas ficam ocultas até {@link #retomarEntrada()}. */
    private boolean entradaPausada;
    private final List<Runnable> entradasAdiadas = new ArrayList<>();

    public SalaNovoModoMao(Context context, List<CartaBase> maoJogador, Handler handler) {
        this(context, maoJogador, handler, false);
    }

    public SalaNovoModoMao(Context context, List<CartaBase> maoJogador, Handler handler, boolean maoInimiga) {
        this.context = context;
        this.maoJogador = maoJogador;
        this.handler = handler;
        this.maoInimiga = maoInimiga;
    }

    public void setOnEntradaCartaConcluida(Runnable onEntradaCartaConcluida) {
        this.onEntradaCartaConcluida = onEntradaCartaConcluida;
    }

    public boolean temEntradaCartaPendente() {
        return !entradasPendentes.isEmpty() || !animacoesEntrada.isEmpty();
    }

    /** Prepara a próxima entrada sem soltá-la: as cartas ficam ocultas até {@link #retomarEntrada()}. */
    public void pausarEntrada() {
        entradaPausada = true;
    }

    /** Solta a entrada que estava em espera, carta por carta. */
    public void retomarEntrada() {
        entradaPausada = false;
        List<Runnable> adiadas = new ArrayList<>(entradasAdiadas);
        entradasAdiadas.clear();
        for (int i = 0; i < adiadas.size(); i++) {
            handler.postDelayed(adiadas.get(i), i * DELAY_ENTRE_CARTAS);
        }
    }

    public void animarEntrada(int ordemInicial) {
        cancelarEntradasPendentes();
        esconderSlotsVazios();
        entradasAdiadas.clear();

        int versaoAnimacao = versaoEntrada;
        List<CartaBase> cartasAtivas = getCartasAtivas();
        int quantidade = cartasAtivas.size();
        aplicarSobreposicaoLeque(cartasAtivas);

        for (int i = 0; i < quantidade; i++) {
            CartaBase carta = cartasAtivas.get(i);
            ConstraintLayout viewCarta = (ConstraintLayout) carta.view(CartaBase.VIEW_CARTA);
            ConstraintLayout.LayoutParams paramsDestino = getParamsCarta(i, quantidade);
            float rotacaoDestino = getRotacaoCarta(i, quantidade);

            prepararCartaParaEntrada(viewCarta, paramsDestino, rotacaoDestino);
            registrarEntradaPendente(carta, viewCarta, paramsDestino, rotacaoDestino);

            int ordem = ordemInicial + i;
            Runnable entrada = () -> {
                if (versaoAnimacao != versaoEntrada) {
                    return;
                }
                if (!cartaAtiva(carta)) {
                    entradasPendentes.remove(carta);
                    notificarEntradaCartaConcluida();
                    return;
                }

                entradasPendentes.remove(carta);
                iniciarAnimacaoEntrada(carta, viewCarta, paramsDestino, rotacaoDestino, versaoAnimacao);
            };
            if (entradaPausada) {
                entradasAdiadas.add(entrada);
            } else {
                handler.postDelayed(entrada,
                        SalaNovoModoCampoAnimador.atrasoAbertura + Math.max(0, ordem) * DELAY_ENTRE_CARTAS);
            }
        }
    }

    public void ajustarLeque(boolean animar) {
        if (temEntradaCartaPendente()) {
            return;
        }

        if (!animar) {
            ordemVisualMao.clear();
            animarEntrada(0);
            return;
        }

        cancelarEntradasPendentes();
        esconderSlotsVazios();

        List<CartaBase> cartasAtivas = getCartasAtivas();
        int quantidade = cartasAtivas.size();
        aplicarSobreposicaoLeque(cartasAtivas);

        for (int i = 0; i < quantidade; i++) {
            CartaBase carta = cartasAtivas.get(i);
            ConstraintLayout viewCarta = (ConstraintLayout) carta.view(CartaBase.VIEW_CARTA);
            ConstraintLayout.LayoutParams paramsDestino = getParamsCarta(i, quantidade);
            float rotacaoDestino = getRotacaoCarta(i, quantidade);

            cancelarAnimacao(viewCarta);
            viewCarta.setPivotX(paramsDestino.width / 2f);
            viewCarta.setPivotY(maoInimiga ? 0f : paramsDestino.height);

            ajustarCartaNoLeque(viewCarta, paramsDestino, rotacaoDestino);
        }
    }

    public void ajustarLequeComEntradaNovas(List<CartaBase> cartasNovas) {
        if (cartasNovas == null || cartasNovas.isEmpty()) {
            ajustarLeque(true);
            return;
        }

        if (temEntradaCartaPendente()) {
            for (CartaBase carta : cartasNovas) {
                if (cartaAtiva(carta) && !novasCartasAguardandoEntrada.contains(carta)) {
                    novasCartasAguardandoEntrada.add(carta);
                    carta.view(CartaBase.VIEW_CARTA).setVisibility(View.INVISIBLE);
                }
            }
            return;
        }

        cancelarEntradasPendentes();
        esconderSlotsVazios();

        int versaoAnimacao = versaoEntrada;
        Set<CartaBase> novas = new HashSet<>(cartasNovas);
        List<CartaBase> cartasAtivas = getCartasAtivasComNovasNoFim(novas);
        int quantidade = cartasAtivas.size();
        int ordemEntrada = 0;
        aplicarSobreposicaoLeque(cartasAtivas);

        for (int i = 0; i < quantidade; i++) {
            CartaBase carta = cartasAtivas.get(i);
            ConstraintLayout viewCarta = (ConstraintLayout) carta.view(CartaBase.VIEW_CARTA);
            ConstraintLayout.LayoutParams paramsDestino = getParamsCarta(i, quantidade);
            float rotacaoDestino = getRotacaoCarta(i, quantidade);

            if (novas.contains(carta)) {
                prepararCartaParaEntrada(viewCarta, paramsDestino, rotacaoDestino);
                registrarEntradaPendente(carta, viewCarta, paramsDestino, rotacaoDestino);
                int ordem = ordemEntrada;
                ordemEntrada += 1;
                long delayEntrada = Math.max(0, ordem) * DELAY_ENTRE_CARTAS;

                handler.postDelayed(
                        () -> {
                            if (versaoAnimacao != versaoEntrada) {
                                return;
                            }
                            if (!cartaAtiva(carta)) {
                                entradasPendentes.remove(carta);
                                notificarEntradaCartaConcluida();
                                return;
                            }

                            entradasPendentes.remove(carta);
                            iniciarAnimacaoEntrada(carta, viewCarta, paramsDestino, rotacaoDestino, versaoAnimacao);
                        },
                        delayEntrada
                );
                continue;
            }

            cancelarAnimacao(viewCarta);
            viewCarta.setPivotX(paramsDestino.width / 2f);
            viewCarta.setPivotY(maoInimiga ? 0f : paramsDestino.height);
            ajustarCartaNoLeque(viewCarta, paramsDestino, rotacaoDestino);
        }
    }

    private List<CartaBase> getCartasAtivasComNovasNoFim(Set<CartaBase> cartasNovas) {
        return getCartasAtivasOrdenadas(cartasNovas);
    }

    private List<CartaBase> getCartasAtivasOrdenadas(Set<CartaBase> cartasNovas) {
        ordemVisualMao.removeIf(carta -> !cartaAtiva(carta)
                || (cartasNovas != null && cartasNovas.contains(carta)));

        for (CartaBase carta : maoJogador) {
            if (cartaAtiva(carta)
                    && (cartasNovas == null || !cartasNovas.contains(carta))
                    && !ordemVisualMao.contains(carta)) {
                ordemVisualMao.add(carta);
            }
        }

        if (cartasNovas != null) {
            for (CartaBase carta : maoJogador) {
                if (cartaAtiva(carta)
                        && cartasNovas.contains(carta)
                        && !ordemVisualMao.contains(carta)) {
                    ordemVisualMao.add(carta);
                }
            }
        }

        return new ArrayList<>(ordemVisualMao);
    }

    private void aplicarSobreposicaoLeque(List<CartaBase> cartasOrdenadas) {
        for (CartaBase carta : cartasOrdenadas) {
            if (carta == null || carta.viewMarcadores == null) {
                continue;
            }

            View viewCarta = carta.view(CartaBase.VIEW_CARTA);
            if (viewCarta != null) {
                viewCarta.bringToFront();
            }
        }
    }

    public void atualizarEstadoMana(int manaDisponivel) {
        for (CartaBase carta : maoJogador) {
            if (!cartaAtiva(carta)) {
                aplicarFiltroSemMana(carta, false);
                continue;
            }

            if (carta.congelada) {
                aplicarFiltro(carta, FILTRO_CONGELADA);
                continue;
            }
            aplicarFiltroSemMana(carta, getCustoMana(carta) > manaDisponivel);
        }
    }

    public void cancelarEntradasPendentes() {
        finalizarEntradasPendentesAtivas();
        versaoEntrada += 1;
    }

    /** A mão vai para o descarte: para na hora qualquer carta que ainda esteja chegando. */
    public void encerrarEntradas() {
        novasCartasAguardandoEntrada.clear();
        entradasAdiadas.clear();
        cancelarEntradasPendentes();
        for (View viewCarta : new ArrayList<>(animacoesEntrada.keySet())) {
            cancelarAnimacao(viewCarta);
        }
    }

    public void cancelarAnimacao(View viewCarta) {
        AnimatorSet animatorSet = animacoesEntrada.remove(viewCarta);
        if (animatorSet != null) {
            animatorSet.cancel();
        }

        viewCarta.animate().cancel();
        viewCarta.clearAnimation();
    }

    public ConstraintLayout.LayoutParams getParamsCarta(int indice) {
        return getParamsCarta(indice, Math.max(3, indice + 1));
    }

    public ConstraintLayout.LayoutParams getParamsCarta(int indice, int quantidade) {
        ViewGroup.LayoutParams tamanhoCarta = getTamanhoCarta();
        int larguraCarta = tamanhoCarta.width;
        int alturaCarta = tamanhoCarta.height;

        int centroX = (TamanhoUI.displayMetrics.widthPixels / 2) - (larguraCarta / 2);
        ConfiguracaoLeque configuracao = getConfiguracaoLeque(quantidade, larguraCarta);
        float centroLeque = (Math.max(1, quantidade) - 1) / 2f;
        float deslocamentoIndice = indice - centroLeque;
        int topLeque = getTopCartaLeque(larguraCarta, alturaCarta, indice, quantidade, centroX, configuracao.espacamento);

        ConstraintLayout.LayoutParams params = new ConstraintLayout.LayoutParams(larguraCarta, alturaCarta);
        params.topToTop = ConstraintLayout.LayoutParams.PARENT_ID;
        params.startToStart = ConstraintLayout.LayoutParams.PARENT_ID;
        params.leftMargin = centroX + Math.round(deslocamentoIndice * configuracao.espacamento);
        params.topMargin = maoInimiga
                ? TamanhoUI.displayMetrics.heightPixels - topLeque - alturaCarta
                : topLeque;

        return params;
    }

    public ViewGroup.LayoutParams getTamanhoCarta() {
        ViewGroup.LayoutParams tamanhoBase = TamanhoUI.getTamanhoCarta(true);
        return new ViewGroup.LayoutParams(tamanhoBase.width, tamanhoBase.height);
    }

    public ViewGroup.LayoutParams getTamanhoStatusCarta() {
        ViewGroup.LayoutParams tamanhoBase = TamanhoUI.getTamanhoCarta(false);
        return new ViewGroup.LayoutParams(tamanhoBase.width, tamanhoBase.height);
    }

    public float getRotacaoCarta(int indice) {
        return getRotacaoCarta(indice, Math.max(3, indice + 1));
    }

    private void iniciarAnimacaoEntrada(CartaBase carta, ConstraintLayout viewCarta,
                                        ConstraintLayout.LayoutParams paramsDestino,
                                        float rotacaoDestino, int versaoAnimacao) {
        cancelarAnimacao(viewCarta);

        float inicioX = getInicioEntradaX(paramsDestino);
        float inicioY = getInicioEntradaY(paramsDestino);
        Path path = new Path();
        path.moveTo(inicioX, inicioY);
        path.cubicTo(
                inicioX * 0.55f, 0f,
                inicioX * 0.25f, 0f,
                0f,
                0f
        );

        viewCarta.setLayoutParams(paramsDestino);
        viewCarta.setPivotX(paramsDestino.width / 2f);
        viewCarta.setPivotY(maoInimiga ? 0f : paramsDestino.height);
        viewCarta.setX(paramsDestino.leftMargin);
        viewCarta.setY(paramsDestino.topMargin);
        viewCarta.setRotation(0f);
        viewCarta.setScaleX(1f);
        viewCarta.setScaleY(1f);
        viewCarta.setTranslationX(inicioX);
        viewCarta.setTranslationY(inicioY);
        viewCarta.setTranslationZ(0f);
        viewCarta.setAlpha(1f);
        viewCarta.setVisibility(View.VISIBLE);

        ObjectAnimator movimento = ObjectAnimator.ofFloat(viewCarta, "translationX", "translationY", path);
        ObjectAnimator rotacao = ObjectAnimator.ofFloat(viewCarta, View.ROTATION, 0f, rotacaoDestino);
        AnimatorSet animatorSet = new AnimatorSet();
        animatorSet.playTogether(movimento, rotacao);
        animatorSet.setDuration(DURACAO_ENTRADA);
        animacoesEntrada.put(viewCarta, animatorSet);

        animatorSet.addListener(new AnimatorListenerAdapter() {
            @Override
            public void onAnimationEnd(Animator animation) {
                removerAnimacao(viewCarta, animatorSet);

                if (versaoAnimacao == versaoEntrada && cartaAtiva(carta)) {
                    aplicarLayout(viewCarta, paramsDestino, rotacaoDestino);
                    viewCarta.setVisibility(View.VISIBLE);
                }

                notificarEntradaCartaConcluida();
            }

            @Override
            public void onAnimationCancel(Animator animation) {
                removerAnimacao(viewCarta, animatorSet);
            }
        });

        animatorSet.start();
    }

    private void prepararCartaParaEntrada(ConstraintLayout viewCarta,
                                          ConstraintLayout.LayoutParams paramsDestino,
                                          float rotacaoDestino) {
        cancelarAnimacao(viewCarta);
        viewCarta.setLayoutParams(paramsDestino);
        viewCarta.setPivotX(paramsDestino.width / 2f);
        viewCarta.setPivotY(maoInimiga ? 0f : paramsDestino.height);
        viewCarta.setX(paramsDestino.leftMargin);
        viewCarta.setY(paramsDestino.topMargin);
        viewCarta.setRotation(rotacaoDestino);
        viewCarta.setScaleX(1f);
        viewCarta.setScaleY(1f);
        viewCarta.setTranslationX(0f);
        viewCarta.setTranslationY(0f);
        viewCarta.setTranslationZ(0f);
        viewCarta.setVisibility(View.INVISIBLE);
    }

    private void esconderSlotsVazios() {
        for (CartaBase carta : maoJogador) {
            if (cartaAtiva(carta)) {
                continue;
            }

            entradasPendentes.remove(carta);
            View viewCarta = carta.view(CartaBase.VIEW_CARTA);
            cancelarAnimacao(viewCarta);
            aplicarFiltroSemMana(carta, false);
            viewCarta.setAlpha(1f);
            viewCarta.setScaleX(1f);
            viewCarta.setScaleY(1f);
            viewCarta.setTranslationX(0f);
            viewCarta.setTranslationY(0f);
            viewCarta.setTranslationZ(0f);
            viewCarta.setVisibility(View.GONE);
        }
    }

    private List<CartaBase> getCartasAtivas() {
        return getCartasAtivasOrdenadas(null);
    }

    private boolean cartaAtiva(CartaBase carta) {
        return carta != null
                && carta.nome != null
                && !carta.nome.trim().isEmpty()
                && !"null".equalsIgnoreCase(carta.nome.trim())
                && !carta.cemiterio;
    }

    private int getCustoMana(CartaBase carta) {
        if (carta == null || "unidade".equals(carta.tipo)) {
            return 0;
        }

        return Math.max(0, carta.mana);
    }

    private void aplicarFiltroSemMana(CartaBase carta, boolean semMana) {
        aplicarFiltro(carta, semMana ? FILTRO_SEM_MANA : null);
    }

    private void aplicarFiltro(CartaBase carta, ColorFilter filtro) {
        if (carta == null || carta.viewMarcadores == null) {
            return;
        }

        aplicarFiltroImageView(carta.imgView, filtro);
        aplicarFiltroImageView(carta.imgAnim, filtro);

        for (ItemValor itemValor : carta.viewMarcadores.getValores()) {
            View view = itemValor.getViewValor();
            if (view == null || view == carta.view(CartaBase.VIEW_CARTA)) {
                continue;
            }

            if (view instanceof ImageView) {
                aplicarFiltroImageView((ImageView) view, filtro);
            } else {
                aplicarFiltroBackground(view, filtro);
            }
        }
    }

    private void aplicarFiltroImageView(ImageView imageView, ColorFilter filtro) {
        if (imageView == null) {
            return;
        }

        if (filtro == null) {
            imageView.clearColorFilter();
        } else {
            imageView.setColorFilter(filtro);
        }
    }

    private void aplicarFiltroBackground(View view, ColorFilter filtro) {
        Drawable background = view.getBackground();
        if (background == null) {
            return;
        }

        if (filtro == null) {
            background.clearColorFilter();
        } else {
            background.mutate().setColorFilter(filtro);
        }
    }

    private static ColorFilter criarFiltroSemMana() {
        ColorMatrix colorMatrix = new ColorMatrix();
        colorMatrix.setSaturation(0f);
        return new ColorMatrixColorFilter(colorMatrix);
    }

    private void registrarEntradaPendente(CartaBase carta, ConstraintLayout viewCarta,
                                          ConstraintLayout.LayoutParams paramsDestino,
                                          float rotacaoDestino) {
        if (carta == null || viewCarta == null) {
            return;
        }

        entradasPendentes.put(carta, new EntradaPendente(carta, viewCarta, paramsDestino, rotacaoDestino));
    }

    private void finalizarEntradasPendentesAtivas() {
        if (entradasPendentes.isEmpty()) {
            return;
        }

        List<EntradaPendente> pendentes = new ArrayList<>(entradasPendentes.values());
        entradasPendentes.clear();

        for (EntradaPendente entrada : pendentes) {
            if (entrada == null || !cartaAtiva(entrada.carta)) {
                continue;
            }

            cancelarAnimacao(entrada.viewCarta);
            aplicarLayout(entrada.viewCarta, entrada.paramsDestino, entrada.rotacaoDestino);
            entrada.viewCarta.setVisibility(View.VISIBLE);
        }
    }

    private void ajustarCartaNoLeque(ConstraintLayout viewCarta,
                                     ConstraintLayout.LayoutParams paramsDestino,
                                     float rotacaoDestino) {
        if (viewCarta.getVisibility() == View.VISIBLE) {
            viewCarta.animate()
                    .x(paramsDestino.leftMargin)
                    .y(paramsDestino.topMargin)
                    .rotation(rotacaoDestino)
                    .scaleX(1f)
                    .scaleY(1f)
                    .setDuration(DURACAO_AJUSTE_LEQUE)
                    .withEndAction(() -> viewCarta.setTranslationZ(0f))
                    .start();
            return;
        }

        aplicarLayout(viewCarta, paramsDestino, rotacaoDestino);
    }

    private void aplicarLayout(ConstraintLayout viewCarta,
                               ConstraintLayout.LayoutParams paramsDestino,
                               float rotacaoDestino) {
        viewCarta.setLayoutParams(paramsDestino);
        viewCarta.setX(paramsDestino.leftMargin);
        viewCarta.setY(paramsDestino.topMargin);
        viewCarta.setRotation(rotacaoDestino);
        viewCarta.setScaleX(1f);
        viewCarta.setScaleY(1f);
        viewCarta.setTranslationZ(0f);
        viewCarta.post(() -> {
            viewCarta.setTranslationX(0f);
            viewCarta.setTranslationY(0f);
            viewCarta.setRotation(rotacaoDestino);
            viewCarta.setScaleX(1f);
            viewCarta.setScaleY(1f);
        });
    }

    private float getRotacaoCarta(int indice, int quantidade) {
        if (quantidade <= 1) {
            return 0f;
        }

        float rotacao = (indice - (quantidade - 1) / 2f) * getPassoRotacaoLeque(quantidade);
        return maoInimiga ? -rotacao : rotacao;
    }

    /** Rotação sem o espelhamento da mão inimiga (usada nos cálculos de encaixe na tela). */
    private float getRotacaoCartaNoArco(int indice, int quantidade) {
        if (quantidade <= 1) {
            return 0f;
        }
        return (indice - (quantidade - 1) / 2f) * getPassoRotacaoLeque(quantidade);
    }

    /**
     * Ângulo entre cartas vizinhas. Com poucas cartas cada uma gira PASSO_MAXIMO; com muitas o passo
     * diminui para o leque inteiro nunca passar de ABERTURA_MAXIMA (de uma ponta à outra).
     */
    private float getPassoRotacaoLeque(int quantidade) {
        if (quantidade <= 1) {
            return 0f;
        }
        return Math.min(PASSO_ROTACAO_MAXIMO_LEQUE, ABERTURA_MAXIMA_LEQUE / (quantidade - 1));
    }

    /**
     * Espaçamento horizontal entre cartas. Começa no ideal (parte da largura da carta) e diminui só o
     * necessário para o leque caber na tela; a rotação não muda, então a curva continua igual.
     */
    private ConfiguracaoLeque getConfiguracaoLeque(int quantidade, int larguraCarta) {
        if (quantidade <= 1) {
            return new ConfiguracaoLeque(0, 1f);
        }

        int espacamentoIdeal = Math.round(larguraCarta * ESPACAMENTO_IDEAL_LEQUE);
        if (lequeCabeNaTela(quantidade, larguraCarta, espacamentoIdeal)) {
            return new ConfiguracaoLeque(espacamentoIdeal, 1f);
        }

        int menor = 1;
        int maior = espacamentoIdeal;
        while (maior - menor > 1) {
            int meio = (menor + maior) / 2;
            if (lequeCabeNaTela(quantidade, larguraCarta, meio)) {
                menor = meio;
            } else {
                maior = meio;
            }
        }
        return new ConfiguracaoLeque(menor, menor / (float) espacamentoIdeal);
    }

    private boolean lequeCabeNaTela(int quantidade, int larguraCarta, int espacamento) {
        int larguraTela = TamanhoUI.displayMetrics.widthPixels;
        int margemLateral = getDp(MARGEM_LATERAL_LEQUE_DP);
        float centroLeque = (quantidade - 1) / 2f;
        int centroX = (larguraTela / 2) - (larguraCarta / 2);
        float menorX = Float.MAX_VALUE;
        float maiorX = -Float.MAX_VALUE;

        for (int i = 0; i < quantidade; i++) {
            int left = centroX + Math.round((i - centroLeque) * espacamento);
            float[] xs = getXsCarta(left, larguraCarta, getRotacaoCartaNoArco(i, quantidade));
            menorX = Math.min(menorX, xs[0]);
            maiorX = Math.max(maiorX, xs[1]);
        }

        return menorX >= margemLateral && maiorX <= larguraTela - margemLateral;
    }

    private float[] getXsCarta(int left, int larguraCarta, float rotacaoCarta) {
        int alturaReferencia = getTamanhoCarta().height;
        float menorX = Float.MAX_VALUE;
        float maiorX = -Float.MAX_VALUE;
        float[][] pontos = {
                {0f, 0f},
                {larguraCarta, 0f},
                {0f, alturaReferencia},
                {larguraCarta, alturaReferencia}
        };

        for (float[] ponto : pontos) {
            float[] pontoRotacionado = getPontoCarta(left, 0, larguraCarta, alturaReferencia, rotacaoCarta, ponto[0], ponto[1]);
            menorX = Math.min(menorX, pontoRotacionado[0]);
            maiorX = Math.max(maiorX, pontoRotacionado[0]);
        }

        return new float[]{menorX, maiorX};
    }

    /**
     * Altura de cada carta num arco contínuo: a base das cartas segue uma parábola cuja inclinação em
     * cada carta é igual à rotação dela, então as cartas descem suavemente para as pontas, sem degraus.
     */
    private int getTopCartaLeque(int larguraCarta, int alturaCarta, int indice, int quantidade,
                                 int centroX, int espacamento) {
        int topBase = TamanhoUI.displayMetrics.heightPixels - (int) (alturaCarta * 0.90f);
        if (quantidade <= 1 || espacamento <= 0) {
            return topBase;
        }

        float deslocamento = indice - (quantidade - 1) / 2f;
        double passo = Math.toRadians(getPassoRotacaoLeque(quantidade));
        // y = k·d²  →  dy/dx = 2·k·d / espaçamento = tan(d·passo)  ≈  k = espaçamento·tan(passo) / 2
        float curvatura = (float) (espacamento * Math.tan(passo) / 2.0);
        return topBase + Math.round(curvatura * deslocamento * deslocamento);
    }

    private float[] getPontoCarta(int left, int top, int larguraCarta, int alturaCarta,
                                  float rotacaoCarta, float pontoX, float pontoY) {
        double rotacao = Math.toRadians(rotacaoCarta);
        float pivotX = larguraCarta / 2f;
        float pivotY = alturaCarta;
        float dx = pontoX - pivotX;
        float dy = pontoY - pivotY;
        float x = left + pivotX + (float) ((dx * Math.cos(rotacao)) - (dy * Math.sin(rotacao)));
        float y = top + pivotY + (float) ((dx * Math.sin(rotacao)) + (dy * Math.cos(rotacao)));

        return new float[]{x, y};
    }

    private float getInicioEntradaX(ConstraintLayout.LayoutParams paramsDestino) {
        return (TamanhoUI.displayMetrics.widthPixels - paramsDestino.leftMargin) + paramsDestino.width;
    }

    private float getInicioEntradaY(ConstraintLayout.LayoutParams paramsDestino) {
        if (maoInimiga) return -paramsDestino.topMargin - paramsDestino.height * 2f;
        return (TamanhoUI.displayMetrics.heightPixels - paramsDestino.topMargin) + paramsDestino.height;
    }

    private void removerAnimacao(View viewCarta, AnimatorSet animatorSet) {
        if (animacoesEntrada.get(viewCarta) == animatorSet) {
            animacoesEntrada.remove(viewCarta);
        }
    }

    private void notificarEntradaCartaConcluida() {
        if (!temEntradaCartaPendente() && !novasCartasAguardandoEntrada.isEmpty()) {
            List<CartaBase> cartasAguardando = new ArrayList<>(novasCartasAguardandoEntrada);
            novasCartasAguardandoEntrada.clear();
            ajustarLequeComEntradaNovas(cartasAguardando);
        }

        if (onEntradaCartaConcluida != null) {
            onEntradaCartaConcluida.run();
        }
    }

    private static class ConfiguracaoLeque {
        final int espacamento;
        final float fatorCompressao;

        ConfiguracaoLeque(int espacamento, float fatorCompressao) {
            this.espacamento = espacamento;
            this.fatorCompressao = fatorCompressao;
        }
    }

    private static class EntradaPendente {
        final CartaBase carta;
        final ConstraintLayout viewCarta;
        final ConstraintLayout.LayoutParams paramsDestino;
        final float rotacaoDestino;

        EntradaPendente(CartaBase carta, ConstraintLayout viewCarta,
                        ConstraintLayout.LayoutParams paramsDestino, float rotacaoDestino) {
            this.carta = carta;
            this.viewCarta = viewCarta;
            this.paramsDestino = paramsDestino;
            this.rotacaoDestino = rotacaoDestino;
        }
    }

    private int getDp(float valor) {
        return TamanhoUI.px(context, valor);
    }
}
