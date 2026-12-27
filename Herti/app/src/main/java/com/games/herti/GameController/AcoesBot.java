package com.games.herti.GameController;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.List;
import java.util.Random;

/**
 * Ações dos bots por turno (regra de 20/12/2026).
 *
 * Minions: a cada turno sorteiam 2 ações diferentes da lista deles (Baralho: nada, ataque,
 * defesa, invocar minion e a ação própria do minion). "Nada" não aparece; se ela sair, o minion
 * mostra e faz só a outra. A ação própria do minion (a 5ª da lista) sempre vem sozinha: se ela
 * sair no sorteio, é a única ação do turno (regra de 21/12/2026). As ações ficam visíveis (e as passivas valem) no turno do jogador; no
 * turno do bot ele executa ataque/invocar e sorteia as próximas.
 *
 * Demais unidades (subminions, magias do bot): 1 ação por turno, no ciclo da lista.
 */
public final class AcoesBot {

    public static final int ACOES_POR_TURNO_MINION = 2;
    private static final Random RANDOM = new Random();

    private AcoesBot() {
    }

    /** Minion de fase (não subminion): sorteia 2 ações por turno. */
    public static boolean usaDuasAcoes(CartaBase carta) {
        return carta != null && carta.nome != null
                && BalanceamentoJogo.getPapel(carta.nome, carta.tipo) == BalanceamentoJogo.Papel.MINION;
    }

    /** Define as ações do primeiro turno da unidade. */
    public static void iniciar(CartaBase carta) {
        if (carta == null) return;
        carta.acoesTurno.clear();
        if (usaDuasAcoes(carta)) {
            sortear(carta, RANDOM);
        } else {
            carta.acoesTurno.addAll(semNada(acaoDoCiclo(carta)));
        }
    }

    /** A unidade passa a ter só esta ação, em todos os turnos (tutorial: nada é sorteado). */
    public static void fixar(CartaBase carta, HabilidadeUnidade habilidade) {
        if (carta == null) return;
        carta.habilidadesUnidade.clear();
        carta.habilidadesUnidade.add(habilidade.getId());
        carta.indiceHabilidadeUnidade = 0;
        iniciar(carta);
        carta.habilidadeUnidade = habilidade.getId();
    }

    /** Passa para as ações do próximo turno (sorteio novo nos minions, próximo do ciclo nos demais). */
    public static void avancar(CartaBase carta) {
        avancar(carta, RANDOM);
    }

    static void avancar(CartaBase carta, Random random) {
        if (carta == null || carta.habilidadesUnidade == null || carta.habilidadesUnidade.isEmpty()) return;
        carta.acoesTurno.clear();
        if (usaDuasAcoes(carta)) {
            sortear(carta, random);
            return;
        }
        carta.indiceHabilidadeUnidade = Math.floorMod(carta.indiceHabilidadeUnidade + 1,
                carta.habilidadesUnidade.size());
        carta.habilidadeUnidade = carta.habilidadesUnidade.get(carta.indiceHabilidadeUnidade);
        carta.acoesTurno.addAll(semNada(acaoDoCiclo(carta)));
    }

    /**
     * Sorteia até 2 ações diferentes da lista (sem repetir); "nada" ocupa a vaga mas não entra.
     * Se sair a ação exclusiva do minion, ela fica sozinha no turno.
     */
    static void sortear(CartaBase carta, Random random) {
        List<String> pool = new ArrayList<>();
        for (String id : carta.habilidadesUnidade) {
            if (id != null && !pool.contains(id)) pool.add(id);
        }
        carta.acoesTurno.clear();
        for (int i = 0; i < ACOES_POR_TURNO_MINION && !pool.isEmpty(); i++) {
            String escolhida = pool.remove(random.nextInt(pool.size()));
            HabilidadeUnidade h = HabilidadeUnidade.fromId(escolhida);
            if (exclusiva(h)) {
                carta.acoesTurno.clear();
                carta.acoesTurno.add(escolhida);
                break;
            }
            if (h != HabilidadeUnidade.SEM_ACAO) {
                carta.acoesTurno.add(escolhida);
            }
        }
        carta.habilidadeUnidade = carta.acoesTurno.isEmpty()
                ? HabilidadeUnidade.SEM_ACAO.getId() : carta.acoesTurno.get(0);
    }

