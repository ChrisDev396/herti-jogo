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
 * Cetro Vampírico, em Canvas: depois que a carta solta some, uma esfera vermelha surge no centro de
 * cada unidade inimiga com um clarão e partículas; todas prontas, batem juntas ({@code aoImpacto}:
 * hora do dano), ficam um instante e voam em linha reta até a vida do jogador, encolhendo e sumindo.
 * Quando a última chega, {@code aoCurar}. A esfera de uma carta que não perdeu vida (a defesa segurou
 * tudo) se desfaz ali mesmo, sem voar.
 * O desenho da esfera é o "anim_orbe_vampirico": o orbe recortado da arte da carta.
 * Os dois eventos sempre disparam, nessa ordem, mesmo se a view sair antes da hora.
 */
public class CetroVampiricoView extends View {

    public interface Eventos {
        /** Hora de aplicar o dano. */
        void aoImpacto();

        /** Depois do dano: a esfera do alvo {@code i} leva vida para o jogador? */
        boolean levaVida(int i);

        /** As esferas chegaram na vida do jogador: hora da cura. */
        void aoCurar();
    }

    /** Espera a carta jogada sumir (Animacao.animUsarCarta) antes de as esferas surgirem. */
    private static final long ESPERA = 260L;
    private static final long SURGE = 340L, ATRASO_SURGE = 40L, PRONTA = 90L, PAUSA = 400L;
    private static final long VOO = 420L, ATRASO_VOO = 50L, SAIDA = 420L;
    private static final long LIMITE_MS = 5000L;
    private static final int RAIOS = 10;

    private static final int VERMELHO = Color.rgb(255, 30, 40);
    private static final int VINHO = Color.rgb(150, 0, 40);
    private static final int LARANJA = Color.rgb(255, 120, 60);
    private static final int CLARO = Color.rgb(255, 225, 215);
    private static final int CURA = Color.rgb(34, 176, 74);

    private final float dp;
    private final float[] alvos;           // x, y, largura, altura de cada alvo
    private final float[] vida;            // x, y da vida do jogador (null = as esferas se desfazem no lugar)
    private final Eventos eventos;
    private final Random random = new Random();
    private final Bitmap orbe;
    private final boolean[] leva;
    private final boolean[] desfez;
    private final boolean[] surgiu;

