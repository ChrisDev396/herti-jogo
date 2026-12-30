package com.games.herti.Ferramentas;

/** Ajudas de cor da interface. As peças (painéis, botões, barras) ficam no {@link EstiloDrawable}. */
public final class EstiloUI {
    private EstiloUI() {
    }

    /** Mesma cor com outra opacidade. */
    public static int alfa(int cor, int alfa) {
        return (cor & 0x00FFFFFF) | (alfa << 24);
    }

    /** Desenho do cristal: 1 = comprido violeta, 2 = gema azul lapidada, 3 = ficha redonda com o cristal gravado. */
    public static int opcaoCristal = 1;

    public static int iconeCristal() {
        return opcaoCristal == 2 ? com.games.herti.R.drawable.ic_cristal_2
                : opcaoCristal == 3 ? com.games.herti.R.drawable.ic_cristal_3 : com.games.herti.R.drawable.ic_cristal;
    }
}
