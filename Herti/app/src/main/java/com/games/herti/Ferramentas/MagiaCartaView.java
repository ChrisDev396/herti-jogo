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
import android.graphics.Shader;
import android.os.SystemClock;
import android.view.View;

import com.games.herti.R;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/**
 * Animações das magias da coleção, todas em Canvas:
 * <ul>
 *   <li>{@link #ESPIRITO} (magia1, Espírito do Bosque): um espírito roxo de olhos ciano sai da vida do
 *   herói, atinge o minion numa explosão de folhas e devolve uma luz que cura o herói.</li>
 *   <li>{@link #SOMBRA} (magia2, Sombra da Mata): a tela escurece, uma silhueta de olhos verdes surge
 *   atrás do alvo e arranha; vira fumaça e reaparece no segundo alvo.</li>
 *   <li>{@link #VORTICE} (carta_magia3, Vórtice): um redemoinho ciano se abre sobre o alvo, suga
 *   partículas e implode no símbolo da carta. Só o alvo acende.</li>
 * </ul>
 */
public class MagiaCartaView extends View {

    public static final int ESPIRITO = 1;
    public static final int SOMBRA = 2;
    public static final int VORTICE = 3;

    /** Pontos da animação: o chamador aplica dano/cura em cada um. */
    public interface Eventos {
        /** Golpe número {@code indice} (0 = alvo principal; no Vórtice, 1 = área). */
        void aoGolpe(int indice);

        /** Só no Espírito: a luz de volta chegou ao herói. */
        default void aoRetorno() {
        }

        void aoFim();
    }

    // Espírito
    private static final long ESP_FORMA = 260L, ESP_VOO = 520L, ESP_VOLTA = 520L, ESP_SAIDA = 260L;
    // Sombra
    private static final long SOM_SURGE = 380L, SOM_GOLPE = 190L, SOM_TROCA = 330L, SOM_SAIDA = 360L;
    // Vórtice
    private static final long VOR_ABRE = 520L, VOR_GIRA = 420L, VOR_IMPLODE = 240L, VOR_SAIDA = 520L;

    /** Tempo máximo de qualquer magia; passou disso, os efeitos são aplicados e a view sai. */
    private static final long LIMITE_MS = 4500L;

    private final float dp;
    private final int modo;
    /** Vórtice: brilho e partículas mais contidos, no ritmo das animações tradicionais do jogo. */
    private final float fatorBrilho;
    private final Eventos eventos;
    private final Random random = new Random();
    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint paintAditivo = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint paintLinha = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Path path = new Path();

    private final float ox, oy;          // origem (vida do herói)
    private final float[] alvos;         // x, y, largura, altura de cada alvo (0 = principal)
    private long inicioMs = -1L, ultimoMs = -1L;
    private final boolean[] disparou = new boolean[8];
    private final List<Particula> particulas = new ArrayList<>();
    private boolean removendo;

    private static final class Particula {
        float x, y, vx, vy, vida, vidaMax, tam, giro, ang, gravidade;
        int cor;
        boolean folha;
    }

    /**
     * @param alvos x, y, largura e altura de cada alvo (em coordenadas da tela da partida). No Espírito e
     *              no Vórtice o primeiro é o principal (no Vórtice os demais sofrem o dano de área); na
     *              Sombra são os dois golpes.
     */
    public MagiaCartaView(Context context, int modo, float ox, float oy, float[] alvos, Eventos eventos) {
        super(context);
        this.dp = context.getResources().getDisplayMetrics().density;
        this.modo = modo;
        this.fatorBrilho = 1f;
        this.ox = ox;
        this.oy = oy;
        this.alvos = alvos;
        this.eventos = eventos;
        setClickable(false);
        setFocusable(false);
        setWillNotDraw(false);
        paintAditivo.setXfermode(new PorterDuffXfermode(PorterDuff.Mode.ADD));
        paintLinha.setStyle(Paint.Style.STROKE);
        paintLinha.setStrokeCap(Paint.Cap.ROUND);
        paintLinha.setStrokeJoin(Paint.Join.ROUND);
    }

    private int nAlvos() {
        return alvos.length / 4;
    }

    private float ax(int i) {
        return alvos[i * 4];
    }

    private float ay(int i) {
        return alvos[i * 4 + 1];
    }

    private float aw(int i) {
        return alvos[i * 4 + 2];
    }

    private float ah(int i) {
        return alvos[i * 4 + 3];
    }

    /** Dispara o evento {@code id} uma vez só. */
    private boolean primeiraVez(int id) {
        if (disparou[id]) return false;
        disparou[id] = true;
        return true;
    }

    @Override
    protected void onDraw(Canvas canvas) {
        long agora = RelogioAnim.agora();
        if (inicioMs < 0) {
            inicioMs = agora;
            ultimoMs = agora;
        }
        long t = agora - inicioMs;
        float dt = Math.min(0.05f, (agora - ultimoMs) / 1000f);
        ultimoMs = agora;

        boolean terminou;
        if (t > LIMITE_MS) {
            // Segurança: nunca segura a carta (e o botão de passar turno) por mais que isso.
            forcarFim();
            return;
        }
        switch (modo) {
            case ESPIRITO:
                terminou = desenharEspirito(canvas, t);
                break;
            case SOMBRA:
                terminou = desenharSombra(canvas, t);
                break;
            default:
                terminou = desenharVortice(canvas, t);
                break;
        }
        atualizarParticulas(canvas, dt);

        if (terminou && particulas.isEmpty()) {
            if (primeiraVez(7) && eventos != null) eventos.aoFim();
            removerDepoisDoDesenho();
            return;
        }
        postInvalidateOnAnimation();
    }

    // ===================================================================== Espírito do Bosque

