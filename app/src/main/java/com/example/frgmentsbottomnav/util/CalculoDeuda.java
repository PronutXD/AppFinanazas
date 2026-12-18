package com.example.frgmentsbottomnav.util;

import com.example.frgmentsbottomnav.Modelo.Deuda;

import java.util.Calendar;
import java.util.Locale;

/**
 * Única fuente de verdad para los cálculos de deudas.
 * Java puro (sin clases de Android) para poder probarlo con pruebas unitarias.
 *
 * Desde que existe el historial de pagos, el saldo y las cuotas pendientes los
 * calcula {@link EstadoDeuda}. Las funciones de saldo "supuesto" de esta clase
 * solo se conservan para migrar las deudas que ya existían.
 *
 * NOTA: mientras la app no registre pagos reales, se asume que el usuario pagó
 * una cuota por cada mes completo transcurrido desde que creó la deuda, y que un
 * pago único se pagó al terminar el mes en que vencía.
 * Cuando exista el historial de pagos, solo cambia de dónde sale "cuotasPagadas".
 */
public final class CalculoDeuda {

    // Residuo por redondeo de la cuota (ej. 633.33 x 6 = 3799.98): menos de 1 unidad se da por saldado.
    private static final double TOLERANCIA_REDONDEO = 1.0;

    private CalculoDeuda() {}

    // ------------------------------------------------------------------
    // Lectura de montos
    // ------------------------------------------------------------------

    /**
     * Convierte el texto de un monto a número. Acepta "450.37", "450,37",
     * "15,000.37" y "4.000,00": el último separador que aparezca es el decimal.
     * Un texto vacío o inválido devuelve 0.
     */
    public static double parsearMonto(String texto) {
        if (texto == null) return 0.0;
        String s = texto.trim().replace(" ", "");
        if (s.isEmpty()) return 0.0;

        int ultimoPunto = s.lastIndexOf('.');
        int ultimaComa = s.lastIndexOf(',');

        if (ultimoPunto >= 0 && ultimaComa >= 0) {
            // Los dos separadores: el que va más a la derecha es el decimal.
            if (ultimaComa > ultimoPunto) {
                s = s.replace(".", "").replace(',', '.');
            } else {
                s = s.replace(",", "");
            }
        } else if (ultimaComa >= 0) {
            // Solo comas: una sola es decimal; varias son miles.
            s = (s.indexOf(',') == ultimaComa) ? s.replace(',', '.') : s.replace(",", "");
        } else if (ultimoPunto >= 0 && s.indexOf('.') != ultimoPunto) {
            // Varios puntos y ninguna coma: son miles ("1.000.000").
            s = s.replace(".", "");
        }

        try {
            double valor = Double.parseDouble(s);
            if (Double.isNaN(valor) || Double.isInfinite(valor) || valor < 0) return 0.0;
            return valor;
        } catch (NumberFormatException e) {
            return 0.0;
        }
    }

    /** Texto limpio para guardar: siempre con punto decimal y 2 decimales ("450.37"). */
    public static String normalizarMonto(String texto) {
        return String.format(Locale.US, "%.2f", parsearMonto(texto));
    }

    // ------------------------------------------------------------------
    // Plazo y cuotas
    // ------------------------------------------------------------------

    /** Plazo expresado en meses (los días se toman como meses de 30 días). */
    public static double plazoEnMeses(int plazo, String unidad) {
        if (plazo <= 0) return 0.0;
        String u = unidad == null ? "meses" : unidad.toLowerCase(Locale.ROOT).trim();
        if (u.startsWith("d")) return plazo / 30.0;
        if (u.startsWith("a")) return plazo * 12.0;
        return plazo;
    }

    /** Número de cuotas del plan: mínimo 1 (una deuda a pocos días es un solo pago). */
    public static int totalCuotas(int plazo, String unidad) {
        double meses = plazoEnMeses(plazo, unidad);
        if (meses <= 0) return 0; // sin plazo definido
        return Math.max(1, (int) Math.ceil(meses - 1e-9));
    }

    /** Meses completos entre dos fechas. El día de pago es el mismo día del mes en que se creó. */
    public static int mesesCompletos(long inicioMillis, long ahoraMillis) {
        if (inicioMillis <= 0 || ahoraMillis <= inicioMillis) return 0;

        Calendar ini = Calendar.getInstance();
        ini.setTimeInMillis(inicioMillis);
        Calendar hoy = Calendar.getInstance();
        hoy.setTimeInMillis(ahoraMillis);

        int meses = (hoy.get(Calendar.YEAR) - ini.get(Calendar.YEAR)) * 12
                + hoy.get(Calendar.MONTH) - ini.get(Calendar.MONTH);

        int diaIni = ini.get(Calendar.DAY_OF_MONTH);
        int diaHoy = hoy.get(Calendar.DAY_OF_MONTH);
        boolean esUltimoDiaDelMes = diaHoy == hoy.getActualMaximum(Calendar.DAY_OF_MONTH);

        // Si hoy es 28 de feb y la deuda se creó el 31 de ene, ya cumplió el mes.
        if (diaHoy < diaIni && !esUltimoDiaDelMes) meses--;

        return Math.max(meses, 0);
    }

