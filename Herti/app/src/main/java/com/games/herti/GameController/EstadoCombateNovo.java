package com.games.herti.GameController;

import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;

public class EstadoCombateNovo {
    private final Map<CartaBase, Integer> danoReservadoPorCarta = new IdentityHashMap<>();

    public ReservaDano reservarDano(CartaBase carta, int dano) {
        if (!cartaVivaLogica(carta) || dano <= 0) {
            return ReservaDano.vazia(carta);
        }

        int danoNormalizado = Math.max(0, dano);
        danoReservadoPorCarta.put(carta, getDanoReservado(carta) + danoNormalizado);
        return new ReservaDano(carta, danoNormalizado);
    }

    public ReservaDano reservarDanoParaZerar(CartaBase carta) {
        if (!cartaVivaLogica(carta)) {
            return ReservaDano.vazia(carta);
        }

        return reservarDano(carta, defesaLogica(carta) + vidaLogica(carta));
    }

    public void confirmarDano(ReservaDano reserva) {
        if (reserva == null || reserva.vazia()) {
            return;
        }

        CartaBase carta = reserva.carta;
        int danoAtual = getDanoReservado(carta);
        int novoDano = Math.max(0, danoAtual - reserva.dano);
        if (novoDano <= 0) {
            danoReservadoPorCarta.remove(carta);
        } else {
            danoReservadoPorCarta.put(carta, novoDano);
        }
    }

    public void limparTudo() {
        danoReservadoPorCarta.clear();
    }

    public boolean cartaVivaLogica(CartaBase carta) {
        return carta != null
                && !carta.cemiterio
                && !carta.ehApoioInimigo()
                && !carta.aguardandoEntradaHorda
                && vidaLogica(carta) > 0;
    }

    public int vidaLogica(CartaBase carta) {
        if (carta == null || carta.cemiterio) {
            return 0;
        }

        int danoReservado = getDanoReservado(carta);
        int danoNaVida = Math.max(0, danoReservado - Math.max(0, carta.defesaBotAtual));
        return Math.max(0, carta.vida - danoNaVida);
    }

    public int defesaLogica(CartaBase carta) {
        if (carta == null || carta.cemiterio) {
            return 0;
        }

        return Math.max(0, carta.defesaBotAtual - getDanoReservado(carta));
    }

    public boolean hordaDestruidaLogica(List<CartaBase> inimigos) {
        if (inimigos == null || inimigos.isEmpty()) {
            return false;
        }

        for (CartaBase inimigo : inimigos) {
            if (cartaVivaLogica(inimigo)) {
                return false;
            }
        }

        return true;
    }

    private int getDanoReservado(CartaBase carta) {
        Integer dano = danoReservadoPorCarta.get(carta);
        return dano != null ? Math.max(0, dano) : 0;
    }

    public static class ReservaDano {
        public final CartaBase carta;
        public final int dano;

        private ReservaDano(CartaBase carta, int dano) {
            this.carta = carta;
            this.dano = Math.max(0, dano);
        }

        private static ReservaDano vazia(CartaBase carta) {
            return new ReservaDano(carta, 0);
        }

        public boolean vazia() {
            return carta == null || dano <= 0;
        }
    }
}