    private boolean desenharEspirito(Canvas canvas, long t) {
        float tx = ax(0), ty = ay(0);
        // Curva de ida: sobe e abre para a esquerda antes de descer no alvo.
        float cx = (ox + tx) / 2f - 90f * dp, cy = Math.min(oy, ty) - 60f * dp;
        long fimVoo = ESP_FORMA + ESP_VOO;
        long fimVolta = fimVoo + ESP_VOLTA;
        float tempo = t / 1000f;

        if (t < ESP_FORMA) {
            float f = t / (float) ESP_FORMA;
            // Folhas giram em volta da vida enquanto o espírito se forma.
            if (random.nextFloat() < 0.7f) {
                float ang = random.nextFloat() * 6.28f;
                float r = 34f * dp;
                emitirFolha(ox + (float) Math.cos(ang) * r, oy + (float) Math.sin(ang) * r,
                        -(float) Math.sin(ang) * 60f * dp, (float) Math.cos(ang) * 60f * dp, 0.45f);
            }
            desenharEspiritoCorpo(canvas, ox, oy - 8f * dp * f, 30f * dp * easeOut(f), tempo, 0f, f);
        } else if (t < fimVoo) {
            float f = (t - ESP_FORMA) / (float) ESP_VOO;
            float e = easeInOut(f);
            float[] p = bezier(ox, oy - 8f * dp, cx, cy, tx, ty, e);
            float[] p2 = bezier(ox, oy - 8f * dp, cx, cy, tx, ty, Math.min(1f, e + 0.04f));
            float ang = (float) Math.atan2(p2[1] - p[1], p2[0] - p[0]);
            // Rastro de fitas violeta e folhas.
            for (int k = 0; k < 2; k++) {
                emitir(p[0], p[1], (random.nextFloat() - 0.5f) * 40f * dp, (random.nextFloat() - 0.5f) * 40f * dp,
                        0.4f, (2f + random.nextFloat() * 2.5f) * dp,
                        random.nextBoolean() ? Color.rgb(190, 110, 255) : Color.rgb(120, 230, 255), 0f);
            }
            if (random.nextFloat() < 0.5f) {
                emitirFolha(p[0], p[1], (random.nextFloat() - 0.5f) * 50f * dp, (random.nextFloat() - 0.3f) * 50f * dp, 0.6f);
            }
            desenharEspiritoCorpo(canvas, p[0], p[1], 30f * dp, tempo, (float) Math.toDegrees(ang) * 0.15f, 1f);
        } else {
            if (primeiraVez(0)) {
                explosaoFolhas(tx, ty);
                if (eventos != null) eventos.aoGolpe(0);
            }
            // Anel de impacto.
            float fi = Math.min(1f, (t - fimVoo) / 380f);
            if (fi < 1f) {
                anel(canvas, tx, ty, (24f + 70f * easeOut(fi)) * dp, 5f * dp * (1f - fi),
                        Color.argb((int) (220 * (1f - fi)), 200, 130, 255));
            }
            if (t < fimVolta) {
                // A essência volta para o herói.
                float f = (t - fimVoo) / (float) ESP_VOLTA;
                float e = easeInOut(f);
                float[] p = bezier(tx, ty, (ox + tx) / 2f + 70f * dp, Math.min(oy, ty) - 30f * dp, ox, oy, e);
                for (int k = 0; k < 2; k++) {
                    emitir(p[0], p[1], (random.nextFloat() - 0.5f) * 36f * dp, (random.nextFloat() - 0.5f) * 36f * dp,
                            0.45f, (2.2f + random.nextFloat() * 1.8f) * dp,
                            k == 0 ? Color.rgb(150, 255, 190) : Color.rgb(210, 160, 255), 0f);
                }
                if (random.nextFloat() < 0.35f) {
                    emitirFolha(p[0], p[1], (random.nextFloat() - 0.5f) * 40f * dp, (random.nextFloat() - 0.5f) * 40f * dp, 0.5f);
                }
                brilho(canvas, p[0], p[1], 30f * dp, Color.rgb(120, 255, 170), 1f);
                brilho(canvas, p[0], p[1], 14f * dp, Color.rgb(200, 255, 220), 1f);
                paint.setShader(null);
                paint.setColor(Color.argb(240, 235, 255, 240));
                canvas.drawCircle(p[0], p[1], 4.5f * dp, paint);
            } else {
                if (primeiraVez(1)) {
                    for (int k = 0; k < 16; k++) {
                        float a = random.nextFloat() * 6.28f, v = (50f + random.nextFloat() * 90f) * dp;
                        emitir(ox, oy, (float) Math.cos(a) * v, (float) Math.sin(a) * v - 40f * dp, 0.5f,
                                (1.8f + random.nextFloat() * 2f) * dp,
                                random.nextBoolean() ? Color.rgb(150, 255, 190) : Color.rgb(210, 160, 255), -40f);
                    }
                    if (eventos != null) eventos.aoRetorno();
                }
                float fs = Math.min(1f, (t - fimVolta) / (float) ESP_SAIDA);
                anel(canvas, ox, oy, (30f + 30f * fs) * dp, 3f * dp * (1f - fs), Color.argb((int) (200 * (1f - fs)), 150, 255, 190));
                return fs >= 1f;
            }
        }
        return false;
    }

