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
import android.view.View;
import android.view.ViewGroup;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/**
 * Martelo da Luz (carta_luz), em Canvas (sem assets): a mesa escurece num tom dourado, a luz se
 * junta numa estrela no alto da tela, acima do alvo, e um raio de luz desce até a carta
 * ({@code aoImpacto}). No impacto: clarão, anel de luz, estrela de quatro pontas, faíscas e
 * partículas que sobem. O raio fica um instante, afina e some ({@code aoFim}).
 * Alvo: x e y do centro, largura e altura da carta. Os eventos sempre disparam, mesmo se a view
 * sair antes da hora.
 */
public class RaioLuzView extends View {

    public interface Eventos {
        void aoImpacto();

        void aoFim();
    }

    private static final long CARGA = 430L, DESCIDA = 150L, SEGURA = 380L, SOME = 420L;
    private static final long LIMITE_MS = 4000L;

    private static final int DOURADO_ESCURO = Color.rgb(40, 26, 4);
    private static final int DOURADO = Color.rgb(255, 196, 70);
    private static final int AMARELO = Color.rgb(255, 232, 140);
    private static final int CREME = Color.rgb(255, 250, 225);

    private final float dp;
    private final float alvoX, alvoY, alvoW, alvoH;
    private final Eventos eventos;
    private final Random random = new Random();

    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint aditivo = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint linha = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final PorterDuffXfermode modoAdd = new PorterDuffXfermode(PorterDuff.Mode.ADD);
    private final Path path = new Path();
    private final RectF rect = new RectF();

    private long inicio = -1L, ultimo = -1L;
    private boolean impactou, terminou, removendo, convergiu;
    private final List<Particula> particulas = new ArrayList<>();

    private static final class Particula {
        float x, y, vx, vy, vida, vidaMax, tam, gravidade;
        int cor;
        boolean faisca;   // risco alongado na direção do movimento
    }

