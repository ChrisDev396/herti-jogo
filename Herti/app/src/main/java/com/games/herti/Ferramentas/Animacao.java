package com.games.herti.Ferramentas;

import android.animation.Animator;
import android.animation.AnimatorListenerAdapter;
import android.animation.AnimatorSet;
import android.animation.ObjectAnimator;
import android.animation.ValueAnimator;
import android.app.Activity;
import android.content.Context;
import android.graphics.Color;
import android.graphics.ColorFilter;
import android.graphics.Path;
import android.graphics.PathMeasure;
import android.graphics.Rect;
import android.graphics.drawable.GradientDrawable;
import android.os.Handler;
import android.os.Looper;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.animation.AccelerateDecelerateInterpolator;
import android.view.animation.AccelerateInterpolator;
import android.view.animation.DecelerateInterpolator;
import android.view.animation.LinearInterpolator;
import android.widget.Button;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.constraintlayout.widget.ConstraintLayout;
import androidx.core.content.ContextCompat;
import androidx.core.content.res.ResourcesCompat;
import androidx.core.graphics.ColorUtils;

import com.games.herti.GameController.CartaBase;
import com.games.herti.GameController.Efeitos.Tipo;
import com.games.herti.GameController.Jogador;
import com.games.herti.R;
import com.games.herti.StrokeTextView;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Random;
import java.util.function.BiConsumer;
import java.util.function.Consumer;

import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.PointF;
import android.graphics.RectF;

public class Animacao {
    private static final long DURACAO_IDA_ATAQUE_BOT = 200L;
    private static final long DURACAO_VOLTA_ATAQUE_BOT = 200L;

    public Activity activity;
    public ConstraintLayout viewPrincipal;

    public TextView txtTurno;
    public View viewTelaCarregamento;
    public View viewHeroi0;
    public View viewHeroi1;
    public View viewCP;
    public ImageView imgHeroi0;
    public ImageView imgHeroi1;
    public View viewResultado;

    public TextView txtResultado;
    public Button btnContinuar;

    public int temPassiva = 0;
    private final Map<View, ObjectAnimator> animMostrarHeroiAtivas = new HashMap<>();
    private final Map<View, Integer> animMostrarHeroiVersoes = new HashMap<>();
    private final Map<View, EstadoAtaqueBot> estadosAtaqueBot = new HashMap<>();
    private final Map<View, AnimatorSet> animacoesBotParado = new HashMap<>();
    private final Map<View, BuffMaoVeigarA> buffsMaoVeigarA = new HashMap<>();
    private View buffDefesaMagia;
    private ValueAnimator animacaoBuffDefesaMagia;
    private View cartaBuffDefesaMagia;
    private ImageView runaInjecao;
    private ObjectAnimator animacaoRunaInjecao;


    public void animAtaqueBot(CartaBase cartaAtacante, CartaBase cartaAlvo,
                              Runnable onComecarVolta, Runnable onComplete) {
        View viewAtacante = cartaAtacante.view(CartaBase.VIEW_CARTA);
        View viewAlvo = cartaAlvo.view(CartaBase.VIEW_CARTA);
        EstadoAtaqueBot estadoPreparado = estadosAtaqueBot.get(viewAtacante);
        float origemX = viewAtacante.getX();
        float origemY = viewAtacante.getY();
        float origemRotacao = viewAtacante.getRotation();
        float destinoVoltaX = estadoPreparado != null ? estadoPreparado.x : origemX;
        float destinoVoltaY = estadoPreparado != null ? estadoPreparado.y : origemY;
        float destinoVoltaRotacao = estadoPreparado != null ? estadoPreparado.rotacao : origemRotacao;
        float destinoVoltaTranslationZ = estadoPreparado != null ? estadoPreparado.translationZ : viewAtacante.getTranslationZ();
        float destinoVoltaElevation = estadoPreparado != null ? estadoPreparado.elevation : viewAtacante.getElevation();
        View sombraAtaque = estadoPreparado != null ? estadoPreparado.sombra : null;
        int sombraOffsetX = getDp(viewAtacante, 7);
        int sombraOffsetY = getDp(viewAtacante, 8);
        int larguraAtacante = viewAtacante.getWidth() > 0 ? viewAtacante.getWidth() : viewAtacante.getLayoutParams().width;
        int alturaAtacante = viewAtacante.getHeight() > 0 ? viewAtacante.getHeight() : viewAtacante.getLayoutParams().height;
        float destinoX = viewAlvo.getX() + (viewAlvo.getWidth() / 2f) - (larguraAtacante / 2f);
        float destinoY = viewAlvo.getY() + (viewAlvo.getHeight() / 2f) - (alturaAtacante / 2f);

        temPassiva += 1;
        viewAtacante.animate().cancel();
        viewAtacante.clearAnimation();

        ObjectAnimator idaX = ObjectAnimator.ofFloat(viewAtacante, "x", origemX, destinoX);
        ObjectAnimator idaY = ObjectAnimator.ofFloat(viewAtacante, "y", origemY, destinoY);
        AnimatorSet ida = new AnimatorSet();
        if (sombraAtaque != null) {
            ObjectAnimator sombraIdaX = ObjectAnimator.ofFloat(sombraAtaque, "x", sombraAtaque.getX(), destinoX - sombraOffsetX);
            ObjectAnimator sombraIdaY = ObjectAnimator.ofFloat(sombraAtaque, "y", sombraAtaque.getY(), destinoY + sombraOffsetY);
            ida.playTogether(idaX, idaY, sombraIdaX, sombraIdaY);
        } else {
            ida.playTogether(idaX, idaY);
        }
        ida.setDuration(DURACAO_IDA_ATAQUE_BOT);
        ida.addListener(new AnimatorListenerAdapter() {
            @Override
            public void onAnimationEnd(Animator animation) {
                ObjectAnimator voltaX = ObjectAnimator.ofFloat(viewAtacante, "x", destinoX, destinoVoltaX);
                ObjectAnimator voltaY = ObjectAnimator.ofFloat(viewAtacante, "y", destinoY, destinoVoltaY);
                ObjectAnimator voltaRotacao = ObjectAnimator.ofFloat(viewAtacante, View.ROTATION, origemRotacao, destinoVoltaRotacao);
                ObjectAnimator voltaTranslationZ = ObjectAnimator.ofFloat(viewAtacante, View.TRANSLATION_Z, viewAtacante.getTranslationZ(), destinoVoltaTranslationZ);
                ObjectAnimator voltaElevation = ObjectAnimator.ofFloat(viewAtacante, "elevation", viewAtacante.getElevation(), destinoVoltaElevation);
                AnimatorSet volta = new AnimatorSet();
                if (sombraAtaque != null) {
                    ObjectAnimator sombraVoltaX = ObjectAnimator.ofFloat(sombraAtaque, "x", sombraAtaque.getX(), destinoVoltaX - sombraOffsetX);
                    ObjectAnimator sombraVoltaY = ObjectAnimator.ofFloat(sombraAtaque, "y", sombraAtaque.getY(), destinoVoltaY + sombraOffsetY);
                    ObjectAnimator sombraVoltaRotacao = ObjectAnimator.ofFloat(sombraAtaque, View.ROTATION, sombraAtaque.getRotation(), destinoVoltaRotacao);
                    ObjectAnimator sombraVoltaAlpha = ObjectAnimator.ofFloat(sombraAtaque, View.ALPHA, sombraAtaque.getAlpha(), 0f);
                    volta.playTogether(voltaX, voltaY, voltaRotacao, voltaTranslationZ, voltaElevation, sombraVoltaX, sombraVoltaY, sombraVoltaRotacao, sombraVoltaAlpha);
                } else {
                    volta.playTogether(voltaX, voltaY, voltaRotacao, voltaTranslationZ, voltaElevation);
                }
                volta.setDuration(DURACAO_VOLTA_ATAQUE_BOT);
                boolean[] impactoAplicado = {false};
                volta.addListener(new AnimatorListenerAdapter() {
                    @Override
                    public void onAnimationStart(Animator animation) {
                        if (impactoAplicado[0]) {
                            return;
                        }

                        impactoAplicado[0] = true;
                        if (onComecarVolta != null) {
                            onComecarVolta.run();
                        }
                    }

                    @Override
                    public void onAnimationEnd(Animator animation) {
                        viewAtacante.setX(destinoVoltaX);
                        viewAtacante.setY(destinoVoltaY);
                        viewAtacante.setRotation(destinoVoltaRotacao);
                        viewAtacante.setTranslationZ(destinoVoltaTranslationZ);
                        viewAtacante.setElevation(destinoVoltaElevation);
                        removerSombraAtaqueBot(sombraAtaque);
                        estadosAtaqueBot.remove(viewAtacante);
                        temPassiva -= 1;
                        if (onComplete != null) {
                            onComplete.run();
                        }
                    }
                });
                volta.start();
            }
        });
        ida.start();
    }

    public void animMagiaBot(CartaBase cartaAtacante, CartaBase cartaAlvo,
                             Runnable onImpacto, Runnable onComplete) {
        View viewAtacante = cartaAtacante != null ? cartaAtacante.view(CartaBase.VIEW_CARTA) : null;
        View viewAlvo = cartaAlvo != null ? cartaAlvo.view(CartaBase.VIEW_CARTA) : null;
        if (viewAtacante == null || viewAlvo == null || !(viewAtacante.getParent() instanceof ViewGroup)) {
            if (onImpacto != null) onImpacto.run();
            if (onComplete != null) onComplete.run();
            return;
        }

        ViewGroup parent = (ViewGroup) viewAtacante.getParent();
        ImageView orbe = new ImageView(parent.getContext());
        orbe.setImageResource(R.drawable.anim_hit);
        orbe.setScaleType(ImageView.ScaleType.FIT_CENTER);
        orbe.setVisibility(View.INVISIBLE);
        int largura = Math.max(1, viewAtacante.getWidth());
        int altura = Math.max(1, viewAtacante.getHeight());
        parent.addView(orbe, new ViewGroup.LayoutParams(largura, altura));
        orbe.bringToFront();

        parent.post(() -> {
            int[] origem = new int[2];
            int[] posicaoParent = new int[2];
            viewAtacante.getLocationOnScreen(origem);
            parent.getLocationOnScreen(posicaoParent);
            orbe.setX(origem[0] - posicaoParent[0] + (viewAtacante.getWidth() - orbe.getWidth()) / 2f);
            orbe.setY(origem[1] - posicaoParent[1] + (viewAtacante.getHeight() - orbe.getHeight()) / 2f);
            orbe.setVisibility(View.VISIBLE);

            Animator animator = ViewPathAnim.animateViewToView(
                    orbe, viewAlvo, 300L,
                    Math.max(80f, parent.getWidth() * 0.12f), 80f,
                    () -> {
                        parent.removeView(orbe);
                        if (onImpacto != null) onImpacto.run();
                        if (onComplete != null) onComplete.run();
                    }
            );
            if (animator == null) {
                parent.removeView(orbe);
                if (onImpacto != null) onImpacto.run();
                if (onComplete != null) onComplete.run();
            }
        });
    }

    public void animPrepararAtaqueBot(List<CartaBase> cartasAtacantes, CartaBase cartaAlvo) {
        if (cartasAtacantes == null || cartaAlvo == null) {
            return;
        }

        pararMovimentoBotParado(cartasAtacantes);
        estadosAtaqueBot.clear();
        View viewAlvo = cartaAlvo.view(CartaBase.VIEW_CARTA);
        float alvoCentroX = viewAlvo.getX() + (viewAlvo.getWidth() / 2f);
        float alvoCentroY = viewAlvo.getY() + (viewAlvo.getHeight() / 2f);
        float subida = getDp(viewAlvo, 18);

        for (CartaBase carta : cartasAtacantes) {
            if (!cartaAtaqueBotValida(carta)) {
                continue;
            }

            View viewCarta = carta.view(CartaBase.VIEW_CARTA);
            int larguraCarta = viewCarta.getWidth() > 0 ? viewCarta.getWidth() : viewCarta.getLayoutParams().width;
            int alturaCarta = viewCarta.getHeight() > 0 ? viewCarta.getHeight() : viewCarta.getLayoutParams().height;
            float cartaCentroX = viewCarta.getX() + (larguraCarta / 2f);
            float cartaCentroY = viewCarta.getY() + (alturaCarta / 2f);
            float direcao = alvoCentroX - cartaCentroX;
            float divisorTela = Math.max(1f, TamanhoUI.displayMetrics.widthPixels);
            float sinalVertical = cartaCentroY > alvoCentroY ? 1f : -1f;
            float rotacao = Math.max(-12f, Math.min(12f, sinalVertical * direcao / divisorTela * 30f));
            float rotacaoDestino = viewCarta.getRotation() + rotacao;
            float deslocamentoVertical = cartaCentroY > alvoCentroY ? subida : -subida;
            float yDestino = viewCarta.getY() + deslocamentoVertical;

            estadosAtaqueBot.put(viewCarta, new EstadoAtaqueBot(
                    viewCarta.getX(),
                    viewCarta.getY(),
                    viewCarta.getRotation(),
                    viewCarta.getTranslationZ(),
                    viewCarta.getElevation(),
                    criarSombraAtaqueBot(viewCarta)
            ));
            EstadoAtaqueBot estado = estadosAtaqueBot.get(viewCarta);
            View sombraAtaque = estado.sombra;

            viewCarta.animate().cancel();
            viewCarta.clearAnimation();
            viewCarta.setPivotX(larguraCarta / 2f);
            viewCarta.setPivotY(0f);
            if (sombraAtaque != null) {
                sombraAtaque.animate()
                        .y(yDestino + getDp(viewCarta, 8))
                        .rotation(rotacaoDestino)
                        .alpha(1f)
                        .setDuration(220)
                        .setInterpolator(new DecelerateInterpolator())
                        .start();
            }
            viewCarta.animate()
                    .y(yDestino)
                    .rotation(rotacaoDestino)
                    .translationZ(viewCarta.getTranslationZ() + getDp(viewCarta, 22))
                    .setDuration(220)
                    .setInterpolator(new DecelerateInterpolator())
                    .start();
        }
    }

    public void animFinalizarAtaqueBot(List<CartaBase> cartasAtacantes, Runnable onComplete) {
        if (cartasAtacantes == null || estadosAtaqueBot.isEmpty()) {
            if (onComplete != null) {
                onComplete.run();
            }
            return;
        }

        List<View> viewsParaAnimar = new ArrayList<>();
        for (CartaBase carta : cartasAtacantes) {
            if (carta == null || carta.view(CartaBase.VIEW_CARTA) == null) {
                continue;
            }

            View viewCarta = carta.view(CartaBase.VIEW_CARTA);
            if (estadosAtaqueBot.containsKey(viewCarta)) {
                viewsParaAnimar.add(viewCarta);
            }
        }

        if (viewsParaAnimar.isEmpty()) {
            estadosAtaqueBot.clear();
            if (onComplete != null) {
                onComplete.run();
            }
            return;
        }

        int[] pendentes = {viewsParaAnimar.size()};
        for (View viewCarta : viewsParaAnimar) {
            EstadoAtaqueBot estado = estadosAtaqueBot.get(viewCarta);
            viewCarta.animate().cancel();
            viewCarta.animate()
                    .x(estado.x)
                    .y(estado.y)
                    .rotation(estado.rotacao)
                    .translationZ(estado.translationZ)
                    .setDuration(180)
                    .setInterpolator(new DecelerateInterpolator())
                    .withEndAction(() -> {
                        viewCarta.setTranslationZ(estado.translationZ);
                        viewCarta.setElevation(estado.elevation);
                        removerSombraAtaqueBot(estado.sombra);
                        estadosAtaqueBot.remove(viewCarta);
                        pendentes[0] -= 1;
                        if (pendentes[0] <= 0 && onComplete != null) {
                            onComplete.run();
                        }
                    })
                    .start();
        }
    }

    /**
     * As cartas do bot não flutuam mais (subir/descer) enquanto estão paradas.
     * Mantido para os chamadores: apenas garante que nenhum movimento antigo fique ativo.
     */
    public void iniciarMovimentoBotParado(List<CartaBase> cartasBot) {
        if (cartasBot == null) {
            return;
        }

        for (CartaBase carta : cartasBot) {
            if (carta != null) {
                pararMovimentoBotParado(carta);
            }
        }
    }

    public void pararMovimentoBotParado(List<CartaBase> cartasBot) {
        if (cartasBot == null) {
            List<View> viewsAnimadas = new ArrayList<>(animacoesBotParado.keySet());
            for (View viewCarta : viewsAnimadas) {
                pararMovimentoBotParado(viewCarta);
            }
            return;
        }

        for (CartaBase carta : cartasBot) {
            if (carta != null && carta.view(CartaBase.VIEW_CARTA) != null) {
                pararMovimentoBotParado(carta.view(CartaBase.VIEW_CARTA));
            }
        }
    }

    public void pararMovimentoBotParado(CartaBase carta) {
        if (carta != null && carta.view(CartaBase.VIEW_CARTA) != null) {
            pararMovimentoBotParado(carta.view(CartaBase.VIEW_CARTA));
        }
    }

    private void pararMovimentoBotParado(View viewCarta) {
        AnimatorSet animatorSet = animacoesBotParado.remove(viewCarta);
        if (animatorSet != null) {
            animatorSet.cancel();
        }
        viewCarta.setTranslationY(0f);
    }

    private View criarSombraAtaqueBot(View viewCarta) {
        if (viewPrincipal == null) {
            return null;
        }

        int larguraCarta = viewCarta.getWidth() > 0 ? viewCarta.getWidth() : viewCarta.getLayoutParams().width;
        int alturaCarta = viewCarta.getHeight() > 0 ? viewCarta.getHeight() : viewCarta.getLayoutParams().height;
        int sombraOffsetX = getDp(viewCarta, 7);
        int sombraOffsetY = getDp(viewCarta, 8);

        View sombra = new View(viewCarta.getContext());
        sombra.setBackgroundColor(ContextCompat.getColor(viewCarta.getContext(), R.color.preto_transparente_base));
        sombra.setAlpha(0f);
        sombra.setClickable(false);
        sombra.setLayoutParams(new ConstraintLayout.LayoutParams(larguraCarta, alturaCarta));
        sombra.setX(viewCarta.getX() - sombraOffsetX);
        sombra.setY(viewCarta.getY() + sombraOffsetY);
        sombra.setPivotX(larguraCarta / 2f);
        sombra.setPivotY(0f);
        sombra.setScaleX(1f);
        sombra.setScaleY(1f);
        sombra.setRotation(viewCarta.getRotation());
        sombra.setTranslationZ(Math.max(0f, viewCarta.getTranslationZ() - 1f));
        viewPrincipal.addView(sombra);
        return sombra;
    }

    private void removerSombraAtaqueBot(View sombra) {
        if (sombra == null) {
            return;
        }

        ViewGroup parent = (ViewGroup) sombra.getParent();
        if (parent != null) {
            parent.removeView(sombra);
        }
    }

    private boolean cartaAtaqueBotValida(CartaBase carta) {
        return carta != null
                && !carta.cemiterio
                && !carta.aguardandoEntradaHorda
                && carta.vida > 0
                && carta.view(CartaBase.VIEW_CARTA) != null
                && carta.view(CartaBase.VIEW_CARTA).getVisibility() == View.VISIBLE;
    }

    private int getDp(View view, float valor) {
        return TamanhoUI.px(view != null ? view.getContext() : null, valor);
    }

    private static class EstadoAtaqueBot {
        final float x;
        final float y;
        final float rotacao;
        final float translationZ;
        final float elevation;
        final View sombra;

        EstadoAtaqueBot(float x, float y, float rotacao, float translationZ,
                        float elevation, View sombra) {
            this.x = x;
            this.y = y;
            this.rotacao = rotacao;
            this.translationZ = translationZ;
            this.elevation = elevation;
            this.sombra = sombra;
        }
    }

    public void animEsconderHeroi(CartaBase cartaBase, boolean saiParaBaixoDireita, Runnable onComplete) {
        animEsconderHeroi(cartaBase, saiParaBaixoDireita, false, onComplete);
    }

    public void animEsconderHeroi(CartaBase cartaBase, boolean saiParaDireita, boolean saiPorCima, Runnable onComplete) {
        if (cartaBase == null || cartaBase.viewMarcadores == null || cartaBase.viewMarcadores.isEmpty()) {
            if (onComplete != null) {
                onComplete.run();
            }
            return;
        }

        temPassiva += 1;

        final View view = cartaBase.view(CartaBase.VIEW_CARTA);
        final long duracao = 600L;
        final int versaoAnimacao = invalidarAnimMostrarHeroi(view);
        cancelarAnimMostrarHeroiAnterior(view);
        view.setVisibility(View.VISIBLE);

        view.post(() -> {
            if (!animMostrarHeroiAtual(view, versaoAnimacao)) {
                temPassiva -= 1;
                return;
            }

            float baseX = view.getX();
            float baseY = view.getY();
            float startTX = view.getTranslationX();
            float startTY = view.getTranslationY();

            View parent = (View) view.getParent();
            if (parent == null) {
                finalizarAnimMostrarHeroi(view, new boolean[]{false}, versaoAnimacao, View.VISIBLE);
                if (onComplete != null) {
                    onComplete.run();
                }
                return;
            }

            int parentW = parent.getWidth();
            int parentH = parent.getHeight();

            float endTX;
            float endTY;

            if (saiParaDireita) {
                endTX = startTX + (parentW - baseX) + view.getWidth();
                endTY = startTY + (parentH - baseY) + view.getHeight();
            } else {
                endTX = startTX - (baseX + view.getWidth());
                endTY = startTY + (parentH - baseY) + view.getHeight();
            }
            if (saiPorCima) endTY = startTY - baseY - view.getHeight();

            Path path = new Path();
            path.moveTo(startTX, startTY);
            path.cubicTo(
                    startTX + ((endTX - startTX) * 0.25f), startTY,
                    startTX + ((endTX - startTX) * 0.5f), startTY,
                    endTX, endTY
            );

            ObjectAnimator animator = ObjectAnimator.ofFloat(view, "translationX", "translationY", path);
            animator.setDuration(duracao);
            animMostrarHeroiAtivas.put(view, animator);

            final boolean[] finalizado = {false};
            animator.addListener(new AnimatorListenerAdapter() {
                @Override public void onAnimationEnd(Animator animation) {
                    if (finalizarAnimMostrarHeroi(view, finalizado, versaoAnimacao, View.VISIBLE) && onComplete != null) {
                        onComplete.run();
                    }
                }

                @Override public void onAnimationCancel(Animator animation) {
                    finalizarAnimMostrarHeroi(view, finalizado, versaoAnimacao, View.VISIBLE);
                }
            });
            animator.start();
        });
    }