    // ------------------------------------------------------------------
    // Vencimiento (pago único)
    // ------------------------------------------------------------------

    /** Fecha de creación + plazo (días, meses o años). Sin fecha de creación: nunca vence. */
    public static long fechaVencimiento(Deuda d) {
        if (d.getFechaCreacionMillis() <= 0 || d.getTiempoPlazo() <= 0) return Long.MAX_VALUE;

        Calendar c = Calendar.getInstance();
        c.setTimeInMillis(d.getFechaCreacionMillis());

        String u = d.getUnidadTiempo() == null ? "meses" : d.getUnidadTiempo().toLowerCase(Locale.ROOT).trim();
        if (u.startsWith("d")) {
            c.add(Calendar.DAY_OF_YEAR, d.getTiempoPlazo());
        } else if (u.startsWith("a")) {
            c.add(Calendar.YEAR, d.getTiempoPlazo());
        } else {
            c.add(Calendar.MONTH, d.getTiempoPlazo()); // 31 ene + 1 mes = 28 feb
        }
        return c.getTimeInMillis();
    }

    /**
     * Fecha en que vence la cuota número k (de n en total).
     * Pago único, o una deuda a pocos días: vence al cumplirse el plazo.
     * El resto: k meses después de crear la deuda (31 ene + 1 mes = 28 feb).
     */
    public static long fechaCuota(Deuda d, int k, int n) {
        if (d.getFechaCreacionMillis() <= 0) return Long.MAX_VALUE;
        if (d.esPagoUnico() || (n == 1 && plazoEnMeses(d.getTiempoPlazo(), d.getUnidadTiempo()) <= 1.0
                && d.getTiempoPlazo() > 0)) {
            return fechaVencimiento(d);
        }
        if (d.getDiaCobro() != 0) {
            // Calendario por día de cobro: la cuota 1 (la primera que falta pagar) cae en el próximo
            // cobro, aunque ya se hubiera pagado algo antes de registrar la deuda.
            return fechaDeCobro(d.getFechaCreacionMillis(), d.getDiaCobro(), k - 1);
        }
        // Calendario antiguo (desde la fecha de registro). Lo ya pagado antes cuenta como cuotas
        // transcurridas, así las deudas migradas conservan sus fechas.
        int transcurridas = cuotasCubiertas(d.getYaPagadoInicial(), d.getCuotaMensual());
        Calendar c = Calendar.getInstance();
        c.setTimeInMillis(d.getFechaCreacionMillis());
        c.add(Calendar.MONTH, k + transcurridas);
        return c.getTimeInMillis();
    }

    /** Cuotas completas que cubre lo ya pagado (con tolerancia de redondeo). */
    public static int cuotasCubiertas(double yaPagado, double cuota) {
        if (cuota <= 0.005 || yaPagado <= 0) return 0;
        return (int) Math.floor((yaPagado + 0.005) / cuota);
    }

    /**
     * Primer cobro en o después de {@code desde} para el día indicado, más {@code mesesExtra} meses.
     * dia = Deuda.DIA_FIN_DE_MES → último día del mes; un día que el mes no tiene (31 en febrero)
     * se recorta al último día de ese mes.
     */
    public static long fechaDeCobro(long desde, int dia, int mesesExtra) {
        Calendar c = Calendar.getInstance();
        c.setTimeInMillis(desde);
        c.set(Calendar.HOUR_OF_DAY, 12);
        c.set(Calendar.MINUTE, 0);
        c.set(Calendar.SECOND, 0);
        c.set(Calendar.MILLISECOND, 0);
        c.set(Calendar.DAY_OF_MONTH, 1);
        Calendar ref = Calendar.getInstance();
        ref.setTimeInMillis(desde);
        ref.set(Calendar.HOUR_OF_DAY, 0);
        ref.set(Calendar.MINUTE, 0);
        ref.set(Calendar.SECOND, 0);
        ref.set(Calendar.MILLISECOND, 0);
        long inicioDia = ref.getTimeInMillis();

        // ¿El cobro de este mismo mes todavía no pasó (o es hoy)?
        if (cobroDelMes(c, dia) < inicioDia) c.add(Calendar.MONTH, 1);
        c.set(Calendar.DAY_OF_MONTH, 1);
        c.add(Calendar.MONTH, mesesExtra);
        return cobroDelMes(c, dia);
    }

    private static long cobroDelMes(Calendar mes, int dia) {
        Calendar c = (Calendar) mes.clone();
        int max = c.getActualMaximum(Calendar.DAY_OF_MONTH);
        c.set(Calendar.DAY_OF_MONTH, dia >= Deuda.DIA_FIN_DE_MES ? max : Math.min(Math.max(dia, 1), max));
        return c.getTimeInMillis();
    }

