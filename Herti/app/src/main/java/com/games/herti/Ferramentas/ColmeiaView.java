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
import android.graphics.RectF;
import android.graphics.Shader;
import android.os.SystemClock;
import android.view.View;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/**
 * Colmeia (belia_a): enquanto ativa, mel escorre do topo da tela com um brilho âmbar nas bordas.
 * Cada vez que uma unidade inimiga sofre dano, uma abelha fantasma (translúcida, caricata) se solta
 * de uma gota de mel no topo, voa até o alvo e pica ({@link #enviarAbelha}). Tudo em Canvas.
 */
public class ColmeiaView extends View {

    private static final long FORMAR_MS = 700L;
    private static final long SUMIR_MS = 480L;
    private static final long SAIR_GOTA_MS = 150L;
    private static final long VOO_MS = 620L;
    private static final long VOLTA_MS = 300L;

    private final float dp;
    private final Random random = new Random();
    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint paintAditivo = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint paintLinha = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Path path = new Path();
    private final Path pathMel = new Path();
    private final RectF rect = new RectF();

    private long inicioMs = -1L;
    private long sumirDesdeMs = -1L;
    private Runnable onPronto;
    private Runnable onSumiu;

    private final List<Gota> gotas = new ArrayList<>();
    private final List<GotaCaindo> caindo = new ArrayList<>();
    private final List<Abelha> abelhas = new ArrayList<>();
    private final List<Faisca> faiscas = new ArrayList<>();
    private long ultimoFrameMs = -1L;
    private int larguraGotas = -1;

    /** Fio de mel pendurado na borda de cima. */
    private static final class Gota {
        float x, larg, comp, fase, vel;
        long atrasoMs;
        float pulso;          // incha quando uma abelha sai dela
        float ultimaPontaY;
    }

    private static final class GotaCaindo {
        float x, y, vy, r;
    }

    private static final class Abelha {
        float ox, oy, ax, ay, cx, cy;
        long saidaMs;
        Runnable onImpacto;
        boolean picou, saiuDaGota;
        Gota gota;
        float fase;
    }

    private static final class Faisca {
        float x, y, vx, vy, vida, vidaMax, tam;
        int cor;
    }

    public ColmeiaView(Context context, Runnable onPronto) {
        super(context);
        this.dp = context.getResources().getDisplayMetrics().density;
        this.onPronto = onPronto;
        setClickable(false);
        setFocusable(false);
        setWillNotDraw(false);
        paintAditivo.setXfermode(new PorterDuffXfermode(PorterDuff.Mode.ADD));
        paintLinha.setStyle(Paint.Style.STROKE);
        paintLinha.setStrokeJoin(Paint.Join.ROUND);
        paintLinha.setStrokeCap(Paint.Cap.ROUND);
    }

    private void criarGotas(int w) {
        larguraGotas = w;
        gotas.clear();
        int n = Math.max(8, Math.round(w / (34f * dp)));
        float passo = w / (float) n;
        for (int i = 0; i < n; i++) {
            Gota g = new Gota();
            g.x = passo * (i + 0.5f) + (random.nextFloat() - 0.5f) * passo * 0.7f;
            g.larg = (5f + random.nextFloat() * 7f) * dp;
            // Uns fios longos e vários curtos, como mel de verdade escorrendo de uma borda.
            g.comp = random.nextFloat() < 0.4f ? (5f + random.nextFloat() * 14f) * dp : (24f + random.nextFloat() * 72f) * dp;
            g.fase = random.nextFloat() * 6.28f;
            g.vel = 0.18f + random.nextFloat() * 0.2f;
            g.atrasoMs = (long) (random.nextFloat() * 700f);
            gotas.add(g);
        }
    }

