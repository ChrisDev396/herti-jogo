package com.games.herti;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotSame;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

public class DeckInicialTest {

    @Test
    public void instalacaoNovaComecaComDeckCompleto() {
        String[] deck = Baralho.normalizarDeck(null);
        assertEquals(Baralho.MAX_CARTAS_DECK, Baralho.contarCartas(deck));
        List<String> cartas = Arrays.asList(deck).subList(1, deck.length);
        Set<String> diferentes = new HashSet<>(cartas);
        assertEquals("sem carta repetida", Baralho.MAX_CARTAS_DECK, diferentes.size());
        for (String carta : cartas) {
            assertNotSame(carta + " está ativa", Baralho.CARTA_VAZIA, Baralho.buscarPorNome(carta));
        }
        // O deck passa pela própria validação sem perder cartas.
        assertEquals(Arrays.asList(deck), Arrays.asList(Baralho.normalizarDeck(deck)));
    }

    @Test
    public void cartasDoTutorialFuncionamComoOsPassosDizem() {
        List<String> deck = Arrays.asList(Baralho.normalizarDeck(null));
        assertTrue(deck.contains("carta_clava") && Baralho.exigeAlvo("carta_clava"));
        assertTrue(deck.contains("carta_machado"));
        assertFalse(Baralho.exigeAlvo("carta_machado"));
        // Clava e Anel cabem no primeiro turno, e o Anel segura o ataque inteiro do Minion 1.
        assertTrue(deck.contains("carta_anel"));
        assertEquals(Baralho.MANA_JOGADOR, Baralho.buscarPorNome("carta_clava").mana
                + Baralho.buscarPorNome("carta_anel").mana);
        assertTrue(Baralho.buscarPorNome("carta_anel").armadura >= Baralho.buscarPorNome("minion1").efeito);
    }
}
