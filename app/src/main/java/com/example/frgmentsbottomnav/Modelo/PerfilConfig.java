package com.example.frgmentsbottomnav.Modelo;

import androidx.room.Entity;
import androidx.room.Ignore;
import androidx.room.PrimaryKey;

/** Ingreso principal del usuario. Siempre hay una sola fila (id = 1). */
@Entity(tableName = "perfil")
public class PerfilConfig {

    public static final long ID_UNICO = 1;

    @PrimaryKey
    private long id = ID_UNICO;

    private double montoIngreso;
    private String frecuenciaPago;

    public PerfilConfig() {
        this.montoIngreso = 0.0;
        this.frecuenciaPago = "";
    }

    @Ignore
    public PerfilConfig(double montoIngreso, String frecuenciaPago) {
        this.montoIngreso = montoIngreso;
        this.frecuenciaPago = frecuenciaPago;
    }

    public long getId() {
        return id;
    }

    public void setId(long id) {
        this.id = id;
    }

    public double getMontoIngreso() {
        return montoIngreso;
    }

    public void setMontoIngreso(double montoIngreso) {
        this.montoIngreso = montoIngreso;
    }

    public String getFrecuenciaPago() {
        return frecuenciaPago;
    }

    public void setFrecuenciaPago(String frecuenciaPago) {
        this.frecuenciaPago = frecuenciaPago;
    }
}
