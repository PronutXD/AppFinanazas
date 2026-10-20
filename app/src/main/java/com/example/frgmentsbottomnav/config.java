package com.example.frgmentsbottomnav;

import android.os.Bundle;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.widget.SwitchCompat;
import androidx.fragment.app.Fragment;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageButton;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.RadioGroup;
import android.widget.Spinner;
import android.widget.Toast;

/**
 * A simple {@link Fragment} subclass.
 * Use the {@link config#newInstance} factory method to
 * create an instance of this fragment.
 */
public class config extends Fragment {

    // TODO: Rename parameter arguments, choose names that match
    // the fragment initialization parameters, e.g. ARG_ITEM_NUMBER
    private static final String ARG_PARAM1 = "param1";
    private static final String ARG_PARAM2 = "param2";

    // TODO: Rename and change types of parameters
    private String mParam1;
    private String mParam2;

    // Referencias a los componentes de la interfaz
    private ImageButton btnRegresarConfig;

    // Sección Apariencia
    private LinearLayout headerApariencia, contentApariencia;
    private ImageView imgArrowApariencia;
    private RadioGroup radioGroupTema;

    // Sección Notificaciones
    private LinearLayout headerNotificaciones, contentNotificaciones;
    private ImageView imgArrowNotificaciones;
    private SwitchCompat switchSoloDeudas;
    private EditText edtDiasAnticipacion;
    private Spinner spinnerSonido;

    // Sección Datos
    private Button btnLimpiarDatos;

    public config() {
        // Required empty public constructor
    }

    /**
     * Use this factory method to create a new instance of
     * this fragment using the provided parameters.
     *
     * @param param1 Parameter 1.
     * @param param2 Parameter 2.
     * @return A new instance of fragment config.
     */
    // TODO: Rename and change types and number of parameters
    public static config newInstance(String param1, String param2) {
        config fragment = new config();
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
        // Inflate the layout for this fragment
        return inflater.inflate(R.layout.fragment_config, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        // 1. Inicializar todas las vistas del XML
        inicializarVistas(view);

        // 2. Configurar el botón de regresar
        if (btnRegresarConfig != null) {
            btnRegresarConfig.setOnClickListener(v -> {
                if (getParentFragmentManager() != null) {
                    getParentFragmentManager().popBackStack();
                }
            });
        }

        // 3. Configurar el comportamiento de acordeón de las secciones
        configurarAcordeones();

        // 4. Configurar el Spinner de sonidos (este sí despliega opciones simples de selección)
        configurarSpinnerSonido();

        // 5. Configurar los eventos de los controles internos (Radios, Switch, Botones)
        configurarAccionesControles();
    }

    private void inicializarVistas(View view) {
        btnRegresarConfig = view.findViewById(R.id.btnRegresarConfig);

        // Apariencia
        headerApariencia = view.findViewById(R.id.headerApariencia);
        contentApariencia = view.findViewById(R.id.contentApariencia);
        imgArrowApariencia = view.findViewById(R.id.imgArrowApariencia);
        radioGroupTema = view.findViewById(R.id.radioGroupTema);

        // Notificaciones
        headerNotificaciones = view.findViewById(R.id.headerNotificaciones);
        contentNotificaciones = view.findViewById(R.id.contentNotificaciones);
        imgArrowNotificaciones = view.findViewById(R.id.imgArrowNotificaciones);
        switchSoloDeudas = view.findViewById(R.id.switchSoloDeudas);
        edtDiasAnticipacion = view.findViewById(R.id.edtDiasAnticipacion);
        spinnerSonido = view.findViewById(R.id.spinnerSonido);

        // Datos
        btnLimpiarDatos = view.findViewById(R.id.btnLimpiarDatos);
    }

    private void configurarAcordeones() {
        // Acordeón Apariencia
        if (headerApariencia != null && contentApariencia != null) {
            headerApariencia.setOnClickListener(v -> {
                if (contentApariencia.getVisibility() == View.VISIBLE) {
                    contentApariencia.setVisibility(View.GONE);
                    if (imgArrowApariencia != null) {
                        imgArrowApariencia.animate().rotation(0f).setDuration(200).start();
                    }
                } else {
                    contentApariencia.setVisibility(View.VISIBLE);
                    if (imgArrowApariencia != null) {
                        imgArrowApariencia.animate().rotation(180f).setDuration(200).start();
                    }
                }
            });
        }

        // Acordeón Notificaciones
        if (headerNotificaciones != null && contentNotificaciones != null) {
            headerNotificaciones.setOnClickListener(v -> {
                if (contentNotificaciones.getVisibility() == View.VISIBLE) {
                    contentNotificaciones.setVisibility(View.GONE);
                    if (imgArrowNotificaciones != null) {
                        imgArrowNotificaciones.animate().rotation(0f).setDuration(200).start();
                    }
                } else {
                    contentNotificaciones.setVisibility(View.VISIBLE);
                    if (imgArrowNotificaciones != null) {
                        imgArrowNotificaciones.animate().rotation(180f).setDuration(200).start();
                    }
                }
            });
        }
    }

    private void configurarSpinnerSonido() {
        if (getContext() == null || spinnerSonido == null) return;

        // Opciones que desplegará el Spinner de sonido
        String[] opcionesSonido = {"Predeterminado", "Campana", "Silencioso", "Vibración sutil"};

        ArrayAdapter<String> adapter = new ArrayAdapter<>(requireContext(),
                android.R.layout.simple_spinner_dropdown_item, opcionesSonido);

        spinnerSonido.setAdapter(adapter);
    }

    private void configurarAccionesControles() {
        // Evento para el cambio de Tema
        if (radioGroupTema != null) {
            radioGroupTema.setOnCheckedChangeListener((group, checkedId) -> {
                if (getContext() == null) return;
                if (checkedId == R.id.rbClaro) {
                    Toast.makeText(getContext(), "Tema Claro seleccionado", Toast.LENGTH_SHORT).show();
                } else if (checkedId == R.id.rbOscuro) {
                    Toast.makeText(getContext(), "Tema Oscuro seleccionado", Toast.LENGTH_SHORT).show();
                } else if (checkedId == R.id.rbSistema) {
                    Toast.makeText(getContext(), "Predeterminado del Sistema", Toast.LENGTH_SHORT).show();
                }
            });
        }

        // Evento para el Switch de deudas
        if (switchSoloDeudas != null) {
            switchSoloDeudas.setOnCheckedChangeListener((buttonView, isChecked) -> {
                if (getContext() != null) {
                    String estado = isChecked ? "Activado" : "Desactivado";
                    Toast.makeText(getContext(), "Notificar solo deudas: " + estado, Toast.LENGTH_SHORT).show();
                }
            });
        }

        // Evento para el botón de limpiar datos
        if (btnLimpiarDatos != null) {
            btnLimpiarDatos.setOnClickListener(v -> {
                if (getContext() != null) {
                    Toast.makeText(getContext(), "Botón de restablecer presionado", Toast.LENGTH_SHORT).show();
                }
            });
        }
    }
}