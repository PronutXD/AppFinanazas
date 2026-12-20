package com.example.frgmentsbottomnav.ui;

import android.app.AlertDialog;
import android.app.DatePickerDialog;
import android.content.Context;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.ColorDrawable;
import android.text.InputType;
import android.view.Gravity;
import android.view.View;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import com.example.frgmentsbottomnav.R;
import com.example.frgmentsbottomnav.util.CalculoDeuda;
import com.google.android.material.button.MaterialButton;

import java.util.Calendar;
import java.util.Locale;

/** Diálogos para confirmar, editar o deshacer un pago (con botones y campos bien visibles). */
public final class DialogosPago {

    public interface AlGuardar {
        void guardar(double monto, long fechaMillis);
    }

    private DialogosPago() {}

    public static int dp(Context ctx, int v) {
        return (int) (v * ctx.getResources().getDisplayMetrics().density);
    }

    /** Botón lleno (acción principal). */
    public static MaterialButton botonLleno(Context ctx, String texto, int color) {
        MaterialButton b = new MaterialButton(ctx);
        b.setText(texto);
        b.setAllCaps(false);
        b.setTextColor(Color.WHITE);
        b.setBackgroundTintList(android.content.res.ColorStateList.valueOf(color));
        return b;
    }

    /** Botón con borde (acción secundaria). */
    public static MaterialButton botonBorde(Context ctx, String texto, int colorTexto) {
        MaterialButton b = new MaterialButton(ctx, null,
                com.google.android.material.R.attr.materialButtonOutlinedStyle);
        b.setText(texto);
        b.setAllCaps(false);
        b.setTextColor(colorTexto);
        b.setStrokeColor(android.content.res.ColorStateList.valueOf((colorTexto == Paleta.rojoSuave(ctx) ? Color.parseColor("#961919") : Paleta.textoTenue(ctx))));
        b.setStrokeWidth(dp(ctx, 1));
        return b;
    }

    public static LinearLayout.LayoutParams mitad(Context ctx, boolean ultimo) {
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(0,
                LinearLayout.LayoutParams.WRAP_CONTENT, 1f);
        if (!ultimo) p.setMarginEnd(dp(ctx, 8));
        return p;
    }

    /** Contenedor oscuro con título; el diálogo usa fondo transparente para mostrar las esquinas. */
    public static LinearLayout contenedor(Context ctx, String titulo) {
        LinearLayout c = new LinearLayout(ctx);
        c.setOrientation(LinearLayout.VERTICAL);
        c.setBackgroundResource(R.drawable.bg_dialogo);
        c.setPadding(dp(ctx, 20), dp(ctx, 20), dp(ctx, 20), dp(ctx, 16));
        TextView t = new TextView(ctx);
        t.setText(titulo);
        t.setTextColor(Paleta.texto(ctx));
        t.setTextSize(18);
        t.setTypeface(null, Typeface.BOLD);
        c.addView(t);
        return c;
    }

