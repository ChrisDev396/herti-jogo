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

/** Clava: remove a defesa do alvo antes do dano, sem mexer nas outras ações nem nos outros inimigos. */
public class ClavaDefesaTest {

    private final CartaBase minion = carta("minion1", 270);
    private final CartaBase sub1 = carta("subminion1", 100);
    private final CartaBase sub2 = carta("subminion2", 100);
    private final List<CartaBase> inimigos = Arrays.asList(minion, sub1, sub2);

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

    private boolean lancar(String nome, String metodo, int dano, CartaBase alvo) throws Exception {
        CartaBase jogada = carta(nome, 0);
        jogada.dano = dano;
        jogada.alvoSelecionado = alvo;
        boolean[] terminou = {false};
        Class<?> tipo = Class.forName(PassivaNova.class.getName() + "$ContextoHabilidade");
        Constructor<?> criar = tipo.getDeclaredConstructor(CartaBase.class, CartaBase.class, List.class,
                Context.class, Runnable.class, Runnable.class, float.class, float.class);
        criar.setAccessible(true);
        Runnable fim = () -> terminou[0] = true;
        Object contexto = criar.newInstance(jogada, null, inimigos, null, null, fim,
                Float.NaN, Float.NaN);
        Method efeito = PassivaNova.class.getDeclaredMethod(metodo, tipo);
        efeito.setAccessible(true);
        efeito.invoke(new PassivaNova(null), contexto);
        return terminou[0];
    }

    @Test public void removeADefesaECausaODanoInteiro() throws Exception {
        acoes(minion, HabilidadeUnidade.ATAQUE, HabilidadeUnidade.DEFESA);
        minion.defesaBotAtual = 60;
        sub1.defesaBotAtual = 25;
        assertTrue(lancar("carta_clava", "animarClava", 30, minion));
        assertEquals(0, minion.defesaBotAtual);
        assertEquals(240, minion.vida);
        assertFalse(minion.ataqueDesarmado);
        assertFalse(minion.acaoCancelada);
        assertEquals(25, sub1.defesaBotAtual);
        assertEquals(100, sub1.vida);
    }

    @Test public void semDefesaCausaSoODano() throws Exception {
        assertTrue(lancar("carta_clava", "animarClava", 30, sub1));
        assertEquals(70, sub1.vida);
    }
}
