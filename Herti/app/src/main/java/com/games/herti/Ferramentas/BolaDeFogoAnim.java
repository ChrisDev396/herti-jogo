package com.games.herti.Ferramentas;

import android.animation.ObjectAnimator;
import android.animation.PropertyValuesHolder;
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
import android.graphics.Rect;
import android.graphics.RectF;
import android.graphics.Shader;
import android.os.SystemClock;
import android.view.View;
import android.view.ViewGroup;
import android.view.animation.OvershootInterpolator;

import com.games.herti.R;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/**
 * Efeito da carta Bola de Fogo: carga na origem, voo em arco com a arte
 * {@code bola_fogo} como núcleo, cauda de chamas, partículas (brasas, faíscas
 * e fumaça), explosão no impacto (clarão, onda de choque, estilhaços) e
 * tremida da carta alvo e da tela.
 *
 * View de overlay sem toque, adicionada ao container principal cobrindo tudo.
 * Coordenadas no espaço local desta view.
 */
public class BolaDeFogoAnim extends View {

    private static final long DURACAO_CARGA_MS = 170L;
    private static final long DURACAO_VOO_MS = 540L;
    private static final long DURACAO_MAX_POS_IMPACTO_MS = 1300L;
    private static final int MAX_PARTICULAS = 420;

    private static final int TIPO_BRASA = 0;
    private static final int TIPO_FAISCA = 1;
    private static final int TIPO_FUMACA = 2;

    private static Bitmap spriteNucleo;

