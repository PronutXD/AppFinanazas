package com.example.frgmentsbottomnav;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import com.example.frgmentsbottomnav.Modelo.Deuda;
import com.example.frgmentsbottomnav.util.CalculoDeuda;

import org.junit.Test;

import java.util.Calendar;

public class CalculoDeudaTest {

    private static final double DELTA = 0.01;

    private static long fecha(int anio, int mes, int dia) {
        Calendar c = Calendar.getInstance();
        c.clear();
        c.set(anio, mes - 1, dia, 12, 0, 0);
        return c.getTimeInMillis();
    }

    private static Deuda deuda(String monto, String cuota, int plazo, String unidad,
                               boolean interes, double tasa, long creada) {
        Deuda d = new Deuda("Prueba", CalculoDeuda.parsearMonto(monto), "Personal", interes, tasa,
                plazo, unidad, CalculoDeuda.parsearMonto(cuota), "");
        d.setFechaCreacionMillis(creada);
        return d;
    }

    // ---------------- lectura de montos ----------------

    @Test
    public void parsearMonto_formatosComunes() {
        assertEquals(450.37, CalculoDeuda.parsearMonto("450.37"), DELTA);
        assertEquals(450.37, CalculoDeuda.parsearMonto("450,37"), DELTA);
        assertEquals(15000.37, CalculoDeuda.parsearMonto("15,000.37"), DELTA);
        assertEquals(4000.0, CalculoDeuda.parsearMonto("4.000,00"), DELTA);
        assertEquals(1000000.0, CalculoDeuda.parsearMonto("1.000.000"), DELTA);
        assertEquals(1000000.0, CalculoDeuda.parsearMonto("1,000,000"), DELTA);
        assertEquals(380.0, CalculoDeuda.parsearMonto("380"), DELTA);
    }

    @Test
    public void parsearMonto_basuraDevuelveCero() {
        assertEquals(0.0, CalculoDeuda.parsearMonto(null), DELTA);
        assertEquals(0.0, CalculoDeuda.parsearMonto(""), DELTA);
        assertEquals(0.0, CalculoDeuda.parsearMonto("   "), DELTA);
        assertEquals(0.0, CalculoDeuda.parsearMonto("."), DELTA);
        assertEquals(0.0, CalculoDeuda.parsearMonto("abc"), DELTA);
        assertEquals(0.0, CalculoDeuda.parsearMonto("-50"), DELTA);
    }

    @Test
    public void normalizarMonto_siempreConPuntoYDosDecimales() {
        assertEquals("450.37", CalculoDeuda.normalizarMonto("450,37"));
        assertEquals("4000.00", CalculoDeuda.normalizarMonto("4.000,00"));
        assertEquals("0.00", CalculoDeuda.normalizarMonto(""));
    }

    // ---------------- plazo y cuotas ----------------

    @Test
    public void totalCuotas_segunUnidad() {
        assertEquals(12, CalculoDeuda.totalCuotas(12, "Meses"));
        assertEquals(24, CalculoDeuda.totalCuotas(2, "Años"));
        assertEquals(1, CalculoDeuda.totalCuotas(7, "Días"));
        assertEquals(2, CalculoDeuda.totalCuotas(45, "Días"));
        assertEquals(0, CalculoDeuda.totalCuotas(0, "Meses"));
    }

    @Test
    public void mesesCompletos_noCuentaMesesIncompletos() {
        assertEquals(0, CalculoDeuda.mesesCompletos(fecha(2026, 1, 15), fecha(2026, 2, 14)));
        assertEquals(1, CalculoDeuda.mesesCompletos(fecha(2026, 1, 15), fecha(2026, 2, 15)));
        assertEquals(1, CalculoDeuda.mesesCompletos(fecha(2026, 12, 20), fecha(2027, 1, 20)));
        assertEquals(14, CalculoDeuda.mesesCompletos(fecha(2026, 1, 15), fecha(2027, 3, 15)));
        // Creada un 31: el mes se cumple el último día del mes siguiente.
        assertEquals(1, CalculoDeuda.mesesCompletos(fecha(2027, 1, 31), fecha(2027, 2, 28)));
        // Fechas inválidas o en el futuro
        assertEquals(0, CalculoDeuda.mesesCompletos(0, fecha(2027, 1, 1)));
        assertEquals(0, CalculoDeuda.mesesCompletos(fecha(2027, 1, 1), fecha(2026, 1, 1)));
    }

    // ---------------- saldo ----------------

    @Test
    public void saldo_sinInteres() {
        assertEquals(3800.0, CalculoDeuda.saldoDespuesDe(3800, 633.33, 0, false, 0), DELTA);
        assertEquals(1900.01, CalculoDeuda.saldoDespuesDe(3800, 633.33, 3, false, 0), DELTA);
        assertEquals(0.0, CalculoDeuda.saldoDespuesDe(3800, 633.33, 6, false, 0), DELTA);
        assertEquals(0.0, CalculoDeuda.saldoDespuesDe(3800, 633.33, 10, false, 0), DELTA);
    }

