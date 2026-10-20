package com.example.frgmentsbottomnav.Modelo;

public class PerfilConfig {
    private double montoIngreso;
    private String frecuenciaPago;

    public PerfilConfig() {
        this.montoIngreso = 0.0;
        this.frecuenciaPago = "";
    }

    public PerfilConfig(double montoIngreso, String frecuenciaPago) {
        this.montoIngreso = montoIngreso;
        this.frecuenciaPago = frecuenciaPago;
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