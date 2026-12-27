package com.games.herti.GameController;

import android.content.Context;

import com.games.herti.Baralho;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

public class GerenciadorHordaMasmorra {
    public static final int MAX_WAVES_NIVEL = 18;
    private static final int TAMANHO_FILEIRA = 3;
    private static final int MAX_UNIDADES_GRUPO_HORDA = TAMANHO_FILEIRA * 2;
    private static final int TOTAL_UNIDADES_NIVEL_INICIAL = 9;
    private static final int NIVEIS_POR_AUMENTO_UNIDADES = 3;
    private static final int NIVEIS_ANTIGOS_POR_FASE = 4;
    private static final int UNIDADES_POR_AUMENTO_NIVEL = 3;
    private static final int GRUPO_MINIMO = 1;
    private static final int GRUPO_MAXIMO = 4;
    private static final Map<String, ConfigNivel> CONFIGS = new HashMap<>();
    private static final List<RegraQuantidade> REGRAS_QUANTIDADE = new ArrayList<>();

    static {
        configurarQuantidadesPersonalizadas();
    }

    private final int dungeon;
    private final int nivel;
    private final List<Wave> waves;
    private final boolean infinito;
    private final List<String> unidadesPendentes = new ArrayList<>();
    private int unidadesRestantesParaEntrar;
    private int indiceWaveAtual = 0;

    public GerenciadorHordaMasmorra(int dungeon, int nivel) {
        this(dungeon, nivel, false);
    }

    public GerenciadorHordaMasmorra(int dungeon, int nivel, boolean infinito) {
        this.dungeon = limitar(dungeon, GRUPO_MINIMO, GRUPO_MAXIMO);
        this.nivel = limitar(nivel, GerenciadorNivelBot.NIVEL_MINIMO, GerenciadorNivelBot.NIVEL_MAXIMO);
        this.waves = getConfigNivel(this.dungeon, this.nivel).getWaves();
        this.infinito = infinito;
        this.unidadesRestantesParaEntrar = infinito ? 0 : contarUnidades(waves);
    }

    public static GerenciadorHordaMasmorra criar(Context context) {
        int nivel = GerenciadorNivelBot.getNivelSelecionado(context);
        int dungeon = GerenciadorNivelBot.getGrupoGuardioesPorNivel(nivel);
        return new GerenciadorHordaMasmorra(dungeon, nivel, false);
    }

    public int getNumeroWaveAtual() {
        return indiceWaveAtual + 1;
    }

    public int getQuantidadeUnidadesRestantesParaEntrar() {
        if (infinito) {
            return 0;
        }
        return Math.max(0, unidadesRestantesParaEntrar + unidadesPendentes.size());
    }

    private static ConfigNivel getConfigNivel(int dungeon, int nivel) {
        ConfigNivel configManual = CONFIGS.get(getChave(dungeon, nivel));
        if (configManual != null) {
            return configManual;
        }

        RegraQuantidade regraQuantidade = getRegraQuantidade(dungeon, nivel);
        if (regraQuantidade != null) {
            return gerarConfigPorQuantidade(dungeon, nivel, regraQuantidade.getQuantidadesPorWave());
        }

        return gerarConfigPadrao(dungeon, nivel);
    }

    private static void configurarQuantidadesPersonalizadas() {
        // Exemplo com nomes fixos: registrarConfig(1, 1, ConfigNivel.criar(Wave.criar("minion1", "minion2")));
    }

    private static RegraQuantidade getRegraQuantidade(int dungeon, int nivel) {
        for (int i = REGRAS_QUANTIDADE.size() - 1; i >= 0; i--) {
            RegraQuantidade regra = REGRAS_QUANTIDADE.get(i);
            if (regra.atende(dungeon, nivel)) {
                return regra;
            }
        }

        return null;
    }

    private static int contarUnidades(List<Wave> waves) {
        int total = 0;
        if (waves == null) {
            return total;
        }

        for (Wave wave : waves) {
            if (wave == null) {
                continue;
            }
            for (String fileira : wave.getUnidades()) {
                total += getQuantidadeUnidadesFileira(fileira);
            }
        }
        return total;
    }

