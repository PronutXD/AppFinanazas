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
import com.example.frgmentsbottomnav.util.CalculoDeuda;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.floatingactionbutton.FloatingActionButton;
import com.google.android.material.switchmaterial.SwitchMaterial;
import com.google.android.material.textfield.TextInputEditText;
import com.google.android.material.textfield.TextInputLayout;
import com.google.gson.Gson;
import com.google.gson.reflect.TypeToken;

import java.lang.reflect.Type;
import java.util.ArrayList;
import java.text.SimpleDateFormat;
import java.util.Date;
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
        listaDeudas = new ArrayList<>();
        if (getContext() == null) return;
        SharedPreferences sharedPreferences = getContext().getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
        String json = sharedPreferences.getString(KEY_LISTA_DEUDAS, null);

        if (json != null) {
            Gson gson = new Gson();
            Type type = new TypeToken<ArrayList<Deuda>>() {}.getType();
            List<Deuda> cargadas = gson.fromJson(json, type);
            if (cargadas != null) listaDeudas = cargadas;

            // Versiones anteriores guardaban 2 deudas de ejemplo en el primer arranque.
            // Se eliminan solo si siguen idénticas a como se sembraron.
            if (eliminarDeudasDeEjemplo(listaDeudas)) {
                guardarDeudasEnStorage();
            }
        }
    }

    private boolean eliminarDeudasDeEjemplo(List<Deuda> lista) {
        boolean huboCambios = false;
        for (int i = lista.size() - 1; i >= 0; i--) {
            Deuda d = lista.get(i);
            boolean esTarjetaEjemplo = "Tarjeta de Crédito".equals(d.getNombre())
                    && "4.000,00".equals(d.getMontoTotal())
                    && "380,00".equals(d.getCuotaMensual())
                    && "Pago mensual de tarjeta principal".equals(d.getDescripcion());
            boolean esPrestamoEjemplo = "Préstamo Familiar".equals(d.getNombre())
                    && "3.800,00".equals(d.getMontoTotal())
                    && "633,33".equals(d.getCuotaMensual())
                    && "Préstamo para reparación de vehículo".equals(d.getDescripcion());
            if (esTarjetaEjemplo || esPrestamoEjemplo) {
                lista.remove(i);
                huboCambios = true;
            }
        }
        return huboCambios;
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
        Spinner spModoPago = dialogView.findViewById(R.id.spModoPago);
        TextInputLayout layoutCuota = dialogView.findViewById(R.id.layoutCuota);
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

        // Modo de pago (solo se ofrece en deudas personales; las bancarias siempre son en cuotas)
        String[] modos = {"Pago único al vencer", "En cuotas"};
        ArrayAdapter<String> adapterModos = new ArrayAdapter<>(requireContext(), android.R.layout.simple_spinner_dropdown_item, modos);
        if (spModoPago != null) spModoPago.setAdapter(adapterModos);

        Runnable actualizarCamposSegunModo = () -> {
            boolean esPersonal = spTipo != null && spTipo.getSelectedItemPosition() == 1;
            boolean pagoUnico = esPersonal && spModoPago != null && spModoPago.getSelectedItemPosition() == 0;
            if (spModoPago != null) spModoPago.setVisibility(esPersonal ? View.VISIBLE : View.GONE);
            if (layoutCuota != null) layoutCuota.setVisibility(pagoUnico ? View.GONE : View.VISIBLE);
            // El interés solo aplica cuando se paga en cuotas
            if (swInteres != null) swInteres.setVisibility(pagoUnico ? View.GONE : View.VISIBLE);
            if (layoutInteres != null) {
                layoutInteres.setVisibility(!pagoUnico && swInteres != null && swInteres.isChecked() ? View.VISIBLE : View.GONE);
            }
        };
        if (spModoPago != null) {
            spModoPago.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
                @Override
                public void onItemSelected(AdapterView<?> parent, View view, int position, long id) {
                    actualizarCamposSegunModo.run();
                }
                @Override public void onNothingSelected(AdapterView<?> parent) {}
            });
        }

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
                    actualizarCamposSegunModo.run();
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
            if (spModoPago != null) spModoPago.setSelection(d.esPagoUnico() ? 0 : 1);

            int unidadPos = 1; // Por defecto "Meses"
            if (d.getUnidadTiempo().equalsIgnoreCase("Días")) unidadPos = 0;
            else if (d.getUnidadTiempo().equalsIgnoreCase("Años")) unidadPos = 2;
            if (spUnidad != null) spUnidad.setSelection(unidadPos);

            if (swInteres != null) swInteres.setChecked(d.isTieneInteres());
        } else {
            if (lblTitulo != null) lblTitulo.setText("Nueva Deuda");
            if (spModoPago != null) spModoPago.setSelection(0); // personal: pago único por defecto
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

                double montoNum = CalculoDeuda.parsearMonto(monto);
                double cuotaNum = CalculoDeuda.parsearMonto(cuota);
                int plazo;
                try {
                    plazo = Integer.parseInt(plazoStr);
                } catch (NumberFormatException e) {
                    plazo = 0;
                }

                boolean pagoUnico = "Personal".equals(tipoSel)
                        && spModoPago != null && spModoPago.getSelectedItemPosition() == 0;

                if (nombre.isEmpty() || montoNum <= 0 || plazo <= 0 || (!pagoUnico && cuotaNum <= 0)) {
                    Toast.makeText(getContext(), pagoUnico
                            ? "Completa nombre, monto y plazo (mayores a 0)"
                            : "Completa nombre, monto, cuota y plazo (mayores a 0)", Toast.LENGTH_SHORT).show();
                    return;
                }
                if (!pagoUnico && cuotaNum > montoNum) {
                    Toast.makeText(getContext(), "La cuota no puede ser mayor al monto de la deuda", Toast.LENGTH_SHORT).show();
                    return;
                }

                monto = CalculoDeuda.normalizarMonto(monto);
                // En pago único la "cuota" es el monto completo
                cuota = pagoUnico ? monto : CalculoDeuda.normalizarMonto(cuota);
                String modoPago = pagoUnico ? Deuda.MODO_UNICO : Deuda.MODO_CUOTAS;
                if (pagoUnico) tieneInteres = false;
                double tasa = tieneInteres ? CalculoDeuda.parsearMonto(tasaStr) : 0.0;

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
                    d.setModoPago(modoPago);

                    if (adaptador != null) adaptador.notifyItemChanged(posicion);
                    Toast.makeText(getContext(), "Deuda actualizada", Toast.LENGTH_SHORT).show();
                } else {
                    Deuda nuevaDeuda = new Deuda(nombre, monto, tipoSel, tieneInteres, tasa, plazo, unidadSel, cuota, desc);
                    nuevaDeuda.setModoPago(modoPago);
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
        double montoRestante = CalculoDeuda.saldoRestante(deuda);

        if (tvTipoBadge != null) tvTipoBadge.setText(deuda.getTipoDeuda().toUpperCase());
        if (tvNombre != null) tvNombre.setText(deuda.getNombre());
        if (tvMonto != null) {
            tvMonto.setText(String.format(Locale.US, "- $%,.2f", montoRestante));
        }

        if (tvCuota != null) {
            double cuotaPactada = CalculoDeuda.parsearMonto(deuda.getCuotaMensual());
            String cuotaVal;
            if (deuda.esPagoUnico()) {
                cuotaVal = String.format(Locale.US, "Pago único de $%,.2f", CalculoDeuda.parsearMonto(deuda.getMontoTotal()));
            } else {
                cuotaVal = cuotaPactada > 0
                        ? String.format(Locale.US, "$%,.2f /mes", cuotaPactada)
                        : "N/A";
            }
            tvCuota.setText(cuotaVal);
        }

        if (tvPlazo != null) {
            String plazoTxt = deuda.getTiempoPlazo() + " " + deuda.getUnidadTiempo();
            if (deuda.esPagoUnico()) {
                long venc = CalculoDeuda.fechaVencimiento(deuda);
                if (venc != Long.MAX_VALUE) {
                    plazoTxt += " • vence " + new SimpleDateFormat("dd/MM/yyyy", Locale.getDefault()).format(new Date(venc));
                }
            }
            tvPlazo.setText(plazoTxt);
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