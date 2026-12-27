package com.games.herti.Ferramentas;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RadialGradient;
import android.graphics.RectF;
import android.graphics.Shader;
import android.os.Handler;
import android.os.Looper;
import android.os.SystemClock;
import android.view.View;
import android.view.ViewGroup;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/**
 * Variações novas das animações de dano das cartas (modo desenvolvedor, para comparar com as
 * atuais). Tudo desenhado em Canvas 2D, por código: projéteis com rastro, partículas, ondas de
 * choque, cortes, raios e silhuetas simples (maça, martelo, morcego, caveira, cristal, garra,
 * abelha). Cada carta tem duas receitas ({@link #variante} 1 e 2).
 * <p>
 * Os callbacks da jogada (impacto, secundário e fim) sempre rodam uma vez cada, na thread
 * principal, mesmo se a view sair da tela antes.
 */
public class VariacaoDanoView extends View {

    /** Um elemento animado; t em ms desde o início da view. Retorna false quando acabou. */
    private interface Elemento {
        boolean desenhar(Canvas c, float t);
    }

    private final String carta;
    private final int variante;
    private final float ox, oy;
    private final List<float[]> alvos;   // cada um: {cx, cy, largura, altura}
    private final float dp;
    private final Random rnd = new Random();
    private final List<Elemento> elementos = new ArrayList<>();
    private final Handler handler = new Handler(Looper.getMainLooper());
    private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint pTraco = new Paint(Paint.ANTI_ALIAS_FLAG);
    private long inicio = -1L;
    private long atraso;
    private float duracaoTotal = 1800f;
    private Runnable imp, sec, fim;
    private boolean removida;

    public VariacaoDanoView(Context context, String carta, int variante, float ox, float oy,
                            List<float[]> alvos, long atrasoMs, Runnable onImpacto, Runnable onSecundario,
                            Runnable onFim) {
        super(context);
        this.carta = carta;
        this.variante = variante;
        this.dp = context.getResources().getDisplayMetrics().density;
        this.ox = ox;
        this.oy = oy;
        this.alvos = alvos;
        this.atraso = Math.max(0, atrasoMs);
        this.imp = onImpacto;
        this.sec = onSecundario;
        this.fim = onFim;
        pTraco.setStyle(Paint.Style.STROKE);
        pTraco.setStrokeCap(Paint.Cap.ROUND);
        pTraco.setStrokeJoin(Paint.Join.ROUND);
        setWillNotDraw(false);
        montar();
    }

    // ===================== callbacks =====================

    private void agendar(float ms, Runnable r) {
        handler.postDelayed(r, RelogioAnim.ms((long) (atraso + ms)));
    }

    private void impactoEm(float ms) {
        agendar(ms, () -> {
            Runnable r = imp;
            imp = null;
            if (r != null) r.run();
        });
    }

    private void secundarioEm(float ms) {
        agendar(ms, () -> {
            Runnable r = sec;
            sec = null;
            if (r != null) r.run();
        });
    }

    private void fimEm(float ms) {
        duracaoTotal = Math.max(duracaoTotal, ms);
        agendar(ms, () -> {
            Runnable a = imp, b = sec, c = fim;
            imp = null;
            sec = null;
            fim = null;
            if (a != null) a.run();
            if (b != null) b.run();
            if (c != null) c.run();
        });
    }

    @Override
    protected void onDraw(Canvas canvas) {
        long agora = RelogioAnim.agora();
        if (inicio < 0) inicio = agora + atraso;
        float t = agora - inicio;
        if (t >= 0) {
            for (int i = elementos.size() - 1; i >= 0; i--) {
                if (!elementos.get(i).desenhar(canvas, t)) elementos.remove(i);
            }
        }
        if ((t > duracaoTotal + 400f && elementos.isEmpty()) || t > duracaoTotal + 2500f) {
            if (!removida) {
                removida = true;
                post(() -> {
                    if (getParent() instanceof ViewGroup) ((ViewGroup) getParent()).removeView(this);
                });
            }
            return;
        }
        postInvalidateOnAnimation();
    }

    @Override
    protected void onDetachedFromWindow() {
        super.onDetachedFromWindow();
        // Garante a jogada mesmo se a view sumiu antes do fim.
        handler.post(() -> {
            Runnable a = imp, b = sec, c = fim;
            imp = null;
            sec = null;
            fim = null;
            if (a != null) a.run();
            if (b != null) b.run();
            if (c != null) c.run();
        });
    }

    // ===================== utilidades =====================

    private static float cl(float v) {
        return v < 0f ? 0f : (v > 1f ? 1f : v);
    }

    private static float prog(float t, float t0, float dur) {
        return cl((t - t0) / dur);
    }

    private static float saida(float x) { // ease out cubic
        float u = 1f - x;
        return 1f - u * u * u;
    }

    private static float entrada(float x) { // ease in quad
        return x * x;
    }

    private static int comAlfa(int cor, float a) {
        return (Math.round(255f * cl(a)) << 24) | (cor & 0xFFFFFF);
    }

    private static int mistura(int a, int b, float f) {
        f = cl(f);
        int r = Math.round(Color.red(a) + (Color.red(b) - Color.red(a)) * f);
        int g = Math.round(Color.green(a) + (Color.green(b) - Color.green(a)) * f);
        int bl = Math.round(Color.blue(a) + (Color.blue(b) - Color.blue(a)) * f);
        return Color.rgb(r, g, bl);
    }

    private void brilho(Canvas c, float x, float y, float r, int cor, float a) {
        if (r <= 0.5f || a <= 0.01f) return;
        p.setStyle(Paint.Style.FILL);
        p.setShader(new RadialGradient(x, y, r,
                new int[]{comAlfa(cor, a), comAlfa(cor, a * 0.8f), comAlfa(cor, a * 0.3f), comAlfa(cor, 0f)},
                new float[]{0f, 0.25f, 0.6f, 1f}, Shader.TileMode.CLAMP));
        c.drawCircle(x, y, r, p);
        p.setShader(null);
    }

    private void disco(Canvas c, float x, float y, float r, int cor, float a) {
        if (r <= 0.3f || a <= 0.01f) return;
        p.setStyle(Paint.Style.FILL);
        p.setShader(null);
        p.setColor(comAlfa(cor, a));
        c.drawCircle(x, y, r, p);
    }

    private float[] alvo(int i) {
        if (alvos.isEmpty()) return new float[]{getWidth() / 2f, getHeight() * 0.35f, 300f, 420f};
        return alvos.get(Math.max(0, Math.min(alvos.size() - 1, i)));
    }

    private float escala() {
        return alvo(0)[2];
    }

    private float origemX() {
        return Float.isFinite(ox) ? ox : getLarguraTela() / 2f;
    }

    private float origemY() {
        return Float.isFinite(oy) ? oy : getAlturaTela() * 0.86f;
    }

    private float getLarguraTela() {
        return getResources().getDisplayMetrics().widthPixels;
    }

    private float getAlturaTela() {
        return getResources().getDisplayMetrics().heightPixels;
    }

    // ===================== elementos básicos =====================

    /** Partículas soltas: velocidade inicial, gravidade, atrito e brilho. */
    private void faiscas(float t0, float x, float y, int qtd, float velMin, float velMax, float grav,
                         float vidaMs, float raio, int cor, int corNucleo, float anguloMin, float anguloMax) {
        for (int i = 0; i < qtd; i++) {
            float ang = (float) Math.toRadians(anguloMin + rnd.nextFloat() * (anguloMax - anguloMin));
            float vel = (velMin + rnd.nextFloat() * (velMax - velMin)) * dp / 1000f;
            float vx = (float) Math.cos(ang) * vel, vy = (float) Math.sin(ang) * vel;
            float vida = vidaMs * (0.6f + rnd.nextFloat() * 0.6f);
            float r = raio * dp * (0.6f + rnd.nextFloat() * 0.8f);
            float atrasoP = rnd.nextFloat() * 60f;
            float k = 2.2f / 1000f; // atrito
            elementos.add((c, t) -> {
                float tt = t - t0 - atrasoP;
                if (tt < 0) return true;
                if (tt > vida) return false;
                float f = (1f - (float) Math.exp(-k * tt)) / k;
                float px = x + vx * f;
                float py = y + vy * f + 0.5f * grav * dp / 1e6f * tt * tt;
                float a = 1f - tt / vida;
                brilho(c, px, py, r * 3.2f, cor, a * 0.55f);
                disco(c, px, py, r * (0.5f + 0.5f * a), corNucleo, a);
                return true;
            });
        }
    }

