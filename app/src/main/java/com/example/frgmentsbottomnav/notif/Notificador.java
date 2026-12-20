package com.example.frgmentsbottomnav.notif;

import android.Manifest;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.os.Build;

import androidx.core.app.NotificationCompat;
import androidx.core.app.NotificationManagerCompat;
import androidx.core.content.ContextCompat;

import com.example.frgmentsbottomnav.MainActivity;
import com.example.frgmentsbottomnav.R;
import com.example.frgmentsbottomnav.util.PlanAvisos;

/** Crea los canales y muestra las notificaciones. */
public final class Notificador {

    private Notificador() {}

    public static void crearCanales(Context c) {
        if (Build.VERSION.SDK_INT < 26) return;
        NotificationManager nm = c.getSystemService(NotificationManager.class);
        if (nm == null) return;
        NotificationChannel pagos = new NotificationChannel(PlanAvisos.CANAL_PAGOS,
                "Pagos y deudas", NotificationManager.IMPORTANCE_HIGH);
        pagos.setDescription("Vencimientos, pagos atrasados y deudas saldadas");
        NotificationChannel ahorros = new NotificationChannel(PlanAvisos.CANAL_AHORROS,
                "Ahorros", NotificationManager.IMPORTANCE_DEFAULT);
        ahorros.setDescription("Metas cumplidas, fechas cercanas y recordatorios de ahorro");
        nm.createNotificationChannel(pagos);
        nm.createNotificationChannel(ahorros);
    }

    /** ¿Puede la app mostrar notificaciones ahora mismo? (permiso de Android 13+ y ajustes del sistema) */
    public static boolean permitido(Context c) {
        if (Build.VERSION.SDK_INT >= 33
                && ContextCompat.checkSelfPermission(c, Manifest.permission.POST_NOTIFICATIONS)
                != PackageManager.PERMISSION_GRANTED) {
            return false;
        }
        return NotificationManagerCompat.from(c).areNotificationsEnabled();
    }

    public static void mostrar(Context c, PlanAvisos.Aviso aviso) {
        if (aviso == null || !permitido(c)) return;
        crearCanales(c);
        Intent abrir = new Intent(c, MainActivity.class);
        abrir.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP);
        PendingIntent pi = PendingIntent.getActivity(c, 0, abrir,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
        NotificationCompat.Builder b = new NotificationCompat.Builder(c, aviso.canal)
                .setSmallIcon(R.drawable.baseline_account_balance_24)
                .setContentTitle(aviso.titulo)
                .setContentText(aviso.texto)
                .setStyle(new NotificationCompat.BigTextStyle().bigText(aviso.texto))
                .setAutoCancel(true)
                .setContentIntent(pi)
                .setPriority(PlanAvisos.CANAL_PAGOS.equals(aviso.canal)
                        ? NotificationCompat.PRIORITY_HIGH : NotificationCompat.PRIORITY_DEFAULT);
        try {
            NotificationManagerCompat.from(c).notify(aviso.clave.hashCode(), b.build());
        } catch (SecurityException ignorada) {
            // sin permiso: no se muestra nada
        }
    }
}
