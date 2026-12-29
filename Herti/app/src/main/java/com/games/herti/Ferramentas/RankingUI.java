package com.games.herti.Ferramentas;

import android.content.Context;
import android.graphics.Typeface;
import android.view.Gravity;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import com.games.herti.R;

/** Botão do Ranking no menu (modo Sobrevivência), no padrão do botão do Starter Pack. */
public final class RankingUI {

    private static final int OURO = 0xFFE0B54A;
    private static final int OURO_CLARO = 0xFFF6DC8A;
    private static final int ESCURO = 0xFF231806;

    private RankingUI() {
    }

    /** Com a mesma escala de tela que o layout aplica no Premium e no Starter Pack. */
    private static int dp(Context c, float v) {
        return TamanhoUI.px(c, v);
    }

    private static TextView texto(Context c, String s, float sp, int cor) {
        TextView t = new TextView(c);
        t.setText(s);
        t.setTextColor(cor);
        t.setTypeface(FonteIdioma.getTypefaceComFallback(c, R.font.averiaseriflibre_regular, Typeface.BOLD));
        t.setIncludeFontPadding(false);
        TamanhoUI.aplicarTexto(t, sp);
        return t;
    }

    /**
     * Monta o conteúdo do botão (o contêiner vem do layout), igual ao do Starter Pack: círculo
     * {@code bg_botao_oferta} com o ícone e o texto embaixo. A posição vai numa etiqueta dourada no
     * canto de cima, para o texto ficar alinhado com os vizinhos.
     */
    public static void montarBotao(LinearLayout btn, int posicao) {
        Context c = btn.getContext();
        btn.removeAllViews();
        btn.setOrientation(LinearLayout.VERTICAL);
        btn.setGravity(Gravity.CENTER_HORIZONTAL);

        FrameLayout caixa = new FrameLayout(c);
        caixa.setClipChildren(false);
        caixa.setClipToPadding(false);
        ImageView icone = new ImageView(c);
        icone.setBackgroundResource(R.drawable.bg_botao_oferta);
        icone.setDuplicateParentStateEnabled(true);
        icone.setElevation(dp(c, 6));
        icone.setImportantForAccessibility(android.view.View.IMPORTANT_FOR_ACCESSIBILITY_NO);
        int px6 = dp(c, 6);
        icone.setPadding(px6, px6, px6, px6);
        icone.setScaleType(ImageView.ScaleType.FIT_CENTER);
        icone.setImageResource(R.drawable.ic_ranking_trofeu);
        caixa.addView(icone, new FrameLayout.LayoutParams(dp(c, 56), dp(c, 56), Gravity.CENTER_HORIZONTAL));

        TextView etiqueta = texto(c, Textos.t(Textos.RANKING_POSICAO_CURTA, posicao), 10, ESCURO);
        etiqueta.setGravity(Gravity.CENTER);
        etiqueta.setPadding(dp(c, 6), dp(c, 2), dp(c, 6), dp(c, 2));
        etiqueta.setBackground(new FormasRanking.Forma(c, FormasRanking.PILULA, OURO_CLARO, OURO, PainelMenu.cor(c, R.color.ui_fundo_escuro), 1.5f));
        etiqueta.setElevation(dp(c, 8));
        FrameLayout.LayoutParams pe = new FrameLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT,
                ViewGroup.LayoutParams.WRAP_CONTENT, Gravity.TOP | Gravity.END);
        pe.topMargin = -dp(c, 4);
        caixa.addView(etiqueta, pe);
        btn.addView(caixa, new LinearLayout.LayoutParams(dp(c, 72), dp(c, 56)));

        TextView rotulo = texto(c, Textos.t(Textos.RANKING), 12, PainelMenu.cor(c, R.color.menu_ouro));
        rotulo.setShadowLayer(2, 0, 1, 0xCC000000);
        LinearLayout.LayoutParams pr = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        pr.topMargin = dp(c, 4);
        btn.addView(rotulo, pr);
    }
}
