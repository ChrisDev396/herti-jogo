package com.games.herti.GameController;

import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Set;

/**
 * Reações a dano guardadas enquanto a carta do jogador faz efeito: a armadura de fogo (minion 2) e o
 * "polui o deck" (minion 3). O minion só reage depois que a carta termina tudo (dano, cura, remoção de
 * ação) e uma vez só por carta, não importa quantos golpes ela deu (ex.: os 5 espíritos das Almas de
 * Nocnuks). Quem morreu ou perdeu a ação no meio do caminho não faz nada.
 */
final class ReflexosPendentes {
    private final Map<CartaBase, Integer> porUnidade = new LinkedHashMap<>();

    private final Set<CartaBase> poluidores = new LinkedHashSet<>();

    /** Armadura de fogo atingida: só o primeiro golpe da carta conta. */
    void registrarReflexo(CartaBase origem, int dano) {
        if (origem == null || dano <= 0 || porUnidade.containsKey(origem)) return;
        porUnidade.put(origem, dano);
    }

    /** Minion que polui o deck perdeu vida com esta carta. */
    void registrarPoluicao(CartaBase origem) {
        if (origem != null) poluidores.add(origem);
    }

    /** O minion ferido que vai poluir o deck agora (null se nenhum); zera a lista. */
    CartaBase resolverPoluicao() {
        CartaBase poluidor = null;
        for (CartaBase c : poluidores) {
            if (podeReagir(c, HabilidadeUnidade.POLUIR_DECK)) {
                poluidor = c;
                break;
            }
        }
        poluidores.clear();
        return poluidor;
    }

    private static boolean podeReagir(CartaBase c, HabilidadeUnidade habilidade) {
        return !c.cemiterio && c.vida > 0 && !c.acaoCancelada && AcoesBot.tem(c, habilidade);
    }

    /** Total a devolver agora, só das unidades que ainda têm a armadura de fogo ativa; zera a lista. */
    int resolver() {
        int total = 0;
        for (Map.Entry<CartaBase, Integer> e : porUnidade.entrySet()) {
            if (podeReagir(e.getKey(), HabilidadeUnidade.ARMADURA_FOGO)) {
                total += e.getValue();
            }
        }
        porUnidade.clear();
        return total;
    }

    void limpar() {
        porUnidade.clear();
        poluidores.clear();
    }
}