    /** Onda de choque: anel que cresce e some. */
    private void onda(float t0, float dur, float x, float y, float rMax, float largura, int cor, float achatar) {
        elementos.add((c, t) -> {
            if (t < t0) return true;
            float f = prog(t, t0, dur);
            if (f >= 1f) return false;
            float r = rMax * saida(f);
            pTraco.setShader(null);
            pTraco.setColor(comAlfa(cor, (1f - f) * 0.9f));
            pTraco.setStrokeWidth(largura * dp * (1f - f * 0.6f));
            c.drawOval(new RectF(x - r, y - r * achatar, x + r, y + r * achatar), pTraco);
            return true;
        });
    }

    /** Clarão redondo no ponto de impacto. */
    private void clarao(float t0, float dur, float x, float y, float r, int cor) {
        elementos.add((c, t) -> {
            if (t < t0) return true;
            float f = prog(t, t0, dur);
            if (f >= 1f) return false;
            brilho(c, x, y, r * (0.6f + 0.6f * saida(f)), cor, 0.85f * (1f - f));
            disco(c, x, y, r * 0.1f * (1f - f), Color.WHITE, 0.7f * (1f - f));
            return true;
        });
    }

    /** Lampejo colorido em cima da carta atingida. */
    private void lampejoCarta(float t0, float dur, float[] a, int cor, float forca) {
        elementos.add((c, t) -> {
            if (t < t0) return true;
            float f = prog(t, t0, dur);
            if (f >= 1f) return false;
            p.setShader(null);
            p.setStyle(Paint.Style.FILL);
            p.setColor(comAlfa(cor, forca * 0.45f * (1f - f) * (1f - f)));
            float w = a[2] / 2f, h = a[3] / 2f;
            c.drawRoundRect(new RectF(a[0] - w, a[1] - h, a[0] + w, a[1] + h), 8 * dp, 8 * dp, p);
            return true;
        });
    }

    /** Escurece a tela (para raios e magias grandes). */
    private void escurecer(float t0, float dur, float forca) {
        elementos.add((c, t) -> {
            if (t < t0) return true;
            float f = prog(t, t0, dur);
            if (f >= 1f) return false;
            float a = forca * (float) Math.sin(Math.PI * f);
            c.drawColor(comAlfa(0x05060C, a));
            return true;
        });
    }

    /** Ponto numa curva quadrática A→C→B. */
    private static float bez(float a, float ctrl, float b, float u) {
        float v = 1f - u;
        return v * v * a + 2f * v * u * ctrl + u * u * b;
    }

    /** Projétil numa curva, com rastro de bolinhas e um desenho de "cabeça". */
    private interface Cabeca {
        void desenhar(Canvas c, float x, float y, float angulo, float t);
    }

    private void projetil(float t0, float dur, float ax, float ay, float cx, float cy, float bx, float by,
                          boolean acelera, int corRastro, float raioRastro, int passosRastro, float espacoRastro,
                          Cabeca cabeca) {
        elementos.add((c, t) -> {
            if (t < t0) return true;
            float f = prog(t, t0, dur);
            if (f >= 1f) return false;
            for (int i = passosRastro; i >= 1; i--) {
                float fu = f - i * espacoRastro;
                if (fu < 0) continue;
                float u = acelera ? entrada(fu) : saida(fu);
                float a = 1f - i / (float) (passosRastro + 1);
                float rx = bez(ax, cx, bx, u), ry = bez(ay, cy, by, u);
                brilho(c, rx, ry, raioRastro * dp * (0.5f + 0.9f * a), corRastro, a * 0.7f);
                disco(c, rx, ry, raioRastro * dp * 0.28f * a, corRastro, a);
            }
            float u = acelera ? entrada(f) : saida(f);
            float x = bez(ax, cx, bx, u), y = bez(ay, cy, by, u);
            float u2 = Math.min(1f, u + 0.02f);
            float ang = (float) Math.atan2(bez(ay, cy, by, u2) - y, bez(ax, cx, bx, u2) - x);
            cabeca.desenhar(c, x, y, ang, t);
            return true;
        });
    }

    /** Raio quebrado entre dois pontos; o traçado muda a cada ~60 ms. */
    private void raio(float t0, float dur, float ax, float ay, float bx, float by, int cor, float largura, int galhos) {
        long semente = rnd.nextLong();
        elementos.add((c, t) -> {
            if (t < t0) return true;
            float f = prog(t, t0, dur);
            if (f >= 1f) return false;
            Random r = new Random(semente + (long) ((t - t0) / 60f));
            float a = f < 0.15f ? f / 0.15f : (1f - f) / 0.85f;
            a *= 0.75f + 0.25f * r.nextFloat();
            Path path = caminhoRaio(r, ax, ay, bx, by, 9);
            pTraco.setShader(null);
            pTraco.setColor(comAlfa(cor, a * 0.35f));
            pTraco.setStrokeWidth(largura * 4.5f * dp);
            c.drawPath(path, pTraco);
            pTraco.setColor(comAlfa(cor, a));
            pTraco.setStrokeWidth(largura * 1.6f * dp);
            c.drawPath(path, pTraco);
            pTraco.setColor(comAlfa(Color.WHITE, a));
            pTraco.setStrokeWidth(largura * 0.6f * dp);
            c.drawPath(path, pTraco);
            for (int g = 0; g < galhos; g++) {
                float u = 0.25f + r.nextFloat() * 0.6f;
                float sx = ax + (bx - ax) * u, sy = ay + (by - ay) * u;
                float comp = (float) Math.hypot(bx - ax, by - ay) * 0.25f;
                float ang = (float) Math.atan2(by - ay, bx - ax) + (r.nextBoolean() ? 1 : -1) * (0.5f + r.nextFloat() * 0.6f);
                Path ramo = caminhoRaio(r, sx, sy, sx + (float) Math.cos(ang) * comp, sy + (float) Math.sin(ang) * comp, 4);
                pTraco.setColor(comAlfa(cor, a * 0.7f));
                pTraco.setStrokeWidth(largura * 0.8f * dp);
                c.drawPath(ramo, pTraco);
            }
            return true;
        });
    }

    private Path caminhoRaio(Random r, float ax, float ay, float bx, float by, int segs) {
        Path path = new Path();
        path.moveTo(ax, ay);
        float dx = bx - ax, dy = by - ay;
        float len = (float) Math.hypot(dx, dy);
        float nx = -dy / Math.max(1f, len), ny = dx / Math.max(1f, len);
        for (int i = 1; i < segs; i++) {
            float u = i / (float) segs;
            float desvio = (r.nextFloat() - 0.5f) * len * 0.16f;
            path.lineTo(ax + dx * u + nx * desvio, ay + dy * u + ny * desvio);
        }
        path.lineTo(bx, by);
        return path;
    }

    /** Corte: arco que se desenha rápido, grosso no meio e fino nas pontas, e some. */
    private void corte(float t0, float dur, float x, float y, float raio, float angIni, float angVarredura,
                       int cor, float largura) {
        elementos.add((c, t) -> {
            if (t < t0) return true;
            float f = prog(t, t0, dur);
            if (f >= 1f) return false;
            float desenho = saida(cl(f / 0.45f));
            float some = cl((f - 0.35f) / 0.65f);
            RectF oval = new RectF(x - raio, y - raio, x + raio, y + raio);
            int passos = 5;
            for (int i = 0; i < passos; i++) {
                float w = largura * dp * (1f - i / (float) passos);
                float ini = angIni + angVarredura * (0.5f - 0.5f * (1f - i / (float) passos)) * 0.4f;
                pTraco.setShader(null);
                pTraco.setColor(comAlfa(i == passos - 1 ? Color.WHITE : cor, (1f - some) * (0.35f + 0.65f * i / passos)));
                pTraco.setStrokeWidth(w);
                c.drawArc(oval, ini + angVarredura * some, angVarredura * (desenho - some) * 0.98f, false, pTraco);
            }
            return true;
        });
    }

