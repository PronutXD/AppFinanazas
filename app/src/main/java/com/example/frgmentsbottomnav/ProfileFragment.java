package com.example.frgmentsbottomnav;

import android.content.Context;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ArrayAdapter;
import android.widget.EditText;
import android.widget.ImageButton;
import android.widget.LinearLayout;
import android.widget.RelativeLayout;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.frgmentsbottomnav.Modelo.Compromiso;
import com.example.frgmentsbottomnav.Modelo.PerfilConfig;
import com.example.frgmentsbottomnav.controller.CompromisoAdapter;
import com.google.android.material.button.MaterialButton;
import com.google.gson.Gson;
import com.google.gson.reflect.TypeToken;

import java.lang.reflect.Type;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public class ProfileFragment extends Fragment {

    // Claves SharedPreferences
    private static final String PREFS_NAME = "mis_perfil_prefs";
    private static final String KEY_PERFIL_CONFIG = "perfil_config_json";
    private static final String KEY_LISTA_COMPROMISOS = "lista_compromisos_json";

    // Vistas Ingresos (IDs validados con XML)
    private LinearLayout layoutFormularioIngreso;
    private RelativeLayout layoutResumenIngreso;
    private EditText etMontoIngreso;
    private Spinner spFrecuenciaIngreso;
    private MaterialButton btnGuardarIngreso;
    private TextView tvMontoIngresoResumen, tvDetalleFrecuenciaResumen;
    private ImageButton btnEditarIngreso;

    // Botón de Configuración del encabezado
    private ImageButton btnConfiguracion;

    // Vistas Compromisos (IDs validados con XML)
    private EditText etNombreGastoFijo, etMontoGastoFijo;
    private Spinner spTipoCompromiso;
    private MaterialButton btnAgregarCompromiso;

    // RecyclerView (ID validado con XML)
    private RecyclerView rvCompromisos;
    private CompromisoAdapter adaptador;
    private List<Compromiso> listaCompromisos;

    // Objeto PerfilConfig
    private PerfilConfig perfilConfig;

    public ProfileFragment() {
        // Required empty public constructor
    }

    public static ProfileFragment newInstance(String param1, String param2) {
        ProfileFragment fragment = new ProfileFragment();
        Bundle args = new Bundle();
        args.putString("param1", param1);
        args.putString("param2", param2);
        fragment.setArguments(args);
        return fragment;
    }

    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, ViewGroup container,
                             Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_profile, container, false);

        inicializarVistas(view);
        configurarSpinners();

        cargarPerfilConfig();
        cargarCompromisosGuardados();

        // Configuración de RecyclerView
        if (rvCompromisos != null) {
            rvCompromisos.setLayoutManager(new LinearLayoutManager(getContext()));
            adaptador = new CompromisoAdapter(listaCompromisos);
            rvCompromisos.setAdapter(adaptador);

            // Listener para eliminar elementos de la lista al pulsar
            adaptador.setOnItemClickListener(position -> eliminarCompromiso(position));
        }

        // Listeners de botones
        if (btnGuardarIngreso != null) btnGuardarIngreso.setOnClickListener(v -> guardarPerfilConfig());
        if (btnEditarIngreso != null) btnEditarIngreso.setOnClickListener(v -> mostrarFormularioIngreso());
        if (btnAgregarCompromiso != null) btnAgregarCompromiso.setOnClickListener(v -> agregarCompromiso());

        // Listener para abrir la pantalla de configuración (clase config)
        if (btnConfiguracion != null) {
            btnConfiguracion.setOnClickListener(v -> {
                // CORREGIDO: Usamos el ID del FrameLayout principal de la MainActivity
                int containerId = R.id.frameLayout;

                // Ocultar la barra de navegación inferior al entrar a la configuración
                View bottomNav = requireActivity().findViewById(R.id.bottomNavigationView);
                if (bottomNav != null) {
                    bottomNav.setVisibility(View.GONE);
                }

                irAConfiguracion(containerId);
            });
        }

        return view;
    }

    @Override
    public void onResume() {
        super.onResume();
        // Mostrar nuevamente la barra inferior de navegación cuando regreses al ProfileFragment
        View bottomNav = requireActivity().findViewById(R.id.bottomNavigationView);
        if (bottomNav != null) {
            bottomNav.setVisibility(View.VISIBLE);
        }
    }

    private void inicializarVistas(View view) {
        // Formulario y resumen de ingreso
        layoutFormularioIngreso = view.findViewById(R.id.layoutFormularioIngreso);
        layoutResumenIngreso = view.findViewById(R.id.layoutResumenIngreso);
        etMontoIngreso = view.findViewById(R.id.etMontoIngreso);
        spFrecuenciaIngreso = view.findViewById(R.id.spFrecuenciaIngreso);
        btnGuardarIngreso = view.findViewById(R.id.btnGuardarIngreso);
        tvMontoIngresoResumen = view.findViewById(R.id.tvMontoIngresoResumen);
        tvDetalleFrecuenciaResumen = view.findViewById(R.id.tvDetalleFrecuenciaResumen);
        btnEditarIngreso = view.findViewById(R.id.btnEditarIngreso);

        // Botón de configuración del encabezado
        btnConfiguracion = view.findViewById(R.id.btnConfiguracion);

        // Formulario de compromisos
        etNombreGastoFijo = view.findViewById(R.id.etNombreGastoFijo);
        etMontoGastoFijo = view.findViewById(R.id.etMontoGastoFijo);
        spTipoCompromiso = view.findViewById(R.id.spTipoCompromiso);
        btnAgregarCompromiso = view.findViewById(R.id.btnAgregarCompromiso);

        // RecyclerView
        rvCompromisos = view.findViewById(R.id.rvCompromisos);
    }

    private void configurarSpinners() {
        if (getContext() == null) return;

        String[] frecuencias = {"Mensual", "Quincenal", "Semanal"};
        ArrayAdapter<String> adapterFrecuencias = new ArrayAdapter<>(requireContext(),
                android.R.layout.simple_spinner_dropdown_item, frecuencias);
        if (spFrecuenciaIngreso != null) spFrecuenciaIngreso.setAdapter(adapterFrecuencias);

        String[] tipos = {"Gasto Fijo", "Suscripción"};
        ArrayAdapter<String> adapterTipos = new ArrayAdapter<>(requireContext(),
                android.R.layout.simple_spinner_dropdown_item, tipos);
        if (spTipoCompromiso != null) spTipoCompromiso.setAdapter(adapterTipos);
    }

    // --- MANEJO DE PERFILCONFIG ---

    private void cargarPerfilConfig() {
        if (getContext() == null) return;
        SharedPreferences prefs = getContext().getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
        String jsonPerfil = prefs.getString(KEY_PERFIL_CONFIG, null);

        if (jsonPerfil != null) {
            Gson gson = new Gson();
            perfilConfig = gson.fromJson(jsonPerfil, PerfilConfig.class);

            // Verificamos si ya tiene datos guardados válidos
            if (perfilConfig != null && perfilConfig.getMontoIngreso() > 0) {
                mostrarResumenIngreso();
            } else {
                mostrarFormularioIngreso();
            }
        } else {
            perfilConfig = new PerfilConfig();
            mostrarFormularioIngreso();
        }
    }

    private void guardarPerfilConfig() {
        if (getContext() == null) return;

        String montoStr = etMontoIngreso.getText() != null ? etMontoIngreso.getText().toString().trim() : "";
        String frecuencia = spFrecuenciaIngreso != null && spFrecuenciaIngreso.getSelectedItem() != null
                ? spFrecuenciaIngreso.getSelectedItem().toString()
                : "Mensual";

        if (!montoStr.isEmpty()) {
            try {
                double monto = Double.parseDouble(montoStr);
                perfilConfig.setMontoIngreso(monto);
                perfilConfig.setFrecuenciaPago(frecuencia);

                SharedPreferences prefs = getContext().getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
                SharedPreferences.Editor editor = prefs.edit();

                Gson gson = new Gson();
                String jsonPerfil = gson.toJson(perfilConfig);
                editor.putString(KEY_PERFIL_CONFIG, jsonPerfil);
                editor.apply();

                mostrarResumenIngreso();
                Toast.makeText(getContext(), "Ingreso guardado correctamente", Toast.LENGTH_SHORT).show();

            } catch (NumberFormatException e) {
                Toast.makeText(getContext(), "Monto no válido", Toast.LENGTH_SHORT).show();
            }
        } else {
            Toast.makeText(getContext(), "Ingresa un monto de ingreso", Toast.LENGTH_SHORT).show();
        }
    }

    private void mostrarResumenIngreso() {
        if (tvMontoIngresoResumen != null) {
            tvMontoIngresoResumen.setText(String.format(Locale.US, "$ %.2f", perfilConfig.getMontoIngreso()));
        }
        if (tvDetalleFrecuenciaResumen != null) {
            tvDetalleFrecuenciaResumen.setText(String.format("%s • Configurado", perfilConfig.getFrecuenciaPago()));
        }

        if (layoutFormularioIngreso != null) layoutFormularioIngreso.setVisibility(View.GONE);
        if (layoutResumenIngreso != null) layoutResumenIngreso.setVisibility(View.VISIBLE);
    }

    private void mostrarFormularioIngreso() {
        if (layoutResumenIngreso != null) layoutResumenIngreso.setVisibility(View.GONE);
        if (layoutFormularioIngreso != null) layoutFormularioIngreso.setVisibility(View.VISIBLE);

        if (perfilConfig != null && perfilConfig.getMontoIngreso() > 0 && etMontoIngreso != null) {
            etMontoIngreso.setText(String.valueOf(perfilConfig.getMontoIngreso()));
        }
    }

    // --- MANEJO DE COMPROMISOS (LISTA) ---

    private void cargarCompromisosGuardados() {
        if (getContext() == null) return;
        SharedPreferences prefs = getContext().getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
        String jsonCompromisos = prefs.getString(KEY_LISTA_COMPROMISOS, null);

        if (jsonCompromisos != null) {
            Gson gson = new Gson();
            Type type = new TypeToken<ArrayList<Compromiso>>() {}.getType();
            listaCompromisos = gson.fromJson(jsonCompromisos, type);
        }

        if (listaCompromisos == null) {
            listaCompromisos = new ArrayList<>();
        }
    }

    private void guardarCompromisosInStorage() {
        if (getContext() == null) return;
        SharedPreferences prefs = getContext().getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
        SharedPreferences.Editor editor = prefs.edit();

        Gson gson = new Gson();
        String jsonCompromisos = gson.toJson(listaCompromisos);
        editor.putString(KEY_LISTA_COMPROMISOS, jsonCompromisos);
        editor.apply();
    }

    private void agregarCompromiso() {
        String nombre = etNombreGastoFijo.getText() != null ? etNombreGastoFijo.getText().toString().trim() : "";
        String montoStr = etMontoGastoFijo.getText() != null ? etMontoGastoFijo.getText().toString().trim() : "";
        String tipo = spTipoCompromiso != null && spTipoCompromiso.getSelectedItem() != null
                ? spTipoCompromiso.getSelectedItem().toString()
                : "Gasto Fijo";

        if (!nombre.isEmpty() && !montoStr.isEmpty()) {
            try {
                double monto = Double.parseDouble(montoStr);
                Compromiso nuevoCompromiso = new Compromiso(nombre, monto, tipo);

                listaCompromisos.add(0, nuevoCompromiso);

                if (adaptador != null) {
                    adaptador.notifyItemInserted(0);
                    if (rvCompromisos != null) rvCompromisos.scrollToPosition(0);
                }

                guardarCompromisosInStorage();

                etNombreGastoFijo.setText("");
                etMontoGastoFijo.setText("");
                Toast.makeText(getContext(), "Compromiso registrado", Toast.LENGTH_SHORT).show();

            } catch (NumberFormatException e) {
                Toast.makeText(getContext(), "Monto no válido", Toast.LENGTH_SHORT).show();
            }
        } else {
            Toast.makeText(getContext(), "Completa el nombre y el monto", Toast.LENGTH_SHORT).show();
        }
    }

    private void eliminarCompromiso(int posicion) {
        if (posicion >= 0 && posicion < listaCompromisos.size()) {
            listaCompromisos.remove(posicion);
            guardarCompromisosInStorage();
            if (adaptador != null) {
                adaptador.notifyItemRemoved(posicion);
                adaptador.notifyItemRangeChanged(posicion, listaCompromisos.size());
            }
            Toast.makeText(getContext(), "Compromiso eliminado", Toast.LENGTH_SHORT).show();
        }
    }

    // =========================================================================
    // --- FUNCIONES DE NAVEGACIÓN HACIA CONFIG Y RETORNO ---
    // =========================================================================

    /**
     * Permite abrir la pantalla de configuración (clase config) reemplazando
     * el fragmento actual mediante el FragmentManager estándar de la Activity.
     *
     * @param containerId El ID del FrameLayout o contenedor principal en tu Activity
     */
    public void irAConfiguracion(int containerId) {
        try {
            requireActivity().getSupportFragmentManager()
                    .beginTransaction()
                    .replace(containerId, new config()) // Instancia tu clase config
                    .addToBackStack(null) // Permite volver al perfil con el botón de retroceso
                    .commit();
        } catch (Exception e) {
            Toast.makeText(getContext(), "Error al abrir configuración", Toast.LENGTH_SHORT).show();
        }
    }

    /**
     * Función auxiliar para regresar al fragmento anterior desde Config o Profile.
     */
    public void regresarAtras() {
        if (getParentFragmentManager() != null) {
            getParentFragmentManager().popBackStack();
        }
    }
}