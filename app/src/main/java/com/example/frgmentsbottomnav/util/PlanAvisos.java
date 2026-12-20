package com.example.frgmentsbottomnav.util;

import com.example.frgmentsbottomnav.Modelo.Deuda;
import com.example.frgmentsbottomnav.Modelo.Meta;
import com.example.frgmentsbottomnav.Modelo.MovimientoAhorro;
import com.example.frgmentsbottomnav.Modelo.Pago;

import java.util.ArrayList;
import java.util.Calendar;
import java.util.List;
import java.util.Locale;

/** Decide qué avisos corresponden hoy. Lógica pura (se prueba sin Android). */
public final class PlanAvisos {

    public static final String CANAL_PAGOS = "pagos";
    public static final String CANAL_AHORROS = "ahorros";

    public static final class Aviso {
        /** Identifica el aviso (de aquí sale el id de la notificación). */
        public final String clave;
        public final String canal;
        public final String titulo;
        public final String texto;

        public Aviso(String clave, String canal, String titulo, String texto) {
            this.clave = clave;
            this.canal = canal;
            this.titulo = titulo;
            this.texto = texto;
        }
    }

    private PlanAvisos() {}

    /** Avisos de hoy según el calendario de pagos, las metas y las preferencias. */
    public static List<Aviso> delDia(PrefsAvisos p, List<Deuda> deudas, List<Pago> pagos,
                                     List<Meta> metas, List<MovimientoAhorro> movimientos, long ahora) {
        List<Aviso> r = new ArrayList<>();
        if (p == null || !p.activadas) return r;
        if (deudas != null) avisosDeDeudas(p, deudas, pagos, ahora, r);
        if (metas != null) avisosDeAhorro(p, metas, movimientos, ahora, r);
        return r;
    }

    private static void avisosDeDeudas(PrefsAvisos p, List<Deuda> deudas, List<Pago> pagos,
                                       long ahora, List<Aviso> r) {
        for (Deuda d : deudas) {
            List<Pago> suyos = new ArrayList<>();
            if (pagos != null) {
                for (Pago x : pagos) if (x.getDeudaId() == d.getId()) suyos.add(x);
            }
            EstadoDeuda e = EstadoDeuda.de(d, suyos, ahora);
            if (e.saldada()) continue;
            EstadoDeuda.Cuota proxima = e.proximaCuota();
            if (proxima == null) continue;

            boolean unico = Deuda.MODO_UNICO.equals(d.getModoPago());
            boolean esUltimo = !unico && e.pendientes().size() == 1;
            int dias = diasEntre(ahora, proxima.fechaVencimiento);
            String clave = "deuda-" + d.getId();
            String nombre = d.getNombre();

            if (dias < 0) {
                if (!p.atrasadas) continue;
                int atraso = -dias;
                if (!(atraso == 1 || atraso == 3 || atraso % 7 == 0)) continue;
                int vencidas = 0;
                double total = 0;
                for (EstadoDeuda.Cuota c : e.pendientes()) {
                    if (diasEntre(ahora, c.fechaVencimiento) < 0) {
                        vencidas++;
                        total += c.montoPendiente;
                    }
                }
                String texto = vencidas > 1
                        ? vencidas + " pagos vencidos por " + dinero(total) + ". No lo dejes crecer."
                        : "Venció hace " + atraso + (atraso == 1 ? " día" : " días") + ": " + dinero(total) + " pendientes.";
                r.add(new Aviso(clave, CANAL_PAGOS, "Pago atrasado: " + nombre, texto));
                continue;
            }

            boolean mismoDia = unico ? p.unicoMismoDia : p.cuotaMismoDia;
            boolean anticipa = unico ? p.unicoAnticipado : p.cuotaAnticipada;
            int diasAntes = unico ? p.unicoDiasAntes : p.cuotaDiasAntes;

            if (dias == 0 && mismoDia) {
                if (esUltimo && p.ultimoPago) {
                    r.add(new Aviso(clave, CANAL_PAGOS, "Último pago de " + nombre,
                            "Hoy vence y con " + dinero(proxima.montoPendiente) + " saldas la deuda."));
                } else {
                    r.add(new Aviso(clave, CANAL_PAGOS, "Hoy se paga: " + nombre,
                            dinero(proxima.montoPendiente) + (unico ? " (pago único)" : " (cuota " + proxima.numero + ")")));
                }
            } else if (dias > 0 && anticipa && dias == diasAntes) {
                String cuando = "en " + dias + (dias == 1 ? " día" : " días");
                if (esUltimo && p.ultimoPago) {
                    r.add(new Aviso(clave, CANAL_PAGOS, "Tu último pago de " + nombre + " vence " + cuando,
                            "No lo olvides: " + dinero(proxima.montoPendiente) + " y la deuda queda saldada."));
                } else {
                    r.add(new Aviso(clave, CANAL_PAGOS, nombre + " vence " + cuando,
                            dinero(proxima.montoPendiente) + (unico ? " (pago único)" : " (cuota " + proxima.numero + ")")));
                }
            }
        }
    }

