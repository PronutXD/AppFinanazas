package com.example.frgmentsbottomnav;

import android.content.Context;
import android.content.SharedPreferences;
import android.graphics.Color;
import android.os.Bundle;

import androidx.fragment.app.Fragment;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.TextView;

import com.example.frgmentsbottomnav.Modelo.Compromiso;
import com.example.frgmentsbottomnav.Modelo.Deuda;
import com.example.frgmentsbottomnav.Modelo.PerfilConfig;
import com.example.frgmentsbottomnav.util.CalculoDeuda;
import com.github.mikephil.charting.charts.PieChart;
import com.github.mikephil.charting.data.PieData;
import com.github.mikephil.charting.data.PieDataSet;
import com.github.mikephil.charting.data.PieEntry;
import com.github.mikephil.charting.formatter.PercentFormatter;
import com.google.gson.Gson;
import com.google.gson.reflect.TypeToken;

import java.lang.reflect.Type;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public class HomeFragment extends Fragment {

    private static final String PREFS_PERFIL = "mis_perfil_prefs";
    private static final String KEY_PERFIL_CONFIG = "perfil_config_json";
    private static final String KEY_LISTA_COMPROMISOS = "lista_compromisos_json";

    private static final String PREFS_DEUDAS = "mis_deudas_prefs";
    private static final String KEY_LISTA_DEUDAS = "lista_deudas_json";

    private static final String ARG_PARAM1 = "param1";
    private static final String ARG_PARAM2 = "param2";

    private String mParam1;
    private String mParam2;

    private TextView txtBalanceMonto;
    private TextView txtIngresosMonto;
    private TextView txtGastosMonto;
    private PieChart pieChart;
    private LinearLayout contenedorLista;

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
        txtIngresosMonto = view.findViewById(R.id.txtIngresosMonto);
        txtGastosMonto = view.findViewById(R.id.txtGastosMonto);
        pieChart = view.findViewById(R.id.chartDesgloseGastos);
        contenedorLista = view.findViewById(R.id.contenedorListaTransferencias);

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
        pieChart.setCenterText("Desglose de\ngastos");
        pieChart.setCenterTextColor(Color.parseColor("#F2F2F7"));
        pieChart.setCenterTextSize(14f);
        pieChart.getDescription().setEnabled(false);
        pieChart.setDrawEntryLabels(false);

        pieChart.getLegend().setTextColor(Color.parseColor("#D1D1D6"));
        pieChart.getLegend().setWordWrapEnabled(true);
    }

    private void cargarYProcesarDatosFinancieros() {
        Context context = getContext();
        if (context == null) return;

        Gson gson = new Gson();

        // 1. INGRESOS CONVERSIÓN A MENSUAL ESTRICTA
        SharedPreferences prefsPerfil = context.getSharedPreferences(PREFS_PERFIL, Context.MODE_PRIVATE);
        double totalIngresoMensual = 0.0;
        String jsonPerfil = prefsPerfil.getString(KEY_PERFIL_CONFIG, null);

        if (jsonPerfil != null) {
            PerfilConfig perfil = gson.fromJson(jsonPerfil, PerfilConfig.class);
            if (perfil != null) {
                totalIngresoMensual = calcularIngresoMensual(perfil);
            }
        }

        // 2. COMPROMISOS (GASTOS FIJOS Y SUSCRIPCIONES)
        double sumaGastosFijos = 0.0;
        double sumaSuscripciones = 0.0;
        List<Compromiso> listaCompromisos = new ArrayList<>();

        String jsonCompromisos = prefsPerfil.getString(KEY_LISTA_COMPROMISOS, null);
        if (jsonCompromisos != null) {
            Type typeCompromiso = new TypeToken<ArrayList<Compromiso>>() {}.getType();
            List<Compromiso> cargados = gson.fromJson(jsonCompromisos, typeCompromiso);
            if (cargados != null) {
                listaCompromisos = cargados;
                for (Compromiso c : listaCompromisos) {
                    if (c.getTipo() != null && c.getTipo().equalsIgnoreCase("Suscripción")) {
                        sumaSuscripciones += c.getMonto();
                    } else {
                        sumaGastosFijos += c.getMonto();
                    }
                }
            }
        }

        // 3. DEUDAS (LEE Y RESTA ÚNICAMENTE LA CUOTA MENSUAL)
        SharedPreferences prefsDeudas = context.getSharedPreferences(PREFS_DEUDAS, Context.MODE_PRIVATE);
        double sumaDeudas = 0.0;
        List<Deuda> listaDeudas = new ArrayList<>();

        String jsonDeudas = prefsDeudas.getString(KEY_LISTA_DEUDAS, null);
        if (jsonDeudas != null) {
            Type typeDeuda = new TypeToken<ArrayList<Deuda>>() {}.getType();
            List<Deuda> cargadas = gson.fromJson(jsonDeudas, typeDeuda);
            if (cargadas != null) {
                listaDeudas = cargadas;
                for (Deuda d : listaDeudas) {
                    sumaDeudas += CalculoDeuda.cuotaVigente(d);
                }
            }
        }

        double totalGastos = sumaGastosFijos + sumaSuscripciones + sumaDeudas;
        double balanceSobrante = totalIngresoMensual - totalGastos;

        if (txtBalanceMonto != null) {
            txtBalanceMonto.setText(String.format(Locale.US, "$ %,.2f", balanceSobrante));
        }
        if (txtIngresosMonto != null) {
            txtIngresosMonto.setText(String.format(Locale.US, "$ %,.2f", totalIngresoMensual));
        }
        if (txtGastosMonto != null) {
            txtGastosMonto.setText(String.format(Locale.US, "$ %,.2f", totalGastos));
        }

        actualizarGraficaPorcentajes(sumaGastosFijos, sumaDeudas, sumaSuscripciones, balanceSobrante);
        renderizarListaCombinada(listaCompromisos, listaDeudas);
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

    private void actualizarGraficaPorcentajes(double gastosFijos, double deudas, double suscripciones, double sobrante) {
        if (pieChart == null) return;

        List<PieEntry> entradas = new ArrayList<>();
        List<Integer> colores = new ArrayList<>();

        if (gastosFijos > 0) {
            entradas.add(new PieEntry((float) gastosFijos, "Gastos Fijos"));
            colores.add(Color.parseColor("#0A84FF")); // Azul para Fijos
        }
        if (suscripciones > 0) {
            entradas.add(new PieEntry((float) suscripciones, "Suscripciones"));
            colores.add(Color.parseColor("#FFCC00")); // Amarillo para Suscripciones
        }
        if (deudas > 0) {
            entradas.add(new PieEntry((float) deudas, "Deudas"));
            colores.add(Color.parseColor("#FF453A")); // Rojo para Deudas
        }
        if (sobrante > 0) {
            entradas.add(new PieEntry((float) sobrante, "Sobrante"));
            colores.add(Color.parseColor("#30D158")); // Verde para Sobrante
        }

        if (entradas.isEmpty()) {
            pieChart.clear();
            return;
        }

        PieDataSet dataSet = new PieDataSet(entradas, "");
        dataSet.setColors(colores);
        dataSet.setValueTextColor(Color.parseColor("#F2F2F7"));
        dataSet.setValueTextSize(11f);
        dataSet.setValueFormatter(new PercentFormatter(pieChart));

        PieData data = new PieData(dataSet);
        pieChart.setData(data);
        pieChart.invalidate();
    }

    private void renderizarListaCombinada(List<Compromiso> compromisos, List<Deuda> deudas) {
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
                txtMonto.setTextColor(Color.parseColor("#FFCC00"));
                txtInicial.setTextColor(Color.parseColor("#FFCC00"));
            } else {
                txtTipo.setText("Gasto Fijo • Mensual");
                txtMonto.setTextColor(Color.parseColor("#0A84FF"));
                txtInicial.setTextColor(Color.parseColor("#0A84FF"));
            }

            contenedorLista.addView(itemView);
        }

        // B) RENDERIZAR DEUDAS
        for (Deuda d : deudas) {
            View itemView = inflater.inflate(R.layout.item_transferencia, contenedorLista, false);

            TextView txtNombre = itemView.findViewById(R.id.txtNombreTransferencia);
            TextView txtDetalle = itemView.findViewById(R.id.txtDetalleFecha);
            TextView txtMonto = itemView.findViewById(R.id.txtMontoTransferencia);
            TextView txtInicial = itemView.findViewById(R.id.txtInicialIcono);

            String nombre = d.getNombre() != null ? d.getNombre() : "Deuda";
            String tipoDeuda = d.getTipoDeuda() != null ? d.getTipoDeuda() : "Deuda";

            double cuotaMonto = CalculoDeuda.cuotaVigente(d);

            txtNombre.setText(nombre);
            txtMonto.setTextColor(Color.parseColor("#FF453A"));
            txtInicial.setTextColor(Color.parseColor("#FF453A"));

            if (d.esPagoUnico()) {
                long venc = CalculoDeuda.fechaVencimiento(d);
                String fechaTxt = venc == Long.MAX_VALUE ? "" : " • vence "
                        + new SimpleDateFormat("dd/MM/yyyy", Locale.getDefault()).format(new Date(venc));
                txtDetalle.setText("Deuda " + tipoDeuda + " • Pago único" + fechaTxt);
                if (cuotaMonto > 0) {
                    txtMonto.setText(String.format(Locale.US, "-$ %,.2f", cuotaMonto));
                } else if (System.currentTimeMillis() < venc) {
                    // Aún no vence: se muestra el monto pendiente, pero no resta del balance
                    txtMonto.setText(String.format(Locale.US, "$ %,.2f", CalculoDeuda.parsearMonto(d.getMontoTotal())));
                    txtMonto.setTextColor(Color.parseColor("#8E8E93"));
                } else {
                    txtMonto.setText(String.format(Locale.US, "-$ %,.2f", 0.0));
                }
            } else {
                txtDetalle.setText("Deuda " + tipoDeuda + " • " + d.getTiempoPlazo() + " " + d.getUnidadTiempo());
                txtMonto.setText(String.format(Locale.US, "-$ %,.2f", cuotaMonto));
            }

            if (!nombre.trim().isEmpty()) {
                txtInicial.setText(nombre.trim().substring(0, 1).toUpperCase());
            }

            contenedorLista.addView(itemView);
        }
    }
}