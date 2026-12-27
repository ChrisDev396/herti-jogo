package com.games.herti.GameController;

import com.games.herti.Ferramentas.ControleValores;
import org.junit.Test;
import java.util.Arrays;
import static org.junit.Assert.*;

public class EstadoCombateEncontroTest {
    private CartaBase carta(String tipo) {
        CartaBase carta = new CartaBase(tipo, null, null,
                (ControleValores) null, (ControleValores) null, null);
        carta.tipo = tipo;
        carta.vida = 20;
        return carta;
    }

    @Test public void apoiosNaoRecebemDanoNemImpedemVitoria() {
        EstadoCombateNovo estado = new EstadoCombateNovo();
        CartaBase principal = carta("unidade");
        CartaBase sentinela = carta("sentinela");
        CartaBase magia = carta("magia");
        assertFalse(estado.hordaDestruidaLogica(Arrays.asList(sentinela, principal, magia)));
        assertTrue(estado.reservarDano(sentinela, 10).vazia());
        assertTrue(estado.reservarDano(magia, 10).vazia());
        estado.reservarDano(principal, 20);
        assertTrue(estado.hordaDestruidaLogica(Arrays.asList(sentinela, principal, magia)));
        assertEquals(20, estado.vidaLogica(sentinela));
        assertEquals(20, estado.vidaLogica(magia));
    }
}
