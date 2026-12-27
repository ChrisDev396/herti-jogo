package com.games.herti.Ferramentas;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Matrix;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.PathMeasure;
import android.graphics.PorterDuff;
import android.graphics.PorterDuffXfermode;
import android.graphics.RectF;
import android.view.Choreographer;
import android.view.View;
import android.view.ViewGroup;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/**
 * Efeito da carta sendo arrastada da mão:
 * <ul>
 *   <li>a carta sobe para um pouco acima do dedo (como a ponta da seta de mira), aos poucos,
 *   para não "pular" no começo do arrasto;</li>
 *   <li>inclina para o lado do movimento (o topo vai na frente, a base fica para trás) e volta
 *   a ficar reta quando o dedo para;</li>
 *   <li>uma chama azul contorna a carta, desenhada em Canvas numa camada logo atrás dela. As
 *   labaredas são curtas, ficam coladas na borda e correm em volta da carta em loop, no espaço
 *   dela (giram junto com ela); as pontas se dobram para trás quando a carta se move.</li>
 * </ul>
 * Use {@link #mover} a cada ACTION_MOVE e {@link #parar} ao soltar (antes de animar a carta de
 * volta ou para o campo): a partir daí a rotação é liberada e a chama some sozinha.
 * Nas cartas com seta de mira a carta fica parada: basta criar o efeito, sem chamar {@link #mover}.
 */
public class ArrasteCartaFx implements Choreographer.FrameCallback {

    /** Quanto a base da carta fica acima do dedo. */
    private static final float FOLGA_DEDO_DP = 14f;
    /** Distância do arrasto em que a carta termina de subir para cima do dedo. */
    private static final float RAMPA_SUBIDA_DP = 70f;
    /** Graus de inclinação por dp/s de velocidade horizontal, e o máximo. */
    private static final float GRAUS_POR_DP_S = 0.022f;
    private static final float ROTACAO_MAX = 13f;

    private final ViewGroup pai;
    private final View carta;
    private final float dp;
    private final float downRawX, downRawY;
    private final float offX0, offY0;
    private final ChamaView chama;

    private float subida;           // 0 = posição do toque, 1 = acima do dedo (só aumenta)
    private boolean ativo = true;
    private long ultimoFrame = -1L;
    private float ultimoX = Float.NaN, ultimoY = Float.NaN;
    private float velX, velY;       // px/s, suavizada
    private float rotacao;

