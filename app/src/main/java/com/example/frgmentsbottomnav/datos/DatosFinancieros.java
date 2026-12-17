package com.example.frgmentsbottomnav.datos;

import com.example.frgmentsbottomnav.Modelo.Compromiso;
import com.example.frgmentsbottomnav.Modelo.Deuda;
import com.example.frgmentsbottomnav.Modelo.Pago;
import com.example.frgmentsbottomnav.Modelo.PerfilConfig;

import java.util.ArrayList;
import java.util.List;

/** Todo lo que necesita la pantalla de Inicio, leído de una sola vez. */
public class DatosFinancieros {
    /** Puede ser null si el usuario aún no configura su ingreso. */
    public final PerfilConfig perfil;
    public final List<Compromiso> compromisos;
    public final List<Deuda> deudas;
    public final List<Pago> pagos; // de todas las deudas, más recientes primero

    public DatosFinancieros(PerfilConfig perfil, List<Compromiso> compromisos,
                            List<Deuda> deudas, List<Pago> pagos) {
        this.perfil = perfil;
        this.compromisos = compromisos;
        this.deudas = deudas;
        this.pagos = pagos;
    }

    public List<Pago> pagosDe(long deudaId) {
        List<Pago> r = new ArrayList<>();
        for (Pago p : pagos) {
            if (p.getDeudaId() == deudaId) r.add(p);
        }
        return r;
    }
}
