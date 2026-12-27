package com.games.herti;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

public class CartaLuaTest {
    @Test public void danoMultiplicaPelaManaDeAntesDePagar() {
        int dano = 15;
        assertEquals(3 * dano, Baralho.danoPorMana("carta_lua", dano, 3));
        assertEquals(5 * dano, Baralho.danoPorMana("carta_lua", dano, 5));
        assertEquals(dano, Baralho.danoPorMana("carta_lua", dano, 1));
    }

    @Test public void semManaValeComoUma() {
        assertEquals(15, Baralho.danoPorMana("carta_lua", 15, 0));
    }

    @Test public void outrasCartasNaoMudam() {
        assertEquals(30, Baralho.danoPorMana("carta_clava", 30, 3));
        assertTrue(Baralho.exigeAlvo("carta_lua"));
    }
}
