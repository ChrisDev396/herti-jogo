package com.games.herti;

import android.content.Context;
import android.view.View;

import androidx.constraintlayout.widget.ConstraintLayout;

import com.games.herti.Ferramentas.Animacao;
import com.games.herti.Ferramentas.TamanhoUI;
import com.games.herti.GameController.CartaBase;

public class SalaNovoModoArmadura {
    public enum Slot {
        DIREITA,
        ESQUERDA
    }

    public interface CartaFactory {
        CartaBase criar(String nomeCarta, ConstraintLayout.LayoutParams paramsCarta);
    }

    private final Context context;
    private final SalaNovoModoMao maoView;
    private final CartaFactory cartaFactory;
    private final Animacao animacao;

    private CartaBase armaduraDireita;
    private CartaBase armaduraEsquerda;
    private boolean armaduraDireitaReservada;
    private boolean armaduraEsquerdaReservada;

    public SalaNovoModoArmadura(Context context, SalaNovoModoMao maoView, CartaFactory cartaFactory, Animacao animacao) {
        this.context = context;
        this.maoView = maoView;
        this.cartaFactory = cartaFactory;
        this.animacao = animacao;
    }

    public Slot getSlotLivre() {
        if (!slotOcupado(Slot.DIREITA)) {
            return Slot.DIREITA;
        }

        if (!slotOcupado(Slot.ESQUERDA)) {
            return Slot.ESQUERDA;
        }

        return null;
    }

    public boolean existeSlotLivre() {
        return getSlotLivre() != null;
    }

    private boolean slotOcupado(Slot slot) {
        if (slot == Slot.DIREITA && armaduraDireitaReservada) {
            return true;
        }

        if (slot == Slot.ESQUERDA && armaduraEsquerdaReservada) {
            return true;
        }

        CartaBase armadura = slot == Slot.DIREITA ? armaduraDireita : armaduraEsquerda;
        return armadura != null
                && !armadura.cemiterio
                && armadura.view(CartaBase.VIEW_CARTA) != null
                && armadura.view(CartaBase.VIEW_CARTA).getParent() != null
                && armadura.view(CartaBase.VIEW_CARTA).getVisibility() == View.VISIBLE;
    }

    private boolean nomeCartaValido(String nomeCarta) {
        return nomeCarta != null
                && !nomeCarta.trim().isEmpty()
                && !"null".equalsIgnoreCase(nomeCarta.trim());
    }

    private int getDp(float valor) {
        return TamanhoUI.px(context, valor);
    }
}