    /** Espírito: tronco/máscara de madeira roxa translúcida com olhos ciano, envolto em luz e folhas. */
    private void desenharEspiritoCorpo(Canvas canvas, float x, float y, float r, float tempo, float incl, float alpha) {
        if (r <= 0.5f) return;
        float al = Math.min(1f, alpha);
        brilho(canvas, x, y, r * 2.6f, Color.rgb(150, 70, 230), al * 0.9f);
        canvas.save();
        canvas.translate(x, y);
        canvas.rotate(incl);
        float bob = (float) Math.sin(tempo * 9f) * r * 0.05f;
        canvas.translate(0, bob);
        // Coroa de folhas atrás.
        for (int k = 0; k < 7; k++) {
            float a = (float) Math.toRadians(-90 + (k - 3) * 30) + (float) Math.sin(tempo * 4f + k) * 0.08f;
            float lx = (float) Math.cos(a) * r * 0.95f, ly = (float) Math.sin(a) * r * 0.95f + r * 0.15f;
            desenharFolha(canvas, lx * 1.12f, ly * 1.12f, r * 0.75f, (float) Math.toDegrees(a) + 90f,
                    Color.argb((int) (215 * al), 175, 95, 245));
        }
        // Rosto: tronco de madeira roxo translúcido, topo arredondado e base que se abre em raízes.
        float w = r * 0.8f, h = r * 1.15f;
        path.reset();
        path.moveTo(-w, h * 0.55f);
        path.cubicTo(-w * 1.05f, 0, -w * 1.02f, -h * 0.75f, -w * 0.55f, -h * 0.98f);
        path.quadTo(0, -h * 1.12f, w * 0.55f, -h * 0.98f);
        path.cubicTo(w * 1.02f, -h * 0.75f, w * 1.05f, 0, w, h * 0.55f);
        path.quadTo(w * 0.5f, h * 0.85f, 0, h * 0.7f);
        path.quadTo(-w * 0.5f, h * 0.85f, -w, h * 0.55f);
        path.close();
        paint.setColor(Color.BLACK);
        paint.setShader(new LinearGradient(0, -h, 0, h,
                Color.argb((int) (235 * al), 205, 150, 255), Color.argb((int) (220 * al), 105, 38, 185), Shader.TileMode.CLAMP));
        canvas.drawPath(path, paint);
        paint.setShader(null);
        // Veios da madeira.
        paintLinha.setStrokeWidth(Math.max(1f, r * 0.05f));
        paintLinha.setColor(Color.argb((int) (120 * al), 70, 20, 120));
        Path veios = new Path();
        for (int k = -1; k <= 1; k++) {
            veios.reset();
            veios.moveTo(k * w * 0.45f, -h * 0.85f);
            veios.quadTo(k * w * 0.45f + w * 0.12f, 0, k * w * 0.4f, h * 0.6f);
            canvas.drawPath(veios, paintLinha);
        }
        paintLinha.setStrokeWidth(Math.max(1f, r * 0.06f));
        paintLinha.setColor(Color.argb((int) (200 * al), 230, 200, 255));
        canvas.drawPath(path, paintLinha);
        // Olhos ciano brilhantes.
        for (int lado = -1; lado <= 1; lado += 2) {
            float ex = lado * w * 0.42f, ey = -h * 0.2f;
            brilho(canvas, ex, ey, r * 0.55f, Color.rgb(60, 220, 255), al);
            paint.setColor(Color.argb((int) (255 * al), 40, 30, 60));
            canvas.drawCircle(ex, ey, r * 0.24f, paint);
            paint.setColor(Color.argb((int) (255 * al), 120, 240, 255));
            canvas.drawCircle(ex, ey, r * 0.17f, paint);
            paint.setColor(Color.argb((int) (255 * al), 235, 255, 255));
            canvas.drawCircle(ex - r * 0.04f, ey - r * 0.05f, r * 0.07f, paint);
        }
        // Folhas na base, como uma gola.
        for (int k = 0; k < 6; k++) {
            float a = (float) Math.toRadians(20 + k * 28);
            float lx = (float) Math.cos(a) * w * 1.05f - w * 0.05f, ly = h * 0.65f + (float) Math.sin(a) * r * 0.1f;
            desenharFolha(canvas, lx - w * 0.55f + k * w * 0.05f, ly, r * 0.6f, 160f - k * 28f,
                    Color.argb((int) (230 * al), 190, 120, 255));
        }
        canvas.restore();
    }

    private void desenharFolha(Canvas canvas, float x, float y, float tam, float angGraus, int cor) {
        canvas.save();
        canvas.translate(x, y);
        canvas.rotate(angGraus);
        path.reset();
        path.moveTo(0, -tam * 0.5f);
        path.quadTo(tam * 0.32f, 0, 0, tam * 0.5f);
        path.quadTo(-tam * 0.32f, 0, 0, -tam * 0.5f);
        paint.setShader(null);
        paint.setColor(cor);
        canvas.drawPath(path, paint);
        paintLinha.setStrokeWidth(Math.max(1f, tam * 0.05f));
        paintLinha.setColor(Color.argb(Color.alpha(cor) / 2, 245, 225, 255));
        canvas.drawLine(0, -tam * 0.42f, 0, tam * 0.42f, paintLinha);
        canvas.restore();
    }

    private void explosaoFolhas(float x, float y) {
        for (int k = 0; k < 18; k++) {
            float a = random.nextFloat() * 6.28f, v = (80f + random.nextFloat() * 170f) * dp;
            emitirFolha(x, y, (float) Math.cos(a) * v, (float) Math.sin(a) * v - 30f * dp, 0.7f + random.nextFloat() * 0.4f);
        }
        for (int k = 0; k < 20; k++) {
            float a = random.nextFloat() * 6.28f, v = (60f + random.nextFloat() * 200f) * dp;
            emitir(x, y, (float) Math.cos(a) * v, (float) Math.sin(a) * v, 0.45f,
                    (2f + random.nextFloat() * 2.5f) * dp,
                    random.nextBoolean() ? Color.rgb(200, 120, 255) : Color.rgb(110, 235, 255), 60f);
        }
    }

    // ===================================================================== Sombra da Mata

