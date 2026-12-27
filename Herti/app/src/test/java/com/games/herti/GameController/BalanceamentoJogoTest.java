package com.games.herti.GameController;

import com.games.herti.Baralho;

import org.junit.Test;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import static org.junit.Assert.*;

public class BalanceamentoJogoTest {

    private static List<Baralho.CartaDados> todasAsCartas() {
        List<Baralho.CartaDados> cartas = new ArrayList<>();
        cartas.addAll(Arrays.asList(Baralho.colecao));
        cartas.addAll(Arrays.asList(Baralho.horda));
        cartas.addAll(Arrays.asList(Baralho.especiaisPartida));
        return cartas;
    }

    /** Todas as unidades respeitam as regras de habilidade e o orçamento da fase. */
    @Test public void unidadesEstaoBalanceadas() {
        List<String> problemas = new ArrayList<>();
        for (Baralho.CartaDados carta : todasAsCartas()) {
            problemas.addAll(BalanceamentoJogo.validar(carta.nome, carta.tipo, carta.vida,
                    carta.efeito, carta.armadura, carta.habilidadesUnidade));
        }
        assertTrue(String.join("\n", problemas), problemas.isEmpty());
    }

    @Test public void cadaFaseTemMinionESubminion() {
        for (int fase = 1; fase <= GerenciadorNivelBot.NIVEL_MAXIMO; fase++) {
            String minion = EncontroNivel.getGuardiaoDaFase(fase);
            assertTrue("falta " + minion, existe(minion));
            assertTrue("falta sub" + minion, existe("sub" + minion));
        }
    }

    /** Minion e subminion de cada fase, já com o crescimento por nível, ficam mais fortes que os da anterior. */
    @Test public void dificuldadeSobeACadaFase() {
        float anteriorMinion = -1f, anteriorSub = -1f;
        for (int fase = 1; fase <= GerenciadorNivelBot.NIVEL_MAXIMO; fase++) {
            String nome = EncontroNivel.getGuardiaoDaFase(fase);
            float poderMinion = poderNaFase(Baralho.buscarPorNome(nome), fase);
            float poderSub = poderNaFase(Baralho.buscarPorNome("sub" + nome), fase);
            assertTrue("fase " + fase + ": minion não é mais forte que o anterior", poderMinion > anteriorMinion);
            assertTrue("fase " + fase + ": subminion não é mais forte que o anterior", poderSub > anteriorSub);
            anteriorMinion = poderMinion;
            anteriorSub = poderSub;
        }
    }

    /** Fase 1 usa a base; as outras somam (valor por nível × fase) − valor por nível. */
    @Test public void unidadesDeFaseCrescemPelaRegraPorNivel() {
        for (int fase = 1; fase <= GerenciadorNivelBot.NIVEL_MAXIMO; fase++) {
            String nome = EncontroNivel.getGuardiaoDaFase(fase);
            for (String unidade : new String[]{nome, "sub" + nome}) {
                Baralho.CartaDados d = Baralho.buscarPorNome(unidade);
                assertTrue(unidade + " sem valor por nível", d.cresceComFase());
                assertArrayEquals(unidade, new int[]{d.vida, d.efeito, d.armadura}, d.statusNaFase(1));
                assertArrayEquals(unidade, new int[]{
                        d.vida + d.getVidaPorNivel() * fase - d.getVidaPorNivel(),
                        d.efeito + d.getDanoPorNivel() * fase - d.getDanoPorNivel(),
                        d.armadura + d.getDefesaPorNivel() * fase - d.getDefesaPorNivel()}, d.statusNaFase(fase));
            }
        }
    }

    private static float poderNaFase(Baralho.CartaDados d, int fase) {
        int[] st = d.statusNaFase(fase);
        return BalanceamentoJogo.poder(BalanceamentoJogo.getPapel(d.nome, d.tipo),
                st[0], st[1], st[2], d.habilidadesUnidade);
    }

    @Test public void soHeroiTemMagiaESoMinionDropaESpawna() {
        BalanceamentoJogo.Papel heroi = BalanceamentoJogo.Papel.HEROI;
        BalanceamentoJogo.Papel minion = BalanceamentoJogo.Papel.MINION;
        BalanceamentoJogo.Papel sub = BalanceamentoJogo.Papel.SUBMINION;

        assertTrue(BalanceamentoJogo.habilidadePermitida(heroi, HabilidadeUnidade.MAGIA));
        assertFalse(BalanceamentoJogo.habilidadePermitida(minion, HabilidadeUnidade.MAGIA));
        assertFalse(BalanceamentoJogo.habilidadePermitida(sub, HabilidadeUnidade.MAGIA));

        assertTrue(BalanceamentoJogo.habilidadePermitida(minion, HabilidadeUnidade.DROP_CARTA));
        assertTrue(BalanceamentoJogo.habilidadePermitida(minion, HabilidadeUnidade.GERAR_BOT));
        assertFalse(BalanceamentoJogo.habilidadePermitida(heroi, HabilidadeUnidade.GERAR_BOT));
        assertFalse(BalanceamentoJogo.habilidadePermitida(sub, HabilidadeUnidade.GERAR_BOT));
        assertFalse(BalanceamentoJogo.habilidadePermitida(sub, HabilidadeUnidade.DROP_CARTA));

        for (BalanceamentoJogo.Papel papel : Arrays.asList(heroi, minion, sub)) {
            assertTrue(BalanceamentoJogo.habilidadePermitida(papel, HabilidadeUnidade.ATAQUE));
            assertTrue(BalanceamentoJogo.habilidadePermitida(papel, HabilidadeUnidade.DEFESA));
        }
    }

    @Test public void habilidadeProibidaERemovidaDaCarta() {
        Baralho.CartaDados minionComMagia = new Baralho.CartaDados("minionX", 10, "unidade", 2, 0, 0,
                HabilidadeUnidade.MAGIA, HabilidadeUnidade.ATAQUE);
        assertEquals(Arrays.asList(HabilidadeUnidade.ATAQUE), minionComMagia.habilidadesUnidade);
    }

    private static boolean existe(String nome) {
        for (Baralho.CartaDados carta : todasAsCartas()) {
            if (carta.nome.equals(nome)) return true;
        }
        return false;
    }
}
