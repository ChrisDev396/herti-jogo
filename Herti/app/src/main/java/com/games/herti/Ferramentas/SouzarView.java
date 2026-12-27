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
import android.view.ViewGroup;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/**
 * Animações das cartas do Souzar, em Canvas, nas cores elétricas das artes (azul e ciano):
 * <ul>
 *   <li>{@link #MARTELO} (carta_souzar_a, dano no alvo): o martelo de trovão entra pela direita girando,
 *   para reto e grande no centro da tela e então vai até o alvo, diminuindo e girando até bater nele
 *   com a face da cabeça ({@code aoImpacto}); uma onda de choque curta se abre em volta dele.</li>
 *   <li>{@link #TEMPESTADE} (souzar_b, dano numa fileira): uma nuvem de tempestade acende no alto da
 *   tela e raios descem do topo em cada carta da fileira ({@code aoImpacto}).</li>
 * </ul>
 * Cada raio é gerado por deslocamento de ponto médio, com galhos, e é refeito a cada ~55 ms para
 * tremular. Os eventos sempre disparam, mesmo se a view sair antes da hora.
 */
public class SouzarView extends View {

    public static final int MARTELO = 1;
    public static final int TEMPESTADE = 2;

    public interface Eventos {
        /** Hora de aplicar o dano. */
        void aoImpacto();

        /** A animação terminou (a view sai em seguida). */
        void aoFim();
    }

    // Martelo
    private static final long MAR_ENTRA = 520L, MAR_PAUSA = 300L, MAR_GOLPE = 340L, MAR_SAIDA = 480L;
    // Tempestade
    private static final long TEM_CARGA = 560L, TEM_QUEDA = 120L, TEM_FEIXE = 170L, TEM_RAIO = 520L, TEM_SAIDA = 420L;
    private static final long LIMITE_MS = 4000L;
    private static final long TROCA_RAIO_MS = 90L;

    /** Brilho mais contido, no ritmo das animações tradicionais do jogo. */
    private static final float FATOR_BRILHO = 1f;

    private static final int AZUL_ESCURO = Color.rgb(6, 26, 70);
    private static final int AZUL = Color.rgb(40, 140, 255);
    private static final int CIANO = Color.rgb(110, 225, 255);
    private static final int BRANCO_AZUL = Color.rgb(235, 250, 255);

