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
import com.example.frgmentsbottomnav.util.CalculoDeuda;

import java.text.SimpleDateFormat;
import java.util.Date;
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
        double montoRestante = CalculoDeuda.saldoRestante(deuda);
        holder.txtMonto.setText(String.format(Locale.US, "- $%,.2f", montoRestante));

        if (deuda.getNombre() != null && !deuda.getNombre().isEmpty()) {
            holder.txtInicial.setText(deuda.getNombre().substring(0, 1).toUpperCase());
        }

        // Lógica de visualización de plazo y estilo
        int plazo = deuda.getTiempoPlazo();
        String unidad = deuda.getUnidadTiempo(); // "Días", "Meses" o "Años"

        boolean esUrgente;
        String textoVencimiento = null;
        if (deuda.esPagoUnico()) {
            long venc = CalculoDeuda.fechaVencimiento(deuda);
            long sieteDias = 7L * 24 * 60 * 60 * 1000;
            esUrgente = venc != Long.MAX_VALUE && montoRestante > 0
                    && venc - System.currentTimeMillis() <= sieteDias;
            if (venc != Long.MAX_VALUE) {
                textoVencimiento = new SimpleDateFormat("dd/MM/yyyy", Locale.getDefault()).format(new Date(venc));
            }
        } else {
            esUrgente = unidad != null && unidad.equalsIgnoreCase("Días") && plazo <= 7;
        }

        if (esUrgente && deuda.esPagoUnico()) {
            holder.txtDetalle.setText("⚠️ ¡Vence pronto! Pago único: " + textoVencimiento);
            holder.txtDetalle.setTextColor(Color.parseColor("#FF453A"));
            holder.txtMonto.setTextColor(Color.parseColor("#FF453A"));
            holder.txtInicial.setTextColor(Color.parseColor("#FF453A"));
        } else if (deuda.esPagoUnico()) {
            String tipo = deuda.getTipoDeuda() != null ? deuda.getTipoDeuda() : "Deuda";
            holder.txtDetalle.setText(tipo + " • Pago único" + (textoVencimiento != null ? ": " + textoVencimiento : ""));
            holder.txtDetalle.setTextColor(Color.parseColor("#8E8E93"));
            holder.txtMonto.setTextColor(Color.parseColor("#961919"));
            holder.txtInicial.setTextColor(Color.parseColor("#961919"));
        } else if (esUrgente) {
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