package com.example.frgmentsbottomnav;

import android.Manifest;
import android.app.TimePickerDialog;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.os.Build;
import android.net.Uri;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.provider.Settings;
import android.text.format.DateFormat;
import android.view.Gravity;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.LinearLayout;
import android.widget.RadioGroup;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.widget.SwitchCompat;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.Fragment;

import com.example.frgmentsbottomnav.datos.ArchivoRespaldo;
import com.example.frgmentsbottomnav.datos.Repositorio;
import com.example.frgmentsbottomnav.notif.AjustesAvisos;
import com.example.frgmentsbottomnav.notif.Notificador;
import com.example.frgmentsbottomnav.ui.DialogosPago;
import com.example.frgmentsbottomnav.ui.Paleta;
import com.example.frgmentsbottomnav.util.PlanAvisos;
import com.example.frgmentsbottomnav.util.PrefsAvisos;
import com.example.frgmentsbottomnav.util.Respaldo;
import com.example.frgmentsbottomnav.util.TemaApp;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/** Pestaña Ajustes: tema y avisos (el respaldo con Drive viene después). */
public class config extends Fragment {

    private static final String[] DIAS_SEMANA = {"Domingo", "Lunes", "Martes", "Miércoles", "Jueves", "Viernes", "Sábado"};
    private static final int[] DIAS_ANTES = {1, 2, 3, 5, 7, 10, 15};

    private PrefsAvisos prefs;
    private LinearLayout contenedor;
    private LinearLayout detalle;     // lo que se muestra con el interruptor general encendido
    private SwitchCompat swGeneral;
    private boolean armando;

    private final ActivityResultLauncher<String> pedirPermiso =
            registerForActivityResult(new ActivityResultContracts.RequestPermission(), concedido -> {
                if (!isAdded()) return;
                if (concedido) {
                    activarAvisos();
                } else {
                    avisosApagados();
                    Toast.makeText(requireContext(),
                            "Sin el permiso no se pueden mostrar avisos. Puedes darlo en los ajustes del teléfono.",
                            Toast.LENGTH_LONG).show();
                }
            });

    // ---- respaldo ----
    private static final ExecutorService ARCHIVOS = Executors.newSingleThreadExecutor();
    private final Handler principal = new Handler(Looper.getMainLooper());
    private TextView txtUltimoRespaldo;

    private final ActivityResultLauncher<String> crearArchivo =
            registerForActivityResult(new ActivityResultContracts.CreateDocument("application/json"), uri -> {
                if (uri != null) guardarRespaldoEn(uri);
            });

    private final ActivityResultLauncher<String[]> abrirArchivo =
            registerForActivityResult(new ActivityResultContracts.OpenDocument(), uri -> {
                if (uri != null) leerRespaldoDe(uri);
            });

    public config() {
    }

    @Override
    public View onCreateView(LayoutInflater inflater, ViewGroup container, Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_config, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        configurarTema(view);
        configurarRespaldo(view);
        contenedor = view.findViewById(R.id.contenedorNotificaciones);
        prefs = AjustesAvisos.leer(requireContext());
        // Si el usuario quitó el permiso desde el sistema, el interruptor debe reflejarlo
        if (prefs.activadas && !Notificador.permitido(requireContext())) {
            prefs.activadas = false;
            AjustesAvisos.guardar(requireContext(), prefs);
        }
        armarNotificaciones();
    }

    // ---------------------------------------------------------------- tema

    private void configurarTema(View view) {
        RadioGroup grupo = view.findViewById(R.id.radioGroupTema);
        int actual = TemaApp.leer(requireContext());
        grupo.check(actual == TemaApp.CLARO ? R.id.rbClaro
                : actual == TemaApp.SISTEMA ? R.id.rbSistema : R.id.rbOscuro);
        grupo.setOnCheckedChangeListener((g, id) -> {
            int nuevo = id == R.id.rbClaro ? TemaApp.CLARO
                    : id == R.id.rbSistema ? TemaApp.SISTEMA : TemaApp.OSCURO;
            if (nuevo != TemaApp.leer(requireContext())) {
                TemaApp.guardar(requireContext(), nuevo); // la pantalla se recrea con el tema nuevo
            }
        });
    }