    /** Silhueta desenhada por um Path (já em coordenadas locais, centrada em 0,0). */
    private void silhueta(Canvas c, Path forma, float x, float y, float escala, float angulo, int cor, float a,
                          int corBorda) {
        c.save();
        c.translate(x, y);
        c.rotate((float) Math.toDegrees(angulo));
        c.scale(escala, escala);
        p.setShader(null);
        p.setStyle(Paint.Style.FILL);
        p.setColor(comAlfa(cor, a));
        c.drawPath(forma, p);
        if (corBorda != 0) {
            pTraco.setShader(null);
            pTraco.setColor(comAlfa(corBorda, a));
            pTraco.setStrokeWidth(1.5f / escala * dp);
            c.drawPath(forma, pTraco);
        }
        c.restore();
    }

    // ---- formas (unidade ~ 1 = 1 dp antes da escala) ----

    private Path formaMaca(float r) {
        Path path = new Path();
        path.addCircle(0, 0, r, Path.Direction.CW);
        for (int i = 0; i < 8; i++) {
            double a = Math.PI * 2 * i / 8;
            float bx = (float) Math.cos(a), by = (float) Math.sin(a);
            float px = -by, py = bx;
            Path ponta = new Path();
            ponta.moveTo(bx * r * 0.8f + px * r * 0.28f, by * r * 0.8f + py * r * 0.28f);
            ponta.lineTo(bx * r * 1.55f, by * r * 1.55f);
            ponta.lineTo(bx * r * 0.8f - px * r * 0.28f, by * r * 0.8f - py * r * 0.28f);
            ponta.close();
            path.addPath(ponta);
        }
        return path;
    }

    private Path formaMartelo(float s) {
        Path path = new Path();
        path.addRoundRect(new RectF(-s * 0.9f, -s * 0.45f, s * 0.9f, s * 0.45f), s * 0.15f, s * 0.15f, Path.Direction.CW);
        path.addRect(new RectF(-s * 0.12f, s * 0.4f, s * 0.12f, s * 2.2f), Path.Direction.CW);
        return path;
    }

    private Path formaMorcego(float s, float bater) {
        Path path = new Path();
        float asa = s * (0.6f + 0.4f * bater);
        path.moveTo(0, -s * 0.25f);
        path.quadTo(s * 0.6f, -asa, s * 1.3f, -asa * 0.6f);
        path.quadTo(s * 1.0f, -s * 0.05f, s * 1.1f, s * 0.25f);
        path.quadTo(s * 0.6f, 0, s * 0.35f, s * 0.35f);
        path.lineTo(0, s * 0.2f);
        path.lineTo(-s * 0.35f, s * 0.35f);
        path.quadTo(-s * 0.6f, 0, -s * 1.1f, s * 0.25f);
        path.quadTo(-s * 1.0f, -s * 0.05f, -s * 1.3f, -asa * 0.6f);
        path.quadTo(-s * 0.6f, -asa, 0, -s * 0.25f);
        path.close();
        return path;
    }

    private Path formaCaveira(float s) {
        Path path = new Path();
        path.addCircle(0, -s * 0.1f, s, Path.Direction.CW);
        path.addRoundRect(new RectF(-s * 0.55f, s * 0.5f, s * 0.55f, s * 1.05f), s * 0.2f, s * 0.2f, Path.Direction.CW);
        return path;
    }

    private void olhosCaveira(Canvas c, float x, float y, float s, float ang, int cor, float a) {
        c.save();
        c.translate(x, y);
        c.rotate((float) Math.toDegrees(ang));
        disco(c, -s * 0.38f, -s * 0.05f, s * 0.26f, cor, a);
        disco(c, s * 0.38f, -s * 0.05f, s * 0.26f, cor, a);
        c.restore();
    }

    private Path formaCristal(float s) {
        Path path = new Path();
        path.moveTo(0, -s * 1.6f);
        path.lineTo(s * 0.45f, -s * 0.2f);
        path.lineTo(0, s * 1.2f);
        path.lineTo(-s * 0.45f, -s * 0.2f);
        path.close();
        return path;
    }

    private Path formaGarra(float s) {
        Path path = new Path();
        path.moveTo(-s * 0.2f, -s * 1.4f);
        path.quadTo(s * 0.7f, -s * 0.5f, s * 0.1f, s * 1.4f);
        path.quadTo(s * 0.25f, -s * 0.3f, -s * 0.2f, -s * 1.4f);
        path.close();
        return path;
    }

    private Path formaAbelha(float s) {
        Path path = new Path();
        path.addOval(new RectF(-s, -s * 0.6f, s, s * 0.6f), Path.Direction.CW);
        path.moveTo(s, 0);
        path.lineTo(s * 1.5f, 0);
        path.lineTo(s, s * 0.15f);
        path.close();
        return path;
    }

    private Path formaPresas(float s) {
        Path path = new Path();
        for (int i = -2; i <= 2; i++) {
            float x = i * s * 0.42f;
            path.moveTo(x - s * 0.16f, 0);
            path.lineTo(x, s * (Math.abs(i) == 1 ? 0.95f : 0.6f));
            path.lineTo(x + s * 0.16f, 0);
            path.close();
        }
        path.addRect(new RectF(-s * 1.05f, -s * 0.18f, s * 1.05f, s * 0.02f), Path.Direction.CW);
        return path;
    }

    // ===================== receitas =====================

    private void montar() {
        switch (carta + ":" + variante) {
            case "carta_clava:1": clavaSismica(); break;
            case "carta_clava:2": clavaVarredura(); break;
            case "carta_fantasma:1": fantasmaMarteloEspectral(); break;
            case "carta_fantasma:2": fantasmaDescargaVerde(); break;
            case "carta_bola_fogo:1": bolaFogoMeteoro(); break;
            case "carta_bola_fogo:2": bolaFogoRajadaTripla(); break;
            case "carta_baunica_b:1": espiritoSerpente(); break;
            case "carta_baunica_b:2": espiritoCaveira(); break;
            case "dalcur_a:1": morcegoEnxame(); break;
            case "dalcur_a:2": morcegoPresas(); break;
            case "belia_a:1": abelhaFerrao(); break;
            case "belia_a:2": abelhaZigueZague(); break;
            case "carta_magia3:1": vorticeRedemoinho(); break;
            case "carta_magia3:2": vorticeLaminas(); break;
            case "carta_souzar_a:1": tempestadeCeu(); break;
            case "carta_souzar_a:2": tempestadeCorrente(); break;
            case "lufor_a:1": garraTresCortes(); break;
            case "lufor_a:2": garraFantasma(); break;
            case "veigar_b:1": cristaisChuva(); break;
            case "veigar_b:2": cristaisPrisao(); break;
            case "baunica_a:1": caveirasNuvem(); break;
            case "baunica_a:2": caveirasEspiral(); break;
            default:
                impactoEm(0);
                secundarioEm(0);
                fimEm(10);
                break;
        }
    }

    // ---------- Clava (maça azul) ----------

    /** V1: a cabeça da maça despenca do alto em cada alvo; tremor de pedra e estilhaços. */
    private void clavaSismica() {
        final int azul = 0x7FC8FF, aco = 0x6A7C92;
        float s = escala();
        for (int i = 0; i < alvos.size(); i++) {
            float[] a = alvo(i);
            float t0 = i * 90f;
            float queda = 380f;
            float yIni = a[1] - getAlturaTela() * 0.45f;
            Path maca = formaMaca(s * 0.22f);
            elementos.add((c, t) -> {
                if (t < t0) return true;
                float f = prog(t, t0, queda);
                float fSome = prog(t, t0 + queda, 260f);
                if (fSome >= 1f) return false;
                float y = yIni + (a[1] - yIni) * entrada(f);
                float alfa = 1f - fSome;
                // rastro de velocidade
                for (int k = 1; k <= 4; k++) {
                    float yk = yIni + (a[1] - yIni) * entrada(Math.max(0f, f - k * 0.06f));
                    brilho(c, a[0], yk, s * 0.3f, azul, 0.18f * alfa * (1f - k / 5f));
                }
                brilho(c, a[0], y, s * 0.6f, azul, 0.4f * alfa);
                silhueta(c, maca, a[0], y, 1f, t * 0.004f, aco, alfa, 0xDDEEFF);
                disco(c, a[0] - s * 0.06f, y - s * 0.06f, s * 0.06f, 0xE6F2FF, 0.8f * alfa);
                return true;
            });
            float tImp = t0 + queda;
            clarao(tImp, 320f, a[0], a[1], s * 0.75f, azul);
            onda(tImp, 520f, a[0], a[1] + a[3] * 0.3f, s * 0.9f, 6f, azul, 0.35f);
            onda(tImp + 80f, 600f, a[0], a[1] + a[3] * 0.3f, s * 1.25f, 3f, 0xCFE8FF, 0.35f);
            faiscas(tImp, a[0], a[1], 18, 250, 700, 1400, 700, 3.2f, 0x9AA9BA, 0xDDE6EF, 180, 360);
            faiscas(tImp, a[0], a[1], 14, 300, 900, 600, 450, 2.2f, azul, Color.WHITE, 0, 360);
            lampejoCarta(tImp, 300f, a, 0xBFE3FF, 0.55f);
        }
        impactoEm(380f);
        fimEm(380f + alvos.size() * 90f + 700f);
    }

