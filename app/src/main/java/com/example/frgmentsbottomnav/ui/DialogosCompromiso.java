package com.example.frgmentsbottomnav.ui;

import android.app.AlertDialog;
import android.content.Context;
import android.graphics.Color;
import android.text.InputType;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.Toast;

import com.example.frgmentsbottomnav.Modelo.Compromiso;
import com.example.frgmentsbottomnav.util.CalculoDeuda;
import com.google.android.material.button.MaterialButton;

/** Editar o eliminar un gasto fijo / suscripción. */
public final class DialogosCompromiso {

    public static final String GASTO_FIJO = "Gasto Fijo";
    public static final String SUSCRIPCION = "Suscripción";

    public interface AlGuardar {
        void guardar(String nombre, double monto, String tipo);
    }

    private DialogosCompromiso() {}

    private static void pintarTipo(MaterialButton fijo, MaterialButton susc, String tipo) {
        boolean esFijo = GASTO_FIJO.equals(tipo);
        fijo.setBackgroundTintList(android.content.res.ColorStateList.valueOf(
                esFijo ? Color.parseColor("#961919") : Color.TRANSPARENT));
        susc.setBackgroundTintList(android.content.res.ColorStateList.valueOf(
                esFijo ? Color.TRANSPARENT : Color.parseColor("#961919")));
    }

    public static void editar(Context ctx, Compromiso comp, AlGuardar alGuardar, Runnable alEliminar) {
        LinearLayout c = DialogosPago.contenedor(ctx, "Editar compromiso");

        EditText etNombre = DialogosPago.agregarCampo(ctx, c, "Nombre", comp.getNombre(),
                InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_CAP_SENTENCES);
        EditText etMonto = DialogosPago.agregarCampo(ctx, c, "Monto mensual ($)",
                String.format(java.util.Locale.US, "%.2f", comp.getMonto()),
                InputType.TYPE_CLASS_NUMBER | InputType.TYPE_NUMBER_FLAG_DECIMAL);

        final String[] tipo = {SUSCRIPCION.equalsIgnoreCase(comp.getTipo()) ? SUSCRIPCION : GASTO_FIJO};
        LinearLayout filaTipo = new LinearLayout(ctx);
        filaTipo.setOrientation(LinearLayout.HORIZONTAL);
        LinearLayout.LayoutParams pt = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        pt.topMargin = DialogosPago.dp(ctx, 12);
        MaterialButton bFijo = DialogosPago.botonBorde(ctx, GASTO_FIJO, Paleta.texto(ctx));
        MaterialButton bSusc = DialogosPago.botonBorde(ctx, SUSCRIPCION, Paleta.texto(ctx));
        filaTipo.addView(bFijo, DialogosPago.mitad(ctx, false));
        filaTipo.addView(bSusc, DialogosPago.mitad(ctx, true));
        c.addView(filaTipo, pt);
        pintarTipo(bFijo, bSusc, tipo[0]);
        bFijo.setOnClickListener(v -> { tipo[0] = GASTO_FIJO; pintarTipo(bFijo, bSusc, tipo[0]); });
        bSusc.setOnClickListener(v -> { tipo[0] = SUSCRIPCION; pintarTipo(bFijo, bSusc, tipo[0]); });

        DialogosPago.agregarNota(ctx, c, "El monto es un promedio mensual: puede ser menor o mayor según tu consumo.");

        LinearLayout fila = new LinearLayout(ctx);
        fila.setOrientation(LinearLayout.HORIZONTAL);
        LinearLayout.LayoutParams pf = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        pf.topMargin = DialogosPago.dp(ctx, 20);
        MaterialButton cancelar = DialogosPago.botonBorde(ctx, "Cancelar", Paleta.textoSuave(ctx));
        MaterialButton guardar = DialogosPago.botonLleno(ctx, "Guardar", Color.parseColor("#961919"));
        fila.addView(cancelar, DialogosPago.mitad(ctx, false));
        fila.addView(guardar, DialogosPago.mitad(ctx, true));
        c.addView(fila, pf);

        MaterialButton eliminar = DialogosPago.botonBorde(ctx, "Eliminar", Paleta.rojoSuave(ctx));
        LinearLayout.LayoutParams pe = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        pe.topMargin = DialogosPago.dp(ctx, 8);
        c.addView(eliminar, pe);

        AlertDialog d = DialogosPago.mostrarContenedor(ctx, c);
        cancelar.setOnClickListener(v -> d.dismiss());
        guardar.setOnClickListener(v -> {
            String nombre = etNombre.getText().toString().trim();
            double monto = CalculoDeuda.parsearMonto(etMonto.getText().toString());
            if (nombre.isEmpty() || monto <= 0) {
                Toast.makeText(ctx, "Escribe un nombre y un monto mayor a 0", Toast.LENGTH_SHORT).show();
                return;
            }
            alGuardar.guardar(nombre, monto, tipo[0]);
            d.dismiss();
        });
        eliminar.setOnClickListener(v -> DialogosPago.confirmar(ctx, "¿Eliminar compromiso?",
                "Se borrará \"" + comp.getNombre() + "\". No se puede deshacer.", "Eliminar", () -> {
                    alEliminar.run();
                    d.dismiss();
                }));
    }
}
