package com.games.herti.Ferramentas;

import org.junit.Test;

import static org.junit.Assert.*;

public class RaiosConectadosViewTest {

    private static String pares(float... centros) {
        float[] alvos = new float[centros.length * 2];
        for (int i = 0; i < centros.length / 2; i++) {
            alvos[i * 4] = centros[i * 2];
            alvos[i * 4 + 1] = centros[i * 2 + 1];
        }
        StringBuilder s = new StringBuilder();
        for (int[] p : RaiosConectadosView.ligacoes(alvos)) s.append(p[0]).append(p[1]).append(' ');
        return s.toString().trim();
    }

    @Test public void umaCartaSoNaoTemConexao() {
        assertEquals("", pares(100, 100));
    }

    @Test public void emFilaCadaUmaLigaNaVizinha() {
        assertEquals("01 12", pares(100, 100, 300, 100, 500, 100));
    }

    @Test public void emTrianguloTodasSeLigam() {
        assertEquals("01 02 12", pares(300, 100, 180, 320, 420, 320));
    }
}