    private static void avisosDeAhorro(PrefsAvisos p, List<Meta> metas, List<MovimientoAhorro> movs,
                                       long ahora, List<Aviso> r) {
        List<MovimientoAhorro> lista = movs == null ? new ArrayList<MovimientoAhorro>() : movs;
        boolean hayMetaActiva = false;
        for (Meta m : metas) {
            EstadoMeta e = EstadoMeta.de(m, lista, ahora);
            if (e.completada()) continue;
            hayMetaActiva = true;
            if (p.metaPorVencer && e.tieneFechaObjetivo() && !e.vencida()) {
                int dias = diasEntre(ahora, m.getFechaObjetivoMillis());
                if (dias == 7 || dias == 1) {
                    r.add(new Aviso("meta-" + m.getId(), CANAL_AHORROS,
                            "Tu meta \"" + m.getNombre() + "\" se acerca",
                            "Faltan " + dias + (dias == 1 ? " día" : " días") + " y llevas "
                                    + e.porcentaje() + "% (" + dinero(e.ahorrado()) + " de " + dinero(e.objetivo()) + ")."));
                }
            }
        }
        if (hayMetaActiva && p.diaRecordatorioAhorro > 0 && diaDeSemana(ahora) == p.diaRecordatorioAhorro) {
            r.add(new Aviso("ahorro-recordatorio", CANAL_AHORROS, "Hoy toca ahorrar",
                    "Un aporte, aunque sea pequeño, acerca tus metas."));
        }
    }

    // ---- avisos que salen al instante, cuando ocurre algo ----

    public static Aviso deudaSaldada(PrefsAvisos p, String nombre) {
        if (p == null || !p.activadas || !p.deudaSaldada) return null;
        return new Aviso("saldada-" + nombre, CANAL_PAGOS, "¡Deuda saldada!",
                "Terminaste de pagar " + nombre + ". Buen trabajo.");
    }

    public static Aviso metaCompletada(PrefsAvisos p, String nombre, double objetivo) {
        if (p == null || !p.activadas || !p.metaCompletada) return null;
        return new Aviso("completa-" + nombre, CANAL_AHORROS, "¡Meta cumplida!",
                "Llegaste a " + dinero(objetivo) + " para \"" + nombre + "\".");
    }

    // ---- fechas ----

    /** Próxima vez que el reloj marca hora:minuto, estrictamente después de {@code ahora}. */
    public static long proximaHora(int hora, int minuto, long ahora) {
        Calendar c = Calendar.getInstance();
        c.setTimeInMillis(ahora);
        c.set(Calendar.HOUR_OF_DAY, hora);
        c.set(Calendar.MINUTE, minuto);
        c.set(Calendar.SECOND, 0);
        c.set(Calendar.MILLISECOND, 0);
        if (c.getTimeInMillis() <= ahora) c.add(Calendar.DAY_OF_MONTH, 1);
        return c.getTimeInMillis();
    }

    /** Días de calendario desde el día de {@code desde} hasta el día de {@code hasta} (negativo si ya pasó). */
    public static int diasEntre(long desde, long hasta) {
        return (int) Math.round((inicioDelDia(hasta) - inicioDelDia(desde)) / 86400000.0);
    }

    static long inicioDelDia(long millis) {
        Calendar c = Calendar.getInstance();
        c.setTimeInMillis(millis);
        c.set(Calendar.HOUR_OF_DAY, 0);
        c.set(Calendar.MINUTE, 0);
        c.set(Calendar.SECOND, 0);
        c.set(Calendar.MILLISECOND, 0);
        return c.getTimeInMillis();
    }

    static int diaDeSemana(long millis) {
        Calendar c = Calendar.getInstance();
        c.setTimeInMillis(millis);
        return c.get(Calendar.DAY_OF_WEEK);
    }

    private static String dinero(double v) {
        return String.format(Locale.US, "$%,.2f", v);
    }
}