    public void cancelarAnimMostrarHeroi(CartaBase cartaBase) {
        cancelarAnimMostrarHeroi(cartaBase, View.VISIBLE);
    }

    public void cancelarAnimMostrarHeroi(CartaBase cartaBase, int visibilidadeFinal) {
        if (cartaBase == null || cartaBase.viewMarcadores == null || cartaBase.viewMarcadores.isEmpty()) {
            return;
        }

        View view = cartaBase.view(CartaBase.VIEW_CARTA);
        invalidarAnimMostrarHeroi(view);
        cancelarAnimMostrarHeroiAnterior(view);

        view.setTranslationX(0f);
        view.setTranslationY(0f);
        view.setVisibility(visibilidadeFinal);
    }

    private int invalidarAnimMostrarHeroi(View view) {
        int novaVersao = animMostrarHeroiVersoes.containsKey(view)
                ? animMostrarHeroiVersoes.get(view) + 1
                : 1;
        animMostrarHeroiVersoes.put(view, novaVersao);
        return novaVersao;
    }

    private boolean animMostrarHeroiAtual(View view, int versaoAnimacao) {
        Integer versaoAtual = animMostrarHeroiVersoes.get(view);
        return versaoAtual != null && versaoAtual == versaoAnimacao;
    }

    private void cancelarAnimMostrarHeroiAnterior(View view) {
        ObjectAnimator animator = animMostrarHeroiAtivas.remove(view);

        if (animator != null) {
            animator.cancel();
        }
    }

    private boolean finalizarAnimMostrarHeroi(View view, boolean[] finalizado,
                                             int versaoAnimacao, int visibilidadeFinal) {
        if (finalizado[0]) {
            return false;
        }

        finalizado[0] = true;
        boolean animacaoAtual = animMostrarHeroiAtual(view, versaoAnimacao);

        if (animacaoAtual) {
            animMostrarHeroiAtivas.remove(view);
            view.setTranslationX(0f);
            view.setTranslationY(0f);
            view.setVisibility(visibilidadeFinal);
        }

        temPassiva -= 1;
        return animacaoAtual;
    }

    public void animAbrirBau(ImageView imgView, ConstraintLayout view, String resId, Runnable onComplete) {

        int duracaoMs = 1500;
        ValueAnimator tintAnimator = ValueAnimator.ofFloat(0f, 1.0f);
        tintAnimator.setDuration(duracaoMs);

        tintAnimator.addUpdateListener(animator -> {
            float fraction = animator.getAnimatedFraction();
            int color = ColorUtils.blendARGB(Color.TRANSPARENT, Color.WHITE, fraction);
            imgView.setColorFilter(color);
        });

        ObjectAnimator scaleX = ObjectAnimator.ofFloat(imgView, View.SCALE_X, 1f, 0.75f);
        ObjectAnimator scaleY = ObjectAnimator.ofFloat(imgView, View.SCALE_Y, 1f, 0.75f);
        scaleX.setDuration(duracaoMs);
        scaleY.setDuration(duracaoMs);

        tintAnimator.addListener(new AnimatorListenerAdapter() {
            @Override
            public void onAnimationEnd(Animator animation) {
                imgView.clearColorFilter();
                imgView.setScaleX(1f);
                imgView.setScaleY(1f);
                imgView.setVisibility(View.GONE);

                View novaView;

                if(resId == null){
                    viewCP.setVisibility(View.VISIBLE);
                    novaView = viewCP;
                }
                else{
                    if(resId.equals("carta_pocao") || resId.equals("carta_clava")){
                        view.setBackgroundResource(R.drawable.gradient_raro);
                    }
                    else if (resId.equals("minion2") || resId.equals("minion3")){
                        view.setBackgroundResource(R.drawable.gradient_elite);
                    }
                    else{
                        view.setBackgroundResource(R.drawable.gradient_lendario);
                    }
                    view.setVisibility(View.VISIBLE);
                    view.addView(criarCartaPreview(resId, false, imgView.getContext()));
                    novaView = view;
                }

                ObjectAnimator scaleX = ObjectAnimator.ofFloat(novaView, View.SCALE_X, 0.75f, 1.0f);
                ObjectAnimator scaleY = ObjectAnimator.ofFloat(novaView, View.SCALE_Y, 0.75f, 1.0f);
                scaleX.setDuration(250);
                scaleY.setDuration(250);

                scaleX.start();
                scaleY.start();

                if(onComplete != null){
                    onComplete.run();
                }
            }
        });

        scaleX.start();
        scaleY.start();
        tintAnimator.start();
    }

    private ConstraintLayout criarCartaPreview(String cartaNome, boolean itemInfoDrop, Context context) {
        ConstraintLayout.LayoutParams params = TamanhoUI.getParamsCartaPreview(itemInfoDrop, context);
        CartaBase cartaBase = Suporte.criarCarta(
                cartaNome,
                context,
                params,
                params,
                Suporte.ModoCarta.PADRAO
        );

        return (ConstraintLayout) cartaBase.view(CartaBase.VIEW_CARTA);
    }

    public void animUsarCarta(CartaBase cartaBase, Runnable onComplete) {
        ImageView imgAnimUso = Suporte.getImgAnimUso(cartaBase);

        if (imgAnimUso == null || cartaBase == null || cartaBase.viewMarcadores == null || cartaBase.viewMarcadores.isEmpty()) {
            if (onComplete != null) {
                onComplete.run();
            }
            return;
        }

        View viewCarta = cartaBase.view(CartaBase.VIEW_CARTA);
        int duracaoMs = 300;

        imgAnimUso.animate().cancel();
        imgAnimUso.clearColorFilter();
        imgAnimUso.setBackgroundColor(Color.TRANSPARENT);
        imgAnimUso.setVisibility(View.VISIBLE);
        imgAnimUso.bringToFront();

        ValueAnimator tintAnimator = ValueAnimator.ofFloat(0f, 1.0f);
        tintAnimator.setDuration(duracaoMs);
        tintAnimator.addUpdateListener(animator -> {
            float fraction = animator.getAnimatedFraction();
            int color = ColorUtils.blendARGB(Color.TRANSPARENT, Color.WHITE, fraction);
            imgAnimUso.setBackgroundColor(color);
        });

        ObjectAnimator scaleX = ObjectAnimator.ofFloat(viewCarta, View.SCALE_X, viewCarta.getScaleX(), 1.2f);
        ObjectAnimator scaleY = ObjectAnimator.ofFloat(viewCarta, View.SCALE_Y, viewCarta.getScaleY(), 1.2f);
        scaleX.setDuration(duracaoMs);
        scaleY.setDuration(duracaoMs);

        tintAnimator.addListener(new AnimatorListenerAdapter() {
            @Override
            public void onAnimationEnd(Animator animation) {
                Suporte.resetarAnimUso(cartaBase);
                viewCarta.setScaleX(1f);
                viewCarta.setScaleY(1f);

                if (onComplete != null) {
                    onComplete.run();
                }
            }
        });

        scaleX.start();
        scaleY.start();
        tintAnimator.start();
    }

    public void animToxic(CartaBase cartaAlvo, Runnable onComplete) {
        if (cartaAlvo == null || cartaAlvo.imgAnim == null) {
            if (onComplete != null) {
                onComplete.run();
            }
            return;
        }

        ImageView imgToxic = cartaAlvo.imgAnim;
        int duracaoMs = 300;
        float translationZAnterior = imgToxic.getTranslationZ();

        imgToxic.animate().cancel();
        imgToxic.clearColorFilter();
        imgToxic.setBackgroundColor(Color.TRANSPARENT);
        imgToxic.setImageResource(R.drawable.toxic);
        imgToxic.setScaleType(ImageView.ScaleType.FIT_CENTER);
        imgToxic.setVisibility(View.VISIBLE);
        imgToxic.bringToFront();
        imgToxic.setAlpha(0f);
        imgToxic.setScaleX(0f);
        imgToxic.setScaleY(0f);

        ObjectAnimator alpha = ObjectAnimator.ofFloat(imgToxic, View.ALPHA, 0f, 1f);
        ObjectAnimator scaleX = ObjectAnimator.ofFloat(imgToxic, View.SCALE_X, 0f, 1f);
        ObjectAnimator scaleY = ObjectAnimator.ofFloat(imgToxic, View.SCALE_Y, 0f, 1f);

        AnimatorSet aparecer = new AnimatorSet();
        aparecer.playTogether(alpha, scaleX, scaleY);
        aparecer.setDuration(duracaoMs);
        aparecer.setInterpolator(new DecelerateInterpolator());
        aparecer.addListener(new AnimatorListenerAdapter() {
            @Override
            public void onAnimationEnd(Animator animation) {
                if (onComplete != null) {
                    onComplete.run();
                }

                imgToxic.animate()
                        .alpha(0f)
                        .setStartDelay(180)
                        .setDuration(160)
                        .withEndAction(() -> {
                            imgToxic.setImageDrawable(null);
                            imgToxic.setScaleX(1f);
                            imgToxic.setScaleY(1f);
                            imgToxic.setTranslationZ(translationZAnterior);
                            imgToxic.setVisibility(View.GONE);
                        })
                        .start();
            }
        });

        aparecer.start();
    }

    public void animMorcegoDalcurA(CartaBase cartaAlvo, int ordem, Runnable onImpacto) {
        if (variacaoDano("dalcur_a", Float.NaN, Float.NaN, java.util.Collections.singletonList(cartaAlvo), ordem * 170L,
                onImpacto, null, null)) return;
        animProjetilDalcurA(cartaAlvo, ordem, R.drawable.bat, onImpacto);
    }

    /** Sanguessuga: fio de gotas verdes de cura da carta mordida até a vida do herói (ver DrenoVidaView). */
    /**
     * Reforço: pulso de fúria. A borda da tela pulsa vermelha como batimento, as cartas da mão ganham
     * contorno vermelho tremendo e a vida do herói solta ondas. {@code onFim} roda no fim.
     */
    // ===================== Campo do Reforço =====================

    private CampoReforcoView campoReforco;

    /**
     * Reforço: aura dourada sobe da borda da barra do jogador e fica no campo até o fim do turno
     * (as cartas jogadas nesse tempo ganham o bônus). Atrás da HUD, como o campo da Flor Vital.
     */
    public void ativarCampoReforco(Runnable onPronto) {
        if (viewPrincipal == null || viewPrincipal.getWidth() <= 0) {
            if (onPronto != null) onPronto.run();
            return;
        }
        if (campoReforco != null && campoReforco.getParent() != null && !campoReforco.sumindo()) {
            campoReforco.reforcar();
            if (onPronto != null) onPronto.run();
            return;
        }
        campoReforco = new CampoReforcoView(viewPrincipal.getContext(), viewPrincipal,
                faixaHud != null ? faixaHud.get() : null, onPronto);
        campoReforco.setLayoutParams(new ConstraintLayout.LayoutParams(
                ConstraintLayout.LayoutParams.MATCH_PARENT, ConstraintLayout.LayoutParams.MATCH_PARENT));
        View hud = hudJogador != null ? hudJogador.get() : null;
        int indice = hud != null && hud.getParent() == viewPrincipal ? viewPrincipal.indexOfChild(hud) : -1;
        if (indice >= 0) {
            viewPrincipal.addView(campoReforco, indice);
        } else {
            viewPrincipal.addView(campoReforco);
        }
    }

    /** Uma carta ganhou o bônus do Reforço: a aura dá um surto curto de luz. */
    public void pulsarCampoReforco() {
        if (campoReforco != null && campoReforco.getParent() != null && !campoReforco.sumindo()) {
            campoReforco.reforcar();
        }
    }

    public void desativarCampoReforco() {
        if (campoReforco != null) {
            campoReforco.desativar();
        }
        campoReforco = null;
    }

    public void animFuriaReforco(CartaBase heroi, List<CartaBase> mao, Runnable onFim) {
        if (viewPrincipal == null || viewPrincipal.getWidth() <= 0) {
            if (onFim != null) onFim.run();
            return;
        }
        List<float[]> cartas = new ArrayList<>();
        if (mao != null) {
            for (CartaBase c : mao) {
                View v = c != null ? c.view(CartaBase.VIEW_CARTA) : null;
                if (v == null || v.getVisibility() != View.VISIBLE || c.cemiterio) continue;
                float[] p = centroNaPrincipal(v);
                if (p != null) cartas.add(new float[]{p[0], p[1], p[2], p[3], v.getRotation()});
            }
        }
        float[] orbe = centroNaPrincipal(heroi != null ? heroi.view(CartaBase.VIEW_CARTA) : null);
        adicionarOverlay(new FuriaReforcoView(viewPrincipal.getContext(), orbe, cartas, onFim));
    }

    public void animDrenoVida(CartaBase origem, CartaBase heroi, Runnable aoChegar) {
        float[] de = centroNaPrincipal(origem != null ? origem.view(CartaBase.VIEW_CARTA) : null);
        float[] para = centroNaPrincipal(heroi != null ? heroi.view(CartaBase.VIEW_CARTA) : null);
        if (viewPrincipal == null || de == null || para == null) {
            if (aoChegar != null) aoChegar.run();
            return;
        }
        adicionarOverlay(new DrenoVidaView(viewPrincipal.getContext(), de[0], de[1], para[0], para[1], aoChegar));
    }

    public void animEspiritoBaunicaB(CartaBase cartaAlvo, int ordem, Runnable onImpacto) {
        if (variacaoDano("carta_baunica_b", Float.NaN, Float.NaN, java.util.Collections.singletonList(cartaAlvo), ordem * 170L,
                onImpacto, null, null)) return;
        animProjetilDalcurA(cartaAlvo, ordem, R.drawable.espirito, onImpacto);
    }

    /** Nº de cópias que formam o rastro atrás de cada morcego/espírito. */
    private static final int RASTRO_PROJETIL = 3;
    /** Atraso (fração da duração) entre uma cópia do rastro e a seguinte. */
    private static final float RASTRO_ATRASO = 0.035f;

    /**
     * Morcegos (Dalcur A) e espíritos (Baunica B): entram por uma das laterais, fazem uma curva
     * até o alvo com a cabeça apontando para onde voam (giro suavizado), deixam um rastro leve
     * e "estouram" no impacto.
     */
    private void animProjetilDalcurA(CartaBase cartaAlvo, int ordem, int drawableProjetil,
                                     Runnable onImpacto) {
        if (viewPrincipal == null || cartaAlvo == null || cartaAlvo.view(CartaBase.VIEW_CARTA) == null) {
            if (onImpacto != null) {
                onImpacto.run();
            }
            return;
        }

        View viewAlvo = cartaAlvo.view(CartaBase.VIEW_CARTA);
        int larguraCarta = viewAlvo.getWidth() > 0 ? viewAlvo.getWidth() : viewAlvo.getLayoutParams().width;
        int alturaCarta = viewAlvo.getHeight() > 0 ? viewAlvo.getHeight() : viewAlvo.getLayoutParams().height;
        ConstraintLayout.LayoutParams paramsLinhaTras = TamanhoUI.getParamsBaralho(4, false, true);
        int tamanho = (int) Math.max(1, paramsLinhaTras.height / 1.5);
        if (tamanho <= 0) {
            if (onImpacto != null) {
                onImpacto.run();
            }
            return;
        }

        int larguraPrincipal = viewPrincipal.getWidth() > 0 ? viewPrincipal.getWidth() : TamanhoUI.displayMetrics.widthPixels;
        int alturaPrincipal = viewPrincipal.getHeight() > 0 ? viewPrincipal.getHeight() : TamanhoUI.displayMetrics.heightPixels;
        int[] posicaoPrincipal = new int[2];
        int[] posicaoAlvo = new int[2];
        viewPrincipal.getLocationOnScreen(posicaoPrincipal);
        viewAlvo.getLocationOnScreen(posicaoAlvo);

        Random random = new Random();
        float meio = tamanho / 2f;

        // Entrada pela lateral, na parte de baixo da tela (logo acima da barra do jogador),
        // com a altura variando um pouco entre eles.
        boolean vemDaDireita = random.nextBoolean();
        float origemX = vemDaDireita ? larguraPrincipal + tamanho : -tamanho;
        float origemY = (alturaPrincipal * 0.66f) - meio
                + ((random.nextFloat() - 0.5f) * alturaPrincipal * 0.10f);
        float alvoX = posicaoAlvo[0] - posicaoPrincipal[0] + (larguraCarta / 2f) - meio
                + ((random.nextFloat() - 0.5f) * larguraCarta * 0.3f);
        float alvoY = posicaoAlvo[1] - posicaoPrincipal[1] + (alturaCarta / 2f) - meio
                + ((random.nextFloat() - 0.5f) * alturaCarta * 0.25f);

        float dx = alvoX - origemX;
        float dy = alvoY - origemY;
        float distancia = (float) Math.max(1f, Math.hypot(dx, dy));
        float perpendicularX = -dy / distancia;
        float perpendicularY = dx / distancia;
        float direcaoCurva = ordem % 2 == 1 ? -1f : 1f;
        float forcaCurva = Math.max(tamanho * 1.2f, Math.min(larguraPrincipal, alturaPrincipal) * 0.12f)
                * (0.8f + (random.nextFloat() * 0.5f));
        // Curva cúbica: mesma "barriga" de antes, mas com saída e chegada mais suaves.
        float c1X = origemX + (dx * 0.33f) + (perpendicularX * forcaCurva * direcaoCurva);
        float c1Y = origemY + (dy * 0.33f) + (perpendicularY * forcaCurva * direcaoCurva);
        float c2X = origemX + (dx * 0.72f) + (perpendicularX * forcaCurva * direcaoCurva * 0.6f);
        float c2Y = origemY + (dy * 0.72f) + (perpendicularY * forcaCurva * direcaoCurva * 0.6f);

        Path path = new Path();
        path.moveTo(origemX, origemY);
        path.cubicTo(c1X, c1Y, c2X, c2Y, alvoX, alvoY);
        PathMeasure pathMeasure = new PathMeasure(path, false);
        float distanciaTotal = pathMeasure.getLength();

        ImageView projetil = criarImagemProjetil(drawableProjetil, tamanho, 0f);
        ImageView[] rastro = new ImageView[RASTRO_PROJETIL];
        for (int i = RASTRO_PROJETIL - 1; i >= 0; i--) {
            rastro[i] = criarImagemProjetil(drawableProjetil, tamanho, 0f);
        }
        for (int i = RASTRO_PROJETIL - 1; i >= 0; i--) {
            viewPrincipal.addView(rastro[i]);
        }
        viewPrincipal.addView(projetil);
        projetil.bringToFront();

        float[] pos = new float[2];
        float[] tan = new float[2];
        // Começa suave e ganha velocidade até o golpe, sem frear seco nem largar de uma vez.
        android.view.animation.PathInterpolator curvaVelocidade =
                new android.view.animation.PathInterpolator(0.4f, 0.0f, 0.75f, 0.9f);

        // Mesma velocidade para todos: o tempo depende do tamanho do trajeto. Assim o que vem
        // do lado mais perto não fica "lento" e o do lado mais longe não fica "apressado".
        float velocidadePxPorMs = larguraPrincipal / 620f;
        long duracao = (long) Math.max(420f, Math.min(1150f, distanciaTotal / velocidadePxPorMs));
        ValueAnimator movimento = ValueAnimator.ofFloat(0f, 1f);
        movimento.setDuration(duracao);
        movimento.setStartDelay(ordem * 120L);
        movimento.setInterpolator(new LinearInterpolator());
        movimento.addUpdateListener(animator -> {
            float tempo = (float) animator.getAnimatedValue();
            float entrada = Math.min(1f, tempo / 0.18f);
            float escala = 0.8f + (0.2f * desacelerar(entrada));

            // Tudo é calculado pelo tempo, direto na curva: se um quadro atrasar, nada "pula".
            posicionarNaCurva(projetil, pathMeasure, distanciaTotal,
                    curvaVelocidade.getInterpolation(tempo), escala, entrada, pos, tan);
            for (int i = 0; i < RASTRO_PROJETIL; i++) {
                float tempoRastro = tempo - ((i + 1) * RASTRO_ATRASO);
                if (tempoRastro <= 0f) {
                    rastro[i].setAlpha(0f);
                    continue;
                }
                float entradaRastro = Math.min(1f, tempoRastro / 0.18f);
                posicionarNaCurva(rastro[i], pathMeasure, distanciaTotal,
                        curvaVelocidade.getInterpolation(tempoRastro),
                        escala * (1f - (0.12f * (i + 1))),
                        entradaRastro * (0.32f - (0.09f * i)), pos, tan);
            }
        });
        movimento.addListener(new AnimatorListenerAdapter() {
            boolean cancelado;

            @Override
            public void onAnimationCancel(Animator animation) {
                cancelado = true;
                removerViewAnimacao(projetil);
                for (ImageView copia : rastro) {
                    removerViewAnimacao(copia);
                }
            }

            @Override
            public void onAnimationEnd(Animator animation) {
                if (cancelado) {
                    return;
                }
                if (onImpacto != null) {
                    onImpacto.run();
                }
                // Estouro: cresce e some; o rastro alcança o ponto do golpe e apaga.
                float escalaFinal = projetil.getScaleX() * 1.45f;
                projetil.animate()
                        .scaleX(escalaFinal)
                        .scaleY(escalaFinal)
                        .alpha(0f)
                        .setDuration(170L)
                        .setInterpolator(new DecelerateInterpolator())
                        .withEndAction(() -> {
                            projetil.setLayerType(View.LAYER_TYPE_NONE, null);
                            removerViewAnimacao(projetil);
                        })
                        .start();
                for (ImageView copia : rastro) {
                    copia.animate()
                            .x(projetil.getX())
                            .y(projetil.getY())
                            .alpha(0f)
                            .setDuration(130L)
                            .setInterpolator(new AccelerateInterpolator())
                            .withEndAction(() -> {
                                copia.setLayerType(View.LAYER_TYPE_NONE, null);
                                removerViewAnimacao(copia);
                            })
                            .start();
                }
            }
        });
        movimento.start();
    }

