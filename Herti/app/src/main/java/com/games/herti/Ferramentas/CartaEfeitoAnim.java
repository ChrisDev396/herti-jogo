package com.games.herti.Ferramentas;

import android.animation.ObjectAnimator;
import android.animation.PropertyValuesHolder;
import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BlurMaskFilter;
import android.graphics.BitmapFactory;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.LinearGradient;
import android.graphics.Matrix;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.PorterDuff;
import android.graphics.PorterDuffXfermode;
import android.graphics.RadialGradient;
import android.graphics.Rect;
import android.graphics.RectF;
import android.graphics.Shader;
import android.os.SystemClock;
import android.view.View;
import android.view.ViewGroup;

import com.games.herti.R;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/**
 * Efeitos desenhados só em Canvas para as cartas Foice Sombria (kit), Garra de Lufor
 * (lufor_a) e Livro Arcano (livro). View de overlay sem toque, cobrindo o container
 * principal; coordenadas no espaço local desta view.
 */
public class CartaEfeitoAnim extends View {

    public enum Tipo { FOICE, GARRA, LIVRO }

    private static final int MAX_PARTICULAS = 260;

    private final Tipo tipo;
    private final float dp;
    private final Random random = new Random();
    private final List<Particula> particulas = new ArrayList<>();
    private final Paint paintAditivo = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint paintNormal = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint paintLinha = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint paintSprite = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG);
    private final Path path = new Path();
    private final RectF rect = new RectF();

    private final float alvoX;
    private final float alvoY;
    private final float tamanho;
    private final float destinoX;
    private final float destinoY;
    private final View viewAlvo;
    private final View viewTela;
    private final Runnable onImpacto;
    private final Runnable onFim;

    private final long momentoImpactoMs;
    private final long duracaoMs;

    private long inicioMs = -1L;
    private long ultimoFrameMs;
    private boolean impactoEntregue;
    private boolean finalizado;

    private static final class Particula {
        int tipo; // 0 = faísca, 1 = fumaça/névoa, 2 = cristal, 3 = runa
        float x, y, vx, vy;
        float vida, vidaMax, tamanho, rotacao, giro, arrasto;
        int cor;
        float alvoX, alvoY; // runas: destino
        float inicioX, inicioY;
    }

    /**
     * @param alvoX/alvoY centro do alvo (foice, garra) ou do livro (livro)
     * @param tamanho     largura da carta alvo em px (escala o efeito)
     * @param destinoX/Y  só no livro: para onde as runas voam (mana do jogador)
     */
    public CartaEfeitoAnim(Context context, Tipo tipo, float alvoX, float alvoY, float tamanho,
                           float destinoX, float destinoY, View viewAlvo, View viewTela,
                           Runnable onImpacto, Runnable onFim) {
        super(context);
        this.tipo = tipo;
        this.dp = context.getResources().getDisplayMetrics().density;
        this.alvoX = alvoX;
        this.alvoY = alvoY;
        this.tamanho = Math.max(80f * dp, tamanho);
        this.destinoX = destinoX;
        this.destinoY = destinoY;
        this.viewAlvo = viewAlvo;
        this.viewTela = viewTela;
        this.onImpacto = onImpacto;
        this.onFim = onFim;

        switch (tipo) {
            case FOICE:
                momentoImpactoMs = 430L;
                duracaoMs = 1150L;
                break;
            case GARRA:
                momentoImpactoMs = 410L;
                duracaoMs = 1400L;
                break;
            default:
                momentoImpactoMs = 900L;
                duracaoMs = 1450L;
                break;
        }

        setClickable(false);
        setFocusable(false);
        setWillNotDraw(false);
        setLayoutParams(new ViewGroup.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT));
        paintAditivo.setStyle(Paint.Style.FILL);
        paintAditivo.setXfermode(new PorterDuffXfermode(PorterDuff.Mode.ADD));
        paintNormal.setStyle(Paint.Style.FILL);
        paintLinha.setStyle(Paint.Style.STROKE);
        paintLinha.setStrokeCap(Paint.Cap.ROUND);
        paintLinha.setStrokeJoin(Paint.Join.ROUND);
        if (tipo == Tipo.LIVRO) {
            carregarSpriteLivro(context);
        } else if (tipo == Tipo.GARRA) {
            carregarSpriteGarra(context);
        }
    }

    @Override
    protected void onDraw(Canvas canvas) {
        long agora = RelogioAnim.agora();
        if (inicioMs < 0) {
            inicioMs = agora;
            ultimoFrameMs = agora;
        }
        long t = agora - inicioMs;
        float dt = Math.min(0.1f, (agora - ultimoFrameMs) / 1000f);
        ultimoFrameMs = agora;

        if (!impactoEntregue && t >= momentoImpactoMs) {
            impactoEntregue = true;
            aoImpacto();
        }

        switch (tipo) {
            case FOICE:
                desenharFoice(canvas, t);
                break;
            case GARRA:
                desenharGarra(canvas, t);
                break;
            default:
                desenharLivro(canvas, t);
                break;
        }

        atualizarEDesenharParticulas(canvas, dt);

        if (t >= duracaoMs && particulas.isEmpty()) {
            encerrar();
            return;
        }
        if (t >= duracaoMs + 600L) {
            encerrar();
            return;
        }
        postInvalidateOnAnimation();
    }

    private void aoImpacto() {
        if (tipo == Tipo.FOICE) {
            for (int i = 0; i < 46; i++) {
                float ang = (float) (random.nextFloat() * Math.PI * 2);
                float vel = (120f + random.nextFloat() * 420f) * dp;
                adicionar(0, alvoX, alvoY, (float) Math.cos(ang) * vel, (float) Math.sin(ang) * vel,
                        0.35f + random.nextFloat() * 0.4f, (2f + random.nextFloat() * 3f) * dp,
                        random.nextBoolean() ? Color.rgb(255, 60, 40) : Color.rgb(255, 170, 120));
            }
            for (int i = 0; i < 14; i++) {
                float ang = (float) (random.nextFloat() * Math.PI * 2);
                float vel = (30f + random.nextFloat() * 90f) * dp;
                adicionar(1, alvoX, alvoY, (float) Math.cos(ang) * vel, (float) Math.sin(ang) * vel - 30f * dp,
                        0.6f + random.nextFloat() * 0.5f, (18f + random.nextFloat() * 22f) * dp,
                        Color.rgb(40, 8, 12));
            }
            tremer(viewAlvo, 10f * dp, 5f, 420L);
            tremer(viewTela, 4f * dp, 0f, 260L);
        } else if (tipo == Tipo.GARRA) {
            // Estilhaços de gelo saem na direção do golpe (de cima-direita para baixo-esquerda).
            for (int i = 0; i < 26; i++) {
                float ang = (float) (Math.toRadians(145) + (random.nextFloat() - 0.5f) * Math.PI * 0.9f);
                float vel = (160f + random.nextFloat() * 360f) * dp;
                Particula p = adicionar(2, alvoX + (random.nextFloat() - 0.5f) * tamanho * 0.5f,
                        alvoY + (random.nextFloat() - 0.5f) * tamanho * 0.5f,
                        (float) Math.cos(ang) * vel, (float) Math.sin(ang) * vel,
                        0.5f + random.nextFloat() * 0.5f, (5f + random.nextFloat() * 9f) * dp,
                        random.nextBoolean() ? Color.rgb(190, 240, 255) : Color.rgb(90, 190, 255));
                if (p != null) {
                    p.giro = (random.nextFloat() - 0.5f) * 900f;
                }
            }
            for (int i = 0; i < 40; i++) {
                float ang = (float) (random.nextFloat() * Math.PI * 2);
                float vel = (90f + random.nextFloat() * 300f) * dp;
                adicionar(0, alvoX, alvoY, (float) Math.cos(ang) * vel, (float) Math.sin(ang) * vel,
                        0.3f + random.nextFloat() * 0.4f, (1.5f + random.nextFloat() * 2.5f) * dp,
                        random.nextBoolean() ? Color.rgb(220, 250, 255) : Color.rgb(120, 220, 255));
            }
            for (int i = 0; i < 10; i++) {
                float ang = (float) (random.nextFloat() * Math.PI * 2);
                float vel = (20f + random.nextFloat() * 70f) * dp;
                adicionar(1, alvoX, alvoY, (float) Math.cos(ang) * vel, (float) Math.sin(ang) * vel,
                        0.7f + random.nextFloat() * 0.5f, (20f + random.nextFloat() * 20f) * dp,
                        Color.rgb(60, 150, 230));
            }
            tremer(viewAlvo, 11f * dp, 4f, 420L);
            tremer(viewTela, 3f * dp, 0f, 220L);
        } else {
            // Livro: runas saem do livro rumo à mana do jogador.
            for (int i = 0; i < 9; i++) {
                Particula p = adicionar(3, alvoX + (random.nextFloat() - 0.5f) * tamanho * 0.6f,
                        alvoY - tamanho * 0.15f, 0, 0, 0.75f + i * 0.04f, (11f + random.nextFloat() * 6f) * dp,
                        random.nextBoolean() ? Color.rgb(200, 140, 255) : Color.rgb(140, 230, 255));
                if (p != null) {
                    p.inicioX = p.x;
                    p.inicioY = p.y;
                    p.alvoX = destinoX + (random.nextFloat() - 0.5f) * 30f * dp;
                    p.alvoY = destinoY + (random.nextFloat() - 0.5f) * 30f * dp;
                    p.giro = (random.nextFloat() - 0.5f) * 540f;
                }
            }
        }
        // Livro: a mana entra quando a primeira runa chega ao orbe (ver atualizarEDesenharParticulas).
        if (tipo != Tipo.LIVRO && onImpacto != null) {
            onImpacto.run();
        }
    }

    private boolean efeitoLivroEntregue;

    private void entregarEfeitoLivro() {
        if (efeitoLivroEntregue) return;
        efeitoLivroEntregue = true;
        if (onImpacto != null) onImpacto.run();
    }

    // ---------------------------------------------------------------- Foice

    private void desenharFoice(Canvas canvas, long t) {
        float raio = tamanho * 0.75f;
        // Pivô da foice: acima e à esquerda do alvo; a lâmina varre o alvo num arco.
        float pivoX = alvoX - raio * 0.55f;
        float pivoY = alvoY - raio * 0.55f;
        float angInicio = -40f;
        float angFim = 150f;

        // Aura escura que se forma no alvo antes do golpe.
        if (t < 700) {
            float f = Math.min(1f, t / 300f) * (t < 430 ? 1f : 1f - (t - 430) / 270f);
            int a = (int) (150 * Math.max(0f, f));
            paintNormal.setShader(new RadialGradient(alvoX, alvoY, raio * 0.9f,
                    new int[]{Color.argb(a, 60, 0, 10), Color.argb(a / 2, 20, 0, 5), Color.TRANSPARENT},
                    new float[]{0f, 0.6f, 1f}, Shader.TileMode.CLAMP));
            canvas.drawCircle(alvoX, alvoY, raio * 0.9f, paintNormal);
            paintNormal.setShader(null);
        }

        float angAtual;
        float alphaFoice;
        if (t < 240) {
            float f = t / 240f;
            angAtual = angInicio - 25f * (1f - f);
            alphaFoice = f;
        } else if (t < 470) {
            float f = (t - 240) / 230f;
            float ease = f * f * (3f - 2f * f);
            angAtual = angInicio + (angFim - angInicio) * ease;
            alphaFoice = 1f;
        } else {
            float f = Math.min(1f, (t - 470) / 300f);
            angAtual = angFim + 12f * f;
            alphaFoice = 1f - f;
        }

        // Rastro vermelho do golpe (arco).
        if (t >= 240) {
            float fimRastro = angAtual;
            float fade = t < 470 ? 1f : Math.max(0f, 1f - (t - 470) / 450f);
            float inicioRastro = Math.max(angInicio, fimRastro - 120f);
            float varredura = fimRastro - inicioRastro;
            if (varredura > 1f && fade > 0f) {
                rect.set(pivoX - raio, pivoY - raio, pivoX + raio, pivoY + raio);
                paintLinha.setXfermode(new PorterDuffXfermode(PorterDuff.Mode.ADD));
                for (int camada = 0; camada < 3; camada++) {
                    float largura = (26f - camada * 8f) * dp;
                    int cor = camada == 0 ? Color.argb((int) (90 * fade), 180, 10, 20)
                            : camada == 1 ? Color.argb((int) (170 * fade), 255, 50, 40)
                            : Color.argb((int) (230 * fade), 255, 210, 190);
                    paintLinha.setStrokeWidth(largura);
                    paintLinha.setColor(cor);
                    canvas.drawArc(rect, inicioRastro, varredura, false, paintLinha);
                }
                paintLinha.setXfermode(null);
            }
        }

        if (alphaFoice > 0f) {
            desenharLaminaFoice(canvas, pivoX, pivoY, raio, angAtual, alphaFoice);
        }

        // Corte diagonal que fica marcado no alvo depois do golpe.
        if (t >= 400 && t < 1100) {
            float f = (t - 400) / 700f;
            float abre = Math.min(1f, (t - 400) / 90f);
            float meio = tamanho * 0.55f * abre;
            int a = (int) (255 * (1f - f));
            paintLinha.setXfermode(new PorterDuffXfermode(PorterDuff.Mode.ADD));
            paintLinha.setStrokeWidth(12f * dp * (1f - f * 0.6f));
            paintLinha.setColor(Color.argb((int) (a * 0.6f), 255, 30, 30));
            canvas.drawLine(alvoX - meio, alvoY - meio * 0.8f, alvoX + meio, alvoY + meio * 0.8f, paintLinha);
            paintLinha.setStrokeWidth(4f * dp);
            paintLinha.setColor(Color.argb(a, 255, 235, 225));
            canvas.drawLine(alvoX - meio, alvoY - meio * 0.8f, alvoX + meio, alvoY + meio * 0.8f, paintLinha);
            paintLinha.setXfermode(null);
        }
    }

    /** Lâmina curva escura com fio vermelho, desenhada ao longo do raio no ângulo dado. */
    private void desenharLaminaFoice(Canvas canvas, float pivoX, float pivoY, float raio,
                                     float anguloGraus, float alpha) {
        canvas.save();
        canvas.translate(pivoX, pivoY);
        canvas.rotate(anguloGraus);
        // Cabo (do pivô até a lâmina).
        paintLinha.setStrokeWidth(7f * dp);
        paintLinha.setColor(Color.argb((int) (255 * alpha), 70, 20, 25));
        canvas.drawLine(0, 0, raio * 0.9f, 0, paintLinha);
        paintLinha.setStrokeWidth(3f * dp);
        paintLinha.setColor(Color.argb((int) (255 * alpha), 170, 30, 40));
        canvas.drawLine(raio * 0.15f, 0, raio * 0.85f, 0, paintLinha);

        // Lâmina: crescente saindo da ponta do cabo, curvada no sentido do golpe.
        float px = raio * 0.92f;
        float compr = raio * 0.75f;
        path.reset();
        path.moveTo(px, -6f * dp);
        path.quadTo(px + compr * 0.55f, compr * 0.15f, px + compr * 0.05f, compr * 0.95f);
        path.quadTo(px + compr * 0.28f, compr * 0.2f, px - 4f * dp, 8f * dp);
        path.close();
        paintNormal.setShader(new LinearGradient(px, 0, px + compr * 0.5f, compr,
                new int[]{Color.argb((int) (255 * alpha), 35, 35, 45), Color.argb((int) (255 * alpha), 90, 90, 110)},
                null, Shader.TileMode.CLAMP));
        canvas.drawPath(path, paintNormal);
        paintNormal.setShader(null);

        // Fio vermelho incandescente na borda externa.
        path.reset();
        path.moveTo(px, -6f * dp);
        path.quadTo(px + compr * 0.55f, compr * 0.15f, px + compr * 0.05f, compr * 0.95f);
        paintLinha.setXfermode(new PorterDuffXfermode(PorterDuff.Mode.ADD));
        paintLinha.setStrokeWidth(6f * dp);
        paintLinha.setColor(Color.argb((int) (150 * alpha), 255, 40, 30));
        canvas.drawPath(path, paintLinha);
        paintLinha.setStrokeWidth(2f * dp);
        paintLinha.setColor(Color.argb((int) (255 * alpha), 255, 200, 180));
        canvas.drawPath(path, paintLinha);
        paintLinha.setXfermode(null);
        canvas.restore();
    }

    // ---------------------------------------------------------------- Garra

    private void desenharGarra(Canvas canvas, long t) {
        float meio = tamanho * 0.6f;

        // Névoa gelada se juntando no alvo antes do golpe.
        if (t < 1100) {
            float f = t < 380 ? t / 380f : Math.max(0f, 1f - (t - 380) / 720f);
            int a = (int) (150 * f);
            paintAditivo.setShader(new RadialGradient(alvoX, alvoY, meio * 1.4f,
                    new int[]{Color.argb(a, 110, 200, 255), Color.argb(a / 3, 30, 80, 190), Color.TRANSPARENT},
                    new float[]{0f, 0.55f, 1f}, Shader.TileMode.CLAMP));
            canvas.drawCircle(alvoX, alvoY, meio * 1.4f, paintAditivo);
            paintAditivo.setShader(null);
        }

        // Véu de gelo na carta atingida (por baixo dos rasgos), derretendo no fim.
        if (t >= momentoImpactoMs && viewAlvo != null) {
            float f = Math.min(1f, (t - momentoImpactoMs) / 140f)
                    * Math.max(0f, 1f - Math.max(0f, t - 950f) / 450f);
            if (f > 0f) {
                float w = viewAlvo.getWidth() * viewAlvo.getScaleX() * 0.5f;
                float h = viewAlvo.getHeight() * viewAlvo.getScaleY() * 0.5f;
                rect.set(alvoX - w, alvoY - h, alvoX + w, alvoY + h);
                paintAditivo.setShader(new LinearGradient(rect.left, rect.top, rect.right, rect.bottom,
                        new int[]{Color.argb((int) (55 * f), 170, 230, 255), Color.argb((int) (15 * f), 60, 140, 230),
                                Color.argb((int) (45 * f), 150, 220, 255)},
                        new float[]{0f, 0.5f, 1f}, Shader.TileMode.CLAMP));
                canvas.drawRect(rect, paintAditivo);
                paintAditivo.setShader(null);
                for (int i = 0; i < 7; i++) {
                    float cx = rect.left + rect.width() * ((i * 0.37f + 0.1f) % 1f);
                    float cy = i % 2 == 0 ? rect.bottom - 4f * dp : rect.top + 4f * dp;
                    desenharCristal(canvas, cx, cy, (9f + 4f * (i % 3)) * dp * f, 20f * i - 30f,
                            Color.argb((int) (220 * f), 200, 240, 255));
                }
            }
        }

        // A mão da arte da carta, animada por malha: abre os dedos, varre a carta na diagonal
        // fechando as garras, e cada rasgo é o caminho real de uma ponta de garra.
        Bitmap sprite = spriteGarra;
        if (sprite != null) {
            float escalaTela = tamanho * 1.55f / sprite.getWidth();
            float cos = (float) Math.cos(Math.toRadians(-35)), sin = (float) Math.sin(Math.toRadians(-35));
            float dirX = -cos, dirY = -sin;                    // direção do golpe na tela (baixo-esquerda)
            float limite = tamanho * 0.72f;                    // rasgo só por cima da carta (e um pouco além)

            // Rasgos: amostra a trajetória de cada ponta durante a varredura.
            if (t >= GARRA_VARRE_INI) {
                float fade = t < 880 ? 1f : Math.max(0f, 1f - (t - 880) / 520f);
                long fim = Math.min(t, GARRA_VARRE_FIM);
                for (int g = 0; g < PONTAS_GARRA.length / 2 && fade > 0f; g++) {
                    int n = 0;
                    for (long s = GARRA_VARRE_INI; s <= fim && n < rasgoX.length; s += 5) {
                        estadoMao(s, escalaTela);
                        assetParaTela(PONTAS_GARRA[g * 2], PONTAS_GARRA[g * 2 + 1], escalaTela, pontoTmp);
                        float proj = (pontoTmp[0] - alvoX) * dirX + (pontoTmp[1] - alvoY) * dirY;
                        if (Math.abs(proj) <= limite) {
                            rasgoX[n] = pontoTmp[0];
                            rasgoY[n] = pontoTmp[1];
                            n++;
                        }
                    }
                    float largura = (g == 1 || g == 2 ? 10f : 8f) * dp;
                    desenharRasgoTrilha(canvas, rasgoX, rasgoY, n, largura * (0.75f + 0.25f * fade), fade);
                }
            }

            // Rastro fantasma durante a varredura.
            if (t >= GARRA_VARRE_INI && t < GARRA_VARRE_FIM + 80) {
                for (int k = 2; k >= 1; k--) {
                    estadoMao(t - k * 30L, escalaTela);
                    desenharMaoMalha(canvas, sprite, 0f, escalaTela, 0, (int) (maoAlpha * (k == 1 ? 90 : 45)));
                }
            }
            estadoMao(t, escalaTela);
            if (maoAlpha > 0f) {
                Bitmap brilho = spriteGarraBrilho;
                if (brilho != null) {
                    desenharMaoMalha(canvas, brilho, BRILHO_PAD, escalaTela, 0, (int) (200 * maoAlpha));
                }
                desenharMaoMalha(canvas, sprite, 0f, escalaTela, (int) (175 * maoAlpha), (int) (235 * maoAlpha));
            }
        }

        // Clarão no instante do golpe.
        if (t >= momentoImpactoMs && t < momentoImpactoMs + 200) {
            float f = 1f - (t - momentoImpactoMs) / 200f;
            paintAditivo.setShader(new RadialGradient(alvoX, alvoY, meio * 1.2f,
                    new int[]{Color.argb((int) (130 * f), 230, 250, 255), Color.argb((int) (40 * f), 100, 200, 255), Color.TRANSPARENT},
                    new float[]{0f, 0.35f, 1f}, Shader.TileMode.CLAMP));
            canvas.drawCircle(alvoX, alvoY, meio * 1.2f, paintAditivo);
            paintAditivo.setShader(null);
        }

        // Fiapos de névoa saindo dos rasgos.
        if (t > momentoImpactoMs && t < 1000 && random.nextFloat() < 0.5f) {
            float s = random.nextFloat();
            adicionar(1, alvoX + meio * (0.7f - 1.4f * s), alvoY + meio * (-0.8f + 1.6f * s),
                    (random.nextFloat() - 0.5f) * 30f * dp, -(20f + random.nextFloat() * 40f) * dp,
                    0.5f + random.nextFloat() * 0.4f, (10f + random.nextFloat() * 10f) * dp,
                    Color.rgb(120, 210, 255));
        }
    }

    // ---- Garra animada por malha ----
    private static final long GARRA_VARRE_INI = 260L;
    private static final long GARRA_VARRE_FIM = 560L;   // impacto no meio da varredura (410 ms)
    /** Pontas das 4 garras da esquerda em lufor_a.png (465x677), de cima para baixo. */
    private static final float[] PONTAS_GARRA = {183, 196, 128, 254, 132, 337, 151, 417};
    private static final float K_SPRITE = 420f / 450f;  // px do sprite por px da arte
    private static final float CENTRO_ARTE_X = 231f, CENTRO_ARTE_Y = 240f;
    private static final float PALMA_X = 262f, PALMA_Y = 250f;
    private static final int MALHA_W = 12, MALHA_H = 10;
    private final float[] malha = new float[(MALHA_W + 1) * (MALHA_H + 1) * 2];
    private final float[] pontoTmp = new float[2];
    private final float[] rasgoX = new float[80];
    private final float[] rasgoY = new float[80];
    private float maoX, maoY, maoRot, maoCurva, maoAlpha;

    /** Pose da mão no instante t: posição, giro, abertura dos dedos (-1 aberta, 1 fechada) e alpha. */
    private void estadoMao(long t, float escalaTela) {
        float uc = 83f * K_SPRITE * escalaTela;    // centro da mão atrás das pontas
        float v0 = -60f * K_SPRITE * escalaTela;
        float d = tamanho * 1.2f, recuo = tamanho * 0.22f;
        float u;
        if (t < GARRA_VARRE_INI) {
            float f = Math.max(0f, t) / GARRA_VARRE_INI;
            float e = f * f * (3f - 2f * f);
            u = uc + d + recuo * e;
            maoCurva = -0.7f * e;
            maoRot = -35f - 7f * e;
            maoAlpha = Math.min(1f, t / 140f);
        } else if (t < GARRA_VARRE_FIM) {
            float f = (t - GARRA_VARRE_INI) / (float) (GARRA_VARRE_FIM - GARRA_VARRE_INI);
            float e = f < 0.5f ? 4f * f * f * f : 1f - (float) Math.pow(-2f * f + 2f, 3) / 2f;
            u = uc + d + recuo - (2f * d + recuo) * e;
            maoCurva = -0.7f + 1.7f * e;
            maoRot = -42f + 16f * e;
            maoAlpha = 1f;
        } else {
            float f = Math.min(1f, (t - GARRA_VARRE_FIM) / 320f);
            u = uc - d - tamanho * 0.3f * (1f - (1f - f) * (1f - f));
            maoCurva = 1f;
            maoRot = -26f + 4f * f;
            maoAlpha = 1f - f;
        }
        float c = (float) Math.cos(Math.toRadians(-35)), s = (float) Math.sin(Math.toRadians(-35));
        maoX = alvoX + u * c - v0 * s;
        maoY = alvoY + u * s + v0 * c;
    }

    /** Ponto da arte (465x677) → tela, com os dedos abrindo/fechando em volta da palma. */
    private void assetParaTela(float ax, float ay, float escalaTela, float[] out) {
        float dx = ax - PALMA_X, dy = ay - PALMA_Y;
        float r = (float) Math.hypot(dx, dy);
        float w = Math.max(0f, Math.min(1f, (r - 50f) / 190f));
        w = w * w * (3f - 2f * w);
        float fator = maoCurva > 0f ? -0.24f * maoCurva * w : -0.15f * maoCurva * w;
        // Ao fechar, os dedos também giram um pouco em volta da palma (como quem agarra).
        float giro = (float) Math.toRadians(-9f * Math.max(0f, maoCurva) * w);
        float gx = dx * (float) Math.cos(giro) - dy * (float) Math.sin(giro);
        float gy = dx * (float) Math.sin(giro) + dy * (float) Math.cos(giro);
        ax = PALMA_X + gx * (1f + fator);
        ay = PALMA_Y + gy * (1f + fator);
        float lx = (ax - CENTRO_ARTE_X) * K_SPRITE * escalaTela;
        float ly = (ay - CENTRO_ARTE_Y) * K_SPRITE * escalaTela;
        float c = (float) Math.cos(Math.toRadians(maoRot)), s = (float) Math.sin(Math.toRadians(maoRot));
        out[0] = maoX + lx * c - ly * s;
        out[1] = maoY + lx * s + ly * c;
    }

    /** Desenha um bitmap da mão (sprite ou halo, com {@code pad} px de folga) deformado pela malha. */
    private void desenharMaoMalha(Canvas canvas, Bitmap bmp, float pad, float escalaTela, int alphaNormal, int alphaAdd) {
        int i = 0;
        for (int y = 0; y <= MALHA_H; y++) {
            for (int x = 0; x <= MALHA_W; x++) {
                float bx = x * bmp.getWidth() / (float) MALHA_W - pad;
                float by = y * bmp.getHeight() / (float) MALHA_H - pad;
                assetParaTela(bx / K_SPRITE + 6f, by / K_SPRITE + 52f, escalaTela, pontoTmp);
                malha[i++] = pontoTmp[0];
                malha[i++] = pontoTmp[1];
            }
        }
        if (alphaNormal > 0) {
            paintSprite.setXfermode(null);
            paintSprite.setAlpha(Math.min(255, alphaNormal));
            canvas.drawBitmapMesh(bmp, MALHA_W, MALHA_H, malha, 0, null, 0, paintSprite);
        }
        if (alphaAdd > 0) {
            paintSprite.setXfermode(new PorterDuffXfermode(PorterDuff.Mode.ADD));
            paintSprite.setAlpha(Math.min(255, alphaAdd));
            canvas.drawBitmapMesh(bmp, MALHA_W, MALHA_H, malha, 0, null, 0, paintSprite);
            paintSprite.setXfermode(null);
        }
        paintSprite.setAlpha(255);
    }

    /**
     * Rasgo ao longo da trilha de uma ponta de garra: afilado nas duas pontas, mais largo no primeiro
     * terço. Camadas: brilho azul, borda gelada clara e fenda escura no meio.
     */
    private void desenharRasgoTrilha(Canvas canvas, float[] xs, float[] ys, int n, float largura, float alpha) {
        if (n < 3 || alpha <= 0f) {
            return;
        }
        float total = 0f;
        for (int k = 1; k < n; k++) total += (float) Math.hypot(xs[k] - xs[k - 1], ys[k] - ys[k - 1]);
        if (total < 2f * dp) {
            return;
        }
        float[][] camadas = {{2.6f, 80f, 40f, 130f, 255f, 1f}, {1.25f, 230f, 170f, 235f, 255f, 1f},
                {0.95f, 255f, 235f, 250f, 255f, 1f}, {0.5f, 235f, 8f, 18f, 40f, 0f}};
        for (float[] c : camadas) {
            path.reset();
            for (int lado = 0; lado < 2; lado++) {
                float acum = 0f;
                float[] dist = new float[n];
                for (int k = 1; k < n; k++) {
                    acum += (float) Math.hypot(xs[k] - xs[k - 1], ys[k] - ys[k - 1]);
                    dist[k] = acum;
                }
                for (int q = 0; q < n; q++) {
                    int k = lado == 0 ? q : n - 1 - q;
                    int k0 = Math.max(0, k - 1), k1 = Math.min(n - 1, k + 1);
                    float tx = xs[k1] - xs[k0], ty = ys[k1] - ys[k0];
                    float tl = (float) Math.hypot(tx, ty);
                    if (tl <= 0f) tl = 1f;
                    float nx = -ty / tl, ny = tx / tl;
                    float fr = dist[k] / total;
                    float perfil = (float) Math.pow(Math.sin(Math.PI * Math.pow(fr, 0.75)), 0.7) * largura * c[0] * 0.5f;
                    float sinal = lado == 0 ? 1f : -1f;
                    float qx = xs[k] + nx * perfil * sinal, qy = ys[k] + ny * perfil * sinal;
                    if (lado == 0 && q == 0) path.moveTo(qx, qy); else path.lineTo(qx, qy);
                }
            }
            path.close();
            Paint paint = c[5] > 0f ? paintAditivo : paintNormal;
            paint.setColor(Color.argb((int) (c[1] * alpha), (int) c[2], (int) c[3], (int) c[4]));
            canvas.drawPath(path, paint);
        }
    }

    private static Bitmap spriteGarra;
    private static Bitmap spriteGarraBrilho;
    private static final int BRILHO_PAD = 28;

    /** Contorno da mão de Lufor em lufor_a.png (465x677): pares x,y, do dedo de cima em sentido horário. */
    private static final float[] CONTORNO_GARRA = {
            108, 105, 118, 78, 140, 62, 165, 62, 188, 75, 210, 92, 250, 106, 300, 126,
            350, 146, 395, 160, 425, 172, 442, 190, 446, 215, 440, 245, 430, 275, 420, 300,
            412, 295, 405, 265, 395, 240, 380, 232, 355, 255, 320, 290, 270, 330, 220, 365,
            180, 395, 155, 418, 120, 414, 85, 405, 55, 392, 32, 375, 24, 350, 20, 320,
            16, 290, 18, 260, 14, 235, 20, 205, 35, 180, 60, 163, 90, 155, 104, 140,
    };

    /** Recorta a mão com garras da arte da carta (lufor_a.png, 465x677) com borda suave, uma vez só. */
    private static synchronized void carregarSpriteGarra(Context context) {
        if (spriteGarra != null) {
            return;
        }
        try {
            BitmapFactory.Options opcoes = new BitmapFactory.Options();
            opcoes.inScaled = false;
            Bitmap arte = BitmapFactory.decodeResource(context.getResources(), R.drawable.carta_lufor_a, opcoes);
            if (arte == null) {
                return;
            }
            float sx = arte.getWidth() / 465f;
            float sy = arte.getHeight() / 677f;
            // Caixa da mão na arte (coordenadas da arte 465x677), com folga para o esfumado.
            float bx0 = 6f, by0 = 52f, bx1 = 456f, by1 = 428f;
            Rect src = new Rect((int) (bx0 * sx), (int) (by0 * sy), (int) (bx1 * sx), (int) (by1 * sy));
            int w = 420;
            float k = w / (bx1 - bx0);
            int h = Math.round((by1 - by0) * k);
            Bitmap sprite = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888);
            Canvas c = new Canvas(sprite);
            // Recorte no contorno da mão e das garras (traçado sobre a arte), com borda levemente esfumada:
            // primeiro a silhueta opaca, depois a arte só onde ela existe (SRC_IN).
            Path contorno = new Path();
            for (int i = 0; i < CONTORNO_GARRA.length; i += 2) {
                float x = (CONTORNO_GARRA[i] - bx0) * k;
                float y = (CONTORNO_GARRA[i + 1] - by0) * k;
                if (i == 0) {
                    contorno.moveTo(x, y);
                } else {
                    contorno.lineTo(x, y);
                }
            }
            contorno.close();
            Paint pm = new Paint(Paint.ANTI_ALIAS_FLAG);
            pm.setColor(Color.WHITE);
            pm.setMaskFilter(new BlurMaskFilter(3.5f, BlurMaskFilter.Blur.NORMAL));
            c.drawPath(contorno, pm);
            Paint p = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG);
            p.setXfermode(new PorterDuffXfermode(PorterDuff.Mode.SRC_IN));
            c.drawBitmap(arte, src, new Rect(0, 0, w, h), p);
            // Halo gelado com o mesmo contorno, esfumado, para desenhar atrás da mão.
            Bitmap brilho = Bitmap.createBitmap(w + 2 * BRILHO_PAD, h + 2 * BRILHO_PAD, Bitmap.Config.ARGB_8888);
            Paint pb = new Paint(Paint.ANTI_ALIAS_FLAG);
            pb.setColor(Color.rgb(70, 175, 255));
            pb.setMaskFilter(new BlurMaskFilter(14f, BlurMaskFilter.Blur.NORMAL));
            Canvas cb = new Canvas(brilho);
            cb.translate(BRILHO_PAD, BRILHO_PAD);
            cb.drawPath(contorno, pb);
            spriteGarraBrilho = brilho;
            arte.recycle();
            spriteGarra = sprite;
        } catch (OutOfMemoryError | RuntimeException ignored) {
            spriteGarra = null;
        }
    }

    private void desenharCristal(Canvas canvas, float x, float y, float r, float rotacao, int cor) {
        canvas.save();
        canvas.translate(x, y);
        canvas.rotate(rotacao);
        path.reset();
        path.moveTo(0, -r);
        path.lineTo(r * 0.38f, 0);
        path.lineTo(0, r);
        path.lineTo(-r * 0.38f, 0);
        path.close();
        paintNormal.setColor(cor);
        canvas.drawPath(path, paintNormal);
        paintLinha.setStrokeWidth(1.2f * dp);
        paintLinha.setColor(Color.argb(Color.alpha(cor), 255, 255, 255));
        canvas.drawLine(0, -r * 0.8f, 0, r * 0.8f, paintLinha);
        canvas.restore();
    }

    // ---------------------------------------------------------------- Livro

    private void desenharLivro(Canvas canvas, long t) {
        float escala;
        float alpha;
        if (t < 260) {
            float f = t / 260f;
            escala = 0.4f + 0.7f * f - 0.1f * f * f;
            alpha = f;
        } else if (t < 1100) {
            escala = 1f;
            alpha = 1f;
        } else {
            float f = Math.min(1f, (t - 1100) / 350f);
            escala = 1f - 0.2f * f;
            alpha = 1f - f;
        }
        // Abertura: a arte começa "fechada" (achatada na horizontal) e se abre.
        float abertura = t < 200 ? 0f : Math.min(1f, (t - 200) / 380f);
        abertura = abertura * abertura * (3f - 2f * abertura);

        float cx = alvoX;
        float cy = alvoY + (float) Math.sin(t / 220.0) * 4f * dp;

        // Aura roxa atrás do livro, pulsando.
        float brilho = (0.35f + 0.65f * abertura) * alpha;
        if (brilho > 0f) {
            float r = tamanho * (1.05f + 0.08f * (float) Math.sin(t / 120.0));
            paintAditivo.setShader(new RadialGradient(cx, cy, r,
                    new int[]{Color.argb((int) (190 * brilho), 190, 110, 255), Color.argb((int) (70 * brilho), 90, 30, 180), Color.TRANSPARENT},
                    new float[]{0f, 0.5f, 1f}, Shader.TileMode.CLAMP));
            canvas.drawCircle(cx, cy, r, paintAditivo);
            paintAditivo.setShader(null);
        }

        // Arte da carta (o livro recortado de livro.png).
        Bitmap sprite = spriteLivro;
        if (sprite != null) {
            float largura = tamanho * 1.35f * escala;
            float altura = largura * sprite.getHeight() / sprite.getWidth();
            float larguraAberta = largura * (0.12f + 0.88f * abertura);
            rect.set(cx - larguraAberta / 2f, cy - altura / 2f, cx + larguraAberta / 2f, cy + altura / 2f);
            paintSprite.setAlpha((int) (255 * alpha));
            canvas.drawBitmap(sprite, null, rect, paintSprite);

            // Brilho nas páginas quando o livro termina de abrir.
            if (abertura > 0.6f) {
                float fa = (abertura - 0.6f) / 0.4f * alpha * (0.75f + 0.25f * (float) Math.sin(t / 90.0));
                float rp = largura * 0.32f;
                paintAditivo.setShader(new RadialGradient(cx, cy - altura * 0.05f, rp,
                        new int[]{Color.argb((int) (150 * fa), 255, 240, 200), Color.argb((int) (60 * fa), 200, 140, 255), Color.TRANSPARENT},
                        new float[]{0f, 0.5f, 1f}, Shader.TileMode.CLAMP));
                canvas.drawCircle(cx, cy - altura * 0.05f, rp, paintAditivo);
                paintAditivo.setShader(null);
            }
        }

        // Fumaça mágica subindo das páginas (como na arte da carta).
        if (abertura > 0.3f && t < 1100 && random.nextFloat() < 0.6f) {
            float largura = tamanho * 1.35f;
            adicionar(1, cx + (random.nextFloat() - 0.5f) * largura * 0.35f, cy - largura * 0.2f,
                    (random.nextFloat() - 0.5f) * 30f * dp, -(50f + random.nextFloat() * 60f) * dp,
                    0.6f + random.nextFloat() * 0.4f, (8f + random.nextFloat() * 10f) * dp,
                    random.nextBoolean() ? Color.rgb(150, 255, 190) : Color.rgb(190, 140, 255));
        }
    }

    private static Bitmap spriteLivro;

    /**
     * Recorta o livro da arte da carta (livro.png, 465x677) numa elipse com borda suave,
     * uma vez só, para desenhar como sprite (mesma ideia do núcleo da Bola de Fogo).
     */
    private static synchronized void carregarSpriteLivro(Context context) {
        if (spriteLivro != null) {
            return;
        }
        try {
            BitmapFactory.Options opcoes = new BitmapFactory.Options();
            opcoes.inScaled = false;
            Bitmap arte = BitmapFactory.decodeResource(context.getResources(), R.drawable.carta_livro, opcoes);
            if (arte == null) {
                return;
            }
            float sx = arte.getWidth() / 465f;
            float sy = arte.getHeight() / 677f;
            // Região do livro na arte original (inclui um pouco da fumaça de cima).
            Rect src = new Rect((int) (22 * sx), (int) (95 * sy), (int) (443 * sx), (int) (480 * sy));
            int w = 420;
            int h = Math.round(w * src.height() / (float) src.width());
            Bitmap sprite = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888);
            Canvas c = new Canvas(sprite);
            Paint p = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG);
            c.drawBitmap(arte, src, new Rect(0, 0, w, h), p);
            // Máscara elíptica: opaca no centro, some na borda (o fundo roxo da carta se dissolve).
            Paint mascara = new Paint(Paint.ANTI_ALIAS_FLAG);
            RadialGradient grad = new RadialGradient(0f, 0f, 1f,
                    new int[]{Color.BLACK, Color.BLACK, Color.TRANSPARENT},
                    new float[]{0f, 0.72f, 1f}, Shader.TileMode.CLAMP);
            Matrix m = new Matrix();
            m.setScale(w / 2f, h / 2f);
            m.postTranslate(w / 2f, h / 2f);
            grad.setLocalMatrix(m);
            mascara.setShader(grad);
            mascara.setXfermode(new PorterDuffXfermode(PorterDuff.Mode.DST_IN));
            c.drawRect(0, 0, w, h, mascara);
            arte.recycle();
            spriteLivro = sprite;
        } catch (OutOfMemoryError | RuntimeException ignored) {
            spriteLivro = null;
        }
    }

    @Override
    protected void onDetachedFromWindow() {
        super.onDetachedFromWindow();
        // Garante que o fluxo do jogo continue mesmo se a view sair antes do fim.
        if (!finalizado) {
            finalizado = true;
            if (!impactoEntregue) {
                impactoEntregue = true;
                if (tipo != Tipo.LIVRO && onImpacto != null) {
                    onImpacto.run();
                }
            }
            if (tipo == Tipo.LIVRO) {
                entregarEfeitoLivro();
            }
            if (onFim != null) {
                onFim.run();
            }
        }
    }

    // ---------------------------------------------------------------- Partículas

    private Particula adicionar(int tipoP, float x, float y, float vx, float vy, float vida,
                                float tamanhoP, int cor) {
        if (particulas.size() >= MAX_PARTICULAS) {
            return null;
        }
        Particula p = new Particula();
        p.tipo = tipoP;
        p.x = x;
        p.y = y;
        p.vx = vx;
        p.vy = vy;
        p.vida = vida;
        p.vidaMax = vida;
        p.tamanho = tamanhoP;
        p.cor = cor;
        p.arrasto = tipoP == 1 ? 1.5f : 3f;
        p.rotacao = random.nextFloat() * 360f;
        particulas.add(p);
        return p;
    }

    private void atualizarEDesenharParticulas(Canvas canvas, float dt) {
        for (int i = particulas.size() - 1; i >= 0; i--) {
            Particula p = particulas.get(i);
            p.vida -= dt;
            if (p.vida <= 0f) {
                particulas.remove(i);
                if (p.tipo == 3) {
                    entregarEfeitoLivro();
                }
                continue;
            }
            float f = p.vida / p.vidaMax; // 1 -> 0
            p.rotacao += p.giro * dt;

            if (p.tipo == 3) {
                // Runa: arco até o destino, acelerando.
                float prog = 1f - f;
                float e = 1f - (1f - prog) * (1f - prog);
                float meioX = (p.inicioX + p.alvoX) / 2f + (p.inicioX - alvoX) * 1.4f;
                float meioY = Math.min(p.inicioY, p.alvoY) - tamanho * 0.5f;
                float u = 1f - e;
                p.x = u * u * p.inicioX + 2 * u * e * meioX + e * e * p.alvoX;
                p.y = u * u * p.inicioY + 2 * u * e * meioY + e * e * p.alvoY;
                desenharRuna(canvas, p, Math.min(1f, f * 8f));
                continue;
            }

            float amort = (float) Math.exp(-p.arrasto * dt);
            p.vx *= amort;
            p.vy *= amort;
            if (p.tipo == 2) {
                p.vy += 260f * dp * dt;
            }
            p.x += p.vx * dt;
            p.y += p.vy * dt;

            if (p.tipo == 0) {
                paintAditivo.setColor(comAlpha(p.cor, (int) (255 * f)));
                canvas.drawCircle(p.x, p.y, p.tamanho * (0.4f + 0.6f * f), paintAditivo);
            } else if (p.tipo == 1) {
                float r = p.tamanho * (1.6f - 0.6f * f);
                boolean escura = Color.red(p.cor) < 80;
                Paint paint = escura ? paintNormal : paintAditivo;
                paint.setShader(new RadialGradient(p.x, p.y, r,
                        new int[]{comAlpha(p.cor, (int) ((escura ? 140 : 110) * f)), Color.TRANSPARENT},
                        null, Shader.TileMode.CLAMP));
                canvas.drawCircle(p.x, p.y, r, paint);
                paint.setShader(null);
            } else {
                desenharCristal(canvas, p.x, p.y, p.tamanho, p.rotacao, comAlpha(p.cor, (int) (255 * f)));
            }
        }
    }

    private void desenharRuna(Canvas canvas, Particula p, float alpha) {
        float r = p.tamanho;
        paintAditivo.setShader(new RadialGradient(p.x, p.y, r * 1.8f,
                new int[]{comAlpha(p.cor, (int) (170 * alpha)), Color.TRANSPARENT}, null, Shader.TileMode.CLAMP));
        canvas.drawCircle(p.x, p.y, r * 1.8f, paintAditivo);
        paintAditivo.setShader(null);
        canvas.save();
        canvas.translate(p.x, p.y);
        canvas.rotate(p.rotacao);
        paintLinha.setStrokeWidth(2f * dp);
        paintLinha.setColor(Color.argb((int) (255 * alpha), 250, 240, 255));
        canvas.drawCircle(0, 0, r * 0.75f, paintLinha);
        canvas.drawLine(0, -r * 0.75f, 0, r * 0.75f, paintLinha);
        canvas.drawLine(-r * 0.5f, -r * 0.2f, r * 0.5f, r * 0.35f, paintLinha);
        canvas.restore();
    }

    private void tremer(View view, float amplitude, float rotacaoMax, long duracao) {
        if (view == null) {
            return;
        }
        PropertyValuesHolder tx = PropertyValuesHolder.ofFloat(View.TRANSLATION_X,
                0f, -amplitude, amplitude * 0.8f, -amplitude * 0.5f, amplitude * 0.3f, 0f);
        ObjectAnimator animador;
        if (rotacaoMax != 0f) {
            float rot0 = view.getRotation();
            PropertyValuesHolder rot = PropertyValuesHolder.ofFloat(View.ROTATION,
                    rot0, rot0 - rotacaoMax, rot0 + rotacaoMax * 0.6f, rot0);
            animador = ObjectAnimator.ofPropertyValuesHolder(view, tx, rot);
        } else {
            animador = ObjectAnimator.ofPropertyValuesHolder(view, tx);
        }
        animador.setDuration(duracao);
        animador.start();
    }

    private void encerrar() {
        if (finalizado) {
            return;
        }
        finalizado = true;
        if (!impactoEntregue) {
            impactoEntregue = true;
            if (tipo != Tipo.LIVRO && onImpacto != null) {
                onImpacto.run();
            }
        }
        if (tipo == Tipo.LIVRO) {
            entregarEfeitoLivro();
        }
        post(() -> {
            ViewGroup pai = (ViewGroup) getParent();
            if (pai != null) {
                pai.removeView(this);
            }
            if (onFim != null) {
                onFim.run();
            }
        });
    }

    private static int comAlpha(int cor, int alpha) {
        return Color.argb(Math.max(0, Math.min(255, alpha)), Color.red(cor), Color.green(cor), Color.blue(cor));
    }
}