    /** Uma abelha se solta de uma gota de mel no topo e voa até (x, y); {@code onImpacto} roda na picada. */
    public void enviarAbelha(float x, float y, long atrasoMs, Runnable onImpacto) {
        Abelha a = new Abelha();
        a.ax = x + (random.nextFloat() - 0.5f) * 18f * dp;
        a.ay = y + (random.nextFloat() - 0.5f) * 18f * dp;
        // Gota mais próxima do alvo (com um pouco de sorteio para variar).
        Gota melhor = null;
        float melhorD = Float.MAX_VALUE;
        for (Gota g : gotas) {
            float d = Math.abs(g.x - x) + random.nextFloat() * 60f * dp;
            if (d < melhorD) {
                melhorD = d;
                melhor = g;
            }
        }
        a.gota = melhor;
        a.ox = melhor != null ? melhor.x : x;
        a.oy = melhor != null ? Math.max(30f * dp, melhor.ultimaPontaY) : 40f * dp;
        float lado = random.nextBoolean() ? 1f : -1f;
        a.cx = (a.ox + a.ax) / 2f + lado * (70f + random.nextFloat() * 60f) * dp;
        a.cy = (a.oy + a.ay) / 2f - (20f + random.nextFloat() * 40f) * dp;
        a.saidaMs = RelogioAnim.agora() + atrasoMs;
        a.onImpacto = onImpacto;
        a.fase = random.nextFloat() * 10f;
        abelhas.add(a);
        postInvalidateOnAnimation();
    }

    /** Fim do turno: as abelhas que ainda voam picam na hora e o mel recua. */
    public void desativar(Runnable onSumiu) {
        if (sumirDesdeMs >= 0) {
            return;
        }
        this.onSumiu = onSumiu;
        for (Abelha a : abelhas) {
            if (!a.picou) {
                a.picou = true;
                if (a.onImpacto != null) a.onImpacto.run();
            }
        }
        abelhas.clear();
        sumirDesdeMs = RelogioAnim.agora();
        postInvalidateOnAnimation();
    }

    @Override
    protected void onDraw(Canvas canvas) {
        long agora = RelogioAnim.agora();
        if (inicioMs < 0) {
            inicioMs = agora;
            ultimoFrameMs = agora;
        }
        if (larguraGotas != getWidth()) {
            criarGotas(getWidth());
        }
        long t = agora - inicioMs;
        float dt = Math.min(0.05f, (agora - ultimoFrameMs) / 1000f);
        ultimoFrameMs = agora;

        if (onPronto != null && t >= FORMAR_MS) {
            Runnable r = onPronto;
            onPronto = null;
            r.run();
        }

        float presenca = 1f;
        if (sumirDesdeMs >= 0) {
            float f = Math.min(1f, (agora - sumirDesdeMs) / (float) SUMIR_MS);
            presenca = 1f - f * f;
            if (f >= 1f && faiscas.isEmpty()) {
                if (onSumiu != null) {
                    Runnable r = onSumiu;
                    onSumiu = null;
                    r.run();
                }
                removerDepoisDoDesenho();
                return;
            }
        }

        desenharBrilho(canvas, t, presenca);
        desenharMel(canvas, t, dt, presenca);
        atualizarFaiscas(canvas, dt);   // rastro atrás das abelhas
        desenharAbelhas(canvas, agora);
        postInvalidateOnAnimation();
    }

    // ---------------------------------------------------------------- mel e brilho

    /** Luz âmbar suave só no topo, junto do mel, respirando devagar. */
    private void desenharBrilho(Canvas canvas, long t, float presenca) {
        int w = getWidth(), h = getHeight();
        float entra = Math.min(1f, t / (float) (FORMAR_MS * 2));
        float pulso = 0.5f + 0.5f * (float) Math.sin(t / 1000f * 1.1f);
        float a = entra * presenca;
        if (a <= 0f) return;
        float alt = h * 0.24f;
        paintAditivo.setShader(new LinearGradient(0, 0, 0, alt,
                new int[]{Color.argb((int) ((48 + 18 * pulso) * a), 255, 165, 40),
                        Color.argb((int) (16 * a), 255, 150, 30), Color.TRANSPARENT},
                new float[]{0f, 0.4f, 1f}, Shader.TileMode.CLAMP));
        canvas.drawRect(0, 0, w, alt, paintAditivo);
        paintAditivo.setShader(null);
    }

    private float bordaMel(float x, long t, float desce) {
        return (11f + 2.5f * (float) Math.sin(x * 0.019f + t / 1000f * 0.22f)
                + 1.5f * (float) Math.sin(x * 0.053f - t / 1000f * 0.31f)) * dp * desce;
    }