    public static AlertDialog mostrarContenedor(Context ctx, LinearLayout contenido) {
        AlertDialog d = new AlertDialog.Builder(ctx).setView(contenido).create();
        if (d.getWindow() != null) d.getWindow().setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));
        d.show();
        return d;
    }

    /** Etiqueta pequeña + campo con borde dentro de un diálogo. */
    public static EditText agregarCampo(Context ctx, LinearLayout c, String etiqueta, String valor, int inputType) {
        TextView lbl = new TextView(ctx);
        lbl.setText(etiqueta);
        lbl.setTextColor(Color.parseColor("#8E8E93"));
        lbl.setTextSize(12);
        lbl.setPadding(0, dp(ctx, 12), 0, dp(ctx, 4));
        c.addView(lbl);
        EditText et = new EditText(ctx);
        et.setInputType(inputType);
        et.setBackgroundResource(R.drawable.bg_campo);
        et.setTextColor(Paleta.texto(ctx));
        et.setTextSize(16);
        et.setPadding(dp(ctx, 14), dp(ctx, 12), dp(ctx, 14), dp(ctx, 12));
        et.setText(valor);
        c.addView(et);
        return et;
    }

    /** Nota pequeña en gris. */
    public static void agregarNota(Context ctx, LinearLayout c, String texto) {
        TextView t = new TextView(ctx);
        t.setText(texto);
        t.setTextColor(Color.parseColor("#8E8E93"));
        t.setTextSize(12);
        t.setPadding(0, dp(ctx, 10), 0, 0);
        c.addView(t);
    }

    /** Campo de fecha con selector (no permite fechas futuras). El valor queda en fecha[0]. */
    static void agregarFecha(Context ctx, LinearLayout c, String etiqueta, long[] fecha) {
        TextView lbl = new TextView(ctx);
        lbl.setText(etiqueta);
        lbl.setTextColor(Color.parseColor("#8E8E93"));
        lbl.setTextSize(12);
        lbl.setPadding(0, dp(ctx, 12), 0, dp(ctx, 4));
        c.addView(lbl);
        TextView tv = new TextView(ctx);
        tv.setBackgroundResource(R.drawable.bg_campo);
        tv.setTextColor(Paleta.texto(ctx));
        tv.setTextSize(16);
        tv.setPadding(dp(ctx, 14), dp(ctx, 12), dp(ctx, 14), dp(ctx, 12));
        tv.setText(TextosDeuda.fecha(fecha[0]) + "   ▾  cambiar");
        tv.setOnClickListener(v -> {
            Calendar cal = Calendar.getInstance();
            cal.setTimeInMillis(fecha[0]);
            DatePickerDialog sel = new DatePickerDialog(ctx, (vista, anio, mes, dia) -> {
                Calendar e = Calendar.getInstance();
                e.set(anio, mes, dia, 12, 0, 0);
                e.set(Calendar.MILLISECOND, 0);
                fecha[0] = e.getTimeInMillis();
                tv.setText(TextosDeuda.fecha(fecha[0]) + "   ▾  cambiar");
            }, cal.get(Calendar.YEAR), cal.get(Calendar.MONTH), cal.get(Calendar.DAY_OF_MONTH));
            sel.getDatePicker().setMaxDate(System.currentTimeMillis());
            sel.show();
        });
        c.addView(tv);
    }

    /** Pregunta Sí/No con botones visibles. */
    public static void confirmar(Context ctx, String titulo, String mensaje, String textoOk, Runnable alConfirmar) {
        LinearLayout c = contenedor(ctx, titulo);
        TextView m = new TextView(ctx);
        m.setText(mensaje);
        m.setTextColor(Paleta.textoSuave(ctx));
        m.setTextSize(14);
        m.setPadding(0, dp(ctx, 8), 0, dp(ctx, 16));
        c.addView(m);

        LinearLayout fila = new LinearLayout(ctx);
        fila.setOrientation(LinearLayout.HORIZONTAL);
        MaterialButton cancelar = botonBorde(ctx, "Cancelar", Paleta.textoSuave(ctx));
        MaterialButton ok = botonLleno(ctx, textoOk, Color.parseColor("#C62828"));
        fila.addView(cancelar, mitad(ctx, false));
        fila.addView(ok, mitad(ctx, true));
        c.addView(fila);

        AlertDialog d = mostrarContenedor(ctx, c);
        cancelar.setOnClickListener(v -> d.dismiss());
        ok.setOnClickListener(v -> {
            d.dismiss();
            alConfirmar.run();
        });
    }

    /**
     * @param alDeshacer si no es null, aparece el botón "Deshacer pago" (pide confirmación).
     */
    public static void mostrar(Context ctx, String titulo, double montoInicial, long fechaInicial,
                               String textoGuardar, AlGuardar alGuardar, Runnable alDeshacer) {
        LinearLayout c = contenedor(ctx, titulo);

        TextView lblMonto = new TextView(ctx);
        lblMonto.setText("Monto pagado");
        lblMonto.setTextColor(Color.parseColor("#8E8E93"));
        lblMonto.setTextSize(12);
        lblMonto.setPadding(0, dp(ctx, 16), 0, dp(ctx, 4));
        c.addView(lblMonto);

        EditText etMonto = new EditText(ctx);
        etMonto.setInputType(InputType.TYPE_CLASS_NUMBER | InputType.TYPE_NUMBER_FLAG_DECIMAL);
        etMonto.setBackgroundResource(R.drawable.bg_campo);
        etMonto.setTextColor(Paleta.texto(ctx));
        etMonto.setTextSize(18);
        etMonto.setPadding(dp(ctx, 14), dp(ctx, 12), dp(ctx, 14), dp(ctx, 12));
        etMonto.setText(String.format(Locale.US, "%.2f", montoInicial));
        etMonto.setSelectAllOnFocus(true);
        c.addView(etMonto);

        TextView lblFecha = new TextView(ctx);
        lblFecha.setText("Fecha del pago");
        lblFecha.setTextColor(Color.parseColor("#8E8E93"));
        lblFecha.setTextSize(12);
        lblFecha.setPadding(0, dp(ctx, 12), 0, dp(ctx, 4));
        c.addView(lblFecha);

        final long[] fecha = {fechaInicial};
        TextView tvFecha = new TextView(ctx);
        tvFecha.setBackgroundResource(R.drawable.bg_campo);
        tvFecha.setTextColor(Paleta.texto(ctx));
        tvFecha.setTextSize(16);
        tvFecha.setGravity(Gravity.CENTER_VERTICAL);
        tvFecha.setPadding(dp(ctx, 14), dp(ctx, 12), dp(ctx, 14), dp(ctx, 12));
        tvFecha.setText(TextosDeuda.fecha(fecha[0]) + "   ▾  cambiar");
        tvFecha.setOnClickListener((View v) -> {
            Calendar cal = Calendar.getInstance();
            cal.setTimeInMillis(fecha[0]);
            DatePickerDialog selector = new DatePickerDialog(ctx, (vista, anio, mes, dia) -> {
                Calendar elegido = Calendar.getInstance();
                elegido.set(anio, mes, dia, 12, 0, 0);
                elegido.set(Calendar.MILLISECOND, 0);
                fecha[0] = elegido.getTimeInMillis();
                tvFecha.setText(TextosDeuda.fecha(fecha[0]) + "   ▾  cambiar");
            }, cal.get(Calendar.YEAR), cal.get(Calendar.MONTH), cal.get(Calendar.DAY_OF_MONTH));
            selector.getDatePicker().setMaxDate(System.currentTimeMillis()); // no se paga en el futuro
            selector.show();
        });
        c.addView(tvFecha);

        LinearLayout fila = new LinearLayout(ctx);
        fila.setOrientation(LinearLayout.HORIZONTAL);
        LinearLayout.LayoutParams pf = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        pf.topMargin = dp(ctx, 20);
        MaterialButton cancelar = botonBorde(ctx, "Cancelar", Paleta.textoSuave(ctx));
        MaterialButton guardar = botonLleno(ctx, textoGuardar, Color.parseColor("#961919"));
        fila.addView(cancelar, mitad(ctx, false));
        fila.addView(guardar, mitad(ctx, true));
        c.addView(fila, pf);

        MaterialButton deshacer = null;
        if (alDeshacer != null) {
            deshacer = botonBorde(ctx, "Deshacer este pago", Paleta.rojoSuave(ctx));
            LinearLayout.LayoutParams pd = new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
            pd.topMargin = dp(ctx, 8);
            c.addView(deshacer, pd);
        }

        AlertDialog dialogo = mostrarContenedor(ctx, c);
        cancelar.setOnClickListener(v -> dialogo.dismiss());
        guardar.setOnClickListener(v -> {
            double monto = CalculoDeuda.parsearMonto(etMonto.getText().toString());
            if (monto <= 0) {
                Toast.makeText(ctx, "Escribe un monto mayor a 0", Toast.LENGTH_SHORT).show();
                return; // el diálogo se queda abierto
            }
            alGuardar.guardar(monto, fecha[0]);
            dialogo.dismiss();
        });
        if (deshacer != null) {
            deshacer.setOnClickListener(v -> confirmar(ctx, "¿Deshacer este pago?",
                    "La cuota volverá a quedar pendiente.", "Deshacer", () -> {
                        alDeshacer.run();
                        dialogo.dismiss();
                    }));
        }
    }
}
