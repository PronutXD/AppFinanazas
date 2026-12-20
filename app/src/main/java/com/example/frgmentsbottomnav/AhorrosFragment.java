package com.example.frgmentsbottomnav;

import com.example.frgmentsbottomnav.ui.Paleta;
import android.app.AlertDialog;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.ColorDrawable;
import android.os.Build;
import android.os.Bundle;
import android.view.Gravity;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.cardview.widget.CardView;
import androidx.fragment.app.Fragment;

import com.example.frgmentsbottomnav.Modelo.Meta;
import com.example.frgmentsbottomnav.Modelo.MovimientoAhorro;
import com.example.frgmentsbottomnav.datos.Repositorio;
import com.example.frgmentsbottomnav.ui.DialogosAhorro;
import com.example.frgmentsbottomnav.ui.DialogosPago;
import com.example.frgmentsbottomnav.ui.TextosDeuda;
import com.example.frgmentsbottomnav.util.EstadoMeta;
import com.example.frgmentsbottomnav.util.ResumenAhorro;
import com.github.mikephil.charting.charts.BarChart;
import com.github.mikephil.charting.components.XAxis;
import com.github.mikephil.charting.data.BarData;
import com.github.mikephil.charting.data.BarDataSet;
import com.github.mikephil.charting.data.BarEntry;
import com.github.mikephil.charting.formatter.IndexAxisValueFormatter;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.button.MaterialButtonToggleGroup;
import com.google.android.material.floatingactionbutton.FloatingActionButton;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Date;
import java.util.List;
import java.util.Locale;

/** Pestaña Ahorros: metas, aportes y retiros, historial y gráfica. El total es la suma de todas las metas. */
public class AhorrosFragment extends Fragment {

    // VERDE y ROJO dependen del tema (claro / oscuro): se leen al crear la vista
    private int VERDE;
    private static final int VERDE_BOTON = Color.parseColor("#1E7B3A");
    private int ROJO;
    private static final int GRIS = Color.parseColor("#8E8E93");

    private final List<Meta> metas = new ArrayList<>();
    private final List<MovimientoAhorro> movimientos = new ArrayList<>();

    private ScrollView scrollMetas, scrollHistorial;
    private LinearLayout contenedorMetas, contenedorHistorial;
    private TextView tvTotal, tvMes, tvVacio;
    private BarChart grafica;
    private FloatingActionButton fab;
    private boolean periodoPorSemana = true;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        VERDE = Paleta.verdeTexto(requireContext());
        ROJO = Paleta.rojoTexto(requireContext());
        View view = inflater.inflate(R.layout.fragment_ahorros, container, false);

        scrollMetas = view.findViewById(R.id.scrollMetas);
        scrollHistorial = view.findViewById(R.id.scrollHistorialAhorro);
        contenedorMetas = view.findViewById(R.id.contenedorMetas);
        contenedorHistorial = view.findViewById(R.id.contenedorHistorialAhorro);
        tvTotal = view.findViewById(R.id.tvTotalAhorrado);
        tvMes = view.findViewById(R.id.tvAhorroDelMes);
        tvVacio = view.findViewById(R.id.tvVacioMetas);
        grafica = view.findViewById(R.id.graficaAhorro);
        fab = view.findViewById(R.id.fabAgregarMeta);

        configurarGrafica();

        MaterialButtonToggleGroup vista = view.findViewById(R.id.toggleVistaAhorro);
        vista.check(R.id.btnVistaMetas);
        vista.addOnButtonCheckedListener((g, id, marcado) -> {
            if (marcado) mostrarVista(id == R.id.btnVistaHistorialAhorro);
        });

        MaterialButtonToggleGroup periodo = view.findViewById(R.id.togglePeriodo);
        periodo.check(R.id.btnPeriodoSemanas);
        periodo.addOnButtonCheckedListener((g, id, marcado) -> {
            if (!marcado) return;
            periodoPorSemana = id == R.id.btnPeriodoSemanas;
            actualizarGrafica();
        });

