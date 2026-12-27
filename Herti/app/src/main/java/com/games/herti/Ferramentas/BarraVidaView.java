package com.games.herti.Ferramentas;

import android.animation.ValueAnimator;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.RectF;
import android.graphics.Shader;
import android.graphics.Typeface;
import android.view.View;
import android.view.ViewGroup;
import android.view.ViewTreeObserver;
import android.view.animation.DecelerateInterpolator;
import android.widget.TextView;

import androidx.core.content.res.ResourcesCompat;

import com.games.herti.R;
import com.games.herti.GameController.CartaBase;

import java.util.Objects;

/**
 * Barra de vida das unidades inimigas (minion, subminion, chefe), desenhada em Canvas logo acima
 * da carta, com o texto "atual/máximo". Substitui o círculo de vida do canto inferior direito.
 *
 * Fica no mesmo container da carta (não dentro dela, para não ser cortada) e a segue a cada quadro:
 * posição, escala, transparência e visibilidade. Ao levar dano, um rastro claro encolhe até a vida
 * nova; ao curar, a barra cresce com um brilho.
 */
public class BarraVidaView extends View {

    /** Altura da barra em relação à largura da carta e o espaço entre a barra e a carta. */
    static final float ALTURA_REL = 0.2f;
    static final float ESPACO_REL = 0.05f;
    private static final long ATRASO_RASTRO_MS = 260L;
    private static final long DURACAO_RASTRO_MS = 420L;

    private final View carta;
    private int vidaMaxima;
    private int vidaAtual;
    /** Fração mostrada pelo rastro de dano (>= fração atual enquanto anima). */
    private float fracaoRastro;
    private float brilhoCura;
    private ValueAnimator animRastro;
    private ValueAnimator animCura;

    private final Paint paintFundo = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint paintBorda = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint paintVida = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint paintRastro = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint paintBrilho = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint paintTexto = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint paintContorno = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF rect = new RectF();
    private int corGradiente = 0;

    private final ViewTreeObserver.OnPreDrawListener seguir = () -> {
        acompanharCarta();
        return true;
    };

    private BarraVidaView(Context context, View carta) {
        super(context);
        this.carta = carta;
        paintFundo.setColor(Color.argb(225, 12, 18, 24));
        paintBorda.setStyle(Paint.Style.STROKE);
        paintBorda.setColor(Color.parseColor("#FFE0B45A"));
        paintRastro.setColor(Color.argb(235, 255, 236, 170));
        paintBrilho.setColor(Color.WHITE);
        Typeface fonte = null;
        try {
            fonte = ResourcesCompat.getFont(context, R.font.lugate_regular);
        } catch (Exception ignored) {
        }
        paintTexto.setTypeface(fonte);
        paintTexto.setColor(Color.WHITE);
        paintTexto.setTextAlign(Paint.Align.CENTER);
        paintContorno.setTypeface(fonte);
        paintContorno.setColor(Color.argb(170, 10, 14, 18));
        paintContorno.setTextAlign(Paint.Align.CENTER);
        paintContorno.setStyle(Paint.Style.STROKE);
        paintContorno.setStrokeJoin(Paint.Join.ROUND);
        setWillNotDraw(false);
        // A sombra do texto (como no botão Jogar) precisa de camada de software.
        setLayerType(LAYER_TYPE_SOFTWARE, null);
    }

    // ===================== API =====================

    /** Liga (ou religa, com vida cheia) a barra de uma unidade inimiga e esconde o círculo de vida. */
    public static void configurar(CartaBase carta) {
        if (carta == null) return;
        View viewCarta = carta.view(CartaBase.VIEW_CARTA);
        TextView txtVida = carta.txt(CartaBase.TXT_PODER);
        if (viewCarta == null || txtVida == null) return;
        if (!ehUnidadeInimiga(carta)) {
            remover(carta);
            return;
        }
        BarraVidaView barra = getBarra(txtVida);
        if (barra == null) {
            barra = new BarraVidaView(viewCarta.getContext(), viewCarta);
            txtVida.setTag(R.id.tag_barra_vida, barra);
        }
        barra.reiniciar(Math.max(0, carta.vida));
        barra.anexar();
        View circulo = carta.view(CartaBase.VIEW_PODER);
        if (circulo != null) circulo.setVisibility(View.GONE);
    }