    // -------------------------------------------------------------- respaldo

    private void configurarRespaldo(View view) {
        txtUltimoRespaldo = view.findViewById(R.id.txtUltimoRespaldo);
        mostrarUltimoRespaldo();
        view.findViewById(R.id.btnGuardarRespaldo).setOnClickListener(v -> crearArchivo.launch(
                "finanzas-respaldo-" + new SimpleDateFormat("yyyy-MM-dd", Locale.US).format(new Date()) + ".json"));
        // Se acepta cualquier tipo: Drive y otros no siempre marcan el .json como application/json
        view.findViewById(R.id.btnRestaurarRespaldo).setOnClickListener(v ->
                abrirArchivo.launch(new String[]{"*/*"}));
    }

    private void mostrarUltimoRespaldo() {
        if (txtUltimoRespaldo == null) return;
        long ultimo = ArchivoRespaldo.ultimoRespaldo(requireContext());
        txtUltimoRespaldo.setText(ultimo == 0L
                ? "Todavía no has guardado ningún respaldo en este teléfono."
                : "Último respaldo guardado: " + fechaHora(ultimo));
    }

    private static String fechaHora(long millis) {
        return new SimpleDateFormat("dd/MM/yyyy HH:mm", Locale.getDefault()).format(new Date(millis));
    }

    private void avisar(android.content.Context app, String texto) {
        principal.post(() -> Toast.makeText(app, texto, Toast.LENGTH_LONG).show());
    }

    private void guardarRespaldoEn(Uri uri) {
        final android.content.Context app = requireContext().getApplicationContext();
        Repositorio.obtener(app).exportarRespaldo(respaldo -> ARCHIVOS.execute(() -> {
            try {
                ArchivoRespaldo.escribir(app, uri, respaldo);
                avisar(app, "Respaldo guardado");
                principal.post(() -> {
                    if (isAdded()) mostrarUltimoRespaldo();
                });
            } catch (Exception e) {
                avisar(app, "No se pudo guardar el respaldo. Prueba en otra ubicación.");
            }
        }));
    }

    private void leerRespaldoDe(Uri uri) {
        final android.content.Context app = requireContext().getApplicationContext();
        ARCHIVOS.execute(() -> {
            try {
                Respaldo respaldo = ArchivoRespaldo.leer(app, uri);
                principal.post(() -> {
                    if (isAdded()) confirmarRestauracion(respaldo);
                });
            } catch (Respaldo.ArchivoInvalido e) {
                avisar(app, e.getMessage());
            } catch (Exception e) {
                avisar(app, "No se pudo leer el archivo.");
            }
        });
    }

    private void confirmarRestauracion(Respaldo respaldo) {
        android.content.Context ctx = requireContext();
        String cuando = respaldo.creadoMillis > 0 ? fechaHora(respaldo.creadoMillis) : "fecha desconocida";
        DialogosPago.confirmar(ctx, "¿Restaurar este respaldo?",
                "Respaldo del " + cuando + ":\n" + respaldo.resumen()
                        + "\n\nSe reemplazarán TODOS los datos que tienes ahora en la app y no se puede deshacer."
                        + " Si quieres conservarlos, cancela y guarda un respaldo primero.",
                "Restaurar", () -> Repositorio.obtener(ctx).restaurarRespaldo(respaldo, ok -> {
                    if (!isAdded()) return;
                    if (ok) {
                        Toast.makeText(requireContext(), "Datos restaurados", Toast.LENGTH_LONG).show();
                        requireActivity().recreate(); // vuelve a leer todo de la base
                    } else {
                        Toast.makeText(requireContext(),
                                "No se pudo restaurar. Tus datos no cambiaron.", Toast.LENGTH_LONG).show();
                    }
                }));
    }

