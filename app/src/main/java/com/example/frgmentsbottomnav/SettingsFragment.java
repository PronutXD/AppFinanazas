package com.example.frgmentsbottomnav;

import android.app.AlertDialog;
import android.content.Context;
import android.content.SharedPreferences;
import android.graphics.Color;
import android.graphics.drawable.ColorDrawable;
import android.os.Bundle;

import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.ImageButton;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import com.example.frgmentsbottomnav.Modelo.Deuda;
import com.example.frgmentsbottomnav.controller.DeudaAdapter;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.floatingactionbutton.FloatingActionButton;
import com.google.android.material.switchmaterial.SwitchMaterial;
import com.google.android.material.textfield.TextInputEditText;
import com.google.android.material.textfield.TextInputLayout;
import com.google.gson.Gson;
import com.google.gson.reflect.TypeToken;

import java.lang.reflect.Type;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.List;
import java.util.Locale;

public class SettingsFragment extends Fragment {

    private static final String ARG_PARAM1 = "param1";
    private static final String ARG_PARAM2 = "param2";

    private static final String PREFS_NAME = "mis_deudas_prefs";
    private static final String KEY_LISTA_DEUDAS = "lista_deudas_json";

    private String mParam1;
    private String mParam2;

    private RecyclerView rvDeudas;
    private DeudaAdapter adaptador;
    private List<Deuda> listaDeudas;

    public SettingsFragment() {
    }

    public static SettingsFragment newInstance(String param1, String param2) {
        SettingsFragment fragment = new SettingsFragment();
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
        View view = inflater.inflate(R.layout.fragment_settings, container, false);

        cargarDeudasGuardadas();

        rvDeudas = view.findViewById(R.id.rvDeudas);
        if (rvDeudas != null) {
            rvDeudas.setLayoutManager(new LinearLayoutManager(getContext()));
            adaptador = new DeudaAdapter(listaDeudas);
            rvDeudas.setAdapter(adaptador);

            adaptador.setOnItemClickListener(position -> mostrarOpcionesDeuda(position));
        }

        FloatingActionButton fabAgregar = view.findViewById(R.id.fabAgregarDeuda);
        if (fabAgregar != null) {
            fabAgregar.setOnClickListener(v -> mostrarDialogoFormulario(-1));
        }

        return view;
    }

    private void cargarDeudasGuardadas() {
        if (getContext() == null) return;
        SharedPreferences sharedPreferences = getContext().getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
        String json = sharedPreferences.getString(KEY_LISTA_DEUDAS, null);

        if (json != null) {
            Gson gson = new Gson();
            Type type = new TypeToken<ArrayList<Deuda>>() {}.getType();
            listaDeudas = gson.fromJson(json, type);
        } else {
            listaDeudas = new ArrayList<>();
            // Datos iniciales adaptados a la nueva estructura del modelo
            listaDeudas.add(new Deuda("Tarjeta de Crédito", "4.000,00", "Bancaria", true, 18.5, 12, "Meses", "380,00", "Pago mensual de tarjeta principal"));
            listaDeudas.add(new Deuda("Préstamo Familiar", "3.800,00", "Personal", false, 0.0, 6, "Meses", "633,33", "Préstamo para reparación de vehículo"));
            guardarDeudasEnStorage();
        }
    }

    private void guardarDeudasEnStorage() {
        if (getContext() == null) return;
        SharedPreferences sharedPreferences = getContext().getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
        SharedPreferences.Editor editor = sharedPreferences.edit();

        Gson gson = new Gson();
        String json = gson.toJson(listaDeudas);
        editor.putString(KEY_LISTA_DEUDAS, json);
        editor.apply();
    }