    /** Chamado sempre que o texto de vida de uma carta muda (ver {@code Tipo.getTxt}). */
    public static void atualizar(TextView txtVida, int vida) {
        BarraVidaView barra = getBarra(txtVida);
        if (barra != null) barra.setVida(vida);
    }

    /** Vida máxima que a barra da carta mostra (a atual, se a carta não tem barra). */
    public static int vidaMaximaDe(CartaBase carta) {
        BarraVidaView barra = getBarra(carta.txt(CartaBase.TXT_PODER));
        return Math.max(1, Math.max(carta.vida, barra != null ? barra.vidaMaxima : 0));
    }

    /** A carta saiu da mesa (slot limpo): a barra some até a próxima unidade. */
    public static void ocultar(CartaBase carta) {
        BarraVidaView barra = carta != null ? getBarra(carta.txt(CartaBase.TXT_PODER)) : null;
        if (barra != null) {
            barra.cancelarAnimacoes();
            barra.setVisibility(GONE);
        }
    }

    /** Desliga a barra (ex.: carta reaproveitada no Duelo, onde o círculo mostra a força). */
    public static void remover(CartaBase carta) {
        TextView txtVida = carta != null ? carta.txt(CartaBase.TXT_PODER) : null;
        BarraVidaView barra = getBarra(txtVida);
        if (barra == null) return;
        barra.cancelarAnimacoes();
        if (barra.getParent() instanceof ViewGroup) {
            ((ViewGroup) barra.getParent()).removeView(barra);
        }
        txtVida.setTag(R.id.tag_barra_vida, null);
    }

    private static BarraVidaView getBarra(TextView txtVida) {
        Object tag = txtVida != null ? txtVida.getTag(R.id.tag_barra_vida) : null;
        return tag instanceof BarraVidaView ? (BarraVidaView) tag : null;
    }

    static boolean ehUnidadeInimiga(CartaBase carta) {
        return Objects.equals(carta.tipo, "unidade") || Objects.equals(carta.tipo, "chefe");
    }

    // ===================== Estado =====================

    private void reiniciar(int vida) {
        cancelarAnimacoes();
        vidaMaxima = Math.max(1, vida);
        vidaAtual = vida;
        fracaoRastro = fracao();
        brilhoCura = 0f;
        invalidate();
    }

    private void setVida(int vida) {
        vida = Math.max(0, vida);
        if (vida == vidaAtual) return;
        float antes = Math.max(fracaoRastro, fracao());
        boolean dano = vida < vidaAtual;
        vidaAtual = vida;
        if (vida > vidaMaxima) vidaMaxima = vida;
        if (dano) {
            animarRastro(antes);
        } else {
            fracaoRastro = fracao();
            animarCura();
        }
        invalidate();
    }

    private float fracao() {
        return vidaMaxima <= 0 ? 0f : Math.max(0f, Math.min(1f, vidaAtual / (float) vidaMaxima));
    }

    private void animarRastro(float de) {
        if (animRastro != null) animRastro.cancel();
        fracaoRastro = de;
        animRastro = ValueAnimator.ofFloat(de, fracao());
        animRastro.setStartDelay(ATRASO_RASTRO_MS);
        animRastro.setDuration(DURACAO_RASTRO_MS);
        animRastro.setInterpolator(new DecelerateInterpolator(1.6f));
        animRastro.addUpdateListener(a -> {
            fracaoRastro = (float) a.getAnimatedValue();
            invalidate();
        });
        animRastro.start();
    }