    /** V2: um arco largo de aço varre a fileira da esquerda para a direita. */
    private void clavaVarredura() {
        final int azul = 0x6FB8FF;
        float minX = Float.MAX_VALUE, maxX = -Float.MAX_VALUE, cy = 0;
        for (float[] a : alvos) {
            minX = Math.min(minX, a[0] - a[2] / 2f);
            maxX = Math.max(maxX, a[0] + a[2] / 2f);
            cy += a[1];
        }
        if (alvos.isEmpty()) {
            minX = getLarguraTela() * 0.2f;
            maxX = getLarguraTela() * 0.8f;
            cy = getAlturaTela() * 0.35f;
        } else {
            cy /= alvos.size();
        }
        float centroX = (minX + maxX) / 2f;
        float raio = Math.max((maxX - minX) * 0.75f, escala() * 1.3f);
        float pivoY = cy + raio * 0.85f;
        corte(0, 520f, centroX, pivoY, raio, 200f, 140f, azul, 26f);
        corte(60, 520f, centroX, pivoY, raio * 0.9f, 205f, 130f, 0xD8EEFF, 10f);
        for (int i = 0; i < alvos.size(); i++) {
            float[] a = alvo(i);
            float frac = (a[0] - minX) / Math.max(1f, maxX - minX);
            float tImp = 120f + 220f * frac;
            clarao(tImp, 280f, a[0], a[1], escala() * 0.6f, azul);
            faiscas(tImp, a[0], a[1], 16, 350, 1000, 900, 500, 2.4f, azul, Color.WHITE, -40, 40);
            lampejoCarta(tImp, 260f, a, 0xCFE8FF, 0.5f);
        }
        impactoEm(220f);
        fimEm(900f);
    }

    // ---------- Fantasma (martelo de raio verde) ----------

    /** V1: um martelo espectral verde surge acima da fileira e bate; anel de ectoplasma. */
    private void fantasmaMarteloEspectral() {
        final int verde = 0x5CFF8A;
        float[] centro = centroAlvos();
        float s = escala() * 0.45f;
        Path martelo = formaMartelo(1f);
        elementos.add((c, t) -> {
            float fSurge = prog(t, 0, 300f);
            float fBate = prog(t, 300f, 220f);
            float fSome = prog(t, 520f, 380f);
            if (fSome >= 1f) return false;
            float ang = (float) Math.toRadians(-70f + 70f * entrada(fBate) + 180f);
            float px = centro[0] + s * 1.6f, py = centro[1] + s * 2.4f;
            float alfa = fSurge * (1f - fSome) * 0.75f;
            brilho(c, centro[0], centro[1], s * 3.2f, verde, alfa * 0.4f);
            c.save();
            c.translate(px, py);
            c.rotate((float) Math.toDegrees(ang) - 90f);
            c.translate(0, -s * 2.2f);
            c.scale(s, s);
            p.setShader(null);
            p.setStyle(Paint.Style.FILL);
            p.setColor(comAlfa(verde, alfa * 0.55f));
            c.drawPath(martelo, p);
            pTraco.setColor(comAlfa(0xC8FFD8, alfa));
            pTraco.setStrokeWidth(2f * dp / s);
            c.drawPath(martelo, pTraco);
            c.restore();
            return true;
        });
        for (int i = 0; i < alvos.size(); i++) {
            float[] a = alvo(i);
            clarao(520f, 360f, a[0], a[1], escala() * 0.7f, verde);
            faiscas(520f, a[0], a[1], 14, 120, 420, -300, 900, 3.5f, verde, 0xE8FFF0, 0, 360);
            lampejoCarta(520f, 360f, a, verde, 0.45f);
        }
        onda(520f, 650f, centro[0], centro[1] + escala() * 0.5f, centro[2] * 0.75f + escala(), 7f, verde, 0.32f);
        impactoEm(520f);
        fimEm(1150f);
    }

    /** V2: descargas verdes caem do alto e se ramificam pelas cartas da fileira. */
    private void fantasmaDescargaVerde() {
        final int verde = 0x6CFF7A;
        escurecer(0, 900f, 0.35f);
        for (int i = 0; i < alvos.size(); i++) {
            float[] a = alvo(i);
            float t0 = 120f + i * 110f;
            raio(t0, 420f, a[0] + (rnd.nextFloat() - 0.5f) * a[2], a[1] - getAlturaTela() * 0.4f, a[0], a[1], verde, 3.2f, 3);
            raio(t0 + 140f, 300f, a[0] - a[2] * 0.4f, a[1] - a[3] * 0.4f, a[0] + a[2] * 0.4f, a[1] + a[3] * 0.4f, verde, 1.6f, 1);
            clarao(t0, 320f, a[0], a[1], escala() * 0.65f, verde);
            faiscas(t0, a[0], a[1], 16, 300, 900, 700, 450, 2.2f, verde, Color.WHITE, 0, 360);
            lampejoCarta(t0, 300f, a, 0xD8FFD8, 0.5f);
        }
        impactoEm(140f);
        fimEm(260f + alvos.size() * 110f + 600f);
    }

    // ---------- Bola de fogo ----------

    /** V1: meteoro que desce do canto superior com cauda longa e explode com brasas. */
    private void bolaFogoMeteoro() {
        final int laranja = 0xFF7A1A, amarelo = 0xFFD45A;
        float[] a = alvo(0);
        float s = escala();
        float ax = a[0] - getLarguraTela() * 0.55f, ay = a[1] - getAlturaTela() * 0.42f;
        projetil(0, 520f, ax, ay, (ax + a[0]) / 2f, (ay + a[1]) / 2f, a[0], a[1], true, laranja, 26f, 14, 0.035f,
                (c, x, y, ang, t) -> {
                    brilho(c, x, y, s * 0.7f, laranja, 0.9f);
                    disco(c, x, y, s * 0.2f, laranja, 1f);
                    disco(c, x, y, s * 0.14f, amarelo, 1f);
                    disco(c, x, y, s * 0.07f, 0xFFF6E0, 1f);
                });
        clarao(520f, 420f, a[0], a[1], s * 1.3f, laranja);
        clarao(520f, 260f, a[0], a[1], s * 0.7f, amarelo);
        onda(520f, 560f, a[0], a[1], s * 1.4f, 8f, laranja, 0.55f);
        faiscas(520f, a[0], a[1], 30, 300, 1100, 900, 900, 3f, laranja, amarelo, 0, 360);
        faiscas(560f, a[0], a[1] - s * 0.2f, 12, 40, 160, -120, 1400, 6f, 0x3A2A22, 0x5A4030, 200, 340);
        lampejoCarta(520f, 360f, a, 0xFFB070, 0.6f);
        impactoEm(520f);
        fimEm(1300f);
    }

