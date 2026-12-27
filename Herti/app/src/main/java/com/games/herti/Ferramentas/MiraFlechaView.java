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

/**
 * Flecha de mira estilizada (fantasia pintada) desenhada do ponto de origem
 * (carta na mão) até o dedo. Corpo curvo feito de segmentos de brasa que
 * "marcham" em direção à ponta, ponta com brilho e, quando há alvo válido,
 * moldura dourada pulsante em volta da carta mirada.
 *
 * Coordenadas sempre no espaço local desta view (adicionada ao viewPrincipal
 * cobrindo a tela toda).
 */
public class MiraFlechaView extends View {

    private static final int COR_CONTORNO = Color.rgb(48, 18, 8);
    private static final int[] CORES_ATIVA = {
            Color.rgb(150, 30, 10), Color.rgb(235, 96, 20), Color.rgb(255, 196, 70), Color.rgb(255, 244, 200)
    };
    private static final int[] CORES_INATIVA = {
            Color.rgb(90, 40, 30), Color.rgb(150, 80, 50), Color.rgb(190, 140, 100), Color.rgb(220, 200, 170)
    };

    private final float dp;
    private final Paint paintSegmento = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint paintContorno = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint paintBrilho = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint paintCabeca = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint paintMoldura = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Path pathTmp = new Path();
    private final RectF rectTmp = new RectF();
    private final long inicioMs = SystemClock.uptimeMillis();

    private float origemX;
    private float origemY;
    private float pontaX;
    private float pontaY;
    private boolean temPonta;
    private boolean alvoValido;
    private final RectF rectAlvo = new RectF();
    private boolean temAlvo;

    public MiraFlechaView(Context context) {
        super(context);
        dp = context.getResources().getDisplayMetrics().density;
        setClickable(false);
        setFocusable(false);
        setWillNotDraw(false);

        paintSegmento.setStyle(Paint.Style.FILL);
        paintContorno.setStyle(Paint.Style.STROKE);
        paintContorno.setStrokeJoin(Paint.Join.ROUND);
        paintContorno.setStrokeCap(Paint.Cap.ROUND);
        paintContorno.setColor(COR_CONTORNO);
        paintBrilho.setStyle(Paint.Style.FILL);
        paintBrilho.setXfermode(new PorterDuffXfermode(PorterDuff.Mode.ADD));
        paintCabeca.setStyle(Paint.Style.FILL);
        paintMoldura.setStyle(Paint.Style.STROKE);
        paintMoldura.setStrokeJoin(Paint.Join.MITER);
        paintMoldura.setStrokeCap(Paint.Cap.ROUND);
    }

    public void setOrigem(float x, float y) {
        origemX = x;
        origemY = y;
        invalidate();
    }

    public void setPonta(float x, float y) {
        pontaX = x;
        pontaY = y;
        temPonta = true;
        invalidate();
    }

    /** Distância entre o dedo e a ponta da seta: o jogador arrasta a "linha", não a ponta. */
    private static final float PONTA_A_FRENTE_DP = 80f;

    /**
     * Ponto onde a ponta deve ficar para um dedo em (dedoX, dedoY): sempre à frente do dedo,
     * na direção origem -> dedo, para o dedo não cobrir a ponta nem a carta mirada.
     */
    public android.graphics.PointF pontaAFrenteDoDedo(float dedoX, float dedoY) {
        float dx = dedoX - origemX;
        float dy = dedoY - origemY;
        float distancia = (float) Math.hypot(dx, dy);
        float dirX;
        float dirY;
        if (distancia < 1f) {
            dirX = 0f;
            dirY = -1f;
        } else {
            dirX = dx / distancia;
            dirY = dy / distancia;
        }
        // Perto da carta a ponta sai aos poucos, para a seta não "pular" no começo do arrasto.
        float avanco = PONTA_A_FRENTE_DP * dp * Math.min(1f, distancia / (60f * dp));
        return new android.graphics.PointF(dedoX + dirX * avanco, dedoY + dirY * avanco);
    }