        fab.setOnClickListener(v -> crearMeta());
        cargar();
        return view;
    }

    private Repositorio repositorio() {
        return Repositorio.obtener(requireContext().getApplicationContext());
    }

    private void cargar() {
        if (getContext() == null) return;
        repositorio().cargarAhorros(datos -> {
            if (!isAdded()) return;
            metas.clear();
            metas.addAll(datos.metas);
            movimientos.clear();
            movimientos.addAll(datos.movimientos);
            renderizar();
        });
    }

    private void mostrarVista(boolean historial) {
        scrollMetas.setVisibility(historial ? View.GONE : View.VISIBLE);
        scrollHistorial.setVisibility(historial ? View.VISIBLE : View.GONE);
        if (historial) fab.hide(); else fab.show();
    }

    // ---------------------------------------------------------------- render

    private void ordenarMovimientos() {
        Collections.sort(movimientos, (a, b) -> {
            int c = Long.compare(b.getFechaMillis(), a.getFechaMillis());
            return c != 0 ? c : Long.compare(b.getId(), a.getId());
        });
    }

    private void renderizar() {
        if (getContext() == null) return;
        ordenarMovimientos();
        renderizarResumen();
        renderizarMetas();
        renderizarHistorial();
    }

    private static String signo(double v) {
        return (v < 0 ? "-" : "+") + TextosDeuda.dinero(Math.abs(v));
    }

    private void renderizarResumen() {
        long ahora = System.currentTimeMillis();
        tvTotal.setText(TextosDeuda.dinero(ResumenAhorro.totalAhorrado(movimientos)));
        long inicioMes = ResumenAhorro.inicioDeMes(ahora);
        double mes = ResumenAhorro.neto(movimientos, inicioMes, Long.MAX_VALUE);
        tvMes.setText("Este mes: " + signo(mes));
        tvMes.setTextColor(mes < 0 ? ROJO : GRIS);
        actualizarGrafica();
    }

    private void configurarGrafica() {
        grafica.getDescription().setEnabled(false);
        grafica.getLegend().setEnabled(false);
        grafica.setTouchEnabled(false);
        grafica.setDrawGridBackground(false);
        grafica.getAxisRight().setEnabled(false);
        grafica.getAxisLeft().setTextColor(GRIS);
        grafica.getAxisLeft().setGridColor(Paleta.campo(requireContext()));
        grafica.getAxisLeft().setAxisLineColor(Color.TRANSPARENT);
        XAxis x = grafica.getXAxis();
        x.setPosition(XAxis.XAxisPosition.BOTTOM);
        x.setTextColor(GRIS);
        x.setDrawGridLines(false);
        x.setGranularity(1f);
        x.setAxisLineColor(Paleta.campo(requireContext()));
        grafica.setNoDataText("");
    }

    private void actualizarGrafica() {
        if (grafica == null) return;
        long ahora = System.currentTimeMillis();
        int cantidad = periodoPorSemana ? 8 : 6;
        long[] inicios = new long[cantidad];
        double[] netos = ResumenAhorro.netoPorPeriodo(movimientos, ahora, periodoPorSemana, cantidad, inicios);

        List<BarEntry> entradas = new ArrayList<>();
        List<Integer> colores = new ArrayList<>();
        String[] etiquetas = new String[cantidad];
        SimpleDateFormat fmt = periodoPorSemana
                ? new SimpleDateFormat("d/M", Locale.US)
                : new SimpleDateFormat("MMM", new Locale("es", "ES"));
        for (int i = 0; i < cantidad; i++) {
            entradas.add(new BarEntry(i, (float) netos[i]));
            colores.add(netos[i] < 0 ? ROJO : VERDE);
            etiquetas[i] = fmt.format(new Date(inicios[i]));
        }
        BarDataSet set = new BarDataSet(entradas, "");
        set.setColors(colores);
        set.setDrawValues(false);
        BarData datos = new BarData(set);
        datos.setBarWidth(0.6f);
        grafica.setData(datos);
        grafica.getXAxis().setValueFormatter(new IndexAxisValueFormatter(etiquetas));
        grafica.getXAxis().setLabelCount(cantidad);
        grafica.invalidate();
    }

    private void sombraVerde(CardView tarjeta) {
        float dp = getResources().getDisplayMetrics().density;
        tarjeta.setMaxCardElevation(8 * dp);
        tarjeta.setCardElevation(8 * dp);
        if (Build.VERSION.SDK_INT >= 28) {
            tarjeta.setOutlineSpotShadowColor(VERDE_BOTON);
            tarjeta.setOutlineAmbientShadowColor(VERDE_BOTON);
        }
    }

    private void renderizarMetas() {
        contenedorMetas.removeAllViews();
        tvVacio.setVisibility(metas.isEmpty() ? View.VISIBLE : View.GONE);
        long ahora = System.currentTimeMillis();
        float dp = getResources().getDisplayMetrics().density;

        // Las completadas van al final
        List<Meta> orden = new ArrayList<>();
        for (Meta m : metas) if (!EstadoMeta.de(m, movimientos, ahora).completada()) orden.add(m);
        for (Meta m : metas) if (EstadoMeta.de(m, movimientos, ahora).completada()) orden.add(m);

        for (Meta meta : orden) {
            EstadoMeta e = EstadoMeta.de(meta, movimientos, ahora);
            View item = LayoutInflater.from(getContext()).inflate(R.layout.item_meta, contenedorMetas, false);
            ((TextView) item.findViewById(R.id.txtMetaInicial)).setText(
                    meta.getNombre() == null || meta.getNombre().isEmpty() ? "?"
                            : meta.getNombre().substring(0, 1).toUpperCase());
            ((TextView) item.findViewById(R.id.txtMetaNombre)).setText(meta.getNombre());
            ((TextView) item.findViewById(R.id.txtMetaMontos)).setText(
                    TextosDeuda.dinero(e.ahorrado()) + " de " + TextosDeuda.dinero(e.objetivo()));
            ((TextView) item.findViewById(R.id.txtMetaPorcentaje)).setText(e.porcentaje() + "%");
            ((ProgressBar) item.findViewById(R.id.barraMeta)).setProgress(e.porcentaje());
            TextView detalle = item.findViewById(R.id.txtMetaDetalle);
            detalle.setText(descripcion(e));
            detalle.setTextColor(e.completada() ? VERDE : e.vencida() ? ROJO : GRIS);

            if (item instanceof CardView) sombraVerde((CardView) item);
            item.setOnClickListener(v -> mostrarDetalle(meta));

            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            lp.setMargins(0, (int) (4 * dp), 0, (int) (14 * dp));
            contenedorMetas.addView(item, lp);
        }
    }

    private static String descripcion(EstadoMeta e) {
        if (e.completada()) return "¡Meta alcanzada!";
        StringBuilder sb = new StringBuilder("Faltan " + TextosDeuda.dinero(e.faltante()));
        if (e.vencida()) {
            sb.append(" · la fecha objetivo (")
                    .append(TextosDeuda.fecha(e.meta().getFechaObjetivoMillis())).append(") ya pasó");
        } else if (e.tieneFechaObjetivo()) {
            sb.append(" · ≈ ").append(TextosDeuda.dinero(e.aporteMensualSugerido()))
                    .append("/mes para llegar el ")
                    .append(TextosDeuda.fecha(e.meta().getFechaObjetivoMillis()));
        }
        return sb.toString();
    }

    // ---------------------------------------------------------------- historial

    private static String mayuscula(String t) {
        return t.isEmpty() ? t : Character.toUpperCase(t.charAt(0)) + t.substring(1);
    }

    private Meta metaPorId(long id) {
        for (Meta m : metas) if (m.getId() == id) return m;
        return null;
    }

    private void renderizarHistorial() {
        contenedorHistorial.removeAllViews();
        float dp = getResources().getDisplayMetrics().density;

        if (movimientos.isEmpty()) {
            TextView vacio = new TextView(getContext());
            vacio.setText("Aún no hay movimientos.\nTus aportes y retiros aparecerán aquí.");
            vacio.setTextColor(GRIS);
            vacio.setTextSize(14);
            vacio.setPadding((int) (16 * dp), (int) (24 * dp), (int) (16 * dp), 0);
            contenedorHistorial.addView(vacio);
            return;
        }

        TextView pista = new TextView(getContext());
        pista.setText("Toca un movimiento para editarlo o eliminarlo");
        pista.setTextColor(GRIS);
        pista.setTextSize(12);
        pista.setPadding((int) (16 * dp), (int) (4 * dp), (int) (16 * dp), 0);
        contenedorHistorial.addView(pista);

        Locale es = new Locale("es", "ES");
        SimpleDateFormat claveMes = new SimpleDateFormat("yyyy-MM", Locale.US);
        SimpleDateFormat nombreMes = new SimpleDateFormat("MMMM yyyy", es);
        SimpleDateFormat claveDia = new SimpleDateFormat("yyyy-MM-dd", Locale.US);
        SimpleDateFormat nombreDia = new SimpleDateFormat("EEE d MMM", es);

        int i = 0;
        while (i < movimientos.size()) {
            Date inicio = new Date(movimientos.get(i).getFechaMillis());
            String mes = claveMes.format(inicio);
            int fin = i;
            double neto = 0;
            while (fin < movimientos.size()
                    && claveMes.format(new Date(movimientos.get(fin).getFechaMillis())).equals(mes)) {
                neto += movimientos.get(fin).conSigno();
                fin++;
            }

            TextView encabezado = new TextView(getContext());
            encabezado.setText(mayuscula(nombreMes.format(inicio)) + " · "
                    + (neto >= 0 ? "ahorraste " : "retiraste ") + TextosDeuda.dinero(Math.abs(neto)));
            encabezado.setTextColor(Paleta.texto(requireContext()));
            encabezado.setTextSize(16);
            encabezado.setTypeface(null, Typeface.BOLD);
            encabezado.setPadding((int) (16 * dp), (int) (20 * dp), (int) (16 * dp), (int) (4 * dp));
            contenedorHistorial.addView(encabezado);

            View linea = new View(getContext());
            linea.setBackgroundColor(VERDE_BOTON);
            LinearLayout.LayoutParams lpl = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, (int) (2 * dp));
            lpl.setMargins((int) (16 * dp), 0, (int) (16 * dp), (int) (4 * dp));
            contenedorHistorial.addView(linea, lpl);

            String diaActual = "";
            for (int k = i; k < fin; k++) {
                MovimientoAhorro m = movimientos.get(k);
                Date f = new Date(m.getFechaMillis());
                String dia = claveDia.format(f);
                if (!dia.equals(diaActual)) {
                    diaActual = dia;
                    TextView tvDia = new TextView(getContext());
                    tvDia.setText(mayuscula(nombreDia.format(f)));
                    tvDia.setTextColor(GRIS);
                    tvDia.setTextSize(12);
                    tvDia.setPadding((int) (16 * dp), (int) (8 * dp), (int) (16 * dp), (int) (2 * dp));
                    contenedorHistorial.addView(tvDia);
                }
                Meta meta = metaPorId(m.getMetaId());
                String sub = m.esRetiro()
                        ? "Retiro" + (m.getNota() == null || m.getNota().isEmpty() ? "" : ": " + m.getNota())
                        : (m.getNota() == null || m.getNota().isEmpty() ? "Aporte" : "Aporte: " + m.getNota());
                View fila = crearFilaMovimiento(meta != null ? meta.getNombre() : "Meta eliminada", sub, m,
                        () -> editarMovimiento(m, null));
                LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
                lp.setMargins((int) (16 * dp), (int) (6 * dp), (int) (16 * dp), (int) (8 * dp));
                contenedorHistorial.addView(fila, lp);
            }
            i = fin;
        }
    }

    /** Fila tipo botón: meta y detalle a la izquierda; monto con signo y ✎ a la derecha. */
    private View crearFilaMovimiento(String titulo, String subtitulo, MovimientoAhorro m, Runnable alTocar) {
        float dp = getResources().getDisplayMetrics().density;
        LinearLayout fila = new LinearLayout(getContext());
        fila.setOrientation(LinearLayout.HORIZONTAL);
        fila.setGravity(Gravity.CENTER_VERTICAL);
        fila.setBackgroundResource(R.drawable.bg_fila_pago);
        fila.setPadding((int) (14 * dp), (int) (12 * dp), (int) (14 * dp), (int) (12 * dp));
        fila.setClickable(true);
        fila.setFocusable(true);
        fila.setElevation(6 * dp);
        if (Build.VERSION.SDK_INT >= 28) {
            fila.setOutlineSpotShadowColor(VERDE_BOTON);
            fila.setOutlineAmbientShadowColor(VERDE_BOTON);
        }

        LinearLayout izq = new LinearLayout(getContext());
        izq.setOrientation(LinearLayout.VERTICAL);
        TextView t = new TextView(getContext());
        t.setText(titulo);
        t.setTextColor(Paleta.texto(requireContext()));
        t.setTextSize(15);
        izq.addView(t);
        TextView s = new TextView(getContext());
        s.setText(subtitulo);
        s.setTextColor(GRIS);
        s.setTextSize(12);
        izq.addView(s);
        fila.addView(izq, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

        TextView monto = new TextView(getContext());
        monto.setText(signo(m.conSigno()));
        monto.setTextColor(m.esRetiro() ? ROJO : VERDE);
        monto.setTextSize(15);
        monto.setTypeface(null, Typeface.BOLD);
        fila.addView(monto);

        TextView lapiz = new TextView(getContext());
        lapiz.setText("  ✎");
        lapiz.setTextColor(GRIS);
        lapiz.setTextSize(16);
        fila.addView(lapiz);

        fila.setOnClickListener(v -> alTocar.run());
        return fila;
    }

    // ---------------------------------------------------------------- metas

    private void crearMeta() {
        if (getContext() == null) return;
        DialogosAhorro.meta(getContext(), null, (nombre, objetivo, fechaObj) -> {
            Meta nueva = new Meta(nombre, objetivo, fechaObj, System.currentTimeMillis());
            metas.add(0, nueva);
            repositorio().insertarMeta(nueva);
            renderizar();
            Toast.makeText(getContext(), "Meta creada", Toast.LENGTH_SHORT).show();
        }, null);
    }

    private List<MovimientoAhorro> movimientosDe(long metaId) {
        List<MovimientoAhorro> r = new ArrayList<>();
        for (MovimientoAhorro m : movimientos) if (m.getMetaId() == metaId) r.add(m);
        return r;
    }

    /** Detalle de una meta: progreso, aportar/retirar, movimientos, editar y eliminar. */
    private void mostrarDetalle(Meta meta) {
        if (getContext() == null) return;
        LinearLayout cuerpo = DialogosPago.contenedor(getContext(), meta.getNombre());
        ScrollView scroll = new ScrollView(getContext());
        scroll.addView(cuerpo);
        AlertDialog dialogo = new AlertDialog.Builder(getContext()).setView(scroll).create();
        if (dialogo.getWindow() != null) {
            dialogo.getWindow().setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));
        }
        Runnable[] redibujar = new Runnable[1];
        redibujar[0] = () -> construirDetalle(cuerpo, meta, dialogo, redibujar[0]);
        redibujar[0].run();
        dialogo.show();
    }

    private void construirDetalle(LinearLayout c, Meta meta, AlertDialog dialogo, Runnable redibujar) {
        // conserva el título (primer hijo) y reconstruye el resto
        while (c.getChildCount() > 1) c.removeViewAt(1);
        android.content.Context ctx = getContext();
        if (ctx == null) return;
        ((TextView) c.getChildAt(0)).setText(meta.getNombre());
        EstadoMeta e = EstadoMeta.de(meta, movimientos, System.currentTimeMillis());
        int dp8 = DialogosPago.dp(ctx, 8);

        TextView ahorrado = new TextView(ctx);
        ahorrado.setText(TextosDeuda.dinero(e.ahorrado()) + " de " + TextosDeuda.dinero(e.objetivo()));
        ahorrado.setTextColor(VERDE);
        ahorrado.setTextSize(22);
        ahorrado.setTypeface(null, Typeface.BOLD);
        ahorrado.setPadding(0, dp8 * 2, 0, dp8 / 2);
        c.addView(ahorrado);

        ProgressBar barra = new ProgressBar(ctx, null, android.R.attr.progressBarStyleHorizontal);
        barra.setMax(100);
        barra.setProgress(e.porcentaje());
        barra.setProgressTintList(android.content.res.ColorStateList.valueOf(VERDE));
        barra.setProgressBackgroundTintList(android.content.res.ColorStateList.valueOf(Paleta.campo(requireContext())));
        c.addView(barra, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, DialogosPago.dp(ctx, 8)));

        TextView info = new TextView(ctx);
        info.setText(e.porcentaje() + "% · " + descripcion(e)
                + (e.tieneFechaObjetivo() && !e.completada() && !e.vencida() ? "\nEs una estimación: ajusta tus aportes según tu ritmo." : ""));
        info.setTextColor(e.completada() ? VERDE : e.vencida() ? ROJO : GRIS);
        info.setTextSize(13);
        info.setPadding(0, dp8, 0, dp8);
        c.addView(info);

        LinearLayout acciones = new LinearLayout(ctx);
        acciones.setOrientation(LinearLayout.HORIZONTAL);
        MaterialButton aportar = DialogosPago.botonLleno(ctx, "Aportar", VERDE_BOTON);
        MaterialButton retirar = DialogosPago.botonBorde(ctx, "Retirar", Paleta.rojoSuave(requireContext()));
        acciones.addView(aportar, DialogosPago.mitad(ctx, false));
        acciones.addView(retirar, DialogosPago.mitad(ctx, true));
        c.addView(acciones);

        aportar.setOnClickListener(v -> {
            double sugerido = e.aporteMensualSugerido();
            DialogosAhorro.movimiento(ctx, "Aportar a " + meta.getNombre(), false, sugerido,
                    System.currentTimeMillis(), "", -1, (monto, fecha, nota) -> {
                        MovimientoAhorro m = new MovimientoAhorro(meta.getId(), monto,
                                MovimientoAhorro.APORTE, fecha, nota);
                        com.example.frgmentsbottomnav.notif.AvisosInmediatos.alAportar(
                                requireContext(), meta, movimientos, m);
                        movimientos.add(m);
                        repositorio().insertarMovimiento(m);
                        renderizar();
                        redibujar.run();
                    }, null);
        });
        retirar.setOnClickListener(v -> {
            double disponible = EstadoMeta.maximoRetirable(movimientos, meta.getId(), null);
            if (disponible <= 0.005) {
                Toast.makeText(ctx, "Esta meta todavía no tiene dinero ahorrado", Toast.LENGTH_SHORT).show();
                return;
            }
            DialogosAhorro.movimiento(ctx, "Retirar de " + meta.getNombre(), true, 0,
                    System.currentTimeMillis(), "", disponible, (monto, fecha, nota) -> {
                        MovimientoAhorro m = new MovimientoAhorro(meta.getId(), monto,
                                MovimientoAhorro.RETIRO, fecha, nota);
                        movimientos.add(m);
                        repositorio().insertarMovimiento(m);
                        renderizar();
                        redibujar.run();
                    }, null);
        });

        TextView titulo = new TextView(ctx);
        titulo.setText("Movimientos");
        titulo.setTextColor(Paleta.texto(requireContext()));
        titulo.setTextSize(14);
        titulo.setTypeface(null, Typeface.BOLD);
        titulo.setPadding(0, dp8 * 2, 0, dp8);
        c.addView(titulo);

        List<MovimientoAhorro> propios = movimientosDe(meta.getId());
        if (propios.isEmpty()) {
            TextView vacio = new TextView(ctx);
            vacio.setText("Sin movimientos todavía");
            vacio.setTextColor(GRIS);
            vacio.setTextSize(13);
            c.addView(vacio);
        }
        for (MovimientoAhorro m : propios) {
            String sub = TextosDeuda.fecha(m.getFechaMillis())
                    + (m.getNota() == null || m.getNota().isEmpty() ? "" : " · " + m.getNota());
            View fila = crearFilaMovimiento(m.esRetiro() ? "Retiro" : "Aporte", sub, m,
                    () -> editarMovimiento(m, redibujar));
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            lp.setMargins(DialogosPago.dp(ctx, 2), 0, DialogosPago.dp(ctx, 2), dp8);
            c.addView(fila, lp);
        }

        LinearLayout pie = new LinearLayout(ctx);
        pie.setOrientation(LinearLayout.HORIZONTAL);
        MaterialButton editar = DialogosPago.botonBorde(ctx, "Editar meta", Paleta.textoSuave(requireContext()));
        MaterialButton eliminar = DialogosPago.botonBorde(ctx, "Eliminar meta", Paleta.rojoSuave(requireContext()));
        pie.addView(editar, DialogosPago.mitad(ctx, false));
        pie.addView(eliminar, DialogosPago.mitad(ctx, true));
        LinearLayout.LayoutParams pp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        pp.topMargin = dp8 * 2;
        c.addView(pie, pp);

        MaterialButton cerrar = DialogosPago.botonBorde(ctx, "Cerrar", Paleta.textoSuave(requireContext()));
        LinearLayout.LayoutParams pc = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        pc.topMargin = dp8;
        c.addView(cerrar, pc);
        cerrar.setOnClickListener(v -> dialogo.dismiss());

        editar.setOnClickListener(v -> DialogosAhorro.meta(ctx, meta, (nombre, objetivo, fechaObj) -> {
            meta.setNombre(nombre);
            meta.setObjetivo(objetivo);
            meta.setFechaObjetivoMillis(fechaObj);
            repositorio().actualizarMeta(meta);
            renderizar();
            redibujar.run();
        }, null));
        eliminar.setOnClickListener(v -> {
            int n = movimientosDe(meta.getId()).size();
            DialogosPago.confirmar(ctx, "¿Eliminar meta?",
                    "Se borrará \"" + meta.getNombre() + "\" y sus " + n
                            + " movimientos. Ese dinero dejará de contarse en tu total ahorrado.",
                    "Eliminar", () -> {
                        metas.remove(meta);
                        movimientos.removeAll(movimientosDe(meta.getId()));
                        repositorio().eliminarMeta(meta);
                        renderizar();
                        dialogo.dismiss();
                        Toast.makeText(ctx, "Meta eliminada", Toast.LENGTH_SHORT).show();
                    });
        });
    }

    /** Editar o eliminar un aporte/retiro. alCambiar (opcional) se llama tras cualquier cambio. */
    private void editarMovimiento(MovimientoAhorro m, Runnable alCambiar) {
        if (getContext() == null) return;
        Meta meta = metaPorId(m.getMetaId());
        double maximo = m.esRetiro() ? EstadoMeta.maximoRetirable(movimientos, m.getMetaId(), m) : -1;
        DialogosAhorro.movimiento(getContext(),
                (m.esRetiro() ? "Editar retiro" : "Editar aporte") + (meta != null ? " · " + meta.getNombre() : ""),
                m.esRetiro(), m.getMonto(), m.getFechaMillis(), m.getNota(), maximo,
                (monto, fecha, nota) -> {
                    if (!m.esRetiro()) {
                        MovimientoAhorro prueba = new MovimientoAhorro(m.getMetaId(), monto, m.getTipo(), fecha, nota);
                        if (!EstadoMeta.saldoQuedaValido(movimientos, m.getMetaId(), m, prueba)) {
                            Toast.makeText(getContext(), "Con ese monto los retiros superarían lo ahorrado",
                                    Toast.LENGTH_LONG).show();
                            return;
                        }
                    }
                    m.setMonto(monto);
                    m.setFechaMillis(fecha);
                    m.setNota(nota);
                    repositorio().actualizarMovimiento(m);
                    renderizar();
                    if (alCambiar != null) alCambiar.run();
                },
                () -> {
                    if (!m.esRetiro() && !EstadoMeta.saldoQuedaValido(movimientos, m.getMetaId(), m, null)) {
                        Toast.makeText(getContext(),
                                "No se puede eliminar: hay retiros que dependen de este aporte",
                                Toast.LENGTH_LONG).show();
                        return;
                    }
                    movimientos.remove(m);
                    repositorio().eliminarMovimiento(m);
                    renderizar();
                    if (alCambiar != null) alCambiar.run();
                });
    }
}
