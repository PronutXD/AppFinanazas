package com.example.frgmentsbottomnav.util;

import com.example.frgmentsbottomnav.Modelo.Deuda;
import com.example.frgmentsbottomnav.Modelo.Pago;

import java.util.ArrayList;
import java.util.Calendar;
import java.util.Collections;
import java.util.List;

/**
 * Estado de una deuda calculado a partir de sus pagos reales.
 * Java puro (sin Android) para poder probarlo.
 *
 * Reglas:
 *  - Total pagado = "ya pagado antes de la app" + suma de pagos confirmados.
 *  - Saldo = monto - total pagado. Nunca se guarda: siempre se calcula, así que
 *    si el usuario edita o deshace un pago, todo se corrige solo.
 *  - Las cuotas esperadas se calculan (no se guardan): la cuota k vence k meses
 *    después de crear la deuda y acumula k x cuota. Los pagos las van cubriendo en
 *    orden, de modo que un abono extra adelanta cuotas y un pago parcial deja
 *    pendiente solo lo que falta.
 *  - El pago único es una sola cuota por el monto completo.
 *
 * Esta fase todavía NO calcula intereses: la tasa es informativa.
 */
public final class EstadoDeuda {

    /** Menos de esto por redondeo (ej. 633.33 x 6 = 3799.98) se da por saldado. */
    private static final double TOLERANCIA_SALDO = 1.0;
    private static final double EPSILON = 0.005;

    /** Una cuota esperada que todavía no está cubierta (total o parcialmente). */
    public static final class Cuota {
        public final int numero;
        public final long fechaVencimiento;
        public final double montoCuota;      // lo que vale la cuota completa
        public final double montoPendiente;  // lo que falta de esa cuota
        public final boolean atrasada;       // venció antes del mes actual

        Cuota(int numero, long fechaVencimiento, double montoCuota, double montoPendiente, boolean atrasada) {
            this.numero = numero;
            this.fechaVencimiento = fechaVencimiento;
            this.montoCuota = montoCuota;
            this.montoPendiente = montoPendiente;
            this.atrasada = atrasada;
        }

        public boolean esParcial() {
            return montoPendiente < montoCuota - EPSILON;
        }
    }

    private final Deuda deuda;
    private final long ahora;
    private final double totalPagado;
    private final double pagadoEnElMes;
    private final long inicioMes;
    private final long finMes;
    private final List<Cuota> pendientes;     // todas las cuotas sin cubrir, en orden
    private final int cuotasTotales;

    private EstadoDeuda(Deuda deuda, List<Pago> pagos, long ahora) {
        this.deuda = deuda;
        this.ahora = ahora;

        long[] mes = limitesDelMes(ahora);
        this.inicioMes = mes[0];
        this.finMes = mes[1];

        double suma = Math.max(0.0, deuda.getYaPagadoInicial());
        double enMes = 0.0;
        if (pagos != null) {
            for (Pago p : pagos) {
                suma += p.getMonto();
                if (p.getFechaMillis() >= inicioMes && p.getFechaMillis() <= finMes) enMes += p.getMonto();
            }
        }
        this.totalPagado = suma;
        this.pagadoEnElMes = enMes;

        this.cuotasTotales = calcularCuotasTotales(deuda);
        this.pendientes = calcularPendientes();
    }

    public static EstadoDeuda de(Deuda deuda, List<Pago> pagos, long ahora) {
        return new EstadoDeuda(deuda, pagos, ahora);
    }

    // ------------------------------------------------------------------
    // Saldo
    // ------------------------------------------------------------------

    public double totalPagado() {
        return totalPagado;
    }

    public double saldo() {
        double s = deuda.getMontoTotal() - totalPagado;
        return s < TOLERANCIA_SALDO ? 0.0 : s;
    }

    public boolean saldada() {
        return deuda.getMontoTotal() > 0 && saldo() <= 0;
    }

    // ------------------------------------------------------------------
    // Cuotas
    // ------------------------------------------------------------------

    public int cuotasTotales() {
        return cuotasTotales;
    }

    /** Cuotas sin cubrir, de la más antigua a la más reciente (incluye las futuras). */
    public List<Cuota> pendientes() {
        return Collections.unmodifiableList(pendientes);
    }

    /** Siguiente cuota por pagar (la primera sin cubrir), o null si no hay. */
    public Cuota proximaCuota() {
        return pendientes.isEmpty() ? null : pendientes.get(0);
    }