    /** V2: três bolas menores saem da mão em arcos diferentes e convergem no alvo. */
    private void bolaFogoRajadaTripla() {
        final int laranja = 0xFF6A10, amarelo = 0xFFE07A;
        float[] a = alvo(0);
        float s = escala();
        float x0 = origemX(), y0 = origemY();
        float[] desvios = {-0.55f, 0f, 0.55f};
        for (int i = 0; i < 3; i++) {
            float t0 = i * 110f;
            float cx = (x0 + a[0]) / 2f + desvios[i] * getLarguraTela() * 0.7f;
            float cy = (y0 + a[1]) / 2f - s * 0.4f;
            projetil(t0, 480f, x0, y0, cx, cy, a[0], a[1], false, laranja, 20f, 10, 0.035f,
                    (c, x, y, ang, t) -> {
                        brilho(c, x, y, s * 0.42f, laranja, 0.9f);
                        disco(c, x, y, s * 0.12f, laranja, 1f);
                        disco(c, x, y, s * 0.07f, amarelo, 1f);
                    });
            float tImp = t0 + 480f;
            clarao(tImp, 240f, a[0], a[1], s * 0.6f, laranja);
            faiscas(tImp, a[0], a[1], 10, 250, 700, 800, 500, 2.4f, laranja, amarelo, 0, 360);
        }
        float tFinal = 2 * 110f + 480f;
        clarao(tFinal, 420f, a[0], a[1], s * 1.2f, amarelo);
        onda(tFinal, 520f, a[0], a[1], s * 1.2f, 6f, laranja, 0.6f);
        lampejoCarta(tFinal, 380f, a, 0xFFC080, 0.6f);
        impactoEm(tFinal);
        fimEm(tFinal + 700f);
    }

    // ---------- Espíritos (carta_baunica_b) ----------

    /** V1: fiapo verde que serpenteia até o alvo e estoura em anéis de fumaça. */
    private void espiritoSerpente() {
        final int verde = 0x8CFF5A;
        float[] a = alvo(0);
        float s = escala();
        float x0 = origemX(), y0 = origemY();
        float dur = 620f;
        float onda = (rnd.nextBoolean() ? 1 : -1) * s * 0.45f;
        elementos.add((c, t) -> {
            float f = prog(t, 0, dur);
            if (f >= 1f) return false;
            for (int i = 16; i >= 0; i--) {
                float fu = f - i * 0.022f;
                if (fu < 0) continue;
                float u = saida(fu);
                float bx = x0 + (a[0] - x0) * u, by = y0 + (a[1] - y0) * u;
                float dx = a[0] - x0, dy = a[1] - y0, len = (float) Math.hypot(dx, dy);
                float nx = -dy / len, ny = dx / len;
                float off = (float) Math.sin(u * Math.PI * 3f) * onda * (1f - u);
                float alfa = 1f - i / 17f;
                brilho(c, bx + nx * off, by + ny * off, s * 0.16f * (0.4f + alfa), verde, alfa * 0.8f);
                if (i == 0) disco(c, bx + nx * off, by + ny * off, s * 0.05f, 0xF0FFE0, 1f);
            }
            return true;
        });
        for (int k = 0; k < 3; k++) onda(dur + k * 90f, 520f, a[0], a[1], s * (0.45f + 0.25f * k), 5f, verde, 1f);
        faiscas(dur, a[0], a[1], 14, 60, 260, -250, 900, 4f, verde, 0xE8FFD8, 0, 360);
        lampejoCarta(dur, 320f, a, verde, 0.4f);
        impactoEm(dur);
        fimEm(dur + 500f);
    }

    /** V2: caveira verde brilhante que voa reto com rastro de cópias e se desfaz no alvo. */
    private void espiritoCaveira() {
        final int verde = 0x9CFF4A;
        float[] a = alvo(0);
        float s = escala();
        float x0 = origemX(), y0 = origemY();
        float dur = 520f;
        Path caveira = formaCaveira(s * 0.2f);
        elementos.add((c, t) -> {
            float f = prog(t, 0, dur);
            if (f >= 1f) return false;
            for (int i = 5; i >= 0; i--) {
                float fu = Math.max(0, f - i * 0.05f);
                float u = entrada(fu);
                float x = x0 + (a[0] - x0) * u, y = y0 + (a[1] - y0) * u;
                float alfa = i == 0 ? 1f : 0.35f * (1f - i / 6f);
                float bal = (float) Math.sin(t * 0.03f) * 0.15f;
                brilho(c, x, y, s * 0.5f, verde, alfa * 0.7f);
                silhueta(c, caveira, x, y, 1f, bal, 0xE6FFD0, alfa, 0);
                if (i == 0) olhosCaveira(c, x, y, s * 0.2f, bal, 0x1C4A10, alfa);
            }
            return true;
        });
        clarao(dur, 320f, a[0], a[1], s * 0.8f, verde);
        faiscas(dur, a[0], a[1], 22, 200, 700, 300, 700, 2.6f, verde, 0xF0FFE0, 0, 360);
        lampejoCarta(dur, 300f, a, verde, 0.45f);
        impactoEm(dur);
        fimEm(dur + 600f);
    }

    // ---------- Sanguessuga (morcegos) ----------

    /** V1: um pequeno enxame de morcegos roxos voa batendo as asas e morde o alvo. */
    private void morcegoEnxame() {
        final int roxo = 0xB24DFF;
        float[] a = alvo(0);
        float s = escala();
        float x0 = origemX(), y0 = origemY();
        float dur = 560f;
        for (int k = 0; k < 3; k++) {
            float dx = (rnd.nextFloat() - 0.5f) * s * 0.9f, dy = (rnd.nextFloat() - 0.5f) * s * 0.5f;
            float t0 = k * 50f;
            float cx = (x0 + a[0]) / 2f + dx * 2.5f, cy = (y0 + a[1]) / 2f + dy;
            float tam = s * (0.17f + 0.04f * k);
            projetil(t0, dur, x0 + dx * 0.3f, y0, cx, cy, a[0] + dx * 0.3f, a[1] + dy * 0.3f, false, roxo, 8f, 6, 0.05f,
                    (c, x, y, ang, t) -> {
                        float bater = (float) Math.abs(Math.sin(t * 0.045f));
                        brilho(c, x, y, tam * 2.4f, roxo, 0.5f);
                        silhueta(c, formaMorcego(tam, bater), x, y, 1f, 0, 0x4A1A66, 1f, 0xE6B8FF);
                        disco(c, x - tam * 0.12f, y - tam * 0.02f, tam * 0.06f, 0xFF4060, 1f);
                        disco(c, x + tam * 0.12f, y - tam * 0.02f, tam * 0.06f, 0xFF4060, 1f);
                    });
        }
        float tImp = dur + 100f;
        clarao(tImp, 280f, a[0], a[1], s * 0.6f, roxo);
        faiscas(tImp, a[0], a[1], 12, 100, 380, 900, 600, 3f, 0xD0203A, 0xFF6070, 0, 360);
        lampejoCarta(tImp, 300f, a, 0x9A30FF, 0.45f);
        impactoEm(tImp);
        fimEm(tImp + 550f);
    }

    /** V2: presas roxas aparecem sobre o alvo e fecham; gotas sobem de volta para o herói. */
    private void morcegoPresas() {
        final int roxo = 0xA040FF, sangue = 0xE0203A;
        float[] a = alvo(0);
        float s = escala() * 0.28f;
        Path presas = formaPresas(1f);
        elementos.add((c, t) -> {
            float fSurge = prog(t, 0, 220f);
            float fFecha = prog(t, 220f, 160f);
            float fSome = prog(t, 520f, 300f);
            if (fSome >= 1f) return false;
            float abertura = s * 1.4f * (1f - saida(fFecha)) + s * 0.1f;
            float alfa = fSurge * (1f - fSome);
            brilho(c, a[0], a[1], s * 3f, roxo, alfa * 0.4f);
            silhueta(c, presas, a[0], a[1] - abertura, s, 0, 0xF4ECFF, alfa, roxo);
            silhueta(c, presas, a[0], a[1] + abertura, s, (float) Math.PI, 0xF4ECFF, alfa, roxo);
            return true;
        });
        clarao(380f, 260f, a[0], a[1], escala() * 0.55f, sangue);
        faiscas(380f, a[0], a[1], 14, 150, 450, 900, 550, 3f, sangue, 0xFF7080, 0, 360);
        lampejoCarta(380f, 280f, a, sangue, 0.4f);
        float hx = getLarguraTela() / 2f, hy = getAlturaTela() * 0.78f;
        for (int k = 0; k < 6; k++) {
            float t0 = 480f + k * 60f;
            float dx = (rnd.nextFloat() - 0.5f) * escala() * 0.6f;
            projetil(t0, 520f, a[0] + dx, a[1], a[0] + dx * 3f, (a[1] + hy) / 2f, hx, hy, true, sangue, 5f, 5, 0.04f,
                    (c, x, y, ang, t) -> disco(c, x, y, 4f * dp, sangue, 0.95f));
        }
        impactoEm(380f);
        fimEm(1350f);
    }

