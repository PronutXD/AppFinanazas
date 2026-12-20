package com.example.frgmentsbottomnav.notif;

import android.app.AlarmManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;

import com.example.frgmentsbottomnav.util.PlanAvisos;
import com.example.frgmentsbottomnav.util.PrefsAvisos;

/** Programa la revisión diaria de avisos a la hora elegida. */
public final class ProgramadorAvisos {

    public static final String ACCION = "com.example.frgmentsbottomnav.REVISION_DIARIA";

    private ProgramadorAvisos() {}

    private static PendingIntent intencion(Context c) {
        Intent i = new Intent(c, AvisoReceiver.class).setAction(ACCION);
        return PendingIntent.getBroadcast(c, 1, i,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
    }

    /** Deja una sola alarma pendiente: la de la próxima hora elegida (o ninguna si está apagado). */
    public static void programar(Context c) {
        Context app = c.getApplicationContext();
        AlarmManager am = (AlarmManager) app.getSystemService(Context.ALARM_SERVICE);
        if (am == null) return;
        PendingIntent pi = intencion(app);
        PrefsAvisos p = AjustesAvisos.leer(app);
        if (!p.activadas) {
            am.cancel(pi);
            return;
        }
        long cuando = PlanAvisos.proximaHora(p.hora, p.minuto, System.currentTimeMillis());
        // Aproximada a propósito: no pide el permiso de alarmas exactas y gasta menos batería.
        am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, cuando, pi);
    }
}
