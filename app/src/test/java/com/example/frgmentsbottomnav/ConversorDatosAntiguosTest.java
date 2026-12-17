package com.example.frgmentsbottomnav;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import com.example.frgmentsbottomnav.Modelo.Compromiso;
import com.example.frgmentsbottomnav.Modelo.Deuda;
import com.example.frgmentsbottomnav.Modelo.PerfilConfig;
import com.example.frgmentsbottomnav.datos.ConversorDatosAntiguos;

import org.junit.Test;

import java.util.Calendar;
import java.util.List;

/** Comprueba que los datos guardados por versiones anteriores no se pierdan ni se deformen. */
public class ConversorDatosAntiguosTest {

    private static final double DELTA = 0.001;

    // Así guardaba Gson las deudas en SharedPreferences (la más reciente primero)
    private static final String JSON_DEUDAS =
            "[{\"nombre\":\"Moto\",\"montoTotal\":\"450.37\",\"tipoDeuda\":\"Bancaria\","
          + "\"tieneInteres\":true,\"tasaInteresAnual\":12.5,\"tiempoPlazo\":6,"
          + "\"unidadTiempo\":\"Meses\",\"cuotaMensual\":\"80,50\",\"descripcion\":\"Cuota moto\","
          + "\"fechaCreacionMillis\":1765000000000},"
          + "{\"nombre\":\"Amigo\",\"montoTotal\":\"15,000.37\",\"tipoDeuda\":\"Personal\","
          + "\"tieneInteres\":false,\"tasaInteresAnual\":0.0,\"tiempoPlazo\":14,"
          + "\"unidadTiempo\":\"Días\",\"cuotaMensual\":\"15,000.37\",\"descripcion\":\"\","
          + "\"fechaCreacionMillis\":1764000000000,\"modoPago\":\"UNICO\"},"
          + "{\"nombre\":\"Tarjeta de Crédito\",\"montoTotal\":\"4.000,00\",\"tipoDeuda\":\"Bancaria\","
          + "\"tieneInteres\":true,\"tasaInteresAnual\":18.5,\"tiempoPlazo\":12,"
          + "\"unidadTiempo\":\"Meses\",\"cuotaMensual\":\"380,00\","
          + "\"descripcion\":\"Pago mensual de tarjeta principal\",\"fechaCreacionMillis\":1760000000000}]";

    @Test
    public void deudas_montosDeTextoPasanANumero_sinMultiplicarDecimales() {
        List<Deuda> deudas = ConversorDatosAntiguos.deudas(JSON_DEUDAS);

        assertEquals(2, deudas.size()); // la de ejemplo se descarta
        Deuda moto = deudas.get(0);
        assertEquals("Moto", moto.getNombre());
        assertEquals(450.37, moto.getMontoTotal(), DELTA);
        assertEquals(80.50, moto.getCuotaMensual(), DELTA);
        assertEquals("Bancaria", moto.getTipoDeuda());
        assertTrue(moto.isTieneInteres());
        assertEquals(12.5, moto.getTasaInteresAnual(), DELTA);
        assertEquals(6, moto.getTiempoPlazo());
        assertEquals("Meses", moto.getUnidadTiempo());
        assertEquals(1765000000000L, moto.getFechaCreacionMillis());
        assertEquals(0, moto.getId()); // el id lo asigna la base de datos
    }

    @Test
    public void deudas_llevanComoYaPagadoLoQueLaAppSuponia() {
        Calendar c = Calendar.getInstance();
        c.clear();
        c.set(2026, Calendar.MARCH, 10, 12, 0, 0);
        List<Deuda> deudas = ConversorDatosAntiguos.deudas(JSON_DEUDAS, c.getTimeInMillis());

        // Moto: creada ~6 dic 2025, 3 meses cumplidos x 80.50
        assertEquals(241.5, deudas.get(0).getYaPagadoInicial(), DELTA);
        // Amigo: pago único que venció en dic 2025; la app lo daba por pagado
        assertEquals(15000.37, deudas.get(1).getYaPagadoInicial(), DELTA);
    }

