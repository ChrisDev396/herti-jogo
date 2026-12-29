package com.games.herti.Ferramentas;

import android.content.Context;
import android.content.res.Configuration;

/**
 * Estilo visual dos painéis e botões, para comparar opções antes de trocar de vez.
 * 0 = atual (padrão, nada muda); 1 = Forja; 2 = Arcano; 3 = Bosque; 4 = Arcano azul.
 *
 * Cada estilo é um conjunto de recursos com o mesmo nome dos atuais, nas pastas
 * drawable-mcc901 (desenhos, todos no {@link EstiloDrawable}) e values-mcc901-mnc00N (cores).
 * A tela aberta com {@link #aplicar(Context)} usa o conjunto do estilo escolhido; sem estilo
 * escolhido, o contexto volta igual e valem os recursos normais.
 */
public final class EstiloUI {
    public static final int ATUAL = 0;
    public static final int FORJA = 1;
    public static final int ARCANO = 2;
    public static final int BOSQUE = 3;
    /** Usa as cores normais do app (não tem pasta values própria). */
    public static final int ARCANO_AZUL = 4;
    public static final String[] NOMES = {"Atual", "Forja", "Arcano", "Bosque", "Arcano azul"};

    // Formatos dos botões (só no Arcano azul).
    public static final int BOTAO_CRISTAL = 0;
    public static final int BOTAO_ARREDONDADO = 1;
    public static final int BOTAO_PILULA = 2;
    public static final int BOTAO_QUADRADO = 3;
    public static final String[] NOMES_BOTAO = {"Cristal", "Arredondado", "Pílula", "Quadrado"};

    // Mostrador de moedas da barra do topo (só no Arcano azul).
    public static final int MOEDAS_CRISTAL = 0;
    public static final int MOEDAS_EMBUTIDO = 1;
    public static final int MOEDAS_SALTADO = 2;
    public static final int MOEDAS_PLACA = 3;
    public static final String[] NOMES_MOEDAS = {"Cristal", "Embutido", "Moeda saltada", "Placa azul"};

    /** Código de operadora que não existe: nunca coincide com o de um chip de verdade. */
    private static final int MCC = 901;

    private EstiloUI() {
    }

    public static int escolhido(Context context) {
        int estilo = SharedPrefUtil.loadInt(context, SharedPrefUtil.PREF_ESTILO_VISUAL, ATUAL);
        return estilo >= ATUAL && estilo < NOMES.length ? estilo : ATUAL;
    }

    public static void escolher(Context context, int estilo) {
        SharedPrefUtil.saveInt(context, SharedPrefUtil.PREF_ESTILO_VISUAL, estilo);
    }

    public static int formatoEscolhido(Context context) {
        int formato = SharedPrefUtil.loadInt(context, SharedPrefUtil.PREF_FORMATO_BOTAO, BOTAO_ARREDONDADO);
        return formato >= 0 && formato < NOMES_BOTAO.length ? formato : BOTAO_ARREDONDADO;
    }

    public static int moedasEscolhidas(Context context) {
        int moedas = SharedPrefUtil.loadInt(context, SharedPrefUtil.PREF_FORMATO_MOEDAS, MOEDAS_CRISTAL);
        return moedas >= 0 && moedas < NOMES_MOEDAS.length ? moedas : MOEDAS_CRISTAL;
    }

    /** Como o formato dos botões: escolher um já liga o Arcano azul. */
    public static void escolherMoedas(Context context, int moedas) {
        SharedPrefUtil.saveInt(context, SharedPrefUtil.PREF_FORMATO_MOEDAS, moedas);
        escolher(context, ARCANO_AZUL);
    }

    /** Os formatos são do Arcano azul: escolher um já liga esse estilo. */
    public static void escolherFormato(Context context, int formato) {
        SharedPrefUtil.saveInt(context, SharedPrefUtil.PREF_FORMATO_BOTAO, formato);
        escolher(context, ARCANO_AZUL);
    }

    /** Para o attachBaseContext das telas. */
    public static Context aplicar(Context base) {
        return contexto(base, escolhido(base));
    }

    public static Context contexto(Context base, int estilo) {
        return contexto(base, estilo, formatoEscolhido(base), moedasEscolhidas(base));
    }

    public static Context contexto(Context base, int estilo, int formato, int moedas) {
        if (estilo == ATUAL) return base;
        Configuration config = new Configuration(base.getResources().getConfiguration());
        config.mcc = MCC;
        // Estilo na unidade, botão na dezena e moedas na centena (o Arcano azul não tem pasta mnc própria).
        config.mnc = estilo == ARCANO_AZUL ? estilo + 10 * formato + 100 * moedas : estilo;
        return base.createConfigurationContext(config);
    }

    /** Estilo em uso neste contexto (0 = atual). */
    public static int de(Context context) {
        return de(context.getResources().getConfiguration());
    }

    static int de(Configuration config) {
        return config.mcc == MCC ? config.mnc % 10 : ATUAL;
    }

    static int formatoDe(Configuration config) {
        return config.mcc == MCC ? config.mnc / 10 % 10 : BOTAO_CRISTAL;
    }

    /** Mostrador de moedas em uso neste contexto. */
    public static int moedasDe(Context context) {
        return moedasDe(context.getResources().getConfiguration());
    }

    static int moedasDe(Configuration config) {
        return config.mcc == MCC ? config.mnc / 100 : MOEDAS_CRISTAL;
    }

    /** Mesma cor com outra opacidade. */
    public static int alfa(int cor, int alfa) {
        return (cor & 0x00FFFFFF) | (alfa << 24);
    }
}
