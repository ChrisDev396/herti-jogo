package com.games.herti;

import android.animation.Animator;
import android.animation.AnimatorListenerAdapter;
import android.animation.AnimatorSet;
import android.animation.ObjectAnimator;
import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.os.Handler;
import android.view.View;
import android.view.ViewGroup;
import android.view.animation.DecelerateInterpolator;
import android.view.animation.OvershootInterpolator;

import androidx.constraintlayout.widget.ConstraintLayout;

import com.games.herti.Ferramentas.TamanhoUI;
import com.games.herti.GameController.CartaBase;

import java.util.HashMap;
import java.util.Map;

public class SalaNovoModoCampoAnimador {
    private static final long DELAY_ENTRE_CARTAS = 90L;
    /** Queda da carta até o slot. */
    private static final long DURACAO_QUEDA = 380L;
    /** Assentamento (leve "squash" ao tocar a mesa). */
    private static final long DURACAO_ASSENTAR = 220L;
    private static final long DURACAO_ONDA = 420L;
    private static final float ESCALA_INICIAL = 1.28f;
    private static final float ROTACAO_INICIAL = 7f;

    /**
     * Atraso extra para a distribuição inicial começar junto com a abertura do portal
     * (a tela ainda está coberta nos primeiros instantes). Zerado logo após a abertura.
     */
    public static long atrasoAbertura = 0L;

    private final Handler handler;
    private final Map<View, AnimatorSet> animacoesEntrada = new HashMap<>();

    public SalaNovoModoCampoAnimador(Handler handler) {
        this.handler = handler;
    }

    public void animarEntrada(CartaBase carta, boolean vemDeBaixoDireita, int ordem) {
        animarEntrada(carta, vemDeBaixoDireita, ordem, null);
    }

    public void animarEntrada(CartaBase carta, boolean vemDeBaixoDireita, int ordem, Runnable onComplete) {
        animarEntrada(carta, vemDeBaixoDireita, ordem, 1f, 1f, onComplete);
    }

    public void animarEntrada(CartaBase carta, boolean vemDeBaixoDireita, int ordem,
                              float escalaDestino, float alphaDestino, Runnable onComplete) {
        String nomeAnimacao = carta.nome;
        ConstraintLayout viewCarta = (ConstraintLayout) carta.view(CartaBase.VIEW_CARTA);
        ConstraintLayout.LayoutParams paramsDestino = (ConstraintLayout.LayoutParams) viewCarta.getLayoutParams();

        prepararCartaParaEntrada(viewCarta, paramsDestino);

        handler.postDelayed(
                () -> {
                    if (cartaAtiva(carta)
                            && nomeAnimacao != null
                            && nomeAnimacao.equals(carta.nome)) {
                        iniciarAnimacaoEntrada(
                                viewCarta,
                                paramsDestino,
                                vemDeBaixoDireita,
                                escalaDestino,
                                alphaDestino,
                                onComplete
                        );
                    }
                },
                atrasoAbertura + Math.max(0, ordem) * DELAY_ENTRE_CARTAS
        );
    }

    public int getOrdemEntradaBot(int posicao) {
        return posicao;
    }

    private void prepararCartaParaEntrada(ConstraintLayout viewCarta,
                                          ConstraintLayout.LayoutParams paramsDestino) {
        cancelarAnimacao(viewCarta);
        viewCarta.setLayoutParams(paramsDestino);
        viewCarta.setPivotX(paramsDestino.width / 2f);
        viewCarta.setPivotY(paramsDestino.height);
        viewCarta.setX(paramsDestino.leftMargin);
        viewCarta.setY(paramsDestino.topMargin);
        viewCarta.setRotation(0f);
        viewCarta.setScaleX(1f);
        viewCarta.setScaleY(1f);
        viewCarta.setTranslationX(0f);
        viewCarta.setTranslationY(0f);
        viewCarta.setTranslationZ(0f);
        viewCarta.setVisibility(View.INVISIBLE);
    }

