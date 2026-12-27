package com.games.herti.Ferramentas;

public enum Idioma {
    ID("id"),
    DE("de"),
    EN("en"),
    ES("es"),
    HI("hi"),
    JA("ja"),
    KO("ko"),
    PT_BR("pt_br"),
    RU("ru"),
    TH("th"),
    TR("tr"),
    ZH_CN("zh_cn");

    public final String codigo;

    Idioma(String codigo) {
        this.codigo = codigo;
    }

    public static Idioma fromCodigo(String codigo) {
        if (codigo == null) {
            return EN;
        }

        for (Idioma idioma : values()) {
            if (idioma.codigo.equalsIgnoreCase(codigo.trim())) {
                return idioma;
            }
        }
        return EN;
    }
}
