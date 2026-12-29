package com.games.herti.Ferramentas;

import android.content.Context;
import android.content.SharedPreferences;
import org.json.JSONArray;
import org.json.JSONException;

public class SharedPrefUtil {

    private static final String SHARED_PREFS = "sharedPrefs";
    public static final String PREF_CAPA = "PREF_CAPA";
    public static final String PREF_ANUNCIOS_COUNT = "PREF_ANUNCIOS_COUNT";
    public static final String PREF_IDIOMA = "PREF_IDIOMA";
    public static final String PREF_BARALHO = "PREF_BARALHO";
    public static final String PREF_SOM = "PREF_SOM";
    /** Música de fundo da partida escolhida nas configurações ("classica" ou "taverna"). */
    public static final String PREF_MUSICA_PARTIDA = "PREF_MUSICA_PARTIDA";
    public static final String PREF_ANUNCIO_REWARDED = "PREF_ANUNCIO_REWARDED";
    public static final String PREF_TAREFA_PACK = "PREF_TAREFA_PACK";
    public static final String PREF_GUARDIOES_NIVEL_SELECIONADO = "PREF_GUARDIOES_NIVEL_SELECIONADO_V2";
    public static final String PREF_GUARDIOES_NIVEL_MAXIMO = "PREF_GUARDIOES_NIVEL_MAXIMO_V2";
    public static final String PREF_REMOVE_ADS = "PREF_REMOVE_ADS";
    public static final String PREF_REMOVE_ADS_PRECO = "PREF_REMOVE_ADS_PRECO";
    public static final String PREF_HERO_CARD = "PREF_HERO_CARD";
    public static final String PREF_MODO_FLORESTA_CAOS = "PREF_MODO_FLORESTA_CAOS";
    public static final String PREF_MODO_DUELO = "PREF_MODO_DUELO";
    public static final String PREF_FLORESTA_CAOS_MAX_WAVE = "PREF_FLORESTA_CAOS_MAX_WAVE";
    /** Maior nível alcançado no modo Sobrevivência. */
    public static final String PREF_SOBREVIVENCIA_RECORDE = "PREF_SOBREVIVENCIA_RECORDE";
    /** Recorde da semana/do dia na Sobrevivência e a semana/o dia a que ele pertence (ranking semanal e diário). */
    public static final String PREF_SOBREVIVENCIA_RECORDE_SEMANA = "PREF_SOBREVIVENCIA_RECORDE_SEMANA";
    public static final String PREF_SOBREVIVENCIA_SEMANA_ID = "PREF_SOBREVIVENCIA_SEMANA_ID";
    public static final String PREF_SOBREVIVENCIA_RECORDE_DIA = "PREF_SOBREVIVENCIA_RECORDE_DIA";
    public static final String PREF_SOBREVIVENCIA_DIA_ID = "PREF_SOBREVIVENCIA_DIA_ID";
    /** O jogador já fez (ou pulou) o tutorial que aparece antes da primeira partida. */
    public static final String PREF_TUTORIAL_FEITO = "PREF_TUTORIAL_FEITO";
    /** Modo desenvolvedor ligado na janela Desenvolvedor (só vale no build de teste). */
    public static final String PREF_MODO_DEV = "PREF_MODO_DEV";
    /** Estilo visual dos painéis e botões (EstiloUI); 0 = atual. */
    public static final String PREF_ESTILO_VISUAL = "PREF_ESTILO_VISUAL";
    /** Formato dos botões do Arcano azul (EstiloUI.BOTAO_*). */
    public static final String PREF_FORMATO_BOTAO = "PREF_FORMATO_BOTAO";
    /** Mostrador de moedas da barra no Arcano azul (EstiloUI.MOEDAS_*). */
    public static final String PREF_FORMATO_MOEDAS = "PREF_FORMATO_MOEDAS";
    /** Data (yyyy-MM-dd) do último resgate da recompensa diária. */
    public static final String PREF_RECOMPENSA_DIARIA = "PREF_RECOMPENSA_DIARIA";
    /** Data (yyyy-MM-dd) e quantidade dos anúncios premiados assistidos nesse dia. */
    public static final String PREF_ANUNCIO_MOEDAS_DIA = "PREF_ANUNCIO_MOEDAS_DIA";
    public static final String PREF_ANUNCIO_MOEDAS_QTD = "PREF_ANUNCIO_MOEDAS_QTD";

    // Salva um array de arrays de strings em Shared Preferences
    public static void saveStringArray(Context context, String[] array, String baseKey) {
        SharedPreferences sharedPreferences = context.getSharedPreferences(SHARED_PREFS, Context.MODE_PRIVATE);
        SharedPreferences.Editor editor = sharedPreferences.edit();

        // Converte o array de strings para JSON
        JSONArray jsonArray = new JSONArray();
        for (String item : array) {
            jsonArray.put(item);
        }
        String jsonString = jsonArray.toString();

        // Salva o JSON no SharedPreferences
        editor.putString(baseKey, jsonString);
        editor.apply();
    }

    public static String[] loadStringArray(Context context, String baseKey, String[] defaultValue) {
        SharedPreferences sharedPreferences = context.getSharedPreferences(SHARED_PREFS, Context.MODE_PRIVATE);

        // Recupera o JSON do SharedPreferences
        String jsonString = sharedPreferences.getString(baseKey, "");
        if (!jsonString.isEmpty()) {
            try {
                JSONArray jsonArray = new JSONArray(jsonString);
                String[] array = new String[jsonArray.length()];
                for (int i = 0; i < jsonArray.length(); i++) {
                    array[i] = jsonArray.getString(i);
                }
                return array;
            } catch (JSONException e) {
                e.printStackTrace();
            }
        }

        // Retorna o valor padrão se não encontrar o dado ou ocorrer um erro
        return defaultValue;
    }

    // Salva um valor inteiro no Shared Preferences
    public static void saveInt(Context context, String key, int value) {
        SharedPreferences sharedPreferences = context.getSharedPreferences(SHARED_PREFS, Context.MODE_PRIVATE);
        SharedPreferences.Editor editor = sharedPreferences.edit();
        editor.putInt(key, value);
        editor.apply();
    }

    // Carrega um valor inteiro do Shared Preferences
    public static int loadInt(Context context, String key, int defaultValue) {
        SharedPreferences sharedPreferences = context.getSharedPreferences(SHARED_PREFS, Context.MODE_PRIVATE);
        return sharedPreferences.getInt(key, defaultValue);
    }

    public static void saveString(Context context, String key, String value) {
        SharedPreferences sharedPreferences = context.getSharedPreferences(SHARED_PREFS, Context.MODE_PRIVATE);
        SharedPreferences.Editor editor = sharedPreferences.edit();
        editor.putString(key, value);
        editor.apply();
    }

    public static String loadString(Context context, String key, String defaultValue) {
        SharedPreferences sharedPreferences = context.getSharedPreferences(SHARED_PREFS, Context.MODE_PRIVATE);
        return sharedPreferences.getString(key, defaultValue);
    }

    public static void saveBoolean(Context context, String key, boolean value) {
        SharedPreferences sharedPreferences = context.getSharedPreferences(SHARED_PREFS, Context.MODE_PRIVATE);
        SharedPreferences.Editor editor = sharedPreferences.edit();
        editor.putBoolean(key, value);
        editor.apply();
    }

    public static boolean loadBoolean(Context context, String key, boolean defaultValue) {
        SharedPreferences sharedPreferences = context.getSharedPreferences(SHARED_PREFS, Context.MODE_PRIVATE);
        return sharedPreferences.getBoolean(key, defaultValue);
    }
}