    /** Define o retângulo (coordenadas locais) da carta mirada; null remove o destaque. */
    public void setAlvo(RectF rect, boolean valido) {
        alvoValido = valido && rect != null;
        temAlvo = rect != null;
        if (rect != null) {
            rectAlvo.set(rect);
        }
        invalidate();
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        if (!temPonta) {
            return;
        }

        float tempo = (SystemClock.uptimeMillis() - inicioMs) / 1000f;
        float dx = pontaX - origemX;
        float dy = pontaY - origemY;
        float distancia = (float) Math.hypot(dx, dy);
        if (distancia < 12f * dp) {
            postInvalidateOnAnimation();
            return;
        }

        int[] cores = alvoValido ? CORES_ATIVA : CORES_INATIVA;

        // O lado da curva depende da posição da carta na mão (origem) na tela:
        // carta à direita -> arco abre para a direita e varre da direita para a
        // esquerda; carta à esquerda -> espelhado; carta no centro -> reta.
        // A intensidade cresce suavemente conforme a carta se afasta do centro
        // e acompanha a distância até o alvo.
        float larguraTela = getWidth() > 0 ? getWidth() : 400f * dp;
        float fatorLado = (origemX - larguraTela / 2f) / (larguraTela * 0.28f);
        fatorLado = Math.max(-1f, Math.min(1f, fatorLado));
        float curvatura = Math.min(distancia * 0.32f, 130f * dp) * fatorLado;
        float controleX = (origemX + pontaX) / 2f + curvatura;
        float controleY = (origemY + pontaY) / 2f;

        if (temAlvo) {
            desenharMolduraAlvo(canvas, tempo, cores);
        }

        desenharBaseOrigem(canvas, tempo, cores);

        // Comprimento aproximado da curva (amostrado) para espaçar os segmentos.
        float comprimento = comprimentoCurva(controleX, controleY);
        float tamanhoCabeca = 30f * dp;
        float comprimentoCorpo = Math.max(0f, comprimento - tamanhoCabeca * 0.7f);
        float espacamento = 22f * dp;
        // Fase cresce com o tempo -> segmentos avançam da carta para a ponta.
        float fase = (tempo * 70f * dp) % espacamento;

        for (float s = comprimentoCorpo - (espacamento - fase); s > 6f * dp; s -= espacamento) {
            float t = parametroPorComprimento(s, comprimento, controleX, controleY);
            float progresso = s / Math.max(1f, comprimentoCorpo);
            float px = bezier(origemX, controleX, pontaX, t);
            float py = bezier(origemY, controleY, pontaY, t);
            float tx = derivada(origemX, controleX, pontaX, t);
            float ty = derivada(origemY, controleY, pontaY, t);
            float angulo = (float) Math.toDegrees(Math.atan2(ty, tx));

            float largura = (5f + 7f * progresso) * dp;
            float comprimentoSeg = (10f + 6f * progresso) * dp;
            int alpha = (int) (110 + 145 * progresso);
            float fadeBase = Math.min(1f, s / (26f * dp));
            alpha = (int) (alpha * fadeBase);

            canvas.save();
            canvas.translate(px, py);
            canvas.rotate(angulo);

            // brilho aditivo atrás do segmento
            paintBrilho.setShader(null);
            paintBrilho.setColor(Color.argb((int) (70 * progresso * fadeBase), Color.red(cores[1]),
                    Color.green(cores[1]), Color.blue(cores[1])));
            rectTmp.set(-comprimentoSeg, -largura * 1.6f, comprimentoSeg * 0.8f, largura * 1.6f);
            canvas.drawOval(rectTmp, paintBrilho);

            // segmento em forma de chevron (ponta para frente)
            pathTmp.reset();
            pathTmp.moveTo(comprimentoSeg * 0.55f, 0f);
            pathTmp.lineTo(-comprimentoSeg * 0.25f, -largura);
            pathTmp.lineTo(-comprimentoSeg * 0.55f, -largura);
            pathTmp.lineTo(-comprimentoSeg * 0.15f, 0f);
            pathTmp.lineTo(-comprimentoSeg * 0.55f, largura);
            pathTmp.lineTo(-comprimentoSeg * 0.25f, largura);
            pathTmp.close();

            paintSegmento.setShader(new LinearGradient(-comprimentoSeg * 0.55f, 0f, comprimentoSeg * 0.55f, 0f,
                    cores[0], misturar(cores[1], cores[2], progresso), Shader.TileMode.CLAMP));
            paintSegmento.setAlpha(alpha);
            paintContorno.setStrokeWidth(2f * dp);
            paintContorno.setAlpha(alpha);
            canvas.drawPath(pathTmp, paintContorno);
            canvas.drawPath(pathTmp, paintSegmento);
            canvas.restore();
        }

        desenharCabeca(canvas, tempo, cores, controleX, controleY, tamanhoCabeca);
        postInvalidateOnAnimation();
    }

