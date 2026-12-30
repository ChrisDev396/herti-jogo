package com.games.herti.Ferramentas;

/** Ajudas de cor da interface. As peças (painéis, botões, barras) ficam no {@link EstiloDrawable}. */
public final class EstiloUI {
    private EstiloUI() {
    }

    /** Mesma cor com outra opacidade. */
    public static int alfa(int cor, int alfa) {
        return (cor & 0x00FFFFFF) | (alfa << 24);
    }
}