    private final float dp;
    private final Random random = new Random();
    private final List<Particula> particulas = new ArrayList<>();
    private final Paint paintAditivo = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint paintNormal = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint paintSprite = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG);
    private final Paint paintLinha = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Path pathTmp = new Path();
    private final RectF rectTmp = new RectF();
    private final Rect rectSrc = new Rect();

    private final float origemX;
    private final float origemY;
    private final float alvoX;
    private final float alvoY;
    private final float controleX;
    private final float controleY;
    private final float raioBola;
    private final float raioImpacto;
    private final View viewAlvo;
    private final View viewTela;
    private final Runnable onImpacto;
    private final Runnable onFim;

    private long inicioMs = -1L;
    private long ultimoFrameMs;
    private long impactoMs = -1L;
    private float bolaX;
    private float bolaY;
    private float direcaoX = 0f;
    private float direcaoY = -1f;
    private float rotacaoNucleo;
    private boolean finalizado;
    private boolean impactoEntregue;
    private final float[] historicoX = new float[10];
    private final float[] historicoY = new float[10];
    private int historicoQtd;

    private static final class Particula {
        int tipo;
        float x, y, vx, vy;
        float vida, vidaMax;
        float tamanho;
        float arrasto;
        float gravidade;
        float rotacao;
    }

    /**
     * @param viewAlvo  view da carta alvo (para tremida), pode ser null
     * @param viewTela  container a tremer levemente no impacto, pode ser null
     * @param tamanhoAlvo largura da carta alvo em px (escala o impacto)
     */
    public BolaDeFogoAnim(Context context, float origemX, float origemY, float alvoX, float alvoY,
                          float tamanhoAlvo, View viewAlvo, View viewTela,
                          Runnable onImpacto, Runnable onFim) {
        super(context);
        this.dp = context.getResources().getDisplayMetrics().density;
        this.origemX = origemX;
        this.origemY = origemY;
        this.alvoX = alvoX;
        this.alvoY = alvoY;
        this.viewAlvo = viewAlvo;
        this.viewTela = viewTela;
        this.onImpacto = onImpacto;
        this.onFim = onFim;
        this.raioBola = 38f * dp;
        this.raioImpacto = Math.max(70f * dp, tamanhoAlvo * 0.95f);

        // Mesma regra da flecha de mira (MiraFlechaView): o lado do arco depende
        // da posição da carta na mão. Carta no centro -> voo reto; carta à
        // direita -> arco abre para a direita; à esquerda -> espelhado.
        float dx = alvoX - origemX;
        float dy = alvoY - origemY;
        float dist = Math.max(1f, (float) Math.hypot(dx, dy));
        float larguraTela = context.getResources().getDisplayMetrics().widthPixels;
        float fatorLado = (origemX - larguraTela / 2f) / (larguraTela * 0.28f);
        fatorLado = Math.max(-1f, Math.min(1f, fatorLado));
        float curva = Math.min(dist * 0.32f, 130f * dp) * fatorLado;
        this.controleX = (origemX + alvoX) / 2f + curva;
        this.controleY = (origemY + alvoY) / 2f;

        bolaX = origemX;
        bolaY = origemY;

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
        paintLinha.setXfermode(new PorterDuffXfermode(PorterDuff.Mode.ADD));

        carregarSprite(context);
    }

    /**
     * Recorta o núcleo da arte (a esfera de magma) num círculo com borda suave,
     * uma vez só, para desenhar como sprite.
     */
    private static synchronized void carregarSprite(Context context) {
        if (spriteNucleo != null) {
            return;
        }
        try {
            BitmapFactory.Options opcoes = new BitmapFactory.Options();
            opcoes.inScaled = false;
            Bitmap arte = BitmapFactory.decodeResource(context.getResources(), R.drawable.carta_bola_fogo, opcoes);
            if (arte == null) {
                return;
            }
            // Centro e raio do núcleo na arte original (465x677).
            float cx = arte.getWidth() * (190f / 465f);
            float cy = arte.getHeight() * (420f / 677f);
            float r = arte.getWidth() * (178f / 465f);
            int tam = 256;
            Bitmap sprite = Bitmap.createBitmap(tam, tam, Bitmap.Config.ARGB_8888);
            Canvas c = new Canvas(sprite);
            Paint p = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG);
            Rect src = new Rect((int) (cx - r), (int) (cy - r), (int) (cx + r), (int) (cy + r));
            c.drawBitmap(arte, src, new Rect(0, 0, tam, tam), p);
            // Máscara radial: opaco no centro, some na borda.
            Paint mascara = new Paint(Paint.ANTI_ALIAS_FLAG);
            mascara.setShader(new RadialGradient(tam / 2f, tam / 2f, tam / 2f,
                    new int[]{Color.BLACK, Color.BLACK, Color.TRANSPARENT},
                    new float[]{0f, 0.62f, 1f}, Shader.TileMode.CLAMP));
            mascara.setXfermode(new PorterDuffXfermode(PorterDuff.Mode.DST_IN));
            c.drawRect(0, 0, tam, tam, mascara);
            arte.recycle();
            spriteNucleo = sprite;
        } catch (OutOfMemoryError | RuntimeException ignored) {
            spriteNucleo = null;
        }
    }

    @Override
    protected void onDetachedFromWindow() {
        super.onDetachedFromWindow();
        // Garante que o fluxo do jogo continue mesmo se a view sair antes do fim.
        if (!impactoEntregue) {
            impactoEntregue = true;
            impactoMs = 0L;
            if (onImpacto != null) {
                onImpacto.run();
            }
        }
        if (!finalizado) {
            finalizado = true;
            if (onFim != null) {
                onFim.run();
            }
        }
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        long agora = RelogioAnim.agora();
        if (inicioMs < 0L) {
            inicioMs = agora;
            ultimoFrameMs = agora;
        }
        float dt = Math.min(0.05f, (agora - ultimoFrameMs) / 1000f);
        ultimoFrameMs = agora;
        long decorrido = agora - inicioMs;

        boolean voando = impactoMs < 0L;
        if (voando) {
            atualizarBola(decorrido, dt);
        }
        atualizarParticulas(dt);

        // Ordem de camadas: fumaça (normal) -> cauda/brasas (aditivo) -> núcleo -> impacto.
        desenharParticulas(canvas, TIPO_FUMACA);
        if (voando) {
            desenharCauda(canvas, decorrido);
        }
        desenharParticulas(canvas, TIPO_BRASA);
        desenharParticulas(canvas, TIPO_FAISCA);
        if (voando) {
            desenharNucleo(canvas, decorrido);
        } else {
            desenharImpacto(canvas, agora - impactoMs);
        }

        if (!voando && (agora - impactoMs > DURACAO_MAX_POS_IMPACTO_MS
                || (agora - impactoMs > 450L && particulas.isEmpty()))) {
            encerrar();
            return;
        }
        postInvalidateOnAnimation();
    }

    private void atualizarBola(long decorrido, float dt) {
        if (decorrido < DURACAO_CARGA_MS) {
            bolaX = origemX;
            bolaY = origemY;
            // Carga: brasas sendo sugadas para o núcleo.
            for (int i = 0; i < 4; i++) {
                double ang = random.nextDouble() * Math.PI * 2;
                float dist = raioBola * (1.6f + random.nextFloat() * 1.2f);
                Particula p = novaParticula(TIPO_BRASA,
                        origemX + (float) Math.cos(ang) * dist, origemY + (float) Math.sin(ang) * dist,
                        0.28f + random.nextFloat() * 0.15f, (2f + random.nextFloat() * 2.5f) * dp);
                if (p != null) {
                    p.vx = -(float) Math.cos(ang) * dist * 3.2f;
                    p.vy = -(float) Math.sin(ang) * dist * 3.2f;
                    p.arrasto = 0.5f;
                }
            }
            return;
        }

        float t = Math.min(1f, (decorrido - DURACAO_CARGA_MS) / (float) DURACAO_VOO_MS);
        // Acelera ao longo do voo (sensação de peso/impulso).
        float te = (float) Math.pow(t, 1.55);
        float novoX = MiraFlechaView.bezier(origemX, controleX, alvoX, te);
        float novoY = MiraFlechaView.bezier(origemY, controleY, alvoY, te);
        float tx = MiraFlechaView.derivada(origemX, controleX, alvoX, Math.max(0.01f, te));
        float ty = MiraFlechaView.derivada(origemY, controleY, alvoY, Math.max(0.01f, te));
        float tl = (float) Math.hypot(tx, ty);
        if (tl > 0.001f) {
            direcaoX = tx / tl;
            direcaoY = ty / tl;
        }
        float velocidade = (float) Math.hypot(novoX - bolaX, novoY - bolaY) / Math.max(0.001f, dt);
        bolaX = novoX;
        bolaY = novoY;
        rotacaoNucleo += dt * 540f;

        System.arraycopy(historicoX, 0, historicoX, 1, historicoX.length - 1);
        System.arraycopy(historicoY, 0, historicoY, 1, historicoY.length - 1);
        historicoX[0] = bolaX;
        historicoY[0] = bolaY;
        historicoQtd = Math.min(historicoX.length, historicoQtd + 1);

        emitirRastro(velocidade);

        if (t >= 1f) {
            impactar();
        }
    }

    private void emitirRastro(float velocidade) {
        float px = -direcaoY;
        float py = direcaoX;
        // Brasas: soltam da borda e ficam para trás, sobem com o calor.
        for (int i = 0; i < 4; i++) {
            float lateral = (random.nextFloat() - 0.5f) * raioBola * 1.2f;
            Particula p = novaParticula(TIPO_BRASA,
                    bolaX + px * lateral - direcaoX * raioBola * 0.4f,
                    bolaY + py * lateral - direcaoY * raioBola * 0.4f,
                    0.35f + random.nextFloat() * 0.4f, (2.5f + random.nextFloat() * 4f) * dp);
            if (p == null) break;
            float rel = velocidade * (0.08f + random.nextFloat() * 0.12f);
            p.vx = -direcaoX * rel + px * (random.nextFloat() - 0.5f) * 140f * dp;
            p.vy = -direcaoY * rel + py * (random.nextFloat() - 0.5f) * 140f * dp;
            p.gravidade = -90f * dp;
            p.arrasto = 2.4f;
        }
        // Faíscas finas.
        for (int i = 0; i < 2; i++) {
            Particula p = novaParticula(TIPO_FAISCA, bolaX, bolaY,
                    0.18f + random.nextFloat() * 0.18f, (1.4f + random.nextFloat()) * dp);
            if (p == null) break;
            float ang = (float) Math.atan2(-direcaoY, -direcaoX) + (random.nextFloat() - 0.5f) * 1.6f;
            float v = (260f + random.nextFloat() * 320f) * dp;
            p.vx = (float) Math.cos(ang) * v;
            p.vy = (float) Math.sin(ang) * v;
            p.arrasto = 3.5f;
            p.gravidade = 220f * dp;
        }
        // Fumaça escura.
        if (random.nextFloat() < 0.7f) {
            Particula p = novaParticula(TIPO_FUMACA,
                    bolaX - direcaoX * raioBola, bolaY - direcaoY * raioBola,
                    0.55f + random.nextFloat() * 0.35f, (9f + random.nextFloat() * 8f) * dp);
            if (p != null) {
                p.vx = -direcaoX * 40f * dp + (random.nextFloat() - 0.5f) * 40f * dp;
                p.vy = -direcaoY * 40f * dp - 30f * dp;
                p.arrasto = 1.5f;
                p.gravidade = -40f * dp;
            }
        }
    }

    private void impactar() {
        impactoMs = RelogioAnim.agora();
        bolaX = alvoX;
        bolaY = alvoY;

        // Estilhaços radiais.
        for (int i = 0; i < 46; i++) {
            Particula p = novaParticula(TIPO_FAISCA, alvoX, alvoY,
                    0.25f + random.nextFloat() * 0.35f, (1.6f + random.nextFloat() * 1.6f) * dp);
            if (p == null) break;
            double ang = random.nextDouble() * Math.PI * 2;
            float v = (380f + random.nextFloat() * 620f) * dp;
            p.vx = (float) Math.cos(ang) * v;
            p.vy = (float) Math.sin(ang) * v;
            p.arrasto = 3.2f;
            p.gravidade = 380f * dp;
        }
        // Brasas grandes que sobem.
        for (int i = 0; i < 34; i++) {
            Particula p = novaParticula(TIPO_BRASA,
                    alvoX + (random.nextFloat() - 0.5f) * raioImpacto * 0.6f,
                    alvoY + (random.nextFloat() - 0.5f) * raioImpacto * 0.6f,
                    0.5f + random.nextFloat() * 0.6f, (3f + random.nextFloat() * 6f) * dp);
            if (p == null) break;
            double ang = random.nextDouble() * Math.PI * 2;
            float v = (60f + random.nextFloat() * 260f) * dp;
            p.vx = (float) Math.cos(ang) * v;
            p.vy = (float) Math.sin(ang) * v - 80f * dp;
            p.arrasto = 2.2f;
            p.gravidade = -120f * dp;
        }
        // Coluna de fumaça.
        for (int i = 0; i < 14; i++) {
            Particula p = novaParticula(TIPO_FUMACA,
                    alvoX + (random.nextFloat() - 0.5f) * raioImpacto * 0.7f,
                    alvoY + (random.nextFloat() - 0.5f) * raioImpacto * 0.5f,
                    0.8f + random.nextFloat() * 0.5f, (16f + random.nextFloat() * 18f) * dp);
            if (p == null) break;
            p.vx = (random.nextFloat() - 0.5f) * 90f * dp;
            p.vy = -(30f + random.nextFloat() * 70f) * dp;
            p.arrasto = 1.2f;
            p.gravidade = -30f * dp;
        }

        // Fora do onDraw: callbacks mexem na hierarquia de views (textos de dano, morte...).
        post(() -> {
            tremer(viewAlvo, 9f * dp, 4f, 420L);
            tremer(viewTela, 5f * dp, 0f, 300L);
            if (!impactoEntregue) {
                impactoEntregue = true;
                if (onImpacto != null) {
                    onImpacto.run();
                }
            }
        });
    }

    /** Tremida que só mexe em translationX/rotação e restaura os valores originais. */
    private void tremer(View view, float amplitude, float rotacaoMax, long duracao) {
        if (view == null) {
            return;
        }
        float baseX = view.getTranslationX();
        float baseR = view.getRotation();
        PropertyValuesHolder tx = PropertyValuesHolder.ofFloat(View.TRANSLATION_X,
                baseX, baseX - amplitude, baseX + amplitude * 0.8f, baseX - amplitude * 0.55f,
                baseX + amplitude * 0.35f, baseX - amplitude * 0.15f, baseX);
        ObjectAnimator animador;
        if (rotacaoMax > 0f) {
            PropertyValuesHolder rot = PropertyValuesHolder.ofFloat(View.ROTATION,
                    baseR, baseR + rotacaoMax, baseR - rotacaoMax * 0.7f, baseR + rotacaoMax * 0.35f, baseR);
            animador = ObjectAnimator.ofPropertyValuesHolder(view, tx, rot);
        } else {
            animador = ObjectAnimator.ofPropertyValuesHolder(view, tx);
        }
        animador.setDuration(duracao);
        animador.addListener(new android.animation.AnimatorListenerAdapter() {
            @Override
            public void onAnimationEnd(android.animation.Animator animation) {
                view.setTranslationX(baseX);
                view.setRotation(baseR);
            }

            @Override
            public void onAnimationCancel(android.animation.Animator animation) {
                view.setTranslationX(baseX);
                view.setRotation(baseR);
            }
        });
        animador.start();
    }

    private Particula novaParticula(int tipo, float x, float y, float vida, float tamanho) {
        if (particulas.size() >= MAX_PARTICULAS) {
            return null;
        }
        Particula p = new Particula();
        p.tipo = tipo;
        p.x = x;
        p.y = y;
        p.vida = vida;
        p.vidaMax = vida;
        p.tamanho = tamanho;
        p.rotacao = random.nextFloat() * 360f;
        particulas.add(p);
        return p;
    }

    private void atualizarParticulas(float dt) {
        for (int i = particulas.size() - 1; i >= 0; i--) {
            Particula p = particulas.get(i);
            p.vida -= dt;
            if (p.vida <= 0f) {
                particulas.remove(i);
                continue;
            }
            float fator = Math.max(0f, 1f - p.arrasto * dt);
            p.vx *= fator;
            p.vy = p.vy * fator + p.gravidade * dt;
            p.x += p.vx * dt;
            p.y += p.vy * dt;
            if (p.tipo == TIPO_FUMACA) {
                p.tamanho += 22f * dp * dt;
            }
        }
    }

    private void desenharParticulas(Canvas canvas, int tipo) {
        for (int i = 0; i < particulas.size(); i++) {
            Particula p = particulas.get(i);
            if (p.tipo != tipo) continue;
            float vida = p.vida / p.vidaMax; // 1 -> 0
            switch (tipo) {
                case TIPO_FUMACA: {
                    float a = (float) Math.sin(Math.PI * vida) * 0.7f;
                    paintNormal.setShader(null);
                    paintNormal.setColor(Color.argb((int) (a * 255), 46, 30, 26));
                    canvas.drawCircle(p.x, p.y, p.tamanho, paintNormal);
                    paintNormal.setColor(Color.argb((int) (a * 120), 90, 60, 48));
                    canvas.drawCircle(p.x - p.tamanho * 0.25f, p.y - p.tamanho * 0.25f, p.tamanho * 0.6f, paintNormal);
                    break;
                }
                case TIPO_BRASA: {
                    // Branco-amarelo -> laranja -> vermelho escuro.
                    int cor = corFogo(vida);
                    float r = p.tamanho * (0.4f + 0.6f * vida);
                    paintAditivo.setShader(null);
                    paintAditivo.setColor(comAlpha(corFogo(vida * 0.6f), (int) (55 * vida)));
                    canvas.drawCircle(p.x, p.y, r * 1.9f, paintAditivo);
                    paintAditivo.setColor(comAlpha(cor, (int) (210 * Math.min(1f, vida * 1.3f))));
                    canvas.drawCircle(p.x, p.y, r, paintAditivo);
                    break;
                }
                case TIPO_FAISCA: {
                    float vel = (float) Math.hypot(p.vx, p.vy);
                    float len = Math.min(26f * dp, vel * 0.03f) + p.tamanho;
                    float nx = vel > 0.001f ? p.vx / vel : 0f;
                    float ny = vel > 0.001f ? p.vy / vel : 0f;
                    paintLinha.setStrokeWidth(p.tamanho);
                    paintLinha.setColor(comAlpha(corFogo(Math.min(1f, vida + 0.25f)), (int) (255 * vida)));
                    canvas.drawLine(p.x, p.y, p.x - nx * len, p.y - ny * len, paintLinha);
                    break;
                }
                default:
                    break;
            }
        }
    }

    private void desenharCauda(Canvas canvas, long decorrido) {
        if (decorrido < DURACAO_CARGA_MS || historicoQtd < 2) {
            return;
        }
        // Cauda de cometa: forma de gota alongada contra a direção do movimento.
        float comprimento = raioBola * 4.2f;
        float px = -direcaoY;
        float py = direcaoX;
        float fimX = bolaX - direcaoX * comprimento;
        float fimY = bolaY - direcaoY * comprimento;
        float ondulacao = (float) Math.sin(decorrido / 45.0) * raioBola * 0.25f;

        pathTmp.reset();
        pathTmp.moveTo(bolaX + px * raioBola * 1.05f, bolaY + py * raioBola * 1.05f);
        pathTmp.quadTo(bolaX - direcaoX * comprimento * 0.45f + px * (raioBola * 0.9f + ondulacao),
                bolaY - direcaoY * comprimento * 0.45f + py * (raioBola * 0.9f + ondulacao),
                fimX + px * ondulacao, fimY + py * ondulacao);
        pathTmp.quadTo(bolaX - direcaoX * comprimento * 0.45f - px * (raioBola * 0.9f - ondulacao),
                bolaY - direcaoY * comprimento * 0.45f - py * (raioBola * 0.9f - ondulacao),
                bolaX - px * raioBola * 1.05f, bolaY - py * raioBola * 1.05f);
        pathTmp.close();
        paintAditivo.setShader(new LinearGradient(bolaX, bolaY, fimX, fimY,
                new int[]{Color.argb(230, 255, 210, 110), Color.argb(170, 245, 110, 25),
                        Color.argb(80, 180, 40, 10), Color.TRANSPARENT},
                new float[]{0f, 0.3f, 0.65f, 1f}, Shader.TileMode.CLAMP));
        canvas.drawPath(pathTmp, paintAditivo);

        // Núcleo interno mais quente da cauda.
        float c2 = comprimento * 0.55f;
        pathTmp.reset();
        pathTmp.moveTo(bolaX + px * raioBola * 0.55f, bolaY + py * raioBola * 0.55f);
        pathTmp.quadTo(bolaX - direcaoX * c2 * 0.5f + px * raioBola * 0.4f,
                bolaY - direcaoY * c2 * 0.5f + py * raioBola * 0.4f,
                bolaX - direcaoX * c2, bolaY - direcaoY * c2);
        pathTmp.quadTo(bolaX - direcaoX * c2 * 0.5f - px * raioBola * 0.4f,
                bolaY - direcaoY * c2 * 0.5f - py * raioBola * 0.4f,
                bolaX - px * raioBola * 0.55f, bolaY - py * raioBola * 0.55f);
        pathTmp.close();
        paintAditivo.setShader(new LinearGradient(bolaX, bolaY,
                bolaX - direcaoX * c2, bolaY - direcaoY * c2,
                Color.argb(220, 255, 245, 200), Color.TRANSPARENT, Shader.TileMode.CLAMP));
        canvas.drawPath(pathTmp, paintAditivo);
        paintAditivo.setShader(null);
    }

    private void desenharNucleo(Canvas canvas, long decorrido) {
        float escala;
        if (decorrido < DURACAO_CARGA_MS) {
            float t = decorrido / (float) DURACAO_CARGA_MS;
            escala = new OvershootInterpolator(2.2f).getInterpolation(t);
        } else {
            float pulso = (float) Math.sin(decorrido / 38.0) * 0.06f;
            escala = 1f + pulso;
        }
        float r = raioBola * Math.max(0.05f, escala);

        // Halo externo.
        paintAditivo.setShader(new RadialGradient(bolaX, bolaY, r * 2.6f,
                new int[]{Color.argb(200, 255, 170, 60), Color.argb(90, 230, 70, 15), Color.TRANSPARENT},
                new float[]{0f, 0.45f, 1f}, Shader.TileMode.CLAMP));
        canvas.drawCircle(bolaX, bolaY, r * 2.6f, paintAditivo);
        paintAditivo.setShader(null);

        // Núcleo: a arte da carta (esfera de magma), girando.
        if (spriteNucleo != null) {
            canvas.save();
            canvas.translate(bolaX, bolaY);
            canvas.rotate(rotacaoNucleo);
            rectSrc.set(0, 0, spriteNucleo.getWidth(), spriteNucleo.getHeight());
            rectTmp.set(-r * 1.25f, -r * 1.25f, r * 1.25f, r * 1.25f);
            paintSprite.setAlpha(255);
            canvas.drawBitmap(spriteNucleo, rectSrc, rectTmp, paintSprite);
            canvas.restore();
        } else {
            paintNormal.setShader(new RadialGradient(bolaX, bolaY, r,
                    new int[]{Color.rgb(255, 240, 180), Color.rgb(250, 140, 30), Color.rgb(150, 40, 10)},
                    new float[]{0f, 0.55f, 1f}, Shader.TileMode.CLAMP));
            canvas.drawCircle(bolaX, bolaY, r, paintNormal);
            paintNormal.setShader(null);
        }

        // Ponto quente no centro (aditivo) para "acender" a arte.
        paintAditivo.setShader(new RadialGradient(bolaX + direcaoX * r * 0.2f, bolaY + direcaoY * r * 0.2f, r * 0.8f,
                new int[]{Color.argb(170, 255, 240, 190), Color.TRANSPARENT}, null, Shader.TileMode.CLAMP));
        canvas.drawCircle(bolaX, bolaY, r * 0.9f, paintAditivo);
        paintAditivo.setShader(null);
    }

    private void desenharImpacto(Canvas canvas, long desdeImpacto) {
        float t = desdeImpacto / 1000f;

        // Clarão branco-quente rápido.
        if (t < 0.22f) {
            float f = t / 0.22f;
            float r = raioImpacto * (0.4f + 0.9f * f);
            int a = (int) (255 * (1f - f));
            paintAditivo.setShader(new RadialGradient(alvoX, alvoY, r,
                    new int[]{Color.argb(a, 255, 250, 225), Color.argb((int) (a * 0.7f), 255, 170, 60), Color.TRANSPARENT},
                    new float[]{0f, 0.4f, 1f}, Shader.TileMode.CLAMP));
            canvas.drawCircle(alvoX, alvoY, r, paintAditivo);
            paintAditivo.setShader(null);
        }

        // Bola de chamas que se expande e esfria.
        if (t < 0.5f) {
            float f = t / 0.5f;
            float r = raioImpacto * (0.35f + 0.55f * (float) Math.sqrt(f));
            int a = (int) (220 * (1f - f));
            paintAditivo.setShader(new RadialGradient(alvoX, alvoY, r,
                    new int[]{Color.argb(a, 255, 200, 90), Color.argb((int) (a * 0.8f), 230, 80, 20),
                            Color.argb((int) (a * 0.3f), 120, 20, 5), Color.TRANSPARENT},
                    new float[]{0f, 0.45f, 0.8f, 1f}, Shader.TileMode.CLAMP));
            canvas.drawCircle(alvoX, alvoY, r, paintAditivo);
            paintAditivo.setShader(null);
        }

        // Onda de choque (anel).
        if (t < 0.42f) {
            float f = t / 0.42f;
            float ease = 1f - (1f - f) * (1f - f);
            float r = raioImpacto * (0.3f + 1.25f * ease);
            paintLinha.setShader(null);
            paintLinha.setStrokeWidth((14f * (1f - f) + 2f) * dp);
            paintLinha.setColor(Color.argb((int) (200 * (1f - f)), 255, 190, 90));
            canvas.drawCircle(alvoX, alvoY, r, paintLinha);
            paintLinha.setStrokeWidth((5f * (1f - f) + 1f) * dp);
            paintLinha.setColor(Color.argb((int) (230 * (1f - f)), 255, 245, 210));
            canvas.drawCircle(alvoX, alvoY, r * 0.92f, paintLinha);
        }
    }

    private void encerrar() {
        if (finalizado) {
            return;
        }
        finalizado = true;
        // Nunca remover a view durante o próprio onDraw (crash no dispatchGetDisplayList).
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

    private static int corFogo(float calor) {
        // calor 1 = branco-amarelado, 0 = vermelho escuro
        calor = Math.max(0f, Math.min(1f, calor));
        if (calor > 0.66f) {
            float f = (calor - 0.66f) / 0.34f;
            return Color.rgb(255, (int) (175 + 55 * f), (int) (60 + 90 * f));
        }
        if (calor > 0.33f) {
            float f = (calor - 0.33f) / 0.33f;
            return Color.rgb((int) (230 + 25 * f), (int) (80 + 95 * f), (int) (15 + 45 * f));
        }
        float f = calor / 0.33f;
        return Color.rgb((int) (120 + 115 * f), (int) (20 + 70 * f), (int) (8 + 12 * f));
    }

    private static int comAlpha(int cor, int alpha) {
        return Color.argb(Math.max(0, Math.min(255, alpha)), Color.red(cor), Color.green(cor), Color.blue(cor));
    }
}
