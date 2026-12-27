package com.games.herti.Ferramentas;

import android.view.View;
import android.widget.ImageView;
import android.widget.TextView;

import java.io.Serializable;

public class ItemValor implements Serializable {

    private String item;
    private String valor;
    private String tipo;

    private View viewValor;
    private TextView txtValor;
    private ImageView imgValor;

    public ItemValor()
    {
    }

    public ItemValor(String pItem, String pValor)
    {
        this.item = pItem;
        this.valor = pValor;
        this.tipo = "string";
    }

    public ItemValor(String pItem, String pValor, String pTipo)
    {
        this.item = pItem;
        this.valor = pValor;
        this.tipo = pTipo;
    }

    public ItemValor(String pItem, View pValor)
    {
        this.item = pItem;
        this.viewValor = pValor;
        this.tipo = obterNomeTipo(pValor);
    }

    public ItemValor(String pItem, View pValor, String pTipo)
    {
        this.item = pItem;
        this.viewValor = pValor;
        this.tipo = pTipo;
    }

    public ItemValor(String pItem, ImageView pValor)
    {
        this.item = pItem;
        this.imgValor = pValor;
        this.tipo = obterNomeTipo(pValor);
    }

    public ItemValor(String pItem, ImageView pValor, String pTipo)
    {
        this.item = pItem;
        this.imgValor = pValor;
        this.tipo = pTipo;
    }

    public ItemValor(String pItem, TextView pValor)
    {
        this.item = pItem;
        this.txtValor = pValor;
        this.tipo = obterNomeTipo(pValor);
    }

    public ItemValor(String pItem, TextView pValor, String pTipo)
    {
        this.item = pItem;
        this.txtValor = pValor;
        this.tipo = pTipo;
    }

    public String getItem() {
        return this.item;
    }

    public View getViewValor() {
        if (viewValor != null) return viewValor;
        if (imgValor != null) return imgValor;
        return txtValor;
    }

    public TextView getTxtValor() {
        return txtValor;
    }

    public ImageView getImgValor() {
        return imgValor;
    }

    private String obterNomeTipo(Object valor) {
        return valor != null ? valor.getClass().getSimpleName() : "";
    }
}
