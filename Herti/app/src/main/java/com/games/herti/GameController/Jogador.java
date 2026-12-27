package com.games.herti.GameController;

import android.view.View;

import com.games.herti.GameController.Efeitos.Tipo;

import java.util.ArrayList;
import java.util.List;

public class Jogador{

public Jogador(int a, List<CartaBase> lstCartaBase,
               String[] baralho, String borda){
    this.baralho = baralho;
    this.a = a;
    for (int i = 0;i<baralho.length;i++){
        lstCartaBase.get(i).nome = baralho[i];

        if(i > 5){
            lstCartaBase.get(i).noBaralho = true;
            lstCartaBase.get(i).view(CartaBase.VIEW_CARTA).setVisibility(View.GONE);
        }
        Tipo.imagemCarta(lstCartaBase.get(i), lstCartaBase.get(i).imgAnim.getContext(), false);

        this.cartaSelecionada = lstCartaBase;

    }
    this.borda = borda;
}
    public String[] baralho;
    public List<CartaBase> cartaSelecionada = new ArrayList<>();
    public int a;
    public String borda;

}
