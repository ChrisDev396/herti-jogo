package com.games.herti.Ferramentas;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

/**
 * Ranking geral da Sobrevivência com dados de teste (sem servidor ainda). Cada linha é um
 * jogador e o maior nível que ele alcançou; o jogador entra na lista com o recorde de verdade.
 */
public final class RankingMock {

    private RankingMock() {
    }

    public static final class Linha {
        public final String nome;
        public final int nivel;
        public final boolean voce;
        public int posicao;

        Linha(String nome, int nivel, boolean voce) {
            this.nome = nome;
            this.nivel = nivel;
            this.voce = voce;
        }
    }

    public static final int GERAL = 0;
    public static final int SEMANA = 1;
    public static final int DIARIO = 2;

    private static final Object[][] JOGADORES = {
            {"Kaelthar", 6}, {"Lunavex", 6}, {"Brumado", 6}, {"Sirena_77", 5}, {"Torvald", 5},
            {"MagaRubi", 5}, {"Ferrolho", 5}, {"Nyxie", 4}, {"Pedra_Dura", 4}, {"Arkanis", 4},
            {"Zéfiro", 4}, {"Corvo_Negro", 3}, {"Iris", 3}, {"Bjorn", 3}, {"Talíssa", 3},
            {"Mordekai", 2}, {"Fagulha", 2}, {"Oruk", 2}, {"Lírio", 1}, {"Gaspar", 1},
    };

    private static final Object[][] JOGADORES_SEMANA = {
            {"Lunavex", 6}, {"Torvald", 5}, {"Nyxie", 5}, {"Kaelthar", 4}, {"Zéfiro", 4},
            {"Iris", 4}, {"Bjorn", 3}, {"Fagulha", 3}, {"Corvo_Negro", 3}, {"Oruk", 2},
            {"Talíssa", 2}, {"Lírio", 2}, {"Gaspar", 1}, {"Mordekai", 1},
    };

    private static final Object[][] JOGADORES_DIARIO = {
            {"Nyxie", 5}, {"Brumado", 4}, {"Iris", 3}, {"Oruk", 3}, {"Sirena_77", 2},
            {"Ferrolho", 2}, {"Lírio", 1}, {"Gaspar", 1}, {"Arkanis", 1},
    };

    /** Ranking geral. */
    public static List<Linha> ranking(String nomeVoce, int recordeVoce) {
        return ranking(GERAL, nomeVoce, recordeVoce);
    }

    /**
     * Ranking do período (geral, semana ou diário), ordenado pelo nível (maior primeiro); o jogador
     * fica logo abaixo de quem tem o mesmo nível e, sem nível no período, no fim.
     */
    public static List<Linha> ranking(int periodo, String nomeVoce, int recordeVoce) {
        List<Linha> linhas = new ArrayList<>();
        for (Object[] j : jogadores(periodo)) {
            linhas.add(new Linha((String) j[0], (Integer) j[1], false));
        }
        linhas.add(new Linha(nomeVoce, Math.max(0, recordeVoce), true));
        Collections.sort(linhas, (a, b) -> {
            if (a.nivel != b.nivel) return Integer.compare(b.nivel, a.nivel);
            return Boolean.compare(a.voce, b.voce);
        });
        for (int i = 0; i < linhas.size(); i++) {
            linhas.get(i).posicao = i + 1;
        }
        return linhas;
    }

    /** Posição do jogador no ranking com o recorde dado (1 = primeiro). */
    public static int posicao(int recordeVoce) {
        for (Linha l : ranking("", recordeVoce)) {
            if (l.voce) return l.posicao;
        }
        return JOGADORES.length + 1;
    }

    /** Jogadores fictícios do período. */
    static List<Object[]> jogadores(int periodo) {
        return Arrays.asList(periodo == SEMANA ? JOGADORES_SEMANA : periodo == DIARIO ? JOGADORES_DIARIO : JOGADORES);
    }

    /** Só para os testes: jogadores fictícios do ranking geral. */
    static List<Object[]> jogadores() {
        return jogadores(GERAL);
    }
}
