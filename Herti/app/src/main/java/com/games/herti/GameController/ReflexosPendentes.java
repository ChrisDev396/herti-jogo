package com.games.herti.GameController;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Dano da armadura de fogo (minion 2) guardado enquanto a carta do jogador faz efeito. O minion só
 * devolve depois que a carta termina tudo (dano, cura, remoção de ação): quem morreu ou perdeu a
 * ação no meio do caminho não devolve nada.
 */
final class ReflexosPendentes {
    private final Map<CartaBase, Integer> porUnidade = new LinkedHashMap<>();

    void somar(CartaBase origem, int dano) {
        if (origem == null || dano <= 0) return;
        Integer atual = porUnidade.get(origem);
        porUnidade.put(origem, (atual != null ? atual : 0) + dano);
    }

    /** Total a devolver agora, só das unidades que ainda têm a armadura de fogo ativa; zera a lista. */
    int resolver() {
        int total = 0;
        for (Map.Entry<CartaBase, Integer> e : porUnidade.entrySet()) {
            CartaBase c = e.getKey();
            if (!c.cemiterio && c.vida > 0 && !c.acaoCancelada
                    && AcoesBot.tem(c, HabilidadeUnidade.ARMADURA_FOGO)) {
                total += e.getValue();
            }
        }
        porUnidade.clear();
        return total;
    }

    void limpar() {
        porUnidade.clear();
    }
}
