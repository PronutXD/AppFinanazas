package com.example.frgmentsbottomnav;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import com.example.frgmentsbottomnav.Modelo.Deuda;
import com.example.frgmentsbottomnav.Modelo.Pago;
import com.example.frgmentsbottomnav.util.EstadoDeuda;

import org.junit.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.Calendar;

public class EstadoDeudaTest {

    private static final double DELTA = 0.01;

    private static long fecha(int anio, int mes, int dia) {
        Calendar c = Calendar.getInstance();
        c.clear();
        c.set(anio, mes - 1, dia, 12, 0, 0);
        return c.getTimeInMillis();
    }

    private static Deuda deuda(double monto, double cuota, int plazo, String unidad, long creada) {
        Deuda d = new Deuda("Prueba", monto, "Bancaria", false, 0, plazo, unidad, cuota, "");
        d.setFechaCreacionMillis(creada);
        return d;
    }

    private static Deuda unica(double monto, int plazo, String unidad, long creada) {
        Deuda d = new Deuda("Amigo", monto, "Personal", false, 0, plazo, unidad, monto, "");
        d.setModoPago(Deuda.MODO_UNICO);
        d.setFechaCreacionMillis(creada);
        return d;
    }

    private static List<Pago> pagos(Object... fechaMonto) {
        List<Pago> l = new ArrayList<>();
        for (int i = 0; i < fechaMonto.length; i += 2) {
            l.add(new Pago(1, ((Number) fechaMonto[i + 1]).doubleValue(), (Long) fechaMonto[i]));
        }
        return l;
    }

    // ---------------- el ejemplo: 8,000 con cuotas de 200 ----------------

    // Creada el 15/01/2026; hoy es 16/12/2026. La cuota 1 venció el 15/02 ... la 11 vence el 15/12.
    private static final long CREADA = fecha(2026, 1, 15);
    private static final long HOY = fecha(2026, 12, 16);

    @Test
    public void ocho_mil_en_cuotas_de_200_son_40_cuotas() {
        EstadoDeuda e = EstadoDeuda.de(deuda(8000, 200, 40, "Meses", CREADA), null, HOY);
        assertEquals(40, e.cuotasTotales());
        assertEquals(8000.0, e.saldo(), DELTA);
        assertEquals(40, e.pendientes().size());
    }

    @Test
    public void sin_pagos_las_cuotas_viejas_salen_atrasadas_y_la_del_mes_aparte() {
        EstadoDeuda e = EstadoDeuda.de(deuda(8000, 200, 40, "Meses", CREADA), null, HOY);
        assertEquals(10, e.atrasadas().size());
        assertEquals(2000.0, e.totalAtrasado(), DELTA);
        assertEquals(1, e.delMes().size());
        assertEquals(11, e.delMes().get(0).numero);
        assertEquals(200.0, e.pendienteDelMes(), DELTA);
        // Inicio solo resta lo del mes, no las atrasadas
        assertEquals(200.0, e.gastoDelMes(), DELTA);
    }

    @Test
    public void con_ya_pagado_no_hay_atrasos() {
        Deuda d = deuda(8000, 200, 40, "Meses", CREADA);
        d.setYaPagadoInicial(2000);
        EstadoDeuda e = EstadoDeuda.de(d, null, HOY);
        assertEquals(0, e.atrasadas().size());
        assertEquals(6000.0, e.saldo(), DELTA);
        assertEquals(200.0, e.pendienteDelMes(), DELTA);
        assertEquals(1, e.proximaCuota().numero); // cuota 1 de lo que falta (fecha: la 11 del calendario original)
    }

    @Test
    public void confirmar_el_pago_de_la_cuota_del_mes() {
        Deuda d = deuda(8000, 200, 40, "Meses", CREADA);
        d.setYaPagadoInicial(2000);
        EstadoDeuda e = EstadoDeuda.de(d, pagos(fecha(2026, 12, 16), 200), HOY);

        assertEquals(0.0, e.pendienteDelMes(), DELTA);
        assertEquals(200.0, e.pagadoEnElMes(), DELTA);
        assertEquals(200.0, e.gastoDelMes(), DELTA);   // el gasto del mes se mantiene
        assertEquals(5800.0, e.saldo(), DELTA);
        assertEquals(2, e.proximaCuota().numero);      // la siguiente vence en enero
    }