    private boolean desenharSombra(Canvas canvas, long t) {
        boolean doisAlvos = nAlvos() > 1;
        long ciclo = SOM_SURGE + SOM_GOLPE;
        long fimPrimeiro = ciclo;
        long inicioSegundo = fimPrimeiro + SOM_TROCA;
        long fimSegundo = inicioSegundo + ciclo;
        long fimTotal = fimSegundo + SOM_SAIDA;
        float tempo = t / 1000f;

        // Escurece a tela (vinheta) enquanto a sombra age.
        float escuro = Math.min(1f, t / 260f) * (t > fimSegundo ? 1f - Math.min(1f, (t - fimSegundo) / (float) SOM_SAIDA) : 1f);
        if (escuro > 0f) {
            int w = getWidth(), h = getHeight();
            paint.setShader(new RadialGradient(w / 2f, h * 0.45f, Math.max(w, h) * 0.75f,
                    new int[]{Color.argb((int) (60 * escuro), 0, 8, 0), Color.argb((int) (150 * escuro), 0, 6, 0)},
                    null, Shader.TileMode.CLAMP));
            paint.setColor(Color.BLACK);
            canvas.drawRect(0, 0, w, h, paint);
            paint.setShader(null);
        }

        // Primeiro alvo.
        if (t < inicioSegundo) {
            int i = 0;
            float surge = Math.min(1f, t / (float) SOM_SURGE);
            float some = t > fimPrimeiro ? Math.min(1f, (t - fimPrimeiro) / (float) SOM_TROCA) : 0f;
            float golpe = t > SOM_SURGE ? Math.min(1f, (t - SOM_SURGE) / (float) SOM_GOLPE) : 0f;
            desenharSombraFigura(canvas, ax(i), ay(i), aw(i), ah(i), easeOut(surge) * (1f - some), golpe, tempo);
            if (golpe > 0f) garras(canvas, ax(i), ay(i), aw(i), golpe, 1f - some);
            if (golpe >= 0.55f && primeiraVez(0)) {
                fumacaImpacto(ax(i), ay(i));
                if (eventos != null) eventos.aoGolpe(0);
            }
            // Fumaça viajando para o segundo alvo.
            if (some > 0f && random.nextFloat() < 0.9f) {
                int j = doisAlvos ? 1 : 0;
                float px = ax(i) + (ax(j) - ax(i)) * easeInOut(some), py = ay(i) + (ay(j) - ay(i)) * easeInOut(some)
                        - (float) Math.sin(some * Math.PI) * 50f * dp;
                for (int k = 0; k < 3; k++) {
                    emitir(px + (random.nextFloat() - 0.5f) * 20f * dp, py + (random.nextFloat() - 0.5f) * 20f * dp,
                            (random.nextFloat() - 0.5f) * 30f * dp, -20f * dp, 0.55f, (6f + random.nextFloat() * 8f) * dp,
                            Color.rgb(10, 22, 8), 0f);
                }
                emitir(px, py, 0, 0, 0.3f, 3f * dp, Color.rgb(90, 255, 110), 0f);
            }
            return false;
        }
        // Segundo alvo (o mesmo, se só houver um).
        int i = doisAlvos ? 1 : 0;
        long ts = t - inicioSegundo;
        float surge = Math.min(1f, ts / (float) SOM_SURGE);
        float golpe = ts > SOM_SURGE ? Math.min(1f, (ts - SOM_SURGE) / (float) SOM_GOLPE) : 0f;
        float saida = t > fimSegundo ? Math.min(1f, (t - fimSegundo) / (float) SOM_SAIDA) : 0f;
        desenharSombraFigura(canvas, ax(i), ay(i), aw(i), ah(i), easeOut(surge) * (1f - saida), golpe, tempo);
        if (golpe > 0f) garras(canvas, ax(i), ay(i), aw(i), golpe, 1f - saida);
        if (golpe >= 0.55f && primeiraVez(1)) {
            fumacaImpacto(ax(i), ay(i));
            if (eventos != null) eventos.aoGolpe(1);
        }
        if (saida > 0f && saida < 1f && random.nextFloat() < 0.6f) {
            emitir(ax(i) + (random.nextFloat() - 0.5f) * aw(i), ay(i) - ah(i) * 0.4f, 0, -30f * dp, 0.6f,
                    (6f + random.nextFloat() * 8f) * dp, Color.rgb(10, 22, 8), -20f);
        }
        return t >= fimTotal;
    }

    /**
     * Silhueta da criatura da mata atrás do alvo: corpo de fumaça escura com galhos na cabeça, borda
     * verde e dois olhos verdes. {@code golpe} a inclina para frente no ataque.
     */
    private void desenharSombraFigura(Canvas canvas, float x, float y, float w, float h, float vis, float golpe, float tempo) {
        if (vis <= 0.01f) return;
        float alt = Math.max(h, 120f * dp) * 1.05f;
        float larg = Math.max(w, 90f * dp) * 0.95f;
        float base = y + h * 0.35f;
        float topo = base - alt * vis;
        float avanco = (float) Math.sin(Math.min(1f, golpe) * Math.PI) * 14f * dp;
        canvas.save();
        canvas.translate(0, -avanco * 0.4f);
        canvas.scale(1f + avanco / (200f * dp), 1f + avanco / (200f * dp), x, base);

        // Brilho verde por trás (contorno).
        paintAditivo.setShader(new RadialGradient(x, topo + alt * 0.45f, larg * 1.1f,
                new int[]{Color.argb((int) (110 * vis), 60, 200, 60), Color.TRANSPARENT}, null, Shader.TileMode.CLAMP));
        canvas.drawCircle(x, topo + alt * 0.45f, larg * 1.1f, paintAditivo);
        paintAditivo.setShader(null);

        // Corpo: ombros largos e caídos, cabeça destacada, contorno de fumaça ondulando.
        float ombro = alt * 0.5f;                 // altura dos ombros
        float alturaCabeca = alt * 0.3f;
        path.reset();
        int n = 48;
        for (int k = 0; k <= n; k++) {
            float u = k / (float) n;                 // 0 = base esquerda ... 1 = base direita
            float ang = (float) Math.PI * (1f - u);
            float rx = larg * (0.66f + 0.05f * (float) Math.sin(u * 23f + tempo * 5f));
            // Ombros achatados (superelipse) em vez de meia-lua.
            float sobe = (float) Math.pow(Math.max(0f, (float) Math.sin(ang)), 0.45f) * ombro;
            float cabeca = (float) Math.exp(-Math.pow((u - 0.5f) / 0.075f, 2)) * alturaCabeca;
            float px = x + (float) Math.cos(ang) * rx * (1f - 0.12f * (float) Math.exp(-Math.pow((u - 0.5f) / 0.2f, 2)));
            float py = base - sobe - cabeca + (float) Math.sin(u * 31f - tempo * 7f) * 3f * dp;
            if (k == 0) path.moveTo(px, base + 10f * dp); else path.lineTo(px, py);
        }
        path.lineTo(x + larg * 0.66f, base + 10f * dp);
        path.close();
        paint.setShader(new LinearGradient(0, topo, 0, base,
                new int[]{Color.argb((int) (245 * vis), 4, 10, 4), Color.argb((int) (235 * vis), 6, 16, 6),
                        Color.argb((int) (80 * vis), 6, 16, 6)},
                new float[]{0f, 0.72f, 1f}, Shader.TileMode.CLAMP));
        paint.setColor(Color.BLACK);
        canvas.drawPath(path, paint);
        paint.setShader(null);
        paintLinha.setStrokeWidth(2f * dp);
        paintLinha.setColor(Color.argb((int) (130 * vis), 70, 220, 70));
        canvas.drawPath(path, paintLinha);

        // Chifres de galho, grossos na base e afinando, com ramificações.
        float topoCabeca = base - ombro - alturaCabeca;
        float cy = topoCabeca + alturaCabeca * 0.25f;
        paintLinha.setColor(Color.argb((int) (245 * vis), 5, 12, 5));
        for (int lado = -1; lado <= 1; lado += 2) {
            float sx = x + lado * larg * 0.07f;
            float[][] ramos = {
                    {sx, cy, sx + lado * larg * 0.2f, cy - alt * 0.13f, sx + lado * larg * 0.36f, cy - alt * 0.24f, 6f},
                    {sx + lado * larg * 0.14f, cy - alt * 0.07f, sx + lado * larg * 0.06f, cy - alt * 0.16f, sx + lado * larg * 0.1f, cy - alt * 0.25f, 3.5f},
                    {sx + lado * larg * 0.27f, cy - alt * 0.17f, sx + lado * larg * 0.38f, cy - alt * 0.15f, sx + lado * larg * 0.46f, cy - alt * 0.18f, 3f},
                    {sx + lado * larg * 0.3f, cy - alt * 0.2f, sx + lado * larg * 0.27f, cy - alt * 0.27f, sx + lado * larg * 0.3f, cy - alt * 0.31f, 2.5f},
            };
            for (float[] r : ramos) {
                // Afina desenhando em 3 trechos com espessura decrescente.
                for (int seg = 0; seg < 3; seg++) {
                    float t0 = seg / 3f, t1 = (seg + 1) / 3f;
                    float[] p0 = bezier(r[0], r[1], r[2], r[3], r[4], r[5], t0);
                    float[] p1 = bezier(r[0], r[1], r[2], r[3], r[4], r[5], t1);
                    paintLinha.setStrokeWidth(r[6] * dp * (1f - seg * 0.3f));
                    canvas.drawLine(p0[0], p0[1], p1[0], p1[1], paintLinha);
                }
            }
        }
        // Olhos verdes.
        float olhosY = topoCabeca + alturaCabeca * 0.55f;
        float piscar = 0.75f + 0.25f * (float) Math.sin(tempo * 13f);
        for (int lado = -1; lado <= 1; lado += 2) {
            float ex = x + lado * larg * 0.075f;
            brilho(canvas, ex, olhosY, 14f * dp, Color.rgb(80, 255, 90), vis * piscar);
            paint.setColor(Color.argb((int) (255 * vis), 190, 255, 170));
            canvas.drawCircle(ex, olhosY, 3.6f * dp, paint);
        }
        canvas.restore();
    }