    /**
     * Entrada "dealt": a carta surge acima do slot (jogador vem de baixo, bot de cima), maior,
     * levemente inclinada e transparente; cai no lugar desacelerando, dá um pequeno assentamento
     * e solta uma onda de luz no slot ao tocar a mesa.
     */
    private void iniciarAnimacaoEntrada(ConstraintLayout viewCarta,
                                        ConstraintLayout.LayoutParams paramsDestino,
                                        boolean vemDeBaixoDireita,
                                        float escalaDestino,
                                        float alphaDestino,
                                        Runnable onComplete) {
        cancelarAnimacao(viewCarta);

        float densidade = viewCarta.getResources().getDisplayMetrics().density;
        float direcao = vemDeBaixoDireita ? 1f : -1f;
        float deslocamentoY = direcao * (paramsDestino.height * 0.55f + 40f * densidade);
        float deslocamentoX = direcao * 18f * densidade;
        float escalaInicial = escalaDestino * ESCALA_INICIAL;

        viewCarta.setLayoutParams(paramsDestino);
        viewCarta.setX(paramsDestino.leftMargin);
        viewCarta.setY(paramsDestino.topMargin);
        viewCarta.setPivotX(paramsDestino.width / 2f);
        viewCarta.setPivotY(paramsDestino.height / 2f);
        viewCarta.setRotation(direcao * ROTACAO_INICIAL);
        viewCarta.setScaleX(escalaInicial);
        viewCarta.setScaleY(escalaInicial);
        viewCarta.setAlpha(0f);
        viewCarta.setTranslationX(deslocamentoX);
        viewCarta.setTranslationY(deslocamentoY);
        viewCarta.setTranslationZ(12f * densidade);
        viewCarta.setVisibility(View.VISIBLE);

        DecelerateInterpolator desacelera = new DecelerateInterpolator(2.2f);
        AnimatorSet queda = new AnimatorSet();
        queda.playTogether(
                comInterpolador(ObjectAnimator.ofFloat(viewCarta, View.TRANSLATION_X, deslocamentoX, 0f), desacelera),
                comInterpolador(ObjectAnimator.ofFloat(viewCarta, View.TRANSLATION_Y, deslocamentoY, 0f), desacelera),
                comInterpolador(ObjectAnimator.ofFloat(viewCarta, View.ROTATION, direcao * ROTACAO_INICIAL, 0f), desacelera),
                comInterpolador(ObjectAnimator.ofFloat(viewCarta, View.SCALE_X, escalaInicial, escalaDestino * 0.96f), desacelera),
                comInterpolador(ObjectAnimator.ofFloat(viewCarta, View.SCALE_Y, escalaInicial, escalaDestino * 0.96f), desacelera),
                comInterpolador(ObjectAnimator.ofFloat(viewCarta, View.TRANSLATION_Z, 12f * densidade, 0f), desacelera)
        );
        ObjectAnimator surgir = ObjectAnimator.ofFloat(viewCarta, View.ALPHA, 0f, alphaDestino);
        surgir.setDuration(DURACAO_QUEDA / 2);
        queda.setDuration(DURACAO_QUEDA);

        OvershootInterpolator mola = new OvershootInterpolator(3f);
        AnimatorSet assentar = new AnimatorSet();
        assentar.playTogether(
                comInterpolador(ObjectAnimator.ofFloat(viewCarta, View.SCALE_X, escalaDestino * 0.96f, escalaDestino), mola),
                comInterpolador(ObjectAnimator.ofFloat(viewCarta, View.SCALE_Y, escalaDestino * 0.96f, escalaDestino), mola)
        );
        assentar.setDuration(DURACAO_ASSENTAR);
        assentar.addListener(new AnimatorListenerAdapter() {
            @Override
            public void onAnimationStart(Animator animation) {
                if (alphaDestino >= 0.99f) {
                    soltarOndaImpacto(viewCarta, paramsDestino, densidade);
                }
            }
        });

        AnimatorSet animatorSet = new AnimatorSet();
        AnimatorSet entrada = new AnimatorSet();
        entrada.playTogether(queda, surgir);
        animatorSet.playSequentially(entrada, assentar);
        animacoesEntrada.put(viewCarta, animatorSet);

        animatorSet.addListener(new AnimatorListenerAdapter() {
            @Override
            public void onAnimationEnd(Animator animation) {
                removerAnimacao(viewCarta, animatorSet);
                viewCarta.setX(paramsDestino.leftMargin);
                viewCarta.setY(paramsDestino.topMargin);
                viewCarta.setTranslationX(0f);
                viewCarta.setTranslationY(0f);
                viewCarta.setTranslationZ(0f);
                viewCarta.setRotation(0f);
                viewCarta.setScaleX(escalaDestino);
                viewCarta.setScaleY(escalaDestino);
                viewCarta.setAlpha(alphaDestino);
                viewCarta.setPivotY(paramsDestino.height);
                viewCarta.setVisibility(View.VISIBLE);
                if (onComplete != null) {
                    onComplete.run();
                }
            }

            @Override
            public void onAnimationCancel(Animator animation) {
                removerAnimacao(viewCarta, animatorSet);
            }
        });

        animatorSet.start();
    }

