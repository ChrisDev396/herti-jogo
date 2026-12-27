package com.games.herti.Ferramentas;

import android.content.Context;
import android.util.TypedValue;
import android.util.DisplayMetrics;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.constraintlayout.widget.ConstraintLayout;

import com.games.herti.R;

/** Fonte unica de tamanho da interface, baseada na largura calculada das cartas. */
public final class TamanhoUI {
    private static final float LARGURA_CARTA_REFERENCIA_DP = 116.67f;
    private static float escala = 1f;
    public static DisplayMetrics displayMetrics = new DisplayMetrics();
    public static int width;
    public static int height;
    public static int largura;
    public static int altura;

    private TamanhoUI() {
    }

    public static void inicializar(Context context) {
        if (context == null) return;
        float density = context.getResources().getDisplayMetrics().density;
        int larguraCarta = largura > 0 ? largura : Math.max(1, displayMetrics.widthPixels / 3);
        escala = Math.max(0.1f, (larguraCarta / density) / LARGURA_CARTA_REFERENCIA_DP);
    }

    /** Mantem exatamente o calculo de area e carta que antes ficava no Suporte. */
    public static void calcularCartas(int widthPixels, int heightPixels) {
        int larguraDesejada = 100;
        int alturaDesejada = 228;
        float escalaLargura = widthPixels / (float) larguraDesejada;
        float escalaAltura = heightPixels / (float) alturaDesejada;
        float escalaCalculada = Math.min(escalaLargura, escalaAltura);

        width = (int) (larguraDesejada * escalaCalculada);
        height = (int) (alturaDesejada * escalaCalculada);
        largura = (int) (width / 3f);
        altura = (int) (height / 4.7f);
    }

    public static ConstraintLayout.LayoutParams getTamanhoCarta(boolean resultado) {
        int larguraCartaPx = resultado ? (int) (width / 3.7f) : largura;
        int alturaCartaPx = resultado ? (int) (height / 5.80f) : altura;
        ConstraintLayout.LayoutParams params = new ConstraintLayout.LayoutParams(larguraCartaPx, alturaCartaPx);
        params.topToTop = ConstraintLayout.LayoutParams.PARENT_ID;
        params.startToStart = ConstraintLayout.LayoutParams.PARENT_ID;
        return params;
    }

    public static ConstraintLayout.LayoutParams getTamanhoCartaBaralho(int indice, boolean temMargens) {
        return getTamanhoCartaBaralho(indice, temMargens, 3);
    }

    public static ConstraintLayout.LayoutParams getTamanhoCartaBaralho(int indice, boolean temMargens, int colunas) {
        int margem = temMargens ? (width * 2) / 100 : 0;
        int larguraCartaPx = (int) ((width - (margem * colunas)) / (float) colunas);
        float proporcaoCarta = largura > 0 ? altura / (float) largura : 1.45f;
        ConstraintLayout.LayoutParams params = new ConstraintLayout.LayoutParams(
                larguraCartaPx,
                (int) (larguraCartaPx * proporcaoCarta)
        );
        params.topToTop = ConstraintLayout.LayoutParams.PARENT_ID;
        params.startToStart = ConstraintLayout.LayoutParams.PARENT_ID;
        if (temMargens) params.leftMargin = margem;
        return params;
    }

    public static ConstraintLayout.LayoutParams getParamsBaralho(int indice, boolean player, boolean resultado) {
        ConstraintLayout.LayoutParams params = getTamanhoCarta(resultado);
        int espacamento = (width * 2) / 100;
        int espacamentoTop = (int) ((width * 2.5f) / 100);
        int centroX = (displayMetrics.widthPixels / 2) - (params.width / 2);
        int coluna = player
                ? (indice <= 2 ? 2 - indice : indice - 3)
                : (indice <= 2 ? 2 - indice : 5 - indice);

        params.leftMargin = coluna == 0 ? centroX - params.width - espacamento
                : coluna == 1 ? centroX : centroX + params.width + espacamento;
        if (player) {
            params.topMargin = indice > 2
                    ? (height / 2) + ((params.height * 25) / 100)
                    : (height / 2) + params.height + ((params.height * 25) / 100) + espacamentoTop;
        } else {
            params.topMargin = indice > 2
                    ? (height / 2) - (params.height * 2) - ((params.height * 25) / 100) - espacamentoTop
                    : (height / 2) - params.height - ((params.height * 25) / 100);
        }
        return params;
    }

