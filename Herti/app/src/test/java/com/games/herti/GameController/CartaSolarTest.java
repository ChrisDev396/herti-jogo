package com.games.herti.GameController;

import android.content.Context;

import com.games.herti.Baralho;
import com.games.herti.Ferramentas.ControleValores;
import com.games.herti.GameController.Efeitos.PassivaNova;

import org.junit.Test;

import java.lang.reflect.Constructor;
import java.lang.reflect.Method;
import java.util.Arrays;
import java.util.List;

import static org.junit.Assert.*;

/** Solar (carta_solar): derrete a defesa de todos os inimigos e causa o dano inteiro na vida de cada um. */
public class CartaSolarTest {

    private static CartaBase carta(String nome, int vida) {
        CartaBase carta = new CartaBase(nome, null, null, (ControleValores) null, null, null);
        carta.tipo = Baralho.buscarPorNome(nome).tipo;
        carta.vida = vida;
        return carta;
    }

    private static void acoes(CartaBase carta, HabilidadeUnidade... acoes) {
        carta.acoesTurno.clear();
        for (HabilidadeUnidade h : acoes) carta.acoesTurno.add(h.getId());
    }

    /** Chama o efeito direto: aoJogarCarta toca som, e a classe Sons não roda fora do Android. */
    private static void lancar(List<CartaBase> inimigos, boolean[] terminou) throws Exception {
        CartaBase solar = carta("carta_solar", 0);
        solar.dano = 20;
        Class<?> tipo = Class.forName(PassivaNova.class.getName() + "$ContextoHabilidade");
        Constructor<?> criar = tipo.getDeclaredConstructor(CartaBase.class, CartaBase.class, List.class,
                Context.class, Runnable.class, Runnable.class, float.class, float.class);
        criar.setAccessible(true);
        Runnable fim = () -> terminou[0] = true;
        Object contexto = criar.newInstance(solar, null, inimigos, null, null, fim, Float.NaN, Float.NaN);
        Method efeito = PassivaNova.class.getDeclaredMethod("animarSolar", tipo);
        efeito.setAccessible(true);
        efeito.invoke(new PassivaNova(null), contexto);
    }

    @Test public void derreteADefesaDeTodosEODanoEntraInteiro() throws Exception {
        CartaBase minion = carta("minion3", 330);
        CartaBase sub1 = carta("subminion1", 70);
        CartaBase sub3 = carta("subminion3", 100);
        acoes(minion, HabilidadeUnidade.ATAQUE, HabilidadeUnidade.DEFESA);
        acoes(sub1, HabilidadeUnidade.ATAQUE);
        acoes(sub3, HabilidadeUnidade.DEFESA);
        minion.defesaBotAtual = 60;
        sub3.defesaBotAtual = 5;
        boolean[] terminou = {false};
        lancar(Arrays.asList(minion, sub1, sub3), terminou);
        assertEquals(310, minion.vida);
        assertEquals(50, sub1.vida);
        assertEquals(80, sub3.vida);
        assertEquals(0, minion.defesaBotAtual);
        assertEquals(0, sub3.defesaBotAtual);
        assertFalse(minion.acaoCancelada);
        assertFalse(sub1.acaoCancelada);
        assertTrue(terminou[0]);
    }

    @Test public void mataQuemSoSobreviviaPelaDefesa() throws Exception {
        CartaBase sub = carta("subminion3", 20);
        acoes(sub, HabilidadeUnidade.DEFESA);
        sub.defesaBotAtual = 25;
        boolean[] terminou = {false};
        lancar(Arrays.asList(sub), terminou);
        assertTrue(sub.cemiterio);
        assertTrue(terminou[0]);
    }

    @Test public void naoUsaMira() {
        assertFalse(Baralho.exigeAlvo("carta_solar"));
    }
}