    /** Camada de mel translúcido na borda de cima; os fios escorrem devagar e às vezes pinga uma gota. */
    private void desenharMel(Canvas canvas, long t, float dt, float presenca) {
        int w = getWidth();
        float desce = easeOut(Math.min(1f, t / (float) FORMAR_MS)) * presenca;
        if (desce <= 0.01f) return;

        pathMel.reset();
        pathMel.moveTo(0, -2f * dp);
        pathMel.lineTo(w, -2f * dp);
        float passo = 8f * dp;
        for (float x = w; x >= 0; x -= passo) {
            pathMel.lineTo(x, bordaMel(x, t, desce));
        }
        pathMel.lineTo(0, bordaMel(0, t, desce));
        pathMel.close();

        float tempo = t / 1000f;
        for (Gota g : gotas) {
            // Escorre devagar: o fio leva quase 2 s para chegar ao tamanho.
            float fg = Math.max(0f, Math.min(1f, (t - g.atrasoMs) / 1900f));
            float estica = 0.9f + 0.1f * (float) Math.sin(tempo * g.vel * 6.28f + g.fase);
            float comp = g.comp * (float) Math.sin(fg * Math.PI / 2) * estica * presenca;
            g.pulso = Math.max(0f, g.pulso - dt * 2f);
            float base = bordaMel(g.x, t, desce) - 1f * dp;
            float larg = g.larg * (1f + 0.25f * g.pulso) * Math.max(0.3f, presenca);
            float rx = larg * 0.55f, ry = larg * 0.7f;
            // Fio curto não tem pescoço: é só um caroço de mel saindo da borda.
            float pesc = larg * (0.26f + 0.3f * Math.max(0f, 1f - comp / (26f * dp)));
            float ponta = base + comp;
            g.ultimaPontaY = ponta + ry;
            if (comp < 1.5f * dp) continue;
            // Fio: raiz larga que afina num pescoço e termina numa gota alongada.
            path.reset();
            path.moveTo(g.x - larg * 1.6f, base - 3f * dp);
            path.cubicTo(g.x - larg * 0.45f, base, g.x - pesc * 0.85f, base + comp * 0.45f,
                    g.x - pesc, ponta - ry * 0.4f);
            path.lineTo(g.x + pesc, ponta - ry * 0.4f);
            path.cubicTo(g.x + pesc * 0.85f, base + comp * 0.45f, g.x + larg * 0.45f, base,
                    g.x + larg * 1.6f, base - 3f * dp);
            path.close();
            pathMel.op(path, Path.Op.UNION);
            path.reset();
            path.addOval(g.x - rx, ponta - ry, g.x + rx, ponta + ry, Path.Direction.CW);
            pathMel.op(path, Path.Op.UNION);

            // Raramente uma gota se solta.
            if (presenca >= 1f && fg >= 1f && g.comp > 20f * dp && random.nextFloat() < dt * 0.06f && caindo.size() < 4) {
                GotaCaindo c = new GotaCaindo();
                c.x = g.x;
                c.y = ponta;
                c.vy = 10f * dp;
                c.r = rx * 0.8f;
                caindo.add(c);
            }
        }

        int alfa = (int) (215 * Math.min(1f, presenca * 1.4f));
        // Sombra leve sob o mel, para dar volume sobre o campo.
        canvas.save();
        canvas.translate(0, 2.5f * dp);
        paint.setShader(null);
        paint.setColor(Color.argb(alfa * 60 / 255, 40, 18, 0));
        canvas.drawPath(pathMel, paint);
        canvas.restore();
        // Corpo do mel: âmbar escuro no alto, clareando nas pontas, translúcido.
        paint.setColor(Color.BLACK);
        paint.setShader(new LinearGradient(0, 0, 0, 110f * dp,
                new int[]{Color.argb(alfa, 118, 52, 4), Color.argb(alfa * 92 / 100, 200, 112, 10),
                        Color.argb(alfa * 86 / 100, 238, 160, 30)},
                new float[]{0f, 0.3f, 1f}, Shader.TileMode.CLAMP));
        canvas.drawPath(pathMel, paint);
        paint.setShader(null);
        // Luz passando por dentro do mel (subsuperfície), mais forte nas pontas.
        canvas.save();
        canvas.clipPath(pathMel);
        paintAditivo.setShader(new LinearGradient(0, 6f * dp, 0, 110f * dp,
                Color.TRANSPARENT, Color.argb(alfa * 85 / 255, 255, 175, 45), Shader.TileMode.CLAMP));
        canvas.drawRect(0, 0, w, 130f * dp, paintAditivo);
        paintAditivo.setShader(null);
        // Volume: cada fio é mais escuro nas bordas e claro no meio (cilindro de mel).
        for (Gota g : gotas) {
            float base = bordaMel(g.x, t, desce);
            if (g.ultimaPontaY - base < 6f * dp) continue;
            float larg = g.larg * Math.max(0.3f, presenca) * 0.9f;
            paint.setShader(new LinearGradient(g.x - larg, 0, g.x + larg, 0,
                    new int[]{Color.argb(alfa * 120 / 255, 70, 28, 0), Color.TRANSPARENT, Color.TRANSPARENT,
                            Color.argb(alfa * 150 / 255, 70, 28, 0)},
                    new float[]{0f, 0.38f, 0.55f, 1f}, Shader.TileMode.CLAMP));
            canvas.drawRect(g.x - larg, base, g.x + larg, g.ultimaPontaY + 2f * dp, paint);
        }
        paint.setShader(null);
        // Borda de baixo do lençol um pouco mais escura (espessura).
        paint.setShader(new LinearGradient(0, 0, 0, 14f * dp * desce,
                Color.TRANSPARENT, Color.argb(alfa * 70 / 255, 70, 28, 0), Shader.TileMode.CLAMP));
        canvas.drawRect(0, 0, w, 14f * dp * desce, paint);
        paint.setShader(null);
        canvas.restore();
        paintLinha.setStrokeWidth(1f * dp);
        paintLinha.setColor(Color.argb(alfa * 70 / 255, 90, 42, 4));
        canvas.drawPath(pathMel, paintLinha);

        // Reflexos discretos: um filete de luz no fio e um ponto pequeno na gota.
        for (Gota g : gotas) {
            float base = bordaMel(g.x, t, desce);
            float ry = g.larg * 0.7f;
            float ponta = g.ultimaPontaY - ry;
            if (ponta - base < 8f * dp) continue;
            float larg = g.larg * Math.max(0.3f, presenca);
            paintLinha.setStrokeWidth(Math.max(1f, larg * 0.12f));
            paintLinha.setColor(Color.argb(alfa * 70 / 255, 255, 228, 160));
            paintLinha.setShader(new LinearGradient(0, base, 0, ponta, Color.argb(alfa * 80 / 255, 255, 230, 170),
                    Color.TRANSPARENT, Shader.TileMode.CLAMP));
            path.reset();
            path.moveTo(g.x - larg * 0.45f, base + 2f * dp);
            path.quadTo(g.x - larg * 0.2f, base + (ponta - base) * 0.3f, g.x - larg * 0.14f, ponta - ry * 0.6f);
            canvas.drawPath(path, paintLinha);
            paintLinha.setShader(null);
            paintAditivo.setColor(Color.argb(alfa * 120 / 255, 255, 240, 200));
            canvas.drawCircle(g.x - larg * 0.18f, ponta - ry * 0.25f, larg * 0.11f, paintAditivo);
            if (g.pulso > 0f) {
                paintAditivo.setShader(new RadialGradient(g.x, ponta, larg * 2.6f,
                        new int[]{Color.argb((int) (90 * g.pulso), 255, 190, 70), Color.TRANSPARENT},
                        null, Shader.TileMode.CLAMP));
                canvas.drawCircle(g.x, ponta, larg * 2.6f, paintAditivo);
                paintAditivo.setShader(null);
            }
        }
        // Reflexo suave ao longo da borda.
        paintLinha.setStrokeWidth(1f * dp);
        paintLinha.setColor(Color.argb(alfa * 55 / 255, 255, 220, 150));
        path.reset();
        for (float x = 0; x <= w; x += passo) {
            float y = bordaMel(x, t, desce) * 0.5f;
            if (x == 0) path.moveTo(x, y); else path.lineTo(x, y);
        }
        canvas.drawPath(path, paintLinha);

        // Gotas pingando.
        float limite = getHeight() * 0.45f;
        for (int i = caindo.size() - 1; i >= 0; i--) {
            GotaCaindo c = caindo.get(i);
            c.vy += 520f * dp * dt;
            c.y += c.vy * dt;
            if (c.y > limite) {
                caindo.remove(i);
                continue;
            }
            float fade = 1f - Math.min(1f, c.y / limite);
            int a = (int) (alfa * 0.85f * fade);
            path.reset();
            path.moveTo(c.x, c.y - c.r * 2.4f);
            path.quadTo(c.x + c.r, c.y - c.r * 0.5f, c.x + c.r, c.y);
            path.arcTo(c.x - c.r, c.y - c.r, c.x + c.r, c.y + c.r, 0f, 180f, false);
            path.quadTo(c.x - c.r, c.y - c.r * 0.5f, c.x, c.y - c.r * 2.4f);
            paint.setColor(Color.argb(a, 214, 132, 24));
            canvas.drawPath(path, paint);
            paintAditivo.setColor(Color.argb(a / 2, 255, 235, 190));
            canvas.drawCircle(c.x - c.r * 0.3f, c.y - c.r * 0.2f, c.r * 0.2f, paintAditivo);
        }
    }

