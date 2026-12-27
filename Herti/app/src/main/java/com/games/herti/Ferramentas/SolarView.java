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
import android.view.View;
import android.view.ViewGroup;

import com.games.herti.R;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/**
 * Solar (carta_solar), em Canvas: um sol de cristal nasce acima dos inimigos, junta luz e solta um raio
 * em cada um ({@code aoImpacto}: a defesa derrete e o dano sai). Quem tinha defesa escorre em gotas de
 * metal derretido. Os raios afinam e o sol se apaga ({@code aoFim}).
 * O desenho é o "anim_solar": o cristal da arte da carta, com as pontas repetidas em volta da pedra.
 * A luz fica só em volta dos desenhos. Os dois eventos sempre disparam, nessa ordem, mesmo se a view
 * sair antes da hora.
 */
public class SolarView extends View {

    public interface Eventos {
        void aoImpacto();

        void aoFim();
    }

    private static final long ESPERA = 80L, NASCE = 420L, CARGA = 280L, RAIO = 130L, SEGURA = 380L, SOME = 340L;
    private static final long LIMITE_MS = 4500L;

    private static final int LARANJA = Color.rgb(255, 140, 20);
    private static final int DOURADO = Color.rgb(255, 200, 60);
    private static final int CLARO = Color.rgb(255, 250, 220);

    private final float dp;
    /** Quatro valores por alvo: x e y do centro, largura e altura da carta. */
    private final float[] alvos;
    private final boolean[] comDefesa;
    private final float solX, solY, raioSol;
    private final Eventos eventos;
    private final Random random = new Random();
    private final Bitmap sol;

