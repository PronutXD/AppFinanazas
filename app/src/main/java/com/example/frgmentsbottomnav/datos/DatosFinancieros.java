package com.example.frgmentsbottomnav.datos;

import com.example.frgmentsbottomnav.Modelo.Compromiso;
import com.example.frgmentsbottomnav.Modelo.Deuda;
import com.example.frgmentsbottomnav.Modelo.PerfilConfig;

import java.util.List;

/** Todo lo que necesita la pantalla de Inicio, leído de una sola vez. */
public class DatosFinancieros {
    /** Puede ser null si el usuario aún no configura su ingreso. */
    public final PerfilConfig perfil;
    public final List<Compromiso> compromisos;
    public final List<Deuda> deudas;

    public DatosFinancieros(PerfilConfig perfil, List<Compromiso> compromisos, List<Deuda> deudas) {
        this.perfil = perfil;
        this.compromisos = compromisos;
        this.deudas = deudas;
    }
}
