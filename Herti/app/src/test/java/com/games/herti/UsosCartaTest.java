package com.games.herti;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertSame;
import static org.junit.Assert.assertTrue;

import com.games.herti.GameController.ModoSobrevivencia;

import org.junit.Test;

import java.util.Arrays;

/** Cartas com usos limitados: o nível aumenta os usos por partida, não o efeito. */
public class UsosCartaTest {

    @Test
    public void cartaComUsosPorNivelTemEfeitoFixo() {
        Baralho.CartaDados dados = new Baralho.CartaDados("teste", 0, "arma", 2, 1).usosPorNivel(1);
        assertTrue(dados.temLimiteUsos());
        assertEquals(1, dados.usosNoNivel(1));
        assertEquals(2, dados.usosNoNivel(2));
        assertEquals(5, dados.usosNoNivel(5));
        assertEquals(0, dados.bonusDanoNivel(5));
    }

    /** Desativada em 28/12/2026: não existe na coleção nem cai como drop da Sobrevivência. */
    @Test
    public void manaPuraForaDoJogo() {
        assertSame(Baralho.CARTA_VAZIA, Baralho.buscarPorNome("carta_mana"));
        assertFalse(Baralho.isSoDropSobrevivencia("carta_mana"));
        for (String carta : ModoSobrevivencia.sortearDrop(Arrays.asList("carta_clava"))) {
            assertEquals("carta_clava", carta);
        }
    }

    /** Desativadas em 27/12/2026. */
    @Test
    public void reforcoELuaForaDaColecao() {
        for (Baralho.CartaDados dados : Baralho.colecao) {
            assertFalse("carta_reforco".equals(dados.nome));
            assertFalse(Baralho.CARTA_LUA.equals(dados.nome));
        }
    }

    @Test
    public void outrasCartasSemLimiteDeUsos() {
        assertFalse(Baralho.buscarPorNome("carta_clava").temLimiteUsos());
        assertEquals(20, Baralho.buscarPorNome("carta_clava").bonusDanoNivel(5));
    }
}
