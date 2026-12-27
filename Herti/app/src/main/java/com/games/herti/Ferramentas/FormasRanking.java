package com.games.herti.Ferramentas;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.ColorFilter;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.PixelFormat;
import android.graphics.Rect;
import android.graphics.RectF;
import android.graphics.Shader;
import android.graphics.drawable.Drawable;

/** Forma da etiqueta de posição do botão do Ranking, desenhada em Canvas (oval ou pílula). */
public final class FormasRanking {

    public static final int OVAL = 0;
    public static final int PILULA = 1;

    private FormasRanking() {
    }

    static float dp(Context c, float v) {
        return v * c.getResources().getDisplayMetrics().density;
    }

    /** Forma com degradê vertical e borda; pressionada, ganha um véu claro. */
    public static final class Forma extends Drawable {
        private final Paint fundo = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint borda = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint press = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final RectF r = new RectF();
        private final int tipo;
        private final int topo, base;
        private boolean pressionado;

        public Forma(Context c, int tipo, int topo, int base, int corBorda, float bordaDp) {
            this.tipo = tipo;
            this.topo = topo;
            this.base = base;
            borda.setStyle(Paint.Style.STROKE);
            borda.setStrokeWidth(dp(c, bordaDp));
            borda.setColor(corBorda);
            press.setColor(0x1FFFFFFF);
        }

        @Override
        protected void onBoundsChange(Rect b) {
            super.onBoundsChange(b);
            float m = borda.getStrokeWidth() / 2f;
            r.set(b.left + m, b.top + m, b.right - m, b.bottom - m);
            fundo.setShader(new LinearGradient(0, b.top, 0, b.bottom, topo, base, Shader.TileMode.CLAMP));
        }

        @Override
        public boolean isStateful() {
            return true;
        }

        @Override
        protected boolean onStateChange(int[] state) {
            boolean p = false;
            for (int s : state) if (s == android.R.attr.state_pressed) p = true;
            if (p == pressionado) return false;
            pressionado = p;
            invalidateSelf();
            return true;
        }

        private void forma(Canvas canvas, Paint paint) {
            if (tipo == OVAL) {
                canvas.drawOval(r, paint);
            } else {
                float meio = Math.min(r.width(), r.height()) / 2f;
                canvas.drawRoundRect(r, meio, meio, paint);
            }
        }

        @Override
        public void draw(Canvas canvas) {
            forma(canvas, fundo);
            if (pressionado) forma(canvas, press);
            forma(canvas, borda);
        }

        @Override
        public void setAlpha(int alpha) {
        }

        @Override
        public void setColorFilter(ColorFilter colorFilter) {
        }

        @Override
        public int getOpacity() {
            return PixelFormat.TRANSLUCENT;
        }
    }
}
