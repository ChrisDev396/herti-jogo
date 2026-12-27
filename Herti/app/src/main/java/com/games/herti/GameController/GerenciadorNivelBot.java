package com.games.herti.GameController;

import android.content.Context;
import com.games.herti.Ferramentas.SharedPrefUtil;

/**
 * Campanha dos Guardiões: cada fase tem um único nível.
 * O "nível" usado no resto do código é o número da fase (1..NIVEL_MAXIMO).
 */
public class GerenciadorNivelBot {
    public static final int DUNGEON_MINIMA = 1;
    public static final int NIVEL_MINIMO = 1;
    /** Uma fase por guardião principal (ver EncontroNivel). */
    public static final int TOTAL_FASES = 6;
    public static final int TOTAL_NIVEIS_GUARDIOES = TOTAL_FASES;
    public static final int NIVEL_MAXIMO = TOTAL_NIVEIS_GUARDIOES;
    private static final int NIVEIS_POR_GRUPO_GUARDIOES = 100;

    public static final boolean LIBERAR_TODOS_NIVEIS = false;

    // Campanha antiga: 20 níveis, 4 por fase. Usada só para migrar o progresso salvo.
    private static final String PREF_CAMPANHA_MINIONS_LIBERADO = "PREF_CAMPANHA_MINIONS_LIBERADO";
    private static final int NIVEIS_POR_FASE_ANTIGO = 4;

    private static final String PREF_FASE_LIBERADA = "PREF_CAMPANHA_FASE_LIBERADA";
    private static final String PREF_FASE_SELECIONADA = "PREF_CAMPANHA_FASE_SELECIONADA";
    private static final String PREF_FASE_MAXIMA = "PREF_CAMPANHA_FASE_MAXIMA";
    private static final String PREF_FASES_MIGRADAS = "PREF_CAMPANHA_FASES_MIGRADAS";

    public static int getDungeonSelecionada(Context context) {
        return DUNGEON_MINIMA;
    }

    public static int getNivelSelecionado(Context context) {
        return getNivelSelecionado(context, DUNGEON_MINIMA);
    }

    public static int getNivelSelecionado(Context context, int dungeon) {
        migrarProgressoAntigo(context);
        int nivel = SharedPrefUtil.loadInt(context, PREF_FASE_SELECIONADA, NIVEL_MINIMO);
        return limitarNivel(nivel, getNivelMaximoSelecionavel(context));
    }

    public static int getNivelMaximoSelecionavel(Context context) {
        return getNivelMaximoSelecionavel(context, DUNGEON_MINIMA);
    }

    public static int getNivelMaximoSelecionavel(Context context, int dungeon) {
        if (LIBERAR_TODOS_NIVEIS) {
            return NIVEL_MAXIMO;
        }

        migrarProgressoAntigo(context);
        int nivelMaximo = SharedPrefUtil.loadInt(context, PREF_FASE_LIBERADA, NIVEL_MINIMO);
        return limitarNivel(nivelMaximo, NIVEL_MAXIMO);
    }

    /** Próxima fase liberada após vitórias (1 = nenhuma fase vencida ainda). */
    public static int getProximaFaseLiberada(Context context) {
        migrarProgressoAntigo(context);
        return SharedPrefUtil.loadInt(context, PREF_FASE_MAXIMA, NIVEL_MINIMO);
    }

    /**
     * True quando a fase já foi vencida. A fase liberada é a referência da campanha
     * (vencer uma fase libera a seguinte); a última fase usa o registro de vitórias.
     */
    public static boolean faseConcluida(Context context, int fase) {
        if (fase < getNivelMaximoSelecionavel(context)) {
            return true;
        }
        return fase >= NIVEL_MAXIMO && getProximaFaseLiberada(context) > NIVEL_MAXIMO;
    }

    public static void selecionarNivel(Context context, int nivel) {
        int maximo = getNivelMaximoSelecionavel(context);
        if (nivel < NIVEL_MINIMO || nivel > maximo) return;
        SharedPrefUtil.saveInt(context, PREF_FASE_SELECIONADA, nivel);
    }

    /** Volta a campanha para o início: nenhuma fase vencida, só a fase 1 liberada. */
    public static void resetarFases(Context context) {
        if (context == null) return;
        SharedPrefUtil.saveBoolean(context, PREF_FASES_MIGRADAS, true);
        SharedPrefUtil.saveInt(context, PREF_FASE_LIBERADA, NIVEL_MINIMO);
        SharedPrefUtil.saveInt(context, PREF_FASE_SELECIONADA, NIVEL_MINIMO);
        SharedPrefUtil.saveInt(context, PREF_FASE_MAXIMA, NIVEL_MINIMO);
        SharedPrefUtil.saveInt(context, SharedPrefUtil.PREF_GUARDIOES_NIVEL_MAXIMO, NIVEL_MINIMO);
    }

