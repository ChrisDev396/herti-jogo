package com.games.herti;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

/** Mana: o nível aumenta os usos por partida, não o efeito. */
public class UsosCartaTest {

    @Test
    public void manaTemUsosPorNivelEEfeitoFixo() {
        for (String nome : new String[]{"carta_mana"}) {
            Baralho.CartaDados dados = Baralho.buscarPorNome(nome);
            assertTrue(dados.temLimiteUsos());
            assertEquals(1, dados.usosNoNivel(1));
            assertEquals(2, dados.usosNoNivel(2));
            assertEquals(5, dados.usosNoNivel(5));
            assertEquals(0, dados.bonusDanoNivel(5));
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
