package com.games.herti.GameController;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotEquals;

import java.util.Calendar;

import org.junit.Test;

public class ModoSobrevivenciaPeriodoTest {

    private static Calendar data(int ano, int mes, int dia) {
        Calendar c = Calendar.getInstance();
        c.clear();
        c.set(ano, mes, dia, 12, 0);
        return c;
    }

    @Test
    public void semanaComecaNaSegunda() {
        // 21/12/2026 é segunda: domingo 20 é da semana anterior, sábado 26 e domingo 27 da mesma.
        int segunda = ModoSobrevivencia.idSemana(data(2026, Calendar.DECEMBER, 21));
        assertEquals(segunda, ModoSobrevivencia.idSemana(data(2026, Calendar.DECEMBER, 27)));
        assertNotEquals(segunda, ModoSobrevivencia.idSemana(data(2026, Calendar.DECEMBER, 20)));
    }

    @Test
    public void viradaDoAnoNaoMisturaSemanas() {
        // 31/12/2026 (quinta) e 01/01/2027 (sexta) são a mesma semana ISO (2026-53).
        assertEquals(ModoSobrevivencia.idSemana(data(2026, Calendar.DECEMBER, 31)),
                ModoSobrevivencia.idSemana(data(2027, Calendar.JANUARY, 1)));
        assertNotEquals(ModoSobrevivencia.idSemana(data(2026, Calendar.JANUARY, 1)),
                ModoSobrevivencia.idSemana(data(2027, Calendar.JANUARY, 1)));
    }

    @Test
    public void diaMudaACadaDia() {
        assertNotEquals(ModoSobrevivencia.idDia(data(2026, Calendar.DECEMBER, 21)),
                ModoSobrevivencia.idDia(data(2026, Calendar.DECEMBER, 22)));
        assertEquals(2026355, ModoSobrevivencia.idDia(data(2026, Calendar.DECEMBER, 21)));
    }
}
