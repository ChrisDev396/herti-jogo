package com.games.herti.Ferramentas;

import android.animation.Animator;
import android.animation.AnimatorListenerAdapter;
import android.animation.ValueAnimator;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RadialGradient;
import android.graphics.RectF;
import android.graphics.Shader;
import android.graphics.drawable.BitmapDrawable;
import android.graphics.drawable.Drawable;
import android.view.View;
import android.view.ViewGroup;
import android.view.animation.LinearInterpolator;

import androidx.constraintlayout.widget.ConstraintLayout;

import com.games.herti.Baralho;
import com.games.herti.GameController.CartaBase;

import java.util.ArrayList;
import java.util.List;

/**
 * Entrada na partida no estilo de card game, compartilhada entre as duas telas:
 *
 * Menu (abrir): o deck é distribuído virado para baixo no centro, embaralhado em "riffle",
 * aberto em leque virando as cartas; o leque se fecha, as cartas viram de costas, voltam
 * a ser um monte e o monte se "sela" no losango dourado da espera (não há mais herói).
 * Partida (revelar): a cobertura escura se abre como duas portas a partir de um corte dourado.
 */
public final class PortalTransicao extends View {
    public static final String EXTRA_PORTAL = "herti.portal";

    private static final long DURACAO_ABRIR = 2900L;
    private static final long DURACAO_REVELAR = 780L;
    private static final int COR_FUNDO = 0xFF1A2B40;
    private static final int COR_OURO = 0xFFF2C14E;
    private static final int COR_OURO_CLARO = 0xFFFFE08A;

    private final Paint tinta = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint tintaVerso = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final ValueAnimator animador = ValueAnimator.ofFloat(0f, 1f);
    private final List<Drawable> cartas = new ArrayList<>();
    private final RectF rect = new RectF();
    private final Path caminho = new Path();
    private float progresso;
    private boolean cancelado;
    private boolean revelando;
    private boolean transferido;
    private Runnable aposDesenho;
    private Runnable chegada;
    private final float dp;
    /** Pulso do losango dourado enquanto a partida carrega (para a tela não parecer travada). */
    private final ValueAnimator pulsoEspera = ValueAnimator.ofFloat(0f, 1f);
    private float pulso;

    public static void revelar(android.app.Activity activity) {
        if (!activity.getIntent().getBooleanExtra(EXTRA_PORTAL, false)) return;
        activity.getIntent().removeExtra(EXTRA_PORTAL);
        ViewGroup raiz = activity.findViewById(android.R.id.content);
        PortalTransicao portal = new PortalTransicao(raiz);
        portal.revelando = true;
        portal.animador.setDuration(DURACAO_REVELAR);
        raiz.addView(portal, new ViewGroup.LayoutParams(-1, -1));
        portal.animador.addListener(new AnimatorListenerAdapter() {
            @Override public void onAnimationEnd(Animator animation) {
                raiz.removeView(portal);
            }
        });
        // O primeiro quadro do combate começa coberto, igual ao último quadro do menu.
        portal.aposDesenho = () -> {
            Sons.tocar(Sons.TRANSICAO_PORTAS);
            portal.animador.start();
        };
        portal.pulsoEspera.start();
    }

    public static void abrir(ViewGroup raiz, Runnable chegada) {
        for (int i = 0; i < raiz.getChildCount(); i++) {
            if (raiz.getChildAt(i) instanceof PortalTransicao) return;
        }
        PortalTransicao portal = new PortalTransicao(raiz);
        portal.carregarDeck();
        portal.chegada = chegada;
        raiz.addView(portal, new ViewGroup.LayoutParams(-1, -1));
        portal.animador.addListener(new AnimatorListenerAdapter() {
            @Override public void onAnimationEnd(Animator animation) {
                if (portal.cancelado) return;
                portal.progresso = 1f;
                portal.pulsoEspera.start();
                // Abre a partida só depois de desenhar o quadro final (abrir antes congela o mergulho).
                portal.aposDesenho = portal::iniciarPartida;
                portal.invalidate();
            }
        });
        Sons.iniciar(raiz.getContext());
        Sons.tocar(Sons.TRANSICAO_BARALHO);
        Sons.tocar(Sons.TRANSICAO_PARTICULAS);
        portal.animador.start();
    }

