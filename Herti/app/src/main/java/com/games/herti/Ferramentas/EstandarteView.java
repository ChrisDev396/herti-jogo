package com.games.herti.Ferramentas;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Path;
import android.widget.FrameLayout;

import androidx.annotation.NonNull;

/** Recorta o conteúdo (a arte da fase) no contorno do estandarte; a moldura fica no foreground. */
public class EstandarteView extends FrameLayout {
    private final Path contorno = new Path();
    private final float d;

    /** {@code estado}: "ativa" (selecionada), "apagada" (bloqueada) ou vazio. */
    public EstandarteView(Context context, String estado) {
        super(context);
        d = getResources().getDisplayMetrics().density;
        setForeground(new EstiloDrawable(getResources(), estado.isEmpty() ? "moldura" : "moldura_" + estado));
    }

    @Override
    protected void onSizeChanged(int w, int h, int antesW, int antesH) {
        super.onSizeChanged(w, h, antesW, antesH);
        EstiloDrawable.contornoEstandarte(contorno, 1.5f * d, 1.5f * d, w - 1.5f * d, h - 2.4f * d, d);
    }

    @Override
    protected void dispatchDraw(@NonNull Canvas canvas) {
        int salvo = canvas.save();
        canvas.clipPath(contorno);
        super.dispatchDraw(canvas);
        canvas.restoreToCount(salvo);
    }
}
