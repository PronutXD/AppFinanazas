package com.example.frgmentsbottomnav;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;
import static org.junit.Assert.fail;

import com.example.frgmentsbottomnav.Modelo.Compromiso;
import com.example.frgmentsbottomnav.Modelo.Deuda;
import com.example.frgmentsbottomnav.Modelo.Meta;
import com.example.frgmentsbottomnav.Modelo.MovimientoAhorro;
import com.example.frgmentsbottomnav.Modelo.Pago;
import com.example.frgmentsbottomnav.Modelo.PerfilConfig;
import com.example.frgmentsbottomnav.util.Respaldo;

import org.junit.Test;

import java.util.ArrayList;
import java.util.List;

public class RespaldoTest {

    private static Respaldo ejemplo() {
        Deuda d = new Deuda("Banco", 35000, "Bancaria", true, 5, 2, "Años", 1458.34, "casa");
        d.setId(3);
        d.setYaPagadoInicial(10000);
        d.setDiaCobro(Deuda.DIA_FIN_DE_MES);
        d.setFechaCreacionMillis(1766000000000L);
        Pago p = new Pago(3, 1458.34, 1767000000000L);
        p.setId(7);
        Compromiso c = new Compromiso("Netflix", 450, "Suscripción");
        c.setId(2);
        Meta m = new Meta("Moto", 8000, 0, 1760000000000L);
        m.setId(5);
        MovimientoAhorro a = new MovimientoAhorro(5, 3000, MovimientoAhorro.APORTE, 1766500000000L, "primer aporte");
        a.setId(9);
        MovimientoAhorro r = new MovimientoAhorro(5, 300, MovimientoAhorro.RETIRO, 1766600000000L, "freno");
        r.setId(10);
        return new Respaldo(1767100000000L, new PerfilConfig(15000, "Mensual"),
                list(c), list(d), list(p), list(m), list(a, r));
    }

    @SafeVarargs
    private static <T> List<T> list(T... x) {
        List<T> l = new ArrayList<>();
        for (T t : x) l.add(t);
        return l;
    }

    private static void rechaza(String json, String fragmentoDelMensaje) {
        try {
            Respaldo.deJson(json);
            fail("Debía rechazarse");
        } catch (Respaldo.ArchivoInvalido e) {
            assertTrue(e.getMessage(), e.getMessage().contains(fragmentoDelMensaje));
        }
    }

    @Test
    public void idaYVuelta_conservaTodo() throws Exception {
        Respaldo r = Respaldo.deJson(ejemplo().aJson());
        assertEquals(15000, r.perfil.getMontoIngreso(), 0.001);
        assertEquals("Mensual", r.perfil.getFrecuenciaPago());
        assertEquals(1, r.deudas.size());
        Deuda d = r.deudas.get(0);
        assertEquals(3, d.getId());
        assertEquals("Banco", d.getNombre());
        assertEquals(35000, d.getMontoTotal(), 0.001);
        assertEquals(1458.34, d.getCuotaMensual(), 0.0001);
        assertEquals(10000, d.getYaPagadoInicial(), 0.001);
        assertEquals(Deuda.DIA_FIN_DE_MES, d.getDiaCobro());
        assertEquals(1766000000000L, d.getFechaCreacionMillis());
        assertEquals(7, r.pagos.get(0).getId());
        assertEquals(3, r.pagos.get(0).getDeudaId());
        assertEquals("Suscripción", r.compromisos.get(0).getTipo());
        assertEquals(5, r.metas.get(0).getId());
        assertEquals(2, r.movimientos.size());
        assertEquals("freno", r.movimientos.get(1).getNota());
        assertTrue(r.movimientos.get(1).esRetiro());
    }

    @Test
    public void sinIngreso_esValido() throws Exception {
        Respaldo r = ejemplo();
        r.perfil = null;
        Respaldo leido = Respaldo.deJson(r.aJson());
        assertNull(leido.perfil);
        assertNotNull(leido.resumen());
    }

    @Test
    public void respaldoVacio_esValido() throws Exception {
        Respaldo r = new Respaldo(1, null, new ArrayList<Compromiso>(), new ArrayList<Deuda>(),
                new ArrayList<Pago>(), new ArrayList<Meta>(), new ArrayList<MovimientoAhorro>());
        assertEquals(0, Respaldo.deJson(r.aJson()).deudas.size());
    }

    @Test
    public void archivosQueNoSonRespaldo() {
        rechaza("", "vacío");
        rechaza("   ", "vacío");
        rechaza("hola mundo", "no es un respaldo");
        rechaza("[1,2,3]", "no es un respaldo");
        rechaza("{\"nombre\":\"otra cosa\"}", "no es un respaldo");
    }

    @Test
    public void formatoDeUnaVersionMasNueva() {
        Respaldo r = ejemplo();
        r.formato = Respaldo.FORMATO_ACTUAL + 1;
        rechaza(r.aJson(), "más nueva");
    }

    @Test
    public void listasQueFaltan() {
        Respaldo r = ejemplo();
        r.pagos = null;
        rechaza(r.aJson(), "incompleto");
    }

    @Test
    public void pagoSinDeuda() {
        Respaldo r = ejemplo();
        r.pagos.get(0).setDeudaId(99);
        rechaza(r.aJson(), "pago");
    }

    @Test
    public void movimientoSinMeta() {
        Respaldo r = ejemplo();
        r.movimientos.get(0).setMetaId(99);
        rechaza(r.aJson(), "movimiento");
    }

    @Test
    public void idsRepetidos() {
        Respaldo r = ejemplo();
        r.deudas.add(r.deudas.get(0));
        rechaza(r.aJson(), "deuda");
    }

    @Test
    public void camposObligatoriosVacios() {
        Respaldo r = ejemplo();
        r.deudas.get(0).setNombre(null);
        rechaza(r.aJson(), "deuda");
    }

    @Test
    public void resumen_cuentaLasCosas() {
        String s = ejemplo().resumen();
        assertTrue(s, s.contains("1 deuda(s)"));
        assertTrue(s, s.contains("2 movimiento(s) de ahorro"));
        assertTrue(s, s.contains("ingreso"));
    }
}