    // ---------- Colmeia (abelha) ----------

    /** V1: ferrão dourado em linha reta com faíscas de mel; flash hexagonal no alvo. */
    private void abelhaFerrao() {
        final int dourado = 0xFFC21A;
        float[] a = alvo(0);
        float s = escala();
        float x0 = a[0] + (rnd.nextFloat() - 0.5f) * getLarguraTela() * 0.4f, y0 = 40f * dp;
        float dur = 300f;
        projetil(0, dur, x0, y0, (x0 + a[0]) / 2f, (y0 + a[1]) / 2f, a[0], a[1], true, dourado, 7f, 10, 0.03f,
                (c, x, y, ang, t) -> {
                    c.save();
                    c.translate(x, y);
                    c.rotate((float) Math.toDegrees(ang));
                    pTraco.setShader(null);
                    pTraco.setColor(comAlfa(0xFFF0B0, 1f));
                    pTraco.setStrokeWidth(3f * dp);
                    c.drawLine(-s * 0.14f, 0, s * 0.04f, 0, pTraco);
                    c.restore();
                    brilho(c, x, y, s * 0.12f, dourado, 0.8f);
                });
        hexagono(dur, 360f, a[0], a[1], s * 0.4f, dourado);
        faiscas(dur, a[0], a[1], 10, 120, 420, 700, 450, 2.2f, dourado, 0xFFF4C0, 0, 360);
        impactoEm(dur);
        fimEm(dur + 450f);
    }

    /** V2: abelha que voa em zigue-zague, com asas em borrão, e pica com estouro hexagonal. */
    private void abelhaZigueZague() {
        final int dourado = 0xFFB800;
        float[] a = alvo(0);
        float s = escala();
        float x0 = a[0] + (rnd.nextFloat() - 0.5f) * getLarguraTela() * 0.5f, y0 = 40f * dp;
        float dur = 620f;
        float tam = s * 0.11f;
        Path corpo = formaAbelha(1f);
        elementos.add((c, t) -> {
            float f = prog(t, 0, dur);
            if (f >= 1f) return false;
            float u = saida(f);
            float x = x0 + (a[0] - x0) * u + (float) Math.sin(f * Math.PI * 7f) * s * 0.25f * (1f - f);
            float y = y0 + (a[1] - y0) * u;
            float asa = (float) Math.abs(Math.sin(t * 0.09f));
            brilho(c, x, y, tam * 4f, dourado, 0.35f);
            p.setStyle(Paint.Style.FILL);
            p.setShader(null);
            p.setColor(comAlfa(0xFFFFFF, 0.45f));
            c.drawOval(new RectF(x - tam * 0.9f, y - tam * (1.1f + asa), x + tam * 0.1f, y - tam * 0.2f), p);
            c.drawOval(new RectF(x - tam * 0.1f, y - tam * (1.1f + asa), x + tam * 0.9f, y - tam * 0.2f), p);
            silhueta(c, corpo, x, y, tam, (float) Math.atan2(a[1] - y, a[0] - x), dourado, 1f, 0x3A2600);
            return true;
        });
        hexagono(dur, 420f, a[0], a[1], s * 0.5f, dourado);
        hexagono(dur + 70f, 420f, a[0], a[1], s * 0.75f, 0xFFE070);
        faiscas(dur, a[0], a[1], 12, 150, 500, 900, 500, 2.4f, dourado, 0xFFF6D0, 0, 360);
        impactoEm(dur);
        fimEm(dur + 520f);
    }

    private void hexagono(float t0, float dur, float x, float y, float rMax, int cor) {
        elementos.add((c, t) -> {
            if (t < t0) return true;
            float f = prog(t, t0, dur);
            if (f >= 1f) return false;
            float r = rMax * saida(f);
            Path h = new Path();
            for (int i = 0; i < 6; i++) {
                double ang = Math.PI / 3 * i + Math.PI / 6;
                float px = x + (float) Math.cos(ang) * r, py = y + (float) Math.sin(ang) * r;
                if (i == 0) h.moveTo(px, py); else h.lineTo(px, py);
            }
            h.close();
            pTraco.setShader(null);
            pTraco.setColor(comAlfa(cor, 1f - f));
            pTraco.setStrokeWidth(4f * dp * (1f - f * 0.5f));
            c.drawPath(h, pTraco);
            p.setStyle(Paint.Style.FILL);
            p.setShader(null);
            p.setColor(comAlfa(cor, (1f - f) * 0.25f));
            c.drawPath(h, p);
            return true;
        });
    }

    // ---------- Vórtice ----------

    /** V1: redemoinho ciano que suga partículas sobre o alvo e explode para os outros. */
    private void vorticeRedemoinho() {
        final int ciano = 0x3FF0FF;
        float[] a = alvo(0);
        float s = escala();
        float dur = 700f;
        elementos.add((c, t) -> {
            float f = prog(t, 0, dur);
            float fSome = prog(t, dur, 260f);
            if (fSome >= 1f) return false;
            float alfa = cl(f / 0.2f) * (1f - fSome);
            brilho(c, a[0], a[1], s * 0.9f, ciano, alfa * 0.35f);
            for (int braco = 0; braco < 3; braco++) {
                Path espiral = new Path();
                for (int k = 0; k <= 40; k++) {
                    float u = k / 40f;
                    float ang = (float) (braco * Math.PI * 2 / 3 + u * Math.PI * 3 + t * 0.012f);
                    float r = s * 0.75f * (1f - u) * (1f - 0.4f * f);
                    float px = a[0] + (float) Math.cos(ang) * r, py = a[1] + (float) Math.sin(ang) * r * 0.8f;
                    if (k == 0) espiral.moveTo(px, py); else espiral.lineTo(px, py);
                }
                pTraco.setShader(null);
                pTraco.setColor(comAlfa(ciano, alfa * 0.8f));
                pTraco.setStrokeWidth(4f * dp);
                c.drawPath(espiral, pTraco);
                pTraco.setColor(comAlfa(Color.WHITE, alfa * 0.6f));
                pTraco.setStrokeWidth(1.5f * dp);
                c.drawPath(espiral, pTraco);
            }
            return true;
        });
        for (int k = 0; k < 18; k++) {
            float ang0 = rnd.nextFloat() * 6.28f, r0 = s * (0.9f + rnd.nextFloat() * 0.6f);
            float t0 = rnd.nextFloat() * 300f;
            elementos.add((c, t) -> {
                float f = prog(t, t0, 420f);
                if (t < t0) return true;
                if (f >= 1f) return false;
                float r = r0 * (1f - entrada(f));
                float ang = ang0 + f * 4f;
                disco(c, a[0] + (float) Math.cos(ang) * r, a[1] + (float) Math.sin(ang) * r, 3f * dp, 0xCFFFFF, 1f - f * 0.5f);
                return true;
            });
        }
        clarao(dur, 380f, a[0], a[1], s * 1.1f, ciano);
        lampejoCarta(dur, 320f, a, ciano, 0.5f);
        onda(dur, 620f, a[0], a[1], s * 2.2f, 7f, ciano, 0.6f);
        for (int i = 1; i < alvos.size(); i++) {
            float[] b = alvo(i);
            float tb = dur + 160f;
            clarao(tb, 300f, b[0], b[1], s * 0.6f, ciano);
            faiscas(tb, b[0], b[1], 10, 200, 600, 400, 450, 2.2f, ciano, Color.WHITE, 0, 360);
            lampejoCarta(tb, 280f, b, ciano, 0.4f);
        }
        impactoEm(dur);
        secundarioEm(dur + 160f);
        fimEm(dur + 800f);
    }

