package com.games.herti.Ferramentas;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.PorterDuff;
import android.graphics.PorterDuffXfermode;
import android.graphics.RadialGradient;
import android.graphics.RectF;
import android.graphics.Shader;
import android.os.SystemClock;
import android.view.View;

import java.util.List;
import java.util.Random;

/**
 * Reforço: pulso de fúria. A borda da tela ganha uma vinheta vermelha que pulsa como batimento
 * (duas batidas: tum-tum), a vida do herói solta uma onda a cada batida e as cartas da mão ganham
 * um contorno vermelho que treme levemente. Tudo em Canvas; some sozinha.
 */
public class FuriaReforcoView extends View {

    private static final long DURACAO_MS = 1700L;
    private static final long[] BATIDAS_MS = {120L, 400L, 900L, 1180L};

    private final float dp;
    private final float[] orbe;            // x, y, w, h da vida do herói (pode ser null)
    private final List<float[]> cartas;    // x, y, w, h, rotação de cada carta da mão
    private Runnable onFim;
    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint aditivo = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint linha = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF rect = new RectF();
    private final Random random = new Random();
    private long inicioMs = -1L;
    private boolean removendo;

    public FuriaReforcoView(Context context, float[] orbe, List<float[]> cartas, Runnable onFim) {
        super(context);
        this.dp = context.getResources().getDisplayMetrics().density;
        this.orbe = orbe;
        this.cartas = cartas;
        this.onFim = onFim;
        setClickable(false);
        setFocusable(false);
        setWillNotDraw(false);
        aditivo.setXfermode(new PorterDuffXfermode(PorterDuff.Mode.ADD));
        linha.setStyle(Paint.Style.STROKE);
        linha.setStrokeJoin(Paint.Join.ROUND);
    }

    /** Intensidade do batimento no instante t: subida rápida e queda suave após cada batida. */
    private static float batimento(long t) {
        float v = 0f;
        for (int i = 0; i < BATIDAS_MS.length; i++) {
            float d = (t - BATIDAS_MS[i]) / 1000f;
            if (d < 0f) continue;
            float forca = (i % 2 == 0) ? 1f : 0.7f;   // tum (forte) - tum (fraco)
            float subida = Math.min(1f, d / 0.06f);
            float queda = (float) Math.exp(-Math.max(0f, d - 0.06f) * 7f);
            v = Math.max(v, forca * subida * queda);
        }
        return v;
    }

    @Override
    protected void onDraw(Canvas canvas) {
        long agora = SystemClock.uptimeMillis();
        if (inicioMs < 0) inicioMs = agora;
        long t = agora - inicioMs;
        if (t >= DURACAO_MS) {
            terminar();
            return;
        }
        int w = getWidth(), h = getHeight();
        float entra = Math.min(1f, t / 150f);
        float sai = Math.min(1f, (DURACAO_MS - t) / 350f);
        float geral = entra * sai;
        float pulso = batimento(t);

        // Vinheta vermelha nas bordas: base fraca + o batimento.
        float a = geral * (0.35f + 0.65f * pulso);
        float raio = (float) Math.hypot(w / 2f, h / 2f);
        paint.setShader(new RadialGradient(w / 2f, h / 2f, raio,
                new int[]{Color.TRANSPARENT, Color.TRANSPARENT,
                        Color.argb((int) (70 * a), 150, 10, 10), Color.argb((int) (175 * a), 110, 0, 0)},
                new float[]{0f, 0.52f - 0.08f * pulso, 0.82f, 1f}, Shader.TileMode.CLAMP));
        canvas.drawRect(0, 0, w, h, paint);
        paint.setShader(null);

        // Ondas saindo da vida do herói a cada batida forte.
        if (orbe != null) {
            float base = Math.max(orbe[2], orbe[3]) * 0.5f;
            for (int i = 0; i < BATIDAS_MS.length; i += 2) {
                float d = (t - BATIDAS_MS[i]) / 520f;
                if (d < 0f || d > 1f) continue;
                float r = base * (0.9f + 1.6f * d);
                linha.setStrokeWidth((5f - 3.5f * d) * dp);
                linha.setColor(Color.argb((int) (190 * (1f - d) * geral), 255, 70, 50));
                canvas.drawCircle(orbe[0], orbe[1], r, linha);
            }
            aditivo.setShader(new RadialGradient(orbe[0], orbe[1], base * 1.6f,
                    new int[]{Color.argb((int) (110 * pulso * geral), 255, 60, 40), Color.TRANSPARENT},
                    null, Shader.TileMode.CLAMP));
            canvas.drawCircle(orbe[0], orbe[1], base * 1.6f, aditivo);
            aditivo.setShader(null);
        }

        // Cartas da mão: contorno vermelho que treme junto com o pulso.
        if (cartas != null) {
            float tremor = (1.2f + 2.4f * pulso) * dp;
            for (float[] c : cartas) {
                float jx = (random.nextFloat() - 0.5f) * tremor;
                float jy = (random.nextFloat() - 0.5f) * tremor;
                canvas.save();
                canvas.translate(c[0] + jx, c[1] + jy);
                canvas.rotate(c[4]);
                float hw = c[2] / 2f + 2f * dp, hh = c[3] / 2f + 2f * dp;
                rect.set(-hw, -hh, hw, hh);
                float raioCanto = 6f * dp;
                // Brilho largo e fraco + traço fino e forte.
                linha.setStrokeWidth((7f + 5f * pulso) * dp);
                linha.setColor(Color.argb((int) (60 * geral * (0.5f + pulso)), 255, 40, 30));
                canvas.drawRoundRect(rect, raioCanto, raioCanto, linha);
                linha.setStrokeWidth(2.2f * dp);
                linha.setColor(Color.argb((int) (220 * geral * (0.45f + 0.55f * pulso)), 255, 90, 60));
                canvas.drawRoundRect(rect, raioCanto, raioCanto, linha);
                canvas.restore();
            }
        }
        postInvalidateOnAnimation();
    }

    private void terminar() {
        if (onFim != null) {
            Runnable r = onFim;
            onFim = null;
            r.run();
        }
        if (removendo) return;
        removendo = true;
        post(() -> {
            if (getParent() instanceof android.view.ViewGroup) {
                ((android.view.ViewGroup) getParent()).removeView(this);
            }
        });
    }

    @Override
    protected void onDetachedFromWindow() {
        super.onDetachedFromWindow();
        if (onFim != null) {
            Runnable r = onFim;
            onFim = null;
            r.run();
        }
    }
}