    private final Paint aditivo = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint linha = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint gota = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint paintBitmap = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG);
    private final RectF destino = new RectF();
    private final Path path = new Path();

    private long inicio = -1L, ultimo = -1L;
    private float proximaBrasa, proximaGota;
    private boolean impactou, terminou, removendo;
    private final List<Particula> particulas = new ArrayList<>();

    private static final class Particula {
        float x, y, vx, vy, gravidade, vida, vidaMax, tam;
        int cor;
        boolean metal;   // gota da defesa derretida: escorre alongada
    }

    public SolarView(Context context, float[] alvos, boolean[] comDefesa, Eventos eventos) {
        super(context);
        this.alvos = alvos;
        this.comDefesa = comDefesa;
        this.eventos = eventos;
        this.dp = context.getResources().getDisplayMetrics().density;
        float esquerda = Float.MAX_VALUE, direita = -Float.MAX_VALUE, topo = Float.MAX_VALUE, maior = 0f;
        for (int i = 0; i < alvos.length / 4; i++) {
            esquerda = Math.min(esquerda, x(i));
            direita = Math.max(direita, x(i));
            topo = Math.min(topo, y(i) - alvos[i * 4 + 3] / 2f);
            maior = Math.max(maior, alvos[i * 4 + 2]);
        }
        this.raioSol = maior * 0.46f;
        this.solX = (esquerda + direita) / 2f;
        this.solY = Math.max(raioSol * 1.15f, topo - raioSol * 1.45f);
        aditivo.setXfermode(new PorterDuffXfermode(PorterDuff.Mode.ADD));
        linha.setStyle(Paint.Style.STROKE);
        linha.setXfermode(new PorterDuffXfermode(PorterDuff.Mode.ADD));
        BitmapFactory.Options opcoes = new BitmapFactory.Options();
        opcoes.inScaled = false;
        this.sol = BitmapFactory.decodeResource(context.getResources(), R.drawable.anim_solar, opcoes);
        setWillNotDraw(false);
        setClickable(false);
        setFocusable(false);
    }

    private float x(int i) {
        return alvos[i * 4];
    }

    private float y(int i) {
        return alvos[i * 4 + 1];
    }

    private float largura(int i) {
        return alvos[i * 4 + 2];
    }

    private float altura(int i) {
        return alvos[i * 4 + 3];
    }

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
        if (t > LIMITE_MS || alvos.length < 4) {
            encerrar();
            return;
        }

        long tCheio = ESPERA + NASCE, tRaio = tCheio + CARGA, tImpacto = tRaio + RAIO;
        long tSome = tImpacto + SEGURA, tFim = tSome + SOME;
        if (t >= tImpacto) impacto();

        float raios = t < tRaio ? 0f : limitar((t - tRaio) / (float) RAIO);
        float some = limitar((t - tSome) / (float) SOME);
        if (raios > 0f && some < 1f) {
            for (int i = 0; i < alvos.length / 4; i++) desenharRaio(canvas, i, raios, 1f - some, t);
        }
        desenharSol(canvas, t, tCheio, tRaio, some);
        if (impactou) {
            for (int i = 0; i < alvos.length / 4; i++) {
                desenharImpacto(canvas, i, (t - tImpacto) / (float) (SEGURA + SOME));
            }
        }
        soltarContinuas(t, dt, tRaio, tImpacto, tSome);
        atualizarParticulas(canvas, dt);

        if (t >= tFim) fim();
        if (terminou && particulas.isEmpty()) {
            encerrar();
            return;
        }
        postInvalidateOnAnimation();
    }

    private void impacto() {
        if (impactou) return;
        impactou = true;
        for (int i = 0; i < alvos.length / 4; i++) {
            for (int j = 0; j < 14; j++) faisca(x(i), y(i), 210f, 0.45f);
            if (comDefesa[i]) for (int j = 0; j < 12; j++) gotaMetal(i);
        }
        if (eventos != null) eventos.aoImpacto();
    }

    private void fim() {
        if (terminou) return;
        terminou = true;
        if (eventos != null) eventos.aoFim();
    }

    private void encerrar() {
        impacto();
        fim();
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
        fim();
    }

    // ------------------------------------------------------------------ cenas

    private void desenharSol(Canvas canvas, long t, long tCheio, long tRaio, float some) {
        float nasce = limitar((t - ESPERA) / (float) NASCE);
        if (nasce <= 0f || some >= 1f || sol == null) return;
        // Surge de baixo para cima passando um pouco do tamanho; encolhe ao juntar luz e estoura no raio.
        float escala = nasce < 1f ? 1.08f * desacelerar(nasce) : 1f + 0.08f * (1f - limitar((t - tCheio) / 120f));
        float carga = suave((t - tCheio) / (float) CARGA);
        if (t < tRaio) escala -= 0.14f * carga;
        else escala += 0.16f * (1f - limitar((t - tRaio) / 420f));
        float alpha = Math.min(1f, nasce * 2f) * (1f - some);
        float r = raioSol * escala * (1f - 0.25f * some);
        float yy = solY + raioSol * 0.7f * (1f - desacelerar(nasce));
        float forca = (0.55f + 0.45f * carga) * alpha;

        brilho(canvas, solX, yy, r * 1.9f, LARANJA, forca * 0.8f);
        brilho(canvas, solX, yy, r * 1.35f, DOURADO, forca);
        paintBitmap.setAlpha((int) (255 * alpha));
        destino.set(solX - r, yy - r, solX + r, yy + r);
        canvas.save();
        canvas.rotate(t * 0.05f + 40f * carga, solX, yy);
        canvas.drawBitmap(sol, null, destino, paintBitmap);
        canvas.restore();
        brilho(canvas, solX, yy, r * 0.6f, CLARO, 0.65f * carga * alpha);
    }

    /** Feixe do sol até o centro da carta: estreito em cima, abre de leve no alvo. */
    private void desenharRaio(Canvas canvas, int i, float avanco, float forca, long t) {
        float dx = x(i) - solX, dy = y(i) - solY;
        float comprimento = (float) Math.hypot(dx, dy);
        if (comprimento < 1f) return;
        float ux = dx / comprimento, uy = dy / comprimento;
        float ax = solX + ux * raioSol * 0.45f, ay = solY + uy * raioSol * 0.45f;
        float bx = lerp(ax, x(i), avanco), by = lerp(ay, y(i), avanco);
        float tremor = 1f + 0.08f * (float) Math.sin(t * 0.05f + i);
        float base = largura(i) * 0.05f * forca * tremor, ponta = largura(i) * 0.17f * forca * tremor;
        feixe(canvas, ax, ay, bx, by, ux, uy, base * 2f, ponta * 2f, LARANJA, 90f * forca);
        feixe(canvas, ax, ay, bx, by, ux, uy, base * 1.2f, ponta * 1.2f, DOURADO, 170f * forca);
        feixe(canvas, ax, ay, bx, by, ux, uy, base * 0.5f, ponta * 0.5f, CLARO, 230f * forca);
        brilho(canvas, bx, by, largura(i) * 0.34f * tremor, DOURADO, forca);
    }

    private void feixe(Canvas canvas, float ax, float ay, float bx, float by, float ux, float uy,
                       float meiaBase, float meiaPonta, int cor, float alpha) {
        path.rewind();
        path.moveTo(ax - uy * meiaBase, ay + ux * meiaBase);
        path.lineTo(bx - uy * meiaPonta, by + ux * meiaPonta);
        path.lineTo(bx + ux * meiaPonta, by + uy * meiaPonta);
        path.lineTo(bx + uy * meiaPonta, by - ux * meiaPonta);
        path.lineTo(ax + uy * meiaBase, ay - ux * meiaBase);
        path.close();
        aditivo.setShader(new LinearGradient(ax, ay, bx + ux * meiaPonta, by + uy * meiaPonta,
                new int[]{comAlpha(cor, (int) alpha), comAlpha(cor, (int) alpha), comAlpha(cor, 0)},
                new float[]{0f, 0.82f, 1f}, Shader.TileMode.CLAMP));
        canvas.drawPath(path, aditivo);
        aditivo.setShader(null);
    }

    private void desenharImpacto(Canvas canvas, int i, float k) {
        if (k >= 1f) return;
        float f = 1f - limitar(k), abre = desacelerar(limitar(k * 1.6f));
        float r = largura(i) * 0.42f, anel = Math.max(0f, 1f - k * 1.6f);
        brilho(canvas, x(i), y(i), r * 1.6f, LARANJA, f * 0.8f);
        brilho(canvas, x(i), y(i), r, CLARO, f * f * f);
        if (anel <= 0f) return;
        linha.setStrokeWidth((5f * anel + 1f) * dp);
        linha.setColor(comAlpha(DOURADO, (int) (190 * anel)));
        canvas.drawCircle(x(i), y(i), r * (0.5f + 1.1f * abre), linha);
    }

    // ------------------------------------------------------------------ partículas

    private void soltarContinuas(long t, float dt, long tRaio, long tImpacto, long tSome) {
        // Juntando luz: brasas correm de fora para dentro do sol.
        if (t > ESPERA + NASCE / 2 && t < tRaio) {
            proximaBrasa += dt * 55f;
            while (proximaBrasa >= 1f) {
                proximaBrasa -= 1f;
                float a = random.nextFloat() * 6.283f, d = raioSol * (1.3f + 0.5f * random.nextFloat());
                Particula p = nova(solX + (float) Math.cos(a) * d, solY + (float) Math.sin(a) * d, 0.26f, 5f);
                p.vx = (solX - p.x) / p.vidaMax * 0.8f;
                p.vy = (solY - p.y) / p.vidaMax * 0.8f;
            }
        }
        // A defesa continua escorrendo enquanto o raio está aceso.
        if (t >= tImpacto && t < tSome) {
            proximaGota += dt * 26f;
            while (proximaGota >= 1f) {
                proximaGota -= 1f;
                for (int i = 0; i < comDefesa.length; i++) if (comDefesa[i]) gotaMetal(i);
            }
        }
    }

    private void faisca(float x, float y, float forca, float duracao) {
        float a = random.nextFloat() * 6.283f, v = (0.3f + 0.7f * random.nextFloat()) * forca * dp;
        Particula p = nova(x, y, duracao * (0.6f + 0.6f * random.nextFloat()), 4f + random.nextFloat() * 6f);
        p.vx = (float) Math.cos(a) * v;
        p.vy = (float) Math.sin(a) * v;
    }

    /** Sai da borda de baixo da carta, onde fica o ícone da defesa. */
    private void gotaMetal(int i) {
        Particula p = nova(x(i) + (random.nextFloat() - 0.5f) * largura(i) * 0.8f,
                y(i) + altura(i) * (0.42f + 0.12f * random.nextFloat()), 0.4f + 0.25f * random.nextFloat(),
                2.5f + 2.5f * random.nextFloat());
        p.vx = (random.nextFloat() - 0.5f) * 30f * dp;
        p.vy = 20f * dp * random.nextFloat();
        p.gravidade = 420f * dp;
        p.metal = true;
    }

    private Particula nova(float x, float y, float vida, float tamDp) {
        Particula p = new Particula();
        p.x = x;
        p.y = y;
        p.vida = p.vidaMax = vida;
        p.tam = tamDp * dp;
        int sorteio = random.nextInt(3);
        p.cor = sorteio == 0 ? CLARO : sorteio == 1 ? DOURADO : LARANJA;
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
            float a = p.vida / p.vidaMax;
            p.vy += p.gravidade * dt;
            p.x += p.vx * dt;
            p.y += p.vy * dt;
            if (!p.metal) {
                brilho(canvas, p.x, p.y, p.tam * (0.4f + 0.6f * a), p.cor, a);
                continue;
            }
            // Metal derretido: gota sólida, alongada pela queda, com um halo quente.
            brilho(canvas, p.x, p.y, p.tam * 2.6f, LARANJA, a * 0.7f);
            float estica = 1f + Math.min(1.6f, p.vy / (180f * dp));
            gota.setColor(comAlpha(DOURADO, (int) (255 * Math.min(1f, a * 1.6f))));
            canvas.drawOval(p.x - p.tam * 0.7f, p.y - p.tam * estica, p.x + p.tam * 0.7f, p.y + p.tam, gota);
        }
    }

    // ------------------------------------------------------------------ utilidades

    private void brilho(Canvas canvas, float x, float y, float r, int cor, float intensidade) {
        if (r <= 0f || intensidade <= 0f) return;
        aditivo.setShader(new RadialGradient(x, y, r,
                comAlpha(cor, (int) (180 * Math.min(1f, intensidade))), comAlpha(cor, 0), Shader.TileMode.CLAMP));
        canvas.drawCircle(x, y, r, aditivo);
        aditivo.setShader(null);
    }

    private static int comAlpha(int cor, int alpha) {
        return Color.argb(Math.max(0, Math.min(255, alpha)), Color.red(cor), Color.green(cor), Color.blue(cor));
    }

    private static float lerp(float a, float b, float k) {
        return a + (b - a) * k;
    }

    private static float limitar(float k) {
        return Math.max(0f, Math.min(1f, k));
    }

    private static float desacelerar(float k) {
        k = 1f - limitar(k);
        return 1f - k * k;
    }

    private static float suave(float k) {
        k = limitar(k);
        return k * k * (3f - 2f * k);
    }
}