    /** V2: lâminas d'água orbitam o alvo, fecham num corte em X e a onda atinge os outros. */
    private void vorticeLaminas() {
        final int ciano = 0x2FD8FF;
        float[] a = alvo(0);
        float s = escala();
        float dur = 640f;
        for (int k = 0; k < 6; k++) {
            float ang0 = (float) (k * Math.PI / 3);
            elementos.add((c, t) -> {
                float f = prog(t, 0, dur);
                if (f >= 1f) return false;
                float r = s * 0.85f * (1f - entrada(f) * 0.85f);
                float ang = ang0 + f * 6f;
                float px = a[0] + (float) Math.cos(ang) * r, py = a[1] + (float) Math.sin(ang) * r * 0.7f;
                RectF oval = new RectF(px - s * 0.2f, py - s * 0.2f, px + s * 0.2f, py + s * 0.2f);
                pTraco.setShader(null);
                pTraco.setColor(comAlfa(ciano, cl(f / 0.15f) * 0.9f));
                pTraco.setStrokeWidth(5f * dp);
                c.drawArc(oval, (float) Math.toDegrees(ang) + 90f, 120f, false, pTraco);
                pTraco.setColor(comAlfa(Color.WHITE, cl(f / 0.15f) * 0.8f));
                pTraco.setStrokeWidth(2f * dp);
                c.drawArc(oval, (float) Math.toDegrees(ang) + 100f, 90f, false, pTraco);
                return true;
            });
        }
        corte(dur, 380f, a[0] - s * 0.6f, a[1] - s * 0.6f, s * 0.85f, 0f, 90f, ciano, 14f);
        corte(dur + 60f, 380f, a[0] + s * 0.6f, a[1] - s * 0.6f, s * 0.85f, 180f, -90f, ciano, 14f);
        clarao(dur + 60f, 320f, a[0], a[1], s * 0.9f, ciano);
        lampejoCarta(dur + 60f, 300f, a, 0xBFFBFF, 0.5f);
        onda(dur + 120f, 650f, a[0], a[1], s * 2.4f, 5f, ciano, 0.5f);
        for (int i = 1; i < alvos.size(); i++) {
            float[] b = alvo(i);
            float tb = dur + 260f;
            faiscas(tb, b[0], b[1], 12, 300, 800, 600, 450, 2.2f, ciano, Color.WHITE, 0, 360);
            lampejoCarta(tb, 280f, b, ciano, 0.45f);
        }
        impactoEm(dur + 60f);
        secundarioEm(dur + 260f);
        fimEm(dur + 900f);
    }

    // ---------- Tempestade (carta_souzar_a: todos) ----------

    /** V1: a tela escurece e raios caem do céu em cada inimigo, em sequência. */
    private void tempestadeCeu() {
        final int azul = 0x9AD8FF;
        escurecer(0, 1100f, 0.5f);
        for (int i = 0; i < alvos.size(); i++) {
            float[] a = alvo(i);
            float t0 = 200f + i * 130f;
            raio(t0, 380f, a[0] + (rnd.nextFloat() - 0.5f) * a[2] * 0.6f, 0, a[0], a[1], azul, 3.6f, 4);
            clarao(t0, 380f, a[0], a[1], escala() * 0.9f, azul);
            onda(t0, 450f, a[0], a[1] + a[3] * 0.35f, escala() * 0.8f, 4f, azul, 0.35f);
            faiscas(t0, a[0], a[1], 14, 300, 900, 800, 450, 2f, azul, Color.WHITE, 0, 360);
            lampejoCarta(t0, 280f, a, 0xEAF6FF, 0.6f);
        }
        elementos.add((c, t) -> {
            float f = prog(t, 200f, 120f);
            if (t > 360f) return false;
            if (t >= 200f) c.drawColor(comAlfa(0xFFFFFF, 0.25f * (1f - f)));
            return true;
        });
        impactoEm(200f);
        fimEm(200f + alvos.size() * 130f + 650f);
    }

    /** V2: um raio sai da mão e salta de inimigo em inimigo, em corrente. */
    private void tempestadeCorrente() {
        final int azul = 0x7FC4FF;
        float px = origemX(), py = origemY();
        for (int i = 0; i < alvos.size(); i++) {
            float[] a = alvo(i);
            float t0 = i * 150f;
            raio(t0, 420f, px, py, a[0], a[1], azul, 2.6f, 2);
            clarao(t0 + 60f, 300f, a[0], a[1], escala() * 0.7f, azul);
            faiscas(t0 + 60f, a[0], a[1], 12, 300, 800, 700, 400, 2f, azul, Color.WHITE, 0, 360);
            lampejoCarta(t0 + 60f, 260f, a, 0xDDF0FF, 0.55f);
            px = a[0];
            py = a[1];
        }
        impactoEm(60f);
        fimEm(alvos.size() * 150f + 600f);
    }

    // ---------- Garra (lufor_a) ----------

    /** V1: três cortes paralelos azul-gelo rasgam o alvo em diagonal, com estilhaços de gelo. */
    private void garraTresCortes() {
        final int gelo = 0x7FD6FF;
        float[] a = alvo(0);
        float s = escala();
        for (int k = 0; k < 3; k++) {
            float dx = (k - 1) * s * 0.22f;
            float t0 = k * 55f;
            elementos.add((c, t) -> {
                if (t < t0) return true;
                float f = prog(t, t0, 380f);
                if (f >= 1f) return false;
                float desenho = saida(cl(f / 0.35f));
                float alfa = 1f - cl((f - 0.4f) / 0.6f);
                float x1 = a[0] + dx - s * 0.35f, y1 = a[1] - a[3] * 0.38f;
                float x2 = a[0] + dx + s * 0.35f, y2 = a[1] + a[3] * 0.38f;
                float xe = x1 + (x2 - x1) * desenho, ye = y1 + (y2 - y1) * desenho;
                pTraco.setShader(null);
                pTraco.setColor(comAlfa(gelo, alfa * 0.45f));
                pTraco.setStrokeWidth(16f * dp);
                c.drawLine(x1, y1, xe, ye, pTraco);
                pTraco.setColor(comAlfa(gelo, alfa));
                pTraco.setStrokeWidth(7f * dp);
                c.drawLine(x1, y1, xe, ye, pTraco);
                pTraco.setColor(comAlfa(Color.WHITE, alfa));
                pTraco.setStrokeWidth(2.5f * dp);
                c.drawLine(x1, y1, xe, ye, pTraco);
                return true;
            });
        }
        Path cristal = formaCristal(1f);
        for (int k = 0; k < 10; k++) {
            float ang = rnd.nextFloat() * 6.28f, vel = (200 + rnd.nextFloat() * 500) * dp / 1000f;
            float rot = rnd.nextFloat() * 6f, tam = s * (0.03f + rnd.nextFloat() * 0.03f);
            elementos.add((c, t) -> {
                float tt = t - 150f;
                if (tt < 0) return true;
                if (tt > 600f) return false;
                float x = a[0] + (float) Math.cos(ang) * vel * tt;
                float y = a[1] + (float) Math.sin(ang) * vel * tt + 0.5f * 1200f * dp / 1e6f * tt * tt;
                silhueta(c, cristal, x, y, tam, rot + tt * 0.01f, 0xDFF6FF, 1f - tt / 600f, gelo);
                return true;
            });
        }
        lampejoCarta(150f, 320f, a, 0xCFF0FF, 0.55f);
        clarao(150f, 300f, a[0], a[1], s * 0.6f, gelo);
        impactoEm(150f);
        fimEm(850f);
    }

    /** V2: uma grande garra translúcida aparece e passa varrendo o alvo; explosão de geada. */
    private void garraFantasma() {
        final int gelo = 0x5AB8FF;
        float[] a = alvo(0);
        float s = escala();
        Path garra = formaGarra(1f);
        elementos.add((c, t) -> {
            float fSurge = prog(t, 0, 200f);
            float fGolpe = prog(t, 200f, 240f);
            float fSome = prog(t, 440f, 300f);
            if (fSome >= 1f) return false;
            float alfa = fSurge * (1f - fSome);
            float desloc = (-0.7f + 1.4f * saida(fGolpe)) * s;
            brilho(c, a[0] + desloc, a[1] + desloc * 0.6f, s * 0.9f, gelo, alfa * 0.3f);
            for (int k = 0; k < 4; k++) {
                float kx = (k - 1.5f) * s * 0.2f;
                silhueta(c, garra, a[0] + desloc + kx, a[1] + desloc * 0.6f - Math.abs(k - 1.5f) * s * 0.05f,
                        s * 0.32f, -0.5f, gelo, alfa * 0.85f, 0xE8F6FF);
            }
            return true;
        });
        clarao(320f, 380f, a[0], a[1], s * 0.9f, gelo);
        onda(320f, 520f, a[0], a[1], s * 1.1f, 5f, 0xCFEFFF, 0.8f);
        faiscas(320f, a[0], a[1], 22, 100, 520, 200, 800, 2.4f, 0xCFEFFF, Color.WHITE, 0, 360);
        lampejoCarta(320f, 320f, a, 0xD8F2FF, 0.55f);
        impactoEm(320f);
        fimEm(1000f);
    }

