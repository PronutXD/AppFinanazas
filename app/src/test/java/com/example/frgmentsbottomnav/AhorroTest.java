package com.example.frgmentsbottomnav;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import com.example.frgmentsbottomnav.Modelo.Meta;
import com.example.frgmentsbottomnav.Modelo.MovimientoAhorro;
import com.example.frgmentsbottomnav.util.EstadoMeta;
import com.example.frgmentsbottomnav.util.ResumenAhorro;

import org.junit.Test;

import java.util.ArrayList;
import java.util.Calendar;
import java.util.List;

public class AhorroTest {

    private static long f(int y, int m, int d) {
        Calendar c = Calendar.getInstance();
        c.clear();
        c.set(y, m - 1, d, 12, 0, 0);
        return c.getTimeInMillis();
    }

    private static Meta meta(long id, double objetivo, long fechaObj) {
        Meta m = new Meta("Moto", objetivo, fechaObj, f(2026, 1, 1));
        m.setId(id);
        return m;
    }

    private static MovimientoAhorro aporte(long metaId, double monto, long fecha) {
        return new MovimientoAhorro(metaId, monto, MovimientoAhorro.APORTE, fecha, "");
    }

    private static MovimientoAhorro retiro(long metaId, double monto, long fecha) {
        return new MovimientoAhorro(metaId, monto, MovimientoAhorro.RETIRO, fecha, "freno de la moto");
    }

    @Test
    public void ahorradoEsAportesMenosRetiros() {
        Meta m = meta(1, 8000, 0);
        List<MovimientoAhorro> movs = new ArrayList<>();
        movs.add(aporte(1, 3000, f(2026, 11, 1)));
        movs.add(aporte(1, 500, f(2026, 12, 1)));
        movs.add(retiro(1, 300, f(2026, 12, 5)));
        EstadoMeta e = EstadoMeta.de(m, movs, f(2026, 12, 19));
        assertEquals(3200.0, e.ahorrado(), 0.001);
        assertEquals(4800.0, e.faltante(), 0.001);
        assertEquals(40, e.porcentaje());
        assertFalse(e.completada());
    }

    @Test
    public void ignoraMovimientosDeOtrasMetas() {
        Meta m = meta(1, 1000, 0);
        List<MovimientoAhorro> movs = new ArrayList<>();
        movs.add(aporte(1, 100, f(2026, 12, 1)));
        movs.add(aporte(2, 900, f(2026, 12, 1)));
        assertEquals(100.0, EstadoMeta.de(m, movs, f(2026, 12, 19)).ahorrado(), 0.001);
    }

    @Test
    public void metaCompletada() {
        Meta m = meta(1, 1000, 0);
        List<MovimientoAhorro> movs = new ArrayList<>();
        movs.add(aporte(1, 1000, f(2026, 12, 1)));
        EstadoMeta e = EstadoMeta.de(m, movs, f(2026, 12, 19));
        assertTrue(e.completada());
        assertEquals(100, e.porcentaje());
        assertEquals(0.0, e.faltante(), 0.001);
        // un retiro la deja de nuevo incompleta
        movs.add(retiro(1, 100, f(2026, 12, 10)));
        assertFalse(EstadoMeta.de(m, movs, f(2026, 12, 19)).completada());
    }

    @Test
    public void sobreahorroNoPasaDel100() {
        Meta m = meta(1, 1000, 0);
        List<MovimientoAhorro> movs = new ArrayList<>();
        movs.add(aporte(1, 1500, f(2026, 12, 1)));
        EstadoMeta e = EstadoMeta.de(m, movs, f(2026, 12, 19));
        assertEquals(100, e.porcentaje());
        assertEquals(1500.0, e.ahorrado(), 0.001);
    }

    @Test
    public void aporteMensualSugerido() {
        // faltan 4,800 y quedan 6 meses → 800
        Meta m = meta(1, 8000, f(2027, 6, 19));
        List<MovimientoAhorro> movs = new ArrayList<>();
        movs.add(aporte(1, 3200, f(2026, 12, 1)));
        EstadoMeta e = EstadoMeta.de(m, movs, f(2026, 12, 19));
        assertEquals(6, e.mesesRestantes());
        assertEquals(800.0, e.aporteMensualSugerido(), 0.001);
    }