    // ---------------------------------------------------------------- abelhas

    private void desenharAbelhas(Canvas canvas, long agora) {
        float b = 21f * dp;
        for (int i = abelhas.size() - 1; i >= 0; i--) {
            Abelha a = abelhas.get(i);
            long ta = agora - a.saidaMs;
            if (ta < 0) {
                continue;
            }
            float asas = agora / 1000f * 42f + a.fase;
            if (ta < SAIR_GOTA_MS) {
                // Brota da gota de mel: cresce no lugar.
                if (!a.saiuDaGota && a.gota != null) {
                    a.saiuDaGota = true;
                    a.gota.pulso = 1f;
                }
                float f = ta / (float) SAIR_GOTA_MS;
                desenharAbelha(canvas, a.ox, a.oy, 90f, b * easeOut(f) * 0.9f, asas, f);
                continue;
            }
            long tv = ta - SAIR_GOTA_MS;
            if (tv < VOO_MS) {
                float f = tv / (float) VOO_MS;
                float e = f < 0.55f ? f / 0.55f * 0.5f : 0.5f + (1f - sq(1f - (f - 0.55f) / 0.45f)) * 0.5f;
                e = Math.min(1f, e);
                float[] p = bezier(a, e);
                float[] p2 = bezier(a, Math.min(1f, e + 0.03f));
                float ang = (float) Math.toDegrees(Math.atan2(p2[1] - p[1], p2[0] - p[0]));
                float zig = (float) Math.sin(tv / 1000f * 24f + a.fase) * 5f * dp * (1f - e);
                float nx = -(float) Math.sin(Math.toRadians(ang)), ny = (float) Math.cos(Math.toRadians(ang));
                float px = p[0] + nx * zig, py = p[1] + ny * zig;
                // Rastro fantasma: bolhinhas de luz que ficam para trás.
                if (random.nextFloat() < 0.75f) {
                    adicionarFaisca(px, py, (random.nextFloat() - 0.5f) * 24f * dp, (random.nextFloat() - 0.5f) * 24f * dp,
                            0.42f, (1.6f + random.nextFloat() * 1.8f) * dp,
                            random.nextBoolean() ? Color.rgb(255, 222, 120) : Color.rgb(255, 245, 205));
                }
                desenharAbelha(canvas, px, py, ang, b * (0.9f + 0.1f * e), asas, 1f);
            } else {
                if (!a.picou) {
                    a.picou = true;
                    picada(a.ax, a.ay);
                    if (a.onImpacto != null) a.onImpacto.run();
                }
                float f = (tv - VOO_MS) / (float) VOLTA_MS;
                if (f >= 1f) {
                    abelhas.remove(i);
                    continue;
                }
                // Dá um pulinho para trás e se desfaz como fantasma.
                desenharAbelha(canvas, a.ax + 12f * dp * f, a.ay - 26f * dp * easeOut(f), -70f,
                        b * (1f + 0.25f * f), asas, 1f - f);
            }
        }
    }

