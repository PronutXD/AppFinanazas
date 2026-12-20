package com.example.frgmentsbottomnav.datos;

import com.example.frgmentsbottomnav.Modelo.Meta;
import com.example.frgmentsbottomnav.Modelo.MovimientoAhorro;

import java.util.ArrayList;
import java.util.List;

/** Metas y movimientos de ahorro, leídos de una sola vez. */
public class DatosAhorro {
    public final List<Meta> metas;
    public final List<MovimientoAhorro> movimientos; // todos, más recientes primero

    public DatosAhorro(List<Meta> metas, List<MovimientoAhorro> movimientos) {
        this.metas = metas;
        this.movimientos = movimientos;
    }

    public List<MovimientoAhorro> movimientosDe(long metaId) {
        List<MovimientoAhorro> r = new ArrayList<>();
        for (MovimientoAhorro m : movimientos) if (m.getMetaId() == metaId) r.add(m);
        return r;
    }
}
