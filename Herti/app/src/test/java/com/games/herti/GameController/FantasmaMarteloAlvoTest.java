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

/** Fantasma e Martelo: só o alvo escolhido leva o dano; o Martelo também tira o ataque dele. */
public class FantasmaMarteloAlvoTest {

    private final CartaBase minion = carta("minion1", 270);
    private final CartaBase sub1 = carta("subminion1", 100);
    private final CartaBase sub2 = carta("subminion2", 100);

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
        Object contexto = criar.newInstance(jogada, null, Arrays.asList(minion, sub1, sub2), null, null, fim,
                Float.NaN, Float.NaN);
        Method efeito = PassivaNova.class.getDeclaredMethod(metodo, tipo);
        efeito.setAccessible(true);
        efeito.invoke(new PassivaNova(null), contexto);
        return terminou[0];
    }

    @Test public void osDoisUsamMira() {
        assertTrue(Baralho.exigeAlvo("carta_fantasma"));
        assertTrue(Baralho.exigeAlvo("carta_souzar_a"));
    }

    @Test public void fantasmaSoAcertaOAlvoENaoTiraAcoes() throws Exception {
        acoes(sub1, HabilidadeUnidade.ATAQUE);
        assertTrue(lancar("carta_fantasma", "animarFantasma", 30, sub1));
        assertEquals(70, sub1.vida);
        assertEquals(270, minion.vida);
        assertEquals(100, sub2.vida);
        assertFalse(sub1.ataqueDesarmado);
    }

    @Test public void soOFantasmaSobeODanoACadaUso() {
        Baralho.CartaDados dados = Baralho.buscarPorNome("carta_fantasma");
        assertTrue(dados.getValorEfeito() > 0);
        assertEquals(dados.getValorEfeito(), Baralho.danoExtraPorUso("carta_fantasma", 1));
        assertEquals(dados.getValorEfeito() + 4 * dados.getValorEfeitoPorNivel(),
                Baralho.danoExtraPorUso("carta_fantasma", 5));
        assertEquals(0, Baralho.danoExtraPorUso("carta_clava", 5));
        assertEquals(0, Baralho.danoExtraPorUso("minion2", 5));
        assertEquals(0, Baralho.danoExtraPorUso(null, 1));
    }

    @Test public void marteloAcertaETiraOAtaqueSoDoAlvo() throws Exception {
        acoes(minion, HabilidadeUnidade.ATAQUE, HabilidadeUnidade.DEFESA);
        acoes(sub1, HabilidadeUnidade.ATAQUE);
        assertTrue(lancar("carta_souzar_a", "animarSouzarA", 15, minion));
        assertEquals(255, minion.vida);
        assertEquals(100, sub1.vida);
        assertTrue(minion.ataqueDesarmado);
        assertFalse(minion.acaoCancelada);
        assertFalse(sub1.ataqueDesarmado);
    }

    @Test public void marteloNaoGuardaOBloqueioSeOAlvoNaoIaAtacar() throws Exception {
        acoes(minion, HabilidadeUnidade.DEFESA);
        lancar("carta_souzar_a", "animarSouzarA", 15, minion);
        assertFalse(minion.ataqueDesarmado);
    }
}