    public static void registrarVitoria(Context context, int dungeon, int nivel) {
        if (context == null) {
            return;
        }

        // Marca a fase como concluída mesmo quando é a última.
        salvarFaseMaxima(context, nivel + 1);

        int nivelMaximo = getNivelMaximoSelecionavel(context);
        if (nivel != nivelMaximo || nivel >= NIVEL_MAXIMO) {
            return;
        }

        int proximoNivel = nivel + 1;
        SharedPrefUtil.saveInt(context, PREF_FASE_LIBERADA, proximoNivel);
        SharedPrefUtil.saveInt(context, PREF_FASE_SELECIONADA, proximoNivel);
    }

    public static int getGrupoGuardioesPorNivel(int nivel) {
        int nivelLimitado = limitarNivel(nivel, NIVEL_MAXIMO);
        return ((nivelLimitado - 1) / NIVEIS_POR_GRUPO_GUARDIOES) + 1;
    }

    private static void salvarFaseMaxima(Context context, int proximaFase) {
        int atual = SharedPrefUtil.loadInt(context, PREF_FASE_MAXIMA, NIVEL_MINIMO);
        int limitada = Math.max(NIVEL_MINIMO, Math.min(NIVEL_MAXIMO + 1, proximaFase));
        int novoValor = Math.max(atual, limitada);
        SharedPrefUtil.saveInt(context, PREF_FASE_MAXIMA, novoValor);
        // Mantém a chave antiga coerente para quem ainda a lê.
        SharedPrefUtil.saveInt(context, SharedPrefUtil.PREF_GUARDIOES_NIVEL_MAXIMO, novoValor);
    }

    /** Converte o progresso da campanha de 20 níveis (4 por fase) para fases únicas. */
    private static void migrarProgressoAntigo(Context context) {
        if (context == null || SharedPrefUtil.loadBoolean(context, PREF_FASES_MIGRADAS, false)) {
            return;
        }

        int liberadoAntigo = SharedPrefUtil.loadInt(context, PREF_CAMPANHA_MINIONS_LIBERADO, NIVEL_MINIMO);
        int selecionadoAntigo = SharedPrefUtil.loadInt(
                context, SharedPrefUtil.PREF_GUARDIOES_NIVEL_SELECIONADO, NIVEL_MINIMO);
        int maximoAntigo = SharedPrefUtil.loadInt(
                context, SharedPrefUtil.PREF_GUARDIOES_NIVEL_MAXIMO, NIVEL_MINIMO);

        int faseLiberada = limitarNivel(faseDoNivelAntigo(liberadoAntigo), NIVEL_MAXIMO);
        int faseSelecionada = limitarNivel(faseDoNivelAntigo(selecionadoAntigo), faseLiberada);
        // Antes, o máximo guardava o "próximo nível liberado"; a fase só conta como
        // concluída se todos os 4 níveis antigos dela tiverem sido vencidos.
        int proximaFase = Math.max(NIVEL_MINIMO,
                Math.min(NIVEL_MAXIMO + 1, ((Math.max(1, maximoAntigo) - 1) / NIVEIS_POR_FASE_ANTIGO) + 1));
        // Heróis bloqueados liberavam com o nível 15 vencido (máximo antigo >= 16);
        // agora liberam com a fase 4 vencida. Quem já tinha liberado não perde.
        if (maximoAntigo > 15) {
            proximaFase = Math.max(proximaFase, 5);
        }

        SharedPrefUtil.saveInt(context, PREF_FASE_LIBERADA, faseLiberada);
        SharedPrefUtil.saveInt(context, PREF_FASE_SELECIONADA, faseSelecionada);
        SharedPrefUtil.saveInt(context, PREF_FASE_MAXIMA, proximaFase);
        SharedPrefUtil.saveInt(context, SharedPrefUtil.PREF_GUARDIOES_NIVEL_MAXIMO, proximaFase);
        SharedPrefUtil.saveBoolean(context, PREF_FASES_MIGRADAS, true);
    }

    private static int faseDoNivelAntigo(int nivelAntigo) {
        return ((Math.max(1, nivelAntigo) - 1) / NIVEIS_POR_FASE_ANTIGO) + 1;
    }

    private static int limitarNivel(int nivel, int maximo) {
        int maximoLimitado = Math.max(NIVEL_MINIMO, Math.min(NIVEL_MAXIMO, maximo));
        return Math.max(NIVEL_MINIMO, Math.min(maximoLimitado, nivel));
    }

}