    private void animarCura() {
        if (animCura != null) animCura.cancel();
        animCura = ValueAnimator.ofFloat(1f, 0f);
        animCura.setDuration(520L);
        animCura.addUpdateListener(a -> {
            brilhoCura = (float) a.getAnimatedValue();
            invalidate();
        });
        animCura.start();
    }

    private void cancelarAnimacoes() {
        if (animRastro != null) animRastro.cancel();
        if (animCura != null) animCura.cancel();
        animRastro = null;
        animCura = null;
    }

    // ===================== Posição (segue a carta) =====================

    private void anexar() {
        ViewGroup pai = carta.getParent() instanceof ViewGroup ? (ViewGroup) carta.getParent() : null;
        if (pai == null) {
            post(this::anexar);
            return;
        }
        if (getParent() != pai) {
            if (getParent() instanceof ViewGroup) ((ViewGroup) getParent()).removeView(this);
            pai.addView(this, new ViewGroup.LayoutParams(1, 1));
        }
        acompanharCarta();
    }

    @Override
    protected void onAttachedToWindow() {
        super.onAttachedToWindow();
        getViewTreeObserver().addOnPreDrawListener(seguir);
    }

    @Override
    protected void onDetachedFromWindow() {
        getViewTreeObserver().removeOnPreDrawListener(seguir);
        cancelarAnimacoes();
        super.onDetachedFromWindow();
    }

    private void acompanharCarta() {
        int largura = carta.getWidth();
        int altura = carta.getHeight();
        boolean mostrar = carta.getVisibility() == VISIBLE && carta.getParent() == getParent()
                && largura > 0 && altura > 0;
        int visibilidade = mostrar ? VISIBLE : INVISIBLE;
        if (getVisibility() == GONE && carta.getVisibility() != VISIBLE) return;
        if (getVisibility() != visibilidade) setVisibility(visibilidade);
        if (!mostrar) return;

        int alturaBarra = Math.max(8, Math.round(largura * ALTURA_REL));
        ViewGroup.LayoutParams lp = getLayoutParams();
        if (lp != null && (lp.width != largura || lp.height != alturaBarra)) {
            lp.width = largura;
            lp.height = alturaBarra;
            setLayoutParams(lp);
        }
        float escalaX = carta.getScaleX();
        float escalaY = carta.getScaleY();
        // Topo visual da carta (a escala é em volta do pivô dela).
        float topoCarta = carta.getY() + carta.getPivotY() * (1f - escalaY);
        float centroX = carta.getX() + carta.getPivotX() + (largura / 2f - carta.getPivotX()) * escalaX;
        float espaco = largura * ESPACO_REL * escalaY;
        setPivotX(largura / 2f);
        setPivotY(alturaBarra);
        definir(getScaleX(), escalaX, this::setScaleX);
        definir(getScaleY(), escalaY, this::setScaleY);
        definir(getX(), centroX - largura / 2f, this::setX);
        definir(getY(), topoCarta - espaco - alturaBarra, this::setY);
        definir(getAlpha(), carta.getAlpha(), this::setAlpha);
        definir(getTranslationZ(), carta.getTranslationZ() + carta.getElevation(), this::setTranslationZ);
    }

    private interface Setter { void set(float v); }

    private static void definir(float atual, float novo, Setter setter) {
        if (Math.abs(atual - novo) > 0.01f) setter.set(novo);
    }

    // ===================== Desenho =====================

