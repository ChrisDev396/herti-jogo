package com.games.herti.Ferramentas;

import android.content.Context;
import android.graphics.Color;
import android.text.SpannableStringBuilder;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.ViewTreeObserver;
import android.widget.TextView;

import androidx.appcompat.widget.AppCompatTextView;
import androidx.core.content.res.ResourcesCompat;

import com.games.herti.GameController.CartaBase;
import com.games.herti.R;

/**
 * Próxima ação de uma unidade inimiga (minion, subminion, chefe), mostrada como texto com ícone
 * ("20 [espada]") no topo da carta, acima da barra de vida, alinhada à esquerda. Substitui o
 * marcador que ficava no centro da carta.
 *
 * Como a {@link BarraVidaView}, fica no mesmo container da carta (para não ser cortada) e a segue
 * a cada quadro: posição, escala, transparência e visibilidade. Na magia, os orbes restantes
 * aparecem em seguida ao ícone, menores.
 */
public class AcaoBotView extends AppCompatTextView {

    /** Altura da linha em relação à largura da carta e o espaço entre ela e a barra de vida. */
    private static final float ALTURA_REL = 0.22f;
    private static final float ESPACO_REL = 0.03f;
    /** Ícone em relação à altura dos algarismos, e o orbe da magia em relação ao ícone. */
    private static final float ESCALA_ICONE = 1.4f;
    private static final float ESCALA_ORBE = 0.6f;

    private final View carta;
    private boolean ativa;
    private int drawableIcone;
    private int valor;
    private int orbes = -1;
    private int alturaRenderizada = -1;
    /** Altura real da linha (texto + ícone), usada como altura da view. */
    private int alturaConteudo = 1;
    private boolean pulsando;

    private final ViewTreeObserver.OnPreDrawListener seguir = () -> {
        acompanharCarta();
        return true;
    };

    private AcaoBotView(Context context, View carta) {
        super(context);
        this.carta = carta;
        try {
            setTypeface(ResourcesCompat.getFont(context, R.font.lugate_regular));
        } catch (Exception ignored) {
        }
        setTextColor(Color.WHITE);
        setIncludeFontPadding(false);
        setGravity(Gravity.TOP | Gravity.START);
        setPadding(0, 0, 0, 0);
        setMaxLines(1);
        setShadowLayer(4f, 0f, 2f, Color.parseColor("#E6000000"));
        setVisibility(GONE);
    }

    // ===================== API =====================

    /** True quando a carta usa este display (unidades inimigas); as outras seguem com o marcador antigo. */
    /**
     * Desligado (17/12/2026): a ação voltou para o marcador em cima da carta (centro). Troque para
     * {@code true} para mostrar de novo no topo, acima da barra de vida.
     */
    private static final boolean DISPLAY_TOPO_ATIVO = false;

    public static boolean usaDisplayTopo(CartaBase carta) {
        return DISPLAY_TOPO_ATIVO && carta != null && BarraVidaView.ehUnidadeInimiga(carta)
                && carta.view(CartaBase.VIEW_CARTA) != null && carta.txt(CartaBase.TXT_ACAO_BOT) != null;
    }

    /** Mostra a ação; {@code orbes} < 0 esconde os orbes (só a magia usa). */
    public static void mostrar(CartaBase carta, int drawableIcone, int valor, int orbes) {
        if (!usaDisplayTopo(carta)) return;
        AcaoBotView v = obter(carta, true);
        v.drawableIcone = drawableIcone;
        v.valor = Math.max(0, valor);
        v.orbes = orbes;
        v.ativa = true;
        v.alturaRenderizada = -1;
        v.anexar();
    }

    /** Atualiza só os orbes da magia (sem mudar ícone e valor). */
    public static void definirOrbes(CartaBase carta, int orbes) {
        AcaoBotView v = obter(carta, false);
        if (v == null || !v.ativa) return;
        v.orbes = orbes;
        v.alturaRenderizada = -1;
        v.renderizar();
    }

    public static void ocultar(CartaBase carta) {
        AcaoBotView v = obter(carta, false);
        if (v == null) return;
        v.ativa = false;
        v.orbes = -1;
        v.setVisibility(GONE);
    }

    /** Tira um orbe da magia com um pequeno pulso e chama {@code onComplete}. */
    public static void removerOrbe(CartaBase carta, Runnable onComplete) {
        AcaoBotView v = obter(carta, false);
        if (v == null || !v.ativa || v.orbes <= 0) {
            if (onComplete != null) onComplete.run();
            return;
        }
        v.orbes -= 1;
        v.alturaRenderizada = -1;
        v.renderizar();
        v.animate().cancel();
        v.pulsando = true;
        v.setAlpha(0.55f);
        v.animate().alpha(v.carta.getAlpha()).setDuration(160L)
                .withEndAction(() -> {
                    v.pulsando = false;
                    if (onComplete != null) onComplete.run();
                }).start();
    }