    @Test
    public void saldo_residuoDeRedondeoSeDaPorSaldado() {
        // 633.33 x 6 = 3799.98: quedan 2 centavos que no deben mantener viva la deuda
        assertEquals(0.0, CalculoDeuda.saldoDespuesDe(3800, 633.33, 6, false, 0), 0.0);
        // pero 1 o más unidades sí cuentan
        assertEquals(1.5, CalculoDeuda.saldoDespuesDe(100, 49.25, 2, false, 0), DELTA);
    }

    @Test
    public void saldo_conInteres() {
        // 12 % anual = 1 % mensual
        assertEquals(910.0, CalculoDeuda.saldoDespuesDe(1000, 100, 1, true, 12), DELTA);
        assertEquals(819.1, CalculoDeuda.saldoDespuesDe(1000, 100, 2, true, 12), DELTA);
        // Con interés queda más saldo que sin interés
        assertTrue(CalculoDeuda.saldoDespuesDe(1000, 100, 5, true, 12)
                > CalculoDeuda.saldoDespuesDe(1000, 100, 5, false, 0));
    }

    @Test
    public void saldo_cuotaQueNoCubreElInteres_noSeVuelveNegativoNiRompe() {
        double saldo = CalculoDeuda.saldoDespuesDe(1000, 5, 3, true, 60);
        assertTrue(saldo > 1000); // la deuda crece; es lo que pasa en la realidad
    }

    @Test
    public void saldo_deudaDelUsuario_decimalesNoSeMultiplican() {
        // Bug original: "450.37" se leía como 45037
        long hace3Meses = fecha(2026, 9, 10);
        Deuda d = deuda("450.37", "100.00", 6, "Meses", false, 0, hace3Meses);
        assertEquals(150.37, CalculoDeuda.saldoRestante(d, fecha(2026, 12, 10)), DELTA);
        assertEquals(450.37, CalculoDeuda.saldoRestante(d, fecha(2026, 9, 10)), DELTA);
    }

    @Test
    public void saldo_plazoEnDias_noRestaUnaCuotaMensualPorDia() {
        // Bug original: 1 cuota mensual descontada cada día
        Deuda d = deuda("1000", "500", 45, "Días", false, 0, fecha(2026, 12, 1));
        assertEquals(1000.0, CalculoDeuda.saldoRestante(d, fecha(2026, 12, 9)), DELTA);
        assertEquals(1000.0, CalculoDeuda.saldoRestante(d, fecha(2026, 12, 15)), DELTA);
        assertEquals(500.0, CalculoDeuda.saldoRestante(d, fecha(2027, 1, 1)), DELTA);
        assertEquals(500.0, CalculoDeuda.saldoRestante(d, fecha(2027, 1, 20)), DELTA);
        assertEquals(0.0, CalculoDeuda.saldoRestante(d, fecha(2027, 2, 1)), DELTA);
    }

    @Test
    public void deudaCortaDe7Dias_seSaldaAlCumplirElPlazo() {
        Deuda d = deuda("300", "300", 7, "Días", false, 0, fecha(2026, 12, 1));
        assertEquals(300.0, CalculoDeuda.saldoRestante(d, fecha(2026, 12, 7)), DELTA);
        assertEquals(0.0, CalculoDeuda.saldoRestante(d, fecha(2026, 12, 9)), DELTA);
    }

    // ---------------- cuota vigente (lo que resta en Inicio) ----------------

    @Test
    public void cuotaVigente_deudaActivaResta_laCuota() {
        Deuda d = deuda("3800", "633.33", 6, "Meses", false, 0, fecha(2026, 12, 1));
        assertEquals(633.33, CalculoDeuda.cuotaVigente(d, fecha(2026, 12, 15)), DELTA);
        assertFalse(CalculoDeuda.estaSaldada(d, fecha(2026, 12, 15)));
    }

    @Test
    public void cuotaVigente_deudaSaldadaYaNoResta() {
        // Bug original: una deuda terminada seguía restando en Inicio
        Deuda d = deuda("3800", "633.33", 6, "Meses", false, 0, fecha(2026, 1, 1));
        assertEquals(0.0, CalculoDeuda.cuotaVigente(d, fecha(2026, 12, 15)), DELTA);
        assertTrue(CalculoDeuda.estaSaldada(d, fecha(2026, 12, 15)));
    }

    @Test
    public void cuotaVigente_ultimaCuotaNoPasaDelSaldo() {
        // 1000 con cuotas de 400: tras 2 pagos quedan 200
        Deuda d = deuda("1000", "400", 3, "Meses", false, 0, fecha(2026, 10, 1));
        assertEquals(200.0, CalculoDeuda.saldoRestante(d, fecha(2026, 12, 15)), DELTA);
        assertEquals(200.0, CalculoDeuda.cuotaVigente(d, fecha(2026, 12, 15)), DELTA);
    }

    @Test
    public void tarjetaConInteres_terminaEnCeroSiLaCuotaAlcanza() {
        Deuda d = deuda("4000", "380", 12, "Meses", true, 18.5, fecha(2025, 1, 1));
        assertEquals(0.0, CalculoDeuda.saldoRestante(d, fecha(2026, 12, 15)), DELTA);
        assertEquals(0.0, CalculoDeuda.cuotaVigente(d, fecha(2026, 12, 15)), DELTA);
    }

