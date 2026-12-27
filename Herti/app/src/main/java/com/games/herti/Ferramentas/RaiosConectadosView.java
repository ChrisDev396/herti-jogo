package com.games.herti.Ferramentas;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Canvas;
import android.graphics.Color;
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
 * Gume do Trovão, em Canvas: depois que a carta solta some, uma bola elétrica surge no centro de cada
 * carta em campo; todas prontas, os raios correm de uma até a outra, a rede fica acesa um instante e a
 * descarga bate em todas juntas ({@code aoImpacto}: hora do dano). A rede fica um instante crepitando
 * e as bolas se desfazem em faíscas ({@code aoFim}).
 * O desenho da bola é o "anim_orbe_trovao": a bola azul-clara recortada da arte da carta.
 * A luz fica só em volta das bolas e dos raios: nada escurece nem clareia a tela inteira.
 * Os dois eventos sempre disparam, nessa ordem, mesmo se a view sair antes da hora.
 */
public class RaiosConectadosView extends View {

    public interface Eventos {
        void aoImpacto();

        void aoFim();
    }

    /** Espera a carta jogada sumir (Animacao.animUsarCarta) antes de as bolas surgirem. */
    private static final long ESPERA = 260L;
    private static final long SURGE = 320L, ATRASO_SURGE = 60L, CONECTA = 240L, SEGURA = 340L, REDE = 480L, SAIDA = 300L;
    private static final long TROCA_RAIO = 55L, LIMITE_MS = 5000L;

    private static final int AZUL = 0xFF1E78FF;
    private static final int CIANO = 0xFF5AD2FF;
    private static final int CLARO = 0xFFEBFAFF;
    private static final int[] CORES_RAIO = {AZUL, CIANO, CLARO};

    private final float dp;
    private final float[] alvos;           // x, y, largura, altura de cada carta
    private final int[][] ligacoes;        // pares de cartas ligadas por um raio
    private final Eventos eventos;
    private final Random random = new Random();
    private final Bitmap orbe;
    private final boolean[] surgiu;

