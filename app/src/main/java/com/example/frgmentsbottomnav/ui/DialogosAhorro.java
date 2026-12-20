package com.example.frgmentsbottomnav.ui;

import android.app.AlertDialog;
import android.app.DatePickerDialog;
import android.content.Context;
import android.graphics.Color;
import android.text.InputType;
import android.view.View;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import com.example.frgmentsbottomnav.R;
import com.example.frgmentsbottomnav.Modelo.Meta;
import com.example.frgmentsbottomnav.Modelo.MovimientoAhorro;
import com.example.frgmentsbottomnav.util.CalculoDeuda;
import com.google.android.material.button.MaterialButton;

import java.util.Calendar;
import java.util.Locale;

/** Diálogos de la pestaña Ahorros: crear/editar meta y registrar aporte o retiro. */
public final class DialogosAhorro {

    public static final String VERDE = "#1E7B3A";       // botones (verde apagado, combina con negro)
    public static final String VERDE_TEXTO = "#30D158"; // montos y acentos

    public interface AlGuardarMeta {
        void guardar(String nombre, double objetivo, long fechaObjetivoMillis);
    }

    public interface AlGuardarMovimiento {
        void guardar(double monto, long fechaMillis, String nota);
    }

    private DialogosAhorro() {}

    private static String textoFechaObjetivo(long fecha) {
        return fecha > 0 ? TextosDeuda.fecha(fecha) + "   ▾  cambiar" : "Sin fecha objetivo   ▾  elegir";
    }