    // ---------- Pedras arcanas (veigar_b) ----------

    /** V1: chuva de cristais roxos caindo nos alvos e se estilhaçando. */
    private void cristaisChuva() {
        final int roxo = 0xB060FF;
        Path cristal = formaCristal(1f);
        float s = escala();
        for (int i = 0; i < alvos.size(); i++) {
            float[] a = alvo(i);
            for (int k = 0; k < 3; k++) {
                float t0 = i * 80f + k * 110f;
                float dx = (k - 1) * a[2] * 0.28f;
                float yIni = a[1] - getAlturaTela() * 0.4f;
                float tam = s * 0.15f;
                elementos.add((c, t) -> {
                    if (t < t0) return true;
                    float f = prog(t, t0, 360f);
                    if (f >= 1f) return false;
                    float y = yIni + (a[1] - yIni) * entrada(f);
                    brilho(c, a[0] + dx, y, tam * 2.6f, roxo, 0.5f);
                    silhueta(c, cristal, a[0] + dx, y, tam, (float) Math.PI, 0xE6CCFF, 1f, roxo);
                    return true;
                });
                float tImp = t0 + 360f;
                clarao(tImp, 240f, a[0] + dx, a[1], s * 0.35f, roxo);
                faiscas(tImp, a[0] + dx, a[1], 7, 200, 600, 1100, 450, 2.4f, roxo, 0xF0E0FF, 180, 360);
            }
            lampejoCarta(i * 80f + 360f, 500f, a, 0xC890FF, 0.4f);
        }
        impactoEm(360f);
        fimEm(alvos.size() * 80f + 2 * 110f + 360f + 500f);
    }

    /** V2: pontas de cristal brotam ao redor do alvo, prendem e estilhaçam. */
    private void cristaisPrisao() {
        final int roxo = 0x9A4DFF;
        Path cristal = formaCristal(1f);
        float s = escala();
        for (int i = 0; i < alvos.size(); i++) {
            float[] a = alvo(i);
            float t0 = i * 70f;
            for (int k = 0; k < 5; k++) {
                float frac = (k - 2) / 2f;
                float bx = a[0] + frac * a[2] * 0.45f, by = a[1] + a[3] * 0.42f;
                float ang = frac * 0.45f;
                float alt = s * (0.18f + 0.08f * (2 - Math.abs(k - 2)));
                elementos.add((c, t) -> {
                    if (t < t0) return true;
                    float fCresce = prog(t, t0, 260f);
                    float fQuebra = prog(t, t0 + 520f, 140f);
                    if (fQuebra >= 1f) return false;
                    float e = alt * saida(fCresce);
                    c.save();
                    c.translate(bx, by);
                    c.rotate((float) Math.toDegrees(ang));
                    c.translate(0, -e * 1.2f);
                    brilho(c, 0, 0, e * 2f, roxo, 0.4f * (1f - fQuebra));
                    silhueta(c, cristal, 0, 0, Math.max(0.01f, e), 0, 0xDCC0FF, 1f - fQuebra, roxo);
                    c.restore();
                    return true;
                });
            }
            float tQ = t0 + 520f;
            clarao(tQ, 320f, a[0], a[1], s * 0.8f, roxo);
            faiscas(tQ, a[0], a[1] + a[3] * 0.2f, 18, 250, 800, 1200, 600, 2.6f, roxo, 0xF2E6FF, 180, 360);
            lampejoCarta(t0 + 260f, 420f, a, 0xB880FF, 0.4f);
        }
        impactoEm(520f);
        fimEm(alvos.size() * 70f + 520f + 600f);
    }

    // ---------- Caveiras (baunica_a: todos) ----------

    /** V1: uma névoa tóxica verde rola pela fileira e borbulha nas cartas. */
    private void caveirasNuvem() {
        final int verde = 0x7CE83A;
        float[] centro = centroAlvos();
        float s = escala();
        float largura = Math.max(centro[2] + s, s * 2f);
        for (int k = 0; k < 14; k++) {
            float fx = rnd.nextFloat(), fy = (rnd.nextFloat() - 0.5f);
            float t0 = fx * 260f;
            float r = s * (0.35f + rnd.nextFloat() * 0.3f);
            elementos.add((c, t) -> {
                if (t < t0) return true;
                float f = prog(t, t0, 1000f);
                if (f >= 1f) return false;
                float x = centro[0] - largura / 2f - s + (largura + s * 2f) * (fx * 0.6f + 0.4f * saida(f));
                float y = centro[1] + fy * s * 1.1f - f * s * 0.2f;
                float alfa = (float) Math.sin(Math.PI * f) * 0.55f;
                brilho(c, x, y, r, verde, alfa);
                return true;
            });
        }
        for (int i = 0; i < alvos.size(); i++) {
            float[] a = alvo(i);
            float tImp = 380f + i * 60f;
            faiscas(tImp, a[0], a[1] + a[3] * 0.2f, 12, 40, 180, -260, 900, 4f, verde, 0xD8FFB0, 220, 320);
            lampejoCarta(tImp, 520f, a, verde, 0.4f);
        }
        impactoEm(380f);
        fimEm(1250f);
    }

    /** V2: caveiras verdes saem do centro em espiral e mergulham em cada inimigo. */
    private void caveirasEspiral() {
        final int verde = 0x8CF040;
        float s = escala();
        float cx = getLarguraTela() / 2f, cy = getAlturaTela() * 0.55f;
        Path caveira = formaCaveira(s * 0.17f);
        for (int i = 0; i < alvos.size(); i++) {
            float[] a = alvo(i);
            float ang0 = (float) (i * Math.PI * 2 / Math.max(1, alvos.size()));
            float t0 = i * 70f;
            float dur = 700f;
            elementos.add((c, t) -> {
                if (t < t0) return true;
                float f = prog(t, t0, dur);
                if (f >= 1f) return false;
                float giro = 1f - cl(f / 0.55f);
                float ang = ang0 + f * 7f;
                float rx = cx + (float) Math.cos(ang) * s * 0.7f * (1f - giro * 0.2f);
                float ry = cy + (float) Math.sin(ang) * s * 0.5f;
                float mergulho = entrada(cl((f - 0.45f) / 0.55f));
                float x = rx + (a[0] - rx) * mergulho, y = ry + (a[1] - ry) * mergulho;
                brilho(c, x, y, s * 0.45f, verde, 0.7f);
                silhueta(c, caveira, x, y, 1f, 0, 0xE8FFD0, 1f, 0);
                olhosCaveira(c, x, y, s * 0.17f, 0, 0x234A0A, 1f);
                return true;
            });
            float tImp = t0 + dur;
            clarao(tImp, 300f, a[0], a[1], s * 0.7f, verde);
            faiscas(tImp, a[0], a[1], 12, 150, 500, 300, 600, 2.6f, verde, 0xEFFFD8, 0, 360);
            lampejoCarta(tImp, 300f, a, verde, 0.45f);
        }
        impactoEm(700f);
        fimEm(alvos.size() * 70f + 700f + 600f);
    }

    /** Centro e largura do grupo de alvos: {cx, cy, larguraTotal}. */
    private float[] centroAlvos() {
        if (alvos.isEmpty()) return new float[]{getLarguraTela() / 2f, getAlturaTela() * 0.35f, 0f};
        float minX = Float.MAX_VALUE, maxX = -Float.MAX_VALUE, sy = 0;
        for (float[] a : alvos) {
            minX = Math.min(minX, a[0]);
            maxX = Math.max(maxX, a[0]);
            sy += a[1];
        }
        return new float[]{(minX + maxX) / 2f, sy / alvos.size(), maxX - minX};
    }
}
