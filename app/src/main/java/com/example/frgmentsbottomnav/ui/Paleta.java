package com.example.frgmentsbottomnav.ui;

import android.content.Context;

import androidx.core.content.ContextCompat;

import com.example.frgmentsbottomnav.R;

/** Colores que cambian con el tema (claro / oscuro). Siempre pedirlos con un contexto de pantalla. */
public final class Paleta {

    private Paleta() {}

    private static int c(Context ctx, int id) {
        return ContextCompat.getColor(ctx, id);
    }

    public static int fondo(Context ctx) { return c(ctx, R.color.fondo); }
    public static int tarjeta(Context ctx) { return c(ctx, R.color.tarjeta); }
    public static int dialogo(Context ctx) { return c(ctx, R.color.dialogo); }
    public static int campo(Context ctx) { return c(ctx, R.color.campo); }
    public static int campoBorde(Context ctx) { return c(ctx, R.color.campo_borde); }
    public static int texto(Context ctx) { return c(ctx, R.color.texto); }
    public static int textoSuave(Context ctx) { return c(ctx, R.color.texto_suave); }
    public static int textoTenue(Context ctx) { return c(ctx, R.color.texto_tenue); }
    public static int amarillo(Context ctx) { return c(ctx, R.color.amarillo); }
    public static int azul(Context ctx) { return c(ctx, R.color.azul); }
    public static int verdeTexto(Context ctx) { return c(ctx, R.color.verde_texto); }
    public static int rojoTexto(Context ctx) { return c(ctx, R.color.rojo_texto); }
    public static int rojoSuave(Context ctx) { return c(ctx, R.color.rojo_suave); }
}
