package com.games.herti.GameController;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;

/**
 * Sistema de balanceamento das unidades.
 *
 * Regras de habilidade por papel:
 *  - Habilidades genéricas (ATAQUE e DEFESA): qualquer unidade pode ter.
 *  - MAGIA: só o herói.
 *  - DROP_CARTA e GERAR_BOT (spawn de subminion): só o minion principal.
 *  - Subminion: só genéricas.
 *
 * Poder de uma unidade = vida + TURNOS_ESPERADOS × (valor médio das ações por turno).
 * Subminions executam as habilidades em ciclo (uma por turno): a ação média é a média da lista.
 * Minions (20/12/2026) sorteiam 2 ações diferentes da lista por turno: valem 2 × a média. Os status escritos em {@code Baralho} para minions e
 * subminions são a BASE (nível da fase 1) e precisam fechar o orçamento da fase 1; nas fases
 * seguintes cada unidade cresce pelos próprios valores por nível (Baralho.CartaDados#porNivel):
 * base + (valor por nível × fase) − valor por nível.
 * Para rebalancear, ajuste as bases e os valores por nível em Baralho e rode BalanceamentoJogoTest.
 */
public final class BalanceamentoJogo {

    public enum Papel {
        HEROI,
        MINION,
        SUBMINION,
        /** Cartas jogáveis (armas, magias, habilidades, consumíveis): fora destas regras. */
        CARTA
    }

    // ===== Valor de cada ação (por uso) =====
    public static final float VALOR_ATAQUE_POR_DANO = 3f;
    public static final float VALOR_DEFESA_POR_ARMADURA = 1.5f;
    // Escala 10× (Baralho.ESCALA): vida e dano valem 10× o original, então os valores fixos também.
    public static final float VALOR_DROP_CARTA = 80f;
    public static final float VALOR_GERAR_SUBMINION = 80f;
    public static final float VALOR_MAGIA_POR_DANO = 3f;
    /** Ações próprias dos minions (armadura de fogo, poluir deck, cura invertida, congelar, taxa). */
    public static final float VALOR_ACAO_PROPRIA_MINION = 80f;
    /** Quantos turnos, em média, uma unidade age antes de cair. */
    public static final float TURNOS_ESPERADOS = 3f;

    // ===== Orçamento de poder por fase =====
    // Rebalanceado (17/12/2026): antes 380 + 40/fase e 140 + 20/fase; cartas nível 1 venciam o
    // minion6 com facilidade. Agora a vida cresce bem mais por fase que o dano das cartas por nível.
    public static final int ORCAMENTO_MINION_FASE_1 = 620;
    public static final int ORCAMENTO_MINION_POR_FASE = 150;
    public static final int ORCAMENTO_SUBMINION_FASE_1 = 235;
    public static final int ORCAMENTO_SUBMINION_POR_FASE = 30;
    // 28/12/2026: subminion 205 → 235 (100 de vida, 15 de dano e 30 de defesa, valores do usuário).
    // 20/12/2026: base 520/160 → 620/205 (inimigos batiam pouco: nível 1 vencia a fase 6).
    // A progressão entre fases passou a vir dos valores por nível de cada unidade;
    // os orçamentos "por fase" acima ficam só como referência (orcamentoMinion/orcamentoSubminion).
    /** Diferença máxima aceita entre o poder da unidade e o orçamento (arredondamento da vida). */
    public static final float TOLERANCIA_ORCAMENTO = 10f;

    private static final Set<HabilidadeUnidade> GENERICAS =
            EnumSet.of(HabilidadeUnidade.SEM_ACAO, HabilidadeUnidade.ATAQUE, HabilidadeUnidade.DEFESA);

    private BalanceamentoJogo() {
    }

    public static Papel getPapel(String nome, String tipo) {
        if ("heroi".equalsIgnoreCase(tipo)) {
            return Papel.HEROI;
        }
        if ("unidade".equalsIgnoreCase(tipo)) {
            return nome != null && nome.startsWith("subminion") ? Papel.SUBMINION : Papel.MINION;
        }
        return Papel.CARTA;
    }

    public static Set<HabilidadeUnidade> getHabilidadesPermitidas(Papel papel) {
        Set<HabilidadeUnidade> permitidas = EnumSet.copyOf(GENERICAS);
        switch (papel) {
            case HEROI:
                permitidas.add(HabilidadeUnidade.MAGIA);
                break;
            case MINION:
                permitidas.add(HabilidadeUnidade.DROP_CARTA);
                permitidas.add(HabilidadeUnidade.GERAR_BOT);
                permitidas.add(HabilidadeUnidade.ARMADURA_FOGO);
                permitidas.add(HabilidadeUnidade.POLUIR_DECK);
                permitidas.add(HabilidadeUnidade.INVERTER_CURA);
                permitidas.add(HabilidadeUnidade.CONGELAR_MAO);
                permitidas.add(HabilidadeUnidade.TAXA_MANA);
                break;
            case SUBMINION:
                break;
            case CARTA:
            default:
                return EnumSet.allOf(HabilidadeUnidade.class);
        }
        return permitidas;
    }

    public static boolean habilidadePermitida(Papel papel, HabilidadeUnidade habilidade) {
        return getHabilidadesPermitidas(papel).contains(habilidade);
    }

