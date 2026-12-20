package com.example.frgmentsbottomnav;

import com.example.frgmentsbottomnav.ui.Paleta;
import android.app.AlertDialog;
import android.content.Context;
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
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import com.example.frgmentsbottomnav.Modelo.Deuda;
import com.example.frgmentsbottomnav.Modelo.Pago;
import com.example.frgmentsbottomnav.ui.DialogosPago;
import com.example.frgmentsbottomnav.ui.TextosDeuda;
import com.example.frgmentsbottomnav.util.EstadoDeuda;
import com.google.android.material.button.MaterialButtonToggleGroup;
import com.example.frgmentsbottomnav.controller.DeudaAdapter;
import com.example.frgmentsbottomnav.datos.Repositorio;
import com.example.frgmentsbottomnav.util.CalculoDeuda;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.floatingactionbutton.FloatingActionButton;
import com.google.android.material.switchmaterial.SwitchMaterial;
import com.google.android.material.textfield.TextInputEditText;
import com.google.android.material.textfield.TextInputLayout;

import java.util.ArrayList;
import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.Date;
import java.util.List;
import java.util.Locale;

public class SettingsFragment extends Fragment {

    private static final String ARG_PARAM1 = "param1";
    private static final String ARG_PARAM2 = "param2";

    private String mParam1;
    private String mParam2;

    private RecyclerView rvDeudas;
    private DeudaAdapter adaptador;
    // Se llena de forma asíncrona desde Room; el adaptador comparte esta misma lista.
    private final List<Deuda> listaDeudas = new ArrayList<>();
    // Todos los pagos (más recientes primero); también compartida con el adaptador.
    private final List<Pago> listaPagos = new ArrayList<>();
    private ScrollView scrollHistorial;
    private LinearLayout contenedorHistorial;
    private FloatingActionButton fabAgregar;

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

        rvDeudas = view.findViewById(R.id.rvDeudas);
        if (rvDeudas != null) {
            rvDeudas.setLayoutManager(new LinearLayoutManager(getContext()));
            adaptador = new DeudaAdapter(listaDeudas);
            adaptador.setPagos(listaPagos);
            rvDeudas.setAdapter(adaptador);

            adaptador.setOnItemClickListener(position -> mostrarOpcionesDeuda(position));
        }

        scrollHistorial = view.findViewById(R.id.scrollHistorial);
        contenedorHistorial = view.findViewById(R.id.contenedorHistorial);
        MaterialButtonToggleGroup toggle = view.findViewById(R.id.toggleVista);
        if (toggle != null) {
            toggle.check(R.id.btnVistaDeudas);
            toggle.addOnButtonCheckedListener((grupo, id, marcado) -> {
                if (marcado) mostrarVista(id == R.id.btnVistaHistorial);
            });
        }

        cargarDeudasGuardadas();

        fabAgregar = view.findViewById(R.id.fabAgregarDeuda);
        if (fabAgregar != null) {
            fabAgregar.setOnClickListener(v -> mostrarDialogoFormulario(-1));
        }