    @Override
    protected void onDraw(Canvas canvas) {
        float w = getWidth();
        float h = getHeight();
        if (w <= 0 || h <= 0) return;
        // Borda fina e cantos retos (sem arredondamento).
        // Borda dourada e fresta escura finas (fixas em dp, não crescem com a altura).
        float densidade = getResources().getDisplayMetrics().density;
        float borda = Math.max(1f, 0.75f * densidade);
        float raio = 0f;

        rect.set(borda / 2f, borda / 2f, w - borda / 2f, h - borda / 2f);
        canvas.drawRoundRect(rect, raio, raio, paintFundo);

        float inset = borda + Math.max(1f, 0.5f * densidade);
        float esquerda = inset;
        float larguraUtil = w - inset * 2f;
        float topo = inset;
        float base = h - inset;
        float raioInterno = 0f;

        float fAtual = fracao();
        float fRastro = Math.max(fAtual, fracaoRastro);
        if (fRastro > fAtual + 0.001f) {
            rect.set(esquerda, topo, esquerda + larguraUtil * fRastro, base);
            canvas.drawRoundRect(rect, raioInterno, raioInterno, paintRastro);
        }
        if (fAtual > 0f) {
            atualizarGradiente(fAtual, topo, base);
            float direita = esquerda + Math.max(raioInterno * 2f, larguraUtil * fAtual);
            rect.set(esquerda, topo, direita, base);
            canvas.drawRoundRect(rect, raioInterno, raioInterno, paintVida);
            // Reflexo na metade de cima.
            paintBrilho.setAlpha(55);
            rect.set(esquerda + raioInterno * 0.5f, topo + (base - topo) * 0.12f,
                    direita - raioInterno * 0.5f, topo + (base - topo) * 0.42f);
            canvas.drawRoundRect(rect, raioInterno, raioInterno, paintBrilho);
            if (brilhoCura > 0f) {
                paintBrilho.setAlpha(Math.round(150 * brilhoCura));
                rect.set(esquerda, topo, direita, base);
                canvas.drawRoundRect(rect, raioInterno, raioInterno, paintBrilho);
            }
        }

        paintBorda.setStrokeWidth(borda);
        rect.set(borda / 2f, borda / 2f, w - borda / 2f, h - borda / 2f);
        canvas.drawRoundRect(rect, raio, raio, paintBorda);

        String texto = vidaAtual + "/" + vidaMaxima;
        float tamanho = h * 0.68f;
        paintTexto.setTextSize(tamanho);
        float larguraTexto = paintTexto.measureText(texto);
        float limite = w - h * 0.9f;
        if (larguraTexto > limite) {
            tamanho *= limite / larguraTexto;
            paintTexto.setTextSize(tamanho);
        }
        // Contorno bem fino + sombra suave embaixo, no lugar do contorno preto grosso.
        paintContorno.setTextSize(tamanho);
        paintContorno.setStrokeWidth(Math.max(1f, tamanho * 0.07f));
        paintTexto.setShadowLayer(Math.max(1f, tamanho * 0.1f), 0f, Math.max(1f, tamanho * 0.07f),
                Color.parseColor("#B3000000"));
        Paint.FontMetrics fm = paintTexto.getFontMetrics();
        float y = h / 2f - (fm.ascent + fm.descent) / 2f;
        canvas.drawText(texto, w / 2f, y, paintContorno);
        canvas.drawText(texto, w / 2f, y, paintTexto);
    }

    /** Verde com vida alta, amarelo no meio e vermelho no fim. */
    private void atualizarGradiente(float f, float topo, float base) {
        int[] cores = corDaVida(f);
        int chave = cores[0] ^ (Math.round(topo * 31 + base));
        if (chave == corGradiente) return;
        corGradiente = chave;
        paintVida.setShader(new LinearGradient(0, topo, 0, base, cores[0], cores[1], Shader.TileMode.CLAMP));
    }

    static int[] corDaVida(float f) {
        if (f > 0.5f) return new int[]{Color.parseColor("#FF8EE86A"), Color.parseColor("#FF2F9B3A")};
        if (f > 0.25f) return new int[]{Color.parseColor("#FFFFE06A"), Color.parseColor("#FFD9921E")};
        return new int[]{Color.parseColor("#FFFF8A70"), Color.parseColor("#FFC22A2A")};
    }
}
