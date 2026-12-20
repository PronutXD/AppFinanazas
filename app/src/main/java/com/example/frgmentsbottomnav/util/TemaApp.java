package com.example.frgmentsbottomnav.util;

import android.content.Context;
import android.content.SharedPreferences;

import androidx.appcompat.app.AppCompatDelegate;

/** Preferencia de tema: claro, oscuro o el del teléfono. Se guarda y se aplica al abrir la app. */
public final class TemaApp {

    public static final int SISTEMA = 0;
    public static final int CLARO = 1;
    public static final int OSCURO = 2;

    private static final String PREFS = "ajustes";
    private static final String CLAVE = "tema";

    private TemaApp() {}

    public static int leer(Context ctx) {
        SharedPreferences p = ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
        int v = p.getInt(CLAVE, OSCURO); // hasta ahora la app era oscura: se respeta por defecto
        return (v == CLARO || v == OSCURO || v == SISTEMA) ? v : OSCURO;
    }

    /** Guarda la elección y la aplica de inmediato (recrea la pantalla). */
    public static void guardar(Context ctx, int tema) {
        ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putInt(CLAVE, tema).apply();
        aplicar(tema);
    }

    public static void aplicarGuardado(Context ctx) {
        aplicar(leer(ctx));
    }

    public static int modoAndroid(int tema) {
        switch (tema) {
            case CLARO: return AppCompatDelegate.MODE_NIGHT_NO;
            case OSCURO: return AppCompatDelegate.MODE_NIGHT_YES;
            default: return AppCompatDelegate.MODE_NIGHT_FOLLOW_SYSTEM;
        }
    }

    private static void aplicar(int tema) {
        AppCompatDelegate.setDefaultNightMode(modoAndroid(tema));
    }
}
