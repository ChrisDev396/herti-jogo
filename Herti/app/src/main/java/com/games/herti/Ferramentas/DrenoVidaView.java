package com.games.herti.Ferramentas;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.PorterDuff;
import android.graphics.PorterDuffXfermode;
import android.graphics.RadialGradient;
import android.graphics.Shader;
import android.os.SystemClock;
import android.view.View;
import android.view.ViewGroup;

import java.util.Random;

/**
 * Dreno de vida (Morcegos / Sanguessuga): um fio fino de gotas verdes de cura sai da carta
 * mordida e corre em curva até a vida do herói. {@code aoChegar} dispara quando a primeira gota
 * chega (ali a cura é aplicada); a view some sozinha depois que o fio termina.
 */
public class DrenoVidaView extends View {

    private static final long DURACAO_VOO = 520L;     // tempo de cada gota no caminho
    private static final long ESPACAMENTO = 26L;      // atraso entre uma gota e a próxima
    private static final int GOTAS = 11;
    private static final long LIMITE_MS = 2500L;

    // Verde de cura (o mesmo tom do "+vida"): a gota é vida voltando para o herói.
    private static final int CURA = Color.rgb(34, 176, 74);
    private static final int CURA_CLARO = Color.rgb(160, 255, 170);

    private final float x0, y0, x1, y1, cx, cy;
    private final Runnable aoChegar;
    private final float dp;
    private final float[] desvio = new float[GOTAS];
    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint aditivo = new Paint(Paint.ANTI_ALIAS_FLAG);
    private long inicio = -1L;
    private boolean chegou, removendo;

    public DrenoVidaView(Context context, float x0, float y0, float x1, float y1, Runnable aoChegar) {
        super(context);
        this.x0 = x0;
        this.y0 = y0;
        this.x1 = x1;
        this.y1 = y1;
        this.aoChegar = aoChegar;
        this.dp = context.getResources().getDisplayMetrics().density;
        Random random = new Random();
        // Curva para um dos lados, com variação pequena por gota.
        float lado = random.nextBoolean() ? 1f : -1f;
        float dx = x1 - x0, dy = y1 - y0;
        float dist = (float) Math.hypot(dx, dy);
        float nx = dist > 0 ? -dy / dist : 0f, ny = dist > 0 ? dx / dist : 0f;
        float curva = Math.min(140f * dp, dist * 0.28f) * lado;
        this.cx = (x0 + x1) / 2f + nx * curva;
        this.cy = (y0 + y1) / 2f + ny * curva;
        for (int i = 0; i < GOTAS; i++) desvio[i] = (random.nextFloat() - 0.5f) * 10f * dp;
        aditivo.setXfermode(new PorterDuffXfermode(PorterDuff.Mode.ADD));
        setWillNotDraw(false);
        setClickable(false);
        setFocusable(false);
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        long agora = RelogioAnim.agora();
        if (inicio < 0) inicio = agora;
        long t = agora - inicio;
        if (t > LIMITE_MS) {
            terminar();
            return;
        }
        // Brilho fraco na carta mordida, no começo.
        float saida = 1f - Math.min(1f, t / 300f);
        if (saida > 0f) brilho(canvas, x0, y0, 34f * dp, CURA, 0.5f * saida);

        boolean algumaViva = false;
        for (int i = 0; i < GOTAS; i++) {
            long ti = t - i * ESPACAMENTO;
            if (ti < 0) {
                algumaViva = true;
                continue;
            }
            float u = ti / (float) DURACAO_VOO;
            if (u >= 1f) continue;
            algumaViva = true;
            float e = u * u * (3f - 2f * u);
            float v = 1f - e;
            float px = v * v * x0 + 2f * v * e * cx + e * e * x1;
            float py = v * v * y0 + 2f * v * e * cy + e * e * y1;
            float d = desvio[i] * (float) Math.sin(Math.PI * e);
            px += d;
            py += d * 0.5f;
            float tam = (i == 0 ? 2.6f : 2.2f - 1.2f * i / (float) GOTAS) * dp;
            float alfa = Math.min(1f, u * 6f) * (1f - Math.max(0f, (u - 0.85f) / 0.15f));
            brilho(canvas, px, py, tam * 4f, CURA, 0.55f * alfa);
            paint.setShader(null);
            paint.setColor(Color.argb((int) (230 * alfa), Color.red(CURA), Color.green(CURA), Color.blue(CURA)));
            canvas.drawCircle(px, py, tam, paint);
            paint.setColor(Color.argb((int) (170 * alfa), Color.red(CURA_CLARO), Color.green(CURA_CLARO), Color.blue(CURA_CLARO)));
            canvas.drawCircle(px - tam * 0.3f, py - tam * 0.3f, tam * 0.4f, paint);
        }
        if (!chegou && t >= DURACAO_VOO) {
            chegou = true;
            if (aoChegar != null) aoChegar.run();
        }
        if (chegou) {
            float k = Math.min(1f, (t - DURACAO_VOO) / 380f);
            brilho(canvas, x1, y1, 46f * dp, CURA, 0.6f * (1f - k));
        }
        if (!algumaViva && t > DURACAO_VOO + 380L) {
            terminar();
            return;
        }
        postInvalidateOnAnimation();
    }

    private void brilho(Canvas canvas, float x, float y, float r, int cor, float intensidade) {
        if (r <= 0f || intensidade <= 0f) return;
        aditivo.setShader(new RadialGradient(x, y, r,
                new int[]{Color.argb((int) (170 * Math.min(1f, intensidade)), Color.red(cor), Color.green(cor), Color.blue(cor)),
                        Color.argb(0, Color.red(cor), Color.green(cor), Color.blue(cor))},
                null, Shader.TileMode.CLAMP));
        canvas.drawCircle(x, y, r, aditivo);
        aditivo.setShader(null);
    }

    private void terminar() {
        if (!chegou) {
            chegou = true;
            if (aoChegar != null) aoChegar.run();
        }
        if (removendo) return;
        removendo = true;
        post(() -> {
            if (getParent() instanceof ViewGroup) ((ViewGroup) getParent()).removeView(this);
        });
    }

    @Override
    protected void onDetachedFromWindow() {
        super.onDetachedFromWindow();
        if (!chegou) {
            chegou = true;
            if (aoChegar != null) aoChegar.run();
        }
    }
}