    /**
     * Calcula dinámicamente el saldo pendiente amortizado
     * en función de la fecha de creación y de la cuota pagada.
     */
    public double calcularMontoRestante(Deuda d) {
        double montoOriginal = parsearMontoADouble(d.getMontoTotal());
        double cuota = parsearMontoADouble(d.getCuotaMensual());

        if (cuota <= 0 || montoOriginal <= 0) return montoOriginal;

        long fechaInicio = d.getFechaCreacionMillis();
        if (fechaInicio <= 0) {
            fechaInicio = System.currentTimeMillis();
            d.setFechaCreacionMillis(fechaInicio);
        }

        long hoy = System.currentTimeMillis();
        long diferenciaMillis = hoy - fechaInicio;
        if (diferenciaMillis <= 0) return montoOriginal;

        int periodosTranscurridos = 0;
        String unidad = d.getUnidadTiempo() != null ? d.getUnidadTiempo().toLowerCase().trim() : "meses";

        if (unidad.contains("día") || unidad.contains("dia")) {
            periodosTranscurridos = (int) (diferenciaMillis / (1000L * 60 * 60 * 24));
        } else if (unidad.contains("año") || unidad.contains("ano")) {
            periodosTranscurridos = (int) (diferenciaMillis / (1000L * 60 * 60 * 24 * 365));
        } else {
            Calendar inicioCal = Calendar.getInstance();
            inicioCal.setTimeInMillis(fechaInicio);
            Calendar hoyCal = Calendar.getInstance();
            hoyCal.setTimeInMillis(hoy);

            int diffYear = hoyCal.get(Calendar.YEAR) - inicioCal.get(Calendar.YEAR);
            periodosTranscurridos = diffYear * 12 + hoyCal.get(Calendar.MONTH) - inicioCal.get(Calendar.MONTH);
            if (periodosTranscurridos < 0) periodosTranscurridos = 0;
        }

        if (d.getTiempoPlazo() > 0 && periodosTranscurridos > d.getTiempoPlazo()) {
            periodosTranscurridos = d.getTiempoPlazo();
        }

        double totalPagado = periodosTranscurridos * cuota;
        double restante = montoOriginal - totalPagado;

        return Math.max(restante, 0.0);
    }

    private double parsearMontoADouble(String montoStr) {
        if (montoStr == null || montoStr.trim().isEmpty()) return 0.0;
        try {
            String limpio = montoStr.replace(".", "").replace(",", ".").trim();
            return Double.parseDouble(limpio);
        } catch (Exception e) {
            return 0.0;
        }
    }