    /** Coloca a imagem no ponto da curva, deitada como flecha (cabeça para onde voa). */
    private static void posicionarNaCurva(View imagem, PathMeasure curva, float comprimento,
                                          float progresso, float escala, float alpha,
                                          float[] pos, float[] tan) {
        curva.getPosTan(comprimento * Math.max(0f, Math.min(1f, progresso)), pos, tan);
        imagem.setX(pos[0]);
        imagem.setY(pos[1]);
        imagem.setRotation((float) Math.toDegrees(Math.atan2(tan[1], tan[0])) + 90f);
        imagem.setScaleX(escala);
        imagem.setScaleY(escala);
        imagem.setAlpha(alpha);
    }

    private ImageView criarImagemProjetil(int drawable, int tamanho, float alpha) {
        ImageView imagem = new ImageView(viewPrincipal.getContext());
        imagem.setImageResource(drawable);
        imagem.setScaleType(ImageView.ScaleType.FIT_CENTER);
        imagem.setClickable(false);
        imagem.setLayoutParams(new ConstraintLayout.LayoutParams(tamanho, tamanho));
        imagem.setPivotX(tamanho / 2f);
        imagem.setPivotY(tamanho / 2f);
        imagem.setAlpha(alpha);
        imagem.setX(-tamanho * 2f);
        imagem.setLayerType(View.LAYER_TYPE_HARDWARE, null);
        return imagem;
    }

    private static float desacelerar(float t) {
        float inverso = 1f - t;
        return 1f - (inverso * inverso);
    }

    /** Martelo: entra pela direita, cresce no centro da tela e bate só no alvo (ver SouzarView). */
    public void animMartelo(CartaBase alvo, Runnable onImpacto) {
        List<CartaBase> alvos = java.util.Collections.singletonList(alvo);
        if (variacaoDano("carta_souzar_a", Float.NaN, Float.NaN, alvos, 0, onImpacto, null, null)) return;
        float[] pos = posicoesAlvos(alvos);
        if (viewPrincipal == null || viewPrincipal.getWidth() <= 0 || pos.length == 0) {
            if (onImpacto != null) {
                onImpacto.run();
            }
            return;
        }
        adicionarOverlay(new SouzarView(viewPrincipal.getContext(), SouzarView.MARTELO, pos, 0f,
                new SouzarView.Eventos() {
                    @Override
                    public void aoImpacto() {
                        if (onImpacto != null) onImpacto.run();
                    }

                    @Override
                    public void aoFim() {
                    }
                }));
    }

    /**
     * Fantasma: a lâmina espectral (o desenho "efeitow") passa pela fileira atingida, aparecendo e
     * sumindo enquanto cresce; o dano sai no meio. Tem sempre o tamanho de uma fileira de 3 cartas,
     * centralizada na tela, não importa quantas cartas foram atingidas.
     */
    public void animFantasma(List<CartaBase> cartasAlvo, Runnable onImpacto, Runnable onComplete) {
        if (variacaoDano("carta_fantasma", Float.NaN, Float.NaN, cartasAlvo, 0, onImpacto, null, onComplete)) return;
        if (viewPrincipal == null || cartasAlvo == null || cartasAlvo.isEmpty()) {
            if (onImpacto != null) {
                onImpacto.run();
            }
            if (onComplete != null) {
                onComplete.run();
            }
            return;
        }

        RectF area = areaVisualCartas(cartasAlvo);
        if (area == null) {
            if (onImpacto != null) {
                onImpacto.run();
            }
            if (onComplete != null) {
                onComplete.run();
            }
            return;
        }

        ConstraintLayout.LayoutParams carta = TamanhoUI.getTamanhoCarta(true);
        int espaco = (TamanhoUI.width * 2) / 100;
        int larguraEfeito = Math.max(1, carta.width * 3 + espaco * 2);
        int alturaEfeito = Math.max(1, carta.height);
        float centroX = viewPrincipal.getWidth() > 0
                ? viewPrincipal.getWidth() / 2f
                : TamanhoUI.displayMetrics.widthPixels / 2f;
        float centroY = area.centerY();
        ImageView efeito = new ImageView(viewPrincipal.getContext());
        efeito.setImageResource(R.drawable.efeitow);
        efeito.setScaleType(ImageView.ScaleType.FIT_CENTER);
        efeito.setClickable(false);
        efeito.setAlpha(0f);
        efeito.setScaleX(0.72f);
        efeito.setScaleY(0.72f);
        efeito.setLayoutParams(new ConstraintLayout.LayoutParams(larguraEfeito, alturaEfeito));
        efeito.setX(centroX - larguraEfeito / 2f);
        efeito.setY(centroY - alturaEfeito / 2f);
        efeito.setPivotX(larguraEfeito / 2f);
        efeito.setPivotY(alturaEfeito / 2f);
        viewPrincipal.addView(efeito);
        efeito.bringToFront();

        ObjectAnimator alpha = ObjectAnimator.ofFloat(efeito, View.ALPHA, 0f, 1f, 0f);
        ObjectAnimator scaleX = ObjectAnimator.ofFloat(efeito, View.SCALE_X, 0.72f, 1f);
        ObjectAnimator scaleY = ObjectAnimator.ofFloat(efeito, View.SCALE_Y, 0.72f, 1f);
        boolean[] impactoAplicado = {false};
        Runnable aplicarImpacto = () -> {
            if (!impactoAplicado[0] && onImpacto != null) {
                impactoAplicado[0] = true;
                onImpacto.run();
            }
        };
        ValueAnimator impacto = ValueAnimator.ofFloat(0f, 1f);
        impacto.addUpdateListener(animator -> {
            if (animator.getAnimatedFraction() >= 0.5f) {
                aplicarImpacto.run();
            }
        });

        AnimatorSet animacaoEfeito = new AnimatorSet();
        animacaoEfeito.playTogether(alpha, scaleX, scaleY, impacto);
        animacaoEfeito.setDuration(700L);
        animacaoEfeito.setInterpolator(new AccelerateDecelerateInterpolator());
        boolean[] finalizado = {false};
        Runnable finalizar = () -> {
            if (finalizado[0]) {
                return;
            }
            finalizado[0] = true;
            aplicarImpacto.run();
            removerViewAnimacao(efeito);
            if (onComplete != null) {
                onComplete.run();
            }
        };
        animacaoEfeito.addListener(new AnimatorListenerAdapter() {
            @Override
            public void onAnimationEnd(Animator animation) {
                finalizar.run();
            }

            @Override
            public void onAnimationCancel(Animator animation) {
                finalizar.run();
            }
        });
        animacaoEfeito.start();
    }

    /** O que o Cetro Vampírico faz em cada momento da animação (ver CetroVampiricoView). */
    public interface OrbesVampiricos {
        void aoImpacto();

        /** Depois do dano: esta unidade perdeu vida? A esfera dela voa até a vida do jogador. */
        boolean levaVida(CartaBase carta);

        void aoCurar();
    }

    /** Cetro Vampírico: uma esfera vermelha surge no centro de cada unidade, causa o dano e voa até a vida. */
    public void animCetroVampirico(List<CartaBase> cartasAlvo, CartaBase heroi, OrbesVampiricos orbes) {
        List<CartaBase> visiveis = new ArrayList<>();
        for (CartaBase c : cartasAlvo) {
            if (centroNaPrincipal(c != null ? c.view(CartaBase.VIEW_CARTA) : null) != null) visiveis.add(c);
        }
        if (viewPrincipal == null || viewPrincipal.getWidth() <= 0 || visiveis.isEmpty()) {
            orbes.aoImpacto();
            orbes.aoCurar();
            return;
        }
        float[] vida = centroNaPrincipal(heroi != null ? heroi.view(CartaBase.VIEW_CARTA) : null);
        adicionarOverlay(new CetroVampiricoView(viewPrincipal.getContext(), posicoesAlvos(visiveis), vida,
                new CetroVampiricoView.Eventos() {
                    @Override
                    public void aoImpacto() {
                        // A esfera cobre o centro da carta: o "-5" sai na frente dela.
                        numeroNaFrente = true;
                        try {
                            orbes.aoImpacto();
                        } finally {
                            numeroNaFrente = false;
                        }
                    }

                    @Override
                    public boolean levaVida(int i) {
                        return orbes.levaVida(visiveis.get(i));
                    }

                    @Override
                    public void aoCurar() {
                        orbes.aoCurar();
                    }
                }));
    }

    /** Gume do Trovão: uma bola elétrica em cada carta e raios ligando todas (ver RaiosConectadosView). */
    public void animRaiosConectados(List<CartaBase> cartasAlvo, Runnable onImpacto, Runnable onFim) {
        float[] pos = posicoesAlvos(cartasAlvo);
        if (viewPrincipal == null || viewPrincipal.getWidth() <= 0 || pos.length == 0) {
            if (onImpacto != null) onImpacto.run();
            if (onFim != null) onFim.run();
            return;
        }
        adicionarOverlay(new RaiosConectadosView(viewPrincipal.getContext(), pos, new RaiosConectadosView.Eventos() {
            @Override
            public void aoImpacto() {
                // A bola cobre o centro da carta: o número sai na frente dela.
                numeroNaFrente = true;
                try {
                    if (onImpacto != null) onImpacto.run();
                } finally {
                    numeroNaFrente = false;
                }
            }

            @Override
            public void aoFim() {
                if (onFim != null) onFim.run();
            }
        }));
    }

    /** Martelo Tóxico: o primeiro alvo é o principal, os demais recebem os respingos (ver MarteloElementalView). */
    public void animMarteloToxico(float origemX, float origemY, List<CartaBase> alvos,
                                  Runnable onImpacto, Runnable onSecundario, Runnable onFim) {
        float[] pos = posicoesAlvos(alvos);
        if (viewPrincipal == null || viewPrincipal.getWidth() <= 0 || pos.length == 0) {
            if (onImpacto != null) onImpacto.run();
            if (onSecundario != null) onSecundario.run();
            if (onFim != null) onFim.run();
            return;
        }
        adicionarOverlay(new MarteloElementalView(viewPrincipal.getContext(),
                MarteloElementalView.TOXICO, pos, origemX, origemY,
                new MarteloElementalView.Eventos() {
                    @Override
                    public void aoImpacto() {
                        if (onImpacto != null) onImpacto.run();
                    }

                    @Override
                    public void aoSecundario() {
                        if (onSecundario != null) onSecundario.run();
                    }

                    @Override
                    public void aoFim() {
                        if (onFim != null) onFim.run();
                    }
                }));
    }

    /** Martelo da Luz: raio de luz cai do alto da tela no alvo (ver RaioLuzView). */
    public void animRaioLuz(CartaBase alvo, Runnable onImpacto, Runnable onFim) {
        List<CartaBase> alvos = new ArrayList<>();
        alvos.add(alvo);
        float[] pos = posicoesAlvos(alvos);
        if (viewPrincipal == null || viewPrincipal.getWidth() <= 0 || pos.length < 4) {
            if (onImpacto != null) onImpacto.run();
            if (onFim != null) onFim.run();
            return;
        }
        adicionarOverlay(new RaioLuzView(viewPrincipal.getContext(), pos, new RaioLuzView.Eventos() {
            @Override
            public void aoImpacto() {
                if (onImpacto != null) onImpacto.run();
            }

            @Override
            public void aoFim() {
                if (onFim != null) onFim.run();
            }
        }));
    }

    /** Solar: um sol nasce acima dos inimigos e solta um raio em cada um (ver SolarView). */
    public void animSolar(List<CartaBase> cartasAlvo, Runnable onImpacto, Runnable onFim) {
        List<CartaBase> visiveis = new ArrayList<>();
        for (CartaBase c : cartasAlvo) {
            if (centroNaPrincipal(c != null ? c.view(CartaBase.VIEW_CARTA) : null) != null) visiveis.add(c);
        }
        if (viewPrincipal == null || viewPrincipal.getWidth() <= 0 || visiveis.isEmpty()) {
            if (onImpacto != null) onImpacto.run();
            if (onFim != null) onFim.run();
            return;
        }
        boolean[] comDefesa = new boolean[visiveis.size()];
        for (int i = 0; i < comDefesa.length; i++) comDefesa[i] = visiveis.get(i).defesaBotAtual > 0;
        adicionarOverlay(new SolarView(viewPrincipal.getContext(), posicoesAlvos(visiveis), comDefesa,
                new SolarView.Eventos() {
                    @Override
                    public void aoImpacto() {
                        // O clarão cobre o centro da carta: o número sai na frente dele.
                        numeroNaFrente = true;
                        try {
                            if (onImpacto != null) onImpacto.run();
                        } finally {
                            numeroNaFrente = false;
                        }
                    }

                    @Override
                    public void aoFim() {
                        if (onFim != null) onFim.run();
                    }
                }));
    }

    /** Lua: cada mana do jogador vira uma luz que carrega o crescente, e ele corta o alvo (ver LuaView). */
    public void animLua(CartaBase alvo, int mana, Runnable onImpacto, Runnable onFim) {
        float[] pos = centroNaPrincipal(alvo != null ? alvo.view(CartaBase.VIEW_CARTA) : null);
        if (viewPrincipal == null || viewPrincipal.getWidth() <= 0 || pos == null) {
            if (onImpacto != null) onImpacto.run();
            if (onFim != null) onFim.run();
            return;
        }
        float[] orbeMana = centroNaPrincipal(orbeManaHud != null ? orbeManaHud.get() : null);
        adicionarOverlay(new LuaView(viewPrincipal.getContext(), pos, orbeMana, mana, new LuaView.Eventos() {
            @Override
            public void aoImpacto() {
                if (onImpacto != null) onImpacto.run();
            }

            @Override
            public void aoFim() {
                if (onFim != null) onFim.run();
            }
        }));
    }

    /** Livro Arcano: selo arcano que se fecha no alvo (ver MarteloElementalView.SELO). */
    public void animSeloArcano(List<CartaBase> alvos, Runnable onImpacto, Runnable onFim) {
        float[] pos = posicoesAlvos(alvos);
        if (viewPrincipal == null || viewPrincipal.getWidth() <= 0 || pos.length == 0) {
            if (onImpacto != null) onImpacto.run();
            if (onFim != null) onFim.run();
            return;
        }
        adicionarOverlay(new MarteloElementalView(viewPrincipal.getContext(), MarteloElementalView.SELO, pos,
                Float.NaN, Float.NaN, new MarteloElementalView.Eventos() {
                    @Override
                    public void aoImpacto() {
                        if (onImpacto != null) onImpacto.run();
                    }

                    @Override
                    public void aoSecundario() {
                    }

                    @Override
                    public void aoFim() {
                        if (onFim != null) onFim.run();
                    }
                }));
    }

    private float[] posicoesAlvos(List<CartaBase> cartas) {
        List<float[]> lista = new ArrayList<>();
        if (cartas != null) {
            for (CartaBase c : cartas) {
                float[] p = centroNaPrincipal(c != null ? c.view(CartaBase.VIEW_CARTA) : null);
                if (p != null) lista.add(p);
            }
        }
        float[] arr = new float[lista.size() * 4];
        for (int i = 0; i < lista.size(); i++) {
            System.arraycopy(lista.get(i), 0, arr, i * 4, 4);
        }
        return arr;
    }

    private List<PointF> criarPontosTrovao(List<CartaBase> cartasAlvo, PointF raiz) {
        List<PointF> pontos = new ArrayList<>();
        int[] posicaoPrincipal = new int[2];
        viewPrincipal.getLocationOnScreen(posicaoPrincipal);

        for (CartaBase cartaAlvo : cartasAlvo) {
            if (cartaAlvo == null || cartaAlvo.view(CartaBase.VIEW_CARTA) == null) {
                continue;
            }

            View viewCarta = cartaAlvo.view(CartaBase.VIEW_CARTA);
            int largura = viewCarta.getWidth() > 0 ? viewCarta.getWidth() : viewCarta.getLayoutParams().width;
            int altura = viewCarta.getHeight() > 0 ? viewCarta.getHeight() : viewCarta.getLayoutParams().height;
            if (largura <= 0 || altura <= 0) {
                continue;
            }

            int[] posicaoCarta = new int[2];
            viewCarta.getLocationOnScreen(posicaoCarta);
            pontos.add(new PointF(
                    posicaoCarta[0] - posicaoPrincipal[0] + (largura / 2f),
                    posicaoCarta[1] - posicaoPrincipal[1] + (altura / 2f)
            ));
        }

        return pontos;
    }

    private List<PointF> criarCaminhoTrovao(PointF raiz, List<PointF> pontosAlvo) {
        List<PointF> caminho = new ArrayList<>();
        caminho.add(new PointF(raiz.x, raiz.y));

        List<PointF> alvosRestantes = new ArrayList<>(pontosAlvo);
        PointF origemAtual = raiz;
        while (!alvosRestantes.isEmpty()) {
            PointF proximoAlvo = removerAlvoMaisProximo(origemAtual, alvosRestantes);
            if (proximoAlvo == null) {
                break;
            }

            caminho.add(new PointF(proximoAlvo.x, proximoAlvo.y));
            origemAtual = proximoAlvo;
        }

        return caminho;
    }

    private PointF removerAlvoMaisProximo(PointF origem, List<PointF> alvosRestantes) {
        PointF melhorAlvo = null;
        float melhorDistancia = Float.MAX_VALUE;

        for (PointF alvo : alvosRestantes) {
            float distancia = distanciaQuadrada(origem, alvo);
            if (distancia < melhorDistancia) {
                melhorDistancia = distancia;
                melhorAlvo = alvo;
            }
        }

        if (melhorAlvo != null) {
            alvosRestantes.remove(melhorAlvo);
        }
        return melhorAlvo;
    }

    private float distanciaQuadrada(PointF pontoA, PointF pontoB) {
        float dx = pontoA.x - pontoB.x;
        float dy = pontoA.y - pontoB.y;
        return (dx * dx) + (dy * dy);
    }

    private void animarEtapaTrovao(List<List<TrovaoLigacao>> etapas, int indiceEtapa,
                                   List<View> viewsTrovao, int larguraRaio, int alturaRaio,
                                   long duracaoSegmentoMs, long delayEntreEtapasMs,
                                   long duracaoFadeMs, Runnable onComplete) {
        if (indiceEtapa >= etapas.size()) {
            finalizarAnimTrovao(viewsTrovao, duracaoFadeMs, onComplete);
            return;
        }

        List<TrovaoLigacao> etapa = etapas.get(indiceEtapa);
        if (etapa.isEmpty()) {
            animarEtapaTrovao(
                    etapas,
                    indiceEtapa + 1,
                    viewsTrovao,
                    larguraRaio,
                    alturaRaio,
                    duracaoSegmentoMs,
                    delayEntreEtapasMs,
                    duracaoFadeMs,
                    onComplete
            );
            return;
        }

        int[] pendentes = {etapa.size()};
        Runnable finalizarSegmento = () -> {
            pendentes[0] -= 1;
            if (pendentes[0] > 0) {
                return;
            }

            new Handler(Looper.getMainLooper()).postDelayed(() -> animarEtapaTrovao(
                    etapas,
                    indiceEtapa + 1,
                    viewsTrovao,
                    larguraRaio,
                    alturaRaio,
                    duracaoSegmentoMs,
                    delayEntreEtapasMs,
                    duracaoFadeMs,
                    onComplete
            ), RelogioAnim.ms(delayEntreEtapasMs));
        };

        for (TrovaoLigacao ligacao : etapa) {
            View segmento = criarSegmentoTrovao(ligacao.origem, ligacao.destino, larguraRaio, alturaRaio);
            if (segmento == null) {
                finalizarSegmento.run();
                continue;
            }

            viewsTrovao.add(segmento);
            ObjectAnimator escalaY = ObjectAnimator.ofFloat(segmento, "scaleY", 0f, 1f);
            ObjectAnimator alpha = ObjectAnimator.ofFloat(segmento, "alpha", 0f, 1f);
            AnimatorSet aparecer = new AnimatorSet();
            aparecer.playTogether(escalaY, alpha);
            aparecer.setDuration(duracaoSegmentoMs);
            aparecer.setInterpolator(new LinearInterpolator());
            aparecer.addListener(new AnimatorListenerAdapter() {
                @Override
                public void onAnimationEnd(Animator animation) {
                    finalizarSegmento.run();
                }

                @Override
                public void onAnimationCancel(Animator animation) {
                    finalizarSegmento.run();
                }
            });
            aparecer.start();
        }
    }