    // ------------------------------------------------------- notificaciones

    private void armarNotificaciones() {
        armando = true;
        contenedor.removeAllViews();
        android.content.Context ctx = requireContext();

        contenedor.addView(titulo(ctx, "Avisos", 16));
        swGeneral = interruptor(ctx, "Recibir avisos");
        swGeneral.setChecked(prefs.activadas);
        contenedor.addView(fila(ctx, "Recibir avisos",
                "Pagos, deudas y ahorros. Tú eliges cuáles.", swGeneral));
        swGeneral.setOnCheckedChangeListener((b, marcado) -> {
            if (armando) return;
            if (marcado) pedirOActivar(); else avisosApagados();
        });

        detalle = new LinearLayout(ctx);
        detalle.setOrientation(LinearLayout.VERTICAL);
        contenedor.addView(detalle);
        llenarDetalle();
        detalle.setVisibility(prefs.activadas ? View.VISIBLE : View.GONE);
        armando = false;
    }

    private void llenarDetalle() {
        android.content.Context ctx = requireContext();
        detalle.removeAllViews();

        // Hora
        TextView hora = new TextView(ctx);
        hora.setText(formatoHora(prefs.hora, prefs.minuto));
        hora.setTextColor(Paleta.texto(ctx));
        hora.setTextSize(15);
        hora.setBackgroundResource(R.drawable.bg_campo);
        int p = DialogosPago.dp(ctx, 12);
        hora.setPadding(p, DialogosPago.dp(ctx, 8), p, DialogosPago.dp(ctx, 8));
        hora.setOnClickListener(v -> new TimePickerDialog(ctx, (tp, h, m) -> {
            prefs.hora = h;
            prefs.minuto = m;
            guardar();
            hora.setText(formatoHora(h, m));
        }, prefs.hora, prefs.minuto, DateFormat.is24HourFormat(ctx)).show());
        detalle.addView(fila(ctx, "Hora del aviso", "Los avisos del día llegan a esta hora.", hora));

        // Deudas en cuotas
        detalle.addView(titulo(ctx, "Deudas en cuotas", 20));
        detalle.addView(filaInterruptor(ctx, "El mismo día del pago", null,
                prefs.cuotaMismoDia, v -> prefs.cuotaMismoDia = v));
        detalle.addView(filaInterruptor(ctx, "Con anticipación", "Un aviso antes de que venza la cuota.",
                prefs.cuotaAnticipada, v -> prefs.cuotaAnticipada = v));
        detalle.addView(filaDias(ctx, "Avisar antes", prefs.cuotaDiasAntes, d -> prefs.cuotaDiasAntes = d));
        detalle.addView(filaInterruptor(ctx, "Aviso especial en el último pago",
                "Para que no olvides la cuota que salda la deuda.",
                prefs.ultimoPago, v -> prefs.ultimoPago = v));

        // Pagos únicos
        detalle.addView(titulo(ctx, "Pagos únicos", 20));
        detalle.addView(filaInterruptor(ctx, "El mismo día del pago", null,
                prefs.unicoMismoDia, v -> prefs.unicoMismoDia = v));
        detalle.addView(filaInterruptor(ctx, "Con anticipación", "Útil para juntar el dinero a tiempo.",
                prefs.unicoAnticipado, v -> prefs.unicoAnticipado = v));
        detalle.addView(filaDias(ctx, "Avisar antes", prefs.unicoDiasAntes, d -> prefs.unicoDiasAntes = d));

        // Comunes a todas las deudas
        detalle.addView(titulo(ctx, "Todas las deudas", 20));
        detalle.addView(filaInterruptor(ctx, "Pagos atrasados",
                "Recordatorio al día siguiente, a los 3 días y luego cada semana.",
                prefs.atrasadas, v -> prefs.atrasadas = v));
        detalle.addView(filaInterruptor(ctx, "Deuda saldada",
                "Un aviso cuando terminas de pagarla.", prefs.deudaSaldada, v -> prefs.deudaSaldada = v));

        // Ahorros
        detalle.addView(titulo(ctx, "Ahorros", 20));
        detalle.addView(filaInterruptor(ctx, "Meta cumplida",
                "Cuando llegas al monto de una meta.", prefs.metaCompletada, v -> prefs.metaCompletada = v));
        detalle.addView(filaInterruptor(ctx, "Fecha de la meta cerca",
                "A 7 días y a 1 día de la fecha objetivo.", prefs.metaPorVencer, v -> prefs.metaPorVencer = v));
        detalle.addView(filaRecordatorioAhorro(ctx));

        TextView nota = new TextView(ctx);
        nota.setText("Gastos fijos y suscripciones todavía no tienen día de cobro, por eso aún no se pueden avisar.");
        nota.setTextColor(0xFF8E8E93);
        nota.setTextSize(12);
        nota.setPadding(0, DialogosPago.dp(ctx, 16), 0, 0);
        detalle.addView(nota);

        com.google.android.material.button.MaterialButton prueba = DialogosPago.botonBorde(
                ctx, "Enviar aviso de prueba", Paleta.texto(ctx));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.topMargin = DialogosPago.dp(ctx, 16);
        prueba.setOnClickListener(v -> {
            if (!Notificador.permitido(ctx)) {
                abrirAjustesDelSistema();
                return;
            }
            Notificador.mostrar(ctx, new PlanAvisos.Aviso("prueba", PlanAvisos.CANAL_PAGOS,
                    "Así se verán tus avisos", "Si ves esto, las notificaciones funcionan."));
        });
        detalle.addView(prueba, lp);
    }

