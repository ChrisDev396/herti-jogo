package com.games.herti.Ferramentas;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import com.games.herti.Baralho;

import org.junit.Test;

/** XP das cartas: o que passa da barra fica acumulado e segue para os próximos níveis. */
public class ProgressoXpTest {

    @Test
    public void xpAteNivelMaximo_somaOsNiveisQueFaltam() {
        // 100 + 200 + 350 + 500 + 700
        assertEquals(6, Progresso.NIVEL_MAXIMO);
        assertEquals(1850, Progresso.xpAteNivelMaximo(1));
        assertEquals(1750, Progresso.xpAteNivelMaximo(2));
        assertEquals(1550, Progresso.xpAteNivelMaximo(3));
        assertEquals(1200, Progresso.xpAteNivelMaximo(4));
        assertEquals(700, Progresso.xpAteNivelMaximo(5));
        assertEquals(0, Progresso.xpAteNivelMaximo(Progresso.NIVEL_MAXIMO));
    }

    /** Cada nível antes do máximo precisa ter XP e custo em ouro definidos. */
    @Test
    public void xpECustoCobremTodosOsNiveis() {
        assertEquals(Progresso.NIVEL_MAXIMO - 1, Progresso.XP_PARA_PROXIMO_NIVEL.length);
        assertEquals(Progresso.NIVEL_MAXIMO - 1, Progresso.CUSTO_EVOLUIR.length);
    }

    @Test
    public void acumularXp_passaDaBarraSemPerder() {
        // Nível 1 (barra de 100) com 60 de XP ganha 80: fica 140, não para em 100.
        assertEquals(140, Progresso.acumularXp(1, 60, 80));
    }

    @Test
    public void acumularXp_paraNoNecessarioParaONivelMaximo() {
        assertEquals(1850, Progresso.acumularXp(1, 1500, 500));
        assertEquals(700, Progresso.acumularXp(5, 650, 200));
    }

    @Test
    public void sobraAoEvoluir_levaOExcedenteParaOProximoNivel() {
        assertEquals(40, Progresso.sobraAoEvoluir(1, 140));
        assertEquals(0, Progresso.sobraAoEvoluir(1, 100));
        // Pacote grande: 1850 acumulado no nível 1 → sobra 1750 no nível 2, 1550 no 3, 1200 no 4, 700 no 5.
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
