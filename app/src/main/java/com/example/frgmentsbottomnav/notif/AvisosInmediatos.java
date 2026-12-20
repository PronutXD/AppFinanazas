package com.example.frgmentsbottomnav.notif;

import android.content.Context;

import com.example.frgmentsbottomnav.Modelo.Deuda;
import com.example.frgmentsbottomnav.Modelo.Meta;
import com.example.frgmentsbottomnav.Modelo.MovimientoAhorro;
import com.example.frgmentsbottomnav.Modelo.Pago;
import com.example.frgmentsbottomnav.util.EstadoDeuda;
import com.example.frgmentsbottomnav.util.EstadoMeta;
import com.example.frgmentsbottomnav.util.PlanAvisos;

import java.util.ArrayList;
import java.util.List;

/** Avisos que salen en el momento: deuda saldada y meta cumplida. */
public final class AvisosInmediatos {

    private AvisosInmediatos() {}

    /** Llamar justo antes de guardar un pago nuevo; {@code pagosPrevios} son los pagos de esa deuda. */
    public static void alRegistrarPago(Context c, Deuda d, List<Pago> pagosPrevios, Pago nuevo) {
        long ahora = System.currentTimeMillis();
        boolean antes = EstadoDeuda.de(d, pagosPrevios, ahora).saldada();
        List<Pago> despues = new ArrayList<>(pagosPrevios);
        despues.add(nuevo);
        if (!antes && EstadoDeuda.de(d, despues, ahora).saldada()) {
            Notificador.mostrar(c, PlanAvisos.deudaSaldada(AjustesAvisos.leer(c), d.getNombre()));
        }
    }

    /** Llamar justo antes de guardar un aporte; {@code previos} pueden ser movimientos de todas las metas. */
    public static void alAportar(Context c, Meta meta, List<MovimientoAhorro> previos, MovimientoAhorro nuevo) {
        long ahora = System.currentTimeMillis();
        boolean antes = EstadoMeta.de(meta, previos, ahora).completada();
        List<MovimientoAhorro> despues = new ArrayList<>(previos);
        despues.add(nuevo);
        if (!antes && EstadoMeta.de(meta, despues, ahora).completada()) {
            Notificador.mostrar(c, PlanAvisos.metaCompletada(
                    AjustesAvisos.leer(c), meta.getNombre(), meta.getObjetivo()));
        }
    }
}