    /** Remove habilidades proibidas para o papel (proteção em tempo de execução). */
    public static List<HabilidadeUnidade> filtrarHabilidades(Papel papel, List<HabilidadeUnidade> habilidades) {
        List<HabilidadeUnidade> filtradas = new ArrayList<>();
        if (habilidades != null) {
            for (HabilidadeUnidade habilidade : habilidades) {
                if (habilidade != null && habilidadePermitida(papel, habilidade)) {
                    filtradas.add(habilidade);
                }
            }
        }
        if (filtradas.isEmpty()) {
            filtradas.add(HabilidadeUnidade.SEM_ACAO);
        }
        return filtradas;
    }

    // ===== Poder =====

    public static float valorAcao(HabilidadeUnidade habilidade, int dano, int armadura) {
        if (habilidade == null) {
            return 0f;
        }
        switch (habilidade) {
            case ATAQUE:
                return VALOR_ATAQUE_POR_DANO * Math.max(0, dano);
            case DEFESA:
                return VALOR_DEFESA_POR_ARMADURA * Math.max(0, armadura);
            case DROP_CARTA:
                return VALOR_DROP_CARTA;
            case GERAR_BOT:
                return VALOR_GERAR_SUBMINION;
            case MAGIA:
                return VALOR_MAGIA_POR_DANO * Math.max(0, dano);
            case ARMADURA_FOGO:
            case POLUIR_DECK:
            case INVERTER_CURA:
            case CONGELAR_MAO:
            case TAXA_MANA:
                return VALOR_ACAO_PROPRIA_MINION;
            case SEM_ACAO:
            default:
                return 0f;
        }
    }

    public static float valorMedioAcao(List<HabilidadeUnidade> ciclo, int dano, int armadura) {
        if (ciclo == null || ciclo.isEmpty()) {
            return 0f;
        }
        float soma = 0f;
        for (HabilidadeUnidade habilidade : ciclo) {
            soma += valorAcao(habilidade, dano, armadura);
        }
        return soma / ciclo.size();
    }

    public static float poder(int vida, int dano, int armadura, List<HabilidadeUnidade> ciclo) {
        return poder(Papel.SUBMINION, vida, dano, armadura, ciclo);
    }

    /** Ações por turno do papel: minions 2 (sorteadas sem repetir), os demais 1. */
    public static int acoesPorTurno(Papel papel) {
        return papel == Papel.MINION ? AcoesBot.ACOES_POR_TURNO_MINION : 1;
    }

    public static float poder(Papel papel, int vida, int dano, int armadura, List<HabilidadeUnidade> ciclo) {
        return Math.max(0, vida)
                + (TURNOS_ESPERADOS * acoesPorTurno(papel) * valorMedioAcao(ciclo, dano, armadura));
    }

    public static int orcamentoMinion(int fase) {
        return ORCAMENTO_MINION_FASE_1 + (ORCAMENTO_MINION_POR_FASE * (Math.max(1, fase) - 1));
    }

    public static int orcamentoSubminion(int fase) {
        return ORCAMENTO_SUBMINION_FASE_1 + (ORCAMENTO_SUBMINION_POR_FASE * (Math.max(1, fase) - 1));
    }

    /** Vida que fecha o orçamento dado o dano, a armadura e o ciclo de habilidades. */
    public static int vidaParaOrcamento(int orcamento, int dano, int armadura, HabilidadeUnidade... ciclo) {
        float acoes = TURNOS_ESPERADOS * valorMedioAcao(Arrays.asList(ciclo), dano, armadura);
        return Math.max(1, Math.round(orcamento - acoes));
    }

    /** Fase a que o minion/subminion pertence, ou 0 se não for de nenhuma fase. */
    public static int getFaseDaUnidade(String nome) {
        if (nome == null) {
            return 0;
        }
        String guardiao = nome.startsWith("sub") ? nome.substring(3) : nome;
        for (int fase = 1; fase <= GerenciadorNivelBot.NIVEL_MAXIMO; fase++) {
            if (EncontroNivel.getGuardiaoDaFase(fase).equals(guardiao)) {
                return fase;
            }
        }
        return 0;
    }

    /** Lista de problemas de balanceamento de uma unidade (vazia = ok). */
    public static List<String> validar(String nome, String tipo, int vida, int dano, int armadura,
                                       List<HabilidadeUnidade> ciclo) {
        Papel papel = getPapel(nome, tipo);
        if (papel == Papel.CARTA) {
            return Collections.emptyList();
        }

        List<String> problemas = new ArrayList<>();
        for (HabilidadeUnidade habilidade : ciclo) {
            if (!habilidadePermitida(papel, habilidade)) {
                problemas.add(nome + ": " + papel + " não pode ter " + habilidade);
            }
        }

        // Status base (nível da fase 1): os subminions fecham o orçamento da fase 1. Os minions não:
        // ao passar para 2 ações por turno (20/12/2026) os números deles foram mantidos de propósito,
        // então o orçamento de minion fica só como referência.
        int fase = getFaseDaUnidade(nome);
        if (fase > 0 && papel == Papel.SUBMINION) {
            int orcamento = orcamentoSubminion(1);
            float poder = poder(papel, vida, dano, armadura, ciclo);
            if (Math.abs(poder - orcamento) > TOLERANCIA_ORCAMENTO) {
                problemas.add(String.format(java.util.Locale.ROOT,
                        "%s: poder base %.1f fora do orçamento %d da fase 1 (vida sugerida %d)",
                        nome, poder, orcamento,
                        vidaParaOrcamento(orcamento, dano, armadura,
                                ciclo.toArray(new HabilidadeUnidade[0]))));
            }
        }
        return problemas;
    }
}
