package com.games.herti.Ferramentas;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import com.games.herti.Baralho;

import org.junit.Test;

/** XP das cartas: o que passa da barra fica acumulado e segue para os próximos níveis. */
public class ProgressoXpTest {

    @Test
    public void xpAteNivelMaximo_somaOsNiveisQueFaltam() {
        // 100 + 200 + 350 + 500
        assertEquals(1150, Progresso.xpAteNivelMaximo(1));
        assertEquals(1050, Progresso.xpAteNivelMaximo(2));
        assertEquals(850, Progresso.xpAteNivelMaximo(3));
        assertEquals(500, Progresso.xpAteNivelMaximo(4));
        assertEquals(0, Progresso.xpAteNivelMaximo(Progresso.NIVEL_MAXIMO));
    }

    @Test
    public void acumularXp_passaDaBarraSemPerder() {
        // Nível 1 (barra de 100) com 60 de XP ganha 80: fica 140, não para em 100.
        assertEquals(140, Progresso.acumularXp(1, 60, 80));
    }

    @Test
    public void acumularXp_paraNoNecessarioParaONivelMaximo() {
        assertEquals(1150, Progresso.acumularXp(1, 1000, 500));
        assertEquals(500, Progresso.acumularXp(4, 450, 200));
    }

    @Test
    public void sobraAoEvoluir_levaOExcedenteParaOProximoNivel() {
        assertEquals(40, Progresso.sobraAoEvoluir(1, 140));
        assertEquals(0, Progresso.sobraAoEvoluir(1, 100));
        // Pacote grande: 1150 acumulado no nível 1 → sobra 1050 no nível 2, 850 no 3, 500 no 4.
        assertEquals(1050, Progresso.sobraAoEvoluir(1, 1150));
        assertEquals(850, Progresso.sobraAoEvoluir(2, 1050));
        assertEquals(500, Progresso.sobraAoEvoluir(3, 850));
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
                "cetro_vampirico", "gume_do_trovao", "magia3", "pocao", "anel", "veneno", "mana"}) {
            assertEquals("carta_" + antigo, Progresso.nomeAtualCarta(antigo));
            assertEquals("carta_" + antigo, Baralho.buscarPorNome("carta_" + antigo).nome);
        }
        // Reforço está desativado (27/12/2026), mas o progresso salvo continua sendo convertido.
        assertEquals("carta_reforco", Progresso.nomeAtualCarta("reforco"));
    }
}
