package com.games.herti;

import static org.junit.Assert.assertArrayEquals;
import static org.junit.Assert.assertEquals;

import org.junit.Test;

/** Dano e vida por nível: a fase 1 usa a base; depois soma (fase x valor por nível) - valor por nível. */
public class AtributosPorFaseTest {

    @Test
    public void fase1UsaOsStatusBase() {
        Baralho.CartaDados bot = new Baralho.CartaDados("teste", 18, "unidade", 2, 0).porNivel(1, 4);
        assertEquals(0, bot.bonusVidaFase(1));
        assertEquals(0, bot.bonusDanoFase(1));
    }

    @Test
    public void cadaFaseAcimaSomaOsValoresPorNivel() {
        Baralho.CartaDados bot = new Baralho.CartaDados("teste", 18, "unidade", 2, 0).porNivel(1, 4);
        // Fase 2 = base + 1x, fase 3 = base + 2x, fase 6 = base + 5x.
        assertEquals(4, bot.bonusVidaFase(2));
        assertEquals(1, bot.bonusDanoFase(2));
        assertEquals(8, bot.bonusVidaFase(3));
        assertEquals(2, bot.bonusDanoFase(3));
        assertEquals(20, bot.bonusVidaFase(6));
        assertEquals(5, bot.bonusDanoFase(6));
    }

    @Test
    public void defesaPorNivelSegueAMesmaRegra() {
        Baralho.CartaDados bot = new Baralho.CartaDados("teste", 18, "unidade", 2, 0, 5).porNivel(1, 4, 3);
        assertEquals(0, bot.bonusDefesaFase(1));
        assertEquals(3, bot.bonusDefesaFase(2));
        assertEquals(15, bot.bonusDefesaFase(6));
        assertArrayEquals(new int[]{18 + 8, 2 + 2, 5 + 6}, bot.statusNaFase(3));
    }

    @Test
    public void semValoresPorNivelNaoCresce() {
        Baralho.CartaDados bot = new Baralho.CartaDados("teste", 18, "unidade", 2, 0);
        assertEquals(0, bot.bonusVidaFase(5));
        assertEquals(0, bot.bonusDanoFase(5));
    }

    @Test
    public void cartaDoJogadorSomaDanoPorNivelAcimaDoPrimeiro() {
        Baralho.CartaDados carta = new Baralho.CartaDados("teste", 7, "arma", 3, 1).porNivelCarta(2);
        // Nível 1 = base; nível 2 = base + 2; nível 5 = base + 4 x 2.
        assertEquals(0, carta.bonusDanoNivel(1));
        assertEquals(2, carta.bonusDanoNivel(2));
        assertEquals(4, carta.bonusDanoNivel(3));
        assertEquals(8, carta.bonusDanoNivel(5));
    }

    @Test
    public void cartaDeDefesaCresceComONivel() {
        Baralho.CartaDados carta = new Baralho.CartaDados("teste", 7, "arma", 0, 1, 20).defesaPorNivelCarta(5);
        // Nível 1 = base; depois (defesa por nível x nível) - defesa por nível.
        assertEquals(0, carta.bonusDefesaNivel(1));
        assertEquals(5, carta.bonusDefesaNivel(2));
        assertEquals(20, carta.bonusDefesaNivel(5));
        assertEquals(0, carta.bonusDanoNivel(5));
    }

    @Test
    public void anelEVenenoCrescemNaDefesa() {
        assertEquals(40, Baralho.buscarPorNome("carta_anel").bonusDefesaNivel(5));
        assertEquals(20, Baralho.buscarPorNome("carta_veneno").bonusDefesaNivel(5));
    }

    @Test
    public void cartaSemValorUsaUmPorNivelSeTiverEfeito() {
        assertEquals(Baralho.ESCALA, new Baralho.CartaDados("teste", 7, "arma", 3, 1).getDanoPorNivelCarta());
        assertEquals(0, new Baralho.CartaDados("carta_anel", 7, "arma", 0, 2, 5).bonusDanoNivel(4));
    }
}
