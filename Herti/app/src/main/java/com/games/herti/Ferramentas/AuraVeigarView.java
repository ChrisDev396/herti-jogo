package com.games.herti.Ferramentas;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.PathMeasure;
import android.graphics.RadialGradient;
import android.graphics.RectF;
import android.graphics.Shader;
import android.os.SystemClock;
import android.view.View;

/**
 * Aura arcana violeta em volta de uma carta da mão (efeito da carta veigar_a: +X no efeito das
 * cartas da mão). Tudo desenhado em Canvas, nas cores da arte da carta (violeta e lilás).
 *
 * Fica atrás da carta (índice 0 do grupo da carta) e ocupa a carta + "margem" em cada lado:
 * - entrada: um anel de luz se expande da borda e a aura acende (≈650 ms);
 * - brilho suave na borda, respirando;
 * - línguas de chama arcana subindo da borda para fora, tremulando;
 * - dois cometas de energia correndo pela moldura;
 * - faíscas e pequenas runas (losangos) se soltando e subindo.
 */
public class AuraVeigarView extends View {

    private static final long ENTRADA_MS = 650L;

    // Paleta tirada da arte da carta.
    private static final int VIOLETA_ESCURO = Color.rgb(74, 20, 140);
    private static final int VIOLETA = Color.rgb(150, 70, 255);
    private static final int LILAS = Color.rgb(205, 150, 255);
    private static final int BRANCO_LILAS = Color.rgb(248, 228, 255);

    private final int larguraCarta;
    private final int alturaCarta;
    private final int margem;
    private final float dp;
    private final long inicio = SystemClock.uptimeMillis();

    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint linha = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Path borda = new Path();
    private final Path chama = new Path();
    private final Path segmento = new Path();
    private final PathMeasure medida = new PathMeasure();
    private final RectF retCarta = new RectF();
    private final RectF ret = new RectF();
    private final float[] pos = new float[2];
    private final float[] tan = new float[2];
    private final float raio;
    private float comprimento;

    private final int chamas;
    private final float[] faseChama;
    private final float[] velChama;

    public AuraVeigarView(Context context, int larguraCarta, int alturaCarta, int margem) {
        super(context);
        this.larguraCarta = Math.max(1, larguraCarta);
        this.alturaCarta = Math.max(1, alturaCarta);
        this.margem = margem;
        this.dp = context.getResources().getDisplayMetrics().density;
        this.raio = Math.max(3f * dp, this.larguraCarta * 0.06f);

        linha.setStyle(Paint.Style.STROKE);
        linha.setStrokeCap(Paint.Cap.ROUND);
        linha.setStrokeJoin(Paint.Join.ROUND);

        float perimetro = 2f * (this.larguraCarta + this.alturaCarta);
        chamas = Math.max(18, Math.round(perimetro / (13f * dp)));
        faseChama = new float[chamas];
        velChama = new float[chamas];
        java.util.Random r = new java.util.Random(91);
        for (int i = 0; i < chamas; i++) {
            faseChama[i] = r.nextFloat() * 6.283f;
            velChama[i] = 2.2f + r.nextFloat() * 2.4f;
        }
        setWillNotDraw(false);
    }

    /** Chamado a cada quadro pelo animador da Animacao; o tempo real vem do relógio. */
    public void setProgresso(float progresso) {
        invalidate();
    }

    @Override
    protected void onSizeChanged(int w, int h, int oldw, int oldh) {
        super.onSizeChanged(w, h, oldw, oldh);
        montarBorda();
    }

    private void montarBorda() {
        retCarta.set(margem, margem, margem + larguraCarta, margem + alturaCarta);
        borda.reset();
        borda.addRoundRect(retCarta, raio, raio, Path.Direction.CW);
        medida.setPath(borda, true);
        comprimento = medida.getLength();
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        if (comprimento <= 0f) {
            montarBorda();
            if (comprimento <= 0f) return;
        }
        float t = (SystemClock.uptimeMillis() - inicio) / 1000f;
        float entrada = Math.min(1f, t * 1000f / ENTRADA_MS);
        float acende = suave(entrada);
        float respira = 0.82f + 0.18f * (float) Math.sin(t * 2.4f);

        desenharAnelEntrada(canvas, entrada);
        desenharBrilho(canvas, acende * respira);
        desenharChamas(canvas, t, acende);
        desenharCometas(canvas, t, acende);
        desenharFaiscas(canvas, t, acende);
    }

    // ---------------------------------------------------------------- partes