    private static ConfigNivel gerarConfigPorQuantidade(int dungeon, int nivel, List<Integer> quantidadesPorWave) {
        List<String> poolUnidades = getPoolUnidades(dungeon, nivel);
        if (poolUnidades.isEmpty()) {
            return ConfigNivel.criar(Wave.criar("minion1"));
        }

        List<Wave> waves = new ArrayList<>();

        for (int indiceWave = 0; indiceWave < quantidadesPorWave.size(); indiceWave++) {
            int quantidade = quantidadesPorWave.get(indiceWave);
            int tamanhoWave = limitar(quantidade, 1, MAX_UNIDADES_GRUPO_HORDA);
            waves.add(new Wave(gerarUnidadesWave(poolUnidades, dungeon, nivel, indiceWave, tamanhoWave)));
        }

        return new ConfigNivel(waves);
    }

    private static ConfigNivel gerarConfigPadrao(int dungeon, int nivel) {
        return gerarConfigPorQuantidade(dungeon, nivel, criarQuantidadesNivel(nivel));
    }

    private static List<Integer> criarQuantidadesNivel(int nivel) {
        int totalUnidades = getTotalUnidadesNivel(nivel);
        List<Integer> quantidades = new ArrayList<>();

        while (totalUnidades > 0 && quantidades.size() < MAX_WAVES_NIVEL) {
            int quantidadeWave = Math.min(MAX_UNIDADES_GRUPO_HORDA, totalUnidades);
            quantidades.add(quantidadeWave);
            totalUnidades -= quantidadeWave;
        }

        return quantidades;
    }

    /**
     * As fases agora têm um único nível. Para manter a curva de dificuldade,
     * cada fase usa o primeiro nível do antigo grupo de 4 (1, 5, 9, 13, 17).
     */
    private static int getNivelReferenciaDificuldade(int fase) {
        int faseLimitada = limitar(fase, GerenciadorNivelBot.NIVEL_MINIMO, GerenciadorNivelBot.NIVEL_MAXIMO);
        return ((faseLimitada - 1) * NIVEIS_ANTIGOS_POR_FASE) + 1;
    }

    private static int getTotalUnidadesNivel(int nivel) {
        int nivelLimitado = getNivelReferenciaDificuldade(nivel);
        int niveisDesdeInicial = Math.max(0, nivelLimitado - GerenciadorNivelBot.NIVEL_MINIMO);
        int aumentos = niveisDesdeInicial / NIVEIS_POR_AUMENTO_UNIDADES;
        return TOTAL_UNIDADES_NIVEL_INICIAL + (aumentos * UNIDADES_POR_AUMENTO_NIVEL);
    }

    private static List<String> gerarUnidadesWave(List<String> poolUnidades, int dungeon, int nivel,
                                                  int indiceWave, int quantidade) {
        List<String> fileiras = new ArrayList<>();
        int quantidadeFileiras = Math.max(1, (int) Math.ceil(quantidade / (float) TAMANHO_FILEIRA));

        for (int i = 0; i < quantidadeFileiras; i++) {
            int restante = quantidade - (i * TAMANHO_FILEIRA);
            int quantidadeFileira = limitar(restante, 1, TAMANHO_FILEIRA);
            adicionarFileira(fileiras, poolUnidades, dungeon, nivel, indiceWave, i, quantidadeFileira);
        }

        return fileiras;
    }

    private static void adicionarFileira(List<String> unidades, List<String> poolUnidades, int dungeon,
                                         int nivel, int indiceWave, int indiceFileira, int quantidadeFileira) {
        if (poolUnidades.isEmpty()) {
            return;
        }

        int indiceUnidade = Math.floorMod((nivel - 1) + indiceWave + indiceFileira, poolUnidades.size());
        String unidadeLateral = poolUnidades.get(indiceUnidade);
        String unidadeCentro = poolUnidades.get(Math.floorMod(indiceUnidade + 1, poolUnidades.size()));
        unidades.add(getChaveFileira(unidadeLateral, unidadeCentro, quantidadeFileira));
    }