    private float[] bezier(Abelha a, float e) {
        float u = 1f - e;
        return new float[]{
                u * u * a.ox + 2f * u * e * a.cx + e * e * a.ax,
                u * u * a.oy + 2f * u * e * a.cy + e * e * a.ay
        };
    }

    /**
     * Abelha fantasma caricata, de perfil, cabeça para +x: corpo gordinho e translúcido, listras âmbar
     * (sem preto), asas grandes de luz, olho grande, antenas de bolinha e cauda de fumaça.
     */
    private void desenharAbelha(Canvas canvas, float x, float y, float angGraus, float b, float tempoAsas, float alpha) {
        if (b <= 0.2f || alpha <= 0f) {
            return;
        }
        float al = Math.min(1f, alpha);
        canvas.save();
        canvas.translate(x, y);
        canvas.rotate(angGraus);
        // Indo para a esquerda: espelha para a abelha não voar de cabeça para baixo.
        float cosA = (float) Math.cos(Math.toRadians(angGraus));
        if (cosA < 0f) canvas.scale(1f, -1f);
        float bob = (float) Math.sin(tempoAsas * 0.18f) * b * 0.05f;
        canvas.translate(0, bob);

        // Aura.
        paintAditivo.setShader(new RadialGradient(0, 0, b * 1.7f,
                new int[]{Color.argb((int) (95 * al), 255, 205, 90), Color.argb((int) (30 * al), 255, 180, 60), Color.TRANSPARENT},
                new float[]{0f, 0.5f, 1f}, Shader.TileMode.CLAMP));
        canvas.drawCircle(0, 0, b * 1.7f, paintAditivo);
        paintAditivo.setShader(null);

        // Cauda de fumaça fantasma (no lugar das pernas), ondulando.
        path.reset();
        float onda = (float) Math.sin(tempoAsas * 0.35f);
        path.moveTo(-b * 0.35f, -b * 0.38f);
        path.cubicTo(-b * 0.9f, -b * 0.5f, -b * 1.25f, -b * 0.05f + onda * b * 0.18f, -b * 1.75f, b * 0.12f + onda * b * 0.22f);
        path.cubicTo(-b * 1.3f, b * 0.2f, -b * 0.95f, b * 0.5f, -b * 0.3f, b * 0.4f);
        path.close();
        paint.setShader(new LinearGradient(-b * 1.75f, 0, -b * 0.3f, 0,
                Color.TRANSPARENT, Color.argb((int) (150 * al), 255, 226, 150), Shader.TileMode.CLAMP));
        paint.setColor(Color.BLACK);
        canvas.drawPath(path, paint);
        paint.setShader(null);

        // Asa de trás.
        float bate = (float) Math.sin(tempoAsas);
        desenharAsa(canvas, -b * 0.05f, -b * 0.42f, b, -15f + bate * 32f, 0.75f * al);

        // Corpo gordinho (abdômen + tórax num só), translúcido com miolo claro.
        rect.set(-b * 0.82f, -b * 0.5f, b * 0.35f, b * 0.5f);
        paint.setShader(new RadialGradient(-b * 0.3f, -b * 0.15f, b * 0.8f,
                new int[]{Color.argb((int) (235 * al), 255, 246, 190), Color.argb((int) (215 * al), 255, 205, 70),
                        Color.argb((int) (170 * al), 240, 150, 30)},
                new float[]{0f, 0.6f, 1f}, Shader.TileMode.CLAMP));
        paint.setColor(Color.BLACK);
        canvas.drawOval(rect, paint);
        paint.setShader(null);
        // Listras âmbar curvas.
        canvas.save();
        path.reset();
        path.addOval(rect, Path.Direction.CW);
        canvas.clipPath(path);
        paintLinha.setStrokeWidth(b * 0.15f);
        paintLinha.setColor(Color.argb((int) (165 * al), 196, 106, 22));
        for (int k = 0; k < 2; k++) {
            float sx = -b * (0.52f - k * 0.3f);
            path.reset();
            path.moveTo(sx + b * 0.06f, -b * 0.55f);
            path.quadTo(sx - b * 0.08f, 0, sx + b * 0.06f, b * 0.55f);
            canvas.drawPath(path, paintLinha);
        }
        canvas.restore();
        paintLinha.setStrokeWidth(Math.max(1f, b * 0.06f));
        paintLinha.setColor(Color.argb((int) (190 * al), 255, 236, 170));
        canvas.drawOval(rect, paintLinha);
        // Brilho no dorso.
        paintAditivo.setColor(Color.argb((int) (150 * al), 255, 255, 235));
        rect.set(-b * 0.55f, -b * 0.4f, -b * 0.05f, -b * 0.24f);
        canvas.drawOval(rect, paintAditivo);

        // Ferrão claro.
        path.reset();
        path.moveTo(-b * 0.78f, -b * 0.1f);
        path.lineTo(-b * 1.08f, b * 0.02f);
        path.lineTo(-b * 0.76f, b * 0.1f);
        path.close();
        paint.setColor(Color.argb((int) (220 * al), 255, 232, 170));
        canvas.drawPath(path, paint);

        // Cabeça redonda e grande.
        float hxC = b * 0.48f, hyC = -b * 0.08f, hr = b * 0.38f;
        paint.setShader(new RadialGradient(hxC - hr * 0.3f, hyC - hr * 0.3f, hr * 1.2f,
                new int[]{Color.argb((int) (240 * al), 255, 250, 210), Color.argb((int) (210 * al), 255, 208, 90)},
                null, Shader.TileMode.CLAMP));
        paint.setColor(Color.BLACK);
        canvas.drawCircle(hxC, hyC, hr, paint);
        paint.setShader(null);
        paintLinha.setColor(Color.argb((int) (190 * al), 255, 236, 170));
        canvas.drawCircle(hxC, hyC, hr, paintLinha);

        // Antenas com bolinha.
        paintLinha.setStrokeWidth(Math.max(1f, b * 0.06f));
        paintLinha.setColor(Color.argb((int) (210 * al), 200, 120, 40));
        for (int k = 0; k < 2; k++) {
            float bx = hxC + hr * (0.05f + k * 0.35f), by = hyC - hr * 0.85f;
            float tx = bx + b * (0.12f + k * 0.2f), ty = by - b * (0.42f - k * 0.08f) + onda * b * 0.04f;
            path.reset();
            path.moveTo(bx, by);
            path.quadTo(bx - b * 0.08f, (by + ty) / 2f, tx, ty);
            canvas.drawPath(path, paintLinha);
            paint.setColor(Color.argb((int) (230 * al), 255, 196, 70));
            canvas.drawCircle(tx, ty, b * 0.08f, paint);
        }

        // Olho grande de desenho: branco, íris âmbar, pupila marrom e brilho.
        float ox = hxC + hr * 0.3f, oy = hyC - hr * 0.08f, or = hr * 0.48f;
        paint.setColor(Color.argb((int) (245 * al), 255, 255, 250));
        rect.set(ox - or * 0.85f, oy - or, ox + or * 0.85f, oy + or);
        canvas.drawOval(rect, paint);
        paint.setColor(Color.argb((int) (235 * al), 196, 110, 30));
        canvas.drawCircle(ox + or * 0.25f, oy + or * 0.12f, or * 0.55f, paint);
        paint.setColor(Color.argb((int) (235 * al), 92, 46, 14));
        canvas.drawCircle(ox + or * 0.3f, oy + or * 0.15f, or * 0.3f, paint);
        paint.setColor(Color.argb((int) (255 * al), 255, 255, 255));
        canvas.drawCircle(ox + or * 0.1f, oy - or * 0.2f, or * 0.18f, paint);
        // Bochecha rosada e sorrisinho determinado.
        paint.setColor(Color.argb((int) (110 * al), 255, 130, 110));
        canvas.drawCircle(hxC + hr * 0.15f, hyC + hr * 0.5f, hr * 0.18f, paint);
        paintLinha.setStrokeWidth(Math.max(1f, b * 0.045f));
        paintLinha.setColor(Color.argb((int) (200 * al), 150, 72, 20));
        path.reset();
        path.moveTo(hxC + hr * 0.45f, hyC + hr * 0.5f);
        path.quadTo(hxC + hr * 0.68f, hyC + hr * 0.62f, hxC + hr * 0.86f, hyC + hr * 0.38f);
        canvas.drawPath(path, paintLinha);

        // Asa da frente.
        desenharAsa(canvas, -b * 0.1f, -b * 0.38f, b, -35f + bate * 40f, al);

        canvas.restore();
    }