    private interface AlCambiarBool { void cambio(boolean valor); }
    private interface AlCambiarInt { void cambio(int valor); }

    private View filaInterruptor(android.content.Context ctx, String titulo, String sub,
                                 boolean valor, AlCambiarBool alCambiar) {
        SwitchCompat sw = interruptor(ctx, titulo);
        sw.setChecked(valor);
        sw.setOnCheckedChangeListener((b, marcado) -> {
            if (armando) return;
            alCambiar.cambio(marcado);
            guardar();
        });
        return fila(ctx, titulo, sub, sw);
    }

    private View filaDias(android.content.Context ctx, String titulo, int valor, AlCambiarInt alCambiar) {
        String[] textos = new String[DIAS_ANTES.length];
        int seleccion = 0;
        for (int i = 0; i < DIAS_ANTES.length; i++) {
            textos[i] = DIAS_ANTES[i] == 1 ? "1 día" : DIAS_ANTES[i] + " días";
            if (DIAS_ANTES[i] == valor) seleccion = i;
        }
        Spinner sp = selector(ctx, textos, seleccion, pos -> {
            alCambiar.cambio(DIAS_ANTES[pos]);
            guardar();
        });
        return fila(ctx, titulo, null, sp);
    }

    private View filaRecordatorioAhorro(android.content.Context ctx) {
        String[] textos = new String[8];
        textos[0] = "No";
        System.arraycopy(DIAS_SEMANA, 0, textos, 1, 7);
        Spinner sp = selector(ctx, textos, prefs.diaRecordatorioAhorro, pos -> {
            prefs.diaRecordatorioAhorro = pos;
            guardar();
        });
        return fila(ctx, "Recordatorio para ahorrar", "Un día a la semana, si tienes metas sin cumplir.", sp);
    }

    private interface AlElegir { void elegido(int posicion); }

