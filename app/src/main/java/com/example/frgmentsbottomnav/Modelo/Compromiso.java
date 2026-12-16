package com.example.frgmentsbottomnav.Modelo;

import androidx.room.Entity;
import androidx.room.Ignore;
import androidx.room.PrimaryKey;

@Entity(tableName = "compromisos")
public class Compromiso {

    @PrimaryKey(autoGenerate = true)
    private long id;

    private String nombre;
    private double monto;
    private String tipo; // "Gasto Fijo" o "Suscripción"

    public Compromiso() {
        this.nombre = "";
        this.monto = 0.0;
        this.tipo = "Gasto Fijo";
    }

    @Ignore
    public Compromiso(String nombre, double monto, String tipo) {
        this.nombre = nombre;
        this.monto = monto;
        this.tipo = tipo;
    }

    public long getId() {
        return id;
    }

    public void setId(long id) {
        this.id = id;
    }

    public String getNombre() {
        return nombre;
    }

    public void setNombre(String nombre) {
        this.nombre = nombre;
    }

    public double getMonto() {
        return monto;
    }

    public void setMonto(double monto) {
        this.monto = monto;
    }

    public String getTipo() {
        return tipo;
    }

    public void setTipo(String tipo) {
        this.tipo = tipo;
    }
}