    @Test
    public void pagar_de_mas_adelanta_la_siguiente_cuota() {
        Deuda d = deuda(8000, 200, 40, "Meses", CREADA);
        d.setYaPagadoInicial(2000);
        EstadoDeuda.Cuota prox = EstadoDeuda.de(d, pagos(fecha(2026, 12, 16), 500), HOY).proximaCuota();

        // 500 pagados sobre 6,000 por repartir: cubre 2 cuotas (400) y 100 de la 3
        assertEquals(3, prox.numero);
        assertEquals(100.0, prox.montoPendiente, DELTA);
        assertTrue(prox.esParcial());
    }

    @Test
    public void pagar_de_menos_deja_pendiente_lo_que_falta() {
        Deuda d = deuda(8000, 200, 40, "Meses", CREADA);
        d.setYaPagadoInicial(2000);
        EstadoDeuda e = EstadoDeuda.de(d, pagos(fecha(2026, 12, 16), 150), HOY);

        assertEquals(1, e.delMes().size());
        assertEquals(50.0, e.pendienteDelMes(), DELTA);
        assertTrue(e.delMes().get(0).esParcial());
        assertEquals(200.0, e.gastoDelMes(), DELTA);   // 150 pagados + 50 pendientes
    }

    @Test
    public void deshacer_un_pago_devuelve_la_cuota_a_pendiente() {
        Deuda d = deuda(8000, 200, 40, "Meses", CREADA);
        d.setYaPagadoInicial(2000);
        List<Pago> lista = pagos(fecha(2026, 12, 16), 200);
        assertEquals(0.0, EstadoDeuda.de(d, lista, HOY).pendienteDelMes(), DELTA);

        lista.clear(); // el usuario deshace el pago
        EstadoDeuda e = EstadoDeuda.de(d, lista, HOY);
        assertEquals(200.0, e.pendienteDelMes(), DELTA);
        assertEquals(6000.0, e.saldo(), DELTA);
    }

    @Test
    public void editar_un_pago_corrige_el_saldo() {
        Deuda d = deuda(8000, 200, 40, "Meses", CREADA);
        d.setYaPagadoInicial(2000);
        List<Pago> lista = pagos(fecha(2026, 12, 16), 20); // se equivocó: era 200
        assertEquals(5980.0, EstadoDeuda.de(d, lista, HOY).saldo(), DELTA);
        lista.get(0).setMonto(200);
        assertEquals(5800.0, EstadoDeuda.de(d, lista, HOY).saldo(), DELTA);
    }

    // ---------------- pago único ----------------

    @Test
    public void pago_unico_no_aparece_hasta_el_mes_de_vencimiento() {
        Deuda d = unica(500, 6, "Meses", fecha(2026, 12, 15)); // vence 15/06/2027
        EstadoDeuda hoy = EstadoDeuda.de(d, null, fecha(2026, 12, 16));

        assertEquals(1, hoy.cuotasTotales());
        assertEquals(0.0, hoy.gastoDelMes(), DELTA);
        assertEquals(500.0, hoy.saldo(), DELTA);
        assertEquals(fecha(2027, 6, 15), hoy.proximaCuota().fechaVencimiento);

        EstadoDeuda junio = EstadoDeuda.de(d, null, fecha(2027, 6, 20));
        assertEquals(500.0, junio.pendienteDelMes(), DELTA);
        assertEquals(500.0, junio.gastoDelMes(), DELTA);
    }

    @Test
    public void pago_unico_sin_pagar_pasa_a_atrasado_al_mes_siguiente() {
        Deuda d = unica(500, 6, "Meses", fecha(2026, 12, 15));
        EstadoDeuda julio = EstadoDeuda.de(d, null, fecha(2027, 7, 3));
        assertEquals(1, julio.atrasadas().size());
        assertEquals(500.0, julio.totalAtrasado(), DELTA);
        assertEquals(0.0, julio.gastoDelMes(), DELTA);
    }

    @Test
    public void pago_unico_parcial_deja_el_resto_pendiente_y_completo_lo_salda() {
        Deuda d = unica(500, 6, "Meses", fecha(2026, 12, 15));
        long junio = fecha(2027, 6, 20);

        EstadoDeuda parcial = EstadoDeuda.de(d, pagos(fecha(2027, 6, 16), 300), junio);
        assertEquals(200.0, parcial.saldo(), DELTA);
        assertEquals(200.0, parcial.pendienteDelMes(), DELTA);
        assertFalse(parcial.saldada());

        EstadoDeuda completo = EstadoDeuda.de(d, pagos(fecha(2027, 6, 16), 300, fecha(2027, 6, 18), 200), junio);
        assertTrue(completo.saldada());
        assertNull(completo.proximaCuota());
        assertEquals(500.0, completo.gastoDelMes(), DELTA);
    }