    private static long finDelMesDeVencimiento(Deuda d) {
        long venc = fechaVencimiento(d);
        if (venc == Long.MAX_VALUE) return Long.MAX_VALUE;
        Calendar c = Calendar.getInstance();
        c.setTimeInMillis(venc);
        c.set(Calendar.DAY_OF_MONTH, c.getActualMaximum(Calendar.DAY_OF_MONTH));
        c.set(Calendar.HOUR_OF_DAY, 23);
        c.set(Calendar.MINUTE, 59);
        c.set(Calendar.SECOND, 59);
        c.set(Calendar.MILLISECOND, 999);
        return c.getTimeInMillis();
    }

    // ------------------------------------------------------------------
    // Saldo
    // ------------------------------------------------------------------

    /**
     * Saldo pendiente tras pagar {@code cuotasPagadas} cuotas.
     * Con interés usa la tasa anual dividida entre 12 (interés mensual sobre saldo).
     */
    public static double saldoDespuesDe(double montoTotal, double cuota, int cuotasPagadas,
                                        boolean tieneInteres, double tasaAnualPorcentaje) {
        if (montoTotal <= 0) return 0.0;
        if (cuota <= 0 || cuotasPagadas <= 0) return montoTotal;

        double saldo;
        if (tieneInteres && tasaAnualPorcentaje > 0) {
            double r = tasaAnualPorcentaje / 100.0 / 12.0;
            double factor = Math.pow(1.0 + r, cuotasPagadas);
            saldo = montoTotal * factor - cuota * ((factor - 1.0) / r);
        } else {
            saldo = montoTotal - cuota * cuotasPagadas;
        }
        return saldo < TOLERANCIA_REDONDEO ? 0.0 : saldo;
    }

    public static int cuotasPagadasEstimadas(Deuda d, long ahoraMillis) {
        int total = totalCuotas(d.getTiempoPlazo(), d.getUnidadTiempo());

        // Deuda a pocos días: es un solo pago que vence al cumplirse el plazo.
        if (total == 1 && plazoEnMeses(d.getTiempoPlazo(), d.getUnidadTiempo()) <= 1.0
                && d.getFechaCreacionMillis() > 0) {
            double plazoDias = plazoEnMeses(d.getTiempoPlazo(), d.getUnidadTiempo()) * 30.0;
            double diasTranscurridos = (ahoraMillis - d.getFechaCreacionMillis()) / 86_400_000.0;
            return diasTranscurridos >= plazoDias ? 1 : 0;
        }

        int pagadas = mesesCompletos(d.getFechaCreacionMillis(), ahoraMillis);
        if (total > 0 && pagadas > total) pagadas = total;
        return pagadas;
    }

    public static double saldoRestante(Deuda d) {
        return saldoRestante(d, System.currentTimeMillis());
    }

    public static double saldoRestante(Deuda d, long ahoraMillis) {
        if (d.esPagoUnico()) {
            double monto = d.getMontoTotal();
            // Hasta que el usuario pueda registrar el pago, se supone pagada al terminar el mes de vencimiento.
            return ahoraMillis > finDelMesDeVencimiento(d) ? 0.0 : monto;
        }
        return saldoDespuesDe(
                d.getMontoTotal(),
                d.getCuotaMensual(),
                cuotasPagadasEstimadas(d, ahoraMillis),
                d.isTieneInteres(),
                d.getTasaInteresAnual());
    }

    /**
     * Lo que esta deuda resta del presupuesto este mes: la cuota, pero nunca más
     * que lo que falta por pagar, y 0 si la deuda ya está saldada.
     */
    public static double cuotaVigente(Deuda d) {
        return cuotaVigente(d, System.currentTimeMillis());
    }

    public static double cuotaVigente(Deuda d, long ahoraMillis) {
        if (d.esPagoUnico()) {
            // No resta nada hasta la fecha de vencimiento; desde ahí resta el monto completo.
            if (ahoraMillis < fechaVencimiento(d)) return 0.0;
            return saldoRestante(d, ahoraMillis);
        }
        double cuota = d.getCuotaMensual();
        double saldo = saldoRestante(d, ahoraMillis);
        if (saldo <= 0) return 0.0;
        return Math.min(cuota, saldo);
    }

    /**
     * Cuánto dinero "se suponía" pagado según el modelo anterior (sin historial).
     * Solo lo usa la migración para llenar "ya pagado" en deudas que ya existían,
     * de modo que su saldo no cambie de golpe.
     */
    public static double pagadoSupuesto(Deuda d, long ahoraMillis) {
        double monto = d.getMontoTotal();
        if (monto <= 0) return 0.0;
        if (d.esPagoUnico()) {
            return saldoRestante(d, ahoraMillis) <= 0 ? monto : 0.0;
        }
        return Math.min(monto, cuotasPagadasEstimadas(d, ahoraMillis) * d.getCuotaMensual());
    }

    public static boolean estaSaldada(Deuda d, long ahoraMillis) {
        return d.getMontoTotal() > 0 && saldoRestante(d, ahoraMillis) <= 0;
    }
}