        return view;
    }

    private void cargarDeudasGuardadas() {
        if (getContext() == null) return;
        Repositorio.obtener(getContext()).cargarTodo(datos -> {
            if (!isAdded()) return; // la pantalla ya se cerró
            listaDeudas.clear();
            listaDeudas.addAll(datos.deudas);
            listaPagos.clear();
            listaPagos.addAll(datos.pagos);
            if (adaptador != null) adaptador.notifyDataSetChanged();
            renderizarHistorial();
        });
    }

    private void mostrarVista(boolean historial) {
        if (rvDeudas != null) rvDeudas.setVisibility(historial ? View.GONE : View.VISIBLE);
        if (scrollHistorial != null) scrollHistorial.setVisibility(historial ? View.VISIBLE : View.GONE);
        if (fabAgregar != null) {
            if (historial) fabAgregar.hide(); else fabAgregar.show();
        }
        if (historial) renderizarHistorial();
    }

    private Deuda deudaPorId(long id) {
        for (Deuda d : listaDeudas) if (d.getId() == id) return d;
        return null;
    }

    private List<Pago> pagosDe(long deudaId) {
        List<Pago> res = new ArrayList<>();
        for (Pago p : listaPagos) if (p.getDeudaId() == deudaId) res.add(p);
        return res;
    }

    /** Mantiene la lista global ordenada: más recientes primero. */
    private void ordenarPagos() {
        java.util.Collections.sort(listaPagos, (a, b) -> Long.compare(b.getFechaMillis(), a.getFechaMillis()));
    }

    private void refrescarTodo() {
        ordenarPagos();
        if (adaptador != null) adaptador.notifyDataSetChanged();
        renderizarHistorial();
    }

    private static String mayuscula(String t) {
        return t.isEmpty() ? t : Character.toUpperCase(t.charAt(0)) + t.substring(1);
    }

    // Historial agrupado por mes y, dentro, por día
    private void renderizarHistorial() {
        if (contenedorHistorial == null || getContext() == null) return;
        contenedorHistorial.removeAllViews();
        float dp = getResources().getDisplayMetrics().density;

        if (listaPagos.isEmpty()) {
            TextView vacio = new TextView(getContext());
            vacio.setText("Aún no hay pagos registrados.\nLos pagos que confirmes aparecerán aquí.");
            vacio.setTextColor(Color.parseColor("#8E8E93"));
            vacio.setTextSize(14);
            vacio.setPadding((int) (16 * dp), (int) (24 * dp), (int) (16 * dp), 0);
            contenedorHistorial.addView(vacio);
            return;
        }

        TextView pista = new TextView(getContext());
        pista.setText("Toca un pago para editarlo o deshacerlo");
        pista.setTextColor(Color.parseColor("#8E8E93"));
        pista.setTextSize(12);
        pista.setPadding((int) (16 * dp), (int) (4 * dp), (int) (16 * dp), 0);
        contenedorHistorial.addView(pista);

        Locale es = new Locale("es", "ES");
        SimpleDateFormat claveMes = new SimpleDateFormat("yyyy-MM", Locale.US);
        SimpleDateFormat nombreMes = new SimpleDateFormat("MMMM yyyy", es);
        SimpleDateFormat claveDia = new SimpleDateFormat("yyyy-MM-dd", Locale.US);
        SimpleDateFormat nombreDia = new SimpleDateFormat("EEE d MMM", es);

        int i = 0;
        while (i < listaPagos.size()) {
            Date inicio = new Date(listaPagos.get(i).getFechaMillis());
            String mes = claveMes.format(inicio);
            int fin = i;
            double totalMes = 0;
            while (fin < listaPagos.size()
                    && claveMes.format(new Date(listaPagos.get(fin).getFechaMillis())).equals(mes)) {
                totalMes += listaPagos.get(fin).getMonto();
                fin++;
            }

            TextView encabezado = new TextView(getContext());
            encabezado.setText(mayuscula(nombreMes.format(inicio)) + " · pagaste " + TextosDeuda.dinero(totalMes));
            encabezado.setTextColor(Paleta.texto(requireContext()));
            encabezado.setTextSize(16);
            encabezado.setTypeface(null, android.graphics.Typeface.BOLD);
            encabezado.setPadding((int) (16 * dp), (int) (20 * dp), (int) (16 * dp), (int) (4 * dp));
            contenedorHistorial.addView(encabezado);

            // Línea roja bajo el mes para dar un acento de color
            View linea = new View(getContext());
            linea.setBackgroundColor(Color.parseColor("#961919"));
            LinearLayout.LayoutParams lpLinea = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, (int) (2 * dp));
            lpLinea.setMargins((int) (16 * dp), 0, (int) (16 * dp), (int) (4 * dp));
            contenedorHistorial.addView(linea, lpLinea);

            String diaActual = "";
            for (int k = i; k < fin; k++) {
                Pago p = listaPagos.get(k);
                Date f = new Date(p.getFechaMillis());
                String dia = claveDia.format(f);
                if (!dia.equals(diaActual)) {
                    diaActual = dia;
                    TextView tvDia = new TextView(getContext());
                    tvDia.setText(mayuscula(nombreDia.format(f)));
                    tvDia.setTextColor(Color.parseColor("#8E8E93"));
                    tvDia.setTextSize(12);
                    tvDia.setPadding((int) (16 * dp), (int) (8 * dp), (int) (16 * dp), (int) (2 * dp));
                    contenedorHistorial.addView(tvDia);
                }
                Deuda d = deudaPorId(p.getDeudaId());
                View fila = crearFilaPago(d != null ? d.getNombre() : "Deuda eliminada",
                        TextosDeuda.dinero(p.getMonto()), () -> editarPago(p, null));
                LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
                lp.setMargins((int) (16 * dp), (int) (6 * dp), (int) (16 * dp), (int) (8 * dp));
                contenedorHistorial.addView(fila, lp);
            }
            i = fin;
        }
    }

    /** Fila con aspecto de botón: nombre/fecha a la izquierda, monto y ✎ a la derecha. */
    private View crearFilaPago(String izquierda, String monto, Runnable alTocar) {
        float dp = getResources().getDisplayMetrics().density;
        LinearLayout fila = new LinearLayout(getContext());
        fila.setOrientation(LinearLayout.HORIZONTAL);
        fila.setGravity(android.view.Gravity.CENTER_VERTICAL);
        fila.setBackgroundResource(R.drawable.bg_fila_pago);
        fila.setPadding((int) (14 * dp), (int) (12 * dp), (int) (14 * dp), (int) (12 * dp));
        fila.setClickable(true);
        fila.setFocusable(true);
        // Sombra roja sutil con la forma de la tarjeta (color de sombra: Android 9+)
        fila.setElevation(6 * dp);
        if (android.os.Build.VERSION.SDK_INT >= 28) {
            fila.setOutlineSpotShadowColor(Color.parseColor("#961919"));
            fila.setOutlineAmbientShadowColor(Color.parseColor("#961919"));
        }

        TextView tvIzq = new TextView(getContext());
        tvIzq.setText(izquierda);
        tvIzq.setTextColor(Paleta.texto(requireContext()));
        tvIzq.setTextSize(15);
        fila.addView(tvIzq, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

        TextView tvMonto = new TextView(getContext());
        tvMonto.setText(monto);
        tvMonto.setTextColor(Paleta.texto(requireContext()));
        tvMonto.setTextSize(15);
        tvMonto.setTypeface(null, android.graphics.Typeface.BOLD);
        fila.addView(tvMonto);

        TextView lapiz = new TextView(getContext());
        lapiz.setText("  ✎");
        lapiz.setTextColor(Color.parseColor("#8E8E93"));
        lapiz.setTextSize(16);
        fila.addView(lapiz);

        fila.setOnClickListener(v -> alTocar.run());
        return fila;
    }

    /** Edita o deshace un pago. alCambiar (opcional) se ejecuta después de cualquier cambio. */
    private void editarPago(Pago pago, Runnable alCambiar) {
        if (getContext() == null) return;
        DialogosPago.mostrar(getContext(), "Editar pago", pago.getMonto(), pago.getFechaMillis(), "Guardar",
                (monto, fecha) -> {
                    pago.setMonto(monto);
                    pago.setFechaMillis(fecha);
                    repositorio().actualizarPago(pago);
                    refrescarTodo();
                    if (alCambiar != null) alCambiar.run();
                },
                () -> {
                    listaPagos.remove(pago);
                    repositorio().eliminarPago(pago);
                    refrescarTodo();
                    if (alCambiar != null) alCambiar.run();
                });
    }

    private Repositorio repositorio() {
        return Repositorio.obtener(requireContext());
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
        TextInputEditText etYaPagado = dialogView.findViewById(R.id.etYaPagado);
        TextInputLayout layoutDiaCobro = dialogView.findViewById(R.id.layoutDiaCobro);
        TextInputEditText etDiaCobro = dialogView.findViewById(R.id.etDiaCobro);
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
            if (layoutDiaCobro != null) layoutDiaCobro.setVisibility(pagoUnico ? View.GONE : View.VISIBLE);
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
            if (etMontoTotal != null) etMontoTotal.setText(String.format(Locale.US, "%.2f", d.getMontoTotal()));
            if (etCuotaMensual != null && !d.esPagoUnico() && d.getCuotaMensual() > 0) {
                etCuotaMensual.setText(String.format(Locale.US, "%.2f", d.getCuotaMensual()));
            }
            if (etYaPagado != null && d.getYaPagadoInicial() > 0) {
                etYaPagado.setText(String.format(Locale.US, "%.2f", d.getYaPagadoInicial()));
            }
            if (etDiaCobro != null && d.getDiaCobro() > 0 && d.getDiaCobro() < Deuda.DIA_FIN_DE_MES) {
                etDiaCobro.setText(String.valueOf(d.getDiaCobro()));
            }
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
                String yaPagadoStr = etYaPagado != null && etYaPagado.getText() != null ? etYaPagado.getText().toString().trim() : "";
                double yaPagadoNum = yaPagadoStr.isEmpty() ? 0.0 : CalculoDeuda.parsearMonto(yaPagadoStr);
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
                if (yaPagadoNum < 0 || yaPagadoNum > montoNum) {
                    Toast.makeText(getContext(), "Lo ya pagado no puede ser mayor al monto de la deuda", Toast.LENGTH_SHORT).show();
                    return;
                }
                String diaStr = etDiaCobro != null && etDiaCobro.getText() != null ? etDiaCobro.getText().toString().trim() : "";
                int diaCobro;
                if (pagoUnico) {
                    diaCobro = 0;
                } else if (diaStr.isEmpty()) {
                    // Vacío: bancarias a fin de mes; personales en cuotas, el día en que se registró
                    diaCobro = "Bancaria".equals(tipoSel) ? Deuda.DIA_FIN_DE_MES : 0;
                } else {
                    try {
                        diaCobro = Integer.parseInt(diaStr);
                    } catch (NumberFormatException e) {
                        diaCobro = -1;
                    }
                    if (diaCobro < 1 || diaCobro > 31) {
                        Toast.makeText(getContext(), "El día de cobro debe estar entre 1 y 31", Toast.LENGTH_SHORT).show();
                        return;
                    }
                }
                if (!pagoUnico && cuotaNum > montoNum) {
                    Toast.makeText(getContext(), "La cuota no puede ser mayor al monto de la deuda", Toast.LENGTH_SHORT).show();
                    return;
                }

                // En pago único la "cuota" es el monto completo
                double cuotaFinal = pagoUnico ? montoNum : cuotaNum;
                String modoPago = pagoUnico ? Deuda.MODO_UNICO : Deuda.MODO_CUOTAS;
                if (pagoUnico) tieneInteres = false;
                double tasa = tieneInteres ? CalculoDeuda.parsearMonto(tasaStr) : 0.0;

                if (esEdicion) {
                    Deuda d = listaDeudas.get(posicion);
                    d.setNombre(nombre);
                    d.setMontoTotal(montoNum);
                    d.setTipoDeuda(tipoSel);
                    d.setTieneInteres(tieneInteres);
                    d.setTasaInteresAnual(tasa);
                    d.setTiempoPlazo(plazo);
                    d.setUnidadTiempo(unidadSel);
                    d.setCuotaMensual(cuotaFinal);
                    d.setDescripcion(desc);
                    d.setModoPago(modoPago);
                    d.setYaPagadoInicial(yaPagadoNum);
                    d.setDiaCobro(diaCobro);

                    repositorio().actualizarDeuda(d);
                    refrescarTodo();
                    Toast.makeText(getContext(), "Deuda actualizada", Toast.LENGTH_SHORT).show();
                } else {
                    Deuda nuevaDeuda = new Deuda(nombre, montoNum, tipoSel, tieneInteres, tasa, plazo, unidadSel, cuotaFinal, desc);
                    nuevaDeuda.setModoPago(modoPago);
                    nuevaDeuda.setYaPagadoInicial(yaPagadoNum);
                    nuevaDeuda.setDiaCobro(diaCobro);
                    nuevaDeuda.setFechaCreacionMillis(System.currentTimeMillis());
                    listaDeudas.add(0, nuevaDeuda);
                    repositorio().insertarDeuda(nuevaDeuda);

                    if (adaptador != null) {
                        adaptador.notifyItemInserted(0);
                        rvDeudas.scrollToPosition(0);
                    }
                    Toast.makeText(getContext(), "Deuda registrada", Toast.LENGTH_SHORT).show();
                }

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
        TextView tvResumenPagos = dialogView.findViewById(R.id.tvResumenPagos);
        LinearLayout contenedorPagos = dialogView.findViewById(R.id.contenedorPagosDeuda);
        MaterialButton btnRegistrarPago = dialogView.findViewById(R.id.btnRegistrarPago);

        // Asignación de datos calculando el saldo restante actual
        long ahora = System.currentTimeMillis();
        EstadoDeuda estado = EstadoDeuda.de(deuda, pagosDe(deuda.getId()), ahora);
        double montoRestante = estado.saldo();

        if (tvTipoBadge != null) tvTipoBadge.setText(deuda.getTipoDeuda().toUpperCase());
        if (tvNombre != null) tvNombre.setText(deuda.getNombre());
        if (tvMonto != null) {
            tvMonto.setText(estado.saldada() ? "Saldada" : String.format(Locale.US, "- $%,.2f", montoRestante));
        }

        if (tvCuota != null) {
            double cuotaPactada = deuda.getCuotaMensual();
            String cuotaVal;
            if (deuda.esPagoUnico()) {
                cuotaVal = String.format(Locale.US, "Pago único de $%,.2f", deuda.getMontoTotal());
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

        // Sección de pagos: se vuelve a dibujar cada vez que cambia algo
        Runnable[] redibujar = new Runnable[1];
        redibujar[0] = () -> {
            EstadoDeuda e = EstadoDeuda.de(deuda, pagosDe(deuda.getId()), System.currentTimeMillis());
            if (tvMonto != null) {
                tvMonto.setText(e.saldada() ? "Saldada" : String.format(Locale.US, "- $%,.2f", e.saldo()));
            }
            if (tvResumenPagos != null) {
                String sig;
                if (e.saldada()) {
                    sig = "Deuda saldada";
                } else if (e.proximaCuota() != null) {
                    sig = "Próxima: " + TextosDeuda.dinero(e.proximaCuota().montoPendiente)
                            + " el " + TextosDeuda.fecha(e.proximaCuota().fechaVencimiento);
                } else {
                    sig = "";
                }
                tvResumenPagos.setText("Pagado: " + TextosDeuda.dinero(e.totalPagado())
                        + " · Saldo: " + TextosDeuda.dinero(e.saldo()) + (sig.isEmpty() ? "" : "\n" + sig));
            }
            if (contenedorPagos != null) {
                contenedorPagos.removeAllViews();
                List<Pago> propios = pagosDe(deuda.getId());
                if (propios.isEmpty()) {
                    TextView vacio = new TextView(getContext());
                    vacio.setText("Sin pagos registrados");
                    vacio.setTextColor(Color.parseColor("#8E8E93"));
                    vacio.setTextSize(13);
                    contenedorPagos.addView(vacio);
                }
                float dpi = getResources().getDisplayMetrics().density;
                for (Pago p : propios) {
                    View fila = crearFilaPago(TextosDeuda.fecha(p.getFechaMillis()),
                            TextosDeuda.dinero(p.getMonto()), () -> editarPago(p, redibujar[0]));
                    LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                            ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
                    lp.setMargins((int) (4 * dpi), (int) (2 * dpi), (int) (4 * dpi), (int) (8 * dpi));
                    contenedorPagos.addView(fila, lp);
                }
            }
            if (btnRegistrarPago != null) btnRegistrarPago.setEnabled(!e.saldada());
        };
        redibujar[0].run();

        if (btnRegistrarPago != null) {
            btnRegistrarPago.setOnClickListener(v -> {
                EstadoDeuda e = EstadoDeuda.de(deuda, pagosDe(deuda.getId()), System.currentTimeMillis());
                double sugerido = e.proximaCuota() != null ? e.proximaCuota().montoPendiente : e.saldo();
                DialogosPago.mostrar(getContext(), "Registrar pago", sugerido, System.currentTimeMillis(),
                        "Registrar", (monto, fecha) -> {
                            Pago nuevo = new Pago(deuda.getId(), monto, fecha);
                            com.example.frgmentsbottomnav.notif.AvisosInmediatos.alRegistrarPago(
                                    requireContext(), deuda, pagosDe(deuda.getId()), nuevo);
                            listaPagos.add(nuevo);
                            repositorio().insertarPago(nuevo);
                            refrescarTodo();
                            redibujar[0].run();
                        }, null);
            });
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
            btnEliminar.setOnClickListener(v -> DialogosPago.confirmar(getContext(), "¿Eliminar deuda?",
                    "Se borrará \"" + deuda.getNombre() + "\" junto con su historial de pagos. No se puede deshacer.",
                    "Eliminar", () -> {
                        listaDeudas.remove(deuda);
                        listaPagos.removeAll(pagosDe(deuda.getId()));
                        repositorio().eliminarDeuda(deuda);
                        refrescarTodo();
                        if (getContext() != null) {
                            Toast.makeText(getContext(), "Deuda eliminada", Toast.LENGTH_SHORT).show();
                        }
                        dialog.dismiss();
                    }));
        }

        dialog.show();
    }
}