    /** Ação própria de um minion (armadura de fogo, poluir deck etc.): vem sempre sozinha. */
    public static boolean exclusiva(HabilidadeUnidade h) {
        if (h == null) return false;
        switch (h) {
            case ARMADURA_FOGO:
            case POLUIR_DECK:
            case INVERTER_CURA:
            case CONGELAR_MAO:
            case TAXA_MANA:
                return true;
            default:
                return false;
        }
    }

    private static String acaoDoCiclo(CartaBase carta) {
        if (carta.habilidadesUnidade == null || carta.habilidadesUnidade.isEmpty()) {
            return carta.habilidadeUnidade;
        }
        int indice = Math.floorMod(carta.indiceHabilidadeUnidade, carta.habilidadesUnidade.size());
        return carta.habilidadesUnidade.get(indice);
    }

    private static List<String> semNada(String id) {
        List<String> lista = new ArrayList<>();
        if (HabilidadeUnidade.fromId(id) != HabilidadeUnidade.SEM_ACAO) lista.add(id);
        return lista;
    }

    /** A unidade tem esta ação no turno? */
    public static boolean tem(CartaBase carta, HabilidadeUnidade habilidade) {
        if (carta == null || habilidade == null) return false;
        for (String id : carta.acoesTurno) {
            if (HabilidadeUnidade.fromId(id) == habilidade) return true;
        }
        return false;
    }

    /** Ações do turno, na ordem em que aparecem e são executadas. */
    public static List<HabilidadeUnidade> acoes(CartaBase carta) {
        List<HabilidadeUnidade> lista = new ArrayList<>();
        if (carta == null) return lista;
        for (String id : carta.acoesTurno) {
            HabilidadeUnidade h = HabilidadeUnidade.fromId(id);
            if (h != HabilidadeUnidade.SEM_ACAO && !lista.contains(h)) lista.add(h);
        }
        return lista;
    }

    /** Primeira ação do turno (SEM_ACAO se não tiver nenhuma). */
    public static HabilidadeUnidade principal(CartaBase carta) {
        List<HabilidadeUnidade> lista = acoes(carta);
        return lista.isEmpty() ? HabilidadeUnidade.SEM_ACAO : lista.get(0);
    }

    /**
     * Unidade viva na fileira da frente (índices 0 a 2 de {@code inimigos}) com a ação ativa;
     * null se nenhuma.
     */
    public static CartaBase ativaNaFileira(List<CartaBase> inimigos, HabilidadeUnidade habilidade) {
        return ativaNaFileira(inimigos, habilidade, Collections.emptyList());
    }

    /** Igual, mas sem contar as unidades de {@code semAcao} (ver {@link #alvosSemAcao}). */
    static CartaBase ativaNaFileira(List<CartaBase> inimigos, HabilidadeUnidade habilidade,
                                    Collection<CartaBase> semAcao) {
        if (inimigos == null) return null;
        for (int i = 0; i < Math.min(3, inimigos.size()); i++) {
            CartaBase c = inimigos.get(i);
            if (c != null && !c.cemiterio && !c.aguardandoEntradaHorda && c.vida > 0
                    && c.nome != null && !c.nome.trim().isEmpty()
                    && !c.acaoCancelada && !semAcao.contains(c) && tem(c, habilidade)) {
                return c;
            }
        }
        return null;
    }

    /** A carta remove todas as ações da unidade escolhida (Vórtice)? */
    static boolean removeAcoes(CartaBase carta) {
        return carta != null && "carta_magia3".equals(carta.nome);
    }

    /**
     * Unidades que vão perder as ações para as cartas já jogadas. O Vórtice só cancela as ações no
     * impacto da animação, mas os efeitos dos minions "a cada carta jogada" valem na hora em que a
     * carta sai da mão: sem isto, o próprio Vórtice ainda ativaria a ação que ele remove.
     */
    static List<CartaBase> alvosSemAcao(Collection<CartaBase> cartasJogadas) {
        List<CartaBase> alvos = new ArrayList<>();
        for (CartaBase carta : cartasJogadas) {
            if (removeAcoes(carta) && carta.alvoSelecionado != null) alvos.add(carta.alvoSelecionado);
        }
        return alvos;
    }
}
