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
import android.view.View;
import android.view.ViewGroup;

import com.games.herti.R;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/**
 * Lua (carta_lua), em Canvas: cada mana do jogador vira uma luz azul que sobe da orbe de mana e entra
 * no crescente que se forma sobre o alvo; a cada luz ele cresce e brilha mais. Carregado, o crescente
 * recua e corta o alvo girando ({@code aoImpacto}: hora do dano), com clarão, anel e faíscas, e se
 * desfaz em luz ({@code aoFim}).
 * O desenho é o "anim_lua": o crescente recortado da arte da carta. A luz fica só em volta dos desenhos.
 * Os dois eventos sempre disparam, nessa ordem, mesmo se a view sair antes da hora.
 */
public class LuaView extends View {

    public interface Eventos {
        void aoImpacto();

        void aoFim();
    }

    private static final long ESPERA = 120L, SOBE = 380L, ATRASO_LUZ = 110L, CRESCE = 160L;
    private static final long RECUA = 190L, CORTE = 170L, SAI = 380L;
    private static final long LIMITE_MS = 5000L;
    /** Acima disso as luzes só ficariam repetidas (o dano continua contando toda a mana). */
    private static final int MAX_LUZES = 6;

    private static final int AZUL = Color.rgb(40, 130, 255);
    private static final int CIANO = Color.rgb(90, 220, 255);
    private static final int CLARO = Color.rgb(235, 248, 255);

    private final float dp;
    private final float alvoX, alvoY, alvoW, alvoH;
    private final float manaX, manaY;
    private final int luzes;
    private final Eventos eventos;
    private final Random random = new Random();
    private final Bitmap lua;