    // Diálogo unificado para Crear (posicion == -1) o Editar (posicion >= 0)
    private void mostrarDialogoFormulario(int posicion) {
        if (getContext() == null) return;

        AlertDialog.Builder builder = new AlertDialog.Builder(getContext());
        View dialogView = LayoutInflater.from(getContext()).inflate(R.layout.dialog_deuda, null);
        builder.setView(dialogView);

        AlertDialog dialog = builder.create();
        if (dialog.getWindow() != null) {
            dialog.getWindow().setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));
        }

        TextView lblTitulo = dialogView.findViewById(R.id.lblTituloDialog);
        TextInputEditText etNombre = dialogView.findViewById(R.id.etNombre);
        Spinner spTipo = dialogView.findViewById(R.id.spTipoDeuda);
        TextInputEditText etMontoTotal = dialogView.findViewById(R.id.etMontoTotal);
        TextInputEditText etCuotaMensual = dialogView.findViewById(R.id.etCuotaMensual);
        TextInputEditText etTiempoPlazo = dialogView.findViewById(R.id.etTiempoPlazo);
        Spinner spUnidad = dialogView.findViewById(R.id.spUnidadTiempo);
        SwitchMaterial swInteres = dialogView.findViewById(R.id.swAplicaInteres);
        TextInputLayout layoutInteres = dialogView.findViewById(R.id.layoutInteres);
        TextInputEditText etTasaInteres = dialogView.findViewById(R.id.etTasaInteres);
        TextInputEditText etDescripcion = dialogView.findViewById(R.id.etDescripcion);
        MaterialButton btnCancelar = dialogView.findViewById(R.id.btnCancelar);
        MaterialButton btnGuardar = dialogView.findViewById(R.id.btnGuardar);

        // Configuración de los Spinners
        String[] tipos = {"Bancaria", "Personal"};
        ArrayAdapter<String> adapterTipos = new ArrayAdapter<>(requireContext(), android.R.layout.simple_spinner_dropdown_item, tipos);
        if (spTipo != null) spTipo.setAdapter(adapterTipos);

        String[] unidades = {"Días", "Meses", "Años"};
        ArrayAdapter<String> adapterUnidades = new ArrayAdapter<>(requireContext(), android.R.layout.simple_spinner_dropdown_item, unidades);
        if (spUnidad != null) spUnidad.setAdapter(adapterUnidades);

        // Manejo de la lógica condicional para Intereses y Tipos de Deuda
        if (swInteres != null && layoutInteres != null) {
            swInteres.setOnCheckedChangeListener((buttonView, isChecked) -> {
                layoutInteres.setVisibility(isChecked ? View.VISIBLE : View.GONE);
            });
        }

        if (spTipo != null) {
            spTipo.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
                @Override
                public void onItemSelected(AdapterView<?> parent, View view, int position, long id) {
                    if (tipos[position].equals("Bancaria")) {
                        if (swInteres != null) {
                            swInteres.setChecked(true);
                            swInteres.setEnabled(false); // Una deuda bancaria por defecto contempla tasa
                        }
                    } else {
                        if (swInteres != null) {
                            swInteres.setEnabled(true);
                        }
                    }
                }
                @Override public void onNothingSelected(AdapterView<?> parent) {}
            });
        }

        boolean esEdicion = posicion >= 0;

        if (esEdicion) {
            if (lblTitulo != null) lblTitulo.setText("Editar Deuda");
            Deuda d = listaDeudas.get(posicion);
            if (etNombre != null) etNombre.setText(d.getNombre());
            if (etMontoTotal != null) etMontoTotal.setText(d.getMontoTotal());
            if (etCuotaMensual != null) etCuotaMensual.setText(d.getCuotaMensual());
            if (etTiempoPlazo != null) etTiempoPlazo.setText(String.valueOf(d.getTiempoPlazo()));
            if (etTasaInteres != null) etTasaInteres.setText(String.valueOf(d.getTasaInteresAnual()));
            if (etDescripcion != null) etDescripcion.setText(d.getDescripcion());

            if (spTipo != null) spTipo.setSelection(d.getTipoDeuda().equalsIgnoreCase("Personal") ? 1 : 0);

            int unidadPos = 1; // Por defecto "Meses"
            if (d.getUnidadTiempo().equalsIgnoreCase("Días")) unidadPos = 0;
            else if (d.getUnidadTiempo().equalsIgnoreCase("Años")) unidadPos = 2;
            if (spUnidad != null) spUnidad.setSelection(unidadPos);

            if (swInteres != null) swInteres.setChecked(d.isTieneInteres());
        } else {
            if (lblTitulo != null) lblTitulo.setText("Nueva Deuda");
        }

        if (btnCancelar != null) btnCancelar.setOnClickListener(v -> dialog.dismiss());

        if (btnGuardar != null) {
            btnGuardar.setOnClickListener(v -> {
                String nombre = etNombre.getText() != null ? etNombre.getText().toString().trim() : "";
                String monto = etMontoTotal.getText() != null ? etMontoTotal.getText().toString().trim() : "";
                String cuota = etCuotaMensual.getText() != null ? etCuotaMensual.getText().toString().trim() : "";
                String plazoStr = etTiempoPlazo.getText() != null ? etTiempoPlazo.getText().toString().trim() : "";
                String tasaStr = etTasaInteres.getText() != null ? etTasaInteres.getText().toString().trim() : "0";
                String desc = etDescripcion.getText() != null ? etDescripcion.getText().toString().trim() : "";

                String tipoSel = spTipo != null ? spTipo.getSelectedItem().toString() : "Bancaria";
                String unidadSel = spUnidad != null ? spUnidad.getSelectedItem().toString() : "Meses";
                boolean tieneInteres = swInteres != null && swInteres.isChecked();

                if (!nombre.isEmpty() && !monto.isEmpty() && !plazoStr.isEmpty()) {
                    int plazo = Integer.parseInt(plazoStr);
                    double tasa = (tieneInteres && !tasaStr.isEmpty()) ? Double.parseDouble(tasaStr) : 0.0;

                    if (esEdicion) {
                        Deuda d = listaDeudas.get(posicion);
                        d.setNombre(nombre);
                        d.setMontoTotal(monto);
                        d.setTipoDeuda(tipoSel);
                        d.setTieneInteres(tieneInteres);
                        d.setTasaInteresAnual(tasa);
                        d.setTiempoPlazo(plazo);
                        d.setUnidadTiempo(unidadSel);
                        d.setCuotaMensual(cuota);
                        d.setDescripcion(desc);

                        if (adaptador != null) adaptador.notifyItemChanged(posicion);
                        Toast.makeText(getContext(), "Deuda actualizada", Toast.LENGTH_SHORT).show();
                    } else {
                        Deuda nuevaDeuda = new Deuda(nombre, monto, tipoSel, tieneInteres, tasa, plazo, unidadSel, cuota, desc);
                        nuevaDeuda.setFechaCreacionMillis(System.currentTimeMillis());
                        listaDeudas.add(0, nuevaDeuda);

                        if (adaptador != null) {
                            adaptador.notifyItemInserted(0);
                            rvDeudas.scrollToPosition(0);
                        }
                        Toast.makeText(getContext(), "Deuda registrada", Toast.LENGTH_SHORT).show();
                    }

                    guardarDeudasEnStorage();
                    dialog.dismiss();
                } else {
                    Toast.makeText(getContext(), "Completa los campos obligatorios", Toast.LENGTH_SHORT).show();
                }
            });
        }

        dialog.show();
    }

    // Modal con detalles estilizados mostrando el saldo pendiente actualizado
    private void mostrarOpcionesDeuda(int posicion) {
        if (getContext() == null) return;

        Deuda deuda = listaDeudas.get(posicion);

        AlertDialog.Builder builder = new AlertDialog.Builder(getContext());
        View dialogView = LayoutInflater.from(getContext()).inflate(R.layout.dialog_opciones_deudas, null);
        builder.setView(dialogView);

        AlertDialog dialog = builder.create();
        if (dialog.getWindow() != null) {
            dialog.getWindow().setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));
        }

        // Vincular los campos del nuevo layout XML
        TextView tvTipoBadge = dialogView.findViewById(R.id.tvTipoBadge);
        TextView tvNombre = dialogView.findViewById(R.id.tvNombreDetalle);
        TextView tvMonto = dialogView.findViewById(R.id.tvMontoDetalle);
        TextView tvCuota = dialogView.findViewById(R.id.tvCuotaDetalle);
        TextView tvPlazo = dialogView.findViewById(R.id.tvPlazoDetalle);
        TextView tvTasa = dialogView.findViewById(R.id.tvTasaDetalle);
        TextView tvDesc = dialogView.findViewById(R.id.tvDescripcionDetalle);

        ImageButton btnEditar = dialogView.findViewById(R.id.btnEditarIcon);
        ImageButton btnEliminar = dialogView.findViewById(R.id.btnEliminarIcon);
        ImageButton btnCerrar = dialogView.findViewById(R.id.btnCerrarIcon);

        // Asignación de datos calculando el saldo restante actual
        double montoRestante = calcularMontoRestante(deuda);

        if (tvTipoBadge != null) tvTipoBadge.setText(deuda.getTipoDeuda().toUpperCase());
        if (tvNombre != null) tvNombre.setText(deuda.getNombre());
        if (tvMonto != null) {
            tvMonto.setText(String.format(Locale.US, "- $%,.2f", montoRestante));
        }

        if (tvCuota != null) {
            String cuotaVal = (deuda.getCuotaMensual() != null && !deuda.getCuotaMensual().isEmpty())
                    ? "$" + deuda.getCuotaMensual() + " /mes"
                    : "N/A";
            tvCuota.setText(cuotaVal);
        }

        if (tvPlazo != null) {
            tvPlazo.setText(deuda.getTiempoPlazo() + " " + deuda.getUnidadTiempo());
        }

        if (tvTasa != null) {
            if (deuda.isTieneInteres()) {
                tvTasa.setText(deuda.getTasaInteresAnual() + "%");
            } else {
                tvTasa.setText("Sin Interés");
            }
        }

        if (tvDesc != null) {
            String desc = deuda.getDescripcion();
            tvDesc.setText((desc != null && !desc.trim().isEmpty()) ? desc : "Sin notas adicionales.");
        }

        // Eventos de los botones de acción
        if (btnCerrar != null) {
            btnCerrar.setOnClickListener(v -> dialog.dismiss());
        }

        if (btnEditar != null) {
            btnEditar.setOnClickListener(v -> {
                dialog.dismiss();
                mostrarDialogoFormulario(posicion);
            });
        }

        if (btnEliminar != null) {
            btnEliminar.setOnClickListener(v -> {
                listaDeudas.remove(posicion);
                guardarDeudasEnStorage();
                if (adaptador != null) {
                    adaptador.notifyItemRemoved(posicion);
                    adaptador.notifyItemRangeChanged(posicion, listaDeudas.size());
                }
                Toast.makeText(getContext(), "Deuda eliminada", Toast.LENGTH_SHORT).show();
                dialog.dismiss();
            });
        }

        dialog.show();
    }
}