    private Spinner selector(android.content.Context ctx, String[] textos, int seleccion, AlElegir alElegir) {
        Spinner sp = new Spinner(ctx);
        sp.setBackgroundResource(R.drawable.bg_spinner_dark);
        sp.setPopupBackgroundResource(R.color.tarjeta);
        int p = DialogosPago.dp(ctx, 12);
        sp.setPadding(p, 0, DialogosPago.dp(ctx, 36), 0);
        sp.setAdapter(new ArrayAdapter<>(ctx, android.R.layout.simple_spinner_dropdown_item, textos));
        sp.setSelection(seleccion, false);
        sp.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(AdapterView<?> parent, View v, int pos, long id) {
                if (!armando) alElegir.elegido(pos);
            }

            @Override
            public void onNothingSelected(AdapterView<?> parent) {
            }
        });
        return sp;
    }

    // ---------------------------------------------------- permiso y estado

    private void pedirOActivar() {
        android.content.Context ctx = requireContext();
        if (Build.VERSION.SDK_INT >= 33
                && ContextCompat.checkSelfPermission(ctx, Manifest.permission.POST_NOTIFICATIONS)
                != PackageManager.PERMISSION_GRANTED) {
            pedirPermiso.launch(Manifest.permission.POST_NOTIFICATIONS);
            return;
        }
        if (!Notificador.permitido(ctx)) {
            avisosApagados();
            Toast.makeText(ctx, "Las notificaciones de esta app están bloqueadas en el teléfono.",
                    Toast.LENGTH_LONG).show();
            abrirAjustesDelSistema();
            return;
        }
        activarAvisos();
    }

    private void activarAvisos() {
        prefs.activadas = true;
        Notificador.crearCanales(requireContext());
        guardar();
        armando = true;
        swGeneral.setChecked(true);
        armando = false;
        detalle.setVisibility(View.VISIBLE);
    }

    private void avisosApagados() {
        prefs.activadas = false;
        guardar();
        armando = true;
        if (swGeneral != null) swGeneral.setChecked(false);
        armando = false;
        if (detalle != null) detalle.setVisibility(View.GONE);
    }

    private void abrirAjustesDelSistema() {
        Intent i = new Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS)
                .putExtra(Settings.EXTRA_APP_PACKAGE, requireContext().getPackageName());
        startActivity(i);
    }

    private void guardar() {
        AjustesAvisos.guardar(requireContext(), prefs);
    }

    // -------------------------------------------------------- piezas de UI

    private static String formatoHora(int h, int m) {
        return String.format(Locale.US, "%02d:%02d", h, m);
    }

    private TextView titulo(android.content.Context ctx, String texto, int margenArriba) {
        TextView t = new TextView(ctx);
        t.setText(texto);
        t.setTextColor(Paleta.texto(ctx));
        t.setTextSize(16);
        t.setTypeface(t.getTypeface(), android.graphics.Typeface.BOLD);
        t.setPadding(0, DialogosPago.dp(ctx, margenArriba == 16 ? 0 : margenArriba), 0, DialogosPago.dp(ctx, 4));
        return t;
    }

    private SwitchCompat interruptor(android.content.Context ctx, String descripcion) {
        SwitchCompat sw = new SwitchCompat(ctx);
        sw.setContentDescription(descripcion);
        return sw;
    }

    /** Fila: título y subtítulo a la izquierda, control a la derecha. */
    private View fila(android.content.Context ctx, String titulo, String sub, View control) {
        LinearLayout f = new LinearLayout(ctx);
        f.setOrientation(LinearLayout.HORIZONTAL);
        f.setGravity(Gravity.CENTER_VERTICAL);
        f.setPadding(0, DialogosPago.dp(ctx, 6), 0, DialogosPago.dp(ctx, 6));

        LinearLayout textos = new LinearLayout(ctx);
        textos.setOrientation(LinearLayout.VERTICAL);
        TextView t = new TextView(ctx);
        t.setText(titulo);
        t.setTextColor(Paleta.texto(ctx));
        t.setTextSize(15);
        textos.addView(t);
        if (sub != null) {
            TextView s = new TextView(ctx);
            s.setText(sub);
            s.setTextColor(0xFF8E8E93);
            s.setTextSize(12);
            textos.addView(s);
        }
        f.addView(textos, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT,
                control instanceof Spinner ? DialogosPago.dp(ctx, 44) : ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.setMarginStart(DialogosPago.dp(ctx, 12));
        f.addView(control, lp);
        return f;
    }
}
