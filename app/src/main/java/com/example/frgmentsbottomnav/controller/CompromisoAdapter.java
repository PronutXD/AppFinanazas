package com.example.frgmentsbottomnav.controller;

import com.example.frgmentsbottomnav.ui.Paleta;
import android.graphics.Color;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.example.frgmentsbottomnav.Modelo.Compromiso;
import com.example.frgmentsbottomnav.R;

import java.util.List;
import java.util.Locale;

public class CompromisoAdapter extends RecyclerView.Adapter<CompromisoAdapter.CompromisoViewHolder> {

    private final List<Compromiso> listaCompromisos;
    private OnItemClickListener listener;

    public interface OnItemClickListener {
        void onItemClick(int position);
    }

    public void setOnItemClickListener(OnItemClickListener listener) {
        this.listener = listener;
    }

    public CompromisoAdapter(List<Compromiso> listaCompromisos) {
        this.listaCompromisos = listaCompromisos;
    }

    @NonNull
    @Override
    public CompromisoViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_compromiso, parent, false);
        return new CompromisoViewHolder(view, listener);
    }

    @Override
    public void onBindViewHolder(@NonNull CompromisoViewHolder holder, int position) {
        Compromiso compromiso = listaCompromisos.get(position);

        // Asignación de datos
        holder.txtNombreCompromiso.setText(compromiso.getNombre());
        holder.txtMontoCompromiso.setText(String.format(Locale.US, "-$%.2f", compromiso.getMonto()));
        boolean esSuscripcion = "Suscripción".equalsIgnoreCase(compromiso.getTipo());
        holder.txtTipoCompromiso.setText(esSuscripcion ? compromiso.getTipo()
                : compromiso.getTipo() + " · promedio mensual");

        // Inicial para el avatar/icono
        if (compromiso.getNombre() != null && !compromiso.getNombre().trim().isEmpty()) {
            holder.txtInicialIcono.setText(compromiso.getNombre().trim().substring(0, 1).toUpperCase());
        } else {
            holder.txtInicialIcono.setText("?");
        }

        // Esquema semántico de colores
        if ("Suscripción".equalsIgnoreCase(compromiso.getTipo())) {
            // AMARILLO: Para servicios/suscripciones prescindibles
            int colorAmarillo = Paleta.amarillo(holder.itemView.getContext());
            holder.txtTipoCompromiso.setTextColor(Color.parseColor("#8E8E93")); // Gris secundario
            holder.txtMontoCompromiso.setTextColor(colorAmarillo);
            holder.txtInicialIcono.setTextColor(colorAmarillo);
            com.example.frgmentsbottomnav.ui.Sombras.aplicar(holder.itemView, colorAmarillo);
        } else {
            // AZUL: Para gastos fijos (transacciones neutras/necesarias)
            int colorAzul = Paleta.azul(holder.itemView.getContext());
            holder.txtTipoCompromiso.setTextColor(Color.parseColor("#8E8E93")); // Gris secundario
            holder.txtMontoCompromiso.setTextColor(colorAzul);
            holder.txtInicialIcono.setTextColor(colorAzul);
            com.example.frgmentsbottomnav.ui.Sombras.aplicar(holder.itemView, colorAzul);
        }
    }

    @Override
    public int getItemCount() {
        return listaCompromisos != null ? listaCompromisos.size() : 0;
    }

    public static class CompromisoViewHolder extends RecyclerView.ViewHolder {
        TextView txtNombreCompromiso, txtTipoCompromiso, txtMontoCompromiso, txtInicialIcono;

        public CompromisoViewHolder(@NonNull View itemView, final OnItemClickListener listener) {
            super(itemView);
            txtNombreCompromiso = itemView.findViewById(R.id.txtNombreCompromiso);
            txtTipoCompromiso = itemView.findViewById(R.id.txtTipoCompromiso);
            txtMontoCompromiso = itemView.findViewById(R.id.txtMontoCompromiso);
            txtInicialIcono = itemView.findViewById(R.id.txtInicialIcono);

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