    @Test
    public void deuda_a_pocos_dias_vence_al_cumplirse_el_plazo() {
        Deuda d = unica(300, 14, "Días", fecha(2026, 12, 15));
        assertEquals(fecha(2026, 12, 29), EstadoDeuda.de(d, null, HOY).proximaCuota().fechaVencimiento);
    }

    // ---------------- saldada y redondeo ----------------

    @Test
    public void seis_pagos_de_633_33_saldan_3800_aunque_falten_2_centavos() {
        Deuda d = deuda(3800, 633.33, 6, "Meses", fecha(2026, 1, 1));
        EstadoDeuda inicio = EstadoDeuda.de(d, null, fecha(2026, 1, 2));
        assertEquals(6, inicio.cuotasTotales()); // no se crea una 7ª cuota de 2 centavos

        List<Pago> l = new ArrayList<>();
        for (int i = 1; i <= 6; i++) l.add(new Pago(1, 633.33, fecha(2026, 1 + i, 2)));
        EstadoDeuda e = EstadoDeuda.de(d, l, fecha(2026, 12, 20));
        assertTrue(e.saldada());
        assertEquals(0.0, e.saldo(), 0.0);
        assertTrue(e.pendientes().isEmpty());
        assertEquals(0.0, e.gastoDelMes(), DELTA);
    }

    @Test
    public void la_ultima_cuota_es_menor_si_no_alcanza_completa() {
        Deuda d = deuda(1000, 400, 3, "Meses", fecha(2026, 1, 1));
        EstadoDeuda e = EstadoDeuda.de(d, null, fecha(2026, 1, 2));
        assertEquals(3, e.cuotasTotales());
        assertEquals(400.0, e.pendientes().get(0).montoCuota, DELTA);
        assertEquals(200.0, e.pendientes().get(2).montoCuota, DELTA);
    }

    // ---------------- borde de mes y datos incompletos ----------------

    @Test
    public void un_pago_del_mes_pasado_no_cuenta_en_el_gasto_de_este_mes() {
        Deuda d = deuda(8000, 200, 40, "Meses", CREADA);
        d.setYaPagadoInicial(2000);
        EstadoDeuda e = EstadoDeuda.de(d, pagos(fecha(2026, 11, 30), 200), HOY);
        assertEquals(0.0, e.pagadoEnElMes(), DELTA);
        assertEquals(5800.0, e.saldo(), DELTA);
    }

    @Test
    public void sin_cuota_definida_no_hay_calendario_pero_el_saldo_funciona() {
        Deuda d = deuda(500, 0, 6, "Meses", CREADA);
        d.setYaPagadoInicial(100);
        EstadoDeuda e = EstadoDeuda.de(d, pagos(fecha(2026, 12, 1), 50), HOY);
        assertEquals(0, e.cuotasTotales());
        assertTrue(e.pendientes().isEmpty());
        assertEquals(350.0, e.saldo(), DELTA);
    }

    @Test
    public void cuota_mayor_que_el_monto_es_una_sola_cuota() {
        Deuda d = deuda(300, 500, 6, "Meses", CREADA);
        EstadoDeuda e = EstadoDeuda.de(d, null, HOY);
        assertEquals(1, e.cuotasTotales());
        assertEquals(300.0, e.pendientes().get(0).montoCuota, DELTA);
    }

    @Test
    public void pagadoSupuesto_para_migrar_deudas_existentes() {
        // 3800 en 6 cuotas de 633.33, creada hace 3 meses: la app suponía 3 pagadas
        Deuda d = deuda(3800, 633.33, 6, "Meses", fecha(2026, 9, 10));
        assertEquals(1899.99, com.example.frgmentsbottomnav.util.CalculoDeuda.pagadoSupuesto(d, fecha(2026, 12, 10)), DELTA);
        // y con ese "ya pagado" no hay atrasos ni saltos de saldo
        d.setYaPagadoInicial(1899.99);
        EstadoDeuda e = EstadoDeuda.de(d, null, fecha(2026, 12, 12));
        assertEquals(0, e.atrasadas().size());
        assertEquals(1900.01, e.saldo(), DELTA);
        assertNotNull(e.proximaCuota());
    }
}