    private void desenharBaseOrigem(Canvas canvas, float tempo, int[] cores) {
        float pulso = 0.85f + 0.15f * (float) Math.sin(tempo * 7f);
        float raio = 16f * dp * pulso;
        paintBrilho.setShader(new RadialGradient(origemX, origemY, raio * 1.8f,
                new int[]{Color.argb(170, Color.red(cores[2]), Color.green(cores[2]), Color.blue(cores[2])),
                        Color.argb(60, Color.red(cores[1]), Color.green(cores[1]), Color.blue(cores[1])),
                        Color.TRANSPARENT},
                new float[]{0f, 0.45f, 1f}, Shader.TileMode.CLAMP));
        canvas.drawCircle(origemX, origemY, raio * 1.8f, paintBrilho);
        paintBrilho.setShader(null);
    }

    private void desenharCabeca(Canvas canvas, float tempo, int[] cores,
                                float controleX, float controleY, float tamanho) {
        float tx = derivada(origemX, controleX, pontaX, 1f);
        float ty = derivada(origemY, controleY, pontaY, 1f);
        float angulo = (float) Math.toDegrees(Math.atan2(ty, tx));
        float pulso = 0.9f + 0.1f * (float) Math.sin(tempo * 9f);

        // halo aditivo pulsante
        float raioHalo = tamanho * (alvoValido ? 1.5f : 1.1f) * pulso;
        paintBrilho.setShader(new RadialGradient(pontaX, pontaY, raioHalo,
                new int[]{Color.argb(alvoValido ? 200 : 110, Color.red(cores[3]), Color.green(cores[3]), Color.blue(cores[3])),
                        Color.argb(alvoValido ? 120 : 60, Color.red(cores[1]), Color.green(cores[1]), Color.blue(cores[1])),
                        Color.TRANSPARENT},
                new float[]{0f, 0.4f, 1f}, Shader.TileMode.CLAMP));
        canvas.drawCircle(pontaX, pontaY, raioHalo, paintBrilho);
        paintBrilho.setShader(null);

        canvas.save();
        canvas.translate(pontaX, pontaY);
        canvas.rotate(angulo);

        // Ponta de lança com entalhe traseiro e farpas.
        float c = tamanho;
        float l = tamanho * 0.62f;
        pathTmp.reset();
        pathTmp.moveTo(c * 0.35f, 0f);
        pathTmp.lineTo(-c * 0.55f, -l);
        pathTmp.lineTo(-c * 0.38f, -l * 0.32f);
        pathTmp.lineTo(-c * 0.75f, -l * 0.22f);
        pathTmp.lineTo(-c * 0.62f, 0f);
        pathTmp.lineTo(-c * 0.75f, l * 0.22f);
        pathTmp.lineTo(-c * 0.38f, l * 0.32f);
        pathTmp.lineTo(-c * 0.55f, l);
        pathTmp.close();

        paintCabeca.setShader(new LinearGradient(-c * 0.75f, 0f, c * 0.35f, 0f,
                new int[]{cores[0], cores[1], cores[2], cores[3]},
                new float[]{0f, 0.35f, 0.75f, 1f}, Shader.TileMode.CLAMP));
        paintContorno.setAlpha(255);
        paintContorno.setStrokeWidth(3f * dp);
        canvas.drawPath(pathTmp, paintContorno);
        canvas.drawPath(pathTmp, paintCabeca);

        // filete de luz no centro da lâmina (pinceladas de destaque)
        paintContorno.setStrokeWidth(1.5f * dp);
        paintContorno.setColor(Color.argb(alvoValido ? 230 : 140, 255, 250, 225));
        canvas.drawLine(-c * 0.45f, 0f, c * 0.22f, 0f, paintContorno);
        paintContorno.setColor(COR_CONTORNO);
        canvas.restore();
    }