    /** Cuotas que vencen en el mes actual y siguen sin cubrir. */
    public List<Cuota> delMes() {
        List<Cuota> r = new ArrayList<>();
        for (Cuota c : pendientes) {
            if (!c.atrasada && c.fechaVencimiento <= finMes) r.add(c);
        }
        return r;
    }

    /** Cuotas que vencieron antes de este mes y siguen sin cubrir. */
    public List<Cuota> atrasadas() {
        List<Cuota> r = new ArrayList<>();
        for (Cuota c : pendientes) {
            if (c.atrasada) r.add(c);
        }
        return r;
    }

    public double pendienteDelMes() {
        double s = 0.0;
        for (Cuota c : delMes()) s += c.montoPendiente;
        return s;
    }

    public double totalAtrasado() {
        double s = 0.0;
        for (Cuota c : atrasadas()) s += c.montoPendiente;
        return s;
    }

    public double pagadoEnElMes() {
        return pagadoEnElMes;
    }

    /**
     * Lo que esta deuda representa en el presupuesto del mes: lo ya pagado este mes
     * más lo que falta por pagar de las cuotas que vencen este mes.
     * Las atrasadas no se suman (se avisan aparte).
     */
    public double gastoDelMes() {
        return pagadoEnElMes + pendienteDelMes();
    }

    // ------------------------------------------------------------------
    // Cálculo interno
    // ------------------------------------------------------------------

    private static int calcularCuotasTotales(Deuda d) {
        double monto = d.getMontoTotal() - Math.max(0.0, d.getYaPagadoInicial());
        if (monto <= EPSILON) return 0;
        if (d.esPagoUnico()) return 1;
        double cuota = d.getCuotaMensual();
        if (cuota <= EPSILON) return 0;          // sin cuota definida: no hay calendario
        if (cuota >= monto) return 1;
        // La cuota manda: se necesitan tantas cuotas como hagan falta para cubrir el monto
        // (se descuenta la tolerancia para no crear una cuota de centavos por redondeo).
        return Math.max(1, (int) Math.ceil((monto - TOLERANCIA_SALDO) / cuota));
    }

    private double cuotaBase() {
        return deuda.esPagoUnico() ? montoARepartir() : deuda.getCuotaMensual();
    }

    /**
     * Lo que queda por repartir en cuotas: el monto menos lo que ya estaba pagado antes de usar la app.
     * Ese abono previo baja el saldo (no "se come" cuotas sueltas): las cuotas que siguen son completas
     * y la última es la que sobra.
     */
    private double montoARepartir() {
        return Math.max(0.0, deuda.getMontoTotal() - Math.max(0.0, deuda.getYaPagadoInicial()));
    }

    private double acumuladoEsperado(int k) {
        double base = montoARepartir();
        if (k >= cuotasTotales) return base;
        return Math.min(base, k * cuotaBase());
    }

    private List<Cuota> calcularPendientes() {
        List<Cuota> r = new ArrayList<>();
        if (cuotasTotales == 0 || saldada()) return r;

        for (int k = 1; k <= cuotasTotales; k++) {
            double previo = acumuladoEsperado(k - 1);
            double actual = acumuladoEsperado(k);
            double valorCuota = actual - previo;
            double pagosRegistrados = totalPagado - Math.max(0.0, deuda.getYaPagadoInicial());
            double faltante = Math.min(valorCuota, Math.max(0.0, actual - pagosRegistrados));
            if (faltante <= EPSILON) continue;

            long vence = CalculoDeuda.fechaCuota(deuda, k, cuotasTotales);
            boolean atrasada = vence < inicioMes;
            r.add(new Cuota(k, vence, valorCuota, faltante, atrasada));
        }
        return r;
    }

    private static long[] limitesDelMes(long ahora) {
        Calendar c = Calendar.getInstance();
        c.setTimeInMillis(ahora);
        c.set(Calendar.DAY_OF_MONTH, 1);
        c.set(Calendar.HOUR_OF_DAY, 0);
        c.set(Calendar.MINUTE, 0);
        c.set(Calendar.SECOND, 0);
        c.set(Calendar.MILLISECOND, 0);
        long inicio = c.getTimeInMillis();
        c.add(Calendar.MONTH, 1);
        long fin = c.getTimeInMillis() - 1;
        return new long[]{inicio, fin};
    }
}
