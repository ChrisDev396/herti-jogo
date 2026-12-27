package com.games.herti.Ferramentas;

public class TextoImagem {

    public enum Tipo {
        TEXTO,
        IMAGEM
    }

    public Tipo tipo;
    public String texto;
    public int drawableId;

    private TextoImagem(Tipo tipo, String texto, int drawableId) {
        this.tipo = tipo;
        this.texto = texto;
        this.drawableId = drawableId;
    }

    public static TextoImagem texto(String texto) {
        return new TextoImagem(Tipo.TEXTO, texto, 0);
    }

    public static TextoImagem imagem(int drawableId) {
        return new TextoImagem(Tipo.IMAGEM, null, drawableId);
    }
}