    public static ConstraintLayout.LayoutParams getParamsCartaPreview(boolean itemInfoDrop, Context context) {
        int larguraDp = itemInfoDrop ? 55 : 82;
        int alturaDp = itemInfoDrop ? 80 : 120;
        ConstraintLayout.LayoutParams params = new ConstraintLayout.LayoutParams(
                px(context, larguraDp), px(context, alturaDp)
        );
        params.startToStart = ConstraintLayout.LayoutParams.PARENT_ID;
        params.endToEnd = ConstraintLayout.LayoutParams.PARENT_ID;
        params.topToTop = ConstraintLayout.LayoutParams.PARENT_ID;
        params.bottomToBottom = ConstraintLayout.LayoutParams.PARENT_ID;
        return params;
    }

    public static int px(Context context, float dp) {
        if (context == null) return Math.round(dp * escala);
        return Math.max(0, Math.round(dp * context.getResources().getDisplayMetrics().density * escala));
    }

    public static float textoPx(Context context, float sp) {
        if (context == null) return sp * escala;
        return sp * context.getResources().getDisplayMetrics().scaledDensity * escala;
    }

    public static int sp(float valor) {
        return Math.max(1, Math.round(valor * escala));
    }

    public static void aplicarTexto(TextView texto, float sp) {
        if (texto != null) {
            texto.setTextSize(TypedValue.COMPLEX_UNIT_PX, textoPx(texto.getContext(), sp));
        }
    }

    /** Aplica a escala aos valores declarados no XML uma unica vez. */
    public static void aplicarLayout(View raiz) {
        if (raiz == null || Boolean.TRUE.equals(raiz.getTag(R.id.tag_tamanho_ui_aplicado))) return;
        aplicarRecursivo(raiz);
    }

    private static void aplicarRecursivo(View view) {
        if (Boolean.TRUE.equals(view.getTag(R.id.tag_tamanho_ui_aplicado))) return;
        view.setTag(R.id.tag_tamanho_ui_aplicado, true);

        ViewGroup.LayoutParams params = view.getLayoutParams();
        if (params != null) {
            if (params.width > 0) params.width = escalarPx(params.width);
            if (params.height > 0) params.height = escalarPx(params.height);
            if (params instanceof ViewGroup.MarginLayoutParams) {
                ViewGroup.MarginLayoutParams margens = (ViewGroup.MarginLayoutParams) params;
                margens.leftMargin = escalarPx(margens.leftMargin);
                margens.topMargin = escalarPx(margens.topMargin);
                margens.rightMargin = escalarPx(margens.rightMargin);
                margens.bottomMargin = escalarPx(margens.bottomMargin);
            }
            view.setLayoutParams(params);
        }

        view.setPadding(escalarPx(view.getPaddingLeft()), escalarPx(view.getPaddingTop()),
                escalarPx(view.getPaddingRight()), escalarPx(view.getPaddingBottom()));
        view.setMinimumWidth(escalarPx(view.getMinimumWidth()));
        view.setMinimumHeight(escalarPx(view.getMinimumHeight()));

        if (view instanceof TextView) {
            TextView texto = (TextView) view;
            texto.setTextSize(TypedValue.COMPLEX_UNIT_PX, texto.getTextSize() * escala);
            texto.setLineSpacing(texto.getLineSpacingExtra() * escala, texto.getLineSpacingMultiplier());
        }

        if (view instanceof ViewGroup) {
            ViewGroup grupo = (ViewGroup) view;
            for (int indice = 0; indice < grupo.getChildCount(); indice++) {
                aplicarRecursivo(grupo.getChildAt(indice));
            }
        }
    }

    private static int escalarPx(int valorPx) {
        return valorPx > 0 ? Math.max(1, Math.round(valorPx * escala)) : valorPx;
    }
}
