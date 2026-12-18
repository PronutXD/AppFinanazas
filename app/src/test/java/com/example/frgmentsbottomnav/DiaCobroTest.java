package com.example.frgmentsbottomnav;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import com.example.frgmentsbottomnav.Modelo.Deuda;
import com.example.frgmentsbottomnav.Modelo.Pago;
import com.example.frgmentsbottomnav.util.CalculoDeuda;
import com.example.frgmentsbottomnav.util.EstadoDeuda;

import org.junit.Test;

import java.util.ArrayList;
import java.util.Calendar;

public class DiaCobroTest {

    private static long f(int y, int m, int d) {
        Calendar c = Calendar.getInstance();
        c.clear();
        c.set(y, m - 1, d, 10, 0, 0);
        return c.getTimeInMillis();
    }

    private static int dia(long ms) {
        Calendar c = Calendar.getInstance();
        c.setTimeInMillis(ms);
        return c.get(Calendar.DAY_OF_MONTH);
    }

    private static int mes(long ms) {
        Calendar c = Calendar.getInstance();
        c.setTimeInMillis(ms);
        return c.get(Calendar.MONTH) + 1;
    }

    /** Caso real: 35,000, cuota 1,458.34, 24 meses, 10,000 ya pagados, registrada el 17/12/2026. */
    private Deuda ejemplo(int diaCobro) {
        Deuda d = new Deuda("Banco", 35000, "Bancaria", true, 5, 2, "Años", 1458.34, "");
        d.setFechaCreacionMillis(f(2026, 12, 17));
        d.setYaPagadoInicial(10000);
        d.setDiaCobro(diaCobro);
        return d;
    }

    @Test
    public void cuotasCubiertas() {
        assertEquals(6, CalculoDeuda.cuotasCubiertas(10000, 1458.34));
        assertEquals(0, CalculoDeuda.cuotasCubiertas(0, 1458.34));
    }

    @Test
    public void finDeMes_primeraCuotaEsCompleta() {
        // Lo ya pagado baja el saldo: la próxima cuota es la completa, no el sobrante de la cuota 7
        Deuda d = ejemplo(Deuda.DIA_FIN_DE_MES);
        EstadoDeuda e = EstadoDeuda.de(d, new ArrayList<Pago>(), f(2026, 12, 17));
        EstadoDeuda.Cuota prox = e.proximaCuota();
        assertEquals(25000.0, e.saldo(), 0.001);
        assertEquals(31, dia(prox.fechaVencimiento));
        assertEquals(12, mes(prox.fechaVencimiento));
        assertEquals(1458.34, prox.montoPendiente, 0.001);
        assertEquals(1, e.delMes().size());
        assertEquals(1458.34, e.gastoDelMes(), 0.001);
        assertEquals(18, e.cuotasTotales());
    }

    @Test
    public void finDeMes_ultimaCuotaEsLaQueSobra() {
        Deuda d = ejemplo(Deuda.DIA_FIN_DE_MES);
        EstadoDeuda e = EstadoDeuda.de(d, new ArrayList<Pago>(), f(2026, 12, 17));
        java.util.List<EstadoDeuda.Cuota> p = e.pendientes();
        assertEquals(18, p.size());
        assertEquals(1458.34, p.get(16).montoPendiente, 0.001);
        assertEquals(25000.0 - 17 * 1458.34, p.get(17).montoPendiente, 0.001);
    }

    @Test
    public void finDeMes_cuotasSiguientes() {
        Deuda d = ejemplo(Deuda.DIA_FIN_DE_MES);
        assertEquals(31, dia(CalculoDeuda.fechaCuota(d, 2, 18)));
        assertEquals(1, mes(CalculoDeuda.fechaCuota(d, 2, 18)));
        assertEquals(28, dia(CalculoDeuda.fechaCuota(d, 3, 18)));
        assertEquals(2, mes(CalculoDeuda.fechaCuota(d, 3, 18)));
    }

    @Test
    public void diaFijo_siYaPasoEsteMes_sePasaAlSiguiente() {
        Deuda d = ejemplo(10); // el 17 ya pasó el día 10
        long prox = CalculoDeuda.fechaCuota(d, 1, 18);
        assertEquals(10, dia(prox));
        assertEquals(1, mes(prox));
    }

    @Test
    public void diaFijo_siTodaviaNoLlega_esEsteMes() {
        Deuda d = ejemplo(25);
        long prox = CalculoDeuda.fechaCuota(d, 1, 18);
        assertEquals(25, dia(prox));
        assertEquals(12, mes(prox));
    }

    @Test
    public void diaCobroCero_conservaCalendarioAntiguo() {
        // Deuda migrada: ya pagado = 6 cuotas exactas; la primera cuota que falta es la 7 → 7 meses
        Deuda d = ejemplo(0);
        d.setYaPagadoInicial(6 * 1458.34);
        long k1 = CalculoDeuda.fechaCuota(d, 1, 18);
        assertEquals(17, dia(k1));
        assertEquals(7, mes(k1));
        // sin nada pagado: la primera cuota es en un mes
        d.setYaPagadoInicial(0);
        assertEquals(1, mes(CalculoDeuda.fechaCuota(d, 1, 24)));
    }

    @Test
    public void pagoParcial_dejaElRestoPendiente() {
        Deuda d = ejemplo(Deuda.DIA_FIN_DE_MES);
        ArrayList<Pago> pagos = new ArrayList<>();
        pagos.add(new Pago(0, 500, f(2026, 12, 20)));
        EstadoDeuda e = EstadoDeuda.de(d, pagos, f(2026, 12, 21));
        assertEquals(1, e.delMes().size());
        assertEquals(958.34, e.proximaCuota().montoPendiente, 0.01);
        assertTrue(e.pagadoEnElMes() >= 499.99);
    }

    @Test
    public void pagarLaCuotaCompleta_pasaALaSiguiente() {
        Deuda d = ejemplo(Deuda.DIA_FIN_DE_MES);
        ArrayList<Pago> pagos = new ArrayList<>();
        pagos.add(new Pago(0, 1458.34, f(2026, 12, 20)));
        EstadoDeuda e = EstadoDeuda.de(d, pagos, f(2026, 12, 21));
        assertEquals(0, e.delMes().size());
        assertEquals(1, mes(e.proximaCuota().fechaVencimiento));
        assertEquals(1458.34, e.pagadoEnElMes(), 0.001);
        assertEquals(25000.0 - 1458.34, e.saldo(), 0.001);
    }
}