    private static String getChaveFileira(String unidadeLateral, String unidadeCentro) {
        return getNomeUnidade(unidadeLateral) + "|" + getNomeUnidade(unidadeCentro);
    }

    private static String getChaveFileira(String unidadeLateral, String unidadeCentro, int quantidadeFileira) {
        int quantidade = limitar(quantidadeFileira, 1, TAMANHO_FILEIRA);
        String chave = getChaveFileira(unidadeLateral, unidadeCentro);
        return quantidade == TAMANHO_FILEIRA ? chave : chave + "|" + quantidade;
    }

    private static int getQuantidadeUnidadesFileira(String unidadeOuFileira) {
        if (unidadeOuFileira == null || unidadeOuFileira.trim().isEmpty()) {
            return 0;
        }

        String[] partes = unidadeOuFileira.trim().split("\\|");
        if (partes.length < 2) {
            return TAMANHO_FILEIRA;
        }

        if (partes.length >= 3) {
            try {
                return limitar(Integer.parseInt(partes[2].trim()), 1, TAMANHO_FILEIRA);
            } catch (NumberFormatException ignored) {
                return TAMANHO_FILEIRA;
            }
        }

        return TAMANHO_FILEIRA;
    }

    private static List<String> getPoolUnidades(int dungeon, int nivel) {
        List<String> unidades = new ArrayList<>();
        int nivelNoGrupo = ((getNivelReferenciaDificuldade(nivel) - 1) % 100) + 1;

        unidades.add("minion1");
        unidades.add("minion2");
        if (nivelNoGrupo > 3) {
            unidades.add("minion3");
        }
        if (nivelNoGrupo > 6) {
            unidades.add("minion4");
        }
        if (nivelNoGrupo > 9) {
            unidades.add("minion5");
        }
        if (nivelNoGrupo > 12) {
            unidades.add("minion6");
        }
        return filtrarUnidadesExistentes(unidades);

    }

    private static List<String> filtrarUnidadesExistentes(List<String> nomesUnidades) {
        List<String> poolTodasUnidades = getPoolUnidades();
        List<String> unidades = new ArrayList<>();

        for (String nomeUnidade : nomesUnidades) {
            if (poolTodasUnidades.contains(nomeUnidade)) {
                unidades.add(nomeUnidade);
            }
        }

        if (unidades.isEmpty()) {
            unidades.addAll(poolTodasUnidades);
        }

        return unidades;
    }

    private static List<String> getPoolUnidades() {
        List<String> unidades = new ArrayList<>();
        for (Baralho.CartaDados carta : Baralho.colecao) {
            if (carta != null && carta.isTipo("unidade")) {
                unidades.add(carta.nome.toLowerCase(Locale.ROOT));
            }
        }
        return unidades;
    }

    private static String getChave(int dungeon, int nivel) {
        return dungeon + ":" + nivel;
    }

    public static String getNomeUnidade(String unidade) {
        if (unidade == null) {
            return "";
        }

        String unidadeNormalizada = unidade.trim().toLowerCase(Locale.ROOT);
        int separadorFileira = unidadeNormalizada.indexOf('|');
        if (separadorFileira >= 0) {
            return unidadeNormalizada.substring(0, separadorFileira).trim();
        }
        return unidadeNormalizada;
    }

    private static String normalizarEntradaWave(String unidade) {
        if (unidade == null) {
            return "";
        }

        String unidadeNormalizada = unidade.trim().toLowerCase(Locale.ROOT);
        String[] partes = unidadeNormalizada.split("\\|");
        if (partes.length >= 2) {
            String unidadeLateral = partes[0].trim();
            String unidadeCentro = partes[1].trim();
            if (!unidadeLateral.isEmpty() && !unidadeCentro.isEmpty()) {
                int quantidade = partes.length >= 3
                        ? getQuantidadeUnidadesFileira(unidadeNormalizada)
                        : TAMANHO_FILEIRA;
                return getChaveFileira(unidadeLateral, unidadeCentro, quantidade);
            }
        }

        return getNomeUnidade(unidadeNormalizada);
    }