    @Test
    public void deudas_conservanElOrdenYElModoDePago() {
        List<Deuda> deudas = ConversorDatosAntiguos.deudas(JSON_DEUDAS);

        assertEquals("Moto", deudas.get(0).getNombre());
        assertEquals("Amigo", deudas.get(1).getNombre());
        assertEquals(15000.37, deudas.get(1).getMontoTotal(), DELTA);
        assertTrue(deudas.get(1).esPagoUnico());
        // Sin modoPago guardado = en cuotas
        assertEquals(Deuda.MODO_CUOTAS, deudas.get(0).getModoPago());
    }

    @Test
    public void deudas_soloSeDescartaLaDeEjemploSiNoFueModificada() {
        String modificada = "[{\"nombre\":\"Tarjeta de Crédito\",\"montoTotal\":\"2.500,00\","
                + "\"tipoDeuda\":\"Bancaria\",\"tieneInteres\":true,\"tasaInteresAnual\":18.5,"
                + "\"tiempoPlazo\":12,\"unidadTiempo\":\"Meses\",\"cuotaMensual\":\"380,00\","
                + "\"descripcion\":\"Pago mensual de tarjeta principal\",\"fechaCreacionMillis\":1}]";
        assertEquals(1, ConversorDatosAntiguos.deudas(modificada).size());
    }

    @Test
    public void deudas_datosVaciosODanadosNoRompen() {
        assertTrue(ConversorDatosAntiguos.deudas(null).isEmpty());
        assertTrue(ConversorDatosAntiguos.deudas("").isEmpty());
        assertTrue(ConversorDatosAntiguos.deudas("[]").isEmpty());
        assertTrue(ConversorDatosAntiguos.deudas("{esto no es json").isEmpty());
    }

    @Test
    public void deudas_camposFaltantesNoRompen() {
        List<Deuda> deudas = ConversorDatosAntiguos.deudas(
                "[{\"nombre\":\"Vieja\",\"tipoDeuda\":\"Personal\"}]");
        assertEquals(1, deudas.size());
        assertEquals(0.0, deudas.get(0).getMontoTotal(), DELTA);
        assertEquals(0.0, deudas.get(0).getCuotaMensual(), DELTA);
    }

    @Test
    public void compromisos_seConservan() {
        List<Compromiso> lista = ConversorDatosAntiguos.compromisos(
                "[{\"nombre\":\"Netflix\",\"monto\":9.99,\"tipo\":\"Suscripción\"},"
              + "{\"nombre\":\"Renta\",\"monto\":1500.0,\"tipo\":\"Gasto Fijo\"}]");

        assertEquals(2, lista.size());
        assertEquals("Netflix", lista.get(0).getNombre());
        assertEquals(9.99, lista.get(0).getMonto(), DELTA);
        assertEquals("Suscripción", lista.get(0).getTipo());
        assertEquals("Renta", lista.get(1).getNombre());
        assertEquals(0, lista.get(1).getId());
    }

    @Test
    public void compromisos_datosVaciosODanadosNoRompen() {
        assertTrue(ConversorDatosAntiguos.compromisos(null).isEmpty());
        assertTrue(ConversorDatosAntiguos.compromisos("basura").isEmpty());
    }

    @Test
    public void perfil_seConserva() {
        PerfilConfig p = ConversorDatosAntiguos.perfil(
                "{\"montoIngreso\":8500.5,\"frecuenciaPago\":\"Quincenal\"}");

        assertNotNull(p);
        assertEquals(8500.5, p.getMontoIngreso(), DELTA);
        assertEquals("Quincenal", p.getFrecuenciaPago());
        assertEquals(PerfilConfig.ID_UNICO, p.getId());
    }

    @Test
    public void perfil_sinDatosDevuelveNull() {
        assertNull(ConversorDatosAntiguos.perfil(null));
        assertNull(ConversorDatosAntiguos.perfil(""));
        assertNull(ConversorDatosAntiguos.perfil("basura"));
    }
}
