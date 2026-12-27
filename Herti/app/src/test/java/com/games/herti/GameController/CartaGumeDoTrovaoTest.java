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

/** Gume do Trovão: cada carta inimiga em campo leva o dano da carta × quantas elas são. */
public class CartaGumeDoTrovaoTest {

    private static CartaBase carta(String nome, int vida) {
        CartaBase carta = new CartaBase(nome, null, null, (ControleValores) null, null, null);
        carta.tipo = Baralho.buscarPorNome(nome).tipo;
        carta.vida = vida;
        return carta;
    }

    /** Chama o efeito direto: aoJogarCarta toca som, e a classe Sons não roda fora do Android. */
    private static boolean lancar(int dano, CartaBase... inimigos) throws Exception {
        CartaBase gume = carta(Baralho.CARTA_GUME_DO_TROVAO, 0);
        gume.dano = dano;
        boolean[] terminou = {false};
        Class<?> tipo = Class.forName(PassivaNova.class.getName() + "$ContextoHabilidade");
        Constructor<?> criar = tipo.getDeclaredConstructor(CartaBase.class, CartaBase.class, List.class,
                Context.class, Runnable.class, Runnable.class, float.class, float.class);
        criar.setAccessible(true);
        Runnable fim = () -> terminou[0] = true;
        Object contexto = criar.newInstance(gume, null, Arrays.asList(inimigos), null, null, fim, Float.NaN, Float.NaN);
        Method efeito = PassivaNova.class.getDeclaredMethod("animarGumeDoTrovao", tipo);
        efeito.setAccessible(true);
        efeito.invoke(new PassivaNova(null), contexto);
        return terminou[0];
    }

    @Test public void sozinhoLevaODanoDaCarta() throws Exception {
        CartaBase minion = carta("minion1", 270);
        assertTrue(lancar(40, minion));
        assertEquals(230, minion.vida);
    }

    @Test public void cadaUmLevaODanoVezesAQuantidade() throws Exception {
        CartaBase minion = carta("minion1", 270);
        CartaBase sub1 = carta("subminion1", 130);
        CartaBase sub2 = carta("subminion2", 95);
        assertTrue(lancar(40, minion, sub1, sub2));
        assertEquals(150, minion.vida);
        assertEquals(10, sub1.vida);
        assertTrue(sub2.cemiterio);
    }

    @Test public void quemJaMorreuNaoConta() throws Exception {
        CartaBase minion = carta("minion1", 270);
        CartaBase morto = carta("subminion1", 0);
        morto.cemiterio = true;
        assertTrue(lancar(40, minion, morto));
        assertEquals(230, minion.vida);
    }

    @Test public void naoUsaMira() {
        assertFalse(Baralho.exigeAlvo(Baralho.CARTA_GUME_DO_TROVAO));
    }
}