    private static ObjectAnimator comInterpolador(ObjectAnimator animator, android.animation.TimeInterpolator interpolador) {
        animator.setInterpolator(interpolador);
        return animator;
    }

    /** Moldura dourada que se expande e some a partir do slot, marcando o "pouso" da carta. */
    private void soltarOndaImpacto(View viewCarta, ConstraintLayout.LayoutParams paramsDestino, float densidade) {
        if (!(viewCarta.getParent() instanceof ViewGroup)) {
            return;
        }
        ViewGroup parent = (ViewGroup) viewCarta.getParent();
        View onda = new View(viewCarta.getContext());
        GradientDrawable forma = new GradientDrawable();
        forma.setColor(Color.TRANSPARENT);
        forma.setStroke(Math.max(1, Math.round(2f * densidade)), Color.argb(230, 255, 214, 120));
        onda.setBackground(forma);
        ConstraintLayout.LayoutParams params = new ConstraintLayout.LayoutParams(paramsDestino.width, paramsDestino.height);
        params.startToStart = ConstraintLayout.LayoutParams.PARENT_ID;
        params.topToTop = ConstraintLayout.LayoutParams.PARENT_ID;
        params.leftMargin = paramsDestino.leftMargin;
        params.topMargin = paramsDestino.topMargin;
        int indice = Math.max(0, parent.indexOfChild(viewCarta));
        parent.addView(onda, indice, params);

        onda.setAlpha(0.9f);
        onda.animate()
                .scaleX(1.18f)
                .scaleY(1.12f)
                .alpha(0f)
                .setDuration(DURACAO_ONDA)
                .setInterpolator(new DecelerateInterpolator(1.6f))
                .withEndAction(() -> parent.removeView(onda))
                .start();
    }

    private void cancelarAnimacao(View viewCarta) {
        AnimatorSet animatorSet = animacoesEntrada.remove(viewCarta);
        if (animatorSet != null) {
            animatorSet.cancel();
        }

        viewCarta.animate().cancel();
        viewCarta.clearAnimation();
    }

    private void removerAnimacao(View viewCarta, AnimatorSet animatorSet) {
        if (animacoesEntrada.get(viewCarta) == animatorSet) {
            animacoesEntrada.remove(viewCarta);
        }
    }

    private boolean cartaAtiva(CartaBase carta) {
        return carta != null
                && carta.nome != null
                && !carta.nome.trim().isEmpty()
                && !"null".equalsIgnoreCase(carta.nome.trim())
                && !carta.cemiterio;
    }
}