    /** Crear (meta == null) o editar una meta. alEliminar solo se usa al editar. */
    public static void meta(Context ctx, Meta meta, AlGuardarMeta alGuardar, Runnable alEliminar) {
        boolean editando = meta != null;
        LinearLayout c = DialogosPago.contenedor(ctx, editando ? "Editar meta" : "Nueva meta de ahorro");

        EditText etNombre = DialogosPago.agregarCampo(ctx, c, "¿Para qué estás ahorrando?",
                editando ? meta.getNombre() : "",
                InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_CAP_SENTENCES);
        etNombre.setHint("ej. Moto nueva");
        etNombre.setHintTextColor(Color.parseColor("#636366"));
        EditText etObjetivo = DialogosPago.agregarCampo(ctx, c, "Cuánto necesitas juntar ($)",
                editando ? String.format(Locale.US, "%.2f", meta.getObjetivo()) : "",
                InputType.TYPE_CLASS_NUMBER | InputType.TYPE_NUMBER_FLAG_DECIMAL);

        TextView lbl = new TextView(ctx);
        lbl.setText("Fecha objetivo (opcional)");
        lbl.setTextColor(Color.parseColor("#8E8E93"));
        lbl.setTextSize(12);
        lbl.setPadding(0, DialogosPago.dp(ctx, 12), 0, DialogosPago.dp(ctx, 4));
        c.addView(lbl);

        final long[] fecha = {editando ? meta.getFechaObjetivoMillis() : 0L};
        LinearLayout filaFecha = new LinearLayout(ctx);
        filaFecha.setOrientation(LinearLayout.HORIZONTAL);
        filaFecha.setGravity(android.view.Gravity.CENTER_VERTICAL);
        TextView tvFecha = new TextView(ctx);
        tvFecha.setBackgroundResource(R.drawable.bg_campo);
        tvFecha.setTextColor(Color.WHITE);
        tvFecha.setTextSize(16);
        tvFecha.setPadding(DialogosPago.dp(ctx, 14), DialogosPago.dp(ctx, 12),
                DialogosPago.dp(ctx, 14), DialogosPago.dp(ctx, 12));
        tvFecha.setText(textoFechaObjetivo(fecha[0]));
        filaFecha.addView(tvFecha, new LinearLayout.LayoutParams(0,
                LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
        MaterialButton quitar = DialogosPago.botonBorde(ctx, "Quitar", Color.parseColor("#D1D1D6"));
        LinearLayout.LayoutParams pq = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        pq.setMarginStart(DialogosPago.dp(ctx, 8));
        filaFecha.addView(quitar, pq);
        c.addView(filaFecha);

        tvFecha.setOnClickListener((View v) -> {
            Calendar cal = Calendar.getInstance();
            cal.setTimeInMillis(fecha[0] > 0 ? fecha[0] : System.currentTimeMillis());
            DatePickerDialog sel = new DatePickerDialog(ctx, (vista, anio, mes, dia) -> {
                Calendar e = Calendar.getInstance();
                e.set(anio, mes, dia, 12, 0, 0);
                e.set(Calendar.MILLISECOND, 0);
                fecha[0] = e.getTimeInMillis();
                tvFecha.setText(textoFechaObjetivo(fecha[0]));
            }, cal.get(Calendar.YEAR), cal.get(Calendar.MONTH), cal.get(Calendar.DAY_OF_MONTH));
            sel.getDatePicker().setMinDate(System.currentTimeMillis()); // la meta es a futuro
            sel.show();
        });
        quitar.setOnClickListener(v -> {
            fecha[0] = 0L;
            tvFecha.setText(textoFechaObjetivo(0L));
        });

        LinearLayout fila = new LinearLayout(ctx);
        fila.setOrientation(LinearLayout.HORIZONTAL);
        LinearLayout.LayoutParams pf = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        pf.topMargin = DialogosPago.dp(ctx, 20);
        MaterialButton cancelar = DialogosPago.botonBorde(ctx, "Cancelar", Color.parseColor("#D1D1D6"));
        MaterialButton guardar = DialogosPago.botonLleno(ctx, editando ? "Guardar" : "Crear meta",
                Color.parseColor(VERDE));
        fila.addView(cancelar, DialogosPago.mitad(ctx, false));
        fila.addView(guardar, DialogosPago.mitad(ctx, true));
        c.addView(fila, pf);

        AlertDialog d = DialogosPago.mostrarContenedor(ctx, c);
        cancelar.setOnClickListener(v -> d.dismiss());
        guardar.setOnClickListener(v -> {
            String nombre = etNombre.getText().toString().trim();
            double objetivo = CalculoDeuda.parsearMonto(etObjetivo.getText().toString());
            if (nombre.isEmpty()) {
                Toast.makeText(ctx, "Escribe para qué estás ahorrando", Toast.LENGTH_SHORT).show();
                return;
            }
            if (objetivo <= 0) {
                Toast.makeText(ctx, "El objetivo debe ser mayor a 0", Toast.LENGTH_SHORT).show();
                return;
            }
            alGuardar.guardar(nombre, objetivo, fecha[0]);
            d.dismiss();
        });
    }

    /**
     * Registrar o editar un aporte o retiro.
     * @param maximo para retiros: lo disponible en la meta (ignorado si es negativo o es aporte)
     * @param alDeshacer si no es null aparece el botón para borrar el movimiento
     */
    public static void movimiento(Context ctx, String titulo, boolean esRetiro, double montoInicial,
                                  long fechaInicial, String notaInicial, double maximo,
                                  AlGuardarMovimiento alGuardar, Runnable alDeshacer) {
        LinearLayout c = DialogosPago.contenedor(ctx, titulo);

        if (esRetiro && maximo >= 0) {
            DialogosPago.agregarNota(ctx, c, "Disponible en esta meta: " + TextosDeuda.dinero(maximo));
        }
        EditText etMonto = DialogosPago.agregarCampo(ctx, c, esRetiro ? "Monto retirado" : "Monto aportado",
                montoInicial > 0 ? String.format(Locale.US, "%.2f", montoInicial) : "",
                InputType.TYPE_CLASS_NUMBER | InputType.TYPE_NUMBER_FLAG_DECIMAL);
        etMonto.setSelectAllOnFocus(true);

        final long[] fecha = {fechaInicial};
        DialogosPago.agregarFecha(ctx, c, "Fecha", fecha);

        EditText etNota = DialogosPago.agregarCampo(ctx, c,
                esRetiro ? "¿Para qué lo sacaste?" : "Nota (opcional)",
                notaInicial == null ? "" : notaInicial,
                InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_CAP_SENTENCES);
        etNota.setHint(esRetiro ? "ej. freno de la moto" : "ej. quincena");
        etNota.setHintTextColor(Color.parseColor("#636366"));

        LinearLayout fila = new LinearLayout(ctx);
        fila.setOrientation(LinearLayout.HORIZONTAL);
        LinearLayout.LayoutParams pf = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        pf.topMargin = DialogosPago.dp(ctx, 20);
        MaterialButton cancelar = DialogosPago.botonBorde(ctx, "Cancelar", Color.parseColor("#D1D1D6"));
        MaterialButton guardar = DialogosPago.botonLleno(ctx, esRetiro ? "Retirar" : "Aportar",
                Color.parseColor(esRetiro ? "#961919" : VERDE));
        fila.addView(cancelar, DialogosPago.mitad(ctx, false));
        fila.addView(guardar, DialogosPago.mitad(ctx, true));
        c.addView(fila, pf);

        MaterialButton deshacer = null;
        if (alDeshacer != null) {
            deshacer = DialogosPago.botonBorde(ctx, "Eliminar este movimiento", Color.parseColor("#FF6961"));
            LinearLayout.LayoutParams pd = new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
            pd.topMargin = DialogosPago.dp(ctx, 8);
            c.addView(deshacer, pd);
        }

        AlertDialog d = DialogosPago.mostrarContenedor(ctx, c);
        cancelar.setOnClickListener(v -> d.dismiss());
        guardar.setOnClickListener(v -> {
            double monto = CalculoDeuda.parsearMonto(etMonto.getText().toString());
            String nota = etNota.getText().toString().trim();
            if (monto <= 0) {
                Toast.makeText(ctx, "Escribe un monto mayor a 0", Toast.LENGTH_SHORT).show();
                return;
            }
            if (esRetiro && maximo >= 0 && monto > maximo + 0.005) {
                Toast.makeText(ctx, "No puedes retirar más de " + TextosDeuda.dinero(maximo), Toast.LENGTH_SHORT).show();
                return;
            }
            if (esRetiro && nota.isEmpty()) {
                Toast.makeText(ctx, "Cuéntame para qué lo sacaste", Toast.LENGTH_SHORT).show();
                return;
            }
            alGuardar.guardar(monto, fecha[0], nota);
            d.dismiss();
        });
        if (deshacer != null) {
            deshacer.setOnClickListener(v -> DialogosPago.confirmar(ctx, "¿Eliminar este movimiento?",
                    "Lo ahorrado en la meta se recalculará.", "Eliminar", () -> {
                        alDeshacer.run();
                        d.dismiss();
                    }));
        }
    }

    /** Tipo de movimiento → texto corto para listas. */
    public static String etiqueta(MovimientoAhorro m) {
        return m.esRetiro() ? "Retiro" : "Aporte";
    }
}