    private void iniciarPartida() {
        if (chegada == null || cancelado) return;
        Runnable acao = chegada;
        chegada = null;
        transferido = true;
        post(() -> {
            if (!cancelado && isAttachedToWindow()) acao.run();
        });
    }

    private PortalTransicao(ViewGroup raiz) {
        super(raiz.getContext());
        dp = getResources().getDisplayMetrics().density;
        setClickable(true);
        setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_NO);
        setElevation(1000f * dp);
        animador.setDuration(DURACAO_ABRIR);
        animador.setInterpolator(new LinearInterpolator());
        animador.addUpdateListener(a -> {
            progresso = (float) a.getAnimatedValue();
            invalidate();
        });
        pulsoEspera.setDuration(900);
        pulsoEspera.setRepeatCount(ValueAnimator.INFINITE);
        pulsoEspera.setInterpolator(new LinearInterpolator());
        pulsoEspera.addUpdateListener(a -> {
            pulso = (float) a.getAnimatedValue();
            invalidate();
        });
    }

    @Override public void onWindowFocusChanged(boolean hasWindowFocus) {
        super.onWindowFocusChanged(hasWindowFocus);
        if (hasWindowFocus && transferido && getParent() instanceof ViewGroup) {
            ((ViewGroup) getParent()).removeView(this);
        }
    }

    @Override protected void onDetachedFromWindow() {
        cancelado = true;
        animador.cancel();
        pulsoEspera.cancel();
        super.onDetachedFromWindow();
    }

    /** Renderiza cada carta do deck uma vez (componente real, com moldura e marcadores). */
    private void carregarDeck() {
        String[] deck = Baralho.normalizarDeck(SharedPrefUtil.loadStringArray(
                getContext(), SharedPrefUtil.PREF_BARALHO, Baralho.deck));
        for (String nome : deck) {
            if (nome == null || nome.trim().isEmpty() || Baralho.isJogador(nome)) continue;
            ConstraintLayout.LayoutParams params = TamanhoUI.getTamanhoCartaBaralho(0, true, 3);
            CartaBase modelo = Suporte.criarCarta(nome, getContext(), params, params, Suporte.ModoCarta.DECK);
            View componente = modelo.view(CartaBase.VIEW_CARTA);
            int largura = Math.max(1, params.width);
            int altura = Math.max(1, params.height);
            componente.measure(MeasureSpec.makeMeasureSpec(largura, MeasureSpec.EXACTLY),
                    MeasureSpec.makeMeasureSpec(altura, MeasureSpec.EXACTLY));
            componente.layout(0, 0, largura, altura);
            Bitmap bitmap = Bitmap.createBitmap(largura, altura, Bitmap.Config.ARGB_8888);
            componente.draw(new Canvas(bitmap));
            cartas.add(new BitmapDrawable(getResources(), bitmap));
        }
    }

    @Override protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        if (aposDesenho != null) {
            Runnable acao = aposDesenho;
            aposDesenho = null;
            postOnAnimation(() -> {
                if (!cancelado && isAttachedToWindow()) acao.run();
            });
        }
        if (revelando) {
            desenharRevelacao(canvas, progresso);
            return;
        }
        if (progresso >= 1f) {
            desenharCobertura(canvas, 0, getHeight(), 1f);
            desenharEmblema(canvas, 1f);
            return;
        }
        desenharAbertura(canvas, progresso);
    }

    // ---------------------------------------------------------------- Menu → partida

    private void desenharAbertura(Canvas canvas, float p) {
        float largura = getWidth(), altura = getHeight();
        float cx = largura * .5f, cy = altura * .5f;

        desenharCobertura(canvas, 0, altura, suave(intervalo(p, 0f, .12f)));
        desenharLuzCentral(canvas, cx, cy, p);
        desenharEspiralArcana(canvas, cx, cy, p);

        int total = cartas.size();
        if (total == 0) return;
        float proporcao = proporcao(cartas.get(0));
        float larguraCarta = Math.min(largura * .24f, altura * .17f / proporcao * 1.4f);
        float alturaCarta = larguraCarta * proporcao;
        float yPilha = cy + alturaCarta * .10f;

        float abertura = Math.min(11f, 78f / Math.max(1, total - 1));
        float raioLeque = alturaCarta * 2.4f;
        float yPivo = yPilha + raioLeque - alturaCarta * .05f;

        // Fecha o leque e reúne o monte no centro; depois o monte se sela no losango.
        float recolher = suave(intervalo(p, .70f, .82f));
        float selar = intervalo(p, .82f, .94f);
        selar = selar * selar * (3f - 2f * selar);

        // De trás para a frente: a carta 0 fica no topo do monte.
        for (int i = total - 1; i >= 0; i--) {
            desenharCartaAbertura(canvas, p, i, total, abertura, raioLeque, yPivo,
                    cx, yPilha, larguraCarta, alturaCarta, recolher, selar);
        }
        desenharClaraoSelo(canvas, cx, cy, p);

        // A cobertura escura fecha a tela e o losango fica marcando o carregamento.
        desenharCobertura(canvas, 0, altura, suave(intervalo(p, .86f, 1f)));
        desenharEmblema(canvas, suave(intervalo(p, .88f, .98f)));
    }

    /** Losango dourado pulsando no centro: marca a espera do carregamento entre as telas. */
    private void desenharEmblema(Canvas canvas, float opacidade) {
        if (opacidade <= 0f) return;
        float onda = (float) Math.sin(pulso * Math.PI * 2f);
        float cx = getWidth() * .5f, cy = getHeight() * .5f;
        float l = (16f + 2f * onda) * dp;
        canvas.save();
        canvas.translate(cx, cy);
        tinta.setShader(new RadialGradient(0, 0, l * 3.2f,
                new int[]{Color.argb((int) (opacidade * (70 + 30 * onda)), 242, 193, 78), 0},
                null, Shader.TileMode.CLAMP));
        tinta.setStyle(Paint.Style.FILL);
        canvas.drawCircle(0, 0, l * 3.2f, tinta);
        tinta.setShader(null);
        caminho.reset();
        caminho.moveTo(0, -l * 1.3f);
        caminho.lineTo(l, 0);
        caminho.lineTo(0, l * 1.3f);
        caminho.lineTo(-l, 0);
        caminho.close();
        tinta.setStyle(Paint.Style.STROKE);
        tinta.setStrokeWidth(2.5f * dp);
        tinta.setColor(COR_OURO);
        tinta.setAlpha((int) (255 * opacidade));
        canvas.drawPath(caminho, tinta);
        float l2 = l * .45f;
        caminho.reset();
        caminho.moveTo(0, -l2 * 1.3f);
        caminho.lineTo(l2, 0);
        caminho.lineTo(0, l2 * 1.3f);
        caminho.lineTo(-l2, 0);
        caminho.close();
        tinta.setStyle(Paint.Style.FILL);
        tinta.setColor(COR_OURO_CLARO);
        tinta.setAlpha((int) (255 * opacidade));
        canvas.drawPath(caminho, tinta);
        canvas.restore();
    }

    private void desenharCartaAbertura(Canvas canvas, float p, int i, int total,
                                       float abertura, float raioLeque, float yPivo,
                                       float cx, float yPilha, float larguraCarta, float alturaCarta,
                                       float recolher, float selar) {
        int slot = i;
        float jitter = ((i * 37 + 11) % 9 - 4) * .8f;

        // 1) Distribuição: as cartas chegam de baixo, alternando os lados, e empilham.
        float inicio = .04f + i * .022f;
        float chegada = suave(intervalo(p, inicio, inicio + .15f));
        float lado = i % 2 == 0 ? -1f : 1f;
        float yMonte = yPilha - i * 1.6f * dp;
        float x = lerp(cx + lado * getWidth() * .22f, cx, chegada);
        float y = lerp(getHeight() + alturaCarta, yMonte, chegada);
        float rot = lerp(lado * 28f, jitter, chegada);

        // 2) Embaralhar (riffle): metades saem para os lados e voltam intercaladas.
        float tRiffle = intervalo(p, .31f + (i % 4) * .012f, .49f + (i % 4) * .012f);
        float fora = (float) Math.sin(Math.PI * tRiffle);
        x += lado * larguraCarta * .66f * fora;
        y -= alturaCarta * .07f * fora;
        rot += lado * 13f * fora;

        // 3) Leque: a pilha se abre em arco e as cartas viram de face.
        float leque = suave(intervalo(p, .52f, .68f));
        float angulo = (slot - (total - 1) / 2f) * abertura;
        double rad = Math.toRadians(angulo);
        float xLeque = cx + (float) Math.sin(rad) * raioLeque;
        float yLeque = yPivo - (float) Math.cos(rad) * raioLeque;
        x = lerp(x, xLeque, leque);
        y = lerp(y, yLeque, leque);
        rot = lerp(rot, angulo, leque);
        float inicioVirar = .55f + slot * .012f;
        float virar = intervalo(p, inicioVirar, inicioVirar + .09f);

        // 4) O leque se fecha: cada carta volta ao monte e vira de costas no caminho.
        x = lerp(x, cx, recolher);
        y = lerp(y, yMonte, recolher);
        rot = lerp(rot, jitter * .5f, recolher);
        float inicioDesvirar = .70f + (total - 1 - slot) * .006f;
        virar += intervalo(p, inicioDesvirar, inicioDesvirar + .08f);
        boolean face = virar >= .5f && virar < 1.5f;
        float escalaX = Math.abs((float) Math.cos(Math.PI * virar));

        // 5) Selar: o monte encolhe até o centro e se apaga no losango dourado.
        float escala = lerp(1f, .18f, selar);
        y = lerp(y, getHeight() * .5f, selar);
        rot = lerp(rot, 45f, selar);
        float alpha = intervalo(p, inicio, inicio + .05f) * (1f - suave(intervalo(p, .86f, .94f)));
        if (alpha <= 0f) return;

        float w = larguraCarta * escala, h = alturaCarta * escala;
        canvas.save();
        canvas.translate(x, y);
        canvas.rotate(rot);
        canvas.scale(Math.max(.02f, escalaX), 1f);
        rect.set(-w / 2f, -h / 2f, w / 2f, h / 2f);

        // Sombra sob a carta.
        tinta.setShader(null);
        tinta.setStyle(Paint.Style.FILL);
        tinta.setColor(Color.argb((int) (90 * alpha), 0, 0, 0));
        canvas.drawRect(rect.left + 3 * dp, rect.top + 6 * dp, rect.right + 3 * dp, rect.bottom + 6 * dp, tinta);

        if (face) {
            Drawable carta = cartas.get(i);
            carta.setAlpha((int) (255 * alpha));
            carta.setBounds((int) rect.left, (int) rect.top, (int) rect.right, (int) rect.bottom);
            carta.draw(canvas);
        } else {
            desenharVerso(canvas, rect, alpha);
        }
        canvas.restore();
    }

    /** Clarão dourado curto no centro quando o monte se sela no losango. */
    private void desenharClaraoSelo(Canvas canvas, float cx, float cy, float p) {
        float t = intervalo(p, .84f, .96f);
        if (t <= 0f || t >= 1f) return;
        float forca = (float) Math.sin(Math.PI * t);
        float raio = Math.min(getWidth(), getHeight()) * (.10f + .22f * t);
        tinta.setStyle(Paint.Style.FILL);
        tinta.setShader(new RadialGradient(cx, cy, raio,
                new int[]{Color.argb((int) (200 * forca), 255, 230, 150), Color.argb((int) (90 * forca), 242, 193, 78), 0},
                new float[]{0f, .4f, 1f}, Shader.TileMode.CLAMP));
        canvas.drawCircle(cx, cy, raio, tinta);
        tinta.setShader(null);
    }

    /** Verso da carta: azul-ardósia, moldura dourada e losango ao centro (estilo dos painéis). */
    private void desenharVerso(Canvas canvas, RectF r, float alpha) {
        int a = (int) (255 * alpha);
        tintaVerso.setStyle(Paint.Style.FILL);
        tintaVerso.setShader(new LinearGradient(0, r.top, 0, r.bottom,
                0xFF34506B, 0xFF1A2B40, Shader.TileMode.CLAMP));
        tintaVerso.setAlpha(a);
        canvas.drawRect(r, tintaVerso);
        tintaVerso.setShader(null);

        // Sem radius: cantos retos como as cartas do jogo.
        tintaVerso.setStyle(Paint.Style.STROKE);
        tintaVerso.setStrokeJoin(Paint.Join.MITER);
        tintaVerso.setStrokeWidth(2f * dp);
        tintaVerso.setColor(COR_OURO);
        tintaVerso.setAlpha(a);
        canvas.drawRect(r, tintaVerso);
        float m = Math.min(r.width(), r.height()) * .08f;
        tintaVerso.setStrokeWidth(1f * dp);
        tintaVerso.setAlpha((int) (a * .55f));
        canvas.drawRect(r.left + m, r.top + m, r.right - m, r.bottom - m, tintaVerso);

        float l = r.width() * .22f;
        caminho.reset();
        caminho.moveTo(0, -l * 1.3f);
        caminho.lineTo(l, 0);
        caminho.lineTo(0, l * 1.3f);
        caminho.lineTo(-l, 0);
        caminho.close();
        tintaVerso.setStrokeWidth(2f * dp);
        tintaVerso.setAlpha(a);
        canvas.drawPath(caminho, tintaVerso);
        caminho.reset();
        float l2 = l * .45f;
        caminho.moveTo(0, -l2 * 1.3f);
        caminho.lineTo(l2, 0);
        caminho.lineTo(0, l2 * 1.3f);
        caminho.lineTo(-l2, 0);
        caminho.close();
        tintaVerso.setStyle(Paint.Style.FILL);
        tintaVerso.setColor(COR_OURO_CLARO);
        tintaVerso.setAlpha(a);
        canvas.drawPath(caminho, tintaVerso);
    }

    /** Luz suave atrás do deck, que cresce no momento do leque. */
    private void desenharLuzCentral(Canvas canvas, float cx, float cy, float p) {
        float forca = suave(intervalo(p, .05f, .30f)) * (1f - suave(intervalo(p, .84f, .95f)));
        if (forca <= 0f) return;
        float raio = Math.min(getWidth(), getHeight()) * (.55f + .15f * suave(intervalo(p, .52f, .70f)));
        tinta.setStyle(Paint.Style.FILL);
        tinta.setShader(new RadialGradient(cx, cy, raio,
                new int[]{Color.argb((int) (140 * forca), 255, 205, 100), Color.argb((int) (70 * forca), 90, 140, 190), 0},
                new float[]{0f, .45f, 1f}, Shader.TileMode.CLAMP));
        canvas.drawCircle(cx, cy, raio, tinta);
        tinta.setShader(null);
    }

    /**
     * Espiral arcana da animação original: partículas azuis com rastro saem do centro
     * e ganham velocidade até o monte se selar.
     */
    private void desenharEspiralArcana(Canvas canvas, float cx, float cy, float p) {
        float forca = suave(intervalo(p, 0f, .15f)) * (1f - suave(intervalo(p, .90f, .98f)));
        if (forca <= 0f) return;
        float base = Math.min(getWidth(), getHeight()) * .28f;
        // Acelera de leve no começo e dispara quando o monte se sela.
        float impulso = Math.min(1f, p * p * .6f + intervalo(p, .78f, 1f) * .7f);
        float alcance = (float) Math.hypot(getWidth(), getHeight()) * .65f;
        tinta.setShader(null);
        tinta.setStyle(Paint.Style.FILL);
        for (int i = 0; i < 110; i++) {
            // Fases fixas e independentes evitam que os rastros formem uma faixa repetida.
            int par = i / 2;
            double angulo = par * 2.39996 + (i % 2) * Math.PI + p * .8 + impulso * .65;
            float fase = ((par * par * 19 + par * 67 + 23) % 173) / 173f;
            float ciclo = (fase + p * .45f + p * impulso * 1.2f) % 1f;
            float distancia = base * .12f + ciclo * ciclo * alcance;
            float cauda = Math.max(base * .08f, distancia - base * (.025f + impulso * .6f) * ciclo);
            int alpha = (int) (forca * 220 * Math.sin(ciclo * Math.PI));
            tinta.setColor(Color.argb(alpha, 115, 213, 255));
            float x = cx + (float) Math.cos(angulo) * distancia;
            float y = cy + (float) Math.sin(angulo) * distancia;
            canvas.drawCircle(x, y, (1.5f + (par % 3)) * dp * .5f, tinta);
            tinta.setStrokeWidth((1.5f + impulso * ciclo * 2f) * dp * .5f);
            canvas.drawLine(x, y,
                    cx + (float) Math.cos(angulo - .035) * cauda,
                    cy + (float) Math.sin(angulo - .035) * cauda, tinta);
        }
    }

    // ---------------------------------------------------------------- Partida

    /** A cobertura se parte num corte dourado horizontal e abre como duas portas. */
    private void desenharRevelacao(Canvas canvas, float p) {
        float altura = getHeight(), largura = getWidth();
        float meio = altura * .5f;
        float corte = suave(intervalo(p, 0f, .22f));
        float t = intervalo(p, .14f, 1f);
        t = t < .5f ? 4f * t * t * t : 1f - (float) Math.pow(-2f * t + 2f, 3) / 2f;
        float afastar = t * (meio + 24f * dp);

        desenharCobertura(canvas, 0, meio - afastar, 1f);
        desenharCobertura(canvas, meio + afastar, altura, 1f);
        // O losango da espera se desfaz no momento do corte.
        desenharEmblema(canvas, 1f - suave(intervalo(p, 0f, .18f)));

        float brilho = 1f - suave(intervalo(p, .55f, 1f));
        if (brilho <= 0f) return;
        float meiaLargura = largura * .5f * corte;
        if (meiaLargura <= 0f) return;
        // Linha reta: mesma intensidade em toda a largura; o brilho só se espalha na vertical.
        float esquerda = largura * .5f - meiaLargura, direita = largura * .5f + meiaLargura;
        float halo = 10f * dp;
        float[] linhas = {meio - afastar, meio + afastar};
        tinta.setStyle(Paint.Style.FILL);
        for (float y : linhas) {
            int corHalo = Color.argb((int) (brilho * 110), 255, 224, 138);
            tinta.setShader(new LinearGradient(0, y - halo, 0, y + halo,
                    new int[]{0, corHalo, 0}, null, Shader.TileMode.CLAMP));
            canvas.drawRect(esquerda, y - halo, direita, y + halo, tinta);
            tinta.setShader(null);
            tinta.setColor(COR_OURO_CLARO);
            tinta.setAlpha((int) (brilho * 255));
            canvas.drawRect(esquerda, y - 1.2f * dp, direita, y + 1.2f * dp, tinta);
        }
    }

    /** Fundo escuro com vinheta; é o mesmo quadro no fim do menu e no começo da partida. */
    private void desenharCobertura(Canvas canvas, float topo, float base, float opacidade) {
        if (opacidade <= 0f || base <= topo) return;
        int alpha = (int) (255 * Math.min(1f, opacidade));
        tinta.setShader(null);
        tinta.setStyle(Paint.Style.FILL);
        tinta.setColor(COR_FUNDO);
        tinta.setAlpha(alpha);
        canvas.drawRect(0, topo, getWidth(), base, tinta);
        float cx = getWidth() * .5f, cy = getHeight() * .5f;
        float raio = (float) Math.hypot(cx, cy);
        tinta.setShader(new RadialGradient(cx, cy, raio,
                new int[]{Color.argb((int) (alpha * .75f), 52, 84, 118), 0, Color.argb((int) (alpha * .35f), 0, 0, 0)},
                new float[]{0f, .55f, 1f}, Shader.TileMode.CLAMP));
        canvas.drawRect(0, topo, getWidth(), base, tinta);
        tinta.setShader(null);
    }

    // ---------------------------------------------------------------- utilidades

    private static float proporcao(Drawable carta) {
        return carta.getIntrinsicWidth() > 0 && carta.getIntrinsicHeight() > 0
                ? (float) carta.getIntrinsicHeight() / carta.getIntrinsicWidth() : 1.4f;
    }

    private static float lerp(float a, float b, float t) {
        return a + (b - a) * t;
    }

    private static float intervalo(float valor, float inicio, float fim) {
        return Math.max(0f, Math.min(1f, (valor - inicio) / (fim - inicio)));
    }

    private static float suave(float t) {
        return t * t * (3f - 2f * t);
    }
}
