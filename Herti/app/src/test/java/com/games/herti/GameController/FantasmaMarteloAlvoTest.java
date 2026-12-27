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

/** Fantasma: dano numa fileira inteira, sem tirar ações. Martelo: só no alvo, e tira o ataque dele. */
public class FantasmaMarteloAlvoTest {

    private final CartaBase minion = carta("minion1", 270);
    private final CartaBase sub1 = carta("subminion1", 100);
    private final CartaBase sub2 = carta("subminion2", 100);
    private List<CartaBase> inimigos = Arrays.asList(minion, sub1, sub2);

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

    @Test public void soOMarteloUsaMira() {
        assertFalse(Baralho.exigeAlvo("carta_fantasma"));
        assertTrue(Baralho.exigeAlvo("carta_souzar_a"));
    }

    @Test public void fantasmaAcertaAFileiraInteiraENuncaTiraOAtaque() throws Exception {
        for (CartaBase c : Arrays.asList(minion, sub1, sub2)) acoes(c, HabilidadeUnidade.ATAQUE);
        // Várias vezes: antes cada uso tinha 25% de chance de tirar o ataque.
        for (int uso = 1; uso <= 3; uso++) {
            assertTrue(lancar("carta_fantasma", "animarFantasma", 30, null));
            assertEquals(270 - 30 * uso, minion.vida);
            assertEquals(100 - 30 * uso, sub1.vida);
            assertEquals(100 - 30 * uso, sub2.vida);
        }
        for (CartaBase c : Arrays.asList(minion, sub1, sub2)) {
            assertFalse(c.ataqueDesarmado);
            assertFalse(c.acaoCancelada);
            assertTrue(AcoesBot.tem(c, HabilidadeUnidade.ATAQUE));
        }
    }

    @Test public void fantasmaAcertaUmaFileiraSo() throws Exception {
        CartaBase cima = carta("subminion3", 100);
        CartaBase vazia = carta("", 0);
        inimigos = Arrays.asList(minion, sub1, sub2, cima, vazia, vazia);
        lancar("carta_fantasma", "animarFantasma", 30, null);
        boolean acertouCima = cima.vida == 70;
        assertEquals(acertouCima ? 70 : 100, cima.vida);
        assertEquals(acertouCima ? 270 : 240, minion.vida);
        assertEquals(acertouCima ? 100 : 70, sub1.vida);
        assertEquals(acertouCima ? 100 : 70, sub2.vida);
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
