package com.games.herti.GameController;

import android.content.Context;

import com.games.herti.Baralho;
import com.games.herti.Ferramentas.SharedPrefUtil;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Random;

/**
 * Modo Sobrevivência: o jogador enfrenta, com o mesmo deck da campanha, um minion aleatório
 * no nível 1; a cada minion destruído vem o próximo, um nível acima, até o nível máximo.
 * O minion sorteado pode ser de qualquer fase: os status dele são os da base mais o crescimento
 * por nível até o nível atual, como na campanha (ver {@link #statusNoNivel}).
 *
 * Estado estático porque vale para uma partida só (como Baralho.deck): {@link #iniciar} no
 * começo da partida de sobrevivência e {@link #encerrar} ao sair dela.
 */
public final class ModoSobrevivencia {

    public static final int NIVEL_INICIAL = 1;
    public static final int NIVEL_MAXIMO = GerenciadorNivelBot.NIVEL_MAXIMO;
    /** Cartas que o minion derrotado deixa para o deck (só nesta partida). */
    public static final int CARTAS_DROP = 2;

    private static final List<String> MINIONS = Arrays.asList(
            "minion1", "minion2", "minion3", "minion4", "minion5", "minion6");

    private static boolean ativo;
    private static int nivel = NIVEL_INICIAL;
    /** Maior nível cujo minion já caiu nesta corrida (conta antes de o próximo nível começar). */
    private static int nivelDerrotado;
    private static final List<String> ordemMinions = new ArrayList<>();
    private static Random random = new Random();

    private ModoSobrevivencia() {
    }

    /** Começa uma corrida nova: nível 1 e uma ordem aleatória de minions (sem repetir). */
    public static void iniciar(long semente) {
        ativo = true;
        nivel = NIVEL_INICIAL;
        nivelDerrotado = 0;
        random = new Random(semente);
        ordemMinions.clear();
        ordemMinions.addAll(MINIONS);
        Collections.shuffle(ordemMinions, random);
    }

    public static void encerrar() {
        ativo = false;
        nivel = NIVEL_INICIAL;
        nivelDerrotado = 0;
        ordemMinions.clear();
    }

    public static boolean isAtivo() {
        return ativo;
    }

    public static int getNivel() {
        return nivel;
    }

    public static boolean temProximoNivel() {
        return ativo && nivel < NIVEL_MAXIMO;
    }

    /** O minion do nível atual caiu: o nível já conta como vencido, mesmo que o próximo não comece. */
    public static void registrarMinionDerrotado() {
        if (ativo) nivelDerrotado = nivel;
    }

    /** Níveis vencidos na corrida; na vitória final, também o atual. */
    public static int getNiveisVencidos(boolean vitoria) {
        return vitoria ? nivel : Math.max(nivelDerrotado, nivel - 1);
    }

    /** Sobe para o próximo nível; devolve o nível novo. */
    public static int avancarNivel() {
        if (temProximoNivel()) {
            nivel++;
        }
        return nivel;
    }

    /** Minion do nível atual (aleatório, sem repetir enquanto houver minions diferentes). */
    public static String getMinionAtual() {
        if (ordemMinions.isEmpty()) {
            ordemMinions.addAll(MINIONS);
        }
        return ordemMinions.get((nivel - 1) % ordemMinions.size());
    }

    /**
     * Sorteia as cartas do drop entre as cartas do deck do jogador (podem repetir cartas do deck)
     * e as cartas exclusivas de drop ({@link Baralho#SO_DROP_SOBREVIVENCIA}, hoje nenhuma).
     */
    /** Talentos ainda sem efeito implementado na partida: não caem no drop. */
    private static final List<String> TALENTOS_SEM_EFEITO = java.util.Arrays.asList("talento2");

    /** Sorteia o talento que o minion derrotado deixa (um por nível). */
    public static Baralho.TalentoDados sortearTalento() {
        List<Baralho.TalentoDados> opcoes = new ArrayList<>();
        for (Baralho.TalentoDados talento : Baralho.talentos) {
            if (talento != null && !TALENTOS_SEM_EFEITO.contains(talento.asset)) {
                opcoes.add(talento);
            }
        }
        return opcoes.isEmpty() ? null : opcoes.get(random.nextInt(opcoes.size()));
    }

    /** Sorteia até {@code quantidade} talentos diferentes (drop de talentos antes da partida da campanha). */
    public static List<Baralho.TalentoDados> sortearTalentos(int quantidade) {
        List<Baralho.TalentoDados> opcoes = new ArrayList<>();
        for (Baralho.TalentoDados talento : Baralho.talentos) {
            if (talento != null && !TALENTOS_SEM_EFEITO.contains(talento.asset)) {
                opcoes.add(talento);
            }
        }
        java.util.Collections.shuffle(opcoes, random);
        return new ArrayList<>(opcoes.subList(0, Math.min(quantidade, opcoes.size())));
    }