    private void finalizarAnimTrovao(List<View> viewsTrovao, long duracaoFadeMs, Runnable onComplete) {
        if (viewsTrovao.isEmpty()) {
            if (onComplete != null) {
                onComplete.run();
            }
            return;
        }

        List<Animator> fades = new ArrayList<>();
        for (View viewTrovao : viewsTrovao) {
            fades.add(ObjectAnimator.ofFloat(viewTrovao, "alpha", viewTrovao.getAlpha(), 0f));
        }

        AnimatorSet sumir = new AnimatorSet();
        sumir.playTogether(fades);
        sumir.setDuration(duracaoFadeMs);
        sumir.setInterpolator(new LinearInterpolator());
        sumir.addListener(new AnimatorListenerAdapter() {
            @Override
            public void onAnimationEnd(Animator animation) {
                for (View viewTrovao : viewsTrovao) {
                    removerViewAnimacao(viewTrovao);
                }
                if (onComplete != null) {
                    onComplete.run();
                }
            }

            @Override
            public void onAnimationCancel(Animator animation) {
                for (View viewTrovao : viewsTrovao) {
                    removerViewAnimacao(viewTrovao);
                }
            }
        });
        sumir.start();
    }

    private View criarSegmentoTrovao(PointF origem, PointF destino, int larguraRaio, int alturaRaio) {
        float dx = destino.x - origem.x;
        float dy = destino.y - origem.y;
        int comprimento = (int) Math.max(1f, Math.hypot(dx, dy));
        if (comprimento <= 0) {
            return null;
        }

        FrameLayout segmento = new FrameLayout(viewPrincipal.getContext());
        segmento.setClickable(false);
        segmento.setClipChildren(true);
        segmento.setClipToPadding(true);
        segmento.setLayoutParams(new ConstraintLayout.LayoutParams(larguraRaio, comprimento));
        segmento.setX(origem.x - (larguraRaio / 2f));
        segmento.setY(origem.y);
        segmento.setPivotX(larguraRaio / 2f);
        segmento.setPivotY(0f);
        segmento.setRotation((float) Math.toDegrees(Math.atan2(dy, dx)) - 90f);
        segmento.setScaleY(0f);
        segmento.setAlpha(0f);

        int sobreposicao = Math.max(1, larguraRaio / 5);
        int passo = Math.max(1, alturaRaio - sobreposicao);
        for (int y = -sobreposicao; y < comprimento; y += passo) {
            ImageView imgTrovao = new ImageView(viewPrincipal.getContext());
            imgTrovao.setImageResource(R.drawable.trovao);
            imgTrovao.setScaleType(ImageView.ScaleType.FIT_XY);
            imgTrovao.setClickable(false);

            FrameLayout.LayoutParams paramsTrovao = new FrameLayout.LayoutParams(larguraRaio, alturaRaio);
            paramsTrovao.topMargin = y;
            segmento.addView(imgTrovao, paramsTrovao);
        }

        viewPrincipal.addView(segmento);
        segmento.bringToFront();
        return segmento;
    }

    private static class TrovaoLigacao {
        final PointF origem;
        final PointF destino;
        final int ordem;

        TrovaoLigacao(PointF origem, PointF destino, int ordem) {
            this.origem = origem;
            this.destino = destino;
            this.ordem = ordem;
        }
    }

    private static class TrovaoSouzarAView extends View {
        private final List<PointF> caminho;
        private final List<Float> comprimentos = new ArrayList<>();
        private final Bitmap bitmapTrovao;
        private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG);
        private final RectF destinoBitmap = new RectF();
        private final int larguraRaio;
        private final int alturaRaio;
        private float comprimentoTotal;
        private float progresso;

        TrovaoSouzarAView(Context context, List<PointF> caminho, int larguraRaio, int alturaRaio) {
            super(context);
            this.caminho = new ArrayList<>(caminho);
            this.larguraRaio = Math.max(1, larguraRaio);
            this.alturaRaio = Math.max(1, alturaRaio);
            this.bitmapTrovao = BitmapFactory.decodeResource(context.getResources(), R.drawable.trovao);
            calcularComprimentos();
        }

        void setProgresso(float progresso) {
            this.progresso = Math.max(0f, Math.min(1f, progresso));
            invalidate();
        }

        private void calcularComprimentos() {
            comprimentoTotal = 0f;
            comprimentos.clear();
            for (int i = 0; i < caminho.size() - 1; i++) {
                PointF origem = caminho.get(i);
                PointF destino = caminho.get(i + 1);
                float comprimento = (float) Math.hypot(destino.x - origem.x, destino.y - origem.y);
                comprimentos.add(comprimento);
                comprimentoTotal += comprimento;
            }
        }

        @Override
        protected void onDraw(Canvas canvas) {
            super.onDraw(canvas);
            if (caminho.size() < 2 || comprimentoTotal <= 0f) {
                return;
            }

            float restante = comprimentoTotal * progresso;
            for (int i = 0; i < caminho.size() - 1 && restante > 0f; i++) {
                float comprimentoSegmento = comprimentos.get(i);
                float comprimentoVisivel = Math.min(restante, comprimentoSegmento);
                desenharSegmento(canvas, caminho.get(i), caminho.get(i + 1), comprimentoVisivel);
                restante -= comprimentoSegmento;
            }
        }

