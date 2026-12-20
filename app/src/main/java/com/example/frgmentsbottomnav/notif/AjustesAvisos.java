package com.example.frgmentsbottomnav.notif;

import android.content.Context;
import android.content.SharedPreferences;

import com.example.frgmentsbottomnav.util.PrefsAvisos;

/** Guarda y lee las preferencias de avisos. */
public final class AjustesAvisos {

    private static final String PREFS = "ajustes_avisos";
    private static final String ULTIMO_DIA = "ultimoDiaRevisado";

    private AjustesAvisos() {}

    private static SharedPreferences sp(Context c) {
        return c.getApplicationContext().getSharedPreferences(PREFS, Context.MODE_PRIVATE);
    }

    public static PrefsAvisos leer(Context c) {
        SharedPreferences s = sp(c);
        PrefsAvisos p = new PrefsAvisos();
        p.activadas = s.getBoolean("activadas", p.activadas);
        p.hora = s.getInt("hora", p.hora);
        p.minuto = s.getInt("minuto", p.minuto);
        p.cuotaMismoDia = s.getBoolean("cuotaMismoDia", p.cuotaMismoDia);
        p.cuotaAnticipada = s.getBoolean("cuotaAnticipada", p.cuotaAnticipada);
        p.cuotaDiasAntes = s.getInt("cuotaDiasAntes", p.cuotaDiasAntes);
        p.unicoMismoDia = s.getBoolean("unicoMismoDia", p.unicoMismoDia);
        p.unicoAnticipado = s.getBoolean("unicoAnticipado", p.unicoAnticipado);
        p.unicoDiasAntes = s.getInt("unicoDiasAntes", p.unicoDiasAntes);
        p.atrasadas = s.getBoolean("atrasadas", p.atrasadas);
        p.ultimoPago = s.getBoolean("ultimoPago", p.ultimoPago);
        p.deudaSaldada = s.getBoolean("deudaSaldada", p.deudaSaldada);
        p.metaCompletada = s.getBoolean("metaCompletada", p.metaCompletada);
        p.metaPorVencer = s.getBoolean("metaPorVencer", p.metaPorVencer);
        p.diaRecordatorioAhorro = s.getInt("diaRecordatorioAhorro", p.diaRecordatorioAhorro);
        return p;
    }

    /** Guarda todo y vuelve a programar la revisión diaria. */
    public static void guardar(Context c, PrefsAvisos p) {
        sp(c).edit()
                .putBoolean("activadas", p.activadas)
                .putInt("hora", p.hora)
                .putInt("minuto", p.minuto)
                .putBoolean("cuotaMismoDia", p.cuotaMismoDia)
                .putBoolean("cuotaAnticipada", p.cuotaAnticipada)
                .putInt("cuotaDiasAntes", p.cuotaDiasAntes)
                .putBoolean("unicoMismoDia", p.unicoMismoDia)
                .putBoolean("unicoAnticipado", p.unicoAnticipado)
                .putInt("unicoDiasAntes", p.unicoDiasAntes)
                .putBoolean("atrasadas", p.atrasadas)
                .putBoolean("ultimoPago", p.ultimoPago)
                .putBoolean("deudaSaldada", p.deudaSaldada)
                .putBoolean("metaCompletada", p.metaCompletada)
                .putBoolean("metaPorVencer", p.metaPorVencer)
                .putInt("diaRecordatorioAhorro", p.diaRecordatorioAhorro)
                .apply();
        ProgramadorAvisos.programar(c);
    }

    public static long ultimoDiaRevisado(Context c) {
        return sp(c).getLong(ULTIMO_DIA, 0L);
    }

    public static void marcarDiaRevisado(Context c, long inicioDelDiaMillis) {
        sp(c).edit().putLong(ULTIMO_DIA, inicioDelDiaMillis).apply();
    }
}
