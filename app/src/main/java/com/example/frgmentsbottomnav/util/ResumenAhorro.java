package com.example.frgmentsbottomnav.util;

import com.example.frgmentsbottomnav.Modelo.MovimientoAhorro;

import java.util.Calendar;
import java.util.List;

/** Totales de ahorro entre todas las metas (el dinero es una sola bolsa). */
public final class ResumenAhorro {

    private ResumenAhorro() {}

    /** Neto (aportes menos retiros) de todas las metas hasta el momento. */
    public static double totalAhorrado(List<MovimientoAhorro> movimientos) {
        double t = 0;
        for (MovimientoAhorro m : movimientos) t += m.conSigno();
        return Math.max(0.0, t);
    }

    /** Neto de movimientos con fecha en [desde, hasta). Puede ser negativo si hubo más retiros. */
    public static double neto(List<MovimientoAhorro> movimientos, long desde, long hasta) {
        double t = 0;
        for (MovimientoAhorro m : movimientos) {
            if (m.getFechaMillis() >= desde && m.getFechaMillis() < hasta) t += m.conSigno();
        }
        return t;
    }

    /** Inicio (00:00) del mes de esa fecha. */
    public static long inicioDeMes(long millis) {
        Calendar c = Calendar.getInstance();
        c.setTimeInMillis(millis);
        c.set(Calendar.DAY_OF_MONTH, 1);
        poner0(c);
        return c.getTimeInMillis();
    }

    /** Inicio (lunes 00:00) de la semana de esa fecha. */
    public static long inicioDeSemana(long millis) {
        Calendar c = Calendar.getInstance();
        c.setTimeInMillis(millis);
        int dia = c.get(Calendar.DAY_OF_WEEK); // domingo = 1
        int atras = (dia + 5) % 7;             // lunes = 0 ... domingo = 6
        c.add(Calendar.DAY_OF_MONTH, -atras);
        poner0(c);
        return c.getTimeInMillis();
    }

    private static void poner0(Calendar c) {
        c.set(Calendar.HOUR_OF_DAY, 0);
        c.set(Calendar.MINUTE, 0);
        c.set(Calendar.SECOND, 0);
        c.set(Calendar.MILLISECOND, 0);
    }

    /**
     * Neto por período para una gráfica, del más antiguo al actual.
     * @param porSemana true = semanas (lunes a domingo), false = meses
     * @param cantidad cuántos períodos (el último es el actual)
     * @param inicios (salida opcional) se llena con el inicio de cada período
     */
    public static double[] netoPorPeriodo(List<MovimientoAhorro> movimientos, long ahora,
                                          boolean porSemana, int cantidad, long[] inicios) {
        double[] r = new double[cantidad];
        long inicioActual = porSemana ? inicioDeSemana(ahora) : inicioDeMes(ahora);
        for (int i = 0; i < cantidad; i++) {
            int atras = cantidad - 1 - i;
            Calendar c = Calendar.getInstance();
            c.setTimeInMillis(inicioActual);
            if (porSemana) c.add(Calendar.DAY_OF_MONTH, -7 * atras);
            else c.add(Calendar.MONTH, -atras);
            long desde = c.getTimeInMillis();
            Calendar f = (Calendar) c.clone();
            if (porSemana) f.add(Calendar.DAY_OF_MONTH, 7);
            else f.add(Calendar.MONTH, 1);
            r[i] = neto(movimientos, desde, f.getTimeInMillis());
            if (inicios != null && i < inicios.length) inicios[i] = desde;
        }
        return r;
    }
}
