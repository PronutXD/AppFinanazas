package com.example.frgmentsbottomnav.util;

import com.example.frgmentsbottomnav.Modelo.Meta;
import com.example.frgmentsbottomnav.Modelo.MovimientoAhorro;

import java.util.Calendar;
import java.util.List;

/** Estado derivado de una meta de ahorro: nada de esto se guarda, siempre se calcula. */
public final class EstadoMeta {

    private static final double EPS = 0.005;

    private final Meta meta;
    private final double ahorrado;
    private final long ahora;

    private EstadoMeta(Meta meta, double ahorrado, long ahora) {
        this.meta = meta;
        this.ahorrado = ahorrado;
        this.ahora = ahora;
    }

    /** @param movimientos movimientos de ESTA meta (los de otras se ignoran). */
    public static EstadoMeta de(Meta meta, List<MovimientoAhorro> movimientos, long ahora) {
        return new EstadoMeta(meta, saldo(movimientos, meta.getId(), null), ahora);
    }

    /** Aportes menos retiros de una meta; {@code excluir} permite simular borrar/editar un movimiento. */
    public static double saldo(List<MovimientoAhorro> movimientos, long metaId, MovimientoAhorro excluir) {
        double total = 0;
        for (MovimientoAhorro m : movimientos) {
            if (m.getMetaId() != metaId || m == excluir) continue;
            total += m.conSigno();
        }
        return Math.max(0.0, total);
    }

    /** Lo máximo que se puede retirar ahora (al editar un retiro, sin contar el propio). */
    public static double maximoRetirable(List<MovimientoAhorro> movimientos, long metaId, MovimientoAhorro excluir) {
        return saldo(movimientos, metaId, excluir);
    }

    /**
     * ¿Queda bien la meta si se quita o se cambia este movimiento? Evita dejar retiros "al aire":
     * al borrar un aporte, el saldo no puede quedar negativo.
     */
    public static boolean saldoQuedaValido(List<MovimientoAhorro> movimientos, long metaId,
                                           MovimientoAhorro excluir, MovimientoAhorro reemplazo) {
        double total = 0;
        for (MovimientoAhorro m : movimientos) {
            if (m.getMetaId() != metaId || m == excluir) continue;
            total += m.conSigno();
        }
        if (reemplazo != null) total += reemplazo.conSigno();
        return total >= -EPS;
    }

    public Meta meta() { return meta; }

    public double ahorrado() { return ahorrado; }

    public double objetivo() { return meta.getObjetivo(); }

    public double faltante() { return Math.max(0.0, meta.getObjetivo() - ahorrado); }

    /** 0.0 a 1.0 */
    public double progreso() {
        if (meta.getObjetivo() <= EPS) return 0.0;
        return Math.min(1.0, ahorrado / meta.getObjetivo());
    }

    public int porcentaje() { return (int) Math.floor(progreso() * 100 + EPS); }

    public boolean completada() {
        return meta.getObjetivo() > EPS && ahorrado >= meta.getObjetivo() - EPS;
    }

    public boolean tieneFechaObjetivo() { return meta.getFechaObjetivoMillis() > 0; }

    /** Fecha objetivo ya pasada sin haber completado la meta. */
    public boolean vencida() {
        return tieneFechaObjetivo() && !completada() && meta.getFechaObjetivoMillis() < ahora;
    }

    /** Meses que quedan hasta la fecha objetivo (mínimo 1); 0 si no aplica. */
    public int mesesRestantes() {
        if (!tieneFechaObjetivo() || completada() || vencida()) return 0;
        Calendar desde = Calendar.getInstance();
        desde.setTimeInMillis(ahora);
        Calendar hasta = Calendar.getInstance();
        hasta.setTimeInMillis(meta.getFechaObjetivoMillis());
        int meses = (hasta.get(Calendar.YEAR) - desde.get(Calendar.YEAR)) * 12
                + (hasta.get(Calendar.MONTH) - desde.get(Calendar.MONTH));
        if (hasta.get(Calendar.DAY_OF_MONTH) > desde.get(Calendar.DAY_OF_MONTH)) meses += 1;
        return Math.max(1, meses);
    }

    /** Estimación de cuánto ahorrar por mes para llegar a la fecha objetivo; 0 si no aplica. */
    public double aporteMensualSugerido() {
        int meses = mesesRestantes();
        if (meses <= 0) return 0.0;
        return faltante() / meses;
    }
}
