package com.games.herti.Ferramentas;

import android.view.View;
import android.widget.ImageView;
import android.widget.TextView;

import java.io.Serializable;
import java.util.ArrayList;
import java.util.List;

public class ControleValores implements Serializable {

    private String controle;
    private List<ItemValor> valores;

    public ControleValores()
    {
        this.valores = new ArrayList<>();
    }

    public ControleValores(String pControle)
    {
        this.controle = pControle;
        this.valores = new ArrayList<>();
    }

    public List<ItemValor> getValores() {
        return valores;
    }

    public int size() {
        return valores != null ? valores.size() : 0;
    }

    public boolean isEmpty() {
        return size() == 0;
    }

    public void adicionarView(String pItem, View pValor) {
        if(this.valores == null)
            this.valores = new ArrayList<>();

        this.valores.add(new ItemValor(pItem, pValor));
    }

    public void adicionarImageView(String pItem, ImageView pValor) {
        if(this.valores == null)
            this.valores = new ArrayList<>();

        this.valores.add(new ItemValor(pItem, pValor));
    }

    public void adicionarTextView(String pItem, TextView pValor) {
        if(this.valores == null)
            this.valores = new ArrayList<>();

        this.valores.add(new ItemValor(pItem, pValor));
    }

    public ItemValor obterItemValor(String pItem) {
        if(this.valores != null && this.valores.size() > 0)
        {
            for (ItemValor item: this.valores) {

                if(item.getItem().toLowerCase().equals(pItem.toLowerCase()))
                {
                    return item;
                }
            }
        }

        return new ItemValor();
    }

    public View obterView(String pItem) {
        return obterItemValor(pItem).getViewValor();
    }

    public ImageView obterImageView(String pItem) {
        ItemValor itemValor = obterItemValor(pItem);
        ImageView imageView = itemValor.getImgValor();

        if (imageView != null) {
            return imageView;
        }

        View view = itemValor.getViewValor();
        return view instanceof ImageView ? (ImageView) view : null;
    }

    public TextView obterTextView(String pItem) {
        ItemValor itemValor = obterItemValor(pItem);
        TextView textView = itemValor.getTxtValor();

        if (textView != null) {
            return textView;
        }

        View view = itemValor.getViewValor();
        return view instanceof TextView ? (TextView) view : null;
    }

}
