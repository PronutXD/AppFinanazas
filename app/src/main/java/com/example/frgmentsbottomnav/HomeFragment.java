package com.example.frgmentsbottomnav;

import com.example.frgmentsbottomnav.ui.Paleta;
import android.content.Context;
import android.graphics.Color;
import android.os.Bundle;

import androidx.fragment.app.Fragment;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import com.example.frgmentsbottomnav.Modelo.Compromiso;
import com.example.frgmentsbottomnav.Modelo.Deuda;
import com.example.frgmentsbottomnav.Modelo.Pago;
import com.example.frgmentsbottomnav.Modelo.PerfilConfig;
import com.example.frgmentsbottomnav.datos.DatosFinancieros;
import com.example.frgmentsbottomnav.datos.Repositorio;
import com.example.frgmentsbottomnav.ui.DialogosPago;
import com.example.frgmentsbottomnav.ui.Sombras;
import com.example.frgmentsbottomnav.ui.TextosDeuda;
import com.example.frgmentsbottomnav.util.EstadoDeuda;
import com.example.frgmentsbottomnav.util.ResumenAhorro;
import com.google.android.material.button.MaterialButton;
import com.github.mikephil.charting.charts.PieChart;
import com.github.mikephil.charting.data.PieData;
import com.github.mikephil.charting.data.PieDataSet;
import com.github.mikephil.charting.data.PieEntry;
import com.github.mikephil.charting.formatter.PercentFormatter;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public class HomeFragment extends Fragment {

    private static final String ARG_PARAM1 = "param1";
    private static final String ARG_PARAM2 = "param2";

    private String mParam1;
    private String mParam2;

    private TextView txtBalanceMonto;
    private TextView txtIngresosMonto;
    private TextView txtGastosMonto;
    private TextView txtFechaRango, txtAhorroMes;
    private PieChart pieChart;
    private LinearLayout contenedorLista;
    private LinearLayout seccionPorConfirmar;
    private LinearLayout contenedorPorConfirmar;

    public HomeFragment() {
    }

    public static HomeFragment newInstance(String param1, String param2) {
        HomeFragment fragment = new HomeFragment();
        Bundle args = new Bundle();
        args.putString(ARG_PARAM1, param1);
        args.putString(ARG_PARAM2, param2);
        fragment.setArguments(args);
        return fragment;
    }

    @Override
    public void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if (getArguments() != null) {
            mParam1 = getArguments().getString(ARG_PARAM1);
            mParam2 = getArguments().getString(ARG_PARAM2);
        }
    }

    @Override
    public View onCreateView(LayoutInflater inflater, ViewGroup container,
                             Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_home, container, false);

        txtBalanceMonto = view.findViewById(R.id.txtBalanceMonto);
        txtFechaRango = view.findViewById(R.id.txtFechaRango);
        txtAhorroMes = view.findViewById(R.id.txtAhorroMes);
        txtIngresosMonto = view.findViewById(R.id.txtIngresosMonto);
        txtGastosMonto = view.findViewById(R.id.txtGastosMonto);
        pieChart = view.findViewById(R.id.chartDesgloseGastos);
        contenedorLista = view.findViewById(R.id.contenedorListaTransferencias);
        seccionPorConfirmar = view.findViewById(R.id.seccionPorConfirmar);
        contenedorPorConfirmar = view.findViewById(R.id.contenedorPorConfirmar);

        configurarEstiloPieChart();

        return view;
    }

    @Override
    public void onResume() {
        super.onResume();
        cargarYProcesarDatosFinancieros();
    }

    private void configurarEstiloPieChart() {
        if (pieChart == null) return;

        pieChart.setUsePercentValues(true);
        pieChart.setDrawHoleEnabled(true);
        pieChart.setHoleColor(Color.TRANSPARENT);
        pieChart.setCenterText("Tu ingreso\ndel mes");
        pieChart.setCenterTextColor(Paleta.texto(requireContext()));
        pieChart.setCenterTextSize(14f);
        pieChart.getDescription().setEnabled(false);
        pieChart.setDrawEntryLabels(false);

        pieChart.getLegend().setTextColor(Paleta.textoSuave(requireContext()));
        pieChart.getLegend().setWordWrapEnabled(true);
    }

    private void cargarYProcesarDatosFinancieros() {
        Context context = getContext();
        if (context == null) return;

        // La lectura se hace en segundo plano; el resultado llega aquí en el hilo principal.
        Repositorio.obtener(context).cargarTodo(datos -> {
            if (!isAdded()) return; // la pantalla ya no está visible
            procesarDatosFinancieros(datos);
        });
    }

    private DatosFinancieros ultimosDatos;

    private void procesarDatosFinancieros(DatosFinancieros datos) {
        ultimosDatos = datos;
        // 1. INGRESOS CONVERSIÓN A MENSUAL ESTRICTA
        double totalIngresoMensual = 0.0;
        if (datos.perfil != null) {
            totalIngresoMensual = calcularIngresoMensual(datos.perfil);
        }

        // 2. COMPROMISOS (GASTOS FIJOS Y SUSCRIPCIONES)
        double sumaGastosFijos = 0.0;
        double sumaSuscripciones = 0.0;
        List<Compromiso> listaCompromisos = datos.compromisos;
        for (Compromiso c : listaCompromisos) {
            if (c.getTipo() != null && c.getTipo().equalsIgnoreCase("Suscripción")) {
                sumaSuscripciones += c.getMonto();
            } else {
                sumaGastosFijos += c.getMonto();
            }
        }

        // 3. DEUDAS: lo ya pagado este mes + lo que falta de las cuotas que vencen este mes.
        // Las cuotas atrasadas no se suman aquí: se avisan aparte en "Pagos por confirmar".
        long ahora = System.currentTimeMillis();
        double sumaDeudas = 0.0;
        List<Deuda> listaDeudas = datos.deudas;
        List<EstadoDeuda> estados = new ArrayList<>();
        for (Deuda d : listaDeudas) {
            EstadoDeuda estado = EstadoDeuda.de(d, datos.pagosDe(d.getId()), ahora);
            estados.add(estado);
            sumaDeudas += estado.gastoDelMes();
        }

        double totalGastos = sumaGastosFijos + sumaSuscripciones + sumaDeudas;

        // 4. AHORRO DEL MES: aportes menos retiros de todas las metas (una sola bolsa).
        // Si en el mes se retiró más de lo aportado, ese dinero vuelve a estar disponible.
        double ahorroMes = ResumenAhorro.neto(datos.ahorros, ResumenAhorro.inicioDeMes(ahora), Long.MAX_VALUE);
        double balanceSobrante = totalIngresoMensual - totalGastos - ahorroMes;
        mostrarRangoDelMes(ahora);

        if (txtBalanceMonto != null) {
            txtBalanceMonto.setText(String.format(Locale.US, "$ %,.2f", balanceSobrante));
        }
        if (txtIngresosMonto != null) {
            txtIngresosMonto.setText(String.format(Locale.US, "$ %,.2f", totalIngresoMensual));
        }
        if (txtGastosMonto != null) {
            txtGastosMonto.setText(String.format(Locale.US, "$ %,.2f", totalGastos));
        }

        if (txtAhorroMes != null) {
            txtAhorroMes.setText((ahorroMes < 0 ? "Retirado de ahorros este mes: $ " : "Ahorrado este mes: $ ")
                    + String.format(Locale.US, "%,.2f", Math.abs(ahorroMes)));
            // Texto blanco con sombra sólida desplazada (verde / rojo), sin desenfoque
            txtAhorroMes.setShadowLayer(0.01f, 3f, 3f, Color.parseColor(ahorroMes < 0 ? "#FF453A" : "#1E7B3A"));
        }

        actualizarGraficaPorcentajes(sumaGastosFijos, sumaDeudas, sumaSuscripciones, Math.max(0.0, ahorroMes), balanceSobrante);
        renderizarPorConfirmar(listaDeudas, estados);
        renderizarListaCombinada(listaCompromisos, listaDeudas, estados);
        agregarFilaAhorro(datos, ahora);
    }

    /** Una tarjeta con el ahorro del mes (suma de todas las metas) y, abajo, a qué metas fue. */
    private void agregarFilaAhorro(DatosFinancieros datos, long ahora) {
        Context context = getContext();
        if (contenedorLista == null || context == null || datos.ahorros == null) return;

        long inicioMes = ResumenAhorro.inicioDeMes(ahora);
        double total = ResumenAhorro.neto(datos.ahorros, inicioMes, Long.MAX_VALUE);
        if (Math.abs(total) < 0.005) return;

        // Cuántas metas tuvieron movimiento este mes (sin listarlas: se saturaba con muchas metas)
        int metasConMovimiento = 0;
        for (com.example.frgmentsbottomnav.Modelo.Meta meta : datos.metas) {
            double neto = ResumenAhorro.neto(movimientosDe(datos, meta.getId()), inicioMes, Long.MAX_VALUE);
            if (Math.abs(neto) >= 0.005) metasConMovimiento++;
        }

        View item = LayoutInflater.from(context).inflate(R.layout.item_compromiso, contenedorLista, false);
        int color = (total < 0 ? Paleta.rojoTexto(requireContext()) : Paleta.verdeTexto(requireContext()));
        ((TextView) item.findViewById(R.id.txtNombreCompromiso)).setText(total < 0 ? "Retiros de ahorro" : "Ahorro");
        TextView tipo = item.findViewById(R.id.txtTipoCompromiso);
        tipo.setText(metasConMovimiento <= 1 ? "Este mes" : "Este mes · " + metasConMovimiento + " metas");
        tipo.setTextColor(Color.parseColor("#8E8E93"));
        TextView monto = item.findViewById(R.id.txtMontoCompromiso);
        monto.setText(String.format(Locale.US, "%s$ %,.2f", total < 0 ? "+" : "-", Math.abs(total)));
        monto.setTextColor(color);
        TextView inicial = item.findViewById(R.id.txtInicialIcono);
        inicial.setText("A");
        inicial.setTextColor(color);

        Sombras.aplicar(item, Color.parseColor(total < 0 ? "#961919" : "#1E7B3A"));
        contenedorLista.addView(item);
    }

    private static List<com.example.frgmentsbottomnav.Modelo.MovimientoAhorro> movimientosDe(
            DatosFinancieros datos, long metaId) {
        List<com.example.frgmentsbottomnav.Modelo.MovimientoAhorro> r = new ArrayList<>();
        for (com.example.frgmentsbottomnav.Modelo.MovimientoAhorro m : datos.ahorros) {
            if (m.getMetaId() == metaId) r.add(m);
        }
        return r;
    }

    private double calcularIngresoMensual(PerfilConfig perfil) {
        double monto = perfil.getMontoIngreso();
        String frecuencia = perfil.getFrecuenciaPago();

        if (frecuencia == null) return monto;

        String freqLower = frecuencia.toLowerCase().trim();

        if (freqLower.contains("semanal")) {
            return monto * 52.0 / 12.0;
        } else if (freqLower.contains("quincenal")) {
            return monto * 2.0; // quincenal = 24 pagos al año
        } else if (freqLower.contains("anual")) {
            return monto / 12.0;
        } else {
            return monto; // Mensual por defecto
        }
    }

    /** Muestra el mes en curso: "1 dic - 31 dic 2026 · quedan 12 días". */
    private void mostrarRangoDelMes(long ahora) {
        if (txtFechaRango == null) return;
        java.util.Calendar c = java.util.Calendar.getInstance();
        c.setTimeInMillis(ahora);
        int hoy = c.get(java.util.Calendar.DAY_OF_MONTH);
        int ultimo = c.getActualMaximum(java.util.Calendar.DAY_OF_MONTH);
        String abrev = new java.text.SimpleDateFormat("MMM yyyy", new Locale("es", "ES"))
                .format(c.getTime()).replace(".", "");
        int espacio = abrev.lastIndexOf(' ');
        String mes = abrev.substring(0, espacio);
        String anio = abrev.substring(espacio + 1);
        int quedan = ultimo - hoy;
        String resto = quedan == 0 ? "último día del mes" : quedan == 1 ? "queda 1 día" : "quedan " + quedan + " días";
        txtFechaRango.setText("1 " + mes + " - " + ultimo + " " + mes + " " + anio + " · " + resto);
    }

    private void actualizarGraficaPorcentajes(double gastosFijos, double deudas, double suscripciones,
                                              double ahorro, double sobrante) {
        if (pieChart == null) return;

        List<PieEntry> entradas = new ArrayList<>();
        List<Integer> colores = new ArrayList<>();

        if (gastosFijos > 0) {
            entradas.add(new PieEntry((float) gastosFijos, "Gastos Fijos"));
            colores.add(Paleta.azul(requireContext())); // Azul para Fijos
        }
        if (suscripciones > 0) {
            entradas.add(new PieEntry((float) suscripciones, "Suscripciones"));
            colores.add(Paleta.amarillo(requireContext())); // Amarillo para Suscripciones
        }
        if (deudas > 0) {
            entradas.add(new PieEntry((float) deudas, "Deudas"));
            colores.add(Paleta.rojoTexto(requireContext())); // Rojo para Deudas
        }
        if (ahorro > 0) {
            entradas.add(new PieEntry((float) ahorro, "Ahorro"));
            colores.add(Color.parseColor("#1E7B3A")); // Verde oscuro para Ahorro (el Sobrante es verde claro)
        }
        if (sobrante > 0) {
            entradas.add(new PieEntry((float) sobrante, "Sobrante"));
            colores.add(Paleta.verdeTexto(requireContext())); // Verde para Sobrante
        }

        if (entradas.isEmpty()) {
            pieChart.clear();
            return;
        }

        PieDataSet dataSet = new PieDataSet(entradas, "");
        dataSet.setColors(colores);
        dataSet.setValueTextColor(Color.WHITE);
        dataSet.setValueTextSize(11f);
        dataSet.setValueFormatter(new PercentFormatter(pieChart));

        PieData data = new PieData(dataSet);
        pieChart.setData(data);
        pieChart.invalidate();
    }

    private void renderizarListaCombinada(List<Compromiso> compromisos, List<Deuda> deudas,
                                          List<EstadoDeuda> estados) {
        if (contenedorLista == null) return;

        contenedorLista.removeAllViews();

        Context context = getContext();
        if (context == null) return;

        LayoutInflater inflater = LayoutInflater.from(context);

        // A) RENDERIZAR COMPROMISOS
        for (Compromiso c : compromisos) {
            View itemView = inflater.inflate(R.layout.item_compromiso, contenedorLista, false);

            TextView txtNombre = itemView.findViewById(R.id.txtNombreCompromiso);
            TextView txtTipo = itemView.findViewById(R.id.txtTipoCompromiso);
            TextView txtMonto = itemView.findViewById(R.id.txtMontoCompromiso);
            TextView txtInicial = itemView.findViewById(R.id.txtInicialIcono);

            String nombre = c.getNombre() != null ? c.getNombre() : "Compromiso";
            String tipo = c.getTipo() != null ? c.getTipo() : "Gasto Fijo";
            double monto = c.getMonto();

            txtNombre.setText(nombre);
            txtMonto.setText(String.format(Locale.US, "-$ %,.2f", monto));

            if (!nombre.trim().isEmpty()) {
                txtInicial.setText(nombre.trim().substring(0, 1).toUpperCase());
            }

            if (tipo.equalsIgnoreCase("Suscripción")) {
                txtTipo.setText("Suscripción • Mensual");
                txtMonto.setTextColor(Paleta.amarillo(requireContext()));
                txtInicial.setTextColor(Paleta.amarillo(requireContext()));
                Sombras.aplicar(itemView, Paleta.amarillo(requireContext()));
            } else {
                txtTipo.setText("Gasto Fijo • Mensual");
                txtMonto.setTextColor(Paleta.azul(requireContext()));
                txtInicial.setTextColor(Paleta.azul(requireContext()));
                Sombras.aplicar(itemView, Paleta.azul(requireContext()));
            }

            contenedorLista.addView(itemView);
        }

        // B) RENDERIZAR DEUDAS (lo que representan este mes)
        long ahora = System.currentTimeMillis();
        for (int i = 0; i < deudas.size(); i++) {
            Deuda d = deudas.get(i);
            EstadoDeuda estado = estados.get(i);
            View itemView = inflater.inflate(R.layout.item_transferencia, contenedorLista, false);

            TextView txtNombre = itemView.findViewById(R.id.txtNombreTransferencia);
            TextView txtDetalle = itemView.findViewById(R.id.txtDetalleFecha);
            TextView txtMonto = itemView.findViewById(R.id.txtMontoTransferencia);
            TextView txtInicial = itemView.findViewById(R.id.txtInicialIcono);

            String nombre = d.getNombre() != null ? d.getNombre() : "Deuda";
            double gastoDelMes = estado.gastoDelMes();

            txtNombre.setText(nombre);
            txtDetalle.setText(TextosDeuda.descripcion(d, estado, ahora));
            txtMonto.setText(String.format(Locale.US, "-$ %,.2f", gastoDelMes));

            // Rojo (como los demás gastos); gris si este mes no hay nada que pagar
            int color = gastoDelMes > 0 ? Paleta.rojoTexto(requireContext()) : Color.parseColor("#8E8E93");
            txtMonto.setTextColor(color);
            txtInicial.setTextColor(color);
            // Misma sombra que en la pestaña Deudas; gris si este mes no se cobra nada
            Sombras.aplicar(itemView, gastoDelMes > 0 ? Color.parseColor("#961919") : Color.parseColor("#8E8E93"));

            if (!nombre.trim().isEmpty()) {
                txtInicial.setText(nombre.trim().substring(0, 1).toUpperCase());
            }

            contenedorLista.addView(itemView);
        }
    }

    // ------------------------------------------------------------------
    // Pagos por confirmar
    // ------------------------------------------------------------------

    private void renderizarPorConfirmar(List<Deuda> deudas, List<EstadoDeuda> estados) {
        if (contenedorPorConfirmar == null || seccionPorConfirmar == null) return;
        contenedorPorConfirmar.removeAllViews();

        Context context = getContext();
        if (context == null) return;
        LayoutInflater inflater = LayoutInflater.from(context);

        int filas = 0;
        for (int i = 0; i < deudas.size(); i++) {
            Deuda d = deudas.get(i);
            EstadoDeuda estado = estados.get(i);

            // Las atrasadas van en una sola fila por deuda (se confirman de la más antigua a la más nueva)
            List<EstadoDeuda.Cuota> atrasadas = estado.atrasadas();
            if (!atrasadas.isEmpty()) {
                agregarFilaPendiente(inflater, d, atrasadas.get(0), atrasadas.size(), estado.totalAtrasado());
                filas++;
            }
            for (EstadoDeuda.Cuota cuota : estado.delMes()) {
                agregarFilaPendiente(inflater, d, cuota, 0, 0.0);
                filas++;
            }
        }
        seccionPorConfirmar.setVisibility(filas > 0 ? View.VISIBLE : View.GONE);
    }

    private void agregarFilaPendiente(LayoutInflater inflater, Deuda d, EstadoDeuda.Cuota cuota,
                                      int nAtrasadas, double totalAtrasado) {
        View fila = inflater.inflate(R.layout.item_pago_pendiente, contenedorPorConfirmar, false);

        TextView txtNombre = fila.findViewById(R.id.txtPendNombre);
        TextView txtMonto = fila.findViewById(R.id.txtPendMonto);
        TextView txtDetalle = fila.findViewById(R.id.txtPendDetalle);
        MaterialButton btnEditar = fila.findViewById(R.id.btnPendEditar);
        MaterialButton btnConfirmar = fila.findViewById(R.id.btnPendConfirmar);

        String nombre = d.getNombre() != null ? d.getNombre() : "Deuda";
        String prefijo = d.esPagoUnico() ? "Pago único • " : "";

        txtNombre.setText(nombre);
        txtMonto.setText(TextosDeuda.dinero(cuota.montoPendiente));

        if (nAtrasadas > 0) {
            String que = d.esPagoUnico() ? "Pago atrasado"
                    : nAtrasadas + (nAtrasadas == 1 ? " cuota atrasada" : " cuotas atrasadas");
            txtDetalle.setText("⚠️ " + que + " • total " + TextosDeuda.dinero(totalAtrasado)
                    + " • la más antigua venció " + TextosDeuda.fecha(cuota.fechaVencimiento));
            txtDetalle.setTextColor(Paleta.rojoTexto(requireContext()));
        } else {
            txtDetalle.setText(prefijo + "Vence " + TextosDeuda.fecha(cuota.fechaVencimiento)
                    + (cuota.esParcial() ? " • falta parte del pago" : ""));
        }

        btnConfirmar.setOnClickListener(v -> registrarPago(d, cuota.montoPendiente, System.currentTimeMillis()));
        btnEditar.setOnClickListener(v -> DialogosPago.mostrar(
                requireContext(), "Pago de " + nombre, cuota.montoPendiente, System.currentTimeMillis(),
                "Guardar", (monto, fecha) -> registrarPago(d, monto, fecha), null));

        contenedorPorConfirmar.addView(fila);
    }

    private void registrarPago(Deuda d, double monto, long fechaMillis) {
        Context context = getContext();
        if (context == null) return;
        Pago nuevo = new Pago(d.getId(), monto, fechaMillis);
        if (ultimosDatos != null) {
            com.example.frgmentsbottomnav.notif.AvisosInmediatos.alRegistrarPago(
                    context, d, ultimosDatos.pagosDe(d.getId()), nuevo);
        }
        Repositorio.obtener(context).insertarPago(nuevo);
        Toast.makeText(context, "Pago registrado", Toast.LENGTH_SHORT).show();
        // La lectura se encola después del guardado, así que ya incluye este pago
        cargarYProcesarDatosFinancieros();
    }
}
