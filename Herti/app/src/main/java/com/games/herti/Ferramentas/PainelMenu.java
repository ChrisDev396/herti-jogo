package com.games.herti.Ferramentas;

import android.content.Context;
import android.graphics.Typeface;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.core.content.ContextCompat;

import com.games.herti.R;

/**
 * Painéis do menu no estilo escuro: fundo azul-ardósia de cantos arredondados, faixa de título à esquerda,
 * filete dourado sob o título e marcadores em losango (amarelo = selecionado).
 * Usado na escolha de deck (HomeFragment) e nas configurações/idioma (MenuActivity).
 */
public final class PainelMenu {
    private static final String TAG_CONTEUDO = "painel_menu_conteudo";

    private PainelMenu() {
    }

    /** Painel com faixa de título; os itens vão em {@link #conteudo(LinearLayout)}. */
    public static LinearLayout criar(Context context, String titulo) {
        LinearLayout painel = new LinearLayout(context);
        painel.setOrientation(LinearLayout.VERTICAL);
        painel.setBackgroundResource(R.drawable.bg_painel_menu);
        int borda = Math.max(1, TamanhoUI.px(context, 1));
        painel.setPadding(borda, borda, borda, borda);
        painel.setClickable(true);
        painel.setElevation(TamanhoUI.px(context, 12));

        TextView txtTitulo = new TextView(context);
        txtTitulo.setText(titulo);
        txtTitulo.setTextColor(cor(context, R.color.ui_texto));
        txtTitulo.setTypeface(FonteIdioma.getTypefaceComFallback(context,
                R.font.averiaseriflibre_regular, Typeface.BOLD));
        TamanhoUI.aplicarTexto(txtTitulo, 19);
        txtTitulo.setGravity(Gravity.CENTER_VERTICAL | Gravity.START);
        txtTitulo.setBackgroundResource(R.drawable.bg_cabecalho_painel);
        int px16 = TamanhoUI.px(context, 16);
        txtTitulo.setPadding(px16, TamanhoUI.px(context, 11), px16, TamanhoUI.px(context, 11));
        painel.addView(txtTitulo, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT));

        painel.addView(criarFileteDestaque(context), new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, TamanhoUI.px(context, 2)));

        LinearLayout conteudo = new LinearLayout(context);
        conteudo.setTag(TAG_CONTEUDO);
        conteudo.setOrientation(LinearLayout.VERTICAL);
        int px14 = TamanhoUI.px(context, 14);
        conteudo.setPadding(px14, px14, px14, TamanhoUI.px(context, 8));
        painel.addView(conteudo, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT));
        return painel;
    }

    /** Título da faixa (quem precisar pode centralizar ou pôr o losango). */
    public static TextView titulo(LinearLayout painel) {
        return (TextView) painel.getChildAt(0);
    }

    public static LinearLayout conteudo(LinearLayout painel) {
        return painel.findViewWithTag(TAG_CONTEUDO);
    }

    public static View criarFileteDestaque(Context context) {
        View filete = new View(context);
        filete.setBackgroundResource(R.drawable.bg_filete_destaque);
        return filete;
    }

    /** Losango à esquerda do texto: amarelo quando selecionado, vazado quando não. */
    public static void aplicarLosango(TextView texto, boolean ativo) {
        texto.setCompoundDrawablesRelativeWithIntrinsicBounds(
                ativo ? R.drawable.ic_losango_ativo : R.drawable.ic_losango, 0, 0, 0);
        texto.setCompoundDrawablePadding(TamanhoUI.px(texto.getContext(), 10));
    }

    /** Ação secundária de rodapé ("Fechar"). */
    public static TextView criarRodape(Context context, String texto) {
        TextView rodape = new TextView(context);
        rodape.setText(texto);
        rodape.setTextColor(cor(context, R.color.ui_texto_apagado));
        rodape.setTypeface(FonteIdioma.getTypefaceComFallback(context,
                R.font.averiaseriflibre_regular, Typeface.BOLD));
        TamanhoUI.aplicarTexto(rodape, 15);
        rodape.setGravity(Gravity.CENTER);
        int px = TamanhoUI.px(context, 10);
        rodape.setPadding(px * 2, px, px * 2, px);
        return rodape;
    }

    public static LinearLayout.LayoutParams paramsRodape(Context context) {
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        params.gravity = Gravity.CENTER_HORIZONTAL;
        params.topMargin = TamanhoUI.px(context, 6);
        return params;
    }

    public static int cor(Context context, int res) {
        return ContextCompat.getColor(context, res);
    }
}
