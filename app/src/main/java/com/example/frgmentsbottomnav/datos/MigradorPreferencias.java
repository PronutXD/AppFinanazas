package com.example.frgmentsbottomnav.datos;

import android.content.Context;
import android.content.SharedPreferences;
import android.util.Log;

import com.example.frgmentsbottomnav.Modelo.Compromiso;
import com.example.frgmentsbottomnav.Modelo.Deuda;
import com.example.frgmentsbottomnav.Modelo.PerfilConfig;

import java.util.List;

/**
 * Pasa los datos guardados por versiones anteriores (SharedPreferences) a Room.
 * Se ejecuta una sola vez. Los datos antiguos NO se borran: quedan como respaldo.
 */
public final class MigradorPreferencias {

    private static final String TAG = "MigradorPreferencias";

    private static final String PREFS_ESTADO = "estado_migracion";
    private static final String KEY_MIGRADO = "room_v1_migrado";

    private static final String PREFS_PERFIL = "mis_perfil_prefs";
    private static final String KEY_PERFIL_CONFIG = "perfil_config_json";
    private static final String KEY_LISTA_COMPROMISOS = "lista_compromisos_json";

    private static final String PREFS_DEUDAS = "mis_deudas_prefs";
    private static final String KEY_LISTA_DEUDAS = "lista_deudas_json";

    private MigradorPreferencias() {}

    /** Debe llamarse desde un hilo de fondo. */
    public static void migrarSiHaceFalta(Context context, AppDatabase db) {
        SharedPreferences estado = context.getSharedPreferences(PREFS_ESTADO, Context.MODE_PRIVATE);
        if (estado.getBoolean(KEY_MIGRADO, false)) return;

        try {
            SharedPreferences prefsPerfil = context.getSharedPreferences(PREFS_PERFIL, Context.MODE_PRIVATE);
            SharedPreferences prefsDeudas = context.getSharedPreferences(PREFS_DEUDAS, Context.MODE_PRIVATE);

            final PerfilConfig perfil = ConversorDatosAntiguos.perfil(
                    prefsPerfil.getString(KEY_PERFIL_CONFIG, null));
            final List<Compromiso> compromisos = ConversorDatosAntiguos.compromisos(
                    prefsPerfil.getString(KEY_LISTA_COMPROMISOS, null));
            final List<Deuda> deudas = ConversorDatosAntiguos.deudas(
                    prefsDeudas.getString(KEY_LISTA_DEUDAS, null));

            db.runInTransaction(() -> {
                // Si ya hay datos en la base (por ejemplo, la app se cerró justo antes de
                // marcar la migración como hecha), no se duplica nada.
                boolean baseVacia = db.deudaDao().contar() == 0
                        && db.compromisoDao().contar() == 0
                        && db.perfilDao().obtener() == null;
                if (!baseVacia) return;

                // Se insertan de la más antigua a la más reciente para que el id
                // (que crece) conserve el orden en que el usuario las veía.
                for (int i = deudas.size() - 1; i >= 0; i--) {
                    db.deudaDao().insertar(deudas.get(i));
                }
                for (int i = compromisos.size() - 1; i >= 0; i--) {
                    db.compromisoDao().insertar(compromisos.get(i));
                }
                if (perfil != null) {
                    db.perfilDao().guardar(perfil);
                }
            });

            // commit() (no apply()) para que quede escrito antes de seguir
            estado.edit().putBoolean(KEY_MIGRADO, true).commit();
        } catch (Exception e) {
            // Sin marcar como migrado: se reintenta en el próximo arranque.
            Log.e(TAG, "No se pudieron migrar los datos antiguos", e);
        }
    }
}