    /** Três rasgos verdes atravessando o alvo. */
    private void garras(Canvas canvas, float x, float y, float w, float golpe, float vis) {
        float s = Math.max(w, 80f * dp);
        float apar = Math.min(1f, golpe / 0.55f);
        float some = golpe > 0.55f ? 1f - (golpe - 0.55f) / 0.45f * 0.4f : 1f;
        for (int k = -1; k <= 1; k++) {
            float dx = k * s * 0.2f;
            float x0 = x - s * 0.45f + dx, y0 = y - s * 0.5f;
            float x1 = x + s * 0.35f + dx, y1 = y + s * 0.45f;
            float xe = x0 + (x1 - x0) * apar, ye = y0 + (y1 - y0) * apar;
            paintLinha.setStrokeWidth(9f * dp);
            paintLinha.setColor(Color.argb((int) (200 * vis * some), 20, 120, 30));
            canvas.drawLine(x0, y0, xe, ye, paintLinha);
            paintLinha.setStrokeWidth(3.5f * dp);
            paintLinha.setColor(Color.argb((int) (255 * vis * some), 190, 255, 170));
            canvas.drawLine(x0, y0, xe, ye, paintLinha);
        }
    }

    private void fumacaImpacto(float x, float y) {
        for (int k = 0; k < 14; k++) {
            float a = random.nextFloat() * 6.28f, v = (40f + random.nextFloat() * 110f) * dp;
            emitir(x, y, (float) Math.cos(a) * v, (float) Math.sin(a) * v, 0.6f, (7f + random.nextFloat() * 9f) * dp,
                    Color.rgb(8, 20, 8), -30f);
        }
        for (int k = 0; k < 16; k++) {
            float a = random.nextFloat() * 6.28f, v = (80f + random.nextFloat() * 170f) * dp;
            emitir(x, y, (float) Math.cos(a) * v, (float) Math.sin(a) * v, 0.4f, (1.8f + random.nextFloat() * 2f) * dp,
                    Color.rgb(110, 255, 120), 40f);
        }
    }

    // ===================================================================== Vórtice

    // Correntes do Vórtice: fios finos de energia em espiral (raio relativo, ângulo, comprimento, largura, brilho).
    private float[][] correntesVortice;

    private void criarCorrentesVortice() {
        int n = 26;
        correntesVortice = new float[n][];
        for (int i = 0; i < n; i++) {
            correntesVortice[i] = new float[]{
                    0.22f + random.nextFloat() * 0.95f,               // raio relativo
                    random.nextFloat() * 6.283f,                      // ângulo inicial
                    0.6f + random.nextFloat() * 1.4f,                 // comprimento (rad)
                    (0.6f + random.nextFloat() * 1.3f),               // largura (dp)
                    0.35f + random.nextFloat() * 0.65f};              // brilho
        }
    }