    private final Paint aditivo = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint linha = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint paintBitmap = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG);
    private final RectF destino = new RectF();
    private final Path path = new Path();

    private long inicio = -1L, ultimo = -1L, trocaRaio = -1L;
    private long sementeRaio;
    private boolean impactou, desfez, terminou, removendo;
    private final List<Particula> particulas = new ArrayList<>();

    private static final class Particula {
        float x, y, vx, vy, vida, vidaMax, tam;
        int cor;
    }

    public RaiosConectadosView(Context context, float[] alvos, Eventos eventos) {
        super(context);
        this.alvos = alvos != null ? alvos : new float[0];
        this.ligacoes = ligacoes(this.alvos);
        this.eventos = eventos;
        this.surgiu = new boolean[nAlvos()];
        this.dp = context.getResources().getDisplayMetrics().density;
        aditivo.setXfermode(new PorterDuffXfermode(PorterDuff.Mode.ADD));
        linha.setStyle(Paint.Style.STROKE);
        linha.setStrokeJoin(Paint.Join.ROUND);
        linha.setStrokeCap(Paint.Cap.ROUND);
        linha.setXfermode(new PorterDuffXfermode(PorterDuff.Mode.ADD));
        BitmapFactory.Options opcoes = new BitmapFactory.Options();
        opcoes.inScaled = false;
        this.orbe = BitmapFactory.decodeResource(context.getResources(), R.drawable.anim_orbe_trovao, opcoes);
        setWillNotDraw(false);
        setClickable(false);
        setFocusable(false);
    }

    /**
     * Quem se liga a quem: duas cartas se conectam quando não há outra no meio do caminho (nenhuma
     * dentro do círculo que tem as duas nas pontas). Todas ficam na mesma rede e os raios não se cruzam
     * nem passam por cima de uma terceira carta.
     */
    static int[][] ligacoes(float[] alvos) {
        int n = alvos.length / 4;
        List<int[]> pares = new ArrayList<>();
        for (int i = 0; i < n; i++) {
            for (int j = i + 1; j < n; j++) {
                float mx = (alvos[i * 4] + alvos[j * 4]) / 2f, my = (alvos[i * 4 + 1] + alvos[j * 4 + 1]) / 2f;
                double raio = Math.hypot(alvos[i * 4] - mx, alvos[i * 4 + 1] - my);
                boolean livre = true;
                for (int k = 0; k < n && livre; k++) {
                    livre = k == i || k == j
                            || Math.hypot(alvos[k * 4] - mx, alvos[k * 4 + 1] - my) >= raio * 0.99;
                }
                if (livre) pares.add(new int[]{i, j});
            }
        }
        return pares.toArray(new int[0][]);
    }

    private int nAlvos() {
        return alvos.length / 4;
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
        if (t > LIMITE_MS || nAlvos() == 0) {
            encerrar();
            return;
        }

        long tConecta = ESPERA + SURGE + (nAlvos() - 1) * ATRASO_SURGE;
        long tImpacto = tConecta + CONECTA + SEGURA, tSaida = tImpacto + REDE, tFim = tSaida + SAIDA;
        if (t >= tImpacto) impacto();
        if (t >= tSaida && !desfez) {
            desfez = true;
            for (int i = 0; i < nAlvos(); i++) faiscas(ax(i), ay(i), raio(i), 12, 150f);
        }
        if (trocaRaio < 0 || t - trocaRaio >= TROCA_RAIO) {
            trocaRaio = t;
            sementeRaio = random.nextLong();
        }

        float some = 1f - suave((t - tSaida) / (float) SAIDA);
        if (t >= tConecta && some > 0f) {
            float corre = desacelerar((t - tConecta) / (float) CONECTA);
            // A descarga: os raios engrossam no impacto e voltam ao normal crepitando.
            float descarga = t >= tImpacto ? 1f - desacelerar((t - tImpacto) / 320f) : 0f;
            for (int l = 0; l < ligacoes.length; l++) desenharLigacao(canvas, l, corre, some, descarga);
        }
        if (some > 0f) {
            for (int i = 0; i < nAlvos(); i++) desenharBola(canvas, i, t, tConecta, tImpacto, some);
        }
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
        for (int i = 0; i < nAlvos(); i++) faiscas(ax(i), ay(i), raio(i), 16, 230f);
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

    /** A bola no centro da carta: surge com um anel e faíscas, crepita, bate no impacto e encolhe no fim. */
    private void desenharBola(Canvas canvas, int i, long t, long tConecta, long tImpacto, float some) {
        float idade = t - ESPERA - i * ATRASO_SURGE;
        if (idade <= 0f) return;
        float x = ax(i), y = ay(i), r = raio(i);
        if (!surgiu[i]) {
            surgiu[i] = true;
            faiscas(x, y, r, 12, 140f);
        }
        float surge = limitar(idade / SURGE);
        float bate = t >= tImpacto ? 1f - desacelerar((t - tImpacto) / 300f) : 0f;
        float tamanho = salto(surge) * (1f + 0.28f * bate) * (0.35f + 0.65f * some);
        float pulso = 0.5f + 0.5f * (float) Math.sin(t * 0.02f + i);

        brilho(canvas, x, y, r * (1.75f + 0.12f * pulso) * tamanho, AZUL, (0.8f + 0.2f * bate) * surge * some);
        if (surge < 1f) anel(canvas, x, y, r * (0.5f + 1.4f * desacelerar(surge)), 1f - surge);
        desenharOrbe(canvas, x, y, r * tamanho, Math.min(1f, surge * 3f) * some);
        // Fios de eletricidade em volta da bola: poucos enquanto carrega, mais fortes no impacto.
        float carga = limitar((t - ESPERA - SURGE * 0.5f) / (float) Math.max(1L, tConecta - ESPERA));
        fiosNaBola(canvas, i, r * tamanho, (0.55f * carga + 0.45f * bate) * some, bate > 0.3f ? 5 : 3);
        if (bate > 0f) {
            brilho(canvas, x, y, r * 1.25f * tamanho, CLARO, 0.75f * bate * bate);
            anel(canvas, x, y, r * (1f + 1.1f * (1f - bate)), bate);
        }
    }

    /** O raio entre duas bolas; {@code corre} é o quanto ele já andou, das duas pontas para o meio. */
    private void desenharLigacao(Canvas canvas, int l, float corre, float some, float descarga) {
        int a = ligacoes[l][0], b = ligacoes[l][1];
        float dx = ax(b) - ax(a), dy = ay(b) - ay(a), dist = (float) Math.hypot(dx, dy);
        if (dist <= 0f) return;
        // Sai da borda de cada bola, um pouco para dentro.
        float ia = raio(a) * 0.75f / dist, ib = raio(b) * 0.75f / dist;
        float x1 = ax(a) + dx * ia, y1 = ay(a) + dy * ia, x2 = ax(b) - dx * ib, y2 = ay(b) - dy * ib;
        Random fixo = new Random(sementeRaio + l * 7919L);
        float[] principal = caminho(fixo, x1, y1, x2, y2, 0.2f);
        traco(canvas, principal, corre, (3.8f + 3.2f * descarga) * dp, some * (0.8f + 0.2f * fixo.nextFloat()));
        traco(canvas, caminho(fixo, x1, y1, x2, y2, 0.34f), corre, (1.7f + 1.2f * descarga) * dp, 0.6f * some);
        if (corre < 1f) {
            // As duas pontas acesas que correm até se encontrar.
            int n = principal.length / 2 - 1, k = Math.min(n, Math.round(n * corre / 2f));
            brilho(canvas, principal[k * 2], principal[k * 2 + 1], 13f * dp, CLARO, 1f);
            brilho(canvas, principal[(n - k) * 2], principal[(n - k) * 2 + 1], 13f * dp, CLARO, 1f);
        }
    }

    private void fiosNaBola(Canvas canvas, int i, float r, float forca, int quantos) {
        if (forca <= 0.02f || r <= 0f) return;
        Random fixo = new Random(sementeRaio + 31L * (i + 1));
        for (int q = 0; q < quantos; q++) {
            double a = fixo.nextFloat() * 6.283, b = a + (fixo.nextFloat() - 0.5f) * 1.3;
            float fim = r * (1.25f + 0.55f * fixo.nextFloat());
            traco(canvas, caminho(fixo, ax(i) + (float) Math.cos(a) * r * 0.8f, ay(i) + (float) Math.sin(a) * r * 0.8f,
                    ax(i) + (float) Math.cos(b) * fim, ay(i) + (float) Math.sin(b) * fim, 0.45f), 1f, 1.2f * dp, forca);
        }
    }

    private float[] caminho(Random r, float x1, float y1, float x2, float y2, float tortura) {
        return RaioEletrico.caminho(r, x1, y1, x2, y2, tortura, dp);
    }

    private void traco(Canvas canvas, float[] p, float corre, float largura, float alpha) {
        RaioEletrico.desenhar(canvas, linha, path, p, corre, largura, alpha, CORES_RAIO);
    }

    private void desenharOrbe(Canvas canvas, float x, float y, float r, float alpha) {
        if (orbe == null || alpha <= 0f || r <= 0f) return;
        paintBitmap.setAlpha((int) (255 * Math.min(1f, alpha)));
        destino.set(x - r, y - r, x + r, y + r);
        canvas.drawBitmap(orbe, null, destino, paintBitmap);
    }

    // ------------------------------------------------------------------ partículas

    private void faiscas(float x, float y, float r, int quantas, float forca) {
        for (int i = 0; i < quantas; i++) {
            float a = random.nextFloat() * 6.283f, v = (0.35f + 0.65f * random.nextFloat()) * forca * dp;
            Particula p = new Particula();
            p.x = x + (float) Math.cos(a) * r * 0.7f;
            p.y = y + (float) Math.sin(a) * r * 0.7f;
            p.vx = (float) Math.cos(a) * v;
            p.vy = (float) Math.sin(a) * v;
            p.vida = p.vidaMax = 0.2f + random.nextFloat() * 0.25f;
            p.tam = (4f + random.nextFloat() * 6f) * dp;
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
            float a = p.vida / p.vidaMax;
            p.x += p.vx * dt;
            p.y += p.vy * dt;
            brilho(canvas, p.x, p.y, p.tam * (0.4f + 0.6f * a), p.cor, a);
        }
    }

    // ------------------------------------------------------------------ utilidades

    private float ax(int i) {
        return alvos[i * 4];
    }

    private float ay(int i) {
        return alvos[i * 4 + 1];
    }

    private float raio(int i) {
        return alvos[i * 4 + 2] * 0.21f;
    }

    private void anel(Canvas canvas, float x, float y, float r, float forca) {
        if (forca <= 0f || r <= 0f) return;
        linha.setStrokeWidth((5f * forca + 1f) * dp);
        linha.setColor(comAlpha(AZUL, (int) (160 * forca * forca)));
        canvas.drawCircle(x, y, r, linha);
        linha.setStrokeWidth((1.4f * forca + 0.6f) * dp);
        linha.setColor(comAlpha(CLARO, (int) (210 * forca * forca)));
        canvas.drawCircle(x, y, r, linha);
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

    /** Cresce passando um pouco do tamanho e assenta. */
    private static float salto(float k) {
        k = limitar(k) - 1f;
        return 1f + 2.7f * k * k * k + 1.7f * k * k;
    }
}
