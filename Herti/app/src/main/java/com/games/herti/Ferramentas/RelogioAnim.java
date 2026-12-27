package com.games.herti.Ferramentas;

import android.animation.ValueAnimator;
import android.os.Build;
import android.os.SystemClock;

/**
 * Relógio das animações desenhadas à mão (Canvas): anda junto com a escala de animação do
 * sistema ("Escala de duração do Animator"), como os ValueAnimator. Com escala 1 é igual a
 * {@link SystemClock#uptimeMillis()}; com escala 5 tudo fica 5× mais lento (usado para gravar
 * as animações em câmera lenta no emulador).
 */
public final class RelogioAnim {

    private RelogioAnim() {
    }

    public static float escala() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return 1f;
        float e = ValueAnimator.getDurationScale();
        return e > 0.01f ? e : 1f;
    }

    /** Tempo em ms (dividido pela escala). */
    public static long agora() {
        return (long) (SystemClock.uptimeMillis() / escala());
    }

    /** Converte uma espera de animação (ms) para o tempo real, multiplicando pela escala. */
    public static long ms(long ms) {
        return (long) (ms * escala());
    }
}
