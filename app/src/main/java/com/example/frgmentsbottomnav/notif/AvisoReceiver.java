package com.example.frgmentsbottomnav.notif;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;

import com.example.frgmentsbottomnav.datos.AppDatabase;
import com.example.frgmentsbottomnav.util.PlanAvisos;
import com.example.frgmentsbottomnav.util.PrefsAvisos;

import java.util.Calendar;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/** Recibe la alarma diaria (y el reinicio del teléfono) para revisar qué hay que avisar. */
public class AvisoReceiver extends BroadcastReceiver {

    private static final ExecutorService HILO = Executors.newSingleThreadExecutor();

    @Override
    public void onReceive(Context context, Intent intent) {
        final Context app = context.getApplicationContext();
        final String accion = intent == null ? null : intent.getAction();
        final PendingResult pendiente = goAsync();
        HILO.execute(() -> {
            try {
                boolean alarma = ProgramadorAvisos.ACCION.equals(accion);
                revisar(app, alarma);
            } catch (Exception ignorada) {
                // un fallo aquí nunca debe tumbar la app
            } finally {
                ProgramadorAvisos.programar(app);
                pendiente.finish();
            }
        });
    }

    private static void revisar(Context app, boolean esAlarma) {
        PrefsAvisos p = AjustesAvisos.leer(app);
        if (!p.activadas) return;

        long ahora = System.currentTimeMillis();
        long hoy = inicioDelDia(ahora);
        if (AjustesAvisos.ultimoDiaRevisado(app) == hoy) return; // ya se avisó hoy

        if (!esAlarma) {
            // Reinicio o actualización: solo se avisa si ya pasó la hora de hoy (se perdió la alarma)
            Calendar hora = Calendar.getInstance();
            hora.setTimeInMillis(hoy);
            hora.set(Calendar.HOUR_OF_DAY, p.hora);
            hora.set(Calendar.MINUTE, p.minuto);
            if (ahora < hora.getTimeInMillis()) return;
        }

        AppDatabase db = AppDatabase.obtener(app);
        List<PlanAvisos.Aviso> avisos = PlanAvisos.delDia(p,
                db.deudaDao().obtenerTodas(),
                db.pagoDao().obtenerTodos(),
                db.metaDao().obtenerTodas(),
                db.movimientoAhorroDao().obtenerTodos(),
                ahora);
        for (PlanAvisos.Aviso a : avisos) Notificador.mostrar(app, a);
        AjustesAvisos.marcarDiaRevisado(app, hoy);
    }

    private static long inicioDelDia(long millis) {
        Calendar c = Calendar.getInstance();
        c.setTimeInMillis(millis);
        c.set(Calendar.HOUR_OF_DAY, 0);
        c.set(Calendar.MINUTE, 0);
        c.set(Calendar.SECOND, 0);
        c.set(Calendar.MILLISECOND, 0);
        return c.getTimeInMillis();
    }
}
