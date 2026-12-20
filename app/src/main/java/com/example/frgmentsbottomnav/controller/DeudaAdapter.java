package com.example.frgmentsbottomnav.controller;

import com.example.frgmentsbottomnav.ui.Paleta;
import android.graphics.Color;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;
import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.example.frgmentsbottomnav.Modelo.Deuda;
import com.example.frgmentsbottomnav.Modelo.Pago;
import com.example.frgmentsbottomnav.R;
import com.example.frgmentsbottomnav.ui.TextosDeuda;
import com.example.frgmentsbottomnav.util.EstadoDeuda;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public class DeudaAdapter extends RecyclerView.Adapter<DeudaAdapter.DeudaViewHolder> {

    private final List<Deuda> listaDeudas;
    // Lista compartida con la pantalla: si ella la modifica, el adaptador ve los cambios.
    private List<Pago> pagos = new ArrayList<>();
    private OnItemClickListener listener;

    // Interfaz para gestionar el clic sobre un ítem
    public interface OnItemClickListener {
        void onItemClick(int position);
    }

    public void setOnItemClickListener(OnItemClickListener listener) {
        this.listener = listener;
    }

    public void setPagos(List<Pago> pagos) {
        this.pagos = pagos != null ? pagos : new ArrayList<>();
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
        long ahora = System.currentTimeMillis();

        List<Pago> delaDeuda = new ArrayList<>();
        for (Pago p : pagos) {
            if (p.getDeudaId() == deuda.getId()) delaDeuda.add(p);
        }
        EstadoDeuda estado = EstadoDeuda.de(deuda, delaDeuda, ahora);

        holder.txtNombre.setText(deuda.getNombre());
        // Lo que falta por pagar (monto - lo ya pagado)
        holder.txtMonto.setText(String.format(Locale.US, "- $%,.2f", estado.saldo()));
        holder.txtDetalle.setText(TextosDeuda.descripcion(deuda, estado, ahora));

        if (deuda.getNombre() != null && !deuda.getNombre().isEmpty()) {
            holder.txtInicial.setText(deuda.getNombre().substring(0, 1).toUpperCase());
        }

        int colorPrincipal;
        int colorDetalle;
        if (estado.saldada()) {
            colorPrincipal = Color.parseColor("#8E8E93");
            colorDetalle = Paleta.verdeTexto(holder.itemView.getContext()); // verde: saldada
        } else if (TextosDeuda.esUrgente(estado, ahora)) {
            colorPrincipal = Paleta.rojoTexto(holder.itemView.getContext()); // rojo urgente
            colorDetalle = Paleta.rojoTexto(holder.itemView.getContext());
        } else {
            colorPrincipal = Color.parseColor("#961919"); // rojo base: es dinero que se debe
            colorDetalle = Color.parseColor("#8E8E93");   // gris secundario
        }
        // Sombra roja sutil con la forma de la tarjeta (el color de sombra requiere Android 9+;
        // en versiones anteriores la tarjeta queda sin sombra visible, sin afectar nada más).
        if (holder.itemView instanceof androidx.cardview.widget.CardView) {
            androidx.cardview.widget.CardView tarjeta = (androidx.cardview.widget.CardView) holder.itemView;
            float dp = tarjeta.getResources().getDisplayMetrics().density;
            tarjeta.setMaxCardElevation(8 * dp);
            tarjeta.setCardElevation(8 * dp);
            if (android.os.Build.VERSION.SDK_INT >= 28) {
                tarjeta.setOutlineSpotShadowColor(Color.parseColor("#961919"));
                tarjeta.setOutlineAmbientShadowColor(Color.parseColor("#961919"));
            }
        }
        holder.txtMonto.setTextColor(colorPrincipal);
        holder.txtInicial.setTextColor(colorPrincipal);
        holder.txtDetalle.setTextColor(colorDetalle);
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