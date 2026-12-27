package com.games.herti.Ferramentas;

import android.content.Context;

import java.util.Locale;

public class IdiomaManager {
    private IdiomaManager() {
    }

    public static void inicializar(Context context) {
        if (context == null) {
            return;
        }

        String codigo = SharedPrefUtil.loadString(context, SharedPrefUtil.PREF_IDIOMA, "");
        if (codigo == null || codigo.trim().isEmpty()) {
            setIdioma(context, getIdiomaDoAparelho(context));
            return;
        }

        aplicarIdioma(Idioma.fromCodigo(codigo));
    }

    public static Idioma getIdioma() {
        if (ConfiguracoesUsuario.idioma == null) {
            ConfiguracoesUsuario.idioma = Idioma.EN;
        }
        return ConfiguracoesUsuario.idioma;
    }

    public static void setIdioma(Context context, Idioma idioma) {
        Idioma idiomaSeguro = idioma != null ? idioma : Idioma.EN;
        aplicarIdioma(idiomaSeguro);
        if (context != null) {
            SharedPrefUtil.saveString(context, SharedPrefUtil.PREF_IDIOMA, idiomaSeguro.codigo);
        }
    }

    private static void aplicarIdioma(Idioma idioma) {
        ConfiguracoesUsuario.idioma = idioma;
    }

    private static Idioma getIdiomaDoAparelho(Context context) {
        Locale locale = context.getResources().getConfiguration().locale;
        String linguagem = locale != null ? locale.getLanguage() : "";

        if ("pt".equalsIgnoreCase(linguagem)) return Idioma.PT_BR;
        if ("de".equalsIgnoreCase(linguagem)) return Idioma.DE;
        if ("es".equalsIgnoreCase(linguagem)) return Idioma.ES;
        if ("ja".equalsIgnoreCase(linguagem)) return Idioma.JA;
        if ("ko".equalsIgnoreCase(linguagem)) return Idioma.KO;
        if ("zh".equalsIgnoreCase(linguagem)) return Idioma.ZH_CN;
        if ("ru".equalsIgnoreCase(linguagem)) return Idioma.RU;
        if ("tr".equalsIgnoreCase(linguagem)) return Idioma.TR;
        if ("id".equalsIgnoreCase(linguagem) || "in".equalsIgnoreCase(linguagem)) return Idioma.ID;
        if ("th".equalsIgnoreCase(linguagem)) return Idioma.TH;
        if ("hi".equalsIgnoreCase(linguagem)) return Idioma.HI;
        return Idioma.EN;
    }
}