    /** Asa em gota, de luz translúcida, presa em (x, y) e girada para cima. */
    private void desenharAsa(Canvas canvas, float x, float y, float b, float angGraus, float al) {
        canvas.save();
        canvas.translate(x, y);
        canvas.rotate(-90f + angGraus);
        path.reset();
        path.moveTo(0, 0);
        path.cubicTo(b * 0.25f, -b * 0.45f, b * 1.05f, -b * 0.42f, b * 1.0f, 0);
        path.cubicTo(b * 0.95f, b * 0.34f, b * 0.3f, b * 0.3f, 0, 0);
        path.close();
        paint.setShader(new LinearGradient(0, 0, b, 0,
                Color.argb((int) (120 * al), 235, 250, 255), Color.argb((int) (55 * al), 200, 235, 255), Shader.TileMode.CLAMP));
        paint.setColor(Color.BLACK);
        canvas.drawPath(path, paint);
        paint.setShader(null);
        paintLinha.setStrokeWidth(Math.max(1f, b * 0.05f));
        paintLinha.setColor(Color.argb((int) (200 * al), 255, 255, 255));
        canvas.drawPath(path, paintLinha);
        paintLinha.setStrokeWidth(Math.max(1f, b * 0.03f));
        paintLinha.setColor(Color.argb((int) (110 * al), 255, 255, 255));
        canvas.drawLine(b * 0.12f, 0, b * 0.8f, -b * 0.04f, paintLinha);
        canvas.restore();
    }