    private final float dp;
    private final int modo;
    private final Eventos eventos;
    private final float[] alvos;           // x, y, largura, altura de cada alvo
    private final float linhaY;            // Tempestade: altura da fileira
    private final Random random = new Random();

    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint aditivo = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint linha = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint paintBitmap = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG);
    private final android.graphics.Bitmap martelo;
    private final Path path = new Path();
    private final RectF ret = new RectF();

    private long inicio = -1L, ultimo = -1L, ultimaTroca = -1L;
    private boolean impactou, terminou, removendo;
    private final List<Particula> particulas = new ArrayList<>();
    /** Raios atuais (cada um uma lista de pontos x,y), refeitos para tremular. */
    private final List<float[]> raios = new ArrayList<>();
    private final List<Float> forcaRaios = new ArrayList<>();

    private static final class Particula {
        float x, y, vx, vy, vida, vidaMax, tam, gravidade;
        int cor;
    }

    public SouzarView(Context context, int modo, float[] alvos, float linhaY, Eventos eventos) {
        super(context);
        this.modo = modo;
        this.alvos = alvos != null ? alvos : new float[0];
        this.linhaY = linhaY;
        this.eventos = eventos;
        this.dp = context.getResources().getDisplayMetrics().density;
        aditivo.setXfermode(new PorterDuffXfermode(PorterDuff.Mode.ADD));
        aditivo.setFilterBitmap(true);
        this.martelo = modo == MARTELO
                ? android.graphics.BitmapFactory.decodeResource(context.getResources(), com.games.herti.R.drawable.hammer)
                : null;
        linha.setStyle(Paint.Style.STROKE);
        linha.setStrokeCap(Paint.Cap.ROUND);
        linha.setStrokeJoin(Paint.Join.ROUND);
        setWillNotDraw(false);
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
        if (t > LIMITE_MS) {
            forcarFim();
            return;
        }
        boolean acabou = modo == MARTELO ? desenharMartelo(canvas, t) : desenharTempestade(canvas, t);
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

    // ------------------------------------------------------------------ Martelo (souzar_a)

    /**
     * Na imagem "hammer" (quadrada) a cabeça ocupa o alto: as faces laterais ficam a ~38% do lado
     * para cada lado do centro, na altura de ~30% acima do centro. Girado 90°, uma dessas faces vira
     * a parte de baixo, que é a que acerta o alvo.
     */
    private static final float FACE_X = 0.37f, FACE_Y = -0.30f;

    private boolean desenharMartelo(Canvas canvas, long t) {
        float w = getWidth(), h = getHeight();
        if (nAlvos() == 0) {
            impacto();
            return true;
        }
        long tPausa = MAR_ENTRA, tGolpe = tPausa + MAR_PAUSA, tImpacto = tGolpe + MAR_GOLPE, tFim = tImpacto + MAR_SAIDA;
        float alvoX = ax(0), alvoY = ay(0);
        // Gira para o lado do alvo: alvo à esquerda → anti-horário (a face esquerda desce).
        float sentido = alvoX < w / 2f ? -1f : 1f;
        float ladoGrande = Math.min(w, h) * 0.72f;
        float ladoFinal = Math.max(70f * dp, aw(0) * 1.15f);
        float centroX = w / 2f, centroY = h * 0.45f;
        float giroRecuo = -18f * sentido, giroFinal = 90f * sentido;
        float[] face = posicaoFace(ladoFinal, giroFinal, sentido);
        float finalX = alvoX - face[0], finalY = alvoY - face[1];

        if (t < tPausa) {
            // Entra pela direita girando (anti-horário, como se rolasse para a esquerda) e crescendo.
            float k = t / (float) MAR_ENTRA;
            float e = desacelerar(k);
            float cx = lerp(w + ladoGrande * 0.7f, centroX, e);
            float cy = lerp(h * 0.32f, centroY, e);
            float lado = ladoGrande * (0.4f + 0.6f * e);
            float giro = 630f * (1f - e);
            float alpha = Math.min(1f, k * 4f);
            brilho(canvas, cx, cy, lado * 0.75f, AZUL, 0.45f * alpha);
            desenharMarteloEm(canvas, cx, cy, lado, giro, alpha, false);
            return false;
        }

        if (t < tGolpe) {
            // Reto, grande, no centro: pulsa, acende e recua um pouco para tomar impulso.
            float k = (t - tPausa) / (float) MAR_PAUSA;
            float pulso = 1f + 0.04f * (float) Math.sin(k * Math.PI);
            float giro = giroRecuo * suave((k - 0.35f) / 0.65f);
            float tremor = k > 0.5f ? (random.nextFloat() - 0.5f) * 2.5f * dp : 0f;
            brilho(canvas, centroX, centroY, ladoGrande * (0.8f + 0.15f * k), CIANO, 0.45f + 0.3f * k);
            desenharMarteloEm(canvas, centroX + tremor, centroY, ladoGrande * pulso, giro, 1f, k > 0.3f);
            return false;
        }

        if (t < tImpacto) {
            // Golpe: vai até o alvo diminuindo e girando até a face da cabeça bater nele.
            float k = (t - tGolpe) / (float) MAR_GOLPE;
            for (int g = 3; g >= 1; g--) {
                float kg = k - g * 0.07f;
                if (kg > 0f) {
                    desenharGolpe(canvas, kg, 0.22f / g, centroX, centroY, finalX, finalY,
                            ladoGrande, ladoFinal, giroRecuo, giroFinal);
                }
            }
            desenharGolpe(canvas, k, 1f, centroX, centroY, finalX, finalY, ladoGrande, ladoFinal, giroRecuo, giroFinal);
            return false;
        }

        // Impacto: o dano entra agora, com onda de choque em volta do alvo.
        if (!impactou) {
            impacto();
            faiscas(alvoX, alvoY, 22, 1.25f);
        }
        float k = Math.min(1f, (t - tImpacto) / (float) MAR_SAIDA);

        float onda = 1f - k;
        if (onda > 0f) {
            float r = lerp(aw(0) * 0.3f, aw(0) * 0.95f, desacelerar(k));
            float a = onda * onda;
            linha.setShader(null);
            linha.setStrokeWidth((10f * onda + 2f) * dp);
            linha.setColor(comAlpha(CIANO, (int) (110 * a)));
            canvas.drawCircle(alvoX, alvoY, r, linha);
            linha.setStrokeWidth((2.5f * onda + 1f) * dp);
            linha.setColor(comAlpha(BRANCO_AZUL, (int) (230 * a)));
            canvas.drawCircle(alvoX, alvoY, r, linha);
        }

        desenharImpacto(canvas, alvoX, alvoY, aw(0), k, 1f);

        // O martelo quica de leve sobre o ponto de contato e some.
        float quique = (float) Math.sin(Math.min(1f, k / 0.45f) * Math.PI);
        float alpha = 1f - suave((k - 0.35f) / 0.65f);
        if (alpha > 0f) {
            canvas.save();
            canvas.rotate(-12f * sentido * quique, alvoX, alvoY);
            canvas.translate(0f, -6f * dp * quique);
            brilho(canvas, alvoX, alvoY, ladoFinal * 0.9f, CIANO, 0.6f * alpha * (1f - k));
            desenharMarteloEm(canvas, finalX, finalY, ladoFinal, giroFinal, alpha, k < 0.4f);
            canvas.restore();
        }
        return t >= tFim;
    }

    /** Um quadro do golpe em {@code k} (0..1): acelera até o alvo, diminui e gira. */
    private void desenharGolpe(Canvas canvas, float k, float alpha, float x0, float y0, float x1, float y1,
                               float lado0, float lado1, float giro0, float giro1) {
        k = Math.max(0f, Math.min(1f, k));
        float acelera = k * k;
        float cx = lerp(x0, x1, acelera), cy = lerp(y0, y1, acelera);
        float lado = lerp(lado0, lado1, desacelerar(k));
        float giro = lerp(giro0, giro1, acelera);
        if (alpha >= 1f) brilho(canvas, cx, cy, lado * 0.8f, CIANO, 0.55f);
        desenharMarteloEm(canvas, cx, cy, lado, giro, alpha, true);
    }

    /** Onde a face da cabeça que vai bater fica, em relação ao centro da imagem, já girada. */
    private static float[] posicaoFace(float lado, float giro, float sentido) {
        float lx = FACE_X * sentido * lado, ly = FACE_Y * lado;
        double r = Math.toRadians(giro);
        float cos = (float) Math.cos(r), sin = (float) Math.sin(r);
        return new float[]{lx * cos - ly * sin, lx * sin + ly * cos};
    }

    /** Martelo de trovão (asset "hammer") centrado em (cx, cy), girado em volta do centro. */
    private void desenharMarteloEm(Canvas canvas, float cx, float cy, float lado, float giro, float alpha, boolean aceso) {
        if (alpha <= 0f || martelo == null) return;
        ret.set(cx - lado / 2f, cy - lado / 2f, cx + lado / 2f, cy + lado / 2f);
        canvas.save();
        canvas.rotate(giro, cx, cy);
        paintBitmap.setAlpha((int) (255 * Math.min(1f, alpha)));
        canvas.drawBitmap(martelo, null, ret, paintBitmap);
        if (aceso) {
            // Carregado: uma segunda cópia somada deixa o martelo mais claro.
            aditivo.setAlpha((int) (120 * Math.min(1f, alpha)));
            canvas.drawBitmap(martelo, null, ret, aditivo);
            aditivo.setAlpha(255);
        }
        canvas.restore();
    }

    private static float lerp(float a, float b, float k) {
        return a + (b - a) * k;
    }

    private static float desacelerar(float k) {
        k = Math.max(0f, Math.min(1f, k));
        float inverso = 1f - k;
        return 1f - inverso * inverso;
    }

    // ------------------------------------------------------------------ Tempestade (souzar_b)

    private boolean desenharTempestade(Canvas canvas, long t) {
        float w = getWidth(), h = getHeight();
        float cx = w / 2f, cy = linhaY;
        long tFeixe = TEM_CARGA, tAbre = tFeixe + TEM_QUEDA, tRaio = tAbre + TEM_FEIXE, tSaida = tRaio + TEM_RAIO, tFim = tSaida + TEM_SAIDA;

        float escuro = t < tFeixe ? suave(t / (float) tFeixe) : 1f - suave((t - tSaida) / (float) TEM_SAIDA);
        paint.setShader(null);
        paint.setColor(comAlpha(AZUL_ESCURO, (int) (100 * Math.max(0f, escuro))));
        canvas.drawRect(0, 0, w, h, paint);

        // Faixa da fileira acendendo (mostra a área atingida).
        float faixa = t < tFeixe ? 0.35f * suave(t / (float) tFeixe) : (t < tSaida ? 1f : 1f - suave((t - tSaida) / (float) TEM_SAIDA));
        float alturaFaixa = alturaFileira() * 0.75f;
        if (faixa > 0f) {
            paint.setShader(new LinearGradient(0, cy - alturaFaixa, 0, cy + alturaFaixa,
                    new int[]{comAlpha(AZUL, 0), comAlpha(AZUL, (int) (70 * faixa)), comAlpha(CIANO, (int) (95 * faixa)),
                            comAlpha(AZUL, (int) (70 * faixa)), comAlpha(AZUL, 0)},
                    new float[]{0f, 0.3f, 0.5f, 0.7f, 1f}, Shader.TileMode.CLAMP));
            canvas.drawRect(0, cy - alturaFaixa, w, cy + alturaFaixa, paint);
            paint.setShader(null);
        }

        // Carga: nuvem de tempestade no alto da tela, com relâmpagos por dentro.
        float alturaNuvem = h * 0.2f;
        float nuvem = t < tSaida ? suave(Math.min(1f, t / (float) TEM_CARGA)) : 1f - suave((t - tSaida) / (float) TEM_SAIDA);
        if (nuvem > 0f && t < tFim) {
            paint.setShader(new LinearGradient(0, 0, 0, alturaNuvem,
                    new int[]{comAlpha(Color.rgb(2, 8, 24), (int) (230 * nuvem)), comAlpha(AZUL_ESCURO, (int) (150 * nuvem)),
                            comAlpha(AZUL_ESCURO, 0)},
                    new float[]{0f, 0.55f, 1f}, Shader.TileMode.CLAMP));
            canvas.drawRect(0, 0, w, alturaNuvem, paint);
            paint.setShader(null);
            // Clarões dentro da nuvem.
            if (random.nextFloat() < 0.35f * nuvem) {
                brilho(canvas, w * (0.1f + random.nextFloat() * 0.8f), alturaNuvem * (0.2f + random.nextFloat() * 0.4f),
                        (40f + random.nextFloat() * 60f) * dp, CIANO, 0.7f * nuvem);
            }
        }
        if (t < tFeixe) {
            float carga = suave(t / (float) tFeixe);
            if (agoraTrocar(t)) {
                raios.clear();
                forcaRaios.clear();
                // Relâmpagos correndo dentro da nuvem, cada vez mais.
                int qtd = 1 + (int) (carga * 3);
                for (int k = 0; k < qtd; k++) {
                    float x1 = w * random.nextFloat(), y1 = alturaNuvem * (0.1f + random.nextFloat() * 0.5f);
                    float x2 = x1 + (random.nextFloat() - 0.5f) * w * 0.5f, y2 = alturaNuvem * (0.1f + random.nextFloat() * 0.6f);
                    adicionarRaio(x1, y1, x2, y2, 0.5f, false);
                }
            }
            desenharRaios(canvas, 0.4f + 0.6f * carga, 2f * dp);
            // Brilho crescendo no ponto onde o raio vai cair.
            brilho(canvas, cx, cy, (14f + 26f * carga) * dp, CIANO, 0.6f * carga);
        }

        // Pontos atingidos: cada carta da fileira (sem cartas, o meio da fileira).
        int n = Math.max(1, nAlvos());
        float[] px = new float[n], py = new float[n];
        for (int i = 0; i < n; i++) {
            px[i] = nAlvos() > 0 ? ax(i) : cx;
            py[i] = nAlvos() > 0 ? ay(i) : cy;
        }

        // Queda: um raio desce do topo até cada ponto.
        if (t >= tFeixe && t < tAbre) {
            float q = suave((t - tFeixe) / (float) TEM_QUEDA);
            raios.clear();
            forcaRaios.clear();
            for (int i = 0; i < n; i++) {
                adicionarRaio(px[i] + (random.nextFloat() - 0.5f) * 30f * dp, 0f, px[i], py[i] * q, 1f, true);
            }
            desenharRaios(canvas, 1f, 5f * dp);
            for (int i = 0; i < n; i++) brilho(canvas, px[i], py[i] * q, 30f * dp, BRANCO_AZUL, 1f);
            ultimaTroca = -1L;
        }

        // Os raios tocam a fileira: dano, clarão e os raios seguem ligados ao céu tremulando.
        if (t >= tAbre && t < tFim) {
            float f = t < tSaida ? 1f : 1f - suave((t - tSaida) / (float) TEM_SAIDA);
            if (!impactou) {
                impacto();
                for (int i = 0; i < n; i++) faiscas(px[i], py[i], 26, 1.1f);
            }
            float estoura = suave(Math.min(1f, (t - tAbre) / 260f));
            if (estoura < 1f) {
                float a = 1f - estoura;
                float r = 32f * dp * (1f + 1.2f * estoura);
                for (int i = 0; i < n; i++) {
                    brilho(canvas, px[i], py[i], r * 2.4f, AZUL, 0.9f * a);
                    brilho(canvas, px[i], py[i], r * 1.3f, CIANO, a);
                }
            }
            if (agoraTrocar(t)) {
                raios.clear();
                forcaRaios.clear();
                for (int i = 0; i < n; i++) {
                    adicionarRaio(px[i] + (random.nextFloat() - 0.5f) * 30f * dp, 0f, px[i], py[i], 1f, true);
                }
            }
            desenharRaios(canvas, f, 4.5f * dp);
            for (int i = 0; i < n; i++) {
                desenharImpacto(canvas, px[i], py[i], nAlvos() > 0 ? aw(i) : 60f * dp,
                        (t - tAbre) / (float) (TEM_FEIXE + TEM_RAIO + TEM_SAIDA), f);
            }
            float clarao = 1f - Math.min(1f, (t - tAbre) / 200f);
            if (clarao > 0f) {
                paint.setShader(null);
                paint.setColor(comAlpha(BRANCO_AZUL, (int) (70 * clarao)));
                canvas.drawRect(0, 0, w, h, paint);
            }
        }
        return t >= tFim;
    }

    private float alturaFileira() {
        float hMax = 0f;
        for (int i = 0; i < nAlvos(); i++) hMax = Math.max(hMax, alvos[i * 4 + 3]);
        return hMax > 0f ? hMax / 2f : 60f * dp;
    }

    // ------------------------------------------------------------------ raios

    private boolean agoraTrocar(long t) {
        if (ultimaTroca < 0 || t - ultimaTroca >= TROCA_RAIO_MS || t < ultimaTroca) {
            ultimaTroca = t;
            return true;
        }
        return false;
    }

    /** Raio de (x1,y1) a (x2,y2) por deslocamento de ponto médio; com galhos se pedido. */
    private void adicionarRaio(float x1, float y1, float x2, float y2, float forca, boolean galhos) {
        float dist = (float) Math.hypot(x2 - x1, y2 - y1);
        int niveis = dist > 260f * dp ? 7 : (dist > 120f * dp ? 6 : 5);
        int n = 1 << niveis;
        float[] pts = new float[(n + 1) * 2];
        pts[0] = x1;
        pts[1] = y1;
        pts[n * 2] = x2;
        pts[n * 2 + 1] = y2;
        float desvio = dist * 0.3f;
        for (int passo = n; passo > 1; passo /= 2) {
            for (int i = 0; i < n; i += passo) {
                int m = i + passo / 2;
                float ax = pts[i * 2], ay = pts[i * 2 + 1], bx = pts[(i + passo) * 2], by = pts[(i + passo) * 2 + 1];
                float nx = -(by - ay), ny = bx - ax;
                float len = (float) Math.hypot(nx, ny);
                if (len > 0f) {
                    nx /= len;
                    ny /= len;
                }
                float d = (random.nextFloat() - 0.5f) * desvio;
                pts[m * 2] = (ax + bx) / 2f + nx * d;
                pts[m * 2 + 1] = (ay + by) / 2f + ny * d;
            }
            desvio *= 0.6f;
        }
        raios.add(pts);
        forcaRaios.add(forca);
        if (galhos && dist > 60f * dp) {
            int qtd = 1 + random.nextInt(3);
            for (int g = 0; g < qtd; g++) {
                int idx = 2 + random.nextInt(Math.max(1, n - 4));
                float px = pts[idx * 2], py = pts[idx * 2 + 1];
                float dirx = x2 - x1, diry = y2 - y1;
                float ang = (float) Math.atan2(diry, dirx) + (random.nextBoolean() ? 1 : -1) * (0.4f + random.nextFloat() * 0.6f);
                float comp = dist * (0.15f + random.nextFloat() * 0.2f);
                adicionarRaio(px, py, px + (float) Math.cos(ang) * comp, py + (float) Math.sin(ang) * comp,
                        forca * 0.5f, false);
            }
        }
    }

    /**
     * Raio com três camadas: halo largo e fraco, corpo ciano e núcleo quase branco. Desenhado em
     * trechos que afinam do começo para a ponta; o brilho tremula a cada troca.
     */
    private void desenharRaios(Canvas canvas, float alpha, float espessura) {
        if (alpha <= 0f) return;
        linha.setShader(null);
        linha.setStrokeCap(Paint.Cap.BUTT);
        linha.setStrokeJoin(Paint.Join.MITER);
        for (int r = 0; r < raios.size(); r++) {
            float[] pts = raios.get(r);
            float forca = forcaRaios.get(r);
            float tremula = 0.9f + 0.1f * random.nextFloat();
            float a = alpha * tremula;
            int segs = pts.length / 2 - 1;
            int trechos = 4;
            for (int tr = 0; tr < trechos; tr++) {
                int i0 = tr * segs / trechos, i1 = (tr + 1) * segs / trechos;
                if (i1 <= i0) continue;
                path.reset();
                path.moveTo(pts[i0 * 2], pts[i0 * 2 + 1]);
                for (int i = i0 + 1; i <= i1; i++) path.lineTo(pts[i * 2], pts[i * 2 + 1]);
                float afina = 1f - 0.55f * tr / (float) trechos;
                float e = espessura * (0.35f + 0.65f * forca) * afina;
                linha.setStrokeWidth(e * 5f);
                linha.setColor(comAlpha(AZUL, (int) (30 * a * forca)));
                canvas.drawPath(path, linha);
                linha.setStrokeWidth(e * 2.2f);
                linha.setColor(comAlpha(CIANO, (int) (110 * a * forca)));
                canvas.drawPath(path, linha);
                linha.setStrokeWidth(Math.max(0.8f, e * 0.55f));
                linha.setColor(comAlpha(BRANCO_AZUL, (int) (255 * a * Math.min(1f, forca + 0.35f))));
                canvas.drawPath(path, linha);
            }
        }
        linha.setStrokeCap(Paint.Cap.ROUND);
        linha.setStrokeJoin(Paint.Join.ROUND);
    }

    /**
     * Impacto: clarão forte que apaga rápido e arcos elétricos curtos correndo pela carta atingida
     * (refeitos a cada quadro), sumindo aos poucos.
     */
    private void desenharImpacto(Canvas canvas, float x, float y, float larg, float k, float alpha) {
        if (alpha <= 0f) return;
        k = Math.max(0f, Math.min(1f, k));
        float r = Math.max(30f * dp, larg * 0.6f);
        float clarao = (1f - k) * (1f - k);
        brilho(canvas, x, y, r * 1.6f, AZUL, alpha * 0.7f * clarao);
        brilho(canvas, x, y, r * 0.7f, BRANCO_AZUL, alpha * clarao);
        // Arcos rastejando pela carta.
        float forcaArcos = alpha * (1f - k * 0.8f);
        if (forcaArcos <= 0.05f) return;
        int qtd = 1 + (int) (2 * (1f - k));
        float alt = larg * 1.35f;
        List<float[]> antes = new ArrayList<>(raios);
        List<Float> forcasAntes = new ArrayList<>(forcaRaios);
        raios.clear();
        forcaRaios.clear();
        for (int q = 0; q < qtd; q++) {
            float x1 = x + (random.nextFloat() - 0.5f) * larg * 0.9f;
            float y1 = y + (random.nextFloat() - 0.5f) * alt * 0.9f;
            float ang = random.nextFloat() * 6.283f;
            float comp = larg * (0.2f + random.nextFloat() * 0.3f);
            adicionarRaio(x1, y1, x1 + (float) Math.cos(ang) * comp, y1 + (float) Math.sin(ang) * comp, 0.45f, false);
        }
        desenharRaios(canvas, forcaArcos, 1.6f * dp);
        raios.clear();
        forcaRaios.clear();
        raios.addAll(antes);
        forcaRaios.addAll(forcasAntes);
    }

    // ------------------------------------------------------------------ partículas

    private void faiscas(float x, float y, int qtd, float forca) {
        for (int i = 0; i < qtd; i++) {
            float a = random.nextFloat() * 6.283f;
            float v = (60f + random.nextFloat() * 220f) * dp * forca;
            Particula p = emitir(x, y, (float) Math.cos(a) * v, (float) Math.sin(a) * v - 60f * dp,
                    0.25f + random.nextFloat() * 0.35f, (0.7f + random.nextFloat() * 0.9f) * dp,
                    random.nextFloat() < 0.4f ? BRANCO_AZUL : CIANO);
            p.gravidade = 520f * dp;
        }
    }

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
        linha.setShader(null);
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
            // Faísca: ponto de luz com rastro curto que afina.
            linha.setStrokeWidth(p.tam);
            linha.setShader(new LinearGradient(px, py, p.x, p.y, comAlpha(p.cor, 0), comAlpha(BRANCO_AZUL, (int) (255 * a)),
                    Shader.TileMode.CLAMP));
            canvas.drawLine(px - (p.x - px) * 1.5f, py - (p.y - py) * 1.5f, p.x, p.y, linha);
            linha.setShader(null);
            brilho(canvas, p.x, p.y, p.tam * 3.2f, p.cor, 0.6f * a);
        }
    }

    // ------------------------------------------------------------------ utilidades

    private float ax(int i) {
        return alvos[i * 4];
    }

    private float ay(int i) {
        return alvos[i * 4 + 1];
    }

    private float aw(int i) {
        return alvos[i * 4 + 2];
    }

    private void brilho(Canvas canvas, float x, float y, float r, int cor, float intensidade) {
        if (r <= 0f || intensidade <= 0f) return;
        aditivo.setShader(new RadialGradient(x, y, r,
                new int[]{comAlpha(cor, (int) (170 * Math.min(1f, intensidade) * FATOR_BRILHO)), comAlpha(cor, 0)},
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
