package com.example.frgmentsbottomnav.util;

import com.example.frgmentsbottomnav.Modelo.Compromiso;
import com.example.frgmentsbottomnav.Modelo.Deuda;
import com.example.frgmentsbottomnav.Modelo.Meta;
import com.example.frgmentsbottomnav.Modelo.MovimientoAhorro;
import com.example.frgmentsbottomnav.Modelo.Pago;
import com.example.frgmentsbottomnav.Modelo.PerfilConfig;
import com.google.gson.Gson;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.google.gson.JsonSyntaxException;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * Copia completa de los datos de la persona, como archivo de texto (JSON).
 * Lógica pura: se prueba sin Android. Guardar y leer el archivo lo hace quien la use.
 */
public class Respaldo {

    public static final String MARCA = "finanzas-respaldo";
    /** Sube cuando el formato cambia de forma que un archivo nuevo no lo entiende una app vieja. */
    public static final int FORMATO_ACTUAL = 1;

    /** El archivo no sirve; el mensaje se puede mostrar tal cual. */
    public static class ArchivoInvalido extends Exception {
        public ArchivoInvalido(String mensaje) {
            super(mensaje);
        }
    }

    public String marca = MARCA;
    public int formato = FORMATO_ACTUAL;
    public long creadoMillis;
    public PerfilConfig perfil;          // puede ser null (aún sin ingreso)
    public List<Compromiso> compromisos;
    public List<Deuda> deudas;
    public List<Pago> pagos;
    public List<Meta> metas;
    public List<MovimientoAhorro> movimientos;

    public Respaldo() {
    }

    public Respaldo(long creadoMillis, PerfilConfig perfil, List<Compromiso> compromisos,
                    List<Deuda> deudas, List<Pago> pagos, List<Meta> metas,
                    List<MovimientoAhorro> movimientos) {
        this.creadoMillis = creadoMillis;
        this.perfil = perfil;
        this.compromisos = compromisos;
        this.deudas = deudas;
        this.pagos = pagos;
        this.metas = metas;
        this.movimientos = movimientos;
    }

    public String aJson() {
        return new Gson().toJson(this);
    }

    /** Lee y valida. Si algo no cuadra, lanza {@link ArchivoInvalido} y no se toca nada. */
    public static Respaldo deJson(String texto) throws ArchivoInvalido {
        if (texto == null || texto.trim().isEmpty()) {
            throw new ArchivoInvalido("El archivo está vacío.");
        }
        Respaldo r;
        try {
            // Se mira el texto tal cual: si no trae la marca, no es de esta app
            // (al leerlo con Gson la marca tomaría su valor por defecto y pasaría).
            JsonElement raiz = JsonParser.parseString(texto);
            if (!raiz.isJsonObject()) {
                throw new ArchivoInvalido("Ese archivo no es un respaldo de la app.");
            }
            JsonObject obj = raiz.getAsJsonObject();
            if (!obj.has("marca") || !obj.get("marca").isJsonPrimitive()
                    || !MARCA.equals(obj.get("marca").getAsString())
                    || !obj.has("formato")) {
                throw new ArchivoInvalido("Ese archivo no es un respaldo de la app.");
            }
            r = new Gson().fromJson(obj, Respaldo.class);
        } catch (JsonSyntaxException | IllegalStateException | UnsupportedOperationException
                 | NumberFormatException e) {
            throw new ArchivoInvalido("Ese archivo no es un respaldo de la app.");
        }
        if (r == null) {
            throw new ArchivoInvalido("Ese archivo no es un respaldo de la app.");
        }
        if (r.formato < 1 || r.formato > FORMATO_ACTUAL) {
            throw new ArchivoInvalido("Este respaldo viene de una versión más nueva de la app. Actualiza la app e inténtalo de nuevo.");
        }
        r.validar();
        return r;
    }

    private void validar() throws ArchivoInvalido {
        if (compromisos == null || deudas == null || pagos == null || metas == null || movimientos == null) {
            throw new ArchivoInvalido("El respaldo está incompleto.");
        }
        if (perfil != null && !finito(perfil.getMontoIngreso())) {
            throw new ArchivoInvalido("El respaldo tiene un ingreso inválido.");
        }

        Set<Long> idsCompromisos = new HashSet<>();
        for (Compromiso c : compromisos) {
            if (c == null || c.getNombre() == null || c.getTipo() == null || !finito(c.getMonto())
                    || !idsCompromisos.add(c.getId())) {
                throw new ArchivoInvalido("Hay un gasto fijo o suscripción dañado en el respaldo.");
            }
        }

        Set<Long> idsDeudas = new HashSet<>();
        for (Deuda d : deudas) {
            if (d == null || d.getNombre() == null || !finito(d.getMontoTotal()) || !finito(d.getCuotaMensual())
                    || !finito(d.getYaPagadoInicial()) || !finito(d.getTasaInteresAnual())
                    || !idsDeudas.add(d.getId())) {
                throw new ArchivoInvalido("Hay una deuda dañada en el respaldo.");
            }
        }

        Set<Long> idsPagos = new HashSet<>();
        for (Pago p : pagos) {
            if (p == null || !finito(p.getMonto()) || !idsDeudas.contains(p.getDeudaId())
                    || !idsPagos.add(p.getId())) {
                throw new ArchivoInvalido("Hay un pago que no corresponde a ninguna deuda del respaldo.");
            }
        }

        Set<Long> idsMetas = new HashSet<>();
        for (Meta m : metas) {
            if (m == null || m.getNombre() == null || !finito(m.getObjetivo()) || !idsMetas.add(m.getId())) {
                throw new ArchivoInvalido("Hay una meta de ahorro dañada en el respaldo.");
            }
        }

        Set<Long> idsMovimientos = new HashSet<>();
        for (MovimientoAhorro m : movimientos) {
            if (m == null || m.getTipo() == null || !finito(m.getMonto()) || !idsMetas.contains(m.getMetaId())
                    || !idsMovimientos.add(m.getId())) {
                throw new ArchivoInvalido("Hay un movimiento de ahorro que no corresponde a ninguna meta del respaldo.");
            }
        }
    }

    private static boolean finito(double v) {
        return !Double.isNaN(v) && !Double.isInfinite(v);
    }

    /** Resumen corto para mostrar antes de restaurar. */
    public String resumen() {
        return deudas.size() + " deuda(s), " + pagos.size() + " pago(s), "
                + compromisos.size() + " gasto(s) fijo(s) o suscripción(es), "
                + metas.size() + " meta(s) de ahorro y " + movimientos.size() + " movimiento(s) de ahorro"
                + (perfil != null && perfil.getMontoIngreso() > 0 ? ", más tu ingreso." : ".");
    }
}
