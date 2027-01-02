package com.games.herti.Ferramentas;

import static org.junit.Assert.assertEquals;

import com.games.herti.GameController.ModoSobrevivencia;

import org.junit.After;
import org.junit.Test;

/** Ouro do fim da partida: cresce com a fase na campanha e com os níveis vencidos na Sobrevivência. */
public class RecompensaOuroTest {

    @After
    public void sair() {
        ModoSobrevivencia.encerrar();
    }

    @Test
    public void campanha_vitoriaCresceComAFase() {
        int[] esperado = {50, 60, 70, 80, 90, 100};
        for (int fase = 1; fase <= 6; fase++) {
            assertEquals(esperado[fase - 1], Progresso.ouroCampanha(true, fase));
            assertEquals(10, Progresso.ouroCampanha(false, fase));
        }
    }

    @Test
    public void sobrevivencia_pagaPorNivelVencido() {
        ModoSobrevivencia.iniciar(1L);
        int[] perdendoNoNivel = {10, 20, 40, 60, 80, 100};
        for (int nivel = 1; nivel <= 6; nivel++) {
            assertEquals(nivel, ModoSobrevivencia.getNivel());
            assertEquals(perdendoNoNivel[nivel - 1],
                    Progresso.ouroSobrevivencia(ModoSobrevivencia.getNiveisVencidos(false)));
            if (nivel < 6) ModoSobrevivencia.avancarNivel();
        }
        assertEquals(120, Progresso.ouroSobrevivencia(ModoSobrevivencia.getNiveisVencidos(true)));
    }

    /** Desistir depois de derrotar o minion, antes de o próximo nível começar, paga esse nível. */
    @Test
    public void sobrevivencia_desistirNaTransicaoContaOMinionDerrotado() {
        ModoSobrevivencia.iniciar(1L);
        assertEquals(0, ModoSobrevivencia.getNiveisVencidos(false));
        ModoSobrevivencia.registrarMinionDerrotado();
        assertEquals(1, ModoSobrevivencia.getNiveisVencidos(false));
        ModoSobrevivencia.avancarNivel();
        assertEquals(1, ModoSobrevivencia.getNiveisVencidos(false));
        ModoSobrevivencia.registrarMinionDerrotado();
        assertEquals(40, Progresso.ouroSobrevivencia(ModoSobrevivencia.getNiveisVencidos(false)));
        ModoSobrevivencia.iniciar(2L);
        assertEquals(0, ModoSobrevivencia.getNiveisVencidos(false));
    }
}
