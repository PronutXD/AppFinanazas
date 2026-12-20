package com.example.frgmentsbottomnav.util;

/** Qué avisos quiere recibir la persona y a qué hora. Datos simples, sin Android. */
public class PrefsAvisos {

    /** Interruptor general (además hay que tener el permiso del sistema). */
    public boolean activadas = false;
    public int hora = 9;
    public int minuto = 0;

    // Deudas en cuotas
    public boolean cuotaMismoDia = true;
    public boolean cuotaAnticipada = true;
    public int cuotaDiasAntes = 3;

    // Pagos únicos (deudas personales con una sola fecha)
    public boolean unicoMismoDia = true;
    public boolean unicoAnticipado = true;
    public int unicoDiasAntes = 7;

    public boolean atrasadas = true;     // recordar pagos vencidos sin cubrir
    public boolean ultimoPago = true;    // aviso especial en la última cuota
    public boolean deudaSaldada = true;  // al terminar de pagar una deuda

    // Ahorros
    public boolean metaCompletada = true;
    public boolean metaPorVencer = true; // 7 y 1 día antes de la fecha objetivo
    /** 0 = sin recordatorio; 1 = domingo … 7 = sábado (igual que Calendar.DAY_OF_WEEK). */
    public int diaRecordatorioAhorro = 0;
}