    private static AcaoBotView obter(CartaBase carta, boolean criar) {
        TextView txt = carta != null ? carta.txt(CartaBase.TXT_ACAO_BOT) : null;
        if (txt == null) return null;
        Object tag = txt.getTag(R.id.tag_acao_bot_topo);
        if (tag instanceof AcaoBotView) return (AcaoBotView) tag;
        if (!criar) return null;
        View viewCarta = carta.view(CartaBase.VIEW_CARTA);
        AcaoBotView v = new AcaoBotView(viewCarta.getContext(), viewCarta);
        txt.setTag(R.id.tag_acao_bot_topo, v);
        return v;
    }

    // ===================== Conteúdo =====================

    private void renderizar() {
        int altura = Math.max(8, Math.round(carta.getWidth() * ALTURA_REL));
        if (altura == alturaRenderizada) return;
        alturaRenderizada = altura;
        setTextSize(TypedValue.COMPLEX_UNIT_PX, altura * 0.8f);

        // Medidas dos algarismos: o ícone acompanha a altura deles e fica centrado neles.
        android.graphics.Paint.FontMetricsInt fm = getPaint().getFontMetricsInt();
        android.graphics.Rect digitos = new android.graphics.Rect();
        getPaint().getTextBounds("0123456789", 0, 10, digitos);
        float centroDigitos = (digitos.top + digitos.bottom) / 2f;   // relativo à linha de base
        int tamanhoIcone = Math.max(4, Math.round(digitos.height() * ESCALA_ICONE));
        int tamanhoOrbe = Math.max(3, Math.round(tamanhoIcone * ESCALA_ORBE));

        // O ImageSpan centraliza na linha, e a linha cresce para cima se a imagem passar do texto:
        // acha o deslocamento que leva o centro do ícone ao centro dos algarismos.
        int desloc = 0;
        int topoLinha = fm.ascent;
        for (int i = 0; i < 4; i++) {
            topoLinha = Math.min(fm.ascent, -(tamanhoIcone + desloc));
            desloc = Math.round(centroDigitos - (topoLinha + fm.descent) / 2f);
        }
        int deslocOrbe = Math.round(centroDigitos - (topoLinha + fm.descent) / 2f);
        alturaConteudo = Math.max(1, fm.descent - topoLinha);

        SpannableStringBuilder texto = new SpannableStringBuilder(valor + "\u200A");
        texto.append(Suporte.montarTextoImagem(getContext(), tamanhoIcone, desloc,
                TextoImagem.imagem(drawableIcone)));
        if (orbes > 0) {
            TextoImagem[] partes = new TextoImagem[orbes];
            for (int i = 0; i < orbes; i++) partes[i] = TextoImagem.imagem(R.drawable.orbe);
            texto.append(Suporte.montarTextoImagem(getContext(), tamanhoOrbe, deslocOrbe, partes));
        }
        setText(texto);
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
            pai.addView(this, new ViewGroup.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, 1));
        }
        setVisibility(INVISIBLE);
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
        animate().cancel();
        pulsando = false;
        super.onDetachedFromWindow();
    }

    private void acompanharCarta() {
        if (!ativa) {
            if (getVisibility() != GONE) setVisibility(GONE);
            return;
        }
        int largura = carta.getWidth();
        int altura = carta.getHeight();
        boolean mostrar = carta.getVisibility() == VISIBLE && carta.getParent() == getParent()
                && largura > 0 && altura > 0;
        int visibilidade = mostrar ? VISIBLE : INVISIBLE;
        if (getVisibility() != visibilidade) setVisibility(visibilidade);
        if (!mostrar) return;

        renderizar();
        int alturaLinha = alturaConteudo;
        ViewGroup.LayoutParams lp = getLayoutParams();
        if (lp != null && lp.height != alturaLinha) {
            lp.height = alturaLinha;
            setLayoutParams(lp);
        }
        float escalaX = carta.getScaleX();
        float escalaY = carta.getScaleY();
        // Cantos visuais da carta (a escala é em volta do pivô dela).
        float topoCarta = carta.getY() + carta.getPivotY() * (1f - escalaY);
        float esquerdaCarta = carta.getX() + carta.getPivotX() * (1f - escalaX);
        // Topo da barra de vida (mesmas medidas da BarraVidaView), e a linha logo acima dela.
        float alturaBarra = Math.max(8, Math.round(largura * BarraVidaView.ALTURA_REL)) * escalaY;
        float topoBarra = topoCarta - largura * BarraVidaView.ESPACO_REL * escalaY - alturaBarra;
        float espaco = largura * ESPACO_REL * escalaY;
        setPivotX(0f);
        setPivotY(alturaLinha);
        definir(getScaleX(), escalaX, this::setScaleX);
        definir(getScaleY(), escalaY, this::setScaleY);
        definir(getX(), esquerdaCarta, this::setX);
        definir(getY(), topoBarra - espaco - alturaLinha, this::setY);
        if (!pulsando) definir(getAlpha(), carta.getAlpha(), this::setAlpha);
        definir(getTranslationZ(), carta.getTranslationZ() + carta.getElevation(), this::setTranslationZ);
    }

    private interface Setter { void set(float v); }

    private static void definir(float atual, float novo, Setter setter) {
        if (Math.abs(atual - novo) > 0.01f) setter.set(novo);
    }
}
