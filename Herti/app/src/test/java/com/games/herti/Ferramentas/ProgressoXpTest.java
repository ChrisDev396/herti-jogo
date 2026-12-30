package com.games.herti.Ferramentas;

import static org.junit.Assert.assertArrayEquals;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import com.games.herti.Baralho;

import org.junit.Test;

/** Evolução das cartas: custa só ouro, e o XP do sistema antigo só define o nível de entrada. */
public class ProgressoXpTest {

    /** Do nível 1 ao 6 são 5 evoluções, cada uma com o seu preço em ouro. */
    @Test
    public void custoEmOuroCobreTodosOsNiveis() {
        assertEquals(6, Progresso.NIVEL_MAXIMO);
        assertArrayEquals(new int[]{50, 100, 150, 200, 250}, Progresso.CUSTO_EVOLUIR);
    }

    /** Quem só tem o XP antigo salvo entra no nível que já tinha. */
    @Test
    public void nivelDoXpAntigo() {
        assertEquals(1, Progresso.nivelDoXpAntigo(0));
        assertEquals(1, Progresso.nivelDoXpAntigo(99));
        assertEquals(2, Progresso.nivelDoXpAntigo(100));
        assertEquals(3, Progresso.nivelDoXpAntigo(300));
        assertEquals(6, Progresso.nivelDoXpAntigo(1850));
        assertEquals(6, Progresso.nivelDoXpAntigo(99999));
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
