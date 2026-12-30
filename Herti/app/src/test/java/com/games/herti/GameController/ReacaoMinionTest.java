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

/** Os minions reagem só depois da carta; o Cetro cura o dano causado na vida e na defesa. */
public class ReacaoMinionTest {

    private static CartaBase carta(String nome, int vida) {
        CartaBase carta = new CartaBase(nome, null, null, (ControleValores) null, null, null);
        carta.tipo = Baralho.buscarPorNome(nome).tipo;
        carta.vida = vida;
        return carta;
    }

    private static CartaBase minionDeFogo() {
        CartaBase minion = carta("minion2", 500);
        minion.acoesTurno.clear();
        minion.acoesTurno.add(HabilidadeUnidade.ARMADURA_FOGO.getId());
        return minion;
    }

    /** Joga o Cetro com 10 de dano e devolve a vida do jogador, que começa com 40. */
    private static int vidaDepoisDoCetro(List<CartaBase> inimigos) throws Exception {
        CartaBase cetro = carta(Baralho.CARTA_CETRO_VAMPIRICO, 0);
        cetro.dano = 10;
        CartaBase heroi = carta(Baralho.JOGADOR, 40);
        heroi.vidaMaxima = 100;
        Class<?> tipo = Class.forName(PassivaNova.class.getName() + "$ContextoHabilidade");
        Constructor<?> criar = tipo.getDeclaredConstructor(CartaBase.class, CartaBase.class, List.class,
                Context.class, Runnable.class, Runnable.class, float.class, float.class);
        criar.setAccessible(true);
        boolean[] terminou = {false};
        Runnable fim = () -> terminou[0] = true;
        Object contexto = criar.newInstance(cetro, heroi, inimigos, null, null, fim, Float.NaN, Float.NaN);
        Method efeito = PassivaNova.class.getDeclaredMethod("animarCetroVampirico", tipo);
        efeito.setAccessible(true);
        efeito.invoke(new PassivaNova(null), contexto);
        assertTrue(terminou[0]);
        return heroi.vida;
    }

    @Test public void cetroCuraODanoNaVida() throws Exception {
        assertEquals(60, vidaDepoisDoCetro(Arrays.asList(carta("minion1", 500), carta("subminion1", 100))));
    }

    @Test public void cetroCuraTambemODanoNoEscudo() throws Exception {
        CartaBase soEscudo = carta("minion1", 500);
        soEscudo.defesaBotAtual = 50;
        CartaBase metade = carta("subminion1", 100);
        metade.defesaBotAtual = 4;
        assertEquals(60, vidaDepoisDoCetro(Arrays.asList(soEscudo, metade)));
        assertEquals(500, soEscudo.vida);
        assertEquals(40, soEscudo.defesaBotAtual);
        assertEquals(94, metade.vida);
    }

    @Test public void cetroSoCuraOQueOAlvoTinha() throws Exception {
        assertEquals(43, vidaDepoisDoCetro(Arrays.asList(carta("subminion1", 3))));
    }

    @Test public void cartaDeVariosGolpesDevolveUmaVezSo() {
        ReflexosPendentes reflexos = new ReflexosPendentes();
        CartaBase minion = minionDeFogo();
        for (int i = 0; i < 5; i++) reflexos.registrarReflexo(minion, 10);
        assertEquals(10, reflexos.resolver());
        assertEquals(0, reflexos.resolver());
        // A carta seguinte volta a contar.
        reflexos.registrarReflexo(minion, 10);
        assertEquals(10, reflexos.resolver());
    }

    @Test public void minion3SoPoluiQuandoPerdeVidaEUmaVezPorCarta() throws Exception {
        CartaBase minion = carta("minion3", 500);
        minion.acoesTurno.clear();
        minion.acoesTurno.add(HabilidadeUnidade.POLUIR_DECK.getId());
        ReflexosPendentes reacoes = new ReflexosPendentes();
        PassivaNova passiva = new PassivaNova(null);
        passiva.setEfeitosMinionListener(new PassivaNova.EfeitosMinionListener() {
            @Override public boolean curaViraDano(int cura) { return false; }
            @Override public void aoDanoRefletido(CartaBase origem, int dano) { fail(); }
            @Override public void aoPoluidorFerido(CartaBase origem) { reacoes.registrarPoluicao(origem); }
        });
        Method golpe = PassivaNova.class.getDeclaredMethod("aplicarDano", CartaBase.class, int.class);
        golpe.setAccessible(true);

        assertNull(reacoes.resolverPoluicao());      // carta sem dano
        minion.defesaBotAtual = 10;
        golpe.invoke(passiva, minion, 10);           // só a defesa segurou
        assertEquals(500, minion.vida);
        assertNull(reacoes.resolverPoluicao());
        for (int i = 0; i < 5; i++) golpe.invoke(passiva, minion, 10);
        assertEquals(450, minion.vida);
        assertSame(minion, reacoes.resolverPoluicao());
        assertNull(reacoes.resolverPoluicao());      // uma vez só
    }

    @Test public void quemMorreuOuPerdeuAAcaoNaoDevolve() {
        ReflexosPendentes reflexos = new ReflexosPendentes();
        CartaBase morto = minionDeFogo();
        reflexos.registrarReflexo(morto, 10);
        morto.vida = 0;
        CartaBase cancelado = minionDeFogo();
        reflexos.registrarReflexo(cancelado, 10);
        cancelado.acaoCancelada = true;
        assertEquals(0, reflexos.resolver());
    }
}
