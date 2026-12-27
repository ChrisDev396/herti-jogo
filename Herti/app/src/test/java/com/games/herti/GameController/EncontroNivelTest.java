package com.games.herti.GameController;

import org.junit.Test;
import java.util.Arrays;
import java.util.HashSet;
import java.util.Set;
import static org.junit.Assert.*;

public class EncontroNivelTest {
    @Test public void niveisReproduzemComposicao() {
        Set<String> composicoes = new HashSet<>();
        for (int nivel = 1; nivel <= 100; nivel++) {
            EncontroNivel a = new EncontroNivel(nivel);
            EncontroNivel b = new EncontroNivel(nivel);
            assertEquals(a.getSeed(), b.getSeed());
            assertEquals(a.getCartas(), b.getCartas());
            assertEquals(6, a.getCartas().size());
            assertTrue(a.getCartas().get(1).startsWith("minion"));
            assertEquals("", a.getCartas().get(0));
            assertEquals("", a.getCartas().get(2));
            assertEquals(Arrays.asList("", "", ""), a.getCartas().subList(3, 6));
            composicoes.add(a.getCartas().toString());
        }
        assertTrue(composicoes.size() > 1);
    }

    @Test public void cadaFaseTemSeuGuardiao() {
        for (int fase = 1; fase <= GerenciadorNivelBot.NIVEL_MAXIMO; fase++) {
            assertEquals(EncontroNivel.getGuardiaoDaFase(fase), new EncontroNivel(fase).getCartas().get(1));
        }
    }

    /** Só o herói usa magia: o bot não compra mão de magias. */
    @Test public void botNaoTemMaoDeMagia() {
        for (int nivel = 1; nivel <= GerenciadorNivelBot.NIVEL_MAXIMO; nivel++) {
            EncontroNivel encontro = new EncontroNivel(nivel);
            for (int turno = 0; turno < 10; turno++) {
                assertTrue(encontro.comprarMaoBot(turno).isEmpty());
            }
        }
    }

    @Test(expected = UnsupportedOperationException.class)
    public void composicaoNaoPodeSerAlterada() {
        new EncontroNivel(1).getCartas().set(1, "magia1");
    }
}