    public ArrasteCartaFx(ViewGroup pai, View carta, float downRawX, float downRawY) {
        this.pai = pai;
        this.carta = carta;
        this.dp = carta.getResources().getDisplayMetrics().density;
        this.downRawX = downRawX;
        this.downRawY = downRawY;
        int[] loc = new int[2];
        pai.getLocationOnScreen(loc);
        this.offX0 = downRawX - loc[0] - carta.getX();
        this.offY0 = downRawY - loc[1] - carta.getY();
        this.rotacao = carta.getRotation();

        chama = new ChamaView(pai.getContext());
        chama.setLayoutParams(new ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        chama.setTranslationZ(Math.max(0f, carta.getTranslationZ() - dp));
        pai.addView(chama);
        Choreographer.getInstance().postFrameCallback(this);
    }

    /** Move a carta para o dedo (coordenadas de tela), subindo para cima dele aos poucos. */
    public void mover(float rawX, float rawY) {
        if (!ativo) return;
        int[] loc = new int[2];
        pai.getLocationOnScreen(loc);
        float px = rawX - loc[0];
        float py = rawY - loc[1];
        float dist = (float) Math.hypot(rawX - downRawX, rawY - downRawY);
        subida = Math.max(subida, suave(dist / (RAMPA_SUBIDA_DP * dp)));
        // Alvo: dedo no meio, logo abaixo da base da carta (o pivô da carta da mão fica na base).
        float offX1 = carta.getWidth() / 2f;
        float offY1 = carta.getHeight() + FOLGA_DEDO_DP * dp;
        float offX = offX0 + (offX1 - offX0) * subida;
        float offY = offY0 + (offY1 - offY0) * subida;
        carta.setX(px - offX);
        carta.setY(py - offY);
    }

    /** Solta a carta: para de mexer na rotação e apaga a chama. */
    public void parar() {
        if (!ativo) return;
        ativo = false;
        Choreographer.getInstance().removeFrameCallback(this);
        chama.apagar();
    }

    @Override
    public void doFrame(long frameTimeNanos) {
        if (!ativo) return;
        if (!carta.isAttachedToWindow() || carta.getVisibility() != View.VISIBLE) {
            parar();
            return;
        }
        long agora = frameTimeNanos / 1_000_000L;
        float x = carta.getX(), y = carta.getY();
        if (ultimoFrame > 0) {
            float dt = Math.max(0.001f, Math.min(0.05f, (agora - ultimoFrame) / 1000f));
            float vx = (x - ultimoX) / dt;
            float vy = (y - ultimoY) / dt;
            float k = 1f - (float) Math.exp(-dt * 14f);
            velX += (vx - velX) * k;
            velY += (vy - velY) * k;
            // O topo vai na frente do movimento; parado, a carta volta a ficar reta.
            float alvo = velX / dp * GRAUS_POR_DP_S;
            alvo = Math.max(-ROTACAO_MAX, Math.min(ROTACAO_MAX, alvo));
            float kr = 1f - (float) Math.exp(-dt * 12f);
            rotacao += (alvo - rotacao) * kr;
            if (Math.abs(rotacao) < 0.05f && Math.abs(alvo) < 0.05f) rotacao = 0f;
            carta.setRotation(rotacao);
        }
        ultimoFrame = agora;
        ultimoX = x;
        ultimoY = y;
        chama.setVelocidade(velX, velY);
        Choreographer.getInstance().postFrameCallback(this);
    }

    private static float suave(float t) {
        t = Math.max(0f, Math.min(1f, t));
        return t * t * (3f - 2f * t);
    }

    // ------------------------------------------------------------------ chama

    /** Camada logo atrás da carta: brilho azul na borda e labaredas saindo do contorno. */
    private final class ChamaView extends View {

        private static final long ENTRADA_MS = 160L, SAIDA_MS = 220L;
        private static final float EMISSAO_POR_S = 230f;

        private final Paint aditivo = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint borda = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Random random = new Random();
        private final List<Labareda> labaredas = new ArrayList<>();
        private final Matrix matriz = new Matrix();
        private final Matrix inversa = new Matrix();
        private final float[] vetor = new float[2];
        private final RectF rect = new RectF();
        private final float[] ponto = new float[2];
        private final float[] normal = new float[2];

        private long inicio = -1L, inicioSaida = -1L, ultimo = -1L;
        private float acumulado;
        private float vCartaX, vCartaY;
        private boolean removendo;

        ChamaView(Context context) {
            super(context);
            PorterDuffXfermode add = new PorterDuffXfermode(PorterDuff.Mode.ADD);
            aditivo.setXfermode(add);
            borda.setXfermode(add);
            borda.setStyle(Paint.Style.STROKE);
            setWillNotDraw(false);
            setClickable(false);
            setFocusable(false);
            setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_NO);
        }

        void setVelocidade(float vx, float vy) {
            vCartaX = vx;
            vCartaY = vy;
        }

        void apagar() {
            if (inicioSaida < 0) inicioSaida = RelogioAnim.agora();
            postInvalidateOnAnimation();
        }

        @Override
        protected void onDraw(Canvas canvas) {
            super.onDraw(canvas);
            long agora = RelogioAnim.agora();
            if (inicio < 0) {
                inicio = agora;
                ultimo = agora;
            }
            float dt = Math.min(0.05f, (agora - ultimo) / 1000f);
            ultimo = agora;

            float intensidade = Math.min(1f, (agora - inicio) / (float) ENTRADA_MS);
            if (inicioSaida >= 0) {
                intensidade *= 1f - Math.min(1f, (agora - inicioSaida) / (float) SAIDA_MS);
            }
            boolean cartaVisivel = carta.isAttachedToWindow() && carta.getVisibility() == View.VISIBLE
                    && carta.getWidth() > 0;

            if (cartaVisivel) atualizarMatriz();
            if (cartaVisivel && intensidade > 0f) {
                desenharBrilho(canvas, agora, intensidade);
                if (inicioSaida < 0) emitir(dt, intensidade);
            }
            atualizarLabaredas(canvas, dt);

            if (inicioSaida >= 0 && intensidade <= 0f && labaredas.isEmpty()) {
                remover();
                return;
            }
            postInvalidateOnAnimation();
        }

        private void remover() {
            if (removendo) return;
            removendo = true;
            post(() -> {
                ViewGroup p = getParent() instanceof ViewGroup ? (ViewGroup) getParent() : null;
                if (p != null) p.removeView(this);
            });
        }

        /** Matriz da carta no espaço do pai (posição, escala e rotação em torno do pivô). */
        private void atualizarMatriz() {
            matriz.set(carta.getMatrix());
            matriz.postTranslate(carta.getLeft(), carta.getTop());
        }

        private void desenharBrilho(Canvas canvas, long agora, float intensidade) {
            float w = carta.getWidth(), h = carta.getHeight();
            float raio = 6f * dp;
            float tremor = 0.82f + 0.18f * (float) Math.sin(agora / 52.0)
                    * (float) Math.sin(agora / 84.0 + 1.3);
            canvas.save();
            canvas.concat(matriz);
            rect.set(0, 0, w, h);
            // Camadas de traço largo e fraco até fino e forte: um brilho "borrado" sem BlurMaskFilter.
            int[] larguras = {30, 21, 13, 7, 3};
            int[] alfas = {20, 30, 48, 80, 150};
            int[] cores = {Color.rgb(20, 60, 255), Color.rgb(30, 95, 255), Color.rgb(50, 140, 255),
                    Color.rgb(90, 190, 255), Color.rgb(170, 230, 255)};
            for (int i = 0; i < larguras.length; i++) {
                borda.setStrokeWidth(larguras[i] * dp);
                borda.setColor(comAlpha(cores[i], (int) (alfas[i] * intensidade * tremor)));
                canvas.drawRoundRect(rect, raio, raio, borda);
            }
            canvas.restore();
        }

        /** Velocidade com que o fogo corre em volta da carta (sentido horário), em dp/s. */
        private static final float GIRO_DP_S = 105f;

        private final Path contorno = new Path();
        private final PathMeasure medida = new PathMeasure();
        private final float[] tangente = new float[2];
        private float contornoW = -1f, contornoH = -1f, perimetro;

        /** Contorno arredondado da carta (espaço da carta); refeito só quando o tamanho muda. */
        private void atualizarContorno() {
            float w = carta.getWidth(), h = carta.getHeight();
            if (w <= 0f || h <= 0f || (w == contornoW && h == contornoH)) return;
            contornoW = w;
            contornoH = h;
            contorno.reset();
            rect.set(0, 0, w, h);
            contorno.addRoundRect(rect, 6f * dp, 6f * dp, Path.Direction.CW);
            medida.setPath(contorno, true);
            perimetro = medida.getLength();
        }

        /**
         * Labaredas nascem em pontos aleatórios do contorno e correm em volta da carta, coladas
         * na borda (um loop contínuo). Tudo em coordenadas da carta: o fogo gira junto com ela.
         */
        private void emitir(float dt, float intensidade) {
            atualizarContorno();
            if (perimetro <= 0f) return;
            float velocidade = (float) Math.hypot(vCartaX, vCartaY) / dp;
            acumulado += dt * EMISSAO_POR_S * intensidade * (1f + Math.min(0.6f, velocidade / 1500f));
            while (acumulado >= 1f) {
                acumulado -= 1f;
                Labareda l = new Labareda();
                l.s = random.nextFloat() * perimetro;
                l.giro = (0.8f + random.nextFloat() * 0.5f) * GIRO_DP_S * dp;
                l.afastamento = (1f + random.nextFloat() * 3f) * dp;
                l.vidaMax = 0.48f + random.nextFloat() * 0.4f;
                l.vida = l.vidaMax;
                l.tam = (2.6f + random.nextFloat() * 2.2f) * dp;
                labaredas.add(l);
            }
        }

        private void atualizarLabaredas(Canvas canvas, float dt) {
            atualizarContorno();
            if (perimetro <= 0f) {
                labaredas.clear();
                return;
            }
            // Velocidade da carta no espaço dela: as pontas se dobram um pouco para trás.
            vetor[0] = vCartaX;
            vetor[1] = vCartaY;
            if (matriz.invert(inversa)) inversa.mapVectors(vetor);
            float dobraX = -vetor[0] / dp * 0.0012f;
            float dobraY = -vetor[1] / dp * 0.0012f;
            float dobra = (float) Math.hypot(dobraX, dobraY);
            if (dobra > 0.8f) {
                dobraX *= 0.8f / dobra;
                dobraY *= 0.8f / dobra;
            }

            for (int i = labaredas.size() - 1; i >= 0; i--) {
                Labareda l = labaredas.get(i);
                l.vida -= dt;
                if (l.vida <= 0f) {
                    labaredas.remove(i);
                    continue;
                }
                // Corre ao longo da borda, dando a volta na carta.
                l.s = (l.s + l.giro * dt) % perimetro;
                medida.getPosTan(l.s, ponto, tangente);
                float nx = tangente[1], ny = -tangente[0];   // normal para fora (contorno horário)

                float f = l.vida / l.vidaMax;          // 1 = nasceu agora, 0 = some
                float idade = 1f - f;
                float fora = l.afastamento * idade;
                float bx = ponto[0] + nx * fora;
                float by = ponto[1] + ny * fora;
                // Ponta curta: para fora, varrida para trás do giro e do movimento da carta.
                float dx = nx - tangente[0] * 0.55f + dobraX;
                float dy = ny - tangente[1] * 0.55f + dobraY;

                float largura = l.tam * (1f - 0.45f * idade);
                float comprimento = l.tam * (1.3f + 1.1f * idade);
                int cor = f > 0.65f ? misturar(Color.rgb(150, 225, 255), Color.rgb(60, 150, 255), (1f - f) / 0.35f)
                        : f > 0.3f ? misturar(Color.rgb(60, 150, 255), Color.rgb(35, 80, 245), (0.65f - f) / 0.35f)
                        : misturar(Color.rgb(35, 80, 245), Color.rgb(30, 30, 170), (0.3f - f) / 0.3f);
                float a = Math.min(1f, f * 2.2f) * Math.min(1f, idade * 6f + 0.3f);
                // Do espaço da carta para a tela: posição e direção giram com ela.
                ponto[0] = bx;
                ponto[1] = by;
                normal[0] = dx;
                normal[1] = dy;
                matriz.mapPoints(ponto);
                matriz.mapVectors(normal);
                float ang = (float) Math.toDegrees(Math.atan2(normal[1], normal[0])) + 90f;
                canvas.save();
                canvas.translate(ponto[0], ponto[1]);
                canvas.rotate(ang);
                // Três ovais concêntricas (borda suave, sem shader por partícula): halo, corpo
                // e miolo mais claro. A base (embaixo) é mais larga que a ponta.
                aditivo.setColor(comAlpha(cor, (int) (20 * a)));
                rect.set(-largura * 1.9f, -comprimento * 1.55f, largura * 1.9f, largura * 1.6f);
                canvas.drawOval(rect, aditivo);
                aditivo.setColor(comAlpha(cor, (int) (40 * a)));
                rect.set(-largura * 1.35f, -comprimento * 1.2f, largura * 1.35f, largura * 1.15f);
                canvas.drawOval(rect, aditivo);
                aditivo.setColor(comAlpha(misturar(cor, Color.rgb(200, 240, 255), 0.35f * f), (int) (70 * a)));
                rect.set(-largura * 0.8f, -comprimento * 0.85f, largura * 0.8f, largura * 0.7f);
                canvas.drawOval(rect, aditivo);
                canvas.restore();
            }
        }
    }

    private static final class Labareda {
        /** Distância ao longo do contorno (espaço da carta) e quanto ela corre por segundo. */
        float s, giro, afastamento, vida, vidaMax, tam;
    }

    private static int misturar(int a, int b, float t) {
        t = Math.max(0f, Math.min(1f, t));
        return Color.rgb(
                (int) (Color.red(a) + (Color.red(b) - Color.red(a)) * t),
                (int) (Color.green(a) + (Color.green(b) - Color.green(a)) * t),
                (int) (Color.blue(a) + (Color.blue(b) - Color.blue(a)) * t));
    }

    private static int comAlpha(int cor, int alpha) {
        return Color.argb(Math.max(0, Math.min(255, alpha)), Color.red(cor), Color.green(cor), Color.blue(cor));
    }
}
