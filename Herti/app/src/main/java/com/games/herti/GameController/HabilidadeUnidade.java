package com.games.herti.GameController;

import java.util.Locale;

public enum HabilidadeUnidade {
    SEM_ACAO("sem_acao"),
    ATAQUE("ataque"),
    DEFESA("defesa"),
    MAGIA("magia"),
    DROP_CARTA("drop_carta"),
    GERAR_BOT("gerar_bot"),
    // Ações próprias dos minions (20/12/2026). Valem durante o turno do jogador em que estão ativas.
    /** Minion 2: quem causar dano nele sofre o mesmo dano. */
    ARMADURA_FOGO("armadura_fogo"),
    /** Minion 3: cada carta que o jogador usa põe uma Poção do Bot na pilha de compra dele. */
    POLUIR_DECK("poluir_deck"),
    /** Minion 4: cura e escudo do jogador viram dano nele mesmo. */
    INVERTER_CURA("inverter_cura"),
    /** Minion 5: cada carta que o jogador usa congela uma carta aleatória da mão dele. */
    CONGELAR_MAO("congelar_mao"),
    /** Minion 6: cada carta que o jogador usa deixa uma carta aleatória da mão 1 de mana mais cara. */
    TAXA_MANA("taxa_mana");

    private final String id;

    HabilidadeUnidade(String id) {
        this.id = id;
    }

    public String getId() {
        return id;
    }

    public static HabilidadeUnidade fromId(String id) {
        if (id == null || id.trim().isEmpty()) {
            return SEM_ACAO;
        }

        String idNormalizado = id.trim().toLowerCase(Locale.ROOT);
        for (HabilidadeUnidade habilidade : values()) {
            if (habilidade.id.equals(idNormalizado) || habilidade.name().equalsIgnoreCase(idNormalizado)) {
                return habilidade;
            }
        }

        return SEM_ACAO;
    }
}
