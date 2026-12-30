package com.games.herti.Ferramentas;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BlurMaskFilter;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.os.SystemClock;
import android.view.View;
import android.widget.FrameLayout;

/**
 * Luz verde piscando atrás da carta: já dá para evoluir. O brilho é desenhado uma vez num bitmap
 * (o mesmo para todas as cartas do mesmo tamanho) e só a força muda, no mesmo compasso em todas.
 */
public class LuzEvoluirView extends View {
    private static final int VERDE = 0xFF3DFF6E;
    /** Uma piscada completa, em ms. */
    private static final int PERIODO = 1300;
    /** ~30 quadros por segundo bastam para a piscada. */
    private static final int INTERVALO = 33;

    private static Bitmap brilho;
    private static int brilhoLargura;
    private static int brilhoAltura;

    private final Paint p = new Paint(Paint.FILTER_BITMAP_FLAG);
    private final int sobra;

    private LuzEvoluirView(Context context, int sobra) {
        super(context);
        this.sobra = sobra;
        setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_NO);
    }

    /** Põe a luz atrás do que já está na moldura; ela passa {@code sobra} px para fora da carta. */
    public static void acender(FrameLayout moldura, int largura, int altura, int sobra) {
        FrameLayout.LayoutParams params = new FrameLayout.LayoutParams(largura + 2 * sobra, altura + 2 * sobra);
        params.setMargins(-sobra, -sobra, -sobra, -sobra);
        moldura.addView(new LuzEvoluirView(moldura.getContext(), sobra), 0, params);
        moldura.setClipChildren(false);
        moldura.setClipToPadding(false);
    }

    @Override
    protected void onDraw(Canvas c) {
        if (getWidth() == 0 || getHeight() == 0) return;
        preparar(getWidth(), getHeight(), sobra);
        double fase = (SystemClock.uptimeMillis() % PERIODO) / (double) PERIODO;
        float forca = (float) (0.5 - 0.5 * Math.cos(fase * 2 * Math.PI));
        p.setAlpha(Math.round(255 * (0.12f + 0.88f * forca)));
        c.drawBitmap(brilho, 0, 0, p);
        postInvalidateDelayed(INTERVALO);
    }

    private static void preparar(int w, int h, int sobra) {
        if (brilho != null && brilhoLargura == w && brilhoAltura == h) return;
        Bitmap b = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888);
        Canvas c = new Canvas(b);
        Paint luz = new Paint(Paint.ANTI_ALIAS_FLAG);
        luz.setColor(VERDE);
        // Halo largo e suave e, por cima, um fio forte colado na carta.
        float halo = sobra * 0.45f, fio = sobra * 0.72f;
        luz.setMaskFilter(new BlurMaskFilter(sobra * 0.5f, BlurMaskFilter.Blur.NORMAL));
        c.drawRoundRect(halo, halo, w - halo, h - halo, sobra * 0.6f, sobra * 0.6f, luz);
        luz.setMaskFilter(new BlurMaskFilter(sobra * 0.14f, BlurMaskFilter.Blur.NORMAL));
        c.drawRoundRect(fio, fio, w - fio, h - fio, sobra * 0.35f, sobra * 0.35f, luz);
        brilho = b;
        brilhoLargura = w;
        brilhoAltura = h;
    }
}
