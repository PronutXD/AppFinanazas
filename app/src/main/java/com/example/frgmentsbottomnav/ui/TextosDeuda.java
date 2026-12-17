package com.example.frgmentsbottomnav.ui;

import com.example.frgmentsbottomnav.Modelo.Deuda;
import com.example.frgmentsbottomnav.util.EstadoDeuda;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.List;
import java.util.Locale;

/** Textos de estado de una deuda, compartidos por Inicio y Deudas. */
public final class TextosDeuda {

    private static final long SIETE_DIAS = 7L * 24 * 60 * 60 * 1000;

    private TextosDeuda() {}

    public static String fecha(long millis) {
        return new SimpleDateFormat("dd/MM/yyyy", Locale.getDefault()).format(new Date(millis));
    }

    public static String dinero(double valor) {
        return String.format(Locale.US, "$%,.2f", valor);
    }

    /** Rojo en pantalla: hay cuotas atrasadas o la próxima vence en 7 días o menos. */
    public static boolean esUrgente(EstadoDeuda e, long ahora) {
        if (e.saldada()) return false;
        if (!e.atrasadas().isEmpty()) return true;
        EstadoDeuda.Cuota prox = e.proximaCuota();
        return prox != null
                && prox.fechaVencimiento != Long.MAX_VALUE
                && prox.fechaVencimiento - ahora <= SIETE_DIAS;
    }

    public static String descripcion(Deuda d, EstadoDeuda e, long ahora) {
        if (e.saldada()) return "✔ Saldada";

        boolean unico = d.esPagoUnico();
        String prefijo = unico ? "Pago único • " : "";

        int atrasadas = e.atrasadas().size();
        if (atrasadas > 0) {
            if (unico) return "⚠️ Pago atrasado • " + dinero(e.totalAtrasado());
            return "⚠️ " + atrasadas + (atrasadas == 1 ? " cuota atrasada" : " cuotas atrasadas")
                    + " • " + dinero(e.totalAtrasado());
        }

        List<EstadoDeuda.Cuota> delMes = e.delMes();
        if (!delMes.isEmpty()) {
            return prefijo + "Pendiente este mes • vence " + fecha(delMes.get(0).fechaVencimiento);
        }

        EstadoDeuda.Cuota prox = e.proximaCuota();
        if (e.pagadoEnElMes() > 0) {
            return prefijo + "Pagado este mes"
                    + (prox != null && prox.fechaVencimiento != Long.MAX_VALUE
                    ? " • próxima: " + fecha(prox.fechaVencimiento) : "");
        }
        if (prox != null && prox.fechaVencimiento != Long.MAX_VALUE) {
            return prefijo + "Próxima: " + fecha(prox.fechaVencimiento) + " • " + dinero(prox.montoPendiente);
        }
        return prefijo + "Sin cuotas definidas";
    }
}
