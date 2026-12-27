package com.games.herti.GameController;

import com.games.herti.Baralho;

import org.junit.Test;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Random;
import java.util.Set;

import static org.junit.Assert.*;

/** Regra de 20/12/2026: minions sorteiam 2 ações diferentes por turno; "nada" não aparece. */
public class AcoesBotTest {

    private static CartaBase unidade(String nome) {
        Baralho.CartaDados dados = Baralho.buscarPorNome(nome);
        CartaBase carta = new CartaBase(nome, null, null, (com.games.herti.Ferramentas.ControleValores) null, null, null);
        carta.tipo = dados.tipo;
        carta.habilidadesUnidade.clear();
        for (HabilidadeUnidade h : dados.habilidadesUnidade) carta.habilidadesUnidade.add(h.getId());
        carta.habilidadeUnidade = carta.habilidadesUnidade.get(0);
        return carta;
    }

    @Test public void todosOsMinionsTemNadaAtaqueDefesaEInvocar() {
        List<HabilidadeUnidade> padrao = Arrays.asList(HabilidadeUnidade.SEM_ACAO, HabilidadeUnidade.ATAQUE,
                HabilidadeUnidade.DEFESA, HabilidadeUnidade.GERAR_BOT);
        assertEquals(padrao, Baralho.buscarPorNome("minion1").habilidadesUnidade);
        HabilidadeUnidade[] proprias = {HabilidadeUnidade.ARMADURA_FOGO, HabilidadeUnidade.POLUIR_DECK,
                HabilidadeUnidade.INVERTER_CURA, HabilidadeUnidade.CONGELAR_MAO, HabilidadeUnidade.TAXA_MANA};
        for (int i = 0; i < proprias.length; i++) {
            List<HabilidadeUnidade> esperado = new ArrayList<>(padrao);
            esperado.add(proprias[i]);
            assertEquals("minion" + (i + 2), esperado, Baralho.buscarPorNome("minion" + (i + 2)).habilidadesUnidade);
        }
    }

    @Test public void minionSorteiaAteDuasAcoesSemRepetirESemNada() {
        Random random = new Random(7);
        for (int m = 1; m <= 6; m++) {
            CartaBase minion = unidade("minion" + m);
            assertTrue(AcoesBot.usaDuasAcoes(minion));
            Set<Integer> tamanhos = new HashSet<>();
            for (int i = 0; i < 500; i++) {
                AcoesBot.avancar(minion, random);
                List<HabilidadeUnidade> acoes = AcoesBot.acoes(minion);
                assertEquals(acoes.size(), new HashSet<>(acoes).size());
                assertFalse(acoes.contains(HabilidadeUnidade.SEM_ACAO));
                assertTrue(acoes.size() >= 1 && acoes.size() <= 2);
                assertEquals(minion.acoesTurno.size(), acoes.size());
                tamanhos.add(acoes.size());
            }
            // Às vezes sai "nada" (fica 1 ação), às vezes não (2 ações).
            assertEquals(new HashSet<>(Arrays.asList(1, 2)), tamanhos);
        }
    }

    /** Regra de 21/12/2026: a ação própria do minion (a 5ª) sempre vem sozinha. */
    @Test public void acaoExclusivaDoMinionVemSozinha() {
        Random random = new Random(11);
        for (int m = 2; m <= 6; m++) {
            CartaBase minion = unidade("minion" + m);
            HabilidadeUnidade propria = Baralho.buscarPorNome("minion" + m).habilidadesUnidade.get(4);
            assertTrue(AcoesBot.exclusiva(propria));
            int vezes = 0;
            for (int i = 0; i < 500; i++) {
                AcoesBot.avancar(minion, random);
                List<HabilidadeUnidade> acoes = AcoesBot.acoes(minion);
                if (acoes.contains(propria)) {
                    assertEquals("minion" + m, Arrays.asList(propria), acoes);
                    vezes++;
                }
            }
            assertTrue("minion" + m + " nunca sorteou a ação própria", vezes > 0);
        }
        for (HabilidadeUnidade h : new HabilidadeUnidade[]{HabilidadeUnidade.SEM_ACAO, HabilidadeUnidade.ATAQUE,
                HabilidadeUnidade.DEFESA, HabilidadeUnidade.GERAR_BOT}) {
            assertFalse(AcoesBot.exclusiva(h));
        }
    }

    @Test public void subminionSegueOCicloComUmaAcao() {
        CartaBase sub = unidade("subminion3");
        assertFalse(AcoesBot.usaDuasAcoes(sub));
        AcoesBot.iniciar(sub);
        assertEquals(Arrays.asList(HabilidadeUnidade.ATAQUE), AcoesBot.acoes(sub));
        AcoesBot.avancar(sub, new Random(1));
        assertEquals(Arrays.asList(HabilidadeUnidade.DEFESA), AcoesBot.acoes(sub));
        AcoesBot.avancar(sub, new Random(1));
        assertEquals(Arrays.asList(HabilidadeUnidade.ATAQUE), AcoesBot.acoes(sub));
    }

    @Test public void vidaDoJogadorComecaEm50ESobe10PorFase() {
        assertEquals(50, Baralho.vidaJogadorNaFase(1));
        assertEquals(60, Baralho.vidaJogadorNaFase(2));
        assertEquals(100, Baralho.vidaJogadorNaFase(6));
    }
}
