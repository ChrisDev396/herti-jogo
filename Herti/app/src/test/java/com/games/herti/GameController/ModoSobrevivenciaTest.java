package com.games.herti.GameController;

import static org.junit.Assert.assertArrayEquals;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import com.games.herti.Baralho;

import org.junit.After;
import org.junit.Test;

import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

public class ModoSobrevivenciaTest {

    @After
    public void limpar() {
        ModoSobrevivencia.encerrar();
    }

    @Test
    public void qualquerMinionCresceACadaNivelAPartirDaBase() {
        for (int fase = 1; fase <= ModoSobrevivencia.NIVEL_MAXIMO; fase++) {
            for (String nome : new String[]{"minion" + fase, "subminion" + fase}) {
                Baralho.CartaDados dados = Baralho.buscarPorNome(nome);
                assertArrayEquals(nome + " no nível 1", new int[]{dados.vida, dados.efeito, dados.armadura},
                        ModoSobrevivencia.statusNoNivel(dados, 1));
                float anterior = -1f;
                for (int nivel = 1; nivel <= ModoSobrevivencia.NIVEL_MAXIMO; nivel++) {
                    int[] st = ModoSobrevivencia.statusNoNivel(dados, nivel);
                    float poder = BalanceamentoJogo.poder(st[0], st[1], st[2], dados.habilidadesUnidade);
                    assertTrue(nome + " no nível " + nivel, poder > anterior);
                    assertTrue(st[0] > 0);
                    anterior = poder;
                }
            }
        }
    }

    @Test
    public void mesmoNivelDaCampanha() {
        Baralho.CartaDados dados = Baralho.buscarPorNome("minion4");
        assertArrayEquals(dados.statusNaFase(4), ModoSobrevivencia.statusNoNivel(dados, 4));
    }

    @Test
    public void cartasDoJogadorNaoMudam() {
        assertNull(ModoSobrevivencia.statusNoNivel(Baralho.buscarPorNome(Baralho.JOGADOR), 3));
    }

    @Test
    public void corridaSobeNivelSemRepetirMinion() {
        ModoSobrevivencia.iniciar(42L);
        Set<String> vistos = new HashSet<>();
        vistos.add(ModoSobrevivencia.getMinionAtual());
        while (ModoSobrevivencia.temProximoNivel()) {
            ModoSobrevivencia.avancarNivel();
            vistos.add(ModoSobrevivencia.getMinionAtual());
        }
        assertEquals(ModoSobrevivencia.NIVEL_MAXIMO, ModoSobrevivencia.getNivel());
        assertEquals(ModoSobrevivencia.NIVEL_MAXIMO, vistos.size());
    }

    @Test
    public void dropTemDuasCartasDoDeck() {
        ModoSobrevivencia.iniciar(7L);
        List<String> deck = Arrays.asList("adaga", "escudo", "magia1");
        List<String> drop = ModoSobrevivencia.sortearDrop(deck);
        assertEquals(ModoSobrevivencia.CARTAS_DROP, drop.size());
        assertTrue(deck.containsAll(drop));
    }
}