    /**
     * Vórtice: sobre o alvo, névoa e fios finos de energia giram em espiral (os de dentro mais rápidos)
     * em volta de um olho escuro, com o símbolo da carta parado no centro. No fim tudo implode no
     * símbolo, que brilha e se apaga.
     */
    private boolean desenharVortice(Canvas canvas, long t) {
        if (correntesVortice == null) criarCorrentesVortice();
        float vx = ax(0), vy = ay(0);
        long fimAbre = VOR_ABRE, fimGira = fimAbre + VOR_GIRA, fimImplode = fimGira + VOR_IMPLODE;
        float tempo = t / 1000f;
        float raioMax = Math.max(aw(0), 90f * dp) * 0.95f;

        float abre;
        if (t < fimAbre) abre = easeOut(t / (float) fimAbre);
        else if (t < fimGira) abre = 1f + 0.08f * ((t - fimAbre) / (float) VOR_GIRA);
        else if (t < fimImplode) abre = 1.08f * (1f - easeIn((t - fimGira) / (float) VOR_IMPLODE));
        else abre = 0f;

        // Sem tom na tela inteira: o efeito fica só em volta do minion.

        if (abre > 0.01f) {
            float r = raioMax * abre;
            float forca = Math.min(1f, abre);
            // Halo frio bem difuso e olho escuro no centro.
            brilho(canvas, vx, vy, r * 1.05f, Color.rgb(0, 110, 125), 0.45f * forca);
            paint.setShader(new RadialGradient(vx, vy, r * 0.9f,
                    new int[]{Color.argb((int) (200 * forca), 0, 10, 14), Color.argb((int) (120 * forca), 0, 30, 38),
                            Color.argb(0, 0, 40, 50)},
                    new float[]{0f, 0.5f, 1f}, Shader.TileMode.CLAMP));
            canvas.drawCircle(vx, vy, r * 0.9f, paint);
            paint.setShader(null);

            // Névoa: manchas largas e translúcidas girando devagar.
            for (int k = 0; k < 5; k++) {
                float ang = tempo * (1.4f + k * 0.25f) + k * 1.257f;
                float d = r * (0.35f + 0.12f * k);
                float mx = vx + (float) Math.cos(ang) * d, my = vy + (float) Math.sin(ang) * d * 0.92f;
                float mr = r * (0.42f - 0.03f * k);
                paintAditivo.setShader(new RadialGradient(mx, my, mr,
                        new int[]{Color.argb((int) (38 * forca), 30, 170, 180), Color.argb(0, 30, 170, 180)},
                        null, Shader.TileMode.CLAMP));
                canvas.drawCircle(mx, my, mr, paintAditivo);
            }
            paintAditivo.setShader(null);

            // Fios de energia: arcos finos em espiral, com cauda que se apaga.
            paintLinha.setShader(null);
            paintLinha.setStrokeCap(Paint.Cap.ROUND);
            float aceleracao = 1f + 0.8f * Math.min(1f, t / (float) fimGira);
            for (float[] c : correntesVortice) {
                float rr = c[0] * r;
                if (rr > r * 1.15f) continue;
                float velocidade = (2.2f / (0.35f + c[0])) * aceleracao;
                float ang0 = c[1] + tempo * velocidade;
                int segs = 7;
                for (int sgm = 0; sgm < segs; sgm++) {
                    float u0 = sgm / (float) segs, u1 = (sgm + 1) / (float) segs;
                    float a0 = ang0 - u0 * c[2], a1 = ang0 - u1 * c[2];
                    // Puxa para dentro ao longo do fio (espiral).
                    float r0 = rr * (1f + 0.18f * u0), r1 = rr * (1f + 0.18f * u1);
                    float x0 = vx + (float) Math.cos(a0) * r0, y0 = vy + (float) Math.sin(a0) * r0 * 0.92f;
                    float x1 = vx + (float) Math.cos(a1) * r1, y1 = vy + (float) Math.sin(a1) * r1 * 0.92f;
                    float cauda = 1f - u0;
                    float borda = Math.min(1f, (1.2f - c[0]) * 2.5f);
                    int alpha = (int) (150 * c[4] * cauda * borda * forca);
                    paintLinha.setStrokeWidth(c[3] * dp * (0.4f + 0.6f * cauda));
                    paintLinha.setColor(Color.argb(Math.max(0, alpha), 120, 235, 240));
                    canvas.drawLine(x0, y0, x1, y1, paintLinha);
                }
            }

            // Símbolo da carta, parado no centro; ganha brilho enquanto o vórtice carrega.
            float carga = t < fimAbre ? 0.4f : 0.4f + 0.6f * Math.min(1f, (t - fimAbre) / (float) (VOR_GIRA + VOR_IMPLODE));
            float pulso = 0.95f + 0.05f * (float) Math.sin(tempo * 5f);
            brilho(canvas, vx, vy, r * 0.5f, Color.rgb(90, 230, 240), 0.45f * carga * pulso);
            desenharSimboloVortice(canvas, vx, vy, Math.max(raioMax * 0.85f, r * 0.85f), 0f,
                    Math.min(1f, abre * 1.4f) * (0.75f + 0.25f * carga * pulso));

            // Poeira de luz sendo sugada de fora para dentro.
            if (t < fimGira && random.nextFloat() < 0.35f) {
                float a = random.nextFloat() * 6.28f, d = r * (1.2f + random.nextFloat() * 0.6f);
                emitirParaCentro(vx + (float) Math.cos(a) * d, vy + (float) Math.sin(a) * d, vx, vy, 0.5f);
            }
        }

        if (t >= fimImplode) {
            if (primeiraVez(0)) {
                for (int k = 0; k < 10; k++) {
                    float a = random.nextFloat() * 6.28f, v = (70f + random.nextFloat() * 140f) * dp;
                    emitir(vx, vy, (float) Math.cos(a) * v, (float) Math.sin(a) * v, 0.45f,
                            (0.8f + random.nextFloat() * 1.1f) * dp,
                            random.nextBoolean() ? Color.rgb(110, 235, 240) : Color.rgb(215, 255, 255), 0f);
                }
                if (eventos != null) eventos.aoGolpe(0);
            }
            float f = (t - fimImplode) / (float) VOR_SAIDA;
            if (f < 1f) {
                // Símbolo acende e se apaga no lugar.
                float apaga = 1f - easeIn(f);
                brilho(canvas, vx, vy, raioMax * 0.8f, Color.rgb(140, 250, 255), 0.9f * apaga * apaga);
                desenharSimboloVortice(canvas, vx, vy, raioMax * 0.85f, 0f, apaga);
            }
            return f >= 1f;
        }
        return false;
    }

    private void emitirParaCentro(float x, float y, float cx, float cy, float vida) {
        float dx = cx - x, dy = cy - y;
        // Velocidade com componente tangencial, para entrar girando.
        float vx = dx / vida + dy * 0.9f, vy = dy / vida - dx * 0.9f;
        Particula p = emitir(x, y, vx, vy, vida, (0.7f + random.nextFloat() * 0.9f) * dp,
                random.nextBoolean() ? Color.rgb(90, 240, 255) : Color.rgb(200, 255, 255), 0f);
        if (p != null) p.gravidade = -1f;   // marca: sem atrito/gravidade, encolhe
    }

    private static Bitmap simboloVortice;