    /** Anel de luz que nasce na borda e se expande ao aplicar o efeito. */
    private void desenharAnelEntrada(Canvas canvas, float entrada) {
        if (entrada >= 1f) return;
        float k = suave(entrada);
        float abre = k * margem * 0.95f;
        ret.set(retCarta.left - abre, retCarta.top - abre, retCarta.right + abre, retCarta.bottom + abre);
        int alpha = (int) (230 * (1f - k));
        linha.setShader(null);
        linha.setStrokeWidth((5f - 3.5f * k) * dp);
        linha.setColor(comAlpha(BRANCO_LILAS, alpha));
        canvas.drawRoundRect(ret, raio + abre, raio + abre, linha);
        linha.setStrokeWidth((12f - 6f * k) * dp);
        linha.setColor(comAlpha(VIOLETA, alpha / 3));
        canvas.drawRoundRect(ret, raio + abre, raio + abre, linha);
        // Clarão rápido na própria carta.
        if (entrada < 0.45f) {
            float f = 1f - entrada / 0.45f;
            paint.setShader(null);
            paint.setColor(comAlpha(LILAS, (int) (120 * f)));
            canvas.drawRoundRect(retCarta, raio, raio, paint);
        }
    }

    /** Brilho macio em volta da carta, em camadas (sem BlurMaskFilter, que não roda em hardware antigo). */
    private void desenharBrilho(Canvas canvas, float intensidade) {
        if (intensidade <= 0f) return;
        linha.setShader(null);
        float[] larguras = {margem * 1.35f, margem * 0.95f, margem * 0.6f, margem * 0.32f};
        int[] alphas = {14, 24, 40, 70};
        int[] cores = {VIOLETA_ESCURO, VIOLETA, VIOLETA, LILAS};
        for (int i = 0; i < larguras.length; i++) {
            linha.setStrokeWidth(larguras[i]);
            linha.setColor(comAlpha(cores[i], (int) (alphas[i] * intensidade)));
            canvas.drawPath(borda, linha);
        }
        // Fio de luz colado na moldura.
        linha.setStrokeWidth(1.6f * dp);
        linha.setColor(comAlpha(BRANCO_LILAS, (int) (170 * intensidade)));
        canvas.drawPath(borda, linha);
    }

    /** Línguas de chama arcana saindo da borda para fora e tremulando. */
    private void desenharChamas(Canvas canvas, float t, float acende) {
        if (acende <= 0f) return;
        float alturaMax = margem * 0.95f;
        float base = Math.max(5f * dp, comprimento / chamas * 0.95f);
        for (int i = 0; i < chamas; i++) {
            // A chama desliza devagar pela moldura, como se a energia circulasse.
            float d = ((i / (float) chamas) + t * 0.035f) % 1f * comprimento;
            medida.getPosTan(d, pos, tan);
            float nx = tan[1], ny = -tan[0];          // normal para fora (caminho horário)
            float tremor = 0.5f + 0.5f * (float) Math.sin(t * velChama[i] + faseChama[i]);
            float tremor2 = (float) Math.sin(t * velChama[i] * 1.7f + faseChama[i] * 2f);
            float alt = alturaMax * (0.3f + 0.7f * tremor * tremor) * acende;
            if (alt < 2f * dp) continue;
            float meia = base * (0.3f + 0.12f * tremor);
            // Ponta balança de lado.
            float lado = tremor2 * meia * 0.9f;
            float px = pos[0] + nx * alt + tan[0] * lado;
            float py = pos[1] + ny * alt + tan[1] * lado;
            float bx1 = pos[0] - tan[0] * meia, by1 = pos[1] - tan[1] * meia;
            float bx2 = pos[0] + tan[0] * meia, by2 = pos[1] + tan[1] * meia;
            chama.reset();
            chama.moveTo(bx1, by1);
            chama.quadTo(bx1 + nx * alt * 0.55f, by1 + ny * alt * 0.55f, px, py);
            chama.quadTo(bx2 + nx * alt * 0.55f, by2 + ny * alt * 0.55f, bx2, by2);
            chama.close();
            paint.setShader(new LinearGradient(pos[0], pos[1], px, py,
                    new int[]{comAlpha(LILAS, (int) (235 * acende)), comAlpha(VIOLETA, (int) (190 * acende)),
                            comAlpha(VIOLETA_ESCURO, 0)},
                    new float[]{0f, 0.45f, 1f}, Shader.TileMode.CLAMP));
            canvas.drawPath(chama, paint);
            // Núcleo claro da chama, menor e mais baixo.
            float ax = pos[0] + nx * alt * 0.55f + tan[0] * lado * 0.6f;
            float ay = pos[1] + ny * alt * 0.55f + tan[1] * lado * 0.6f;
            float m2 = meia * 0.5f;
            chama.reset();
            chama.moveTo(pos[0] - tan[0] * m2, pos[1] - tan[1] * m2);
            chama.quadTo(pos[0] - tan[0] * m2 + nx * alt * 0.3f, pos[1] - tan[1] * m2 + ny * alt * 0.3f, ax, ay);
            chama.quadTo(pos[0] + tan[0] * m2 + nx * alt * 0.3f, pos[1] + tan[1] * m2 + ny * alt * 0.3f,
                    pos[0] + tan[0] * m2, pos[1] + tan[1] * m2);
            chama.close();
            paint.setShader(new LinearGradient(pos[0], pos[1], ax, ay,
                    comAlpha(BRANCO_LILAS, (int) (200 * acende)), comAlpha(LILAS, 0), Shader.TileMode.CLAMP));
            canvas.drawPath(chama, paint);
        }
        paint.setShader(null);
    }

