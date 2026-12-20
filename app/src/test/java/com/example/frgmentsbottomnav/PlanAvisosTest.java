package com.example.frgmentsbottomnav;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import com.example.frgmentsbottomnav.Modelo.Deuda;
import com.example.frgmentsbottomnav.Modelo.Meta;
import com.example.frgmentsbottomnav.Modelo.MovimientoAhorro;
import com.example.frgmentsbottomnav.Modelo.Pago;
import com.example.frgmentsbottomnav.util.PlanAvisos;
import com.example.frgmentsbottomnav.util.PlanAvisos.Aviso;
import com.example.frgmentsbottomnav.util.PrefsAvisos;

import org.junit.Test;

import java.util.ArrayList;
import java.util.Calendar;
import java.util.List;

public class PlanAvisosTest {

    private static long f(int y, int m, int d) {
        Calendar c = Calendar.getInstance();
        c.clear();
        c.set(y, m - 1, d, 12, 0, 0);
        return c.getTimeInMillis();
    }

    private static PrefsAvisos prefs() {
        PrefsAvisos p = new PrefsAvisos();
        p.activadas = true;
        return p;
    }

    /** 2 cuotas de 1,000 el día 25 (creada en diciembre). */
    private static Deuda banco(long id) {
        Deuda d = new Deuda("Banco", 2000, "Bancaria", false, 0, 2, "Meses", 1000, "");
        d.setId(id);
        d.setFechaCreacionMillis(f(2026, 12, 1));
        d.setDiaCobro(25);
        return d;
    }

    private static List<Deuda> una(Deuda d) {
        List<Deuda> l = new ArrayList<>();
        l.add(d);
        return l;
    }

    private static List<Aviso> hoy(PrefsAvisos p, List<Deuda> deudas, List<Pago> pagos, long ahora) {
        return PlanAvisos.delDia(p, deudas, pagos, new ArrayList<Meta>(), new ArrayList<MovimientoAhorro>(), ahora);
    }

    @Test
    public void apagadas_noHayAvisos() {
        PrefsAvisos p = prefs();
        p.activadas = false;
        assertTrue(hoy(p, una(banco(1)), new ArrayList<Pago>(), f(2026, 12, 25)).isEmpty());
    }

    @Test
    public void elMismoDiaDelPago() {
        List<Aviso> r = hoy(prefs(), una(banco(1)), new ArrayList<Pago>(), f(2026, 12, 25));
        assertEquals(1, r.size());
        assertTrue(r.get(0).titulo.startsWith("Hoy se paga: Banco"));
    }

    @Test
    public void conAnticipacion() {
        PrefsAvisos p = prefs();
        p.cuotaDiasAntes = 3;
        assertEquals(1, hoy(p, una(banco(1)), new ArrayList<Pago>(), f(2026, 12, 22)).size());
        assertEquals(0, hoy(p, una(banco(1)), new ArrayList<Pago>(), f(2026, 12, 21)).size());
        p.cuotaAnticipada = false;
        assertEquals(0, hoy(p, una(banco(1)), new ArrayList<Pago>(), f(2026, 12, 22)).size());
    }

    @Test
    public void mismoDiaSePuedeApagar() {
        PrefsAvisos p = prefs();
        p.cuotaMismoDia = false;
        assertEquals(0, hoy(p, una(banco(1)), new ArrayList<Pago>(), f(2026, 12, 25)).size());
    }

    @Test
    public void ultimoPago_avisoEspecial() {
        Deuda d = banco(1);
        List<Pago> pagos = new ArrayList<>();
        pagos.add(new Pago(1, 1000, f(2026, 12, 25)));
        // queda una sola cuota: la del 25 de enero
        List<Aviso> r = hoy(prefs(), una(d), pagos, f(2027, 1, 25));
        assertEquals(1, r.size());
        assertTrue(r.get(0).titulo.startsWith("Último pago"));
        assertTrue(r.get(0).texto.contains("saldas la deuda"));

        PrefsAvisos p = prefs();
        p.ultimoPago = false;
        r = hoy(p, una(d), pagos, f(2027, 1, 25));
        assertTrue(r.get(0).titulo.startsWith("Hoy se paga"));
    }

    @Test
    public void ultimoPago_anticipado() {
        Deuda d = banco(1);
        List<Pago> pagos = new ArrayList<>();
        pagos.add(new Pago(1, 1000, f(2026, 12, 25)));
        List<Aviso> r = hoy(prefs(), una(d), pagos, f(2027, 1, 22));
        assertEquals(1, r.size());
        assertTrue(r.get(0).titulo.contains("último pago"));
    }

    @Test
    public void deudaSaldada_noAvisa() {
        Deuda d = banco(1);
        List<Pago> pagos = new ArrayList<>();
        pagos.add(new Pago(1, 2000, f(2026, 12, 20)));
        assertTrue(hoy(prefs(), una(d), pagos, f(2026, 12, 25)).isEmpty());
    }

