package com.games.herti.Ferramentas;

import java.util.HashMap;
import java.util.Map;

/**
 * Modo desenvolvedor: qual variação de animação de dano cada carta usa (0 = a animação atual do
 * jogo; 1 e 2 = propostas novas, desenhadas em {@link VariacaoDanoView}). Usado para gravar e
 * comparar as animações lado a lado; fora do modo dev sempre vale 0.
 */
public final class VariacoesDano {

    private static final Map<String, Integer> VARIANTE = new HashMap<>();

    private VariacoesDano() {
    }

    /** Zera todas e escolhe a variação de uma carta (0, 1 ou 2). */
    public static synchronized void definirSomente(String carta, int variante) {
        VARIANTE.clear();
        if (carta != null && variante > 0) VARIANTE.put(carta, variante);
    }

    public static synchronized int de(String carta) {
        if (carta == null || !Progresso.modoDev()) return 0;
        Integer v = VARIANTE.get(carta);
        return v != null ? v : 0;
    }
}
