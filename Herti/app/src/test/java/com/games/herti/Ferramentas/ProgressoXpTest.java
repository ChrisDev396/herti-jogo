package com.games.herti.Ferramentas;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import com.games.herti.Baralho;

import org.junit.Test;

/** Evolução das cartas: cristais pedidos por nível e o XP antigo, que continua valendo. */
public class ProgressoXpTest {

    /** Cada carta de cristal vale 10 de XP: do nível 1 ao 6 são 10, 20, 35, 50 e 70 cartas. */
    @Test
    public void cristaisPorNivel() {
        assertEquals(6, Progresso.NIVEL_MAXIMO);
        int[] esperado = {10, 20, 35, 50, 70};
        for (int i = 0; i < esperado.length; i++) {
            assertEquals(esperado[i], Progresso.cristaisQueFaltam(Progresso.XP_PARA_PROXIMO_NIVEL[i], 0));
        }
    }

    /** O XP que a carta já tinha desconta dos cristais pedidos, arredondando para cima. */
    @Test
    public void xpJaGanhoDescontaDosCristais() {
        assertEquals(4, Progresso.cristaisQueFaltam(100, 60));
        assertEquals(4, Progresso.cristaisQueFaltam(100, 65));
        assertEquals(1, Progresso.cristaisQueFaltam(100, 99));
        assertEquals(0, Progresso.cristaisQueFaltam(100, 100));
        assertEquals(0, Progresso.cristaisQueFaltam(100, 250));
    }

    /** Pacotes maiores saem mais baratos por carta de cristal. */
    @Test
    public void pacotesDeCristais() {
        int[][] esperado = {{10, 100, 0}, {40, 300, 25}, {120, 600, 50}};
        assertEquals(esperado.length, Progresso.PACOTES_CRISTAIS.length);
        for (int i = 0; i < esperado.length; i++) {
            Progresso.Pacote pacote = Progresso.PACOTES_CRISTAIS[i];
            assertEquals(esperado[i][0], pacote.quantidade);
            assertEquals(esperado[i][1], pacote.custo);
            assertEquals(esperado[i][2], pacote.descontoSobre(Progresso.PACOTES_CRISTAIS[0]));
        }
    }

    /** Cada nível antes do máximo precisa ter XP e custo em ouro definidos. */
    @Test
    public void xpECustoCobremTodosOsNiveis() {
        assertEquals(Progresso.NIVEL_MAXIMO - 1, Progresso.XP_PARA_PROXIMO_NIVEL.length);
        assertEquals(Progresso.NIVEL_MAXIMO - 1, Progresso.CUSTO_EVOLUIR.length);
    }

    @Test
    public void sobraAoEvoluir_levaOExcedenteParaOProximoNivel() {
        assertEquals(40, Progresso.sobraAoEvoluir(1, 140));
        assertEquals(0, Progresso.sobraAoEvoluir(1, 100));
        // 1850 acumulado no nível 1 → sobra 1750 no nível 2, 1550 no 3, 1200 no 4, 700 no 5.
        assertEquals(1750, Progresso.sobraAoEvoluir(1, 1850));
        assertEquals(1550, Progresso.sobraAoEvoluir(2, 1750));
        assertEquals(1200, Progresso.sobraAoEvoluir(3, 1550));
        assertEquals(700, Progresso.sobraAoEvoluir(4, 1200));
    }

    @Test
    public void nomeAtualCarta_trocaSoAsCartasRenomeadas() {
        assertEquals("carta_gume_do_trovao", Progresso.nomeAtualCarta("carta_trovao"));
        assertEquals("carta_cetro_vampirico", Progresso.nomeAtualCarta("cajado"));
        assertEquals("carta_clava", Progresso.nomeAtualCarta("carta_clava"));
        // Cartas que não mudaram ficam como estão.
        assertEquals("carta_lua", Progresso.nomeAtualCarta("carta_lua"));
        assertEquals("magia1", Progresso.nomeAtualCarta("magia1"));
        assertEquals("", Progresso.nomeAtualCarta(""));
    }

    /** O que foi salvo com o id antigo (sem "carta_") tem que cair numa carta que existe hoje. */
    @Test
    public void cartasDoJogador_seguemOPadraoCarta() {
        for (Baralho.CartaDados carta : Baralho.colecao) {
            if (!carta.isTipo("arma")) continue;
            assertTrue(carta.nome, carta.nome.startsWith("carta_"));
        }
        for (String antigo : new String[]{"clava", "fantasma", "machado", "bola_fogo", "baunica_b", "souzar_a",
                "cetro_vampirico", "gume_do_trovao", "magia3", "pocao", "anel", "veneno"}) {
            assertEquals("carta_" + antigo, Progresso.nomeAtualCarta(antigo));
            assertEquals("carta_" + antigo, Baralho.buscarPorNome("carta_" + antigo).nome);
        }
        // Reforço está desativado (27/12/2026), mas o progresso salvo continua sendo convertido.
        assertEquals("carta_reforco", Progresso.nomeAtualCarta("reforco"));
        // Mana Pura também (desativada em 28/12/2026).
        assertEquals("carta_mana", Progresso.nomeAtualCarta("mana"));
    }
}
