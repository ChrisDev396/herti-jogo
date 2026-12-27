package com.games.herti.Ferramentas;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import java.util.List;

import org.junit.Test;

public class RankingMockTest {

    @Test
    public void rankingOrdenaPorNivelEColocaOJogadorNaPosicaoCerta() {
        List<RankingMock.Linha> linhas = RankingMock.ranking("Você", 4);
        assertEquals(RankingMock.jogadores().size() + 1, linhas.size());
        for (int i = 0; i < linhas.size(); i++) {
            assertEquals(i + 1, linhas.get(i).posicao);
            if (i > 0) assertTrue(linhas.get(i - 1).nivel >= linhas.get(i).nivel);
        }
        RankingMock.Linha voce = null;
        for (RankingMock.Linha l : linhas) if (l.voce) voce = l;
        // Empatado no nível 4, o jogador fica logo depois de quem já tinha o mesmo nível.
        assertEquals(4, voce.nivel);
        assertTrue(linhas.get(voce.posicao - 2).nivel == 4);
        assertTrue(voce.posicao == linhas.size() || linhas.get(voce.posicao).nivel < 4);
    }

    @Test
    public void rankingsDaSemanaEDoDiaTemListasPropriasOrdenadas() {
        for (int periodo : new int[]{RankingMock.SEMANA, RankingMock.DIARIO}) {
            List<RankingMock.Linha> linhas = RankingMock.ranking(periodo, "Você", 3);
            assertEquals(RankingMock.jogadores(periodo).size() + 1, linhas.size());
            for (int i = 1; i < linhas.size(); i++) {
                assertTrue(linhas.get(i - 1).nivel >= linhas.get(i).nivel);
            }
        }
        assertTrue(RankingMock.jogadores(RankingMock.DIARIO).size() < RankingMock.jogadores(RankingMock.GERAL).size());
        // Sem nível no período (ainda não jogou), o jogador fica em último.
        List<RankingMock.Linha> dia = RankingMock.ranking(RankingMock.DIARIO, "Você", 0);
        assertTrue(dia.get(dia.size() - 1).voce);
    }

    @Test
    public void semRecordeOJogadorFicaNoFim() {
        List<RankingMock.Linha> linhas = RankingMock.ranking("Você", 0);
        assertTrue(linhas.get(linhas.size() - 1).voce);
    }
}
