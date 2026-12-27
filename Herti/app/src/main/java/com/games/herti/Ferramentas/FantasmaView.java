package com.games.herti.Ferramentas;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.PorterDuff;
import android.graphics.PorterDuffXfermode;
import android.graphics.RectF;
import android.view.View;
import android.view.ViewGroup;

import com.games.herti.R;

import java.util.Random;

/**
 * Fantasma, em Canvas: a animação de sempre da lâmina espectral (o desenho "efeitow"), na largura da
 * carta escolhida: em 0,7 s ela aparece e some enquanto cresce de 72% a 100%, e o dano sai no meio
 * ({@code aoImpacto}). Junto com ela, choques verde-limão (a cor dos raios da arte da carta) saem de
 * toda a borda, surgindo e sumindo no mesmo ritmo. No fim, {@code aoFim}.
 * Os dois eventos sempre disparam, nessa ordem, mesmo se a view sair antes da hora.
 */
public class FantasmaView extends View {

    public interface Eventos {
        void aoImpacto();

        void aoFim();
    }

    private static final long DURACAO = 700L, TROCA_RAIO = 60L;
    private static final float ESCALA_INICIAL = 0.72f;
    private static final int CHOQUES = 12;

    private static final int VERDE = 0xFF62D81E;
    private static final int LIMAO = 0xFFB4FF4A;
    private static final int CLARO = 0xFFF6FFD6;
    private static final int[] CORES = {VERDE, LIMAO, CLARO};

    private final float dp;
    private final float x, y, largura, altura;   // centro da carta e tamanho da lâmina
    private final Eventos eventos;
    private final Random random = new Random();
    private final Bitmap lamina;

    private final Paint linha = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint paintBitmap = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG);
    private final RectF destino = new RectF();
    private final Path path = new Path();

    private long inicio = -1L, trocaRaio = -1L, sementeRaio;
    private boolean impactou, terminou, removendo;

    /** @param alvo x e y do centro, largura e altura da carta */
    public FantasmaView(Context context, float[] alvo, Eventos eventos) {
        super(context);
        this.eventos = eventos;
        this.dp = context.getResources().getDisplayMetrics().density;
        BitmapFactory.Options opcoes = new BitmapFactory.Options();
        opcoes.inScaled = false;
        this.lamina = BitmapFactory.decodeResource(context.getResources(), R.drawable.efeitow, opcoes);
        this.x = alvo[0];
        this.y = alvo[1];
        this.largura = alvo[2];
        this.altura = lamina != null ? largura * lamina.getHeight() / lamina.getWidth() : largura * 0.36f;
        linha.setStyle(Paint.Style.STROKE);
        linha.setStrokeJoin(Paint.Join.ROUND);
        linha.setStrokeCap(Paint.Cap.ROUND);
        linha.setXfermode(new PorterDuffXfermode(PorterDuff.Mode.ADD));
        setWillNotDraw(false);
        setClickable(false);
        setFocusable(false);
    }

    // ------------------------------------------------------------------ ciclo

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        long agora = RelogioAnim.agora();
        if (inicio < 0) inicio = agora;
        long t = agora - inicio;
        if (t >= DURACAO) {
            encerrar();
            return;
        }
        if (trocaRaio < 0 || t - trocaRaio >= TROCA_RAIO) {
            trocaRaio = t;
            sementeRaio = random.nextLong();
        }
        float k = suavizar(t / (float) DURACAO);
        if (k >= 0.5f) impacto();
        float alpha = k < 0.5f ? k * 2f : (1f - k) * 2f;
        float escala = ESCALA_INICIAL + (1f - ESCALA_INICIAL) * k;
        choques(canvas, escala, alpha, true);
        desenharLamina(canvas, escala, alpha);
        choques(canvas, escala, alpha, false);
        postInvalidateOnAnimation();
    }

    private void impacto() {
        if (impactou) return;
        impactou = true;
        if (eventos != null) eventos.aoImpacto();
    }

    private void fim() {
        impacto();
        if (terminou) return;
        terminou = true;
        if (eventos != null) eventos.aoFim();
    }

    private void encerrar() {
        fim();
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
        fim();
    }

    // ------------------------------------------------------------------ desenho

    /**
     * Os choques em volta da lâmina. De fora ({@code paraFora}): saem da borda em todas as direções,
     * alguns com um galho. De dentro: correm pela borda, de um ponto ao vizinho.
     */
    private void choques(Canvas canvas, float escala, float alpha, boolean paraFora) {
        Random fixo = new Random(paraFora ? sementeRaio : sementeRaio + 97L);
        int n = paraFora ? CHOQUES : CHOQUES / 2;
        for (int i = 0; i < n; i++) {
            double a = Math.PI * 2 * (i + fixo.nextFloat()) / n;
            float x1 = bordaX(a, escala), y1 = bordaY(a, escala);
            float vivo = alpha * (0.6f + 0.4f * fixo.nextFloat());
            if (!paraFora) {
                double b = a + 0.5 + 0.6 * fixo.nextFloat();
                raio(canvas, fixo, x1, y1, bordaX(b, escala), bordaY(b, escala), 0.5f, 1.3f, vivo);
                continue;
            }
            double direcao = Math.atan2(y1 - y, x1 - x) + (fixo.nextFloat() - 0.5f) * 0.9;
            // Para os lados o choque é mais curto: não passa para a carta vizinha.
            float comprimento = largura * (0.15f + 0.17f * fixo.nextFloat()) * escala
                    * (1f - 0.6f * (float) Math.abs(Math.cos(direcao)));
            float x2 = x1 + (float) Math.cos(direcao) * comprimento, y2 = y1 + (float) Math.sin(direcao) * comprimento;
            raio(canvas, fixo, x1, y1, x2, y2, 0.55f, 1.9f, vivo);
            if (i % 2 == 0) {
                double galho = direcao + (fixo.nextBoolean() ? 0.8 : -0.8);
                float mx = (x1 + x2) / 2f, my = (y1 + y2) / 2f;
                raio(canvas, fixo, mx, my, mx + (float) Math.cos(galho) * comprimento * 0.55f,
                        my + (float) Math.sin(galho) * comprimento * 0.55f, 0.5f, 1.1f, vivo * 0.8f);
            }
        }
    }

    private void raio(Canvas canvas, Random r, float x1, float y1, float x2, float y2, float tortura,
                      float espessura, float alpha) {
        RaioEletrico.desenhar(canvas, linha, path, RaioEletrico.caminho(r, x1, y1, x2, y2, tortura, dp),
                1f, espessura * dp, alpha, CORES);
    }

    private float bordaX(double angulo, float escala) {
        return x + (float) Math.cos(angulo) * largura * 0.42f * escala;
    }

    private float bordaY(double angulo, float escala) {
        return y + (float) Math.sin(angulo) * altura * 0.36f * escala;
    }

    private void desenharLamina(Canvas canvas, float escala, float alpha) {
        if (lamina == null || alpha <= 0f) return;
        paintBitmap.setAlpha((int) (255 * Math.min(1f, alpha)));
        float w = largura * escala / 2f, h = altura * escala / 2f;
        destino.set(x - w, y - h, x + w, y + h);
        canvas.drawBitmap(lamina, null, destino, paintBitmap);
    }

    /** Começa e termina devagar (a curva da animação original). */
    static float suavizar(float k) {
        return (float) (Math.cos((k + 1f) * Math.PI) / 2f) + 0.5f;
    }
}
