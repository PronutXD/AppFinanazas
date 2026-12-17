package com.example.frgmentsbottomnav.datos;

import com.example.frgmentsbottomnav.Modelo.Compromiso;
import com.example.frgmentsbottomnav.Modelo.Deuda;
import com.example.frgmentsbottomnav.Modelo.PerfilConfig;
import com.example.frgmentsbottomnav.util.CalculoDeuda;
import com.google.gson.Gson;
import com.google.gson.JsonParseException;
import com.google.gson.reflect.TypeToken;

import java.lang.reflect.Type;
import java.util.ArrayList;
import java.util.List;

/**
 * Convierte los datos que las versiones anteriores guardaban como JSON en
 * SharedPreferences al formato nuevo. Java puro (sin Android) para poder probarlo.
 *
 * Las listas se devuelven en el mismo orden en que estaban guardadas
 * (la más reciente primero).
 */
public final class ConversorDatosAntiguos {

    private ConversorDatosAntiguos() {}

    /** Forma antigua de una deuda: los montos eran texto ("450.37", "4.000,00"). */
    static class DeudaAntigua {
        String nombre;
        String montoTotal;
        String tipoDeuda;
        boolean tieneInteres;
        double tasaInteresAnual;
        int tiempoPlazo;
        String unidadTiempo;
        String cuotaMensual;
        String descripcion;
        long fechaCreacionMillis;
        String modoPago; // solo existe si la deuda se guardó con la rama de pago único
    }

    public static List<Deuda> deudas(String json) {
        return deudas(json, System.currentTimeMillis());
    }

    /** {@code ahora} permite probarlo con una fecha fija. */
    public static List<Deuda> deudas(String json, long ahora) {
        List<Deuda> resultado = new ArrayList<>();
        if (json == null || json.trim().isEmpty()) return resultado;

        List<DeudaAntigua> antiguas;
        try {
            Type tipo = new TypeToken<ArrayList<DeudaAntigua>>() {}.getType();
            antiguas = new Gson().fromJson(json, tipo);
        } catch (JsonParseException e) {
            return resultado;
        }
        if (antiguas == null) return resultado;

        for (DeudaAntigua a : antiguas) {
            if (a == null || esDeudaDeEjemplo(a)) continue;

            Deuda d = new Deuda();
            d.setNombre(a.nombre);
            d.setMontoTotal(CalculoDeuda.parsearMonto(a.montoTotal));
            d.setTipoDeuda(a.tipoDeuda);
            d.setTieneInteres(a.tieneInteres);
            d.setTasaInteresAnual(a.tasaInteresAnual);
            d.setTiempoPlazo(a.tiempoPlazo);
            d.setUnidadTiempo(a.unidadTiempo);
            d.setCuotaMensual(CalculoDeuda.parsearMonto(a.cuotaMensual));
            d.setDescripcion(a.descripcion);
            d.setFechaCreacionMillis(a.fechaCreacionMillis);
            d.setModoPago(Deuda.MODO_UNICO.equals(a.modoPago) ? Deuda.MODO_UNICO : Deuda.MODO_CUOTAS);
            // Estas deudas nunca tuvieron historial: se conserva lo que la app daba por pagado.
            d.setYaPagadoInicial(CalculoDeuda.pagadoSupuesto(d, ahora));
            resultado.add(d);
        }
        return resultado;
    }

    public static List<Compromiso> compromisos(String json) {
        List<Compromiso> resultado = new ArrayList<>();
        if (json == null || json.trim().isEmpty()) return resultado;
        try {
            Type tipo = new TypeToken<ArrayList<Compromiso>>() {}.getType();
            List<Compromiso> lista = new Gson().fromJson(json, tipo);
            if (lista != null) {
                for (Compromiso c : lista) {
                    if (c != null) {
                        c.setId(0); // la base de datos asigna el id
                        resultado.add(c);
                    }
                }
            }
        } catch (JsonParseException e) {
            // JSON dañado: no hay nada que rescatar
        }
        return resultado;
    }

    /** Devuelve null si no había ingreso guardado. */
    public static PerfilConfig perfil(String json) {
        if (json == null || json.trim().isEmpty()) return null;
        try {
            PerfilConfig p = new Gson().fromJson(json, PerfilConfig.class);
            if (p != null) p.setId(PerfilConfig.ID_UNICO);
            return p;
        } catch (JsonParseException e) {
            return null;
        }
    }

    /**
     * Las primeras versiones sembraban estas 2 deudas de ejemplo en el primer arranque.
     * Solo se descartan si siguen idénticas a como se sembraron.
     */
    static boolean esDeudaDeEjemplo(DeudaAntigua a) {
        boolean tarjeta = "Tarjeta de Crédito".equals(a.nombre)
                && "4.000,00".equals(a.montoTotal)
                && "380,00".equals(a.cuotaMensual)
                && "Pago mensual de tarjeta principal".equals(a.descripcion);
        boolean prestamo = "Préstamo Familiar".equals(a.nombre)
                && "3.800,00".equals(a.montoTotal)
                && "633,33".equals(a.cuotaMensual)
                && "Préstamo para reparación de vehículo".equals(a.descripcion);
        return tarjeta || prestamo;
    }
}
