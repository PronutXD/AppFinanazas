package com.example.frgmentsbottomnav.Modelo;

import androidx.room.Entity;
import androidx.room.Ignore;
import androidx.room.PrimaryKey;

/**
 * Una meta de ahorro (ej. "Moto nueva"). Lo ahorrado NO se guarda aquí: se calcula siempre
 * sumando sus movimientos (aportes menos retiros).
 */
@Entity(tableName = "metas")
public class Meta {

    @PrimaryKey(autoGenerate = true)
    private long id;

    private String nombre;
    private double objetivo;
    /** 0 = sin fecha objetivo. */
    private long fechaObjetivoMillis;
    private long fechaCreacionMillis;

    public Meta() {
    }

    @Ignore
    public Meta(String nombre, double objetivo, long fechaObjetivoMillis, long fechaCreacionMillis) {
        this.nombre = nombre;
        this.objetivo = objetivo;
        this.fechaObjetivoMillis = fechaObjetivoMillis;
        this.fechaCreacionMillis = fechaCreacionMillis;
    }

    public long getId() { return id; }
    public void setId(long id) { this.id = id; }

    public String getNombre() { return nombre; }
    public void setNombre(String nombre) { this.nombre = nombre; }

    public double getObjetivo() { return objetivo; }
    public void setObjetivo(double objetivo) { this.objetivo = objetivo; }

    public long getFechaObjetivoMillis() { return fechaObjetivoMillis; }
    public void setFechaObjetivoMillis(long v) { this.fechaObjetivoMillis = v; }

    public long getFechaCreacionMillis() { return fechaCreacionMillis; }
    public void setFechaCreacionMillis(long v) { this.fechaCreacionMillis = v; }
}