    /**
     * Recorta o símbolo em espiral do centro da arte da carta (carta_magia3.png, 465x677), uma vez só:
     * o alfa vem do brilho de cada pixel (o redemoinho escuro do fundo some) e as bordas do recorte
     * se apagam num círculo suave.
     */
    private static synchronized Bitmap getSimboloVortice(Context context) {
        if (simboloVortice != null) {
            return simboloVortice;
        }
        try {
            BitmapFactory.Options opcoes = new BitmapFactory.Options();
            opcoes.inScaled = false;
            Bitmap arte = BitmapFactory.decodeResource(context.getResources(), R.drawable.carta_magia3, opcoes);
            if (arte == null) {
                return null;
            }
            float sx = arte.getWidth() / 465f, sy = arte.getHeight() / 677f;
            int x0 = Math.round(72 * sx), y0 = Math.round(150 * sy);
            int w = Math.round(320 * sx), h = Math.round(372 * sy);
            int[] px = new int[w * h];
            arte.getPixels(px, 0, w, x0, y0, w, h);
            arte.recycle();
            float cx = (232 - 72) * sx, cy = (335 - 150) * sy, raio = 185f * sx;
            // As faixas do símbolo têm borda clara e miolo num ciano mais escuro: a máscara das bordas
            // claras é "fechada" (dilata e erode {@code fecho} px) para preencher o miolo de cada faixa
            // sem fechar os vãos escuros entre elas.
            int n = w * h;
            float[] brilho = new float[n];
            boolean[] claro = new boolean[n];
            for (int i = 0; i < n; i++) {
                int c = px[i];
                float lum = 0.3f * Color.red(c) + 0.59f * Color.green(c) + 0.11f * Color.blue(c);
                float k = Math.max(0f, Math.min(1f, (lum - 150f) / 65f));
                brilho[i] = k * k * (3f - 2f * k);
                claro[i] = lum > 165f;
            }
            float fecho = 18f * sx;
            float[] distClaro = distancia(claro, true, w, h);
            boolean[] dilatado = new boolean[n];
            for (int i = 0; i < n; i++) dilatado[i] = distClaro[i] <= fecho;
            float[] distFora = distancia(dilatado, false, w, h);
            float[] miolo = new float[n];
            for (int i = 0; i < n; i++) miolo[i] = distFora[i] > fecho ? 1f : 0f;
            miolo = suavizar(miolo, w, h, Math.max(1, Math.round(2 * sx)));
            for (int y = 0; y < h; y++) {
                for (int x = 0; x < w; x++) {
                    int i = y * w + x, c = px[i];
                    float d = (float) Math.hypot(x - cx, y - cy) / raio;
                    float borda = d < 0.8f ? 1f : Math.max(0f, 1f - (d - 0.8f) / 0.2f);
                    float alfa = Math.max(brilho[i], miolo[i]) * borda;
                    px[i] = Color.argb(Math.round(255 * alfa), Color.red(c), Color.green(c), Color.blue(c));
                }
            }
            simboloVortice = Bitmap.createBitmap(px, w, h, Bitmap.Config.ARGB_8888);
        } catch (Throwable ignored) {
            simboloVortice = null;
        }
        return simboloVortice;
    }

    /**
     * Distância (chanfro 3-4, aproximação da euclidiana, em px) de cada pixel até o pixel mais próximo
     * em que {@code mascara} vale {@code alvo}.
     */
    private static float[] distancia(boolean[] mascara, boolean alvo, int w, int h) {
        final float inf = 1e9f, d1 = 1f, d2 = 1.4142f;
        float[] d = new float[w * h];
        for (int i = 0; i < d.length; i++) d[i] = mascara[i] == alvo ? 0f : inf;
        for (int y = 0; y < h; y++) {
            for (int x = 0; x < w; x++) {
                int i = y * w + x;
                float v = d[i];
                if (x > 0) v = Math.min(v, d[i - 1] + d1);
                if (y > 0) {
                    v = Math.min(v, d[i - w] + d1);
                    if (x > 0) v = Math.min(v, d[i - w - 1] + d2);
                    if (x < w - 1) v = Math.min(v, d[i - w + 1] + d2);
                }
                d[i] = v;
            }
        }
        for (int y = h - 1; y >= 0; y--) {
            for (int x = w - 1; x >= 0; x--) {
                int i = y * w + x;
                float v = d[i];
                if (x < w - 1) v = Math.min(v, d[i + 1] + d1);
                if (y < h - 1) {
                    v = Math.min(v, d[i + w] + d1);
                    if (x < w - 1) v = Math.min(v, d[i + w + 1] + d2);
                    if (x > 0) v = Math.min(v, d[i + w - 1] + d2);
                }
                d[i] = v;
            }
        }
        return d;
    }

    /** Média simples numa janela (2r+1)², separável, para suavizar a borda da máscara. */
    private static float[] suavizar(float[] m, int w, int h, int r) {
        float[] tmp = new float[w * h], out = new float[w * h];
        for (int y = 0; y < h; y++) {
            for (int x = 0; x < w; x++) {
                float soma = 0f;
                int cont = 0;
                for (int k = -r; k <= r; k++) {
                    int xx = x + k;
                    if (xx < 0 || xx >= w) continue;
                    soma += m[y * w + xx];
                    cont++;
                }
                tmp[y * w + x] = soma / cont;
            }
        }
        for (int y = 0; y < h; y++) {
            for (int x = 0; x < w; x++) {
                float soma = 0f;
                int cont = 0;
                for (int k = -r; k <= r; k++) {
                    int yy = y + k;
                    if (yy < 0 || yy >= h) continue;
                    soma += tmp[yy * w + x];
                    cont++;
                }
                out[y * w + x] = soma / cont;
            }
        }
        return out;
    }

    /** Símbolo centrado em (x, y) com largura {@code largura}, girado {@code graus}, com brilho aditivo por cima. */
    private void desenharSimboloVortice(Canvas canvas, float x, float y, float largura, float graus, float alpha) {
        Bitmap simbolo = getSimboloVortice(getContext());
        if (simbolo == null || alpha <= 0f) {
            return;
        }
        float escala = largura / simbolo.getWidth();
        float meiaL = simbolo.getWidth() * escala / 2f, meiaA = simbolo.getHeight() * escala / 2f;
        android.graphics.RectF destino = new android.graphics.RectF(x - meiaL, y - meiaA, x + meiaL, y + meiaA);
        canvas.save();
        canvas.rotate(graus, x, y);
        paint.setShader(null);
        paint.setFilterBitmap(true);
        paint.setAlpha(Math.round(255 * alpha));
        canvas.drawBitmap(simbolo, null, destino, paint);
        paintAditivo.setShader(null);
        paintAditivo.setFilterBitmap(true);
        paintAditivo.setAlpha(Math.round(110 * alpha * fatorBrilho));
        canvas.drawBitmap(simbolo, null, destino, paintAditivo);
        paintAditivo.setAlpha(255);
        canvas.restore();
        paint.setAlpha(255);
    }

