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

/** Vórtice (carta_magia3): mira num alvo, X só nele e remove todas as ações dele. */
public class VorticeAlvoTest {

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
    private static void lancar(CartaBase alvo, List<CartaBase> inimigos, boolean[] terminou) throws Exception {
        lancar("carta_magia3", "animarMagiaDireta", alvo, inimigos, terminou, new PassivaNova(null));
    }

    private static void lancar(String nome, String metodo, CartaBase alvo, List<CartaBase> inimigos,
                               boolean[] terminou, PassivaNova passiva) throws Exception {
        CartaBase vortice = carta(nome, 0);
        vortice.dano = 60;
        vortice.alvoSelecionado = alvo;
        Class<?> tipo = Class.forName(PassivaNova.class.getName() + "$ContextoHabilidade");
        Constructor<?> criar = tipo.getDeclaredConstructor(CartaBase.class, CartaBase.class, List.class,
                Context.class, Runnable.class, Runnable.class, float.class, float.class);
        criar.setAccessible(true);
        Runnable fim = () -> terminou[0] = true;
        Object contexto = criar.newInstance(vortice, null, inimigos, null, null, fim, Float.NaN, Float.NaN);
        Method efeito = PassivaNova.class.getDeclaredMethod(metodo, tipo);
        efeito.setAccessible(true);
        efeito.invoke(passiva, contexto);
    }

    @Test public void vorticeUsaFlechaDeMira() {
        assertTrue(Baralho.exigeAlvo("carta_magia3"));
        assertFalse(Baralho.exigeAlvo("carta_machado"));
    }

    @Test public void danoEAcoesRemovidasSoNoAlvo() throws Exception {
        CartaBase minion = carta("minion1", 270);
        CartaBase sub1 = carta("subminion1", 100);
        CartaBase sub2 = carta("subminion2", 100);
        acoes(minion, HabilidadeUnidade.ATAQUE, HabilidadeUnidade.GERAR_BOT);
        acoes(sub1, HabilidadeUnidade.ATAQUE);
        acoes(sub2, HabilidadeUnidade.ATAQUE);
        boolean[] terminou = {false};
        lancar(sub1, Arrays.asList(minion, sub1, sub2), terminou);
        assertEquals(40, sub1.vida);
        assertEquals(270, minion.vida);
        assertEquals(100, sub2.vida);
        assertTrue(sub1.acaoCancelada);
        assertFalse(minion.acaoCancelada);
        assertFalse(sub2.acaoCancelada);
        assertTrue(terminou[0]);
    }

    @Test public void defesaSaiAntesENaoBloqueiaOGolpe() throws Exception {
        CartaBase minion = carta("minion1", 270);
        acoes(minion, HabilidadeUnidade.ATAQUE, HabilidadeUnidade.DEFESA);
        minion.defesaBotAtual = 80;
        minion.defesaBotPlanejada = 80;
        lancar(minion, Arrays.asList(minion), new boolean[1]);
        assertEquals(210, minion.vida);
        assertEquals(0, minion.defesaBotAtual);
        assertTrue(minion.acaoCancelada);
    }

    /** Dano devolvido ao jogador pela armadura de fogo quando a carta acerta o minion. */
    private static int danoDevolvido(String nome, String metodo) throws Exception {
        CartaBase minion = carta("minion2", 325);
        minion.valorEfeito = 15;
        acoes(minion, HabilidadeUnidade.ARMADURA_FOGO);
        int[] devolvido = {0};
        PassivaNova passiva = new PassivaNova(null);
        passiva.setEfeitosMinionListener(new PassivaNova.EfeitosMinionListener() {
            @Override public boolean curaViraDano(int cura) {
                return false;
            }

            @Override public void aoDanoRefletido(CartaBase origem, int dano) {
                devolvido[0] += dano;
            }

            @Override public void aoPoluidorFerido(CartaBase origem) {
            }
        });
        lancar(nome, metodo, minion, Arrays.asList(minion), new boolean[1], passiva);
        assertEquals(265, minion.vida);
        return devolvido[0];
    }

    @Test public void armaduraDeFogoNaoDevolveOGolpeDoVortice() throws Exception {
        assertEquals(0, danoDevolvido("carta_magia3", "animarMagiaDireta"));
        assertEquals(15, danoDevolvido("carta_fantasma", "animarFantasma"));
    }

    @Test public void acaoPropriaDoMinionPara() throws Exception {
        CartaBase minion = carta("minion5", 380);
        acoes(minion, HabilidadeUnidade.CONGELAR_MAO);
        List<CartaBase> inimigos = Arrays.asList(minion);
        assertSame(minion, AcoesBot.ativaNaFileira(inimigos, HabilidadeUnidade.CONGELAR_MAO));
        lancar(minion, inimigos, new boolean[1]);
        assertEquals(320, minion.vida);
        assertNull(AcoesBot.ativaNaFileira(inimigos, HabilidadeUnidade.CONGELAR_MAO));
    }

    /** O efeito "a cada carta jogada" vale antes do impacto: o Vórtice não pode ativar o do alvo. */
    @Test public void vorticeNaoAtivaAAcaoDoProprioAlvo() {
        Object[][] casos = {
                {"minion3", HabilidadeUnidade.POLUIR_DECK},
                {"minion4", HabilidadeUnidade.INVERTER_CURA},
                {"minion5", HabilidadeUnidade.CONGELAR_MAO},
                {"minion6", HabilidadeUnidade.TAXA_MANA}};
        for (Object[] caso : casos) {
            CartaBase minion = carta((String) caso[0], 300);
            HabilidadeUnidade acao = (HabilidadeUnidade) caso[1];
            acoes(minion, acao);
            CartaBase sub = carta("subminion1", 70);
            List<CartaBase> inimigos = Arrays.asList(minion, sub);

            CartaBase vortice = carta("carta_magia3", 0);
            vortice.alvoSelecionado = minion;
            assertNull(AcoesBot.ativaNaFileira(inimigos, acao,
                    AcoesBot.alvosSemAcao(Arrays.asList(vortice))));

            // Vórtice em outra unidade, ou outra carta no minion: a ação dele continua valendo.
            vortice.alvoSelecionado = sub;
            CartaBase clava = carta("carta_clava", 0);
            clava.alvoSelecionado = minion;
            assertSame(minion, AcoesBot.ativaNaFileira(inimigos, acao,
                    AcoesBot.alvosSemAcao(Arrays.asList(vortice, clava))));
        }
    }
}