    @Test
    public void planVencidoConSaldo_siguePendiente() {
        // Cuota demasiado baja: al terminar el plazo todavía se debe dinero
        Deuda d = deuda("1000", "50", 4, "Meses", false, 0, fecha(2025, 1, 1));
        assertEquals(800.0, CalculoDeuda.saldoRestante(d, fecha(2026, 12, 15)), DELTA);
        assertEquals(50.0, CalculoDeuda.cuotaVigente(d, fecha(2026, 12, 15)), DELTA);
    }

    @Test
    public void datosIncompletos_noRompen() {
        Deuda sinCuota = deuda("500", "", 6, "Meses", false, 0, fecha(2026, 1, 1));
        assertEquals(500.0, CalculoDeuda.saldoRestante(sinCuota, fecha(2026, 12, 1)), DELTA);
        assertEquals(0.0, CalculoDeuda.cuotaVigente(sinCuota, fecha(2026, 12, 1)), DELTA);

        Deuda sinFecha = deuda("500", "100", 6, "Meses", false, 0, 0);
        assertEquals(500.0, CalculoDeuda.saldoRestante(sinFecha, fecha(2026, 12, 1)), DELTA);
    }

    // ---------------- pago único ----------------

    private static Deuda unico(String monto, int plazo, String unidad, long creada) {
        Deuda d = deuda(monto, monto, plazo, unidad, false, 0, creada);
        d.setModoPago(Deuda.MODO_UNICO);
        return d;
    }

    @Test
    public void pagoUnico_6Meses_descuentaEnLaMismaFechaDentroDe6Meses() {
        Deuda d = unico("500", 6, "Meses", fecha(2026, 12, 15));
        assertEquals(fecha(2027, 6, 15), CalculoDeuda.fechaVencimiento(d));
        // Antes del vencimiento no resta nada, pero el saldo sigue completo
        assertEquals(0.0, CalculoDeuda.cuotaVigente(d, fecha(2026, 12, 15)), DELTA);
        assertEquals(0.0, CalculoDeuda.cuotaVigente(d, fecha(2027, 6, 14)), DELTA);
        assertEquals(500.0, CalculoDeuda.saldoRestante(d, fecha(2027, 6, 14)), DELTA);
        // El día del vencimiento resta el monto completo
        assertEquals(500.0, CalculoDeuda.cuotaVigente(d, fecha(2027, 6, 15)), DELTA);
        assertEquals(500.0, CalculoDeuda.saldoRestante(d, fecha(2027, 6, 15)), DELTA);
    }

    @Test
    public void pagoUnico_14Dias_descuentaALos14Dias() {
        Deuda d = unico("300", 14, "Días", fecha(2026, 12, 15));
        assertEquals(fecha(2026, 12, 29), CalculoDeuda.fechaVencimiento(d));
        assertEquals(0.0, CalculoDeuda.cuotaVigente(d, fecha(2026, 12, 28)), DELTA);
        assertEquals(300.0, CalculoDeuda.cuotaVigente(d, fecha(2026, 12, 29)), DELTA);
    }

    @Test
    public void pagoUnico_despuesDelMesDeVencimientoSeDaPorPagado() {
        Deuda d = unico("300", 14, "Días", fecha(2026, 12, 15));
        assertEquals(300.0, CalculoDeuda.cuotaVigente(d, fecha(2026, 12, 31)), DELTA);
        assertEquals(0.0, CalculoDeuda.saldoRestante(d, fecha(2027, 1, 2)), DELTA);
        assertEquals(0.0, CalculoDeuda.cuotaVigente(d, fecha(2027, 1, 2)), DELTA);
    }

    @Test
    public void pagoUnico_1Anio_y_findeMes() {
        assertEquals(fecha(2027, 12, 15),
                CalculoDeuda.fechaVencimiento(unico("100", 1, "Años", fecha(2026, 12, 15))));
        // 31 de enero + 1 mes = 28 de febrero
        assertEquals(fecha(2027, 2, 28),
                CalculoDeuda.fechaVencimiento(unico("100", 1, "Meses", fecha(2027, 1, 31))));
    }

    @Test
    public void pagoUnico_noUsaLaCuotaNiElInteres() {
        Deuda d = unico("500", 6, "Meses", fecha(2026, 12, 15));
        d.setCuotaMensual(0);           // da igual
        d.setTieneInteres(true);
        d.setTasaInteresAnual(50);
        assertEquals(500.0, CalculoDeuda.saldoRestante(d, fecha(2027, 3, 1)), DELTA);
    }

    @Test
    public void deudasViejasSinModoPago_siguenSiendoEnCuotas() {
        Deuda d = deuda("3800", "633.33", 6, "Meses", false, 0, fecha(2026, 1, 1));
        assertFalse(d.esPagoUnico());
        assertEquals(Deuda.MODO_CUOTAS, d.getModoPago());
    }
}