    private void desenharMolduraAlvo(Canvas canvas, float tempo, int[] cores) {
        float pulso = 0.5f + 0.5f * (float) Math.sin(tempo * 8f);
        float margem = (5f + 3f * pulso) * dp;
        rectTmp.set(rectAlvo.left - margem, rectAlvo.top - margem, rectAlvo.right + margem, rectAlvo.bottom + margem);
        // Sem arredondamento: canto reto como a borda da carta.
        float raio = 0f;

        if (alvoValido) {
            // camadas de brilho (glow falso, sem BlurMaskFilter)
            paintMoldura.setXfermode(new PorterDuffXfermode(PorterDuff.Mode.ADD));
            for (int i = 3; i >= 1; i--) {
                paintMoldura.setStrokeWidth(i * 6f * dp);
                paintMoldura.setColor(Color.argb((int) ((26 + 22 * pulso) * (4 - i) / 2f),
                        Color.red(cores[1]), Color.green(cores[1]), Color.blue(cores[1])));
                canvas.drawRoundRect(rectTmp, raio, raio, paintMoldura);
            }
            paintMoldura.setXfermode(null);
        }

        paintMoldura.setStrokeWidth(4f * dp);
        paintMoldura.setColor(COR_CONTORNO);
        canvas.drawRoundRect(rectTmp, raio, raio, paintMoldura);
        paintMoldura.setStrokeWidth(2.2f * dp);
        paintMoldura.setColor(alvoValido ? cores[2] : Color.argb(150, 160, 120, 100));
        canvas.drawRoundRect(rectTmp, raio, raio, paintMoldura);

        if (!alvoValido) {
            return;
        }

        // cantoneiras douradas
        float tam = Math.min(rectTmp.width(), rectTmp.height()) * 0.22f;
        float e = 3f * dp;
        paintMoldura.setStrokeWidth(5f * dp);
        paintMoldura.setColor(cores[3]);
        float[][] cantos = {
                {rectTmp.left - e, rectTmp.top - e, 1, 1},
                {rectTmp.right + e, rectTmp.top - e, -1, 1},
                {rectTmp.left - e, rectTmp.bottom + e, 1, -1},
                {rectTmp.right + e, rectTmp.bottom + e, -1, -1}
        };
        for (float[] canto : cantos) {
            pathTmp.reset();
            pathTmp.moveTo(canto[0] + canto[2] * tam, canto[1]);
            pathTmp.lineTo(canto[0], canto[1]);
            pathTmp.lineTo(canto[0], canto[1] + canto[3] * tam);
            canvas.drawPath(pathTmp, paintMoldura);
        }
    }

    private float comprimentoCurva(float cx, float cy) {
        float total = 0f;
        float ax = origemX;
        float ay = origemY;
        for (int i = 1; i <= 24; i++) {
            float t = i / 24f;
            float bx = bezier(origemX, cx, pontaX, t);
            float by = bezier(origemY, cy, pontaY, t);
            total += (float) Math.hypot(bx - ax, by - ay);
            ax = bx;
            ay = by;
        }
        return total;
    }

    /** Converte comprimento de arco em parâmetro t (busca linear amostrada). */
    private float parametroPorComprimento(float alvo, float total, float cx, float cy) {
        if (alvo <= 0f) return 0f;
        if (alvo >= total) return 1f;
        float acumulado = 0f;
        float ax = origemX;
        float ay = origemY;
        int amostras = 48;
        for (int i = 1; i <= amostras; i++) {
            float t = i / (float) amostras;
            float bx = bezier(origemX, cx, pontaX, t);
            float by = bezier(origemY, cy, pontaY, t);
            float trecho = (float) Math.hypot(bx - ax, by - ay);
            if (acumulado + trecho >= alvo) {
                float frac = trecho > 0f ? (alvo - acumulado) / trecho : 0f;
                return (i - 1 + frac) / amostras;
            }
            acumulado += trecho;
            ax = bx;
            ay = by;
        }
        return 1f;
    }

    static float bezier(float a, float c, float b, float t) {
        float u = 1f - t;
        return u * u * a + 2f * u * t * c + t * t * b;
    }

    static float derivada(float a, float c, float b, float t) {
        return 2f * (1f - t) * (c - a) + 2f * t * (b - c);
    }

    private static int misturar(int a, int b, float f) {
        f = Math.max(0f, Math.min(1f, f));
        return Color.argb(
                (int) (Color.alpha(a) + (Color.alpha(b) - Color.alpha(a)) * f),
                (int) (Color.red(a) + (Color.red(b) - Color.red(a)) * f),
                (int) (Color.green(a) + (Color.green(b) - Color.green(a)) * f),
                (int) (Color.blue(a) + (Color.blue(b) - Color.blue(a)) * f));
    }
}
