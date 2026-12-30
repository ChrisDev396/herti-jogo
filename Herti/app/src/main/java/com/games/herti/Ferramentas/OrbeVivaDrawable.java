package com.games.herti.Ferramentas;

import android.animation.ValueAnimator;
import android.content.res.Resources;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Canvas;
import android.graphics.ColorFilter;
import android.graphics.Paint;
import android.graphics.PixelFormat;
import android.graphics.PorterDuff;
import android.graphics.PorterDuffXfermode;
import android.graphics.RadialGradient;
import android.graphics.Rect;
import android.graphics.Shader;
import android.graphics.drawable.Drawable;
import android.os.Build;
import android.os.SystemClock;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

/**
 * Orbe de vida ou de mana com o redemoinho do próprio asset em movimento. O aro e os reflexos do
 * vidro ficam parados; o miolo gira devagar e se distorce como um líquido: torce mais perto do
 * centro e ondula no caminho, sem chegar à borda.
 */
public class OrbeVivaDrawable extends Drawable {
    /** Cerca de 30 quadros por segundo, para poupar bateria. */
    private static final long QUADRO_MS = 33;
    /** Divisões da malha que distorce o miolo. */
    private static final int MALHA = 18;
    /** Centro do redemoinho no asset (fração do lado). */
    private static final float CENTRO_X = 0.46f, CENTRO_Y = 0.52f;
    /** Raio do miolo que se move e onde ele começa a sumir (fração do lado). */
    private static final float RAIO_MIOLO = 0.425f, INICIO_FADE = 0.74f;

    private final Bitmap asset;
    private final Bitmap miolo;
    private final Paint p = new Paint(Paint.FILTER_BITMAP_FLAG | Paint.ANTI_ALIAS_FLAG);
    private final float[] pontos = new float[(MALHA + 1) * (MALHA + 1) * 2];
    private final double segundosPorVolta;
    private final Runnable proximoQuadro = this::invalidateSelf;

    public OrbeVivaDrawable(Resources res, int imagem, double segundosPorVolta) {
        this.segundosPorVolta = segundosPorVolta;
        BitmapFactory.Options o = new BitmapFactory.Options();
        o.inScaled = false;
        asset = BitmapFactory.decodeResource(res, imagem, o);
        miolo = recortarMiolo(asset);
    }

    /** Só o redemoinho, num disco que some na borda (o disco é redondo, então pode girar à vontade). */
    private static Bitmap recortarMiolo(Bitmap asset) {
        int lado = asset.getWidth();
        Bitmap b = Bitmap.createBitmap(lado, lado, Bitmap.Config.ARGB_8888);
        Canvas c = new Canvas(b);
        c.drawBitmap(asset, null, new Rect(0, 0, lado, lado), new Paint(Paint.FILTER_BITMAP_FLAG));
        Paint mascara = new Paint();
        mascara.setXfermode(new PorterDuffXfermode(PorterDuff.Mode.DST_IN));
        mascara.setShader(new RadialGradient(lado * CENTRO_X, lado * CENTRO_Y, lado * RAIO_MIOLO,
                new int[]{0xFF000000, 0xFF000000, 0}, new float[]{0, INICIO_FADE, 1}, Shader.TileMode.CLAMP));
        c.drawRect(0, 0, lado, lado, mascara);
        return b;
    }

    @Override
    public void draw(@NonNull Canvas c) {
        Rect b = getBounds();
        if (b.isEmpty()) return;
        c.drawBitmap(asset, null, b, p);
        if (!animacoesLigadas()) return;
        distorcer(b, RelogioAnim.agora() / 1000.0);
        c.drawBitmapMesh(miolo, MALHA, MALHA, pontos, 0, null, 0, p);
        // Só o próprio desenho pede o próximo quadro: fora da tela, a animação para sozinha.
        unscheduleSelf(proximoQuadro);
        if (isVisible()) scheduleSelf(proximoQuadro, SystemClock.uptimeMillis() + QUADRO_MS);
    }

    private void distorcer(Rect b, double s) {
        double giro = 2 * Math.PI * ((s / segundosPorVolta) % 1);
        // A torção vai e volta: o centro adianta e atrasa em relação à borda.
        double torcao = 0.55 * Math.sin(s * 0.9);
        int i = 0;
        for (int l = 0; l <= MALHA; l++) {
            for (int k = 0; k <= MALHA; k++) {
                double x = k / (double) MALHA - CENTRO_X, y = l / (double) MALHA - CENTRO_Y;
                double raio = Math.hypot(x, y), r = Math.min(1, raio / RAIO_MIOLO);
                double angulo = Math.atan2(y, x);
                double solto = 1 - r * r;
                // Ondas que nascem no centro e correm para fora, mais uma que dá a volta na orbe.
                double onda = Math.sin(r * 9 - s * 2.6) * 0.05 + Math.sin(angulo * 3 + s * 1.5) * 0.06;
                double novoRaio = raio * (1 + onda * solto * Math.min(1, r * 3));
                double novo = angulo + giro + torcao * solto + 0.09 * Math.sin(r * 7 + s * 1.8) * solto;
                pontos[i++] = b.left + (float) (CENTRO_X + novoRaio * Math.cos(novo)) * b.width();
                pontos[i++] = b.top + (float) (CENTRO_Y + novoRaio * Math.sin(novo)) * b.height();
            }
        }
    }

    /** Respeita a opção do aparelho de remover animações. */
    private static boolean animacoesLigadas() {
        return Build.VERSION.SDK_INT < Build.VERSION_CODES.O || ValueAnimator.areAnimatorsEnabled();
    }

    @Override
    public void setAlpha(int alpha) {
        p.setAlpha(alpha);
        invalidateSelf();
    }

    @Override
    public void setColorFilter(@Nullable ColorFilter filtro) {
        p.setColorFilter(filtro);
        invalidateSelf();
    }

    @Override
    public int getOpacity() {
        return PixelFormat.TRANSLUCENT;
    }
}
