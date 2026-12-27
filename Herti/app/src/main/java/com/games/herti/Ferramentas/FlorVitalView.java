package com.games.herti.Ferramentas;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.PorterDuff;
import android.graphics.PorterDuffXfermode;
import android.graphics.RadialGradient;
import android.graphics.RectF;
import android.graphics.Shader;
import android.graphics.Typeface;
import android.os.SystemClock;
import android.view.View;

import com.games.herti.R;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/**
 * Flor Vital (belia_b): a flor da carta desabrocha sobre a vida do herói e cura; depois fica pequena
 * presa à orbe de vida mostrando quantas curas ainda faltam (uma no fim de cada turno).
 */
public class FlorVitalView extends View {

    private static final long BROTA_MS = 420L;   // a cura acontece aqui
    private static final long FLORESCER_MS = 950L;

    private final float dp;
    private final Random random = new Random();
    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG);
    private final Paint paintAditivo = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint paintTexto = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF rect = new RectF();
    private final Bitmap flor;

    private final float cx, cy, orbe;   // centro e tamanho da orbe de vida
    private int restantes;
    private long florescerDesdeMs = -1L;
    private boolean florescerGrande;
    private Runnable onCura;
    private long ultimoFrameMs = -1L;
    private final List<float[]> particulas = new ArrayList<>(); // x, y, vx, vy, vida, vidaMax, tam, cor, giro, rot, tipo

    public FlorVitalView(Context context, float cx, float cy, float orbe) {
        super(context);
        this.dp = context.getResources().getDisplayMetrics().density;
        this.cx = cx;
        this.cy = cy;
        this.orbe = orbe;
        Bitmap b = null;
        try {
            BitmapFactory.Options o = new BitmapFactory.Options();
            o.inScaled = false;
            b = BitmapFactory.decodeResource(context.getResources(), R.drawable.flor, o);
        } catch (OutOfMemoryError | RuntimeException ignored) {
        }
        flor = b;
        setClickable(false);
        setFocusable(false);
        setWillNotDraw(false);
        paintAditivo.setXfermode(new PorterDuffXfermode(PorterDuff.Mode.ADD));
        paintTexto.setTextAlign(Paint.Align.CENTER);
        paintTexto.setTypeface(Typeface.DEFAULT_BOLD);
    }

    public void setRestantes(int n) {
        restantes = Math.max(0, n);
        postInvalidateOnAnimation();
    }

    /** A flor desabrocha sobre a orbe; {@code onCura} roda no auge. */
    public void florescer(boolean grande, Runnable onCura) {
        if (this.onCura != null) {
            this.onCura.run();   // uma cura anterior ainda não entregue
        }
        this.onCura = onCura;
        florescerGrande = grande;
        florescerDesdeMs = SystemClock.uptimeMillis();
        postInvalidateOnAnimation();
    }

    @Override
    protected void onDraw(Canvas canvas) {
        long agora = SystemClock.uptimeMillis();
        if (ultimoFrameMs < 0) ultimoFrameMs = agora;
        float dt = Math.min(0.05f, (agora - ultimoFrameMs) / 1000f);
        ultimoFrameMs = agora;

        float seloX = cx + orbe * 0.42f, seloY = cy - orbe * 0.42f;
        float seloTam = orbe * 0.42f;
        boolean animando = florescerDesdeMs >= 0;

        if (animando) {
            long t = agora - florescerDesdeMs;
            float grande = florescerGrande ? 1.55f : 1.05f;
            float x, y, tam, rot, alpha = 1f;
            if (t < BROTA_MS) {
                float f = t / (float) BROTA_MS;
                float e = (float) (Math.sin(f * Math.PI * 0.5) * (1f + 0.18f * Math.sin(f * Math.PI)));
                x = cx;
                y = cy - orbe * 0.15f * e;
                tam = orbe * grande * e;
                rot = -90f * (1f - e);
                // Brilho verde crescendo.
                anel(canvas, cx, cy, orbe * (0.6f + 0.8f * e), (int) (120 * e));
                if (random.nextFloat() < 0.8f) brilhoSubindo();
            } else {
                if (onCura != null) {
                    Runnable r = onCura;
                    onCura = null;
                    r.run();
                    explosaoPetalas();
                }
                float f = Math.min(1f, (t - BROTA_MS) / (float) (FLORESCER_MS - BROTA_MS));
                float e = f * f * (3f - 2f * f);
                float hold = Math.min(1f, f * 2.5f);  // fica um instante cheia antes de encolher
                float k = Math.max(0f, (f - 0.35f) / 0.65f);
                k = k * k * (3f - 2f * k);
                x = cx + (seloX - cx) * k;
                y = cy - orbe * 0.15f + (seloY - (cy - orbe * 0.15f)) * k;
                tam = orbe * grande + (seloTam - orbe * grande) * k;
                rot = 25f * e;
                anel(canvas, cx, cy, orbe * 1.4f, (int) (120 * (1f - hold * 0.8f) * (1f - k)));
                if (restantes <= 0) alpha = 1f - k;
                if (f >= 1f) {
                    florescerDesdeMs = -1L;
                }
            }
            desenharFlor(canvas, x, y, tam, rot, alpha);
        } else if (restantes > 0) {
            float balanco = (float) Math.sin(agora / 1000f * 2.2f) * 8f;
            desenharFlor(canvas, seloX, seloY, seloTam, balanco, 1f);
        }

        if (restantes > 0 && !animando) {
            // Contador de curas restantes.
            float r = seloTam * 0.28f;
            float bx = seloX + seloTam * 0.34f, by = seloY + seloTam * 0.34f;
            paint.setColor(Color.rgb(28, 90, 40));
            canvas.drawCircle(bx, by, r, paint);
            paint.setColor(Color.rgb(140, 235, 120));
            paint.setStyle(Paint.Style.STROKE);
            paint.setStrokeWidth(1.2f * dp);
            canvas.drawCircle(bx, by, r, paint);
            paint.setStyle(Paint.Style.FILL);
            paintTexto.setColor(Color.WHITE);
            paintTexto.setTextSize(r * 1.45f);
            canvas.drawText(String.valueOf(restantes), bx, by + r * 0.5f, paintTexto);
        }

        atualizarParticulas(canvas, dt);

        if (!animando && restantes <= 0 && particulas.isEmpty()) {
            removerDepoisDoDesenho();
            return;
        }
        postInvalidateOnAnimation();
    }

    private void anel(Canvas canvas, float x, float y, float r, int a) {
        if (a <= 0) return;
        paintAditivo.setShader(new RadialGradient(x, y, r,
                new int[]{Color.argb(a, 120, 255, 140), Color.argb(a / 3, 40, 170, 70), Color.TRANSPARENT},
                new float[]{0f, 0.55f, 1f}, Shader.TileMode.CLAMP));
        canvas.drawCircle(x, y, r, paintAditivo);
        paintAditivo.setShader(null);
    }

    private void desenharFlor(Canvas canvas, float x, float y, float tam, float rot, float alpha) {
        if (tam <= 0.5f || alpha <= 0f) return;
        canvas.save();
        canvas.rotate(rot, x, y);
        rect.set(x - tam / 2f, y - tam / 2f, x + tam / 2f, y + tam / 2f);
        if (flor != null) {
            paint.setAlpha((int) (255 * alpha));
            canvas.drawBitmap(flor, null, rect, paint);
            paint.setAlpha(255);
        } else {
            paint.setColor(Color.argb((int) (255 * alpha), 240, 90, 150));
            canvas.drawCircle(x, y, tam / 2f, paint);
        }
        canvas.restore();
    }

    private void brilhoSubindo() {
        float ang = (float) (random.nextFloat() * Math.PI * 2);
        float r = orbe * (0.3f + random.nextFloat() * 0.5f);
        adicionar(cx + (float) Math.cos(ang) * r, cy + (float) Math.sin(ang) * r,
                (random.nextFloat() - 0.5f) * 20f * dp, -(40f + random.nextFloat() * 60f) * dp,
                0.6f + random.nextFloat() * 0.4f, (2f + random.nextFloat() * 2f) * dp,
                random.nextFloat() < 0.7f ? Color.rgb(150, 255, 150) : Color.rgb(255, 240, 160), 0);
    }

    private void explosaoPetalas() {
        for (int i = 0; i < 14; i++) {
            float ang = (float) (random.nextFloat() * Math.PI * 2);
            float vel = (70f + random.nextFloat() * 120f) * dp;
            adicionar(cx, cy - orbe * 0.15f, (float) Math.cos(ang) * vel, (float) Math.sin(ang) * vel - 40f * dp,
                    0.8f + random.nextFloat() * 0.5f, (4f + random.nextFloat() * 3f) * dp,
                    random.nextBoolean() ? Color.rgb(255, 120, 175) : Color.rgb(255, 170, 205), 1);
        }
        for (int i = 0; i < 16; i++) brilhoSubindo();
    }

    private void adicionar(float x, float y, float vx, float vy, float vida, float tam, int cor, int tipo) {
        if (particulas.size() > 120) return;
        particulas.add(new float[]{x, y, vx, vy, vida, vida, tam, cor, (random.nextFloat() - 0.5f) * 400f,
                random.nextFloat() * 360f, tipo});
    }

    private void atualizarParticulas(Canvas canvas, float dt) {
        for (int i = particulas.size() - 1; i >= 0; i--) {
            float[] p = particulas.get(i);
            p[4] -= dt;
            if (p[4] <= 0f) {
                particulas.remove(i);
                continue;
            }
            p[0] += p[2] * dt;
            p[1] += p[3] * dt;
            p[9] += p[8] * dt;
            float a = p[4] / p[5];
            int cor = (int) p[7];
            if (p[10] == 1f) {
                // Pétala: cai balançando.
                p[2] *= 0.94f;
                p[3] = p[3] * 0.94f + 90f * dp * dt;
                canvas.save();
                canvas.rotate(p[9], p[0], p[1]);
                rect.set(p[0] - p[6], p[1] - p[6] * 0.45f, p[0] + p[6], p[1] + p[6] * 0.45f);
                paint.setColor(Color.argb((int) (235 * a), Color.red(cor), Color.green(cor), Color.blue(cor)));
                canvas.drawOval(rect, paint);
                canvas.restore();
            } else {
                paintAditivo.setColor(Color.argb((int) (230 * a), Color.red(cor), Color.green(cor), Color.blue(cor)));
                canvas.drawCircle(p[0], p[1], p[6] * (0.5f + 0.5f * a), paintAditivo);
            }
        }
    }

    private boolean removendo;

    /** Tirar a view do pai dentro do onDraw derruba o app: remove no próximo ciclo. */
    private void removerDepoisDoDesenho() {
        if (removendo) return;
        removendo = true;
        post(() -> {
            removendo = false;
            // Uma nova flor pode ter sido plantada nesse meio-tempo: aí a view continua.
            if (restantes > 0 || florescerDesdeMs >= 0) {
                return;
            }
            if (getParent() instanceof android.view.ViewGroup) {
                ((android.view.ViewGroup) getParent()).removeView(this);
            }
        });
    }
}
