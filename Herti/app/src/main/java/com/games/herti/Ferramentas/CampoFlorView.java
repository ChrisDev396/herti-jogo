package com.games.herti.Ferramentas;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.PorterDuff;
import android.graphics.PorterDuffXfermode;
import android.graphics.RadialGradient;
import android.graphics.RectF;
import android.graphics.Shader;
import android.os.SystemClock;
import android.view.View;

import com.games.herti.R;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/**
 * Flor Vital (belia_b): enquanto ativa, um campo de mato fantasma (fios translúcidos verde-menta,
 * com luz somada, como o mel da Colmeia) cresce sobre a barra do jogador, atrás da HUD, com névoa
 * verde e espíritos subindo. Algumas flores (asset {@code flor}) desabrocham no mato e respiram com
 * um halo rosa. Cada cura com bônus solta luzes e pétalas que sobem até a vida ({@link #bencao}).
 * No fim do turno o mato se desfaz ({@link #desativar}).
 */
public class CampoFlorView extends View {

    private static final long FORMAR_MS = 750L;
    private static final long SUMIR_MS = 560L;
    private static final long BENCAO_MS = 780L;

    private final float dp;
    private final Random random = new Random();
    private final View faixa;
    private final Bitmap flor;
    private Runnable onPronto;

    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint paintAditivo = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint paintLinha = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint paintFlor = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG);
    private final Path path = new Path();
    private final RectF rect = new RectF();

    private long inicioMs = -1L;
    private long sumirDesdeMs = -1L;
    private long ultimoFrameMs = -1L;
    private float reforco;
    private int larguraCriada = -1;
    private boolean removendo;

    private final List<Fio> fundo = new ArrayList<>();
    private final List<Fio> frente = new ArrayList<>();
    private final List<Flor> flores = new ArrayList<>();
    private final List<Nevoa> nevoas = new ArrayList<>();
    private final List<Espirito> espiritos = new ArrayList<>();
    private final List<Particula> particulas = new ArrayList<>();
    private final List<Brilho> brilhos = new ArrayList<>();

    /** Fio de mato: curva fina que afina até a ponta. */
    private static final class Fio {
        float x, alt, larg, curva, fase, vel;
        long atrasoMs;
    }

    private static final class Flor {
        float x, tam, fase, inclinacao;
        long atrasoMs;
    }

    private static final class Nevoa {
        float x, raio, vel, fase;
    }

    private static final class Espirito {
        float x, y, vx, vy, fase, tam;
    }

    private static final class Particula {
        float ox, oy, cx, cy, ax, ay, rot, giro, tam;
        long saidaMs;
        boolean petala;
    }

    private static final class Brilho {
        float x, y;
        long inicioMs;
    }

    public CampoFlorView(Context context, View principal, View faixa, Runnable onPronto) {
        super(context);
        this.dp = context.getResources().getDisplayMetrics().density;
        this.faixa = faixa;
        this.onPronto = onPronto;
        Bitmap b = null;
        try {
            BitmapFactory.Options o = new BitmapFactory.Options();
            o.inScaled = false;
            o.inSampleSize = 2;   // 250px bastam para flores pequenas
            b = BitmapFactory.decodeResource(context.getResources(), R.drawable.flor, o);
        } catch (OutOfMemoryError | RuntimeException ignored) {
        }
        flor = b;
        setClickable(false);
        setFocusable(false);
        setWillNotDraw(false);
        paintAditivo.setXfermode(new PorterDuffXfermode(PorterDuff.Mode.ADD));
        paintLinha.setStyle(Paint.Style.STROKE);
        paintLinha.setStrokeCap(Paint.Cap.ROUND);
        paintLinha.setXfermode(new PorterDuffXfermode(PorterDuff.Mode.ADD));
    }

    public boolean sumindo() {
        return sumirDesdeMs >= 0;
    }

    /** Outra Flor jogada com o campo já ativo: o brilho pulsa e sobem mais espíritos. */
    public void reforcar() {
        reforco = 1f;
        for (int i = 0; i < 6; i++) espiritos.add(novoEspirito(getWidth(), baseY(), true));
        postInvalidateOnAnimation();
    }

    /** Bônus de cura: luzes e pétalas saem do mato perto de (x, y) e sobem até a vida. */
    public void bencao(float x, float y) {
        float base = baseY();
        long agora = SystemClock.uptimeMillis();
        for (int i = 0; i < 14; i++) {
            Particula p = new Particula();
            p.ox = x + (random.nextFloat() - 0.5f) * 180f * dp;
            p.oy = base - (6f + random.nextFloat() * 26f) * dp;
            p.ax = x + (random.nextFloat() - 0.5f) * 14f * dp;
            p.ay = y + (random.nextFloat() - 0.5f) * 14f * dp;
            p.cx = (p.ox + p.ax) / 2f + (random.nextFloat() - 0.5f) * 90f * dp;
            p.cy = Math.min(p.oy, p.ay) - (30f + random.nextFloat() * 50f) * dp;
            p.saidaMs = agora + i * 30L;
            p.rot = random.nextFloat() * 360f;
            p.giro = (random.nextFloat() - 0.5f) * 540f;
            p.tam = (3.5f + random.nextFloat() * 3f) * dp;
            p.petala = random.nextFloat() < 0.4f;
            particulas.add(p);
        }
        Brilho b = new Brilho();
        b.x = x;
        b.y = y;
        b.inicioMs = agora + 540L;
        brilhos.add(b);
        reforco = Math.max(reforco, 0.7f);
        postInvalidateOnAnimation();
    }

    /** Fim do turno: o mato se desfaz em névoa e a view sai. */
    public void desativar() {
        if (sumirDesdeMs >= 0) return;
        sumirDesdeMs = SystemClock.uptimeMillis();
        postInvalidateOnAnimation();
    }

    @Override
    protected void onDetachedFromWindow() {
        // Nunca deixa o jogo esperando a animação de entrada.
        if (onPronto != null) {
            Runnable r = onPronto;
            onPronto = null;
            r.run();
        }
        super.onDetachedFromWindow();
    }

    /** Borda de cima da faixa da HUD, em coordenadas desta view. */
    private float baseY() {
        if (faixa != null && faixa.isAttachedToWindow() && faixa.getHeight() > 0) {
            int[] a = new int[2];
            int[] b = new int[2];
            faixa.getLocationOnScreen(a);
            getLocationOnScreen(b);
            return a[1] - b[1];
        }
        return getHeight() * 0.74f;
    }

    // ---------------------------------------------------------------- criação

    private void criar(int w) {
        larguraCriada = w;
        fundo.clear();
        frente.clear();
        flores.clear();
        nevoas.clear();
        espiritos.clear();
        int nFundo = Math.max(28, Math.round(w / (6f * dp)));
        for (int i = 0; i < nFundo; i++) fundo.add(novoFio(w * (i + random.nextFloat()) / nFundo, 18f, 46f));
        int nFrente = Math.max(20, Math.round(w / (9f * dp)));
        for (int i = 0; i < nFrente; i++) frente.add(novoFio(w * (i + random.nextFloat()) / nFrente, 10f, 30f));
        // Poucas flores, espalhadas (longe do meio, onde fica a vida).
        float[] posicoes = {0.1f, 0.27f, 0.73f, 0.9f};
        for (float pos : posicoes) {
            Flor f = new Flor();
            f.x = w * (pos + (random.nextFloat() - 0.5f) * 0.06f);
            f.tam = (24f + random.nextFloat() * 8f) * dp;
            f.fase = random.nextFloat() * 6.28f;
            f.inclinacao = (random.nextFloat() - 0.5f) * 24f;
            f.atrasoMs = 220L + (long) (random.nextFloat() * 300f);
            flores.add(f);
        }
        int nNevoa = Math.max(4, Math.round(w / (90f * dp)));
        for (int i = 0; i < nNevoa; i++) {
            Nevoa n = new Nevoa();
            n.x = w * (i + random.nextFloat()) / nNevoa;
            n.raio = (50f + random.nextFloat() * 40f) * dp;
            n.vel = (random.nextBoolean() ? 1f : -1f) * (6f + random.nextFloat() * 8f) * dp;
            n.fase = random.nextFloat() * 6.28f;
            nevoas.add(n);
        }
        float base = baseY();
        for (int i = 0; i < 12; i++) espiritos.add(novoEspirito(w, base, false));
    }

    private Fio novoFio(float x, float altMin, float altMax) {
        Fio f = new Fio();
        f.x = x;
        f.alt = (altMin + random.nextFloat() * (altMax - altMin)) * dp;
        f.larg = (2f + random.nextFloat() * 2.5f) * dp;
        f.curva = (random.nextFloat() - 0.5f) * 0.9f;
        f.fase = random.nextFloat() * 6.28f;
        f.vel = 0.7f + random.nextFloat() * 0.7f;
        f.atrasoMs = (long) (random.nextFloat() * 340f);
        return f;
    }

    private Espirito novoEspirito(int w, float base, boolean perto) {
        Espirito e = new Espirito();
        e.x = random.nextFloat() * w;
        e.y = base - (perto ? 6f : 6f + random.nextFloat() * 70f) * dp;
        e.vx = (random.nextFloat() - 0.5f) * 10f * dp;
        e.vy = -(6f + random.nextFloat() * 12f) * dp;
        e.fase = random.nextFloat() * 6.28f;
        e.tam = (1.4f + random.nextFloat() * 1.8f) * dp;
        return e;
    }

    // ---------------------------------------------------------------- desenho

    @Override
    protected void onDraw(Canvas canvas) {
        long agora = SystemClock.uptimeMillis();
        if (inicioMs < 0) {
            inicioMs = agora;
            ultimoFrameMs = agora;
        }
        int w = getWidth();
        if (w <= 0) return;
        if (larguraCriada != w) criar(w);
        long t = agora - inicioMs;
        float dt = Math.min(0.05f, (agora - ultimoFrameMs) / 1000f);
        ultimoFrameMs = agora;
        reforco = Math.max(0f, reforco - dt * 1.3f);

        if (onPronto != null && t >= FORMAR_MS) {
            Runnable r = onPronto;
            onPronto = null;
            r.run();
        }

        float presenca = 1f;
        if (sumirDesdeMs >= 0) {
            float f = Math.min(1f, (agora - sumirDesdeMs) / (float) SUMIR_MS);
            presenca = 1f - f * f;
            if (f >= 1f) {
                removerDepoisDoDesenho();
                return;
            }
        }

        float base = baseY();
        float tempo = t / 1000f;
        desenharBrilho(canvas, w, base, tempo, t, presenca);
        desenharNevoa(canvas, w, base, tempo, dt, t, presenca);
        desenharFios(canvas, fundo, base, tempo, t, presenca, 0.55f);
        desenharFlores(canvas, base, tempo, t, presenca);
        desenharFios(canvas, frente, base, tempo, t, presenca, 1f);
        desenharEspiritos(canvas, w, base, tempo, dt, presenca);
        desenharParticulas(canvas, agora);
        desenharBrilhosCura(canvas, agora);
        postInvalidateOnAnimation();
    }

    private float crescer(long t, long atraso) {
        float f = Math.max(0f, Math.min(1f, (t - atraso) / (float) (FORMAR_MS - 150L)));
        return 1f - (1f - f) * (1f - f);
    }

    /** Luz verde fria subindo da barra, respirando devagar (como o brilho âmbar do mel). */
    private void desenharBrilho(Canvas canvas, int w, float base, float tempo, long t, float presenca) {
        float entra = Math.min(1f, t / (float) FORMAR_MS);
        float pulso = 0.5f + 0.5f * (float) Math.sin(tempo * 1.1f);
        float a = entra * presenca;
        if (a <= 0f) return;
        float alt = 80f * dp;
        int alfa = (int) ((30 + 14 * pulso + 45 * reforco) * a);
        paintAditivo.setShader(new LinearGradient(0, base, 0, base - alt,
                new int[]{Color.argb(alfa, 70, 220, 140), Color.argb(alfa / 3, 40, 160, 110), Color.TRANSPARENT},
                new float[]{0f, 0.4f, 1f}, Shader.TileMode.CLAMP));
        canvas.drawRect(0, base - alt, w, base, paintAditivo);
        // Filete de luz na borda da barra.
        paintAditivo.setShader(new LinearGradient(0, base - 3f * dp, 0, base + 1f * dp,
                Color.TRANSPARENT, Color.argb((int) (90 * a), 150, 255, 190), Shader.TileMode.CLAMP));
        canvas.drawRect(0, base - 3f * dp, w, base + 1f * dp, paintAditivo);
        paintAditivo.setShader(null);
    }

    /** Bolsões de névoa verde rolando devagar sobre a barra. */
    private void desenharNevoa(Canvas canvas, int w, float base, float tempo, float dt, long t, float presenca) {
        float a = Math.min(1f, t / (float) FORMAR_MS) * presenca;
        if (a <= 0f) return;
        for (Nevoa n : nevoas) {
            n.x += n.vel * dt;
            if (n.x < -n.raio) n.x = w + n.raio;
            if (n.x > w + n.raio) n.x = -n.raio;
            float cy = base - n.raio * 0.15f + (float) Math.sin(tempo * 0.6f + n.fase) * 4f * dp;
            int alfa = (int) (26 * a * (0.7f + 0.3f * (float) Math.sin(tempo * 0.9f + n.fase)));
            paintAditivo.setShader(new RadialGradient(n.x, cy, n.raio,
                    new int[]{Color.argb(alfa, 120, 230, 170), Color.argb(alfa / 3, 70, 180, 130), Color.TRANSPARENT},
                    new float[]{0f, 0.5f, 1f}, Shader.TileMode.CLAMP));
            canvas.save();
            canvas.scale(1.6f, 0.55f, n.x, cy);
            canvas.drawCircle(n.x, cy, n.raio, paintAditivo);
            canvas.restore();
        }
        paintAditivo.setShader(null);
    }

    /**
     * Fios de mato fantasma: corpo translúcido que some na raiz e acende perto da ponta, com um
     * contorno de luz somada por cima.
     */
    private void desenharFios(Canvas canvas, List<Fio> fios, float base, float tempo, long t,
                              float presenca, float intensidade) {
        for (Fio f : fios) {
            float cresce = crescer(t, f.atrasoMs) * presenca;
            if (cresce <= 0.01f) continue;
            float alt = f.alt * cresce;
            float balanco = (float) Math.sin(tempo * f.vel + f.fase + f.x * 0.008f) * alt * 0.16f;
            float pontaX = f.x + f.curva * alt + balanco;
            float pontaY = base - alt;
            float meia = f.larg / 2f;
            float raizY = base + 3f * dp;
            float ctrlX = f.x + (pontaX - f.x) * 0.25f;
            float ctrlY = base - alt * 0.55f;
            path.reset();
            path.moveTo(f.x - meia, raizY);
            path.quadTo(ctrlX - meia * 0.5f, ctrlY, pontaX, pontaY);
            path.quadTo(ctrlX + meia * 0.5f, ctrlY, f.x + meia, raizY);
            path.close();
            int aCorpo = (int) (150 * intensidade * presenca);
            paint.setShader(new LinearGradient(0, raizY, 0, pontaY,
                    new int[]{Color.argb(0, 60, 170, 120), Color.argb(aCorpo / 2, 80, 200, 140),
                            Color.argb(aCorpo, 170, 255, 205)},
                    new float[]{0f, 0.45f, 1f}, Shader.TileMode.CLAMP));
            canvas.drawPath(path, paint);
            // Contorno de luz (somado), mais forte perto da ponta.
            path.reset();
            path.moveTo(f.x, raizY);
            path.quadTo(ctrlX, ctrlY, pontaX, pontaY);
            int aLuz = (int) ((70 + 60 * reforco) * intensidade * presenca);
            paintLinha.setStrokeWidth(Math.max(1f, 0.9f * dp));
            paintLinha.setShader(new LinearGradient(0, raizY, 0, pontaY,
                    Color.argb(0, 120, 255, 180), Color.argb(Math.min(255, aLuz), 200, 255, 220), Shader.TileMode.CLAMP));
            canvas.drawPath(path, paintLinha);
        }
        paint.setShader(null);
        paintLinha.setShader(null);
    }

    /** Flores do asset: desabrocham, ficam no lugar e respiram com um halo rosa. */
    private void desenharFlores(Canvas canvas, float base, float tempo, long t, float presenca) {
        if (flor == null) return;
        for (Flor f : flores) {
            float abre = crescer(t, f.atrasoMs);
            float esc = abre * (1f - (1f - presenca) * 0.6f);
            if (esc <= 0.02f) continue;
            float respira = 1f + 0.04f * (float) Math.sin(tempo * 1.6f + f.fase);
            float tam = f.tam * esc * respira;
            float cy = base - f.tam * 0.55f + (float) Math.sin(tempo * 1.1f + f.fase) * 1.5f * dp;
            float a = presenca * Math.min(1f, abre * 1.3f);
            // Halo rosa.
            float raioHalo = tam * 1.05f;
            int aHalo = (int) ((40 + 20 * (float) Math.sin(tempo * 1.6f + f.fase) + 40 * reforco) * a);
            paintAditivo.setShader(new RadialGradient(f.x, cy, raioHalo,
                    new int[]{Color.argb(aHalo, 255, 110, 180), Color.argb(aHalo / 3, 200, 80, 160), Color.TRANSPARENT},
                    new float[]{0f, 0.45f, 1f}, Shader.TileMode.CLAMP));
            canvas.drawCircle(f.x, cy, raioHalo, paintAditivo);
            paintAditivo.setShader(null);
            canvas.save();
            canvas.rotate(f.inclinacao + (float) Math.sin(tempo * 0.9f + f.fase) * 4f, f.x, cy);
            rect.set(f.x - tam / 2f, cy - tam / 2f, f.x + tam / 2f, cy + tam / 2f);
            paintFlor.setAlpha(Math.round(225 * a));
            canvas.drawBitmap(flor, null, rect, paintFlor);
            canvas.restore();
        }
    }

    /** Espíritos: luzinhas verde-claras subindo devagar e piscando. */
    private void desenharEspiritos(Canvas canvas, int w, float base, float tempo, float dt, float presenca) {
        float teto = base - 100f * dp;
        for (int i = espiritos.size() - 1; i >= 0; i--) {
            Espirito e = espiritos.get(i);
            e.x += (e.vx + (float) Math.sin(tempo * 1.5f + e.fase) * 8f * dp) * dt;
            e.y += e.vy * dt;
            if (e.y < teto || e.x < -10f * dp || e.x > w + 10f * dp) {
                if (espiritos.size() > 12) {
                    espiritos.remove(i);
                    continue;
                }
                Espirito novo = novoEspirito(w, base, true);
                e.x = novo.x;
                e.y = novo.y;
                e.vx = novo.vx;
                e.vy = novo.vy;
            }
            float pisca = 0.55f + 0.45f * (float) Math.sin(tempo * 3.4f + e.fase * 3f);
            float altura = Math.max(0f, Math.min(1f, (base - e.y) / (100f * dp)));
            float a = presenca * pisca * (1f - altura);
            if (a <= 0.02f) continue;
            float raio = e.tam * 3.2f;
            paintAditivo.setShader(new RadialGradient(e.x, e.y, raio,
                    new int[]{Color.argb((int) (190 * a), 210, 255, 225), Color.argb((int) (50 * a), 100, 220, 150),
                            Color.TRANSPARENT}, new float[]{0f, 0.35f, 1f}, Shader.TileMode.CLAMP));
            canvas.drawCircle(e.x, e.y, raio, paintAditivo);
        }
        paintAditivo.setShader(null);
    }

    private void desenharParticulas(Canvas canvas, long agora) {
        for (int i = particulas.size() - 1; i >= 0; i--) {
            Particula p = particulas.get(i);
            if (agora < p.saidaMs) continue;
            float f = (agora - p.saidaMs) / (float) BENCAO_MS;
            if (f >= 1f) {
                particulas.remove(i);
                continue;
            }
            float e = f < 0.5f ? 2f * f * f : 1f - (float) Math.pow(-2f * f + 2f, 2) / 2f;
            float u = 1f - e;
            float x = u * u * p.ox + 2f * u * e * p.cx + e * e * p.ax;
            float y = u * u * p.oy + 2f * u * e * p.cy + e * e * p.ay;
            float a = f < 0.15f ? f / 0.15f : (f > 0.85f ? (1f - f) / 0.15f : 1f);
            float tam = p.tam * (1f - 0.4f * e);
            if (p.petala && flor != null) {
                // Pétala: a própria flor bem pequena, translúcida, girando.
                canvas.save();
                canvas.rotate(p.rot + p.giro * f, x, y);
                rect.set(x - tam * 1.3f, y - tam * 1.3f, x + tam * 1.3f, y + tam * 1.3f);
                paintFlor.setAlpha(Math.round(200 * a));
                canvas.drawBitmap(flor, null, rect, paintFlor);
                canvas.restore();
            } else {
                // Luz de espírito com rastro.
                paintAditivo.setShader(new RadialGradient(x, y, tam * 2.6f,
                        new int[]{Color.argb((int) (220 * a), 220, 255, 230), Color.argb((int) (70 * a), 110, 230, 160),
                                Color.TRANSPARENT}, new float[]{0f, 0.35f, 1f}, Shader.TileMode.CLAMP));
                canvas.drawCircle(x, y, tam * 2.6f, paintAditivo);
                paintAditivo.setShader(null);
            }
        }
    }

    private void desenharBrilhosCura(Canvas canvas, long agora) {
        for (int i = brilhos.size() - 1; i >= 0; i--) {
            Brilho b = brilhos.get(i);
            if (agora < b.inicioMs) continue;
            float f = (agora - b.inicioMs) / 520f;
            if (f >= 1f) {
                brilhos.remove(i);
                continue;
            }
            float raio = (18f + 36f * f) * dp;
            int a = (int) (160 * (1f - f));
            paintAditivo.setShader(new RadialGradient(b.x, b.y, raio,
                    new int[]{Color.argb(a, 180, 255, 210), Color.argb(a / 3, 80, 210, 140), Color.TRANSPARENT},
                    new float[]{0f, 0.5f, 1f}, Shader.TileMode.CLAMP));
            canvas.drawCircle(b.x, b.y, raio, paintAditivo);
        }
        paintAditivo.setShader(null);
    }

    /** Tirar a view do pai dentro do onDraw derruba o app: remove no próximo ciclo. */
    private void removerDepoisDoDesenho() {
        if (removendo) return;
        removendo = true;
        post(() -> {
            if (getParent() instanceof android.view.ViewGroup) {
                ((android.view.ViewGroup) getParent()).removeView(this);
            }
        });
    }
}
