package com.games.herti.Ferramentas;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Path;
import android.widget.FrameLayout;

import androidx.annotation.NonNull;

/** Recorta o conteúdo (a arte da fase) nos cantos arredondados do card; a moldura fica no foreground. */
public class FaseView extends FrameLayout {
    private final Path contorno = new Path();
    private final float d;

    /** {@code estado}: "ativa" (selecionada), "apagada" (bloqueada) ou vazio. */
    public FaseView(Context context, String estado) {
        super(context);
        d = getResources().getDisplayMetrics().density;
        setForeground(new EstiloDrawable(getResources(), estado.isEmpty() ? "moldura" : "moldura_" + estado));
    }

    @Override
    protected void onSizeChanged(int w, int h, int antesW, int antesH) {
        super.onSizeChanged(w, h, antesW, antesH);
        float raio = EstiloDrawable.RAIO_FASE * d;
        contorno.reset();
        contorno.addRoundRect(0, 0, w, h, raio, raio, Path.Direction.CW);
    }

    @Override
    protected void dispatchDraw(@NonNull Canvas canvas) {
        int salvo = canvas.save();
        canvas.clipPath(contorno);
        super.dispatchDraw(canvas);
        canvas.restoreToCount(salvo);
    }
}
