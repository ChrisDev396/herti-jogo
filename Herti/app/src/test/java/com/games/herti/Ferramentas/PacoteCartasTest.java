package com.games.herti.Ferramentas;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.Random;

/** Pacote de cartas sorteado carta a carta: no máximo 3 cartas diferentes, somando o tamanho do pacote. */
public class PacoteCartasTest {

    private static final List<String> TODAS = Arrays.asList(
            "carta_clava", "kit", "carta_machado", "carta_pocao", "carta_fantasma", "carta_bola_fogo", "belia_a", "veigar_a");

    private static int soma(Map<String, Integer> saiu) {
        int total = 0;
        for (int qtd : saiu.values()) total += qtd;
        return total;
    }

    @Test
    public void nuncaPassaDeTresTiposESomaOTamanho() {
        Random rnd = new Random(42);
        for (int tamanho : new int[]{10, 40, 120}) {
            for (int n = 0; n < 500; n++) {
                Map<String, Integer> saiu = Progresso.sortearPacote(TODAS, tamanho, rnd);
                assertTrue(saiu.size() >= 1 && saiu.size() <= 3);
                assertEquals(tamanho, soma(saiu));
                for (int qtd : saiu.values()) assertTrue(qtd >= 1);
            }
        }
    }

    @Test
    public void primeiraCartaSorteadaFicaNaPrimeiraPosicao() {
        // Com a mesma semente, a 1ª carta do sorteio é a 1ª chave do resultado.
        Random a = new Random(5);
        String primeira = TODAS.get(a.nextInt(TODAS.size()));
        Map<String, Integer> saiu = Progresso.sortearPacote(TODAS, 10, new Random(5));
        assertEquals(primeira, saiu.keySet().iterator().next());
    }

    @Test
    public void comUmaCartaSoTudoVaiParaEla() {
        Map<String, Integer> saiu = Progresso.sortearPacote(Arrays.asList("carta_clava"), 10, new Random(1));
        assertEquals(1, saiu.size());
        assertEquals(10, (int) saiu.get("carta_clava"));
    }
}
