package com.example.frgmentsbottomnav.ui;

import android.app.AlertDialog;
import android.app.DatePickerDialog;
import android.content.Context;
import android.text.InputType;
import android.view.View;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import com.example.frgmentsbottomnav.util.CalculoDeuda;

import java.util.Calendar;
import java.util.Locale;

/** Diálogo para confirmar, editar o deshacer un pago. */
public final class DialogosPago {

    public interface AlGuardar {
        void guardar(double monto, long fechaMillis);
    }

    private DialogosPago() {}

    /**
     * @param alDeshacer si no es null, aparece el botón "Deshacer pago" (pide confirmación).
     */
    public static void mostrar(Context ctx, String titulo, double montoInicial, long fechaInicial,
                               String textoGuardar, AlGuardar alGuardar, Runnable alDeshacer) {
        float d = ctx.getResources().getDisplayMetrics().density;
        int margen = (int) (20 * d);

        LinearLayout contenido = new LinearLayout(ctx);
        contenido.setOrientation(LinearLayout.VERTICAL);
        contenido.setPadding(margen, (int) (8 * d), margen, 0);

        EditText etMonto = new EditText(ctx);
        etMonto.setInputType(InputType.TYPE_CLASS_NUMBER | InputType.TYPE_NUMBER_FLAG_DECIMAL);
        etMonto.setHint("Monto pagado");
        etMonto.setText(String.format(Locale.US, "%.2f", montoInicial));
        etMonto.setSelectAllOnFocus(true);
        contenido.addView(etMonto);

        final long[] fecha = {fechaInicial};
        TextView tvFecha = new TextView(ctx);
        tvFecha.setTextSize(16);
        tvFecha.setPadding(0, (int) (16 * d), 0, (int) (8 * d));
        tvFecha.setText("Fecha: " + TextosDeuda.fecha(fecha[0]) + "  (toca para cambiar)");
        tvFecha.setOnClickListener((View v) -> {
            Calendar c = Calendar.getInstance();
            c.setTimeInMillis(fecha[0]);
            DatePickerDialog selector = new DatePickerDialog(ctx, (vista, anio, mes, dia) -> {
                Calendar elegido = Calendar.getInstance();
                elegido.set(anio, mes, dia, 12, 0, 0);
                elegido.set(Calendar.MILLISECOND, 0);
                fecha[0] = elegido.getTimeInMillis();
                tvFecha.setText("Fecha: " + TextosDeuda.fecha(fecha[0]) + "  (toca para cambiar)");
            }, c.get(Calendar.YEAR), c.get(Calendar.MONTH), c.get(Calendar.DAY_OF_MONTH));
            selector.getDatePicker().setMaxDate(System.currentTimeMillis()); // no se paga en el futuro
            selector.show();
        });
        contenido.addView(tvFecha);

        AlertDialog.Builder builder = new AlertDialog.Builder(ctx, android.R.style.Theme_DeviceDefault_Dialog_Alert)
                .setTitle(titulo)
                .setView(contenido)
                .setPositiveButton(textoGuardar, null)
                .setNegativeButton("Cancelar", null);
        if (alDeshacer != null) {
            builder.setNeutralButton("Deshacer pago", null);
        }

        AlertDialog dialogo = builder.create();
        dialogo.setOnShowListener(x -> {
            dialogo.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(v -> {
                double monto = CalculoDeuda.parsearMonto(etMonto.getText().toString());
                if (monto <= 0) {
                    Toast.makeText(ctx, "Escribe un monto mayor a 0", Toast.LENGTH_SHORT).show();
                    return; // el diálogo se queda abierto
                }
                alGuardar.guardar(monto, fecha[0]);
                dialogo.dismiss();
            });
            if (alDeshacer != null) {
                dialogo.getButton(AlertDialog.BUTTON_NEUTRAL).setOnClickListener(v ->
                        new AlertDialog.Builder(ctx, android.R.style.Theme_DeviceDefault_Dialog_Alert)
                                .setTitle("¿Deshacer este pago?")
                                .setMessage("La cuota volverá a quedar pendiente.")
                                .setPositiveButton("Deshacer", (dlg, which) -> {
                                    alDeshacer.run();
                                    dialogo.dismiss();
                                })
                                .setNegativeButton("Cancelar", null)
                                .show());
            }
        });
        dialogo.show();
    }
}