    @Test
    public void atrasada_avisaAlPrimerDiaTercerDiaYCadaSemana() {
        Deuda d = banco(1);
        List<Pago> sin = new ArrayList<>();
        assertEquals(1, hoy(prefs(), una(d), sin, f(2026, 12, 26)).size());
        assertEquals(0, hoy(prefs(), una(d), sin, f(2026, 12, 27)).size());
        assertEquals(1, hoy(prefs(), una(d), sin, f(2026, 12, 28)).size());
        assertEquals(1, hoy(prefs(), una(d), sin, f(2027, 1, 1)).size());
        PrefsAvisos p = prefs();
        p.atrasadas = false;
        assertEquals(0, hoy(p, una(d), sin, f(2026, 12, 26)).size());
    }

    @Test
    public void pagoUnico_usaSuPropiaAnticipacion() {
        Deuda d = new Deuda("Pepe", 200, "Personal", false, 0, 10, "Días", 200, "");
        d.setId(2);
        d.setModoPago(Deuda.MODO_UNICO);
        d.setFechaCreacionMillis(f(2026, 12, 10)); // vence el 20
        PrefsAvisos p = prefs();
        p.unicoDiasAntes = 7;
        p.cuotaDiasAntes = 3;
        assertEquals(1, hoy(p, una(d), new ArrayList<Pago>(), f(2026, 12, 13)).size());
        assertEquals(0, hoy(p, una(d), new ArrayList<Pago>(), f(2026, 12, 17)).size());
        List<Aviso> mismo = hoy(p, una(d), new ArrayList<Pago>(), f(2026, 12, 20));
        assertEquals(1, mismo.size());
        assertTrue(mismo.get(0).texto.contains("pago único"));
    }

    @Test
    public void metaPorVencer_aSieteYUnDia() {
        Meta m = new Meta("Lentes", 1000, f(2026, 12, 31), f(2026, 1, 1));
        m.setId(1);
        List<Meta> metas = new ArrayList<>();
        metas.add(m);
        List<MovimientoAhorro> movs = new ArrayList<>();
        movs.add(new MovimientoAhorro(1, 400, MovimientoAhorro.APORTE, f(2026, 12, 1), ""));
        PrefsAvisos p = prefs();
        assertEquals(1, PlanAvisos.delDia(p, null, null, metas, movs, f(2026, 12, 24)).size());
        assertEquals(1, PlanAvisos.delDia(p, null, null, metas, movs, f(2026, 12, 30)).size());
        assertEquals(0, PlanAvisos.delDia(p, null, null, metas, movs, f(2026, 12, 27)).size());
        // meta completada: nada
        movs.add(new MovimientoAhorro(1, 600, MovimientoAhorro.APORTE, f(2026, 12, 2), ""));
        assertEquals(0, PlanAvisos.delDia(p, null, null, metas, movs, f(2026, 12, 24)).size());
    }

    @Test
    public void recordatorioDeAhorro_unDiaDeLaSemana() {
        Meta m = new Meta("Moto", 5000, 0, f(2026, 1, 1));
        m.setId(1);
        List<Meta> metas = new ArrayList<>();
        metas.add(m);
        PrefsAvisos p = prefs();
        p.diaRecordatorioAhorro = Calendar.SUNDAY; // 20 dic 2026 es domingo
        List<MovimientoAhorro> movs = new ArrayList<>();
        assertEquals(1, PlanAvisos.delDia(p, null, null, metas, movs, f(2026, 12, 20)).size());
        assertEquals(0, PlanAvisos.delDia(p, null, null, metas, movs, f(2026, 12, 21)).size());
        p.diaRecordatorioAhorro = 0;
        assertEquals(0, PlanAvisos.delDia(p, null, null, metas, movs, f(2026, 12, 20)).size());
    }

    @Test
    public void avisosInstantaneos_respetanSusInterruptores() {
        PrefsAvisos p = prefs();
        assertNotNull(PlanAvisos.deudaSaldada(p, "Banco"));
        assertNotNull(PlanAvisos.metaCompletada(p, "Moto", 5000));
        p.deudaSaldada = false;
        p.metaCompletada = false;
        assertNull(PlanAvisos.deudaSaldada(p, "Banco"));
        assertNull(PlanAvisos.metaCompletada(p, "Moto", 5000));
        p.activadas = false;
        p.deudaSaldada = true;
        assertNull(PlanAvisos.deudaSaldada(p, "Banco"));
    }

    @Test
    public void proximaHora_hoyOMañana() {
        long antes = PlanAvisos.proximaHora(9, 0, f(2026, 12, 20) - 5 * 3600 * 1000L); // 07:00
        Calendar c = Calendar.getInstance();
        c.setTimeInMillis(antes);
        assertEquals(20, c.get(Calendar.DAY_OF_MONTH));
        assertEquals(9, c.get(Calendar.HOUR_OF_DAY));

        long despues = PlanAvisos.proximaHora(9, 0, f(2026, 12, 20)); // 12:00 ya pasó
        c.setTimeInMillis(despues);
        assertEquals(21, c.get(Calendar.DAY_OF_MONTH));
        assertEquals(9, c.get(Calendar.HOUR_OF_DAY));
    }
}
