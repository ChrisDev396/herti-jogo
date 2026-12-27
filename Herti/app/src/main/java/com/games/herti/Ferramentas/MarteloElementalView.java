package com.games.herti.Ferramentas;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.PorterDuff;
import android.graphics.PorterDuffXfermode;
import android.graphics.RadialGradient;
import android.graphics.Shader;
import android.os.SystemClock;
import android.view.View;
import android.view.ViewGroup;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/**
 * Animações de dano dos martelos elementais, em Canvas (sem assets):
 * <ul>
 *   <li>{@link #TOXICO} (toxico): um glóbulo de veneno denso voa da origem até o alvo, pingando;
 *   ao bater ele estoura em gotas e névoa corrosiva ({@code aoImpacto}) e respingos em arco caem
 *   nas outras unidades ({@code aoSecundario}). A névoa fica um pouco borbulhando e some.</li>
 * </ul>
 * Alvos: x, y, largura, altura de cada carta; o primeiro é o alvo principal. Os eventos sempre
 * disparam, mesmo se a view sair antes da hora.
 */
public class MarteloElementalView extends View {

    public static final int TOXICO = 2;
    public static final int SELO = 3;

    public interface Eventos {
        void aoImpacto();

        void aoSecundario();

        void aoFim();
    }

    // Tóxico
    private static final long TOX_VOO = 430L, TOX_RESPINGO_SAI = 180L, TOX_RESPINGO_VOO = 380L, TOX_FIM = 1700L;
    // Selo arcano (Livro Arcano)
    private static final long SELO_DESENHO = 520L, SELO_FECHA = 260L, SELO_FIM = 1250L;
    private static final int VIOLETA = Color.rgb(150, 95, 255);
    private static final int LILAS = Color.rgb(215, 190, 255);
    private static final int MENTA = Color.rgb(150, 255, 195);
    private static final long LIMITE_MS = 4000L;

    private static final int AZUL = Color.rgb(60, 140, 255);
    private static final int CIANO = Color.rgb(140, 220, 255);
    private static final int BRANCO_AZUL = Color.rgb(238, 248, 255);

    private static final int VERDE_FUNDO = Color.rgb(14, 48, 16);
    private static final int VERDE = Color.rgb(70, 170, 40);
    private static final int VERDE_CLARO = Color.rgb(170, 245, 80);
    private static final int AMARELADO = Color.rgb(215, 250, 120);

    private final float dp;
    private final int modo;
    /** Selo (Livro Arcano): brilho e partículas mais contidos, no ritmo das animações tradicionais. */
    private final float fatorBrilho;
    private final float[] alvos;
    private final float origemX, origemY;
    private final Eventos eventos;
    private final Random random = new Random();

    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint aditivo = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint linha = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Path path = new Path();

    private long inicio = -1L, ultimo = -1L;
    private boolean impactou, secundario, terminou, removendo;
    private final List<Particula> particulas = new ArrayList<>();
    private final List<Nevoa> nevoas = new ArrayList<>();

    private static final class Particula {
        float x, y, vx, vy, vida, vidaMax, tam, gravidade;
        int cor;
        boolean gota;     // gota de veneno (alongada na direção do movimento)
        boolean bolha;    // bolha subindo
    }

    private static final class Nevoa {
        float x, y, vx, vy, r, crescimento, vida, vidaMax;
    }

    public MarteloElementalView(Context context, int modo, float[] alvos, float origemX, float origemY,
                                Eventos eventos) {
        super(context);
        this.modo = modo;
        this.fatorBrilho = 1f;
        this.alvos = alvos != null ? alvos : new float[0];
        this.origemX = origemX;
        this.origemY = origemY;
        this.eventos = eventos;
        this.dp = context.getResources().getDisplayMetrics().density;
        aditivo.setXfermode(new PorterDuffXfermode(PorterDuff.Mode.ADD));
        linha.setStyle(Paint.Style.STROKE);
        linha.setStrokeCap(Paint.Cap.ROUND);
        linha.setStrokeJoin(Paint.Join.ROUND);
        setWillNotDraw(false);
        setClickable(false);
        setFocusable(false);
    }

    private int nAlvos() {
        return alvos.length / 4;
    }

    private float ax(int i) { return alvos[i * 4]; }

    private float ay(int i) { return alvos[i * 4 + 1]; }