    private final Paint aditivo = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint linha = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint paintBitmap = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG);
    private final RectF destino = new RectF();

    private long inicio = -1L, ultimo = -1L;
    private int voando;
    private boolean impactou, curou, removendo;
    private final List<Particula> particulas = new ArrayList<>();

    private static final class Particula {
        float x, y, vx, vy, vida, vidaMax, tam, peso;
        int cor;
    }

    public CetroVampiricoView(Context context, float[] alvos, float[] vida, Eventos eventos) {
        super(context);
        this.alvos = alvos != null ? alvos : new float[0];
        this.vida = vida;
        this.eventos = eventos;
        this.leva = new boolean[nAlvos()];
        this.desfez = new boolean[nAlvos()];
        this.surgiu = new boolean[nAlvos()];
        this.dp = context.getResources().getDisplayMetrics().density;
        aditivo.setXfermode(new PorterDuffXfermode(PorterDuff.Mode.ADD));
        linha.setStyle(Paint.Style.STROKE);
        linha.setXfermode(new PorterDuffXfermode(PorterDuff.Mode.ADD));
        BitmapFactory.Options opcoes = new BitmapFactory.Options();
        opcoes.inScaled = false;
        this.orbe = BitmapFactory.decodeResource(context.getResources(), R.drawable.anim_orbe_vampirico, opcoes);
        setWillNotDraw(false);
        setClickable(false);
        setFocusable(false);
    }

    private int nAlvos() {
        return alvos.length / 4;
    }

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
            encerrar();
            return;
        }

        long tImpacto = ESPERA + SURGE + (nAlvos() - 1) * ATRASO_SURGE + PRONTA, tVoo = tImpacto + PAUSA;
        if (t >= tImpacto) impacto();
        long tCura = tVoo + (voando > 0 ? VOO + (voando - 1) * ATRASO_VOO : 0L);

        int ordem = 0;
        for (int i = 0; i < nAlvos(); i++) {
            if (t < tVoo) {
                desenharNaCarta(canvas, i, t, tImpacto);
            } else if (leva[i]) {
                desenharVoo(canvas, i, (t - tVoo - ordem * ATRASO_VOO) / (float) VOO);
                ordem++;
            } else if (!desfez[i]) {
                desfez[i] = true;
                estilhacos(ox(i), oy(i), raio(i), 18, 130f, 160f);
            }
        }
        if (impactou && t >= tCura) curar();
        if (voando > 0 && t >= tVoo + VOO) desenharChegada(canvas, (t - tVoo - VOO) / (float) (SAIDA + (voando - 1) * ATRASO_VOO));
        atualizarParticulas(canvas, dt);

        if (t >= tCura + SAIDA && particulas.isEmpty()) {
            encerrar();
            return;
        }
        postInvalidateOnAnimation();
    }

    // ------------------------------------------------------------------ eventos

    private void impacto() {
        if (impactou) return;
        impactou = true;
        if (eventos == null) return;
        eventos.aoImpacto();
        for (int i = 0; i < nAlvos(); i++) {
            leva[i] = vida != null && eventos.levaVida(i);
            if (leva[i]) voando++;
            estilhacos(ox(i), oy(i), raio(i), 16, 170f, 60f);
        }
    }

    private void curar() {
        if (curou) return;
        curou = true;
        if (eventos != null) eventos.aoCurar();
    }

    private void encerrar() {
        impacto();
        curar();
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
        curar();
    }

    // ------------------------------------------------------------------ cenas

    /** A esfera no centro da carta: surge com clarão e partículas, bate (dano) e espera a hora de voar. */
    private void desenharNaCarta(Canvas canvas, int i, long t, long tImpacto) {
        float idade = t - ESPERA - i * ATRASO_SURGE;
        if (idade <= 0f) return;
        float x = ox(i), y = oy(i), r = raio(i);
        if (!surgiu[i]) {
            surgiu[i] = true;
            estilhacos(x, y, r, 20, 150f, 0f);
        }
        float surge = limitar(idade / SURGE);
        float bate = limitar((t - tImpacto) / 260f);
        boolean bateu = t >= tImpacto;

        // Clarão de luz de onde a esfera nasce: raios curtos, um anel e o brilho que se apaga.
        float luz = 1f - surge;
        if (luz > 0f) {
            raios(canvas, x, y, r * (0.7f + 1.5f * desacelerar(surge)), luz, i);
            brilho(canvas, x, y, r * (1.3f + 1.1f * surge), LARANJA, luz);
            anel(canvas, x, y, r * (0.5f + 1.5f * desacelerar(surge)), luz, VERMELHO, 5f);
        }

        float tamanho = salto(surge) * (bateu ? 1f + 0.2f * (1f - desacelerar(bate)) : 1f);
        float pulso = 0.5f + 0.5f * (float) Math.sin(t * 0.014f);
        brilho(canvas, x, y, r * (1.6f + 0.12f * pulso) * tamanho, VINHO, 0.85f * surge);
        brilho(canvas, x, y, r * 1.35f * tamanho, VERMELHO, (0.55f + 0.15f * pulso) * surge);
        desenharOrbe(canvas, x, y, r * tamanho, Math.min(1f, surge * 3f));
        brilho(canvas, x, y, r * tamanho, CLARO, luz * luz);
        if (bateu && bate < 1f) {
            brilho(canvas, x, y, r * 1.2f * tamanho, LARANJA, 1f - bate);
            anel(canvas, x, y, r * (0.9f + 1.2f * desacelerar(bate)), 1f - bate, VERMELHO, 6f);
        }
    }

    /** Raios finos de luz saindo do centro. */
    private void raios(Canvas canvas, float x, float y, float comprimento, float forca, int semente) {
        linha.setStrokeCap(Paint.Cap.ROUND);
        for (int j = 0; j < RAIOS; j++) {
            double a = Math.PI * 2 * j / RAIOS + semente * 0.7;
            float fim = comprimento * (j % 2 == 0 ? 1f : 0.7f), ini = fim * 0.45f;
            float cos = (float) Math.cos(a), sen = (float) Math.sin(a);
            linha.setStrokeWidth((0.8f + 2.2f * forca) * dp);
            linha.setColor(comAlpha(j % 2 == 0 ? CLARO : LARANJA, (int) (200 * forca)));
            canvas.drawLine(x + cos * ini, y + sen * ini, x + cos * fim, y + sen * fim, linha);
        }
    }

    /** A esfera voa em linha reta até a vida, encolhendo; no fim do caminho some dentro dela. */
    private void desenharVoo(Canvas canvas, int i, float k) {
        if (k >= 1f) return;
        float anda = acelerar(k);
        float some = 1f - suave((limitar(k) - 0.92f) / 0.08f);
        float r = raio(i), tamanho = lerp(1f, 0.42f, anda);
        for (int c = 11; c >= 1; c--) {
            float kc = anda - c * 0.03f;
            if (kc <= 0f) continue;
            float f = 1f - c / 12f;
            brilho(canvas, lerp(ox(i), vida[0], kc), lerp(oy(i), vida[1], kc), r * tamanho * (0.35f + 0.75f * f),
                    c > 5 ? VINHO : VERMELHO, 0.75f * f * some);
        }
        float x = lerp(ox(i), vida[0], anda), y = lerp(oy(i), vida[1], anda);
        if (k > 0.05f) estilhacos(x, y, r * tamanho, 1, 40f, 0f);
        brilho(canvas, x, y, r * 1.6f * tamanho, VERMELHO, 0.8f * some);
        desenharOrbe(canvas, x, y, r * tamanho, some);
    }

    /** A vida do jogador acende em vermelho a cada chegada e termina no verde da cura. */
    private void desenharChegada(Canvas canvas, float k) {
        if (k >= 1f) return;
        float f = 1f - limitar(k);
        float r = 46f * dp;
        brilho(canvas, vida[0], vida[1], r * 1.5f, VERMELHO, 0.8f * f * f);
        brilho(canvas, vida[0], vida[1], r * 1.7f, CURA, 0.9f * (float) Math.sin(Math.PI * Math.sqrt(limitar(k))));
        anel(canvas, vida[0], vida[1], r * (0.8f + 0.9f * desacelerar(k)), f, VERMELHO, 5f);
    }

    private void desenharOrbe(Canvas canvas, float x, float y, float r, float alpha) {
        if (orbe == null || alpha <= 0f || r <= 0f) return;
        paintBitmap.setAlpha((int) (255 * Math.min(1f, alpha)));
        destino.set(x - r, y - r, x + r, y + r);
        canvas.drawBitmap(orbe, null, destino, paintBitmap);
    }

    // ------------------------------------------------------------------ partículas

    /** Solta partículas para todos os lados; {@code peso} é o quanto elas caem. */
    private void estilhacos(float x, float y, float r, int quantas, float forca, float peso) {
        for (int i = 0; i < quantas; i++) {
            float a = random.nextFloat() * 6.283f;
            float v = (0.35f + 0.65f * random.nextFloat()) * forca * dp;
            Particula p = new Particula();
            p.x = x + (float) Math.cos(a) * r * 0.7f;
            p.y = y + (float) Math.sin(a) * r * 0.7f;
            p.vx = (float) Math.cos(a) * v;
            p.vy = (float) Math.sin(a) * v;
            p.vida = p.vidaMax = 0.25f + random.nextFloat() * 0.3f;
            p.tam = (6f + random.nextFloat() * 9f) * dp;
            p.cor = random.nextInt(3) == 0 ? LARANJA : VERMELHO;
            p.peso = peso;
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
            float a = p.vida / p.vidaMax;
            p.vy += p.peso * dp * dt;
            p.x += p.vx * dt;
            p.y += p.vy * dt;
            brilho(canvas, p.x, p.y, p.tam * (0.4f + 0.6f * a), p.cor, a);
        }
    }

    // ------------------------------------------------------------------ utilidades

    private float aw(int i) {
        return alvos[i * 4 + 2];
    }

    /** A esfera fica no centro da carta (o número do dano passa na frente, ver Animacao). */
    private float ox(int i) {
        return alvos[i * 4];
    }

    private float oy(int i) {
        return alvos[i * 4 + 1];
    }

    private float raio(int i) {
        return aw(i) * 0.26f;
    }

    private void anel(Canvas canvas, float x, float y, float r, float forca, int cor, float espessura) {
        if (forca <= 0f || r <= 0f) return;
        float a = forca * forca;
        linha.setStrokeWidth((espessura * forca + 1.5f) * dp);
        linha.setColor(comAlpha(cor, (int) (120 * a)));
        canvas.drawCircle(x, y, r, linha);
        linha.setStrokeWidth((espessura * 0.25f * forca + 0.8f) * dp);
        linha.setColor(comAlpha(CLARO, (int) (190 * a)));
        canvas.drawCircle(x, y, r, linha);
    }

    private void brilho(Canvas canvas, float x, float y, float r, int cor, float intensidade) {
        if (r <= 0f || intensidade <= 0f) return;
        aditivo.setShader(new RadialGradient(x, y, r,
                comAlpha(cor, (int) (170 * Math.min(1f, intensidade))), comAlpha(cor, 0), Shader.TileMode.CLAMP));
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

    private static float acelerar(float k) {
        k = limitar(k);
        return k * k;
    }

    private static float desacelerar(float k) {
        k = 1f - limitar(k);
        return 1f - k * k;
    }

    private static float suave(float k) {
        k = limitar(k);
        return k * k * (3f - 2f * k);
    }

    /** Cresce de 0 a 1 passando um pouco do tamanho no fim. */
    private static float salto(float k) {
        k = limitar(k) - 1f;
        return 1f + 2.4f * k * k * k + 1.4f * k * k;
    }
}