    public static List<String> sortearDrop(List<String> cartasPossiveis) {
        List<String> opcoes = new ArrayList<>();
        if (cartasPossiveis != null) {
            for (String nome : cartasPossiveis) {
                if (nome != null && !nome.trim().isEmpty() && !Baralho.isJogador(nome)) {
                    opcoes.add(nome);
                }
            }
        }
        for (String exclusiva : Baralho.SO_DROP_SOBREVIVENCIA) {
            if (!opcoes.contains(exclusiva)) {
                opcoes.add(exclusiva);
            }
        }
        List<String> drop = new ArrayList<>();
        if (opcoes.isEmpty()) {
            return drop;
        }
        Collections.shuffle(opcoes, random);
        for (int i = 0; i < CARTAS_DROP; i++) {
            drop.add(opcoes.get(i % opcoes.size()));
        }
        return drop;
    }

    /**
     * Status {vida, dano, armadura} de um minion/subminion no nível pedido, pela mesma regra da
     * campanha: base no nível 1 e, depois, base + (valor por nível × nível) − valor por nível
     * (ver {@link Baralho.CartaDados#statusNaFase}). Devolve null para cartas que não são
     * minion/subminion de fase.
     */
    public static int[] statusNoNivel(Baralho.CartaDados dados, int nivelAlvo) {
        if (dados == null) {
            return null;
        }
        BalanceamentoJogo.Papel papel = BalanceamentoJogo.getPapel(dados.nome, dados.tipo);
        int fase = BalanceamentoJogo.getFaseDaUnidade(dados.nome);
        if (fase <= 0 || (papel != BalanceamentoJogo.Papel.MINION && papel != BalanceamentoJogo.Papel.SUBMINION)) {
            return null;
        }
        return dados.statusNaFase(Math.max(1, nivelAlvo));
    }

    // ===== Recorde =====

    public static int getRecorde(Context context) {
        return context == null ? 0 : SharedPrefUtil.loadInt(context, SharedPrefUtil.PREF_SOBREVIVENCIA_RECORDE, 0);
    }

    /** Maior nível desta semana (0 se ainda não jogou nesta semana). */
    public static int getRecordeSemana(Context context) {
        return recordeDoPeriodo(context, SharedPrefUtil.PREF_SOBREVIVENCIA_RECORDE_SEMANA,
                SharedPrefUtil.PREF_SOBREVIVENCIA_SEMANA_ID, idSemana(java.util.Calendar.getInstance()));
    }

    /** Maior nível de hoje (0 se ainda não jogou hoje). */
    public static int getRecordeDia(Context context) {
        return recordeDoPeriodo(context, SharedPrefUtil.PREF_SOBREVIVENCIA_RECORDE_DIA,
                SharedPrefUtil.PREF_SOBREVIVENCIA_DIA_ID, idDia(java.util.Calendar.getInstance()));
    }

    /** Semana do ano (começa na segunda), ex.: 202651. */
    static int idSemana(java.util.Calendar agora) {
        java.util.Calendar c = (java.util.Calendar) agora.clone();
        c.setFirstDayOfWeek(java.util.Calendar.MONDAY);
        c.setMinimalDaysInFirstWeek(4);
        int semana = c.get(java.util.Calendar.WEEK_OF_YEAR);
        int ano = c.get(java.util.Calendar.YEAR);
        // A última semana de dezembro pode ser a semana 1 do ano seguinte (e vice-versa).
        if (semana == 1 && c.get(java.util.Calendar.MONTH) == java.util.Calendar.DECEMBER) ano++;
        if (semana >= 52 && c.get(java.util.Calendar.MONTH) == java.util.Calendar.JANUARY) ano--;
        return ano * 100 + semana;
    }

    /** Dia do ano, ex.: 2026355. */
    static int idDia(java.util.Calendar agora) {
        return agora.get(java.util.Calendar.YEAR) * 1000 + agora.get(java.util.Calendar.DAY_OF_YEAR);
    }

    private static int recordeDoPeriodo(Context context, String chaveRecorde, String chaveId, int idAtual) {
        if (context == null) return 0;
        if (SharedPrefUtil.loadInt(context, chaveId, 0) != idAtual) return 0;
        return SharedPrefUtil.loadInt(context, chaveRecorde, 0);
    }

    private static void guardarRecordeDoPeriodo(Context context, String chaveRecorde, String chaveId, int idAtual) {
        if (nivel > recordeDoPeriodo(context, chaveRecorde, chaveId, idAtual)) {
            SharedPrefUtil.saveInt(context, chaveId, idAtual);
            SharedPrefUtil.saveInt(context, chaveRecorde, nivel);
        }
    }

    /** Guarda o maior nível alcançado (geral, da semana e do dia; o nível em que o jogador está lutando conta). */
    public static void registrarNivelAlcancado(Context context) {
        if (context == null || !ativo) {
            return;
        }
        if (nivel > getRecorde(context)) {
            SharedPrefUtil.saveInt(context, SharedPrefUtil.PREF_SOBREVIVENCIA_RECORDE, nivel);
        }
        java.util.Calendar agora = java.util.Calendar.getInstance();
        guardarRecordeDoPeriodo(context, SharedPrefUtil.PREF_SOBREVIVENCIA_RECORDE_SEMANA,
                SharedPrefUtil.PREF_SOBREVIVENCIA_SEMANA_ID, idSemana(agora));
        guardarRecordeDoPeriodo(context, SharedPrefUtil.PREF_SOBREVIVENCIA_RECORDE_DIA,
                SharedPrefUtil.PREF_SOBREVIVENCIA_DIA_ID, idDia(agora));
    }
}
