package com.games.herti.GameController;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Random;

/** Composição versionada: adicionar cartas ao catálogo não altera níveis existentes. */
public final class EncontroNivel {
    // Reativar para restaurar a entrada e a participação das sentinelas.
    public static final boolean SENTINELAS_ATIVAS = false;
    public static final int POSICAO_PRINCIPAL = 1;
    private static final List<String> MINIONS = Arrays.asList(
            "minion1", "minion2", "minion3", "minion4", "minion5", "minion6");
    private static final List<String> SENTINELAS = Arrays.asList(
            "sentinela2", "sentinela3", "sentinela4", "sentinela5");
    public static final int TAMANHO_MAO_BOT = 3;
    private final long seed;
    private final List<String> cartas;
    private final List<String> deckBot;

    public EncontroNivel(int nivel) {
        if (nivel < 1) throw new IllegalArgumentException("Nível deve ser positivo");
        seed = 0x484552544931L + nivel;
        Random composicao = new Random(seed);
        List<String> sentinelas = new ArrayList<>(SENTINELAS);
        Collections.shuffle(sentinelas, composicao);
        // Uma fase por guardião: fase 1 = minion1, fase 2 = minion2...
        String principal = getGuardiaoDaFase(nivel);
        // Só o herói usa magia (BalanceamentoJogo): o bot não tem mais mão de magias.
        // O minion age só pelas habilidades (ataque, defesa, drop de carta e spawn de subminion).
        deckBot = Collections.emptyList();
        // Os espaços laterais ficam livres para invocações.
        cartas = Collections.unmodifiableList(Arrays.asList(
                SENTINELAS_ATIVAS ? sentinelas.get(0) : "", principal,
                SENTINELAS_ATIVAS ? sentinelas.get(1) : "",
                "", "", ""));
    }

    /** Carta do guardião principal da fase (1 = minion1...). */
    public static String getGuardiaoDaFase(int fase) {
        return MINIONS.get(Math.max(0, Math.min(MINIONS.size() - 1, fase - 1)));
    }

    public long getSeed() { return seed; }
    public List<String> getCartas() { return cartas; }

    /** Compra do deck em ordem, reciclando as cartas após passar por todo o deck. */
    public List<String> comprarMaoBot(int turnoBot) {
        if (turnoBot < 0) throw new IllegalArgumentException("Turno deve ser positivo ou zero");
        List<String> mao = new ArrayList<>(TAMANHO_MAO_BOT);
        if (deckBot.isEmpty()) return mao;
        int inicio = (turnoBot % deckBot.size()) * TAMANHO_MAO_BOT;
        for (int i = 0; i < TAMANHO_MAO_BOT; i++) {
            mao.add(deckBot.get((inicio + i) % deckBot.size()));
        }
        return mao;
    }
}
