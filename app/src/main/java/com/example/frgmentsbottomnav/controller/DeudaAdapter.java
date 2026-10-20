package com.example.frgmentsbottomnav.controller;

import android.graphics.Color;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;
import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.example.frgmentsbottomnav.Modelo.Deuda;
import com.example.frgmentsbottomnav.R;

import java.util.Calendar;
import java.util.List;
import java.util.Locale;

public class DeudaAdapter extends RecyclerView.Adapter<DeudaAdapter.DeudaViewHolder> {

    private final List<Deuda> listaDeudas;
    private OnItemClickListener listener;

    // Interfaz para gestionar el clic sobre un ítem
    public interface OnItemClickListener {
        void onItemClick(int position);
    }

    public void setOnItemClickListener(OnItemClickListener listener) {
        this.listener = listener;
    }

    public DeudaAdapter(List<Deuda> listaDeudas) {
        this.listaDeudas = listaDeudas;
    }

    @NonNull
    @Override
    public DeudaViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_transferencia, parent, false);
        return new DeudaViewHolder(view, listener);
    }

    @Override
    public void onBindViewHolder(@NonNull DeudaViewHolder holder, int position) {
        Deuda deuda = listaDeudas.get(position);

        holder.txtNombre.setText(deuda.getNombre());

        // Calculamos el monto restante actual en lugar de mostrar el monto total estático
        double montoRestante = calcularMontoRestante(deuda);
        holder.txtMonto.setText(String.format(Locale.US, "- $%,.2f", montoRestante));

        if (deuda.getNombre() != null && !deuda.getNombre().isEmpty()) {
            holder.txtInicial.setText(deuda.getNombre().substring(0, 1).toUpperCase());
        }

        // Lógica de visualización de plazo y estilo
        int plazo = deuda.getTiempoPlazo();
        String unidad = deuda.getUnidadTiempo(); // "Días", "Meses" o "Años"

        boolean esUrgente = unidad != null && unidad.equalsIgnoreCase("Días") && plazo <= 7;

        if (esUrgente) {
            holder.txtDetalle.setText("⚠️ ¡Vence pronto! Plazo: " + plazo + " " + unidad);
            holder.txtDetalle.setTextColor(Color.parseColor("#FF453A")); // Rojo urgente
            holder.txtMonto.setTextColor(Color.parseColor("#FF453A"));
            holder.txtInicial.setTextColor(Color.parseColor("#FF453A"));
        } else {
            String tipo = deuda.getTipoDeuda() != null ? deuda.getTipoDeuda() : "Deuda";
            String unidadStr = unidad != null ? unidad : "Meses";
            holder.txtDetalle.setText(tipo + " • Plazo: " + plazo + " " + unidadStr);
            holder.txtDetalle.setTextColor(Color.parseColor("#8E8E93")); // Gris secundario
            holder.txtMonto.setTextColor(Color.parseColor("#961919"));   // Rojo base
            holder.txtInicial.setTextColor(Color.parseColor("#961919"));
        }
    }

    @Override
    public int getItemCount() {
        return listaDeudas != null ? listaDeudas.size() : 0;
    }

    /**
     * Calcula dinámicamente el monto restante descontando las cuotas
     * transcurridas desde la fecha de creación de la deuda.
     */
    private double calcularMontoRestante(Deuda d) {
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

    public static class DeudaViewHolder extends RecyclerView.ViewHolder {
        TextView txtNombre, txtDetalle, txtMonto, txtInicial;

        public DeudaViewHolder(@NonNull View itemView, final OnItemClickListener listener) {
            super(itemView);
            txtNombre = itemView.findViewById(R.id.txtNombreTransferencia);
            txtDetalle = itemView.findViewById(R.id.txtDetalleFecha);
            txtMonto = itemView.findViewById(R.id.txtMontoTransferencia);
            txtInicial = itemView.findViewById(R.id.txtInicialIcono);

            itemView.setOnClickListener(v -> {
                if (listener != null) {
                    int position = getAdapterPosition();
                    if (position != RecyclerView.NO_POSITION) {
                        listener.onItemClick(position);
                    }
                }
            });
        }
    }
}