    public RaioLuzView(Context context, float[] alvo, Eventos eventos) {
        super(context);
        boolean temAlvo = alvo != null && alvo.length >= 4;
        this.alvoX = temAlvo ? alvo[0] : -1f;
        this.alvoY = temAlvo ? alvo[1] : -1f;
        this.alvoW = temAlvo ? alvo[2] : 0f;
        this.alvoH = temAlvo ? alvo[3] : 0f;
        this.eventos = eventos;
        this.dp = context.getResources().getDisplayMetrics().density;
        aditivo.setXfermode(modoAdd);
        linha.setStyle(Paint.Style.STROKE);
        linha.setStrokeCap(Paint.Cap.ROUND);
        linha.setStrokeJoin(Paint.Join.ROUND);
        setWillNotDraw(false);
        setClickable(false);
        setFocusable(false);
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
        if (t > LIMITE_MS || alvoW <= 0f) {
            forcarFim();
            return;
        }
        boolean acabou = desenhar(canvas, t, dt);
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

    private void forcarFim() {
        impacto();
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
        if (!terminou) {
            terminou = true;
            if (eventos != null) eventos.aoFim();
        }
    }

    // ------------------------------------------------------------------ desenho

    /** Devolve true quando a parte principal acabou (faltam só as partículas). */
    private boolean desenhar(Canvas canvas, long t, float dt) {
        float w = getWidth(), h = getHeight();
        long tImpacto = CARGA + DESCIDA;
        long tSome = tImpacto + SEGURA;
        long tFim = tSome + SOME;
        float fonteY = Math.max(-alvoH * 0.2f, 0f);

        // Véu dourado-escuro: entra na carga e sai depois do raio.
        float veu = t < CARGA ? suave(t / (float) CARGA)
                : t < tSome ? 1f : 1f - suave((t - tSome) / (float) SOME);
        paint.setShader(null);
        paint.setColor(comAlpha(DOURADO_ESCURO, (int) (125 * veu)));
        canvas.drawRect(0, 0, w, h, paint);

        // Carga: estrela de luz se forma no alto, acima do alvo, puxando partículas.
        if (t < tImpacto + 120) {
            float carga = suave(Math.min(1f, t / (float) CARGA));
            if (t < CARGA) {
                emitirConvergentes(alvoX, fonteY + 18 * dp, dt, carga);
            }
            // Fio-guia fraquinho até o alvo, para dar a direção do raio.
            float guia = t < CARGA ? carga * 0.35f : Math.max(0f, 0.35f * (1f - (t - CARGA) / 200f));
            if (guia > 0f) {
                aditivo.setShader(null);
                linha.setXfermode(modoAdd);
                linha.setShader(null);
                linha.setStrokeWidth(2f * dp);
                linha.setColor(comAlpha(AMARELO, (int) (140 * guia)));
                canvas.drawLine(alvoX, fonteY, alvoX, alvoY, linha);
                linha.setXfermode(null);
            }
            float pulsar = 1f + 0.08f * (float) Math.sin(t / 45.0);
            desenharEstrela(canvas, alvoX, fonteY + 18 * dp, (22 + 26 * carga) * dp * pulsar,
                    0.4f + 0.6f * carga, t / 900f);
        }

        // Descida e raio.
        if (t >= CARGA && t < tFim) {
            float frente = t < tImpacto ? suave((t - CARGA) / (float) DESCIDA) : 1f;
            float baseY = fonteY + (alvoY - fonteY) * frente;
            float largura;
            if (t < tImpacto) {
                largura = 0.55f + 0.45f * frente;
            } else if (t < tSome) {
                largura = 1f + 0.12f * (float) Math.sin((t - tImpacto) / 35.0);
            } else {
                largura = 1f - suave((t - tSome) / (float) SOME);
            }
            desenharRaio(canvas, fonteY, baseY, largura);
        }

        if (t >= tImpacto) {
            if (!impactou) {
                impacto();
                explosaoImpacto();
            }
            long ti = t - tImpacto;
            // Clarão rápido na tela inteira.
            float clarao = 1f - Math.min(1f, ti / 220f);
            if (clarao > 0f) {
                aditivo.setShader(null);
                aditivo.setColor(comAlpha(CREME, (int) (95 * clarao * clarao)));
                canvas.drawRect(0, 0, w, h, aditivo);
            }
            desenharImpacto(canvas, ti);
            // Faíscas que sobem enquanto o raio está aceso.
            if (t < tSome) {
                emitirSubindo(dt);
            }
        }
        return t >= tFim;
    }

    private void desenharRaio(Canvas canvas, float topo, float base, float largura) {
        if (largura <= 0.01f || base <= topo) return;
        float halo = alvoW * 0.62f * largura;
        float corpo = alvoW * 0.30f * largura;
        float nucleo = alvoW * 0.09f * largura;

        // Halo largo e suave.
        aditivo.setShader(new LinearGradient(alvoX - halo, 0, alvoX + halo, 0,
                new int[]{Color.TRANSPARENT, comAlpha(DOURADO, 70), comAlpha(AMARELO, 120),
                        comAlpha(DOURADO, 70), Color.TRANSPARENT},
                new float[]{0f, 0.3f, 0.5f, 0.7f, 1f}, Shader.TileMode.CLAMP));
        canvas.drawRect(alvoX - halo, topo, alvoX + halo, base, aditivo);

        // Corpo do raio.
        aditivo.setShader(new LinearGradient(alvoX - corpo, 0, alvoX + corpo, 0,
                new int[]{Color.TRANSPARENT, comAlpha(AMARELO, 170), comAlpha(CREME, 235),
                        comAlpha(AMARELO, 170), Color.TRANSPARENT},
                new float[]{0f, 0.28f, 0.5f, 0.72f, 1f}, Shader.TileMode.CLAMP));
        canvas.drawRect(alvoX - corpo, topo, alvoX + corpo, base, aditivo);

        // Núcleo branco.
        aditivo.setShader(null);
        aditivo.setColor(comAlpha(Color.WHITE, 245));
        rect.set(alvoX - nucleo, topo, alvoX + nucleo, base);
        canvas.drawRoundRect(rect, nucleo, nucleo, aditivo);

        // Brilho na ponta do raio.
        float r = alvoW * 0.42f * Math.max(0.4f, largura);
        aditivo.setShader(new RadialGradient(alvoX, base, r,
                new int[]{comAlpha(Color.WHITE, 230), comAlpha(AMARELO, 140), Color.TRANSPARENT},
                new float[]{0f, 0.35f, 1f}, Shader.TileMode.CLAMP));
        canvas.drawCircle(alvoX, base, r, aditivo);
        aditivo.setShader(null);
    }

    private void desenharImpacto(Canvas canvas, long ti) {
        // Anel de luz que se espalha a partir do centro da carta.
        float pAnel = Math.min(1f, ti / 520f);
        if (pAnel < 1f) {
            float raio = alvoW * (0.25f + 0.95f * desacelerar(pAnel));
            linha.setXfermode(modoAdd);
            linha.setShader(null);
            linha.setStrokeWidth((10f * (1f - pAnel) + 2f) * dp);
            linha.setColor(comAlpha(AMARELO, (int) (220 * (1f - pAnel))));
            canvas.drawCircle(alvoX, alvoY, raio, linha);
            linha.setStrokeWidth((3f * (1f - pAnel) + 1f) * dp);
            linha.setColor(comAlpha(Color.WHITE, (int) (200 * (1f - pAnel))));
            canvas.drawCircle(alvoX, alvoY, raio * 0.82f, linha);
            linha.setXfermode(null);
        }

        // Contorno dourado na carta atingida.
        float pBorda = Math.min(1f, ti / 900f);
        if (pBorda < 1f) {
            float a = 1f - suave(pBorda);
            float exp = 4f * dp * desacelerar(pBorda);
            rect.set(alvoX - alvoW / 2f - exp, alvoY - alvoH / 2f - exp,
                    alvoX + alvoW / 2f + exp, alvoY + alvoH / 2f + exp);
            linha.setXfermode(modoAdd);
            linha.setShader(null);
            linha.setStrokeWidth(5f * dp);
            linha.setColor(comAlpha(DOURADO, (int) (200 * a)));
            canvas.drawRoundRect(rect, 8 * dp, 8 * dp, linha);
            linha.setStrokeWidth(2f * dp);
            linha.setColor(comAlpha(CREME, (int) (230 * a)));
            canvas.drawRoundRect(rect, 8 * dp, 8 * dp, linha);
            linha.setXfermode(null);
        }

        // Estrela de quatro pontas no centro, girando devagar.
        float pEstrela = Math.min(1f, ti / 700f);
        if (pEstrela < 1f) {
            float tam = alvoW * (0.55f + 0.35f * desacelerar(pEstrela));
            desenharEstrela(canvas, alvoX, alvoY, tam, 1f - suave(pEstrela), 0.15f + ti / 1400f);
        }
    }

    /** Estrela de luz: brilho redondo + quatro pontas finas (uma cruz e uma diagonal menor). */
    private void desenharEstrela(Canvas canvas, float cx, float cy, float tam, float alfa, float giro) {
        if (alfa <= 0f || tam <= 0f) return;
        aditivo.setShader(new RadialGradient(cx, cy, tam * 0.55f,
                new int[]{comAlpha(Color.WHITE, (int) (240 * alfa)), comAlpha(AMARELO, (int) (150 * alfa)),
                        Color.TRANSPARENT},
                new float[]{0f, 0.3f, 1f}, Shader.TileMode.CLAMP));
        canvas.drawCircle(cx, cy, tam * 0.55f, aditivo);
        aditivo.setShader(null);

        canvas.save();
        canvas.rotate((float) Math.toDegrees(giro), cx, cy);
        aditivo.setColor(comAlpha(CREME, (int) (235 * alfa)));
        ponta(canvas, cx, cy, tam, tam * 0.07f);
        canvas.rotate(45f, cx, cy);
        aditivo.setColor(comAlpha(AMARELO, (int) (160 * alfa)));
        ponta(canvas, cx, cy, tam * 0.55f, tam * 0.05f);
        canvas.restore();
    }

    /** Losango em cruz (quatro pontas) centrado em cx, cy. */
    private void ponta(Canvas canvas, float cx, float cy, float comp, float meia) {
        path.reset();
        path.moveTo(cx, cy - comp);
        path.lineTo(cx + meia, cy - meia);
        path.lineTo(cx + comp, cy);
        path.lineTo(cx + meia, cy + meia);
        path.lineTo(cx, cy + comp);
        path.lineTo(cx - meia, cy + meia);
        path.lineTo(cx - comp, cy);
        path.lineTo(cx - meia, cy - meia);
        path.close();
        canvas.drawPath(path, aditivo);
    }

    // ------------------------------------------------------------------ partículas

    private void emitirConvergentes(float cx, float cy, float dt, float carga) {
        if (convergiu) return;
        int n = Math.max(1, (int) (dt * 70f * (0.5f + carga)));
        for (int i = 0; i < n; i++) {
            Particula p = new Particula();
            double ang = random.nextDouble() * Math.PI * 2;
            float dist = (60 + random.nextFloat() * 70) * dp;
            p.x = cx + (float) Math.cos(ang) * dist;
            p.y = cy + (float) Math.sin(ang) * dist * 0.7f;
            p.vidaMax = 0.28f + random.nextFloat() * 0.12f;
            p.vida = p.vidaMax;
            p.vx = (cx - p.x) / p.vidaMax;
            p.vy = (cy - p.y) / p.vidaMax;
            p.tam = (1.6f + random.nextFloat() * 1.6f) * dp;
            p.cor = random.nextBoolean() ? AMARELO : CREME;
            p.faisca = true;
            particulas.add(p);
        }
    }

    private void explosaoImpacto() {
        convergiu = true;
        for (int i = 0; i < 34; i++) {
            Particula p = new Particula();
            double ang = random.nextDouble() * Math.PI * 2;
            float vel = (150 + random.nextFloat() * 260) * dp;
            p.x = alvoX;
            p.y = alvoY;
            p.vx = (float) Math.cos(ang) * vel;
            p.vy = (float) Math.sin(ang) * vel;
            p.vidaMax = 0.35f + random.nextFloat() * 0.35f;
            p.vida = p.vidaMax;
            p.tam = (1.8f + random.nextFloat() * 2f) * dp;
            p.cor = random.nextInt(3) == 0 ? CREME : (random.nextBoolean() ? AMARELO : DOURADO);
            p.gravidade = 120 * dp;
            p.faisca = true;
            particulas.add(p);
        }
    }

    private void emitirSubindo(float dt) {
        int n = Math.max(1, (int) (dt * 45f));
        for (int i = 0; i < n; i++) {
            Particula p = new Particula();
            p.x = alvoX + (random.nextFloat() - 0.5f) * alvoW * 0.9f;
            p.y = alvoY + (random.nextFloat() - 0.2f) * alvoH * 0.5f;
            p.vx = (random.nextFloat() - 0.5f) * 20 * dp;
            p.vy = -(40 + random.nextFloat() * 70) * dp;
            p.vidaMax = 0.6f + random.nextFloat() * 0.5f;
            p.vida = p.vidaMax;
            p.tam = (1.4f + random.nextFloat() * 2.2f) * dp;
            p.cor = random.nextBoolean() ? AMARELO : CREME;
            particulas.add(p);
        }
    }

    private void atualizarParticulas(Canvas canvas, float dt) {
        for (int i = particulas.size() - 1; i >= 0; i--) {
            Particula p = particulas.get(i);
            p.vida -= dt;
            if (p.vida <= 0f) {
                particulas.remove(i);
                continue;
            }
            p.vy += p.gravidade * dt;
            p.x += p.vx * dt;
            p.y += p.vy * dt;
            float a = Math.min(1f, p.vida / p.vidaMax * 1.4f);
            if (p.faisca) {
                float len = (float) Math.hypot(p.vx, p.vy);
                float k = len > 0f ? Math.min(14f * dp, len * 0.03f) / len : 0f;
                linha.setXfermode(modoAdd);
                linha.setShader(null);
                linha.setStrokeWidth(p.tam);
                linha.setColor(comAlpha(p.cor, (int) (230 * a)));
                canvas.drawLine(p.x - p.vx * k, p.y - p.vy * k, p.x, p.y, linha);
                linha.setXfermode(null);
            } else {
                aditivo.setShader(null);
                aditivo.setColor(comAlpha(p.cor, (int) (90 * a)));
                canvas.drawCircle(p.x, p.y, p.tam * 2.4f, aditivo);
                aditivo.setColor(comAlpha(p.cor, (int) (230 * a)));
                canvas.drawCircle(p.x, p.y, p.tam, aditivo);
            }
        }
    }

    // ------------------------------------------------------------------ util

    private static float suave(float t) {
        t = Math.max(0f, Math.min(1f, t));
        return t * t * (3f - 2f * t);
    }

    private static float desacelerar(float t) {
        t = Math.max(0f, Math.min(1f, t));
        float inv = 1f - t;
        return 1f - inv * inv;
    }

    private static int comAlpha(int cor, int alpha) {
        return Color.argb(Math.max(0, Math.min(255, alpha)), Color.red(cor), Color.green(cor), Color.blue(cor));
    }
}