    private void picada(float x, float y) {
        for (int i = 0; i < 14; i++) {
            float ang = (float) (random.nextFloat() * Math.PI * 2);
            float vel = (60f + random.nextFloat() * 150f) * dp;
            adicionarFaisca(x, y, (float) Math.cos(ang) * vel, (float) Math.sin(ang) * vel,
                    0.3f + random.nextFloat() * 0.25f, (1.6f + random.nextFloat() * 2f) * dp,
                    random.nextBoolean() ? Color.rgb(255, 225, 110) : Color.rgb(255, 170, 40));
        }
    }

    private void adicionarFaisca(float x, float y, float vx, float vy, float vida, float tam, int cor) {
        if (faiscas.size() > 180) return;
        Faisca f = new Faisca();
        f.x = x;
        f.y = y;
        f.vx = vx;
        f.vy = vy;
        f.vida = vida;
        f.vidaMax = vida;
        f.tam = tam;
        f.cor = cor;
        faiscas.add(f);
    }

    private void atualizarFaiscas(Canvas canvas, float dt) {
        for (int i = faiscas.size() - 1; i >= 0; i--) {
            Faisca f = faiscas.get(i);
            f.vida -= dt;
            if (f.vida <= 0f) {
                faiscas.remove(i);
                continue;
            }
            f.x += f.vx * dt;
            f.y += f.vy * dt;
            f.vx *= 0.9f;
            f.vy = f.vy * 0.9f + 40f * dp * dt;
            float a = f.vida / f.vidaMax;
            paintAditivo.setShader(null);
            paintAditivo.setColor(Color.argb((int) (220 * a), Color.red(f.cor), Color.green(f.cor), Color.blue(f.cor)));
            canvas.drawCircle(f.x, f.y, f.tam * (0.5f + 0.5f * a), paintAditivo);
        }
    }

    private static float easeOut(float f) {
        return 1f - (1f - f) * (1f - f);
    }

    private static float sq(float f) {
        return f * f;
    }

    private boolean removendo;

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