    @Test
    public void sinFechaOCompletadaOVencida_noHaySugerencia() {
        List<MovimientoAhorro> vacio = new ArrayList<>();
        assertEquals(0.0, EstadoMeta.de(meta(1, 8000, 0), vacio, f(2026, 12, 19)).aporteMensualSugerido(), 0.001);
        EstadoMeta vencida = EstadoMeta.de(meta(1, 8000, f(2026, 6, 1)), vacio, f(2026, 12, 19));
        assertTrue(vencida.vencida());
        assertEquals(0.0, vencida.aporteMensualSugerido(), 0.001);
        List<MovimientoAhorro> lleno = new ArrayList<>();
        lleno.add(aporte(1, 8000, f(2026, 12, 1)));
        assertEquals(0.0, EstadoMeta.de(meta(1, 8000, f(2027, 6, 1)), lleno, f(2026, 12, 19)).aporteMensualSugerido(), 0.001);
    }

    @Test
    public void ultimoMesCuentaComoUno() {
        // quedan 10 días: 1 mes (no se divide entre 0)
        Meta m = meta(1, 1000, f(2026, 12, 29));
        EstadoMeta e = EstadoMeta.de(m, new ArrayList<MovimientoAhorro>(), f(2026, 12, 19));
        assertEquals(1, e.mesesRestantes());
        assertEquals(1000.0, e.aporteMensualSugerido(), 0.001);
    }

    @Test
    public void retiroNoPuedeExcederLoAhorrado() {
        List<MovimientoAhorro> movs = new ArrayList<>();
        movs.add(aporte(1, 500, f(2026, 12, 1)));
        assertEquals(500.0, EstadoMeta.maximoRetirable(movs, 1, null), 0.001);
        MovimientoAhorro r = retiro(1, 200, f(2026, 12, 2));
        movs.add(r);
        // al editar ese retiro se puede llegar hasta 500 de nuevo
        assertEquals(500.0, EstadoMeta.maximoRetirable(movs, 1, r), 0.001);
        assertEquals(300.0, EstadoMeta.maximoRetirable(movs, 1, null), 0.001);
    }

    @Test
    public void borrarUnAporteNoPuedeDejarSaldoNegativo() {
        List<MovimientoAhorro> movs = new ArrayList<>();
        MovimientoAhorro a = aporte(1, 500, f(2026, 12, 1));
        movs.add(a);
        movs.add(retiro(1, 400, f(2026, 12, 2)));
        assertFalse(EstadoMeta.saldoQuedaValido(movs, 1, a, null));
        // bajar el aporte a 450 sí es válido; a 300 no
        assertTrue(EstadoMeta.saldoQuedaValido(movs, 1, a, aporte(1, 450, f(2026, 12, 1))));
        assertFalse(EstadoMeta.saldoQuedaValido(movs, 1, a, aporte(1, 300, f(2026, 12, 1))));
    }

    @Test
    public void totalEntreMetasEsUnaSolaBolsa() {
        List<MovimientoAhorro> movs = new ArrayList<>();
        movs.add(aporte(1, 3000, f(2026, 12, 1)));
        movs.add(aporte(2, 1000, f(2026, 12, 2)));
        movs.add(retiro(1, 400, f(2026, 12, 3)));
        assertEquals(3600.0, ResumenAhorro.totalAhorrado(movs), 0.001);
    }

    @Test
    public void netoDelMesYPorSemana() {
        List<MovimientoAhorro> movs = new ArrayList<>();
        movs.add(aporte(1, 1000, f(2026, 11, 30)));  // noviembre
        movs.add(aporte(1, 500, f(2026, 12, 1)));    // martes
        movs.add(retiro(1, 100, f(2026, 12, 19)));   // sábado (misma semana que el 14-20)
        movs.add(aporte(1, 50, f(2026, 12, 20)));    // domingo, sigue en la semana del lunes 14
        long ahora = f(2026, 12, 19);

        double[] meses = ResumenAhorro.netoPorPeriodo(movs, ahora, false, 2, null);
        assertEquals(1000.0, meses[0], 0.001);
        assertEquals(450.0, meses[1], 0.001);

        long[] inicios = new long[3];
        double[] semanas = ResumenAhorro.netoPorPeriodo(movs, ahora, true, 3, inicios);
        // semana actual: lunes 14 al domingo 20
        assertEquals(-50.0, semanas[2], 0.001);
        assertEquals(f(2026, 12, 14) - 12 * 3600 * 1000L, inicios[2]);
    }

    @Test
    public void mesAnteriorCruzaDeAnio() {
        List<MovimientoAhorro> movs = new ArrayList<>();
        movs.add(aporte(1, 200, f(2026, 12, 15)));
        double[] m = ResumenAhorro.netoPorPeriodo(movs, f(2027, 1, 10), false, 2, null);
        assertEquals(200.0, m[0], 0.001);
        assertEquals(0.0, m[1], 0.001);
    }
}