    private static int limitar(int valor, int minimo, int maximo) {
        return Math.max(minimo, Math.min(maximo, valor));
    }

    public static class ConfigNivel {
        private final List<Wave> waves;

        public ConfigNivel(List<Wave> waves) {
            this.waves = normalizarWaves(waves);
        }

        public static ConfigNivel criar(Wave... waves) {
            return new ConfigNivel(Arrays.asList(waves));
        }

        public List<Wave> getWaves() {
            return new ArrayList<>(waves);
        }

        private static List<Wave> normalizarWaves(List<Wave> waves) {
            List<Wave> resultado = new ArrayList<>();
            if (waves == null) {
                return resultado;
            }

            for (Wave wave : waves) {
                if (resultado.size() >= MAX_WAVES_NIVEL) {
                    break;
                }
                if (wave != null && !wave.getUnidades().isEmpty()) {
                    resultado.add(wave);
                }
            }

            return resultado;
        }
    }

    public static class Wave {
        private final List<String> unidades;

        public Wave(List<String> unidades) {
            this.unidades = normalizarUnidades(unidades);
        }

        public static Wave criar(String... unidades) {
            return new Wave(Arrays.asList(unidades));
        }

        public List<String> getUnidades() {
            return new ArrayList<>(unidades);
        }

        private static List<String> normalizarUnidades(List<String> unidades) {
            List<String> resultado = new ArrayList<>();
            if (unidades == null) {
                return resultado;
            }

            for (String unidade : unidades) {
                if (resultado.size() >= MAX_UNIDADES_GRUPO_HORDA) {
                    break;
                }
                if (unidade != null && !unidade.trim().isEmpty()) {
                    String nomeUnidade = normalizarEntradaWave(unidade);
                    if (!nomeUnidade.isEmpty()) {
                        resultado.add(nomeUnidade);
                    }
                }
            }

            return resultado;
        }
    }

    private static class RegraQuantidade {
        private final int dungeon;
        private final int nivelInicial;
        private final int nivelFinal;
        private final List<Integer> quantidadesPorWave;

        RegraQuantidade(int dungeon, int nivelInicial, int nivelFinal, int... quantidadesPorWave) {
            this.dungeon = limitar(dungeon, GRUPO_MINIMO, GRUPO_MAXIMO);
            this.nivelInicial = limitar(Math.min(nivelInicial, nivelFinal), GerenciadorNivelBot.NIVEL_MINIMO, GerenciadorNivelBot.NIVEL_MAXIMO);
            this.nivelFinal = limitar(Math.max(nivelInicial, nivelFinal), GerenciadorNivelBot.NIVEL_MINIMO, GerenciadorNivelBot.NIVEL_MAXIMO);
            this.quantidadesPorWave = normalizarQuantidades(quantidadesPorWave);
        }

        boolean atende(int dungeon, int nivel) {
            return this.dungeon == dungeon
                    && nivel >= nivelInicial
                    && nivel <= nivelFinal;
        }

        List<Integer> getQuantidadesPorWave() {
            return new ArrayList<>(quantidadesPorWave);
        }

        private static List<Integer> normalizarQuantidades(int... quantidadesPorWave) {
            List<Integer> resultado = new ArrayList<>();
            if (quantidadesPorWave == null) {
                return resultado;
            }

            for (int quantidade : quantidadesPorWave) {
                if (resultado.size() >= MAX_WAVES_NIVEL) {
                    break;
                }
                if (quantidade > 0) {
                    resultado.add(limitar(quantidade, 1, MAX_UNIDADES_GRUPO_HORDA));
                }
            }

            return resultado;
        }
    }
}