    private float aw(int i) { return alvos[i * 4 + 2]; }

    private float ah(int i) { return alvos[i * 4 + 3]; }

    // ------------------------------------------------------------------ ciclo

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        long agora = RelogioAnim.agora();
        if (inicio < 0) {
            inicio = agora;
            ultimo = agora;
        }
        long t = agora - inicio;
        float dt = Math.min(0.05f, (agora - ultimo) / 1000f);
        ultimo = agora;
        if (t > LIMITE_MS || nAlvos() == 0) {
            forcarFim();
            return;
        }
        boolean acabou = modo == SELO ? desenharSelo(canvas, t) : desenharToxico(canvas, t, dt);
        atualizarParticulas(canvas, dt);
        if (acabou && particulas.isEmpty()) {
            forcarFim();
            return;
        }
        postInvalidateOnAnimation();
    }

    private void impacto() {
        if (impactou) return;
        impactou = true;
        if (eventos != null) eventos.aoImpacto();
    }

    private void secundario() {
        if (secundario) return;
        secundario = true;
        if (eventos != null) eventos.aoSecundario();
    }

    private void forcarFim() {
        impacto();
        secundario();
        if (!terminou) {
            terminou = true;
            if (eventos != null) eventos.aoFim();
        }
        particulas.clear();
        if (removendo) return;
        removendo = true;
        post(() -> {
            ViewGroup pai = getParent() instanceof ViewGroup ? (ViewGroup) getParent() : null;
            if (pai != null) pai.removeView(this);
        });
    }

    @Override
    protected void onDetachedFromWindow() {
        super.onDetachedFromWindow();
        impacto();
        secundario();
        if (!terminou) {
            terminou = true;
            if (eventos != null) eventos.aoFim();
        }
    }

    // ------------------------------------------------------------------ Selo arcano

    /**
     * Dois anéis finos de runas se desenham em volta do alvo, girando em sentidos opostos; depois se
     * fecham sobre a carta ({@code aoImpacto}: ação removida e dano) e se partem em lascas de luz.
     */
    private boolean desenharSelo(Canvas canvas, long t) {
        float w = getWidth(), h = getHeight();
        float x = ax(0), y = ay(0), larg = aw(0);
        long tFecha = SELO_DESENHO + SELO_FECHA;

        // Sem tom na tela inteira: o selo fica só em volta do alvo.

        float rBase = larg * 0.78f;
        float s = t / 1000f;
        if (t < tFecha) {
            float desenho = suave(t / (float) SELO_DESENHO);
            float fecha = t < SELO_DESENHO ? 0f : suave((t - SELO_DESENHO) / (float) SELO_FECHA);
            float r = rBase * (1f - 0.42f * fecha);
            float brilhoAnel = 0.6f + 0.4f * fecha;
            brilho(canvas, x, y, r * 1.25f, VIOLETA, 0.35f * desenho + 0.4f * fecha);
            anelRunico(canvas, x, y, r, 360f * desenho, s * 40f, 1.4f * dp, VIOLETA, LILAS, brilhoAnel, 18);
            anelRunico(canvas, x, y, r * 0.8f, 360f * desenho, -s * 55f, 1.0f * dp, MENTA, LILAS, brilhoAnel * 0.8f, 12);
            // Fios de energia puxando do anel até o centro da carta enquanto ele fecha.
            if (fecha > 0f) {
                linha.setShader(null);
                linha.setStrokeWidth(1f * dp);
                for (int k = 0; k < 6; k++) {
                    double a = Math.toRadians(k * 60f + s * 55f);
                    float px = x + (float) Math.cos(a) * r, py = y + (float) Math.sin(a) * r;
                    linha.setShader(new LinearGradient(px, py, x, y, comAlpha(LILAS, (int) (170 * fecha)),
                            comAlpha(VIOLETA, 0), Shader.TileMode.CLAMP));
                    canvas.drawLine(px, py, x + (px - x) * (1f - fecha), y + (py - y) * (1f - fecha), linha);
                }
                linha.setShader(null);
            }
            // Partículas subindo devagar de dentro do selo.
            if (random.nextFloat() < 0.2f) {
                float a = random.nextFloat() * 6.283f;
                float d = r * (0.3f + random.nextFloat() * 0.7f);
                Particula p = emitir(x + (float) Math.cos(a) * d, y + (float) Math.sin(a) * d,
                        0f, -(18f + random.nextFloat() * 24f) * dp, 0.5f + random.nextFloat() * 0.4f,
                        (0.8f + random.nextFloat() * 0.8f) * dp, random.nextBoolean() ? LILAS : MENTA);
                p.gravidade = 0f;
            }
            return false;
        }

        if (!impactou) {
            impacto();
            secundario();
            float r = rBase * 0.58f;
            for (int k = 0; k < 10; k++) {
                float a = random.nextFloat() * 6.283f;
                float v = (60f + random.nextFloat() * 120f) * dp;
                Particula p = emitir(x + (float) Math.cos(a) * r, y + (float) Math.sin(a) * r,
                        (float) Math.cos(a) * v, (float) Math.sin(a) * v, 0.3f + random.nextFloat() * 0.35f,
                        (0.8f + random.nextFloat() * 0.9f) * dp, random.nextFloat() < 0.35f ? MENTA : LILAS);
                p.gravidade = 0f;
            }
        }
        float k = Math.min(1f, (t - tFecha) / 650f);
        float clarao = (1f - k) * (1f - k);
        brilho(canvas, x, y, larg * 1.0f, VIOLETA, 0.85f * clarao);
        brilho(canvas, x, y, larg * 0.4f, Color.WHITE, 0.7f * clarao);
        // O selo partido: anel que se abre e desfaz em arcos curtos.
        if (k < 1f) {
            float r = rBase * (0.58f + 0.6f * suave(k));
            linha.setShader(null);
            linha.setStrokeCap(Paint.Cap.BUTT);
            linha.setStrokeWidth(1.4f * dp * (1f - k));
            linha.setColor(comAlpha(LILAS, (int) (220 * (1f - k))));
            for (int q = 0; q < 9; q++) {
                float ini = q * 40f + s * 30f;
                canvas.drawArc(x - r, y - r, x + r, y + r, ini, 40f * (1f - k) * 0.7f, false, linha);
            }
            linha.setStrokeCap(Paint.Cap.ROUND);
        }
        return t >= SELO_FIM;
    }

    /** Anel fino desenhado até {@code varredura} graus, com marcas rúnicas curtas para dentro e para fora. */
    private void anelRunico(Canvas canvas, float x, float y, float r, float varredura, float giro, float espessura,
                            int cor, int corMarca, float intensidade, int marcas) {
        if (varredura <= 0f) return;
        linha.setShader(null);
        linha.setStrokeCap(Paint.Cap.BUTT);
        linha.setStrokeWidth(espessura * 3.2f);
        linha.setColor(comAlpha(cor, (int) (45 * intensidade)));
        canvas.drawArc(x - r, y - r, x + r, y + r, giro, varredura, false, linha);
        linha.setStrokeWidth(espessura);
        linha.setColor(comAlpha(corMarca, (int) (210 * intensidade)));
        canvas.drawArc(x - r, y - r, x + r, y + r, giro, varredura, false, linha);
        // Marcas: traços alternados (um longo para dentro, um curto para fora) e pequenos losangos.
        linha.setStrokeWidth(Math.max(0.8f, espessura * 0.8f));
        for (int i = 0; i < marcas; i++) {
            float angGrau = i * 360f / marcas;
            if (angGrau > varredura) break;
            double a = Math.toRadians(giro + angGrau);
            float cos = (float) Math.cos(a), sin = (float) Math.sin(a);
            float dentro = (i % 2 == 0 ? 7f : 4f) * dp, fora = (i % 3 == 0 ? 4f : 2f) * dp;
            canvas.drawLine(x + cos * (r - dentro), y + sin * (r - dentro), x + cos * (r + fora), y + sin * (r + fora), linha);
            if (i % 3 == 1) {
                float mx = x + cos * (r - 10f * dp), my = y + sin * (r - 10f * dp), m = 1.6f * dp;
                path.reset();
                path.moveTo(mx, my - m);
                path.lineTo(mx + m, my);
                path.lineTo(mx, my + m);
                path.lineTo(mx - m, my);
                path.close();
                paint.setShader(null);
                paint.setColor(comAlpha(corMarca, (int) (200 * intensidade)));
                canvas.drawPath(path, paint);
            }
        }
        linha.setStrokeCap(Paint.Cap.ROUND);
    }

    // ------------------------------------------------------------------ Tóxico

    private boolean desenharToxico(Canvas canvas, long t, float dt) {
        float w = getWidth(), h = getHeight();
        float x0 = ax(0), y0 = ay(0);
        float sx = Float.isNaN(origemX) ? w / 2f : origemX;
        float sy = Float.isNaN(origemY) ? h * 0.85f : origemY;

        // Tom esverdeado e doentio na mesa.
        float tom = t < TOX_VOO ? suave(t / (float) TOX_VOO) : 1f - suave((t - TOX_VOO - 500f) / 800f);
        paint.setShader(null);
        paint.setColor(comAlpha(Color.rgb(6, 22, 8), (int) (95 * Math.max(0f, tom))));
        canvas.drawRect(0, 0, w, h, paint);

        // Voo do glóbulo em arco.
        if (t < TOX_VOO) {
            float u = suave(t / (float) TOX_VOO);
            float cxm = (sx + x0) / 2f, cym = Math.min(sy, y0) - 120f * dp;
            float bx = bezier(sx, cxm, x0, u), by = bezier(sy, cym, y0, u);
            float r = (13f + 5f * u) * dp;
            // Gotas pingando do rastro.
            if (random.nextFloat() < 0.75f) {
                Particula p = emitir(bx + (random.nextFloat() - 0.5f) * r, by + r * 0.5f,
                        (random.nextFloat() - 0.5f) * 30f * dp, 20f * dp, 0.4f + random.nextFloat() * 0.3f,
                        (1.6f + random.nextFloat() * 1.8f) * dp, random.nextBoolean() ? VERDE : VERDE_CLARO);
                p.gravidade = 700f * dp;
                p.gota = true;
            }
            if (random.nextFloat() < 0.5f) nevoa(bx, by, r * 1.3f, 0.6f, 0f, 0f);
            globulo(canvas, bx, by, r, t / 1000f);
            return false;
        }

        // Estouro no alvo.
        if (!impactou) {
            impacto();
            respingo(x0, y0, aw(0), 34, 1f);
            for (int k = 0; k < 7; k++) {
                float a = random.nextFloat() * 6.283f, d = aw(0) * random.nextFloat() * 0.4f;
                nevoa(x0 + (float) Math.cos(a) * d, y0 + (float) Math.sin(a) * d, aw(0) * (0.35f + random.nextFloat() * 0.25f),
                        1.6f + random.nextFloat() * 0.6f, (float) Math.cos(a) * 18f * dp, (float) Math.sin(a) * 18f * dp - 10f * dp);
            }
        }
        long tImpacto = t - TOX_VOO;
        float clarao = 1f - Math.min(1f, tImpacto / 320f);
        if (clarao > 0f) {
            brilho(canvas, x0, y0, aw(0) * 1.1f, VERDE, 0.7f * clarao);
            brilho(canvas, x0, y0, aw(0) * 0.45f, AMARELADO, 0.8f * clarao * clarao);
        }

        // Respingos para as outras unidades.
        if (nAlvos() > 1 && tImpacto >= TOX_RESPINGO_SAI) {
            float u = Math.min(1f, (tImpacto - TOX_RESPINGO_SAI) / (float) TOX_RESPINGO_VOO);
            if (u < 1f) {
                for (int i = 1; i < nAlvos(); i++) {
                    float cxm = (x0 + ax(i)) / 2f, cym = Math.min(y0, ay(i)) - 70f * dp;
                    float bx = bezier(x0, cxm, ax(i), u), by = bezier(y0, cym, ay(i), u);
                    globulo(canvas, bx, by, 6f * dp, t / 1000f);
                    if (random.nextFloat() < 0.5f) nevoa(bx, by, 10f * dp, 0.5f, 0f, 0f);
                }
            } else if (!secundario) {
                secundario();
                for (int i = 1; i < nAlvos(); i++) {
                    respingo(ax(i), ay(i), aw(i), 16, 0.7f);
                    for (int k = 0; k < 3; k++) {
                        nevoa(ax(i) + (random.nextFloat() - 0.5f) * aw(i) * 0.5f, ay(i), aw(i) * 0.35f, 1.3f,
                                (random.nextFloat() - 0.5f) * 20f * dp, -8f * dp);
                    }
                }
            }
        } else if (nAlvos() <= 1) {
            secundario();
        }

        // Bolhas subindo da névoa enquanto ela dura.
        float borbulha = 1f - Math.min(1f, tImpacto / 1100f);
        for (int i = 0; i < nAlvos(); i++) {
            if (random.nextFloat() < 0.18f * borbulha) {
                Particula p = emitir(ax(i) + (random.nextFloat() - 0.5f) * aw(i) * 0.7f, ay(i) + (random.nextFloat() - 0.2f) * aw(i) * 0.5f,
                        (random.nextFloat() - 0.5f) * 10f * dp, -(20f + random.nextFloat() * 30f) * dp,
                        0.5f + random.nextFloat() * 0.5f, (1.5f + random.nextFloat() * 2f) * dp, VERDE_CLARO);
                p.bolha = true;
            }
        }
        desenharNevoas(canvas, dt);
        return t >= TOX_FIM && nevoas.isEmpty();
    }

    /** Glóbulo de veneno: núcleo escuro, corpo verde translúcido, borda acesa e reflexo suave. */
    private void globulo(Canvas canvas, float x, float y, float r, float s) {
        brilho(canvas, x, y, r * 2.6f, VERDE, 0.45f);
        float oscila = 1f + 0.07f * (float) Math.sin(s * 22f);
        paint.setShader(new RadialGradient(x - r * 0.25f, y - r * 0.3f, r * 1.25f * oscila,
                new int[]{comAlpha(VERDE_CLARO, 235), comAlpha(VERDE, 225), comAlpha(VERDE_FUNDO, 235)},
                new float[]{0f, 0.45f, 1f}, Shader.TileMode.CLAMP));
        canvas.save();
        canvas.scale(oscila, 1f / oscila, x, y);
        canvas.drawCircle(x, y, r, paint);
        canvas.restore();
        paint.setShader(null);
        // Reflexo pequeno e difuso.
        paint.setShader(new RadialGradient(x - r * 0.35f, y - r * 0.4f, r * 0.45f,
                comAlpha(Color.WHITE, 120), comAlpha(Color.WHITE, 0), Shader.TileMode.CLAMP));
        canvas.drawCircle(x - r * 0.35f, y - r * 0.4f, r * 0.45f, paint);
        paint.setShader(null);
    }

    /** Gotas finas espirrando para fora com gravidade. */
    private void respingo(float x, float y, float larg, int qtd, float forca) {
        for (int i = 0; i < qtd; i++) {
            float a = random.nextFloat() * 6.283f;
            float v = (80f + random.nextFloat() * 260f) * dp * forca;
            Particula p = emitir(x + (random.nextFloat() - 0.5f) * larg * 0.3f, y,
                    (float) Math.cos(a) * v, (float) Math.sin(a) * v - 120f * dp * forca,
                    0.45f + random.nextFloat() * 0.45f, (1.6f + random.nextFloat() * 2.4f) * dp,
                    random.nextFloat() < 0.3f ? AMARELADO : (random.nextBoolean() ? VERDE : VERDE_CLARO));
            p.gravidade = 820f * dp;
            p.gota = true;
        }
    }

    private void nevoa(float x, float y, float r, float vida, float vx, float vy) {
        Nevoa n = new Nevoa();
        n.x = x;
        n.y = y;
        n.r = r;
        n.vx = vx;
        n.vy = vy;
        n.crescimento = r * 0.6f;
        n.vida = n.vidaMax = vida;
        nevoas.add(n);
    }

    /** Névoa corrosiva: manchas grandes, escuras e translúcidas, que crescem e somem. */
    private void desenharNevoas(Canvas canvas, float dt) {
        for (int i = nevoas.size() - 1; i >= 0; i--) {
            Nevoa n = nevoas.get(i);
            n.vida -= dt;
            if (n.vida <= 0f) {
                nevoas.remove(i);
                continue;
            }
            n.x += n.vx * dt;
            n.y += n.vy * dt;
            n.r += n.crescimento * dt;
            float k = n.vida / n.vidaMax;
            float a = k < 0.7f ? k / 0.7f : (1f - k) / 0.3f;
            a = Math.max(0f, Math.min(1f, a));
            paint.setShader(new RadialGradient(n.x, n.y, n.r,
                    new int[]{comAlpha(VERDE, (int) (80 * a)), comAlpha(VERDE_FUNDO, (int) (60 * a)), comAlpha(VERDE_FUNDO, 0)},
                    new float[]{0f, 0.55f, 1f}, Shader.TileMode.CLAMP));
            canvas.drawCircle(n.x, n.y, n.r, paint);
            paint.setShader(null);
            brilho(canvas, n.x, n.y, n.r * 0.6f, VERDE_CLARO, 0.12f * a);
        }
    }

    // ------------------------------------------------------------------ partículas

    private Particula emitir(float x, float y, float vx, float vy, float vida, float tam, int cor) {
        Particula p = new Particula();
        p.x = x;
        p.y = y;
        p.vx = vx;
        p.vy = vy;
        p.vida = p.vidaMax = vida;
        p.tam = tam;
        p.cor = cor;
        particulas.add(p);
        return p;
    }

    private void atualizarParticulas(Canvas canvas, float dt) {
        for (int i = particulas.size() - 1; i >= 0; i--) {
            Particula p = particulas.get(i);
            p.vida -= dt;
            if (p.vida <= 0f) {
                particulas.remove(i);
                continue;
            }
            float px = p.x, py = p.y;
            p.vy += p.gravidade * dt;
            p.x += p.vx * dt;
            p.y += p.vy * dt;
            float a = p.vida / p.vidaMax;
            if (p.bolha) {
                // Bolha: contorno fino e translúcido, estoura no fim.
                float r = p.tam * (1f + 0.3f * (1f - a));
                linha.setShader(null);
                linha.setStrokeWidth(Math.max(0.8f, 0.7f * dp));
                linha.setColor(comAlpha(p.cor, (int) (90 * a)));
                canvas.drawCircle(p.x, p.y, r, linha);
                paint.setShader(null);
                paint.setColor(comAlpha(p.cor, (int) (35 * a)));
                canvas.drawCircle(p.x, p.y, r, paint);
            } else if (p.gota) {
                // Gota alongada na direção do movimento, com brilho fraco.
                float vx = p.x - px, vy = p.y - py;
                float len = (float) Math.hypot(vx, vy);
                float alonga = Math.min(3.5f, 1f + len / (p.tam * 0.8f));
                canvas.save();
                canvas.rotate((float) Math.toDegrees(Math.atan2(vy, vx)), p.x, p.y);
                paint.setShader(null);
                paint.setColor(comAlpha(p.cor, (int) (230 * a)));
                canvas.drawOval(p.x - p.tam * alonga, p.y - p.tam * 0.6f, p.x + p.tam * 0.6f, p.y + p.tam * 0.6f, paint);
                canvas.restore();
            } else {
                linha.setStrokeWidth(p.tam);
                linha.setShader(new LinearGradient(px, py, p.x, p.y, comAlpha(p.cor, 0), comAlpha(BRANCO_AZUL, (int) (255 * a)),
                        Shader.TileMode.CLAMP));
                canvas.drawLine(px - (p.x - px) * 1.5f, py - (p.y - py) * 1.5f, p.x, p.y, linha);
                linha.setShader(null);
                brilho(canvas, p.x, p.y, p.tam * 3.2f, p.cor, 0.6f * a);
            }
        }
    }

    // ------------------------------------------------------------------ utilidades

    private static float bezier(float a, float b, float c, float u) {
        float v = 1f - u;
        return v * v * a + 2f * v * u * b + u * u * c;
    }

    private void brilho(Canvas canvas, float x, float y, float r, int cor, float intensidade) {
        if (r <= 0f || intensidade <= 0f) return;
        aditivo.setShader(new RadialGradient(x, y, r,
                new int[]{comAlpha(cor, (int) (170 * Math.min(1f, intensidade) * fatorBrilho)), comAlpha(cor, 0)},
                null, Shader.TileMode.CLAMP));
        canvas.drawCircle(x, y, r, aditivo);
        aditivo.setShader(null);
    }

    private static int comAlpha(int cor, int alpha) {
        return Color.argb(Math.max(0, Math.min(255, alpha)), Color.red(cor), Color.green(cor), Color.blue(cor));
    }

    private static float suave(float x) {
        x = Math.max(0f, Math.min(1f, x));
        return x * x * (3f - 2f * x);
    }
}
