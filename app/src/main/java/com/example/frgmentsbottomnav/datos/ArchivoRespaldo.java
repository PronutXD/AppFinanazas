package com.example.frgmentsbottomnav.datos;

import android.content.Context;
import android.content.SharedPreferences;
import android.net.Uri;

import com.example.frgmentsbottomnav.util.Respaldo;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;

/**
 * Lee y escribe el archivo de respaldo en el lugar que la persona elija (Drive, el teléfono, etc.)
 * mediante el selector de archivos de Android. No hay que iniciar sesión en nada.
 * Estos métodos son lentos: llamarlos fuera del hilo principal.
 */
public final class ArchivoRespaldo {

    private static final String PREFS = "respaldo";
    private static final String ULTIMO = "ultimoRespaldoMillis";
    /** Tope por si eligen un archivo enorme que no es un respaldo. */
    private static final int MAXIMO_BYTES = 20 * 1024 * 1024;

    private ArchivoRespaldo() {}

    public static void escribir(Context c, Uri destino, Respaldo r) throws IOException {
        try (OutputStream out = c.getContentResolver().openOutputStream(destino, "wt")) {
            if (out == null) throw new IOException("No se pudo abrir el archivo.");
            out.write(r.aJson().getBytes(StandardCharsets.UTF_8));
            out.flush();
        }
        c.getApplicationContext().getSharedPreferences(PREFS, Context.MODE_PRIVATE)
                .edit().putLong(ULTIMO, System.currentTimeMillis()).apply();
    }

    /** Lee el archivo y lo valida; lanza {@link Respaldo.ArchivoInvalido} si no sirve. */
    public static Respaldo leer(Context c, Uri origen) throws IOException, Respaldo.ArchivoInvalido {
        try (InputStream in = c.getContentResolver().openInputStream(origen)) {
            if (in == null) throw new IOException("No se pudo abrir el archivo.");
            ByteArrayOutputStream buffer = new ByteArrayOutputStream();
            byte[] trozo = new byte[8192];
            int n;
            while ((n = in.read(trozo)) != -1) {
                buffer.write(trozo, 0, n);
                if (buffer.size() > MAXIMO_BYTES) {
                    throw new Respaldo.ArchivoInvalido("Ese archivo es demasiado grande para ser un respaldo.");
                }
            }
            return Respaldo.deJson(new String(buffer.toByteArray(), StandardCharsets.UTF_8));
        }
    }

    /** Cuándo se guardó el último respaldo desde este teléfono; 0 si nunca. */
    public static long ultimoRespaldo(Context c) {
        SharedPreferences p = c.getApplicationContext().getSharedPreferences(PREFS, Context.MODE_PRIVATE);
        return p.getLong(ULTIMO, 0L);
    }
}