    private final Paint aditivo = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint linha = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint paintBitmap = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG);
    private final RectF destino = new RectF();

    private long inicio = -1L, ultimo = -1L;
    private int chegaram;
    private boolean impactou, terminou, removendo;
    private final List<Particula> particulas = new ArrayList<>();

    private static final class Particula {
        float x, y, vx, vy, vida, vidaMax, tam;
        int cor;
    }

    /** @param alvo x e y do centro, largura e altura da carta; @param origemMana x e y da orbe de mana */
    public LuaView(Context context, float[] alvo, float[] origemMana, int mana, Eventos eventos) {
        super(context);
        this.alvoX = alvo[0];
        this.alvoY = alvo[1];
        this.alvoW = alvo[2];
        this.alvoH = alvo[3];
        this.manaX = origemMana != null ? origemMana[0] : alvoX;
        this.manaY = origemMana != null ? origemMana[1] : alvoY + alvoH * 1.5f;
        this.luzes = Math.max(1, Math.min(MAX_LUZES, mana));
        this.eventos = eventos;
        this.dp = context.getResources().getDisplayMetrics().density;
        aditivo.setXfermode(new PorterDuffXfermode(PorterDuff.Mode.ADD));
        linha.setStyle(Paint.Style.STROKE);
        linha.setXfermode(new PorterDuffXfermode(PorterDuff.Mode.ADD));
        BitmapFactory.Options opcoes = new BitmapFactory.Options();
        opcoes.inScaled = false;
        this.lua = BitmapFactory.decodeResource(context.getResources(), R.drawable.anim_lua, opcoes);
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
            encerrar();
            return;
        }

        long tCarregada = ESPERA + SOBE + (luzes - 1) * ATRASO_LUZ + CRESCE;
        long tCorte = tCarregada + RECUA, tFim = tCorte + CORTE + SAI;
        // O dano sai quando o crescente cruza o centro da carta, no meio do corte.
        if (t >= tCorte + CORTE / 2) impacto();

        desenharLua(canvas, t, tCarregada, tCorte);
        for (int j = 0; j < luzes; j++) desenharLuz(canvas, j, t);
        if (impactou) desenharImpacto(canvas, (t - tCorte - CORTE / 2f) / (SAI + CORTE / 2f));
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
        soltar(alvoX, alvoY, 14 + 5 * luzes, 260f, 0.45f);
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

    private float cargaX() {
        return alvoX;
    }

    private float cargaY() {
        return alvoY - alvoH * 0.2f;
    }

    /** Raio do crescente com {@code n} luzes dentro. */
    private float raio(float n) {
        return alvoW * (0.26f + 0.24f * Math.min(1f, n / 3f) + 0.04f * Math.max(0f, n - 3f));
    }

    /** Uma mana: sai da orbe do jogador e sobe até o crescente, abrindo de leve para um lado. */
    private void desenharLuz(Canvas canvas, int j, long t) {
        float k = (t - ESPERA - j * ATRASO_LUZ) / (float) SOBE;
        if (k <= 0f) return;
        if (k >= 1f) {
            if (chegaram <= j) {
                chegaram = j + 1;
                soltar(cargaX(), cargaY(), 7, 120f, 0.3f);
            }
            return;
        }
        float lado = (j % 2 == 0 ? 1f : -1f) * (24f + 14f * (j / 2)) * dp;
        for (int c = 9; c >= 0; c--) {
            float kc = k - c * 0.028f;
            if (kc <= 0f) continue;
            float u = kc * kc * (3f - 2f * kc), f = 1f - c / 10f;
            float x = lerp(manaX, cargaX(), u) + lado * (float) Math.sin(Math.PI * u);
            float y = lerp(manaY, cargaY(), u);
            brilho(canvas, x, y, (c == 0 ? 26f : 20f * f) * dp, c == 0 ? CIANO : AZUL, f);
            if (c == 0) {
                brilho(canvas, x, y, 13f * dp, CLARO, 1f);
                brilho(canvas, x, y, 8f * dp, CLARO, 1f);
            }
        }
    }

    private void desenharLua(Canvas canvas, long t, long tCarregada, long tCorte) {
        float nasce = limitar((t - ESPERA - SOBE * 0.6f) / (SOBE * 0.4f));
        if (nasce <= 0f) return;
        // Cresce um degrau a cada luz que entra.
        float carga = 0f;
        for (int j = 0; j < luzes; j++) {
            carga += desacelerar((t - ESPERA - SOBE - j * ATRASO_LUZ) / (float) CRESCE);
        }
        float r = raio(carga) * desacelerar(nasce);
        float x = cargaX(), y = cargaY() + (float) Math.sin(t * 0.006f) * 2f * dp;

        if (t < tCorte) {
            float recua = suave((t - tCarregada) / (float) RECUA);
            x += alvoW * 0.42f * recua;
            y -= alvoH * 0.16f * recua;
            float giro = lerp(-14f, 48f, recua);
            float forca = Math.min(1f, 0.45f + 0.2f * carga);
            brilho(canvas, x, y, r * 1.7f, AZUL, forca * nasce);
            brilho(canvas, x, y, r * 1.15f, CIANO, 0.5f * forca * nasce);
            desenharCrescente(canvas, x, y, r, giro, nasce);
            return;
        }

        // O corte: cruza a carta na diagonal girando, com rastro, e se apaga do outro lado.
        float k = (t - tCorte) / (float) CORTE;
        float some = 1f - limitar((k - 0.75f) / 0.9f);
        if (some <= 0f) return;
        for (int c = 5; c >= 0; c--) {
            float kc = k - c * 0.09f;
            if (kc < 0f) continue;
            float u = kc < 1f ? kc : 1f + 0.25f * desacelerar((kc - 1f) / 0.65f);
            float cx = lerp(alvoX + alvoW * 0.42f, alvoX - alvoW * 0.42f, u);
            float cy = lerp(cargaY() - alvoH * 0.16f, 2f * alvoY - cargaY() + alvoH * 0.16f, u);
            float f = 1f - c / 6f;
            if (c == 0) brilho(canvas, cx, cy, r * 1.7f, CIANO, some);
            desenharCrescente(canvas, cx, cy, r, 48f - 230f * u, some * (c == 0 ? 1f : 0.3f * f));
        }
    }

    private void desenharImpacto(Canvas canvas, float k) {
        if (k >= 1f) return;
        float f = 1f - limitar(k), abre = desacelerar(k);
        float r = alvoW * (0.4f + 0.05f * luzes);
        brilho(canvas, alvoX, alvoY, r * 1.7f, AZUL, f);
        brilho(canvas, alvoX, alvoY, r * 1.1f, CLARO, f * f * f);
        anel(canvas, r * (0.5f + 1.2f * abre), f);
        // Risco de luar na direção do corte.
        float dx = alvoW * 0.62f, dy = alvoH * 0.5f;
        linha.setStrokeCap(Paint.Cap.ROUND);
        linha.setStrokeWidth(9f * dp * f * f);
        linha.setColor(comAlpha(CIANO, (int) (170 * f)));
        canvas.drawLine(alvoX + dx, alvoY - dy, alvoX - dx, alvoY + dy, linha);
        linha.setStrokeWidth(3f * dp * f * f);
        linha.setColor(comAlpha(CLARO, (int) (255 * f)));
        canvas.drawLine(alvoX + dx, alvoY - dy, alvoX - dx, alvoY + dy, linha);
    }

    private void desenharCrescente(Canvas canvas, float x, float y, float r, float giro, float alpha) {
        if (lua == null || alpha <= 0f || r <= 0f) return;
        paintBitmap.setAlpha((int) (255 * Math.min(1f, alpha)));
        float meiaAltura = r * lua.getHeight() / lua.getWidth();
        destino.set(x - r, y - meiaAltura, x + r, y + meiaAltura);
        canvas.save();
        canvas.rotate(giro, x, y);
        canvas.drawBitmap(lua, null, destino, paintBitmap);
        canvas.restore();
    }

    // ------------------------------------------------------------------ partículas

    private void soltar(float x, float y, int quantas, float forca, float duracao) {
        for (int i = 0; i < quantas; i++) {
            float a = random.nextFloat() * 6.283f, v = (0.3f + 0.7f * random.nextFloat()) * forca * dp;
            Particula p = new Particula();
            p.x = x;
            p.y = y;
            p.vx = (float) Math.cos(a) * v;
            p.vy = (float) Math.sin(a) * v;
            p.vida = p.vidaMax = duracao * (0.6f + 0.6f * random.nextFloat());
            p.tam = (4f + random.nextFloat() * 7f) * dp;
            p.cor = i % 3 == 0 ? CLARO : i % 3 == 1 ? CIANO : AZUL;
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
            float a = p.vida / p.vidaMax, freio = Math.max(0f, 1f - 2.2f * dt);
            p.vx *= freio;
            p.vy *= freio;
            p.x += p.vx * dt;
            p.y += p.vy * dt;
            brilho(canvas, p.x, p.y, p.tam * (0.4f + 0.6f * a), p.cor, a);
        }
    }

    // ------------------------------------------------------------------ utilidades

    private void anel(Canvas canvas, float r, float forca) {
        linha.setStrokeWidth((6f * forca + 1f) * dp);
        linha.setColor(comAlpha(AZUL, (int) (150 * forca * forca)));
        canvas.drawCircle(alvoX, alvoY, r, linha);
        linha.setStrokeWidth((1.6f * forca + 0.6f) * dp);
        linha.setColor(comAlpha(CLARO, (int) (200 * forca * forca)));
        canvas.drawCircle(alvoX, alvoY, r, linha);
    }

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
