package com.games.herti.Ferramentas;

import android.animation.ValueAnimator;
import android.content.res.Resources;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.BlurMaskFilter;
import android.graphics.Canvas;
import android.graphics.ColorFilter;
import android.graphics.ColorMatrixColorFilter;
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

import com.games.herti.R;

/**
 * Orbe de vida ou de mana: o redemoinho do asset da mana em movimento (a vida é o mesmo, tingido de
 * verde). O miolo inteiro, até o aro, gira devagar e se distorce como um líquido; só o aro e os
 * reflexos do vidro ficam parados.
 */
public class OrbeVivaDrawable extends Drawable {
    /** Cerca de 30 quadros por segundo, para poupar bateria. */
    private static final long QUADRO_MS = 33;
    /** Divisões da malha que distorce o miolo. */
    private static final int MALHA = 18;
    /** Centro do redemoinho no asset (fração do lado): é levado para o meio exato da orbe. */
    private static final float OLHO_X = 0.462f, OLHO_Y = 0.518f;
    /** Raio de dentro do aro, e o raio do asset aproveitado (sem os reflexos pintados na borda). */
    private static final float RAIO = 0.472f, RAIO_ASSET = 0.405f;

    /** Azul para verde: as sombras viram verde-escuro e as luzes, verde-limão. */
    private static final float[] VERDE = {
            0.30f, 0.62f, 0.00f, 0, -8,
            0.00f, 0.95f, 0.15f, 0, 0,
            0.62f, 0.10f, 0.00f, 0, 0,
            0, 0, 0, 1, 0};

    private final Bitmap aro;
    private final Bitmap miolo;
    private final Paint p = new Paint(Paint.FILTER_BITMAP_FLAG | Paint.ANTI_ALIAS_FLAG);
    private final float[] pontos = new float[(MALHA + 1) * (MALHA + 1) * 2];
    private final double segundosPorVolta;
    private final Runnable proximoQuadro = this::invalidateSelf;

    public OrbeVivaDrawable(Resources res, boolean verde, double segundosPorVolta) {
        this.segundosPorVolta = segundosPorVolta;
        BitmapFactory.Options o = new BitmapFactory.Options();
        o.inScaled = false;
        Bitmap asset = BitmapFactory.decodeResource(res, R.drawable.icone_mana, o);
        miolo = criarMiolo(asset, verde);
        aro = criarAro(asset);
    }

    /** O redemoinho num disco cheio, com o olho no meio, pronto para girar sem sair do lugar. */
    private static Bitmap criarMiolo(Bitmap asset, boolean verde) {
        int lado = asset.getWidth();
        Bitmap b = Bitmap.createBitmap(lado, lado, Bitmap.Config.ARGB_8888);
        Canvas c = new Canvas(b);
        // A tinta vai antes, numa cópia: a malha não aplica filtro de cor em todo aparelho.
        Bitmap tingido = Bitmap.createBitmap(lado, lado, Bitmap.Config.ARGB_8888);
        Paint tinta = new Paint(Paint.FILTER_BITMAP_FLAG);
        if (verde) tinta.setColorFilter(new ColorMatrixColorFilter(VERDE));
        new Canvas(tingido).drawBitmap(asset, null, new Rect(0, 0, lado, lado), tinta);
        float[] malha = new float[(MALHA + 1) * (MALHA + 1) * 2];
        float zoom = RAIO / RAIO_ASSET;
        int i = 0;
        for (int l = 0; l <= MALHA; l++) {
            for (int k = 0; k <= MALHA; k++) {
                float x = k / (float) MALHA - 0.5f, y = l / (float) MALHA - 0.5f;
                // O centro vai todo para o meio; perto da borda o desenho quase não anda.
                float puxa = Math.max(0, 1 - (x * x + y * y) / (RAIO_ASSET * RAIO_ASSET));
                malha[i++] = (0.5f + (x + (0.5f - OLHO_X) * puxa) * zoom) * lado;
                malha[i++] = (0.5f + (y + (0.5f - OLHO_Y) * puxa) * zoom) * lado;
            }
        }
        c.drawBitmapMesh(tingido, MALHA, MALHA, malha, 0, null, 0, new Paint(Paint.FILTER_BITMAP_FLAG));
        tingido.recycle();
        recortar(c, lado, (RAIO + 0.012f) * lado, PorterDuff.Mode.DST_IN);
        return b;
    }