    /** Dois cometas de energia correndo pela moldura, com cauda que afina. */
    private void desenharCometas(Canvas canvas, float t, float acende) {
        if (acende <= 0f) return;
        float cauda = comprimento * 0.22f;
        int passos = 7;
        for (int c = 0; c < 2; c++) {
            float cabeca = ((t * 0.32f + c * 0.5f) % 1f) * comprimento;
            for (int s = 0; s < passos; s++) {
                float a = s / (float) passos, b = (s + 1) / (float) passos;
                float d0 = cabeca - cauda * b, d1 = cabeca - cauda * a;
                segmento.reset();
                pegarSegmento(d0, d1, segmento);
                float forca = 1f - a;                // 1 na cabeça, some na cauda
                linha.setShader(null);
                linha.setStrokeWidth((1.2f + 3.4f * forca) * dp);
                linha.setColor(comAlpha(s == 0 ? BRANCO_LILAS : LILAS, (int) (235 * forca * acende)));
                canvas.drawPath(segmento, linha);
            }
            medida.getPosTan(cabeca, pos, tan);
            brilho(canvas, pos[0], pos[1], 13f * dp, LILAS, acende);
            paint.setShader(null);
            paint.setColor(comAlpha(Color.WHITE, (int) (240 * acende)));
            canvas.drawCircle(pos[0], pos[1], 2.4f * dp, paint);
        }
    }

    /** Faíscas e runas (losangos) que se soltam da borda e sobem. */
    private void desenharFaiscas(Canvas canvas, float t, float acende) {
        if (acende <= 0f) return;
        int total = Math.max(10, chamas / 2);
        for (int i = 0; i < total; i++) {
            float ciclo = 1.6f + (i % 5) * 0.22f;
            float bruto = t / ciclo + i * 0.618f;
            float fase = bruto % 1f;
            int geracao = (int) bruto;
            float sorteio = frac((float) Math.sin((i * 12.9898f + geracao * 78.233f)) * 43758.545f);
            medida.getPosTan(sorteio * comprimento, pos, tan);
            float nx = tan[1], ny = -tan[0];
            float sai = fase * margem * 0.95f;
            float x = pos[0] + nx * sai + (float) Math.sin(fase * 6f + i) * 3f * dp;
            float y = pos[1] + ny * sai - fase * margem * 0.35f;   // sobe um pouco, como brasa
            float a = (float) Math.sin(fase * Math.PI) * acende;
            if (a <= 0.02f) continue;
            if (i % 3 == 0) {
                // Runa: losango pequeno girando.
                float r = (2.6f + sorteio * 1.6f) * dp;
                canvas.save();
                canvas.rotate(fase * 140f + i * 30f, x, y);
                chama.reset();
                chama.moveTo(x, y - r * 1.4f);
                chama.lineTo(x + r, y);
                chama.lineTo(x, y + r * 1.4f);
                chama.lineTo(x - r, y);
                chama.close();
                brilho(canvas, x, y, r * 3.2f, VIOLETA, a * 0.9f);
                paint.setShader(null);
                paint.setColor(comAlpha(BRANCO_LILAS, (int) (230 * a)));
                canvas.drawPath(chama, paint);
                canvas.restore();
            } else {
                float r = (1.1f + sorteio * 1.3f) * dp;
                brilho(canvas, x, y, r * 3.5f, LILAS, a * 0.8f);
                paint.setShader(null);
                paint.setColor(comAlpha(Color.WHITE, (int) (220 * a)));
                canvas.drawCircle(x, y, r, paint);
            }
        }
    }

    // ---------------------------------------------------------------- utilidades

    private void pegarSegmento(float d0, float d1, Path destino) {
        // Trata a volta completa do caminho fechado.
        if (d1 < 0f) {
            d0 += comprimento;
            d1 += comprimento;
        }
        if (d0 < 0f) {
            medida.getSegment(comprimento + d0, comprimento, destino, true);
            medida.getSegment(0f, Math.max(0f, d1), destino, true);
        } else {
            medida.getSegment(d0, d1, destino, true);
        }
    }

    private void brilho(Canvas canvas, float x, float y, float r, int cor, float intensidade) {
        if (r <= 0f || intensidade <= 0f) return;
        paint.setShader(new RadialGradient(x, y, r,
                new int[]{comAlpha(cor, (int) (150 * intensidade)), comAlpha(cor, 0)},
                null, Shader.TileMode.CLAMP));
        canvas.drawCircle(x, y, r, paint);
        paint.setShader(null);
    }

    private static int comAlpha(int cor, int alpha) {
        return Color.argb(Math.max(0, Math.min(255, alpha)), Color.red(cor), Color.green(cor), Color.blue(cor));
    }

    private static float suave(float x) {
        x = Math.max(0f, Math.min(1f, x));
        return x * x * (3f - 2f * x);
    }

    private static float frac(float v) {
        return v - (float) Math.floor(v);
    }
}