        private void desenharSegmento(Canvas canvas, PointF origem, PointF destino, float comprimentoVisivel) {
            if (comprimentoVisivel <= 0f) {
                return;
            }

            float dx = destino.x - origem.x;
            float dy = destino.y - origem.y;
            float angulo = (float) Math.toDegrees(Math.atan2(dy, dx)) - 90f;
            int sobreposicao = Math.max(1, larguraRaio / 5);
            int passo = Math.max(1, alturaRaio - sobreposicao);

            canvas.save();
            canvas.translate(origem.x, origem.y);
            canvas.rotate(angulo);
            for (int y = -sobreposicao; y < comprimentoVisivel; y += passo) {
                float bottom = Math.min(y + alturaRaio, comprimentoVisivel);
                if (bottom <= 0f) {
                    continue;
                }

                destinoBitmap.set(
                        -larguraRaio / 2f,
                        y,
                        larguraRaio / 2f,
                        bottom
                );
                if (bitmapTrovao != null) {
                    canvas.drawBitmap(bitmapTrovao, null, destinoBitmap, paint);
                } else {
                    canvas.drawRect(destinoBitmap, paint);
                }
            }
            canvas.restore();
        }
    }

    public void animSouzarB(Runnable onComplete) {
        animSouzarB(new Random().nextBoolean(), null, onComplete);
    }

    public void animSouzarB(boolean fileiraDeCima, Runnable onMetade, Runnable onComplete) {
        animSouzarB(fileiraDeCima, null, onMetade, onComplete);
    }

    /** souzar_b: esfera de raios no meio da fileira explode em feixes que a varrem (ver SouzarView). */
    public void animSouzarB(boolean fileiraDeCima, List<CartaBase> alvos, Runnable onMetade, Runnable onComplete) {
        if (viewPrincipal == null || viewPrincipal.getWidth() <= 0) {
            if (onMetade != null) {
                onMetade.run();
            }
            if (onComplete != null) {
                onComplete.run();
            }
            return;
        }

        ConstraintLayout.LayoutParams paramsFileira = TamanhoUI.getParamsBaralho(fileiraDeCima ? 3 : 0, false, true);
        float centroY = paramsFileira.topMargin + (paramsFileira.height / 2f);
        RectF area = areaVisualCartas(alvos);
        if (area != null) centroY = area.centerY();
        adicionarOverlay(new SouzarView(viewPrincipal.getContext(), SouzarView.TEMPESTADE, posicoesAlvos(alvos), centroY,
                new SouzarView.Eventos() {
                    @Override
                    public void aoImpacto() {
                        if (onMetade != null) onMetade.run();
                    }

                    @Override
                    public void aoFim() {
                        if (onComplete != null) onComplete.run();
                    }
                }));
    }

    private ImageView criarViewAnimacaoCarta(CartaBase cartaAlvo, int drawableRes) {
        if (viewPrincipal == null || cartaAlvo == null || cartaAlvo.view(CartaBase.VIEW_CARTA) == null) {
            return null;
        }

        View viewCarta = cartaAlvo.view(CartaBase.VIEW_CARTA);
        int largura = viewCarta.getWidth() > 0 ? viewCarta.getWidth() : viewCarta.getLayoutParams().width;
        int altura = viewCarta.getHeight() > 0 ? viewCarta.getHeight() : viewCarta.getLayoutParams().height;
        if (largura <= 0 || altura <= 0) {
            return null;
        }

        int[] posicaoPrincipal = new int[2];
        int[] posicaoCarta = new int[2];
        viewPrincipal.getLocationOnScreen(posicaoPrincipal);
        viewCarta.getLocationOnScreen(posicaoCarta);

        ImageView imgAnimacao = new ImageView(viewPrincipal.getContext());
        imgAnimacao.setImageResource(drawableRes);
        imgAnimacao.setScaleType(ImageView.ScaleType.FIT_CENTER);
        imgAnimacao.setClickable(false);
        imgAnimacao.setLayoutParams(new ConstraintLayout.LayoutParams(largura, altura));
        imgAnimacao.setX(posicaoCarta[0] - posicaoPrincipal[0]);
        imgAnimacao.setY(posicaoCarta[1] - posicaoPrincipal[1]);
        imgAnimacao.setPivotX(largura / 2f);
        imgAnimacao.setPivotY(altura / 2f);
        imgAnimacao.setRotation(viewCarta.getRotation());
        viewPrincipal.addView(imgAnimacao);
        imgAnimacao.bringToFront();
        return imgAnimacao;
    }

    private RectF areaVisualCartas(List<CartaBase> cartas) {
        if (viewPrincipal == null || cartas == null) return null;
        int[] origem = new int[2];
        int[] posicao = new int[2];
        viewPrincipal.getLocationOnScreen(origem);
        RectF area = new RectF();
        for (CartaBase carta : cartas) {
            View visual = carta == null ? null : carta.view(CartaBase.VIEW_CARTA);
            if (visual == null || !visual.isShown() || visual.getWidth() <= 0 || visual.getHeight() <= 0) continue;
            visual.getLocationOnScreen(posicao);
            float x = posicao[0] - origem[0];
            float y = posicao[1] - origem[1];
            area.union(x, y, x + visual.getWidth() * visual.getScaleX(),
                    y + visual.getHeight() * visual.getScaleY());
        }
        return area.isEmpty() ? null : area;
    }

    public void animMachadoEspadaCeu(List<CartaBase> cartasAlvo, Runnable onImpacto) {
        animMachadoEspadaCeu(cartasAlvo, 0, onImpacto);
    }

    public void animMachadoEspadaCeu(List<CartaBase> cartasAlvo, int girosCompletos, Runnable onImpacto) {
        animMachadoEspadaCeu(cartasAlvo, girosCompletos, onImpacto, null);
    }

    public void animMachadoEspadaCeu(List<CartaBase> cartasAlvo, int girosCompletos,
                                     Runnable onImpacto, Runnable onComplete) {
        if (cartasAlvo == null || cartasAlvo.isEmpty()) {
            if (onImpacto != null) {
                onImpacto.run();
            }
            if (onComplete != null) {
                onComplete.run();
            }
            return;
        }

        List<CartaBase> cartasValidas = new ArrayList<>();
        for (CartaBase cartaAlvo : cartasAlvo) {
            if (cartaAlvo != null && cartaAlvo.view(CartaBase.VIEW_CARTA) != null) {
                cartasValidas.add(cartaAlvo);
            }
        }

        if (cartasValidas.isEmpty()) {
            if (onImpacto != null) {
                onImpacto.run();
            }
            if (onComplete != null) {
                onComplete.run();
            }
            return;
        }

        animMachadoEspadaCeuCorte(cartasValidas.get(0), girosCompletos, onImpacto, onComplete);
    }

    private void animMachadoEspadaCeuCorte(CartaBase cartaReferencia, int girosCompletos,
                                           Runnable onImpacto, Runnable onComplete) {
        if (viewPrincipal == null || cartaReferencia == null || cartaReferencia.view(CartaBase.VIEW_CARTA) == null) {
            if (onImpacto != null) {
                onImpacto.run();
            }
            if (onComplete != null) {
                onComplete.run();
            }
            return;
        }

        View viewCarta = cartaReferencia.view(CartaBase.VIEW_CARTA);
        int larguraCarta = viewCarta.getWidth() > 0 ? viewCarta.getWidth() : viewCarta.getLayoutParams().width;
        int alturaCarta = viewCarta.getHeight() > 0 ? viewCarta.getHeight() : viewCarta.getLayoutParams().height;
        if (larguraCarta <= 0 || alturaCarta <= 0) {
            if (onImpacto != null) {
                onImpacto.run();
            }
            if (onComplete != null) {
                onComplete.run();
            }
            return;
        }

        int larguraEspada = larguraCarta + (larguraCarta / 2);
        int alturaEspada = alturaCarta + (alturaCarta / 2);
        int larguraTela = viewPrincipal.getWidth();
        int alturaTela = viewPrincipal.getHeight();
        if (larguraTela <= 0 || alturaTela <= 0) {
            if (onImpacto != null) {
                onImpacto.run();
            }
            if (onComplete != null) {
                onComplete.run();
            }
            return;
        }

        float centroTelaX = larguraTela / 2f;
        float centroTelaY = alturaTela / 2f;
        float posicaoX = centroTelaX - (larguraEspada / 2f);
        float posicaoY = centroTelaY - alturaEspada;

        ImageView espada = new ImageView(viewPrincipal.getContext());
        espada.setImageResource(R.drawable.espada_anim);
        espada.setScaleType(ImageView.ScaleType.FIT_CENTER);
        espada.setClickable(false);
        espada.setEnabled(false);
        espada.setLayoutParams(new ConstraintLayout.LayoutParams(larguraEspada, alturaEspada));
        espada.setX(posicaoX);
        espada.setY(posicaoY);
        espada.setPivotX(larguraEspada / 2f);
        espada.setPivotY(alturaEspada);
        espada.setRotation(-125f);
        espada.setAlpha(1f);
        viewPrincipal.addView(espada);
        espada.bringToFront();

        int duracaoMs = 600;
        int girosExtras = Math.max(0, girosCompletos);
        ObjectAnimator rotacao = girosExtras <= 0
                ? ObjectAnimator.ofFloat(espada, View.ROTATION, -125f, 0f, 90f)
                : ObjectAnimator.ofFloat(
                        espada,
                        View.ROTATION,
                        -125f,
                        0f + (180f * girosExtras),
                        90f + (360f * girosExtras)
                );
        AnimatorSet corte = new AnimatorSet();
        corte.playTogether(rotacao);
        corte.setDuration(duracaoMs);
        corte.setInterpolator(new AccelerateDecelerateInterpolator());

        int impactos = Math.max(1, girosExtras + 1);
        int[] impactosAplicados = {0};
        Runnable aplicarImpacto = () -> {
            if (impactosAplicados[0] >= impactos) {
                return;
            }
            impactosAplicados[0] += 1;
            if (onImpacto != null) {
                onImpacto.run();
            }
        };

        Handler handlerDano = new Handler(Looper.getMainLooper());
        List<Runnable> impactosAgendados = new ArrayList<>();
        for (int i = 0; i < impactos; i++) {
            Runnable impactoAgendado = aplicarImpacto::run;
            impactosAgendados.add(impactoAgendado);
            long delayImpacto = impactos == 1
                    ? 300L
                    : Math.round(((i + 1) * duracaoMs) / (float) (impactos + 1));
            handlerDano.postDelayed(impactoAgendado, RelogioAnim.ms(delayImpacto));
        }

        boolean[] animacaoEncerrada = {false};
        Runnable finalizarAnimacao = () -> {
            if (animacaoEncerrada[0]) {
                return;
            }
            animacaoEncerrada[0] = true;
            for (Runnable impactoAgendado : impactosAgendados) {
                handlerDano.removeCallbacks(impactoAgendado);
            }
            while (impactosAplicados[0] < impactos) {
                aplicarImpacto.run();
            }
            if (onComplete != null) {
                onComplete.run();
            }
            removerViewAnimacao(espada);
        };

        corte.addListener(new AnimatorListenerAdapter() {
            @Override
            public void onAnimationEnd(Animator animation) {
                finalizarAnimacao.run();
            }

            @Override
            public void onAnimationCancel(Animator animation) {
                finalizarAnimacao.run();
            }
        });
        corte.start();
    }

    public void animBuffMaoVeigarA(List<CartaBase> cartasMao, Runnable onComplete) {
        if (viewPrincipal == null || cartasMao == null || cartasMao.isEmpty()) {
            if (onComplete != null) {
                onComplete.run();
            }
            return;
        }

        int buffsCriados = 0;

        for (CartaBase cartaMao : cartasMao) {
            if (cartaMao == null || cartaMao.view(CartaBase.VIEW_CARTA) == null || cartaMao.cemiterio) {
                continue;
            }

            View viewCarta = cartaMao.view(CartaBase.VIEW_CARTA);
            if (viewCarta.getVisibility() != View.VISIBLE) {
                continue;
            }
            if (!(viewCarta instanceof ViewGroup)) {
                continue;
            }

            int largura = viewCarta.getWidth() > 0 ? viewCarta.getWidth() : viewCarta.getLayoutParams().width;
            int altura = viewCarta.getHeight() > 0 ? viewCarta.getHeight() : viewCarta.getLayoutParams().height;
            if (largura <= 0 || altura <= 0) {
                continue;
            }

            removerBuffMaoVeigarA(viewCarta);

            int margem = getMargemBuffMaoVeigarA(viewCarta, largura);
            BuffMaoVeigarAView viewBuff = new BuffMaoVeigarAView(
                    viewCarta.getContext(),
                    largura,
                    altura,
                    margem,
                    Math.max(getDp(viewCarta, 16), Math.round(largura * 0.28f))
            );
            viewBuff.setClickable(false);
            viewBuff.setEnabled(false);
            ConstraintLayout.LayoutParams paramsBuff = new ConstraintLayout.LayoutParams(
                    largura + (margem * 2),
                    altura + (margem * 2)
            );
            paramsBuff.leftToLeft = ConstraintLayout.LayoutParams.PARENT_ID;
            paramsBuff.topToTop = ConstraintLayout.LayoutParams.PARENT_ID;
            viewBuff.setLayoutParams(paramsBuff);
            ViewGroup grupoCarta = (ViewGroup) viewCarta;
            viewPrincipal.setClipChildren(false);
            viewPrincipal.setClipToPadding(false);
            grupoCarta.setClipChildren(false);
            grupoCarta.setClipToPadding(false);
            grupoCarta.addView(viewBuff, 0);
            atualizarPosicaoBuffMaoVeigarA(viewCarta, viewBuff, margem);

            ValueAnimator movimento = ValueAnimator.ofFloat(0f, 1f);
            movimento.setDuration(4100L);
            movimento.setRepeatCount(ValueAnimator.INFINITE);
            movimento.setInterpolator(new LinearInterpolator());
            movimento.addUpdateListener(animator -> {
                atualizarPosicaoBuffMaoVeigarA(viewCarta, viewBuff, margem);
                viewBuff.setProgresso((float) animator.getAnimatedValue());
            });
            movimento.start();

            buffsMaoVeigarA.put(viewCarta, new BuffMaoVeigarA(viewBuff, movimento));
            buffsCriados += 1;
        }

        if (onComplete != null) {
            long espera = buffsCriados > 0 ? 500L : 0L;
            new Handler(Looper.getMainLooper()).postDelayed(onComplete, RelogioAnim.ms(espera));
        }
    }

    public void limparBuffsMaoVeigarA() {
        List<View> cartas = new ArrayList<>(buffsMaoVeigarA.keySet());
        for (View carta : cartas) {
            removerBuffMaoVeigarA(carta);
        }
    }

    public void limparBuffDefesaMagia() {
        if (animacaoBuffDefesaMagia != null) {
            animacaoBuffDefesaMagia.cancel();
            animacaoBuffDefesaMagia = null;
        }
        if (buffDefesaMagia != null) {
            removerViewAnimacao(buffDefesaMagia);
            buffDefesaMagia = null;
        }
        cartaBuffDefesaMagia = null;
    }

    public void animRunaInjecao() {
        if (viewPrincipal == null) {
            return;
        }

        limparRunaInjecao();

        ConstraintLayout.LayoutParams tamanhoCartaCampo = TamanhoUI.getTamanhoCarta(false);
        int tamanho = Math.max(1, tamanhoCartaCampo.height * 4);
        runaInjecao = new ImageView(viewPrincipal.getContext());
        runaInjecao.setImageResource(R.drawable.runa);
        runaInjecao.setScaleType(ImageView.ScaleType.FIT_CENTER);
        runaInjecao.setClickable(false);
        runaInjecao.setEnabled(false);
        runaInjecao.setVisibility(View.INVISIBLE);

        ConstraintLayout.LayoutParams params = new ConstraintLayout.LayoutParams(tamanho, tamanho);
        params.leftToLeft = ConstraintLayout.LayoutParams.PARENT_ID;
        params.topToTop = ConstraintLayout.LayoutParams.PARENT_ID;
        viewPrincipal.setClipChildren(false);
        viewPrincipal.setClipToPadding(false);
        int larguraPaiInicial = viewPrincipal.getWidth() > 0
                ? viewPrincipal.getWidth()
                : TamanhoUI.displayMetrics.widthPixels;
        int alturaPaiInicial = viewPrincipal.getHeight() > 0
                ? viewPrincipal.getHeight()
                : TamanhoUI.displayMetrics.heightPixels;
        runaInjecao.setX((larguraPaiInicial - tamanho) / 2f);
        runaInjecao.setY(alturaPaiInicial - (tamanho / 2.7f));
        ImageView runaAtual = runaInjecao;
        viewPrincipal.addView(runaInjecao, 0, params);

        runaAtual.post(() -> {
            if (runaInjecao != runaAtual || runaAtual.getParent() == null) {
                return;
            }

            int larguraPai = viewPrincipal.getWidth() > 0
                    ? viewPrincipal.getWidth()
                    : TamanhoUI.displayMetrics.widthPixels;
            int alturaPai = viewPrincipal.getHeight() > 0
                    ? viewPrincipal.getHeight()
                    : TamanhoUI.displayMetrics.heightPixels;
            runaAtual.setX((larguraPai - tamanho) / 2f);
            runaAtual.setY(alturaPai - (tamanho / 2.7f));
            runaAtual.setVisibility(View.VISIBLE);

            animacaoRunaInjecao = ObjectAnimator.ofFloat(runaAtual, View.ROTATION, 0f, 360f);
            animacaoRunaInjecao.setDuration(4000L);
            animacaoRunaInjecao.setRepeatCount(ValueAnimator.INFINITE);
            animacaoRunaInjecao.setInterpolator(new LinearInterpolator());
            animacaoRunaInjecao.start();
        });
    }

    public void limparRunaInjecao() {
        if (animacaoRunaInjecao != null) {
            animacaoRunaInjecao.cancel();
            animacaoRunaInjecao = null;
        }

        if (runaInjecao != null) {
            removerViewAnimacao(runaInjecao);
            runaInjecao = null;
        }
    }

    public void removerBuffMaoVeigarA(View viewCarta) {
        BuffMaoVeigarA buff = buffsMaoVeigarA.remove(viewCarta);
        if (buff == null) {
            return;
        }

        if (buff.animator != null) {
            buff.animator.cancel();
        }
        removerViewAnimacao(buff.view);
    }

    public void atualizarBuffMaoVeigarA(View viewCarta) {
        BuffMaoVeigarA buff = buffsMaoVeigarA.get(viewCarta);
        if (buff == null || buff.view == null || viewCarta == null) {
            return;
        }

        int largura = viewCarta.getWidth() > 0 ? viewCarta.getWidth() : viewCarta.getLayoutParams().width;
        int margem = getMargemBuffMaoVeigarA(viewCarta, largura);
        atualizarPosicaoBuffMaoVeigarA(viewCarta, buff.view, margem);
    }

    private int getMargemBuffMaoVeigarA(View viewCarta, int largura) {
        return Math.max(getDp(viewCarta, 14), Math.round(largura * 0.24f));
    }

    private void atualizarPosicaoBuffMaoVeigarA(View viewCarta, View viewBuff, int margem) {
        if (viewPrincipal == null || viewCarta == null || viewBuff == null) {
            return;
        }

        int largura = viewCarta.getWidth() > 0 ? viewCarta.getWidth() : viewCarta.getLayoutParams().width;
        int altura = viewCarta.getHeight() > 0 ? viewCarta.getHeight() : viewCarta.getLayoutParams().height;
        ViewGroup.LayoutParams params = viewBuff.getLayoutParams();
        int larguraBuff = largura + (margem * 2);
        int alturaBuff = altura + (margem * 2);
        if (params != null && (params.width != larguraBuff || params.height != alturaBuff)) {
            params.width = larguraBuff;
            params.height = alturaBuff;
            viewBuff.setLayoutParams(params);
        }
        viewBuff.setX(-margem);
        viewBuff.setY(-margem);
        viewBuff.setPivotX(0f);
        viewBuff.setPivotY(0f);
        viewBuff.setScaleX(1f);
        viewBuff.setScaleY(1f);
        viewBuff.setRotation(0f);
        viewBuff.setTranslationZ(0f);
        if (viewBuff.getParent() == viewCarta && viewCarta instanceof ViewGroup) {
            ViewGroup grupoCarta = (ViewGroup) viewCarta;
            int indiceBuff = grupoCarta.indexOfChild(viewBuff);
            if (indiceBuff > 0) {
                grupoCarta.removeView(viewBuff);
                grupoCarta.addView(viewBuff, 0);
            }
        }
        viewBuff.setVisibility(viewCarta.getVisibility() == View.VISIBLE ? View.VISIBLE : View.GONE);
    }

    public void animPedrasVeigarA(List<CartaBase> cartasAlvo, Runnable onImpacto, Runnable onComplete) {
        if (variacaoDano("veigar_b", Float.NaN, Float.NaN, cartasAlvo, 0, onImpacto, null, onComplete)) return;
        if (viewPrincipal == null || cartasAlvo == null || cartasAlvo.isEmpty()) {
            if (onImpacto != null) {
                onImpacto.run();
            }
            if (onComplete != null) {
                onComplete.run();
            }
            return;
        }

        List<ImageView> pedras = new ArrayList<>();
        for (CartaBase cartaAlvo : cartasAlvo) {
            ImageView pedra = criarViewAnimacaoCarta(cartaAlvo, R.drawable.pedra);
            if (pedra == null) {
                continue;
            }

            pedra.setScaleType(ImageView.ScaleType.FIT_CENTER);
            pedra.setAlpha(0f);
            pedra.setScaleX(0.58f);
            pedra.setScaleY(0.58f);
            pedras.add(pedra);
        }

        if (pedras.isEmpty()) {
            if (onImpacto != null) {
                onImpacto.run();
            }
            if (onComplete != null) {
                onComplete.run();
            }
            return;
        }

        int[] pendentes = {pedras.size()};
        boolean[] impactoDisparado = {false};
        Runnable finalizarPedra = () -> {
            pendentes[0] -= 1;
            if (pendentes[0] > 0) {
                return;
            }

            if (!impactoDisparado[0] && onImpacto != null) {
                impactoDisparado[0] = true;
                onImpacto.run();
            }
            if (onComplete != null) {
                onComplete.run();
            }
        };

        for (ImageView pedra : pedras) {
            ObjectAnimator alpha = ObjectAnimator.ofFloat(pedra, View.ALPHA, 0f, 1f);
            ObjectAnimator scaleX = ObjectAnimator.ofFloat(pedra, View.SCALE_X, 0.58f, 1f);
            ObjectAnimator scaleY = ObjectAnimator.ofFloat(pedra, View.SCALE_Y, 0.58f, 1f);

            AnimatorSet aparecer = new AnimatorSet();
            aparecer.playTogether(alpha, scaleX, scaleY);
            aparecer.setDuration(500L);
            aparecer.setInterpolator(new AccelerateDecelerateInterpolator());
            aparecer.addListener(new AnimatorListenerAdapter() {
                @Override
                public void onAnimationEnd(Animator animation) {
                    animFragmentarView(pedra, () -> {
                        if (!impactoDisparado[0] && onImpacto != null) {
                            impactoDisparado[0] = true;
                            onImpacto.run();
                        }
                    }, finalizarPedra);
                }

                @Override
                public void onAnimationCancel(Animator animation) {
                    removerViewAnimacao(pedra);
                    finalizarPedra.run();
                }
            });
            aparecer.start();
        }
    }

    private void removerViewAnimacao(View viewAnimacao) {
        if (viewAnimacao == null) {
            return;
        }

        ViewGroup parent = (ViewGroup) viewAnimacao.getParent();
        if (parent != null) {
            parent.removeView(viewAnimacao);
        }
    }

    private void animarCamadaComImpacto(View viewAnimacao, long duracaoMs,
                                        Consumer<Float> atualizarProgresso,
                                        Runnable onMetade, Runnable onComplete) {
        boolean[] metadeDisparada = {false};
        ValueAnimator movimento = ValueAnimator.ofFloat(0f, 1f);
        movimento.setDuration(duracaoMs);
        movimento.setInterpolator(new LinearInterpolator());
        movimento.addUpdateListener(animator -> atualizarProgresso.accept((float) animator.getAnimatedValue()));
        movimento.addListener(new AnimatorListenerAdapter() {
            @Override
            public void onAnimationEnd(Animator animation) {
                removerViewAnimacao(viewAnimacao);
                if (onComplete != null) {
                    onComplete.run();
                }
            }
        });

        viewAnimacao.post(() -> {
            movimento.start();
            if (onMetade != null) {
                viewAnimacao.postDelayed(() -> {
                    if (!metadeDisparada[0]) {
                        metadeDisparada[0] = true;
                        onMetade.run();
                    }
                }, RelogioAnim.ms((duracaoMs / 2L) + 32L));
            }
        });
    }

    private void animFragmentarView(View viewFragmentar, Runnable onMetade, Runnable onComplete) {
        if (viewPrincipal == null || viewFragmentar == null) {
            if (onComplete != null) {
                onComplete.run();
            }
            return;
        }

        int largura = viewFragmentar.getWidth() > 0 ? viewFragmentar.getWidth() : viewFragmentar.getLayoutParams().width;
        int altura = viewFragmentar.getHeight() > 0 ? viewFragmentar.getHeight() : viewFragmentar.getLayoutParams().height;
        if (largura <= 0 || altura <= 0) {
            removerViewAnimacao(viewFragmentar);
            if (onComplete != null) {
                onComplete.run();
            }
            return;
        }

        Bitmap snapshot = Bitmap.createBitmap(largura, altura, Bitmap.Config.ARGB_8888);
        Canvas canvas = new Canvas(snapshot);
        viewFragmentar.draw(canvas);

        float xView = viewFragmentar.getX();
        float yView = viewFragmentar.getY();
        float rotacaoView = viewFragmentar.getRotation();

        viewFragmentar.animate().cancel();
        viewFragmentar.clearAnimation();
        removerViewAnimacao(viewFragmentar);

        List<Path> paths = criarFragmentosIrregulares(largura, altura);
        if (paths.isEmpty()) {
            if (!snapshot.isRecycled()) {
                snapshot.recycle();
            }
            if (onComplete != null) {
                onComplete.run();
            }
            return;
        }

        Random random = new Random();
        int[] pendentes = {paths.size()};
        boolean[] finalizou = {false};
        boolean[] impactoDisparado = {false};
        Runnable dispararImpacto = () -> {
            if (!impactoDisparado[0] && onMetade != null) {
                impactoDisparado[0] = true;
                onMetade.run();
            }
        };
        viewPrincipal.postDelayed(dispararImpacto, RelogioAnim.ms(100L));

        for (Path path : paths) {
            RectF bounds = new RectF();
            path.computeBounds(bounds, true);

            FragmentoCartaView fragmento = new FragmentoCartaView(viewPrincipal.getContext(), snapshot, path);
            fragmento.setClickable(false);
            ConstraintLayout.LayoutParams paramsFragmento = new ConstraintLayout.LayoutParams(largura, altura);
            paramsFragmento.leftToLeft = ConstraintLayout.LayoutParams.PARENT_ID;
            paramsFragmento.topToTop = ConstraintLayout.LayoutParams.PARENT_ID;
            paramsFragmento.leftMargin = Math.round(xView);
            paramsFragmento.topMargin = Math.round(yView);
            fragmento.setLayoutParams(paramsFragmento);
            fragmento.setTranslationX(0f);
            fragmento.setTranslationY(0f);
            fragmento.setPivotX(bounds.centerX());
            fragmento.setPivotY(bounds.centerY());
            fragmento.setRotation(rotacaoView);
            fragmento.setTranslationZ(viewFragmentar.getTranslationZ() + getDp(viewFragmentar, 24));
            viewPrincipal.addView(fragmento);
            fragmento.bringToFront();

            float dx = bounds.centerX() - (largura / 2f);
            float dy = bounds.centerY() - (altura / 2f);
            float distanciaX = (dx * 0.28f) + getDp(viewFragmentar, random.nextInt(9) - 4);
            float distanciaY = (dy * 0.28f) + getDp(viewFragmentar, random.nextInt(11) - 5);

            if (Math.abs(distanciaX) < getDp(viewFragmentar, 5)) {
                distanciaX += getDp(viewFragmentar, distanciaX < 0 ? -6 : 6);
            }
            if (Math.abs(distanciaY) < getDp(viewFragmentar, 5)) {
                distanciaY += getDp(viewFragmentar, distanciaY < 0 ? -6 : 6);
            }

            float rotacaoFinal = rotacaoView + ((random.nextBoolean() ? 1f : -1f) * (18f + random.nextInt(42)));
            ObjectAnimator moverX = ObjectAnimator.ofFloat(fragmento, View.TRANSLATION_X, 0f, distanciaX);
            ObjectAnimator moverY = ObjectAnimator.ofFloat(fragmento, View.TRANSLATION_Y, 0f, distanciaY);
            ObjectAnimator alpha = ObjectAnimator.ofFloat(fragmento, View.ALPHA, 1f, 0f);
            ObjectAnimator rotacao = ObjectAnimator.ofFloat(fragmento, View.ROTATION, rotacaoView, rotacaoFinal);

            AnimatorSet animatorSet = new AnimatorSet();
            animatorSet.playTogether(moverX, moverY, alpha, rotacao);
            animatorSet.setDuration(600L);
            animatorSet.setInterpolator(new DecelerateInterpolator());
            boolean[] fragmentoFinalizado = {false};
            animatorSet.addListener(new AnimatorListenerAdapter() {
                @Override
                public void onAnimationEnd(Animator animation) {
                    if (fragmentoFinalizado[0]) {
                        return;
                    }

                    fragmentoFinalizado[0] = true;
                    removerViewAnimacao(fragmento);
                    pendentes[0] -= 1;
                    if (pendentes[0] <= 0 && !finalizou[0]) {
                        finalizou[0] = true;
                        dispararImpacto.run();
                        if (!snapshot.isRecycled()) {
                            snapshot.recycle();
                        }
                        if (onComplete != null) {
                            onComplete.run();
                        }
                    }
                }

                @Override
                public void onAnimationCancel(Animator animation) {
                    onAnimationEnd(animation);
                }
            });
            animatorSet.start();
        }
    }

    public void animFragmentarCarta(CartaBase carta, Runnable onComplete) {
        if (viewPrincipal == null || carta == null || carta.view(CartaBase.VIEW_CARTA) == null) {
            if (onComplete != null) {
                onComplete.run();
            }
            return;
        }

        View viewCarta = carta.view(CartaBase.VIEW_CARTA);
        int largura = viewCarta.getWidth() > 0 ? viewCarta.getWidth() : viewCarta.getLayoutParams().width;
        int altura = viewCarta.getHeight() > 0 ? viewCarta.getHeight() : viewCarta.getLayoutParams().height;
        if (largura <= 0 || altura <= 0) {
            esconderCartaMorta(carta, viewCarta);
            if (onComplete != null) {
                onComplete.run();
            }
            return;
        }

        Bitmap snapshot = Bitmap.createBitmap(largura, altura, Bitmap.Config.ARGB_8888);
        Canvas canvas = new Canvas(snapshot);
        viewCarta.draw(canvas);

        float xCarta = getXFragmentacaoCarta(viewCarta);
        float yCarta = getYFragmentacaoCarta(viewCarta);
        float rotacaoCarta = viewCarta.getRotation();

        viewCarta.animate().cancel();
        viewCarta.clearAnimation();
        viewCarta.setAlpha(0f);

        List<Path> paths = criarFragmentosIrregulares(largura, altura);
        if (paths.isEmpty()) {
            esconderCartaMorta(carta, viewCarta);
            if (!snapshot.isRecycled()) {
                snapshot.recycle();
            }
            if (onComplete != null) {
                onComplete.run();
            }
            return;
        }

        Random random = new Random();
        int[] pendentes = {paths.size()};
        boolean[] finalizou = {false};

        for (Path path : paths) {
            RectF bounds = new RectF();
            path.computeBounds(bounds, true);

            FragmentoCartaView fragmento = new FragmentoCartaView(viewPrincipal.getContext(), snapshot, path);
            fragmento.setClickable(false);
            ConstraintLayout.LayoutParams paramsFragmento = new ConstraintLayout.LayoutParams(largura, altura);
            paramsFragmento.leftToLeft = ConstraintLayout.LayoutParams.PARENT_ID;
            paramsFragmento.topToTop = ConstraintLayout.LayoutParams.PARENT_ID;
            paramsFragmento.leftMargin = Math.round(xCarta);
            paramsFragmento.topMargin = Math.round(yCarta);
            fragmento.setLayoutParams(paramsFragmento);
            fragmento.setTranslationX(0f);
            fragmento.setTranslationY(0f);
            fragmento.setPivotX(bounds.centerX());
            fragmento.setPivotY(bounds.centerY());
            fragmento.setRotation(rotacaoCarta);
            fragmento.setTranslationZ(viewCarta.getTranslationZ() + getDp(viewCarta, 24));
            viewPrincipal.addView(fragmento);
            fragmento.bringToFront();

            float dx = bounds.centerX() - (largura / 2f);
            float dy = bounds.centerY() - (altura / 2f);
            float distanciaX = (dx * 0.28f) + getDp(viewCarta, random.nextInt(9) - 4);
            float distanciaY = (dy * 0.28f) + getDp(viewCarta, random.nextInt(11) - 5);

            if (Math.abs(distanciaX) < getDp(viewCarta, 5)) {
                distanciaX += getDp(viewCarta, distanciaX < 0 ? -6 : 6);
            }
            if (Math.abs(distanciaY) < getDp(viewCarta, 5)) {
                distanciaY += getDp(viewCarta, distanciaY < 0 ? -6 : 6);
            }

            float rotacaoFinal = rotacaoCarta + ((random.nextBoolean() ? 1f : -1f) * (18f + random.nextInt(42)));
            ObjectAnimator moverX = ObjectAnimator.ofFloat(fragmento, View.TRANSLATION_X, 0f, distanciaX);
            ObjectAnimator moverY = ObjectAnimator.ofFloat(fragmento, View.TRANSLATION_Y, 0f, distanciaY);
            ObjectAnimator alpha = ObjectAnimator.ofFloat(fragmento, View.ALPHA, 1f, 0f);
            ObjectAnimator rotacao = ObjectAnimator.ofFloat(fragmento, View.ROTATION, rotacaoCarta, rotacaoFinal);

            AnimatorSet animatorSet = new AnimatorSet();
            animatorSet.playTogether(moverX, moverY, alpha, rotacao);
            animatorSet.setDuration(600L);
            animatorSet.setInterpolator(new DecelerateInterpolator());
            boolean[] fragmentoFinalizado = {false};
            animatorSet.addListener(new AnimatorListenerAdapter() {
                @Override
                public void onAnimationEnd(Animator animation) {
                    if (fragmentoFinalizado[0]) {
                        return;
                    }

                    fragmentoFinalizado[0] = true;
                    removerViewAnimacao(fragmento);
                    pendentes[0] -= 1;
                    if (pendentes[0] <= 0 && !finalizou[0]) {
                        finalizou[0] = true;
                        esconderCartaMorta(carta, viewCarta);
                        if (!snapshot.isRecycled()) {
                            snapshot.recycle();
                        }
                        if (onComplete != null) {
                            onComplete.run();
                        }
                    }
                }

                @Override
                public void onAnimationCancel(Animator animation) {
                    onAnimationEnd(animation);
                }
            });
            animatorSet.start();
        }
    }

    private void esconderCartaMorta(CartaBase carta, View viewCarta) {
        viewCarta.setAlpha(1f);
        if (carta != null && carta.cemiterio && carta.vida <= 0) {
            viewCarta.setVisibility(View.GONE);
        }
    }

    private float getXFragmentacaoCarta(View viewCarta) {
        if (viewCarta == null) {
            return 0f;
        }

        float xLocal = viewCarta.getX();
        if (viewCarta.getParent() == viewPrincipal) {
            return xLocal;
        }

        float xTela = getPosicaoTelaRelativaPrincipal(viewCarta, true);
        return xTela > 0f || xLocal <= 0f ? xTela : xLocal;
    }

    private float getYFragmentacaoCarta(View viewCarta) {
        if (viewCarta == null) {
            return 0f;
        }

        float yLocal = viewCarta.getY();
        if (viewCarta.getParent() == viewPrincipal) {
            return yLocal;
        }

        float yTela = getPosicaoTelaRelativaPrincipal(viewCarta, false);
        return yTela > 0f || yLocal <= 0f ? yTela : yLocal;
    }

    private float getPosicaoTelaRelativaPrincipal(View view, boolean eixoX) {
        if (viewPrincipal == null || view == null) {
            return 0f;
        }

        int[] posicaoPrincipal = new int[2];
        int[] posicaoView = new int[2];
        viewPrincipal.getLocationOnScreen(posicaoPrincipal);
        view.getLocationOnScreen(posicaoView);

        return eixoX
                ? posicaoView[0] - posicaoPrincipal[0]
                : posicaoView[1] - posicaoPrincipal[1];
    }

    private List<Path> criarFragmentosIrregulares(int largura, int altura) {
        List<Path> paths = new ArrayList<>();
        if (largura <= 0 || altura <= 0) {
            return paths;
        }

        Random random = new Random((long) largura * 31L + altura);
        PointF[][] pontos = new PointF[4][4];
        for (int linha = 0; linha < 4; linha++) {
            for (int coluna = 0; coluna < 4; coluna++) {
                float x = (largura * coluna) / 3f;
                float y = (altura * linha) / 3f;

                if (coluna > 0 && coluna < 3) {
                    x += (random.nextFloat() - 0.5f) * largura * 0.16f;
                }
                if (linha > 0 && linha < 3) {
                    y += (random.nextFloat() - 0.5f) * altura * 0.14f;
                }

                pontos[linha][coluna] = new PointF(
                        Math.max(0f, Math.min(largura, x)),
                        Math.max(0f, Math.min(altura, y))
                );
            }
        }

        for (int linha = 0; linha < 3; linha++) {
            for (int coluna = 0; coluna < 3; coluna++) {
                PointF p1 = pontos[linha][coluna];
                PointF p2 = pontos[linha][coluna + 1];
                PointF p3 = pontos[linha + 1][coluna + 1];
                PointF p4 = pontos[linha + 1][coluna];

                Path path = new Path();
                path.moveTo(p1.x, p1.y);
                path.lineTo(p2.x, p2.y);
                path.lineTo(p3.x, p3.y);
                path.lineTo(p4.x, p4.y);
                path.close();
                paths.add(path);
            }
        }

        return paths;
    }

    private static class BuffMaoVeigarA {
        final View view;
        final ValueAnimator animator;

        BuffMaoVeigarA(View view, ValueAnimator animator) {
            this.view = view;
            this.animator = animator;
        }
    }

    /** Aura da veigar_a nas cartas da mão: desenhada em Canvas (ver AuraVeigarView). */
    private static class BuffMaoVeigarAView extends AuraVeigarView {
        BuffMaoVeigarAView(Context context, int larguraCarta, int alturaCarta, int margem, int tamanhoBuff) {
            super(context, larguraCarta, alturaCarta, margem);
        }
    }

    private static class FragmentoCartaView extends View {
        private final Bitmap bitmap;
        private final Path path;
        private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);

        FragmentoCartaView(Context context, Bitmap bitmap, Path path) {
            super(context);
            this.bitmap = bitmap;
            this.path = path;
            setLayerType(View.LAYER_TYPE_SOFTWARE, null);
        }

        @Override
        protected void onDraw(Canvas canvas) {
            super.onDraw(canvas);
            if (bitmap == null || bitmap.isRecycled() || path == null) {
                return;
            }

            int save = canvas.save();
            canvas.clipPath(path);
            canvas.drawBitmap(bitmap, 0f, 0f, paint);
            canvas.restoreToCount(save);
        }
    }

    public void animCaveirasBaunicaA(Runnable onComplete) {
        animCaveirasBaunicaA(null, onComplete);
    }

    public void animCaveirasBaunicaA(Runnable onMetade, Runnable onComplete) {
        animCaveirasBaunicaA(null, onMetade, onComplete);
    }

    public void animCaveirasBaunicaA(List<CartaBase> alvos, Runnable onMetade, Runnable onComplete) {
        if (variacaoDano("baunica_a", Float.NaN, Float.NaN, alvos, 0, onMetade, null, onComplete)) return;
        if (viewPrincipal == null) {
            if (onMetade != null) {
                onMetade.run();
            }
            if (onComplete != null) {
                onComplete.run();
            }
            return;
        }

        ConstraintLayout.LayoutParams paramsLinhaFrente = TamanhoUI.getParamsBaralho(1, false, true);
        int tamanhoCaveira = (int) Math.max(1, paramsLinhaFrente.height / 1.5);
        int espacamento = (int) (tamanhoCaveira * 1.2f);
        int duracaoMs = 1200;

        RectF area = areaVisualCartas(alvos);
        CaveirasBaunicaView caveirasView = new CaveirasBaunicaView(
                viewPrincipal.getContext(),
                tamanhoCaveira,
                espacamento,
                new float[]{
                        area == null ? paramsLinhaFrente.leftMargin + (paramsLinhaFrente.width / 2f) : area.centerX()
                },
                new float[]{
                        area == null ? paramsLinhaFrente.topMargin + (paramsLinhaFrente.height / 2f) : area.centerY()
                }
        );
        caveirasView.setClickable(false);
        caveirasView.setLayoutParams(new ConstraintLayout.LayoutParams(
                ConstraintLayout.LayoutParams.MATCH_PARENT,
                ConstraintLayout.LayoutParams.MATCH_PARENT
        ));
        viewPrincipal.addView(caveirasView);
        caveirasView.bringToFront();

        animarCamadaComImpacto(caveirasView, duracaoMs, caveirasView::setProgresso, onMetade, onComplete);
    }

    public void animFloresBeliaB(List<CartaBase> cartasAlvo,
                                 BiConsumer<CartaBase, Runnable> onImpacto,
                                 Runnable onComplete) {
        if (viewPrincipal == null || cartasAlvo == null || cartasAlvo.isEmpty()) {
            if (onComplete != null) {
                onComplete.run();
            }
            return;
        }

        List<CartaBase> cartasValidas = new ArrayList<>();
        List<View> viewsAlvo = new ArrayList<>();
        for (CartaBase cartaAlvo : cartasAlvo) {
            if (cartaAlvo != null && cartaAlvo.view(CartaBase.VIEW_CARTA) != null) {
                cartasValidas.add(cartaAlvo);
                viewsAlvo.add(cartaAlvo.view(CartaBase.VIEW_CARTA));
            }
        }

        if (viewsAlvo.isEmpty()) {
            if (onComplete != null) {
                onComplete.run();
            }
            return;
        }

        int quantidadeFlores = 5;
        ConstraintLayout.LayoutParams paramsFileiraFrente = TamanhoUI.getParamsBaralho(1, false, true);
        int larguraReferencia = paramsFileiraFrente.width;
        int alturaReferencia = paramsFileiraFrente.height;
        if (larguraReferencia <= 0 || alturaReferencia <= 0) {
            if (onComplete != null) {
                onComplete.run();
            }
            return;
        }

        int tamanhoFlor = Math.max(16, larguraReferencia);
        float centroX = paramsFileiraFrente.leftMargin + (larguraReferencia / 2f);
        float centroY = paramsFileiraFrente.topMargin + (alturaReferencia * 0.42f);
        RectF area = areaVisualCartas(cartasValidas);
        if (area != null) {
            centroX = area.centerX();
            centroY = area.centerY();
        }

        FloresBeliaBView floresView = new FloresBeliaBView(
                viewPrincipal.getContext(),
                tamanhoFlor,
                Math.round(tamanhoFlor * 2f),
                quantidadeFlores,
                centroX,
                centroY
        );
        floresView.setClickable(false);
        floresView.setLayoutParams(new ConstraintLayout.LayoutParams(
                ConstraintLayout.LayoutParams.MATCH_PARENT,
                ConstraintLayout.LayoutParams.MATCH_PARENT
        ));
        viewPrincipal.addView(floresView);
        floresView.bringToFront();

        int duracaoMs = 1200;
        Runnable aplicarImpacto = () -> {
            if (onImpacto != null) {
                for (CartaBase cartaImpacto : cartasValidas) {
                    onImpacto.accept(cartaImpacto, null);
                }
            }
        };
        animarCamadaComImpacto(floresView, duracaoMs, floresView::setProgresso, aplicarImpacto, onComplete);
    }

    public void animClava(boolean fileiraDeCima, Runnable onMetade, Runnable onComplete) {
        animClava(fileiraDeCima, null, onMetade, onComplete);
    }

    public void animClava(boolean fileiraDeCima, List<CartaBase> alvos, Runnable onMetade, Runnable onComplete) {
        if (variacaoDano("carta_clava", Float.NaN, Float.NaN, alvos, 0, onMetade, null, onComplete)) return;
        if (viewPrincipal == null) {
            if (onMetade != null) {
                onMetade.run();
            }
            if (onComplete != null) {
                onComplete.run();
            }
            return;
        }

        ConstraintLayout.LayoutParams paramsFileira = TamanhoUI.getParamsBaralho(fileiraDeCima ? 4 : 1, false, true);
        int tamanhoClava = Math.max(1, (int) (paramsFileira.height * 1.25f));
        int duracaoMs = 680;

        RectF area = areaVisualCartas(alvos);
        ClavaView clavaView = new ClavaView(
                viewPrincipal.getContext(),
                tamanhoClava,
                area == null ? paramsFileira.leftMargin + (paramsFileira.width / 2f) : area.centerX(),
                area == null ? paramsFileira.topMargin + (paramsFileira.height / 2f) : area.centerY()
        );
        clavaView.setClickable(false);
        clavaView.setLayoutParams(new ConstraintLayout.LayoutParams(
                ConstraintLayout.LayoutParams.MATCH_PARENT,
                ConstraintLayout.LayoutParams.MATCH_PARENT
        ));
        viewPrincipal.addView(clavaView);
        clavaView.bringToFront();

        // O dano entra no quadro em que a cabeça da clava bate no alvo (metade da animação).
        boolean[] impacto = {false};
        ValueAnimator golpe = ValueAnimator.ofFloat(0f, 1f);
        golpe.setDuration(RelogioAnim.ms(duracaoMs));
        golpe.setInterpolator(new LinearInterpolator());
        golpe.addUpdateListener(a -> {
            float p = (float) a.getAnimatedValue();
            clavaView.setProgresso(p);
            if (!impacto[0] && p >= 0.5f) {
                impacto[0] = true;
                if (onMetade != null) onMetade.run();
            }
        });
        golpe.addListener(new AnimatorListenerAdapter() {
            @Override
            public void onAnimationEnd(Animator animation) {
                if (!impacto[0]) {
                    impacto[0] = true;
                    if (onMetade != null) onMetade.run();
                }
                removerViewAnimacao(clavaView);
                if (onComplete != null) onComplete.run();
            }
        });
        clavaView.post(golpe::start);
    }

    private static class TerakCorteView extends View {
        private final Bitmap terakBitmap;
        private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG);
        private final RectF destino = new RectF();
        private final int tamanhoTerak;
        private final float centroX;
        private final float centroY;
        private float progresso = 0f;

        TerakCorteView(Context context, int tamanhoTerak, float centroX, float centroY) {
            super(context);
            this.tamanhoTerak = tamanhoTerak;
            this.centroX = centroX;
            this.centroY = centroY;
            this.terakBitmap = BitmapFactory.decodeResource(context.getResources(), R.drawable.terak_anim);
            setWillNotDraw(false);
            setLayerType(View.LAYER_TYPE_HARDWARE, null);
        }

        void setProgresso(float progresso) {
            this.progresso = progresso;
            invalidate();
        }

        @Override
        protected void onDraw(Canvas canvas) {
            super.onDraw(canvas);
            if (terakBitmap == null) {
                return;
            }

            float larguraTela = getWidth() > 0 ? getWidth() : TamanhoUI.displayMetrics.widthPixels;
            float proporcao = terakBitmap.getHeight() > 0
                    ? terakBitmap.getWidth() / (float) terakBitmap.getHeight()
                    : 1f;
            float altura = tamanhoTerak;
            float largura = Math.max(1f, altura * proporcao);
            float alcance = Math.max(
                    centroX + largura,
                    larguraTela - centroX + largura
            );
            float inicioX = centroX - alcance;
            float fimX = centroX + alcance;
            float amplitudeCurva = tamanhoTerak * 1.15f;
            float distanciaDoCentro = progresso - 0.5f;
            float x = inicioX + ((fimX - inicioX) * progresso);
            float y = centroY + (amplitudeCurva * 4f * distanciaDoCentro * distanciaDoCentro);
            float inclinacaoY = amplitudeCurva * 8f * distanciaDoCentro;
            float inclinacaoX = fimX - inicioX;
            float rotacao = (float) Math.toDegrees(Math.atan2(inclinacaoY, inclinacaoX));

            destino.set(
                    x - (largura / 2f),
                    y - (altura / 2f),
                    x + (largura / 2f),
                    y + (altura / 2f)
            );
            canvas.save();
            canvas.rotate(rotacao, destino.centerX(), destino.centerY());
            canvas.drawBitmap(terakBitmap, null, destino, paint);
            canvas.restore();
        }
    }

    /**
     * Clava: a mão fantasma ergue a clava em cima do alvo, desce com força e acerta só ele (o
     * impacto cai na metade da animação, junto com o dano), solta um anel de choque e some.
     */
    private static class ClavaView extends View {
        private final Bitmap clavaBitmap;
        private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG);
        private final Paint anel = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final RectF destino = new RectF();
        private final int tamanhoClava;
        private final float centroX;
        private final float centroY;
        private float progresso = 0f;

        // Pontos do desenho (fração do bitmap): centro da cabeça de espinhos e o punho.
        private static final float CABECA_X = 0.53f, CABECA_Y = 0.25f;
        private static final float PUNHO_X = 0.55f, PUNHO_Y = 0.72f;

        ClavaView(Context context, int tamanhoClava, float centroX, float centroY) {
            super(context);
            this.tamanhoClava = tamanhoClava;
            this.centroX = centroX;
            this.centroY = centroY;
            this.clavaBitmap = BitmapFactory.decodeResource(context.getResources(), R.drawable.anim_clava);
            anel.setStyle(Paint.Style.STROKE);
            anel.setColor(Color.WHITE);
            setWillNotDraw(false);
            setLayerType(View.LAYER_TYPE_HARDWARE, null);
        }

        void setProgresso(float progresso) {
            this.progresso = progresso;
            invalidate();
        }

        private static float suave(float t) {
            t = Math.max(0f, Math.min(1f, t));
            return t * t * (3f - 2f * t);
        }

        @Override
        protected void onDraw(Canvas canvas) {
            super.onDraw(canvas);
            if (clavaBitmap == null) {
                return;
            }
            float p = progresso;
            float proporcao = clavaBitmap.getHeight() > 0
                    ? clavaBitmap.getWidth() / (float) clavaBitmap.getHeight()
                    : 1f;
            float altura = tamanhoClava;
            float largura = Math.max(1f, altura * proporcao);

            // Altura acima do alvo, giro (graus, em volta do punho), opacidade e escala por fase.
            float acima;
            float giro;
            float alpha;
            float escala = 1f;
            if (p < 0.36f) {
                // Surge em cima do alvo e ergue a clava para trás.
                float t = suave(p / 0.36f);
                acima = altura * (0.5f + 0.45f * t);
                giro = 10f + 45f * t;
                alpha = Math.min(1f, p / 0.14f);
            } else if (p < 0.5f) {
                // Pancada: desce acelerando até a cabeça bater no centro do alvo.
                float t = (p - 0.36f) / 0.14f;
                float a = t * t;
                acima = altura * 0.95f * (1f - a);
                giro = 55f - 67f * a;
                alpha = 1f;
            } else if (p < 0.62f) {
                // Impacto: quica de leve e achata.
                float t = (p - 0.5f) / 0.12f;
                acima = -altura * 0.04f * (float) Math.sin(t * Math.PI);
                giro = -12f + 6f * t;
                alpha = 1f;
                escala = 1f + 0.08f * (float) Math.sin(t * Math.PI);
            } else {
                // Sobe um pouco e some.
                float t = suave((p - 0.62f) / 0.3f);
                acima = altura * 0.18f * t;
                giro = -6f + 10f * t;
                alpha = 1f - t;
            }

            float w = largura * escala;
            float h = altura * escala;
            // Posiciona o retângulo para a cabeça cair no centro do alvo (sem giro).
            float left = centroX - w * CABECA_X;
            float top = centroY - h * CABECA_Y - acima;
            destino.set(left, top, left + w, top + h);
            float punhoX = left + w * PUNHO_X;
            float punhoY = top + h * PUNHO_Y;

            paint.setAlpha(Math.round(255 * Math.max(0f, Math.min(1f, alpha))));
            canvas.save();
            canvas.rotate(giro, punhoX, punhoY);
            canvas.drawBitmap(clavaBitmap, null, destino, paint);
            canvas.restore();

            // Anel de choque no ponto do golpe.
            if (p >= 0.5f && p < 0.85f) {
                float t = (p - 0.5f) / 0.35f;
                float raio = altura * (0.18f + 0.55f * t);
                anel.setStrokeWidth(Math.max(2f, altura * 0.06f * (1f - t)));
                anel.setAlpha(Math.round(220 * (1f - t)));
                canvas.drawCircle(centroX, centroY, raio, anel);
            }
        }
    }

    private static class CaveirasBaunicaView extends View {
        private final Bitmap caveiraBitmap;
        private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG);
        private final RectF destino = new RectF();
        private final int tamanhoCaveira;
        private final int espacamento;
        private final float[] centrosX;
        private final float[] centrosY;
        private float progresso = 0f;

        CaveirasBaunicaView(Context context, int tamanhoCaveira, int espacamento, float[] centrosX, float[] centrosY) {
            super(context);
            this.tamanhoCaveira = tamanhoCaveira;
            this.espacamento = espacamento;
            this.centrosX = centrosX;
            this.centrosY = centrosY;
            this.caveiraBitmap = BitmapFactory.decodeResource(context.getResources(), R.drawable.caveira1);
            setWillNotDraw(false);
            setLayerType(View.LAYER_TYPE_HARDWARE, null);
        }

        void setProgresso(float progresso) {
            this.progresso = progresso;
            invalidate();
        }

        @Override
        protected void onDraw(Canvas canvas) {
            super.onDraw(canvas);
            if (caveiraBitmap == null) {
                return;
            }

            for (int i = 0; i < centrosX.length; i++) {
                desenharLinha(canvas, centrosX[i], centrosY[i]);
            }
        }

        private void desenharLinha(Canvas canvas, float centroX, float centroY) {
            float meioBaseX = centroX - (tamanhoCaveira / 2f);
            float meioY = centroY - (tamanhoCaveira / 2f);
            float larguraTela = getWidth() > 0 ? getWidth() : TamanhoUI.displayMetrics.widthPixels;
            float alcance = Math.max(
                    meioBaseX + tamanhoCaveira + espacamento,
                    larguraTela - meioBaseX + tamanhoCaveira + espacamento
            );
            float inicioBaseX = meioBaseX - alcance;
            float fimBaseX = meioBaseX + alcance;
            float amplitudeCurva = tamanhoCaveira * 1.15f;
            float baseX = inicioBaseX + ((fimBaseX - inicioBaseX) * progresso);
            float distanciaDoCentro = progresso - 0.5f;
            float y = meioY + (amplitudeCurva * 4f * distanciaDoCentro * distanciaDoCentro);
            float inclinacaoY = amplitudeCurva * 8f * distanciaDoCentro;
            float inclinacaoX = fimBaseX - inicioBaseX;
            float rotacao = (float) Math.toDegrees(Math.atan2(inclinacaoY, inclinacaoX));

            for (int i = 0; i < 3; i++) {
                float x = baseX + ((i - 1) * espacamento);
                destino.set(x, y, x + tamanhoCaveira, y + tamanhoCaveira);
                canvas.save();
                canvas.rotate(rotacao, destino.centerX(), destino.centerY());
                canvas.drawBitmap(caveiraBitmap, null, destino, paint);
                canvas.restore();
            }
        }
    }

    private static class FloresBeliaBView extends View {
        private final Bitmap florBitmap;
        private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG);
        private final RectF destino = new RectF();
        private final int tamanhoFlor;
        private final int espacamento;
        private final int quantidadeFlores;
        private final float centroX;
        private final float centroY;
        private float progresso = 0f;

        FloresBeliaBView(Context context, int tamanhoFlor, int espacamento,
                         int quantidadeFlores, float centroX, float centroY) {
            super(context);
            this.tamanhoFlor = tamanhoFlor;
            this.espacamento = espacamento;
            this.quantidadeFlores = Math.max(1, quantidadeFlores);
            this.centroX = centroX;
            this.centroY = centroY;
            this.florBitmap = BitmapFactory.decodeResource(context.getResources(), R.drawable.flor);
            setWillNotDraw(false);
            setLayerType(View.LAYER_TYPE_HARDWARE, null);
        }

        void setProgresso(float progresso) {
            this.progresso = progresso;
            invalidate();
        }

        @Override
        protected void onDraw(Canvas canvas) {
            super.onDraw(canvas);
            if (florBitmap == null) {
                return;
            }

            desenharArco(canvas);
        }

        private void desenharArco(Canvas canvas) {
            float meioBaseX = centroX - (tamanhoFlor / 2f);
            float meioY = centroY - (tamanhoFlor / 2f);
            float larguraTela = getWidth() > 0 ? getWidth() : TamanhoUI.displayMetrics.widthPixels;
            float indiceCentral = (quantidadeFlores - 1) / 2f;
            float margemGrupo = tamanhoFlor + (indiceCentral * espacamento);
            float alcance = Math.max(
                    meioBaseX + margemGrupo,
                    larguraTela - meioBaseX + margemGrupo
            );
            float inicioBaseX = meioBaseX - alcance;
            float fimBaseX = meioBaseX + alcance;
            float amplitudeCurva = tamanhoFlor * 1.15f;
            float inclinacaoX = fimBaseX - inicioBaseX;
            float passoProgresso = inclinacaoX > 0f ? espacamento / inclinacaoX : 0f;

            for (int i = 0; i < quantidadeFlores; i++) {
                float progressoFlor = progresso + ((i - indiceCentral) * passoProgresso);
                float progressoCurva = limitarProgresso(progressoFlor);
                float distanciaDoCentro = progressoCurva - 0.5f;
                float x = inicioBaseX + ((fimBaseX - inicioBaseX) * progressoFlor);
                float y = meioY - (amplitudeCurva * 4f * distanciaDoCentro * distanciaDoCentro);
                float inclinacaoY = -amplitudeCurva * 8f * distanciaDoCentro;
                float rotacaoCaminho = (float) Math.toDegrees(Math.atan2(inclinacaoY, inclinacaoX));
                float rotacaoGiro = ((progressoFlor * 1440f) + (i * 57f)) % 360f;
                destino.set(x, y, x + tamanhoFlor, y + tamanhoFlor);
                canvas.save();
                canvas.rotate(rotacaoCaminho + rotacaoGiro, destino.centerX(), destino.centerY());
                canvas.drawBitmap(florBitmap, null, destino, paint);
                canvas.restore();
            }
        }

        private float limitarProgresso(float valor) {
            return Math.max(0f, Math.min(1f, valor));
        }
    }

    /**
     * Bola de fogo voando de (origemX, origemY) — coordenadas do viewPrincipal —
     * até o centro da carta alvo, com partículas e explosão. onImpacto roda uma
     * única vez no momento do impacto (ou imediatamente se não houver como animar).
     */
    public void animBolaDeFogo(float origemX, float origemY, CartaBase alvo, Runnable onImpacto) {
        if (variacaoDano("carta_bola_fogo", origemX, origemY, java.util.Collections.singletonList(alvo), 0,
                onImpacto, null, null)) return;
        View viewAlvo = alvo != null ? alvo.view(CartaBase.VIEW_CARTA) : null;
        if (viewPrincipal == null || viewAlvo == null || viewAlvo.getWidth() <= 0
                || !viewAlvo.isAttachedToWindow()) {
            if (onImpacto != null) {
                onImpacto.run();
            }
            return;
        }

        int[] locPrincipal = new int[2];
        int[] locAlvo = new int[2];
        viewPrincipal.getLocationOnScreen(locPrincipal);
        viewAlvo.getLocationOnScreen(locAlvo);
        float alvoX = locAlvo[0] - locPrincipal[0] + viewAlvo.getWidth() * viewAlvo.getScaleX() / 2f;
        float alvoY = locAlvo[1] - locPrincipal[1] + viewAlvo.getHeight() * viewAlvo.getScaleY() / 2f;

        if (!Float.isFinite(origemX) || !Float.isFinite(origemY)) {
            origemX = viewPrincipal.getWidth() / 2f;
            origemY = viewPrincipal.getHeight() * 0.85f;
        }

        BolaDeFogoAnim bolaDeFogo = new BolaDeFogoAnim(
                viewPrincipal.getContext(),
                origemX, origemY, alvoX, alvoY,
                viewAlvo.getWidth(),
                viewAlvo,
                viewPrincipal,
                onImpacto,
                null
        );
        ConstraintLayout.LayoutParams params = new ConstraintLayout.LayoutParams(
                ConstraintLayout.LayoutParams.MATCH_PARENT, ConstraintLayout.LayoutParams.MATCH_PARENT);
        bolaDeFogo.setLayoutParams(params);
        bolaDeFogo.setTranslationZ(TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, 60,
                viewPrincipal.getResources().getDisplayMetrics()));
        viewPrincipal.addView(bolaDeFogo);
    }

    /** Foice Sombria (kit) e Garra de Lufor (lufor_a): golpe desenhado sobre a carta alvo. */
    public void animGolpeNoAlvo(CartaEfeitoAnim.Tipo tipo, CartaBase alvo, Runnable onImpacto, Runnable onFim) {
        if (tipo == CartaEfeitoAnim.Tipo.GARRA && variacaoDano("lufor_a", Float.NaN, Float.NaN,
                java.util.Collections.singletonList(alvo), 0, onImpacto, null, onFim)) return;
        View viewAlvo = alvo != null ? alvo.view(CartaBase.VIEW_CARTA) : null;
        if (viewPrincipal == null || viewAlvo == null || viewAlvo.getWidth() <= 0
                || !viewAlvo.isAttachedToWindow()) {
            if (onImpacto != null) onImpacto.run();
            if (onFim != null) onFim.run();
            return;
        }
        int[] locPrincipal = new int[2];
        int[] locAlvo = new int[2];
        viewPrincipal.getLocationOnScreen(locPrincipal);
        viewAlvo.getLocationOnScreen(locAlvo);
        float alvoX = locAlvo[0] - locPrincipal[0] + viewAlvo.getWidth() * viewAlvo.getScaleX() / 2f;
        float alvoY = locAlvo[1] - locPrincipal[1] + viewAlvo.getHeight() * viewAlvo.getScaleY() / 2f;
        adicionarEfeitoCarta(new CartaEfeitoAnim(viewPrincipal.getContext(), tipo, alvoX, alvoY,
                viewAlvo.getWidth() * viewAlvo.getScaleX(), alvoX, alvoY, viewAlvo, viewPrincipal,
                onImpacto, onFim));
    }

    // ===================== Colmeia (belia_a) e Flor Vital (belia_b) =====================

    private ColmeiaView colmeia;
    private FlorVitalView florVital;

    /** Centro da view (com escala) em coordenadas da viewPrincipal, ou null se não estiver na tela. */
    /**
     * Modo dev: se a carta tem uma variação nova escolhida ({@link VariacoesDano}), toca a
     * {@link VariacaoDanoView} no lugar da animação atual e devolve true.
     */
    private boolean variacaoDano(String carta, float origemX, float origemY, List<CartaBase> alvos, long atrasoMs,
                                 Runnable onImpacto, Runnable onSecundario, Runnable onFim) {
        int variante = VariacoesDano.de(carta);
        if (variante <= 0 || viewPrincipal == null || viewPrincipal.getWidth() <= 0) return false;
        List<float[]> pos = new ArrayList<>();
        if (alvos != null) {
            for (CartaBase c : alvos) {
                float[] p = centroNaPrincipal(c != null ? c.view(CartaBase.VIEW_CARTA) : null);
                if (p != null) pos.add(p);
            }
        }
        adicionarOverlay(new VariacaoDanoView(viewPrincipal.getContext(), carta, variante, origemX, origemY, pos,
                atrasoMs, onImpacto, onSecundario, onFim));
        return true;
    }

    private float[] centroNaPrincipal(View v) {
        if (viewPrincipal == null || v == null || v.getWidth() <= 0 || !v.isAttachedToWindow()) {
            return null;
        }
        int[] locPrincipal = new int[2];
        int[] loc = new int[2];
        viewPrincipal.getLocationOnScreen(locPrincipal);
        v.getLocationOnScreen(loc);
        return new float[]{loc[0] - locPrincipal[0] + v.getWidth() * v.getScaleX() / 2f,
                loc[1] - locPrincipal[1] + v.getHeight() * v.getScaleY() / 2f,
                v.getWidth() * v.getScaleX(), v.getHeight() * v.getScaleY()};
    }

    private void adicionarOverlay(View overlay) {
        ConstraintLayout.LayoutParams params = new ConstraintLayout.LayoutParams(
                ConstraintLayout.LayoutParams.MATCH_PARENT, ConstraintLayout.LayoutParams.MATCH_PARENT);
        overlay.setLayoutParams(params);
        overlay.setTranslationZ(TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, 60,
                viewPrincipal.getResources().getDisplayMetrics()));
        viewPrincipal.addView(overlay);
    }

    /** Mel escorre do topo da tela com brilho âmbar; fica até o fim do turno. */
    public void ativarColmeia(CartaBase heroi, Runnable onPronto) {
        if (viewPrincipal == null || viewPrincipal.getWidth() <= 0) {
            if (onPronto != null) onPronto.run();
            return;
        }
        if (colmeiaAtiva()) {
            if (onPronto != null) onPronto.run();
            return;
        }
        colmeia = new ColmeiaView(viewPrincipal.getContext(), onPronto);
        adicionarOverlay(colmeia);
    }

    /**
     * Magias da coleção (magia1..3, ver {@link MagiaCartaView}). Sai da vida do herói; {@code alvos} são as
     * cartas atingidas (no Vórtice, só o alvo). Sem tela, roda os eventos na hora.
     */
    public void animMagiaCarta(int modo, CartaBase heroi, List<CartaBase> alvos, MagiaCartaView.Eventos eventos) {
        if (modo == MagiaCartaView.VORTICE && eventos != null && variacaoDano("carta_magia3", Float.NaN, Float.NaN, alvos, 0,
                () -> eventos.aoGolpe(0), null, eventos::aoFim)) return;
        List<float[]> pos = new ArrayList<>();
        if (viewPrincipal != null && viewPrincipal.getWidth() > 0 && alvos != null) {
            for (CartaBase c : alvos) {
                float[] p = centroNaPrincipal(c != null ? c.view(CartaBase.VIEW_CARTA) : null);
                if (p != null) pos.add(p);
            }
        }
        if (pos.isEmpty() || pos.size() < (alvos != null ? alvos.size() : 0) && modo != MagiaCartaView.VORTICE) {
            if (eventos != null) {
                eventos.aoGolpe(0);
                eventos.aoGolpe(1);
                eventos.aoRetorno();
                eventos.aoFim();
            }
            return;
        }
        float[] orbe = centroNaPrincipal(heroi != null ? heroi.view(CartaBase.VIEW_CARTA) : null);
        float ox = orbe != null ? orbe[0] : viewPrincipal.getWidth() / 2f;
        float oy = orbe != null ? orbe[1] : viewPrincipal.getHeight() * 0.8f;
        float[] arr = new float[pos.size() * 4];
        for (int i = 0; i < pos.size(); i++) {
            System.arraycopy(pos.get(i), 0, arr, i * 4, 4);
        }
        adicionarOverlay(new MagiaCartaView(viewPrincipal.getContext(), modo, ox, oy, arr, eventos));
    }

    public boolean colmeiaAtiva() {
        return colmeia != null && colmeia.getParent() != null;
    }

    /** Uma abelha sai do mel no topo e pica a carta; sem mel na tela, o impacto é imediato. */
    public void enviarAbelha(CartaBase alvo, long atrasoMs, Runnable onImpacto) {
        if (variacaoDano("belia_a", Float.NaN, Float.NaN, java.util.Collections.singletonList(alvo), atrasoMs,
                onImpacto, null, null)) return;
        float[] c = centroNaPrincipal(alvo != null ? alvo.view(CartaBase.VIEW_CARTA) : null);
        if (!colmeiaAtiva() || c == null) {
            if (onImpacto != null) onImpacto.run();
            return;
        }
        colmeia.enviarAbelha(c[0], c[1], atrasoMs, onImpacto);
    }

    public void desativarColmeia() {
        if (colmeia != null) {
            colmeia.desativar(null);
        }
        colmeia = null;
    }

    /**
     * A flor desabrocha sobre a vida do herói ({@code onCura} no auge) e fica presa à orbe mostrando
     * as curas que ainda faltam.
     */
    public void animFlorVital(CartaBase heroi, boolean grande, int restantes, Runnable onCura) {
        float[] orbe = centroNaPrincipal(heroi != null ? heroi.view(CartaBase.VIEW_CARTA) : null);
        if (orbe == null) {
            if (onCura != null) onCura.run();
            return;
        }
        if (florVital == null || florVital.getParent() == null) {
            florVital = new FlorVitalView(viewPrincipal.getContext(), orbe[0], orbe[1], Math.max(orbe[2], orbe[3]));
            adicionarOverlay(florVital);
        }
        florVital.setRestantes(restantes);
        florVital.florescer(grande, onCura);
    }

    // ===================== Campo da Flor Vital (belia_b) =====================

    /** Faixa da HUD do jogador (o mato nasce na borda de cima) e a HUD (o campo fica atrás dela). */
    public static java.lang.ref.WeakReference<View> faixaHud;
    public static java.lang.ref.WeakReference<View> hudJogador;
    private CampoFlorView campoFlor;

    /** Mato verde com flores cresce sobre a barra do jogador; fica até o fim do turno. */
    public void ativarCampoFlor(Runnable onPronto) {
        if (viewPrincipal == null || viewPrincipal.getWidth() <= 0) {
            if (onPronto != null) onPronto.run();
            return;
        }
        if (campoFlor != null && campoFlor.getParent() != null && !campoFlor.sumindo()) {
            campoFlor.reforcar();
            if (onPronto != null) onPronto.run();
            return;
        }
        campoFlor = new CampoFlorView(viewPrincipal.getContext(), viewPrincipal,
                faixaHud != null ? faixaHud.get() : null, onPronto);
        campoFlor.setLayoutParams(new ConstraintLayout.LayoutParams(
                ConstraintLayout.LayoutParams.MATCH_PARENT, ConstraintLayout.LayoutParams.MATCH_PARENT));
        // Atrás da HUD: o mato parece brotar de trás da barra e não cobre os botões.
        View hud = hudJogador != null ? hudJogador.get() : null;
        int indice = hud != null && hud.getParent() == viewPrincipal ? viewPrincipal.indexOfChild(hud) : -1;
        if (indice >= 0) {
            viewPrincipal.addView(campoFlor, indice);
        } else {
            viewPrincipal.addView(campoFlor);
        }
    }

    /** Bônus de cura do campo: folhas e pétalas sobem do mato até a vida do jogador. */
    public void bencaoCampoFlor(CartaBase heroi) {
        float[] alvo = centroNaPrincipal(heroi != null ? heroi.view(CartaBase.VIEW_CARTA) : null);
        if (campoFlor == null || campoFlor.getParent() == null || alvo == null) return;
        campoFlor.bencao(alvo[0], alvo[1]);
    }

    public void desativarCampoFlor() {
        if (campoFlor != null) {
            campoFlor.desativar();
        }
        campoFlor = null;
    }

    public void atualizarFlorVital(int restantes) {
        if (florVital != null) {
            florVital.setRestantes(restantes);
        }
    }

    /** Livro Arcano: livro abre no centro do campo e runas voam até a view de destino (mana). */
    /** Orbe de mana do HUD do jogador (destino das runas do Livro Arcano); a partida registra. */
    public static java.lang.ref.WeakReference<View> orbeManaHud;

    /**
     * HUD do jogador: a tela da partida registra aqui como atualizar as orbes de vida e escudo.
     * Toda mudança de vida/escudo do jogador mostra o mesmo número flutuante saindo da orbe
     * (ver SalaNovoModoActivity.mostrarNumeroHud); chamar isto faz o número sair na hora.
     */
    public static Runnable aoMudarStatusJogador;

    public static void notificarStatusJogador() {
        Runnable r = aoMudarStatusJogador;
        if (r != null) r.run();
    }

    /** Tempo que a ação espera depois de mexer na vida do jogador (o número segue sozinho na HUD). */
    private static final long PAUSA_NUMERO_JOGADOR_MS = 320L;

    public void animLivroArcano(View viewDestino, Runnable onImpacto, Runnable onFim) {
        View orbe = orbeManaHud != null ? orbeManaHud.get() : null;
        if (orbe != null && orbe.isShown() && orbe.getWidth() > 0) {
            viewDestino = orbe;
        }
        if (viewPrincipal == null || viewPrincipal.getWidth() <= 0) {
            if (onImpacto != null) onImpacto.run();
            if (onFim != null) onFim.run();
            return;
        }
        float cx = viewPrincipal.getWidth() / 2f;
        float cy = viewPrincipal.getHeight() * 0.45f;
        float destX = cx;
        float destY = viewPrincipal.getHeight() * 0.9f;
        if (viewDestino != null && viewDestino.isAttachedToWindow() && viewDestino.getWidth() > 0) {
            int[] locPrincipal = new int[2];
            int[] locDestino = new int[2];
            viewPrincipal.getLocationOnScreen(locPrincipal);
            viewDestino.getLocationOnScreen(locDestino);
            destX = locDestino[0] - locPrincipal[0] + viewDestino.getWidth() / 2f;
            destY = locDestino[1] - locPrincipal[1] + viewDestino.getHeight() / 2f;
        }
        float tamanho = Math.min(viewPrincipal.getWidth(), viewPrincipal.getHeight()) * 0.22f;
        adicionarEfeitoCarta(new CartaEfeitoAnim(viewPrincipal.getContext(), CartaEfeitoAnim.Tipo.LIVRO,
                cx, cy, tamanho, destX, destY, null, null, onImpacto, onFim));
    }

    private void adicionarEfeitoCarta(CartaEfeitoAnim efeito) {
        ConstraintLayout.LayoutParams params = new ConstraintLayout.LayoutParams(
                ConstraintLayout.LayoutParams.MATCH_PARENT, ConstraintLayout.LayoutParams.MATCH_PARENT);
        efeito.setLayoutParams(params);
        efeito.setTranslationZ(TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, 60,
                viewPrincipal.getResources().getDisplayMetrics()));
        viewPrincipal.addView(efeito);
    }

    public void animText(CartaBase cartaBase, int text, String color, Runnable onComplete, boolean cura) {
        animText(cartaBase, text, color, onComplete, cura, true);
    }

    public void animText(CartaBase cartaBase, int text, String color, Runnable onComplete, boolean cura, boolean tocarSom) {
        if (cartaBase == null || cartaBase.view(CartaBase.VIEW_CARTA) == null) {
            if (onComplete != null) {
                onComplete.run();
            }
            return;
        }

        if (cura) {
            Sons.tocar(Sons.CURA);
        } else {
            Sons.tocar(Sons.DANO, 0.92f + (float) Math.random() * 0.16f);
        }
        if ("heroi".equals(cartaBase.tipo)) {
            // Jogador: o número sai da orbe da HUD (mesma animação para toda cura, dano e escudo),
            // numa camada por cima da tela, sem ser cortado. Aqui só segura a ação um instante.
            temPassiva += 1;
            notificarStatusJogador();
            new Handler(Looper.getMainLooper()).postDelayed(() -> {
                temPassiva = Math.max(0, temPassiva - 1);
                if (onComplete != null) onComplete.run();
            }, RelogioAnim.ms(PAUSA_NUMERO_JOGADOR_MS));
            return;
        }
        TextView txtModelo = cartaBase.txt(CartaBase.TXT_ANIM);
        ConstraintLayout viewCarta = (ConstraintLayout) cartaBase.view(CartaBase.VIEW_CARTA);
        StrokeTextView txtAnim = criarTxtAnimDinamico(cartaBase, txtModelo);

        txtAnim.setAlpha(1f);
        txtAnim.setScaleX(1f);
        txtAnim.setScaleY(1f);

        temPassiva += 1;

        Tipo.getTxt(cartaBase.tipo, cartaBase.recarga, cartaBase.vida, cartaBase.txt(CartaBase.TXT_COOLDOWN), cartaBase.txt(CartaBase.TXT_PODER), cartaBase.view(CartaBase.VIEW_COOLDOWN));

        txtAnim.setTextColor(txtAnim.getResources().getColor(R.color.verde));
        txtAnim.setText("+"+text);
        if(Objects.equals(color, "vermelho")){
            txtAnim.setText("-"+text);
            txtAnim.setTextColor(txtAnim.getResources().getColor(R.color.vermelho));
        }
        else if(Objects.equals(color, "azul")){
            txtAnim.setText("-"+text);
            txtAnim.setTextColor(txtAnim.getContext().getResources().getColor(R.color.azul));
        }
        else{
        }

        float[] centro = numeroNaFrente ? centroNaPrincipal(viewCarta) : null;
        boolean[] terminou = {false};   // animações desligadas no aparelho: acaba antes de entrar na tela
        ViewGroup paiTxt = centro != null ? viewPrincipal : viewCarta;
        if (centro != null) {
            posicionarNaFrente(txtAnim, centro);
            txtAnim.setTextColor(Color.WHITE);   // vermelho sumiria em cima da esfera vermelha
        }
        if (centro != null) {
            // Chamado de dentro do desenho do efeito: só mexe na tela depois que o quadro termina.
            viewPrincipal.post(() -> {
                if (!terminou[0]) viewPrincipal.addView(txtAnim);
            });
        } else {
            viewCarta.addView(txtAnim);
            txtAnim.bringToFront();
        }

        long segundos = 600;//1400
        // Animação de fade-in
        ObjectAnimator fadeIn = ObjectAnimator.ofFloat(txtAnim, "alpha", 1f, 0.10f);
        fadeIn.setDuration(segundos);

        // Animação de leve expansão
        ObjectAnimator scaleX = ObjectAnimator.ofFloat(txtAnim, "scaleX", 1f, 1.25f);
        ObjectAnimator scaleY = ObjectAnimator.ofFloat(txtAnim, "scaleY", 1f, 1.25f);
        scaleX.setDuration(segundos);
        scaleY.setDuration(segundos);
        fadeIn.addListener(new AnimatorListenerAdapter() {
            @Override
            public void onAnimationEnd(Animator animation) {
                temPassiva = Math.max(0, temPassiva - 1);
                terminou[0] = true;
                paiTxt.removeView(txtAnim);

                Tipo.getTxt(
                        cartaBase.tipo,
                        cartaBase.recarga,
                        cartaBase.vida,
                        cartaBase.txt(CartaBase.TXT_COOLDOWN),
                        cartaBase.txt(CartaBase.TXT_PODER),
                        cartaBase.view(CartaBase.VIEW_COOLDOWN)
                );

                if(onComplete != null){
                    onComplete.run();
                }
            }
        });

        AnimatorSet animatorSet = new AnimatorSet();
        animatorSet.playTogether(fadeIn, scaleX, scaleY);
        animatorSet.start();
    }

    /** Enquanto true, os números de dano saem por cima dos efeitos da tela, e não dentro da carta. */
    private boolean numeroNaFrente;

    private void posicionarNaFrente(TextView txt, float[] centro) {
        ConstraintLayout.LayoutParams params = new ConstraintLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        params.topToTop = ConstraintLayout.LayoutParams.PARENT_ID;
        params.leftToLeft = ConstraintLayout.LayoutParams.PARENT_ID;
        txt.setLayoutParams(params);
        txt.measure(View.MeasureSpec.UNSPECIFIED, View.MeasureSpec.UNSPECIFIED);
        txt.setTranslationX(centro[0] - txt.getMeasuredWidth() / 2f);
        txt.setTranslationY(centro[1] - txt.getMeasuredHeight() / 2f);
        txt.setTranslationZ(TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, 62,
                txt.getResources().getDisplayMetrics()));
    }

    private StrokeTextView criarTxtAnimDinamico(CartaBase cartaBase, TextView txtModelo) {
        Context context = cartaBase.view(CartaBase.VIEW_CARTA).getContext();
        StrokeTextView txtAnim = new StrokeTextView(context);

        ConstraintLayout.LayoutParams layoutParamsAnim;
        if (txtModelo != null && txtModelo.getLayoutParams() instanceof ConstraintLayout.LayoutParams) {
            layoutParamsAnim = new ConstraintLayout.LayoutParams((ConstraintLayout.LayoutParams) txtModelo.getLayoutParams());
        } else {
            layoutParamsAnim = new ConstraintLayout.LayoutParams(
                    ViewGroup.LayoutParams.WRAP_CONTENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT
            );
            layoutParamsAnim.bottomToBottom = ConstraintLayout.LayoutParams.PARENT_ID;
            layoutParamsAnim.endToEnd = ConstraintLayout.LayoutParams.PARENT_ID;
            layoutParamsAnim.startToStart = ConstraintLayout.LayoutParams.PARENT_ID;
            layoutParamsAnim.topToTop = ConstraintLayout.LayoutParams.PARENT_ID;
        }

        txtAnim.setLayoutParams(layoutParamsAnim);
        if (txtModelo != null) {
            txtAnim.setTextSize(TypedValue.COMPLEX_UNIT_PX, txtModelo.getTextSize());
            txtAnim.setGravity(txtModelo.getGravity());
            txtAnim.setTextAlignment(txtModelo.getTextAlignment());
            txtAnim.setIncludeFontPadding(txtModelo.getIncludeFontPadding());
        }
        txtAnim.setTypeface(ResourcesCompat.getFont(context, R.font.lugate_regular));
        txtAnim.setVisibility(View.VISIBLE);
        return txtAnim;
    }

    // ===== Transição de turno =====
    private static final long TURNO_ENTRADA_MS = 420L;
    private static final long TURNO_PAUSA_MS = 750L;
    private static final long TURNO_SAIDA_MS = 360L;
    private static final float TURNO_TAMANHO_SP = 44f;
    private FrameLayout overlayTurno;
    private AnimatorSet animTurnoAtual;
    private Boolean ultimoTurnoAnimado;

    /** Na abertura da mesa o rótulo de turno espera as cartas entrarem (campo, depois mão). */
    private boolean turnoBloqueado;
    private Boolean turnoPendente;

    public void bloquearTurno() {
        turnoBloqueado = true;
        turnoPendente = null;
    }

    /** Libera o rótulo; com {@code repetirPendente} mostra o último turno pedido durante o bloqueio. */
    public void liberarTurno(Context context, boolean repetirPendente) {
        if (!turnoBloqueado) {
            return;
        }
        turnoBloqueado = false;
        Boolean pendente = turnoPendente;
        turnoPendente = null;
        ultimoTurnoAnimado = null;
        if (repetirPendente && pendente != null) {
            animTurno(pendente, context);
        }
    }

    public void animTurno(boolean turno, Context context){
        ultimoTurnoPedido = turno;
        if (turnoBloqueado) {
            turnoPendente = turno;
            return;
        }
        // Só anima quando o turno realmente muda (mostrarTurno é chamado várias vezes no mesmo turno)
        if (ultimoTurnoAnimado != null && ultimoTurnoAnimado == turno) {
            return;
        }
        ultimoTurnoAnimado = turno;
        Sons.tocar(Sons.TURNO);
        esconderTextoTurno();

        String textoTurno = turno ? Textos.t(Textos.TURNO_SEU) : Textos.t(Textos.TURNO_OPONENTE);
        animarTransicaoTurno(textoTurno, turno);
    }

    public void animTurnoAguardandoJogador(){
        ultimoTurnoAnimado = null;
        esconderTextoTurno();
    }

    public void animTurnoLinhaComTexto(String texto){
        // A tag fixa de turno foi removida; o estado "..." apenas mantém a tela limpa
        ultimoTurnoAnimado = null;
        esconderTextoTurno();
    }

    private void esconderTextoTurno() {
        if (txtTurno == null) {
            return;
        }

        txtTurno.setText("");
        txtTurno.setVisibility(View.GONE);
    }

    private TurnoBannerView bannerTurno;
    /** Último turno pedido (mesmo quando a faixa não foi exibida), para repetir após a faixa de nível. */
    private Boolean ultimoTurnoPedido;

    /**
     * Faixa de nível (modo sobrevivência) na mesma posição e estilo da faixa de turno. Enquanto
     * ela aparece, a faixa de turno espera; ao terminar, mostra o turno atual (ou o que foi
     * pedido durante a faixa). Depois disso só a faixa de turno troca, até o próximo nível.
     */
    public void animNivel(String texto, Context context) {
        if (activity == null || activity.isFinishing() || texto == null || texto.trim().isEmpty()) {
            return;
        }
        Boolean turnoAtual = ultimoTurnoPedido;
        turnoBloqueado = true;
        turnoPendente = null;
        Sons.tocar(Sons.TURNO);
        esconderTextoTurno();
        final int geracao = ++geracaoFaixaNivel;
        Runnable liberar = () -> {
            if (geracao != geracaoFaixaNivel || !turnoBloqueado) {
                return;
            }
            geracaoFaixaNivel++;
            turnoBloqueado = false;
            Boolean pendente = turnoPendente != null ? turnoPendente : turnoAtual;
            turnoPendente = null;
            ultimoTurnoAnimado = null;
            if (pendente != null) {
                animTurno(pendente, context);
            }
        };
        animarFaixaCentral(texto, true, liberar);
        // Segurança: se a faixa for removida antes de terminar, o turno não fica travado.
        new Handler(Looper.getMainLooper()).postDelayed(liberar, TurnoBannerView.TOTAL_MS + 400L);
    }
    private int geracaoFaixaNivel;
    /** Centro (Y na tela) onde a faixa de turno deve ficar; definido pela activity da partida. */
    public java.util.function.Supplier<Float> centroFaixaTurno;

    /**
     * Faixa de turno no campo de quem vai jogar: no turno do jogador fica logo acima da HUD dele;
     * no do bot, no alto da mesa. Fonte Averia Serif (com a troca para a fonte do sistema nos
     * idiomas que ela não cobre).
     */
    private void animarTransicaoTurno(String texto, boolean turnoJogador) {
        animarFaixaCentral(texto, turnoJogador, null);
    }

    private void animarFaixaCentral(String texto, boolean turnoJogador, Runnable aoTerminarFaixa) {
        if (activity == null || activity.isFinishing() || texto == null || texto.trim().isEmpty()) {
            return;
        }
        ViewGroup raiz = activity.findViewById(android.R.id.content);
        if (raiz == null) {
            return;
        }
        cancelarAnimacaoTurno();
        int altura = raiz.getHeight() > 0 ? raiz.getHeight() : activity.getResources().getDisplayMetrics().heightPixels;
        // Entre o botão de desistir e a unidade inimiga mais alta, nos dois turnos; sem essa
        // medida, centro da área visível da mesa.
        float centroY = altura / 2f + getDeslocamentoCentroTabuleiro(raiz);
        Float centroTela = centroFaixaTurno != null ? centroFaixaTurno.get() : null;
        if (centroTela != null && !centroTela.isNaN()) {
            int[] posRaiz = new int[2];
            raiz.getLocationOnScreen(posRaiz);
            centroY = centroTela - posRaiz[1];
        }
        android.graphics.Typeface fonte = FonteIdioma.getTypefaceParaTextos(activity,
                R.font.averiaseriflibre_regular, android.graphics.Typeface.NORMAL,
                Textos.t(Textos.TURNO_SEU), Textos.t(Textos.TURNO_OPONENTE));
        final TurnoBannerView[] ref = new TurnoBannerView[1];
        ref[0] = new TurnoBannerView(activity, texto.trim(), turnoJogador, centroY, fonte, () -> {
            if (bannerTurno == ref[0]) bannerTurno = null;
            if (aoTerminarFaixa != null) aoTerminarFaixa.run();
        });
        bannerTurno = ref[0];
        raiz.addView(bannerTurno, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
    }

    /**
     * O layout centraliza as linhas pela altura da fonte (que inclui espaço para acentos e
     * descendentes), o que deixava as letras visíveis acima do centro. Aqui o bloco é
     * deslocado para que o centro real das letras fique no centro da tela.
     */
    private void centralizarTextoTurnoPelasLetras(LinearLayout linha, TextView txtCima, String textoCima,
                                                  TextView txtBaixo, String textoBaixo) {
        linha.post(() -> {
            if (linha.getHeight() <= 0) {
                return;
            }
            android.graphics.Rect limites = new android.graphics.Rect();
            txtCima.getPaint().getTextBounds(textoCima, 0, textoCima.length(), limites);
            float topoLetras = txtCima.getTop() + txtCima.getBaseline() + limites.top;
            float baseLetras = txtCima.getTop() + txtCima.getBaseline() + limites.bottom;
            if (!textoBaixo.isEmpty() && txtBaixo.getParent() == linha) {
                txtBaixo.getPaint().getTextBounds(textoBaixo, 0, textoBaixo.length(), limites);
                baseLetras = txtBaixo.getTop() + txtBaixo.getBaseline() + limites.bottom;
            }
            float centroLetras = (topoLetras + baseLetras) / 2f;
            linha.setTranslationY((linha.getHeight() / 2f) - centroLetras + getDeslocamentoCentroTabuleiro(linha));
        });
    }

    /**
     * O overlay cobre a tela inteira, mas o tabuleiro fica centralizado na área visível
     * (abaixo da barra de status/recorte da câmera). Retorna quanto descer para alinhar.
     */
    private float getDeslocamentoCentroTabuleiro(View view) {
        android.view.WindowInsets insets = view.getRootWindowInsets();
        if (insets == null) {
            return 0f;
        }
        int topo;
        int base;
        if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.R) {
            android.graphics.Insets barras = insets.getInsetsIgnoringVisibility(
                    android.view.WindowInsets.Type.systemBars()
                            | android.view.WindowInsets.Type.displayCutout());
            topo = barras.top;
            base = barras.bottom;
        } else {
            topo = insets.getStableInsetTop();
            base = insets.getStableInsetBottom();
        }
        return (topo - base) / 2f;
    }

    private TextView criarTextoTurno(String texto, int cor) {
        StrokeTextView txt = new StrokeTextView(activity);
        txt.setText(texto);
        txt.setTextColor(cor);
        txt.setTextSize(TypedValue.COMPLEX_UNIT_SP, TURNO_TAMANHO_SP);
        txt.setMaxLines(1);
        txt.setIncludeFontPadding(false);
        txt.setGravity(Gravity.CENTER);
        // Russo One inclinada (estilo "DUELO"): pesada, larga e quadrada. Cobre latim estendido
        // e cirílico; nos demais idiomas usa a fonte do sistema. Sem itálico próprio, o ITALIC
        // faz o Android inclinar as letras.
        txt.setTypeface(FonteIdioma.getTypefaceParaTextos(activity, R.font.russo_one,
                android.graphics.Typeface.ITALIC,
                Textos.t(Textos.TURNO_SEU), Textos.t(Textos.TURNO_OPONENTE)));
        txt.setLetterSpacing(0.02f);
        txt.setShadowLayer(10f, 0f, 4f, Color.argb(200, 0, 0, 0));
        return txt;
    }

    private String[] dividirTextoTurno(String texto) {
        int espaco = texto.indexOf(' ');
        if (espaco > 0) {
            return new String[]{texto.substring(0, espaco), texto.substring(espaco + 1).trim()};
        }
        // Idiomas sem espaço (japonês, chinês, tailandês): divide pela metade
        int total = texto.codePointCount(0, texto.length());
        if (total < 2) {
            return new String[]{texto, ""};
        }
        int meio = texto.offsetByCodePoints(0, total / 2);
        return new String[]{texto.substring(0, meio), texto.substring(meio)};
    }

    private void cancelarAnimacaoTurno() {
        if (bannerTurno != null) {
            TurnoBannerView b = bannerTurno;
            bannerTurno = null;
            ViewGroup pai = (ViewGroup) b.getParent();
            if (pai != null) {
                pai.removeView(b);
            }
        }
        AnimatorSet anterior = animTurnoAtual;
        animTurnoAtual = null;
        if (anterior != null) {
            anterior.cancel();
        }
        if (overlayTurno != null) {
            ViewGroup pai = (ViewGroup) overlayTurno.getParent();
            if (pai != null) {
                pai.removeView(overlayTurno);
            }
            overlayTurno = null;
        }
    }

    public void animPassiva(
            View view,
            int[] frames,
            int frameDurationMs,
            Runnable onEnd
    ) {
        animPassiva(view, frames, frameDurationMs, onEnd, null);
    }

    public void animPassiva(
            View view,
            int[] frames,
            int frameDurationMs,
            Runnable onEnd,
            ColorFilter colorFilter
    ) {
        if (view == null || frames == null || frames.length == 0) {
            if (onEnd != null) onEnd.run();
            return;
        }

        temPassiva ++;
        float translationZAnterior = view.getTranslationZ();
        ImageView imageView = view instanceof ImageView ? (ImageView) view : null;
        if (imageView != null) {
            imageView.setScaleType(ImageView.ScaleType.FIT_CENTER);
            imageView.setAdjustViewBounds(false);
            imageView.setBackgroundColor(Color.TRANSPARENT);
            imageView.setImageDrawable(null);
            imageView.setColorFilter(colorFilter);
        }
        view.setVisibility(View.VISIBLE);
        view.bringToFront();
        Handler handler = new Handler(Looper.getMainLooper());

        final int[] index = {0};

        Runnable runnable = new Runnable() {
            @Override
            public void run() {
                if (imageView != null) {
                    imageView.setImageResource(frames[index[0]]);
                } else {
                    view.setBackgroundResource(frames[index[0]]);
                }
                index[0]++;

                if (index[0] >= frames.length) {
                    if (imageView != null) {
                        imageView.setImageDrawable(null);
                        imageView.clearColorFilter();
                    } else {
                        view.setBackground(null);
                    }
                    view.setVisibility(View.GONE);
                    view.setTranslationZ(translationZAnterior);
                    temPassiva --;
                    if (onEnd != null) onEnd.run();
                    return;
                }

                handler.postDelayed(this, RelogioAnim.ms(frameDurationMs));
            }
        };

        handler.post(runnable);
    }

    public void startDiagonalLightEffect(final ImageView imageView) {
        // Pai atual da ImageView
        if (!(imageView.getParent() instanceof ViewGroup)) return;
        ViewGroup oldParent = (ViewGroup) imageView.getParent();

        // Se ela já estiver dentro do nosso container, reaproveita
        FrameLayout container;
        if (oldParent instanceof FrameLayout && "diagonalLightContainer".equals(oldParent.getTag())) {
            container = (FrameLayout) oldParent;
        } else {
            // 1) Envolver a ImageView em um FrameLayout com clip
            int index = oldParent.indexOfChild(imageView);
            ViewGroup.LayoutParams originalLp = imageView.getLayoutParams();

            container = new FrameLayout(imageView.getContext());
            container.setLayoutParams(originalLp);
            container.setClipChildren(true);
            container.setClipToPadding(true);
            container.setTag("diagonalLightContainer");

            // Remove ImageView do pai antigo e coloca o container no lugar
            oldParent.removeViewAt(index);
            oldParent.addView(container, index);

            // Coloca a ImageView dentro do container ocupando tudo
            FrameLayout.LayoutParams imgLp = new FrameLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.MATCH_PARENT
            );
            container.addView(imageView, imgLp);
        }

        // 2) Só depois que o layout estiver pronto criamos a faixa e animamos
        container.post(() -> {
            int w = container.getWidth();
            int h = container.getHeight();
            if (w == 0 || h == 0) return;

            // View da faixa de luz
            View overlay = new View(container.getContext());

            // Gradiente: transparente -> luz -> transparente
            int[] colors = new int[] {
                    0x00FFFFFF, // transparente
                    0x55FFFFFF, // faixa de luz (meio) - mude aqui a cor se quiser
                    0x00FFFFFF  // transparente
            };
            GradientDrawable gradient = new GradientDrawable(
                    GradientDrawable.Orientation.LEFT_RIGHT,
                    colors
            );
            gradient.setShape(GradientDrawable.RECTANGLE);
            overlay.setBackground(gradient);

            // Largura = largura da imagem; altura um pouco maior pra cobrir bem a diagonal
            int overlayWidth = w;
            int overlayHeight = (int) (h * 2f);//1.5

            FrameLayout.LayoutParams lpOverlay = new FrameLayout.LayoutParams(
                    overlayWidth,
                    overlayHeight
            );
            container.addView(overlay, lpOverlay);

            // Centraliza verticalmente dentro do container
            overlay.setX(0);
            overlay.setY(h / 2f - overlayHeight / 2f);

            // Rotaciona para virar diagonal
            overlay.setPivotX(overlayWidth / 2f);
            overlay.setPivotY(overlayHeight / 2f);
            overlay.setRotation(-45f);

            // Anima a faixa atravessando a imagem, mas AGORA DENTRO DO CONTAINER CLIPADO
            float from = -w * 1.7f;
            float to = w * 1.7f;

            ValueAnimator animator = ValueAnimator.ofFloat(from, to);
            animator.setDuration(2000); // duração da animação
            animator.setRepeatCount(0); // não repetir automaticamente

            animator.addUpdateListener(a -> {
                float tx = (float) a.getAnimatedValue();
                overlay.setTranslationX(tx);
            });

            animator.addListener(new AnimatorListenerAdapter() {
                @Override
                public void onAnimationEnd(Animator animation) {
                    overlay.postDelayed(animator::start, 10000);
                }
            });

            animator.start();
        });
    }

    public void animHit(CartaBase pontoInicial, CartaBase pontoFinal, int index, List<ConstraintLayout> lstViewHitAnim, Runnable onComplete){

        View origem = pontoInicial.view(CartaBase.VIEW_CARTA);
        float origemX = origem.getX() + (origem.getWidth() / 2f);
        float origemY = origem.getY() + (origem.getHeight() / 2f);

        animHit(origemX, origemY, pontoFinal, index, lstViewHitAnim, onComplete);
    }

    public void animHit(float origemCentroX, float origemCentroY, CartaBase pontoFinal, int index, List<ConstraintLayout> lstViewHitAnim, Runnable onComplete){
        animHit(origemCentroX, origemCentroY, pontoFinal, index, lstViewHitAnim, onComplete, true);
    }

    public void animHitTopoDireita(CartaBase pontoFinal, int index, List<ConstraintLayout> lstViewHitAnim, Runnable onComplete) {
        View viewHit = lstViewHitAnim.get(index);
        View viewAlvo = pontoFinal.view(CartaBase.VIEW_CARTA);
        int larguraHit = viewHit.getWidth() > 0 ? viewHit.getWidth() : viewHit.getLayoutParams().width;
        int alturaHit = viewHit.getHeight() > 0 ? viewHit.getHeight() : viewHit.getLayoutParams().height;
        float alvoCentroX = viewAlvo.getX() + (viewAlvo.getWidth() / 2f);
        float alvoCentroY = viewAlvo.getY() + (viewAlvo.getHeight() / 2f);

        float distanciaAteDireita = TamanhoUI.displayMetrics.widthPixels - alvoCentroX;
        float distanciaAteTopo = alvoCentroY;
        float distanciaAteFora = Math.min(distanciaAteDireita, distanciaAteTopo);

        float origemCentroX = alvoCentroX + distanciaAteFora + (larguraHit / 2f);
        float origemCentroY = alvoCentroY - distanciaAteFora - (alturaHit / 2f);
        animHit(origemCentroX, origemCentroY, pontoFinal, index, lstViewHitAnim, onComplete, false, 600);
    }

    private void animHit(float origemCentroX, float origemCentroY, CartaBase pontoFinal,
                         int index, List<ConstraintLayout> lstViewHitAnim,
                         Runnable onComplete, boolean usarCurva) {
        animHit(origemCentroX, origemCentroY, pontoFinal, index, lstViewHitAnim, onComplete, usarCurva, 300);
    }

    private void animHit(float origemCentroX, float origemCentroY, CartaBase pontoFinal,
                         int index, List<ConstraintLayout> lstViewHitAnim,
                         Runnable onComplete, boolean usarCurva, long duracao) {
        float offsetTopoFrente = 90f;
        float curveStrengthPx = 180f;
        float straightDxThresholdPx = 90f;

        View viewHit = lstViewHitAnim.get(index);
        View viewAlvo = pontoFinal.view(CartaBase.VIEW_CARTA);

        int larguraHit = viewHit.getWidth() > 0 ? viewHit.getWidth() : viewHit.getLayoutParams().width;
        int alturaHit = viewHit.getHeight() > 0 ? viewHit.getHeight() : viewHit.getLayoutParams().height;

        float startX = origemCentroX - (larguraHit / 2f);
        float startY = origemCentroY - (alturaHit / 2f);
        float endX = viewAlvo.getX() + (viewAlvo.getWidth() / 2f) - (larguraHit / 2f);
        float endY = viewAlvo.getY() + (viewAlvo.getHeight() / 2f) - (alturaHit / 2f);

        viewHit.setRotation(0f);
        viewHit.setScaleX(1f);
        viewHit.setScaleY(1f);
        viewHit.setX(startX);
        viewHit.setY(startY);
        viewHit.setVisibility(View.VISIBLE);

        temPassiva++;

        Runnable task = ()->{
            viewHit.setVisibility(View.GONE);
            temPassiva--;
            if(onComplete != null){
                onComplete.run();
            }
        };

        float dx = endX - startX;
        float dy = endY - startY;
        boolean straight = !usarCurva || Math.abs(dx) <= Math.abs(straightDxThresholdPx);

        Path path = new Path();
        path.moveTo(startX, startY);

        if (straight) {
            path.lineTo(endX, endY);
        } else {
            float midX = (startX + endX) * 0.5f;
            float midY = (startY + endY) * 0.5f;
            float side = (dx < 0f) ? 1f : -1f;
            float controlX = midX + (side * Math.abs(curveStrengthPx));
            float controlY = midY + (dy * 0.15f);
            path.quadTo(controlX, controlY, endX, endY);
        }

        PathMeasure pathMeasure = new PathMeasure(path, false);
        float distanciaTotal = pathMeasure.getLength();
        float[] pos = new float[2];
        float[] tan = new float[2];

        ValueAnimator animator = ValueAnimator.ofFloat(0f, distanciaTotal);
        animator.setDuration(duracao);
        animator.setInterpolator(new LinearInterpolator());
        animator.addUpdateListener(animation -> {
            float distancia = (float) animation.getAnimatedValue();
            pathMeasure.getPosTan(distancia, pos, tan);

            viewHit.setX(pos[0]);
            viewHit.setY(pos[1]);

            float angle = (float) Math.toDegrees(Math.atan2(tan[1], tan[0]));
            viewHit.setRotation(angle + offsetTopoFrente);
        });
        animator.addListener(new AnimatorListenerAdapter() {
            @Override
            public void onAnimationEnd(Animator animation) {
                viewHit.setX(endX);
                viewHit.setY(endY);
                task.run();
            }
        });
        animator.start();
    }

}