    /** Só o aro do asset, por cima do miolo, com a sombra e os reflexos do vidro. */
    private static Bitmap criarAro(Bitmap asset) {
        int lado = asset.getWidth();
        Bitmap b = Bitmap.createBitmap(lado, lado, Bitmap.Config.ARGB_8888);
        Canvas c = new Canvas(b);
        c.drawBitmap(asset, null, new Rect(0, 0, lado, lado), new Paint(Paint.FILTER_BITMAP_FLAG));
        recortar(c, lado, RAIO * lado, PorterDuff.Mode.DST_OUT);
        float m = lado / 2f, raio = RAIO * lado;
        Paint t = new Paint(Paint.ANTI_ALIAS_FLAG);
        t.setShader(new RadialGradient(m, m, raio, new int[]{0, 0, 0x73000000}, new float[]{0, 0.72f, 1},
                Shader.TileMode.CLAMP));
        c.drawCircle(m, m, raio, t);
        t.setShader(null);
        t.setStyle(Paint.Style.STROKE);
        t.setStrokeCap(Paint.Cap.ROUND);
        t.setStrokeWidth(lado * 0.03f);
        t.setMaskFilter(new BlurMaskFilter(lado * 0.012f, BlurMaskFilter.Blur.NORMAL));
        float a = raio * 0.9f;
        t.setColor(0xD9FFFFFF);
        c.drawArc(m - a, m - a, m + a, m + a, 212, 30, false, t);
        t.setColor(0x66FFFFFF);
        c.drawArc(m - a, m - a, m + a, m + a, 38, 22, false, t);
        return b;
    }

    private static void recortar(Canvas c, int lado, float raio, PorterDuff.Mode modo) {
        Paint t = new Paint(Paint.ANTI_ALIAS_FLAG);
        t.setXfermode(new PorterDuffXfermode(modo));
        if (modo == PorterDuff.Mode.DST_OUT) {
            c.drawCircle(lado / 2f, lado / 2f, raio, t);
            return;
        }
        Bitmap disco = Bitmap.createBitmap(lado, lado, Bitmap.Config.ARGB_8888);
        new Canvas(disco).drawCircle(lado / 2f, lado / 2f, raio, new Paint(Paint.ANTI_ALIAS_FLAG));
        c.drawBitmap(disco, 0, 0, t);
        disco.recycle();
    }

    @Override
    public void draw(@NonNull Canvas c) {
        Rect b = getBounds();
        if (b.isEmpty()) return;
        boolean anima = animacoesLigadas();
        distorcer(b, anima ? RelogioAnim.agora() / 1000.0 : 0);
        c.drawBitmapMesh(miolo, MALHA, MALHA, pontos, 0, null, 0, p);
        c.drawBitmap(aro, null, b, p);
        if (!anima) return;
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
                double x = k / (double) MALHA - 0.5, y = l / (double) MALHA - 0.5;
                double raio = Math.hypot(x, y), r = Math.min(1, raio / RAIO);
                double angulo = Math.atan2(y, x);
                // Na borda o raio não muda (o disco continua redondo), mas o líquido ainda torce.
                double solto = 1 - r * r, torce = 1 - 0.7 * r * r;
                // Ondas que nascem no centro e correm para fora, mais uma que dá a volta na orbe.
                double onda = Math.sin(r * 9 - s * 2.6) * 0.05 + Math.sin(angulo * 3 + s * 1.5) * 0.06;
                double novoRaio = raio * (1 + onda * solto * Math.min(1, r * 3));
                double novo = angulo + giro + torcao * torce + 0.09 * Math.sin(r * 7 + s * 1.8) * torce;
                pontos[i++] = b.left + (float) (0.5 + novoRaio * Math.cos(novo)) * b.width();
                pontos[i++] = b.top + (float) (0.5 + novoRaio * Math.sin(novo)) * b.height();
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