    // ===================================================================== utilitários

    private Particula emitir(float x, float y, float vx, float vy, float vida, float tam, int cor, float gravidadeDp) {
        if (particulas.size() > 260) return null;
        Particula p = new Particula();
        p.x = x;
        p.y = y;
        p.vx = vx;
        p.vy = vy;
        p.vida = vida;
        p.vidaMax = vida;
        p.tam = tam;
        p.cor = cor;
        p.gravidade = gravidadeDp;
        particulas.add(p);
        return p;
    }

    private void emitirFolha(float x, float y, float vx, float vy, float vida) {
        Particula p = emitir(x, y, vx, vy, vida, (6f + random.nextFloat() * 5f) * dp,
                random.nextBoolean() ? Color.rgb(185, 110, 250) : Color.rgb(150, 80, 220), 90f);
        if (p != null) {
            p.folha = true;
            p.ang = random.nextFloat() * 360f;
            p.giro = (random.nextFloat() - 0.5f) * 720f;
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
            p.x += p.vx * dt;
            p.y += p.vy * dt;
            float a = p.vida / p.vidaMax;
            if (p.gravidade == -1f) {
                float tam = p.tam * (0.3f + 0.7f * a);
                paintAditivo.setShader(null);
                paintAditivo.setColor(Color.argb((int) (230 * fatorBrilho * Math.min(1f, (1f - a) * 3f)), Color.red(p.cor), Color.green(p.cor), Color.blue(p.cor)));
                canvas.drawCircle(p.x, p.y, tam, paintAditivo);
                continue;
            }
            p.vx *= 0.92f;
            p.vy = p.vy * 0.92f + p.gravidade * dp * dt;
            if (p.folha) {
                p.ang += p.giro * dt;
                desenharFolha(canvas, p.x, p.y, p.tam, p.ang,
                        Color.argb((int) (230 * Math.min(1f, a * 1.6f)), Color.red(p.cor), Color.green(p.cor), Color.blue(p.cor)));
            } else if (Color.red(p.cor) + Color.green(p.cor) + Color.blue(p.cor) < 90) {
                // Fumaça escura: cresce e some (desenho normal, não aditivo).
                paint.setShader(null);
                paint.setColor(Color.argb((int) (170 * a), Color.red(p.cor), Color.green(p.cor), Color.blue(p.cor)));
                canvas.drawCircle(p.x, p.y, p.tam * (1.6f - 0.6f * a), paint);
            } else {
                paintAditivo.setShader(null);
                paintAditivo.setColor(Color.argb((int) (230 * fatorBrilho * a), Color.red(p.cor), Color.green(p.cor), Color.blue(p.cor)));
                canvas.drawCircle(p.x, p.y, p.tam * (0.5f + 0.5f * a), paintAditivo);
            }
        }
    }

    private void brilho(Canvas canvas, float x, float y, float r, int cor, float intensidade) {
        if (r <= 0.5f || intensidade <= 0f) return;
        int a = (int) (200 * Math.min(1f, intensidade) * fatorBrilho);
        paintAditivo.setShader(new RadialGradient(x, y, r,
                new int[]{Color.argb(a, Color.red(cor), Color.green(cor), Color.blue(cor)), Color.TRANSPARENT},
                null, Shader.TileMode.CLAMP));
        canvas.drawCircle(x, y, r, paintAditivo);
        paintAditivo.setShader(null);
    }

    private void anel(Canvas canvas, float x, float y, float r, float largura, int cor) {
        if (largura <= 0.2f) return;
        paintLinha.setShader(null);
        paintLinha.setStrokeWidth(largura);
        paintLinha.setColor(cor);
        canvas.drawCircle(x, y, r, paintLinha);
    }

    private static float[] bezier(float x0, float y0, float cx, float cy, float x1, float y1, float e) {
        float u = 1f - e;
        return new float[]{u * u * x0 + 2f * u * e * cx + e * e * x1, u * u * y0 + 2f * u * e * cy + e * e * y1};
    }

    private static float easeOut(float f) {
        f = Math.max(0f, Math.min(1f, f));
        return 1f - (1f - f) * (1f - f);
    }

    private static float easeIn(float f) {
        f = Math.max(0f, Math.min(1f, f));
        return f * f;
    }

    private static float easeInOut(float f) {
        f = Math.max(0f, Math.min(1f, f));
        return f < 0.5f ? 2f * f * f : 1f - (float) Math.pow(-2f * f + 2f, 2) / 2f;
    }

    /** Aplica o que ainda não foi aplicado (golpes, cura) e encerra a carta. Pode ser chamado várias vezes. */
    private void forcarFim() {
        if (eventos != null) {
            if (modo == ESPIRITO) {
                if (primeiraVez(0)) eventos.aoGolpe(0);
                if (primeiraVez(1)) eventos.aoRetorno();
            } else if (modo == SOMBRA) {
                if (primeiraVez(0)) eventos.aoGolpe(0);
                if (primeiraVez(1)) eventos.aoGolpe(1);
            } else if (primeiraVez(0)) {
                eventos.aoGolpe(0);
                eventos.aoGolpe(1);
            }
            if (primeiraVez(7)) eventos.aoFim();
        }
        particulas.clear();
        removerDepoisDoDesenho();
    }

    @Override
    protected void onDetachedFromWindow() {
        super.onDetachedFromWindow();
        // Se a tela da partida tirar a view no meio, a carta não pode ficar presa.
        forcarFim();
    }

    /** Tirar a view do pai dentro do onDraw derruba o app: remove no próximo ciclo. */
    private void removerDepoisDoDesenho() {
        if (removendo) return;
        removendo = true;
        post(() -> {
            if (getParent() instanceof android.view.ViewGroup) {
                ((android.view.ViewGroup) getParent()).removeView(this);
            }
        });
    }
}
