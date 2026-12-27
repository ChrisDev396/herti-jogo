package com.games.herti.Ferramentas;

import android.animation.Animator;
import android.animation.AnimatorListenerAdapter;
import android.animation.ValueAnimator;
import android.graphics.Path;
import android.graphics.PathMeasure;
import android.view.View;
import android.view.ViewGroup;
import android.view.animation.LinearInterpolator;

public final class ViewPathAnim {

    private ViewPathAnim() {}

    // Offset fixo: faz o TOPO da View ser a "frente" do movimento.
    // (0° do Android aponta pra direita; topo "up" vira frente com +90°)
    private static final float TOP_IS_FRONT_OFFSET_DEG = 90f;

    /**
     * Anima viewInicial até viewDestino.
     *
     * Regra automática:
     * - abs(dx) <= straightDxThresholdPx -> reta
     * - caso contrário -> curva "para a direita do movimento" (clockwise)
     *
     * Rotação:
     * - sempre aponta o TOPO da view para a frente do percurso.
     *
     * No final, viewInicial FICA na posição da viewDestino.
     */
    public static Animator animateViewToView(
            final View viewInicial,
            final View viewDestino,
            final long durationMs,
            final float curveStrengthPx,
            final float straightDxThresholdPx,
            final Runnable onEnd
    ) {
        if (viewInicial == null || viewDestino == null) return null;

        final ViewGroup parent = (viewInicial.getParent() instanceof ViewGroup)
                ? (ViewGroup) viewInicial.getParent()
                : null;
        if (parent == null) return null;

        viewInicial.setVisibility(View.VISIBLE);

        // Converte posições de tela -> coordenadas do parent da viewInicial (mais robusto)
        final int[] parentLoc = new int[2];
        final int[] initLoc = new int[2];
        final int[] destLoc = new int[2];

        parent.getLocationOnScreen(parentLoc);
        viewInicial.getLocationOnScreen(initLoc);
        viewDestino.getLocationOnScreen(destLoc);

        // Posições ABS no parent (canto superior esquerdo)
        final float startAbsX = initLoc[0] - parentLoc[0];
        final float startAbsY = initLoc[1] - parentLoc[1];
        final float endAbsX   = destLoc[0] - parentLoc[0];
        final float endAbsY   = destLoc[1] - parentLoc[1];

        // abs = left + translation  => translation = abs - left
        final float x0 = startAbsX - viewInicial.getLeft();
        final float y0 = startAbsY - viewInicial.getTop();
        final float x1 = endAbsX   - viewInicial.getLeft();
        final float y1 = endAbsY   - viewInicial.getTop();

        viewInicial.setTranslationX(x0);
        viewInicial.setTranslationY(y0);

        final float dx = x1 - x0;
        final boolean straight = Math.abs(dx) <= Math.abs(straightDxThresholdPx);

        final Path path = buildAutoPath(x0, y0, x1, y1, straight, curveStrengthPx);
        final PathMeasure pm = new PathMeasure(path, false);
        final float len = pm.getLength();

        final float[] pos = new float[2];
        final float[] tan = new float[2];

        ValueAnimator animator = ValueAnimator.ofFloat(0f, len);
        animator.setDuration(durationMs);
        animator.setInterpolator(new LinearInterpolator());

        animator.addUpdateListener(a -> {
            float dist = (float) a.getAnimatedValue();

            pm.getPosTan(dist, pos, tan);

            viewInicial.setTranslationX(pos[0]);
            viewInicial.setTranslationY(pos[1]);

            // Rotação seguindo a tangente: topo sempre na frente
            float angle = (float) Math.toDegrees(Math.atan2(tan[1], tan[0]));
            viewInicial.setRotation(angle + TOP_IS_FRONT_OFFSET_DEG);
        });

        animator.addListener(new AnimatorListenerAdapter() {
            @Override
            public void onAnimationEnd(Animator animation) {
                // Garante terminar exatamente no destino
                viewInicial.setTranslationX(x1);
                viewInicial.setTranslationY(y1);

                // Garante rotação final coerente (tangente do fim)
                pm.getPosTan(len, pos, tan);
                float angle = (float) Math.toDegrees(Math.atan2(tan[1], tan[0]));
                viewInicial.setRotation(angle + TOP_IS_FRONT_OFFSET_DEG);

                viewInicial.setVisibility(View.GONE);

                if (onEnd != null) onEnd.run();
            }
        });

        animator.start();
        return animator;
    }

    private static Path buildAutoPath(
            float x0, float y0,
            float x1, float y1,
            boolean straight,
            float curveStrengthPx
    ) {
        Path p = new Path();
        p.moveTo(x0, y0);

        if (straight) {
            p.lineTo(x1, y1);
            return p;
        }

        float dx = x1 - x0;
        float dy = y1 - y0;

        float mx = (x0 + x1) * 0.5f;
        float my = (y0 + y1) * 0.5f;

        float strength = Math.abs(curveStrengthPx);

        float side = (dx < 0f) ? +1f : -1f;

        float cx = mx + side * strength;

        float cy = my + (dy * 0.15f);

        p.quadTo(cx, cy, x1, y1);
        return p;

    }
}
