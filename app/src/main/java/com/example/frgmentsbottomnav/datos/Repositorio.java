package com.example.frgmentsbottomnav.datos;

import android.content.Context;
import android.os.Handler;
import android.os.Looper;
import android.util.Log;

import com.example.frgmentsbottomnav.Modelo.Compromiso;
import com.example.frgmentsbottomnav.Modelo.Deuda;
import com.example.frgmentsbottomnav.Modelo.Meta;
import com.example.frgmentsbottomnav.Modelo.MovimientoAhorro;
import com.example.frgmentsbottomnav.Modelo.Pago;
import com.example.frgmentsbottomnav.Modelo.PerfilConfig;
import com.example.frgmentsbottomnav.util.Respaldo;

import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * Único punto de acceso a los datos para las pantallas.
 *
 * Room no permite consultar en el hilo principal (congelaría la pantalla), así que
 * todo se ejecuta en UN hilo de fondo. Al ser uno solo, las operaciones se hacen
 * en el orden en que se piden: por ejemplo, insertar y luego borrar el mismo
 * elemento nunca se cruzan. Los resultados se entregan en el hilo principal.
 */
public class Repositorio {

    private static final String TAG = "Repositorio";
    private static Repositorio instancia;

    public interface Resultado<T> {
        void alTerminar(T valor);
    }

    private final AppDatabase db;
    private final ExecutorService ejecutor = Executors.newSingleThreadExecutor();
    private final Handler hiloPrincipal = new Handler(Looper.getMainLooper());

    public static synchronized Repositorio obtener(Context context) {
        if (instancia == null) {
            instancia = new Repositorio(context.getApplicationContext());
        }
        return instancia;
    }

    private Repositorio(Context appContext) {
        db = AppDatabase.obtener(appContext);
        // Es la primera tarea del único hilo: nada se lee antes de terminar la migración.
        ejecutar(() -> MigradorPreferencias.migrarSiHaceFalta(appContext, db));
    }

    private void ejecutar(Runnable tarea) {
        ejecutor.execute(() -> {
            try {
                tarea.run();
            } catch (Exception e) {
                Log.e(TAG, "Error en operación de base de datos", e);
            }
        });
    }

    private <T> void entregar(Resultado<T> destino, T valor) {
        if (destino == null) return;
        hiloPrincipal.post(() -> destino.alTerminar(valor));
    }

    // ---------------- lectura ----------------

    public void cargarTodo(Resultado<DatosFinancieros> destino) {
        ejecutar(() -> entregar(destino, new DatosFinancieros(
                db.perfilDao().obtener(),
                db.compromisoDao().obtenerTodos(),
                db.deudaDao().obtenerTodas(),
                db.pagoDao().obtenerTodos(),
                db.movimientoAhorroDao().obtenerTodos(),
                db.metaDao().obtenerTodas())));
    }

    public void cargarAhorros(Resultado<DatosAhorro> destino) {
        ejecutar(() -> entregar(destino, new DatosAhorro(
                db.metaDao().obtenerTodas(),
                db.movimientoAhorroDao().obtenerTodos())));
    }

    public void cargarDeudas(Resultado<List<Deuda>> destino) {
        ejecutar(() -> entregar(destino, db.deudaDao().obtenerTodas()));
    }

    public void cargarPagos(Resultado<List<Pago>> destino) {
        ejecutar(() -> entregar(destino, db.pagoDao().obtenerTodos()));
    }

    public void cargarCompromisos(Resultado<List<Compromiso>> destino) {
        ejecutar(() -> entregar(destino, db.compromisoDao().obtenerTodos()));
    }

    /** Entrega null si aún no hay ingreso configurado. */
    public void cargarPerfil(Resultado<PerfilConfig> destino) {
        ejecutar(() -> entregar(destino, db.perfilDao().obtener()));
    }

    // ---------------- escritura ----------------

    /** Guarda la deuda y le asigna su id al objeto recibido. */
    public void insertarDeuda(Deuda deuda) {
        ejecutar(() -> deuda.setId(db.deudaDao().insertar(deuda)));
    }

    public void actualizarDeuda(Deuda deuda) {
        ejecutar(() -> db.deudaDao().actualizar(deuda));
    }

    /** Borra la deuda y todo su historial de pagos. */
    public void eliminarDeuda(Deuda deuda) {
        ejecutar(() -> db.runInTransaction(() -> {
            db.pagoDao().eliminarDeDeuda(deuda.getId());
            db.deudaDao().eliminar(deuda);
        }));
    }

    // ---------------- ahorros ----------------

    /** Guarda la meta y le asigna su id al objeto recibido. */
    public void insertarMeta(Meta meta) {
        ejecutar(() -> meta.setId(db.metaDao().insertar(meta)));
    }

    public void actualizarMeta(Meta meta) {
        ejecutar(() -> db.metaDao().actualizar(meta));
    }

    /** Borra la meta y todos sus aportes y retiros. */
    public void eliminarMeta(Meta meta) {
        ejecutar(() -> db.runInTransaction(() -> {
            db.movimientoAhorroDao().eliminarDeMeta(meta.getId());
            db.metaDao().eliminar(meta);
        }));
    }

    /** Guarda el movimiento y le asigna su id al objeto recibido. */
    public void insertarMovimiento(MovimientoAhorro movimiento) {
        ejecutar(() -> movimiento.setId(db.movimientoAhorroDao().insertar(movimiento)));
    }

    public void actualizarMovimiento(MovimientoAhorro movimiento) {
        ejecutar(() -> db.movimientoAhorroDao().actualizar(movimiento));
    }

    public void eliminarMovimiento(MovimientoAhorro movimiento) {
        ejecutar(() -> db.movimientoAhorroDao().eliminar(movimiento));
    }

    /** Guarda el pago y le asigna su id al objeto recibido. */
    public void insertarPago(Pago pago) {
        ejecutar(() -> pago.setId(db.pagoDao().insertar(pago)));
    }

    public void actualizarPago(Pago pago) {
        ejecutar(() -> db.pagoDao().actualizar(pago));
    }

    public void eliminarPago(Pago pago) {
        ejecutar(() -> db.pagoDao().eliminar(pago));
    }

    /** Guarda el compromiso y le asigna su id al objeto recibido. */
    public void insertarCompromiso(Compromiso compromiso) {
        ejecutar(() -> compromiso.setId(db.compromisoDao().insertar(compromiso)));
    }

    public void actualizarCompromiso(Compromiso compromiso) {
        ejecutar(() -> db.compromisoDao().actualizar(compromiso));
    }

    public void eliminarCompromiso(Compromiso compromiso) {
        ejecutar(() -> db.compromisoDao().eliminar(compromiso));
    }

    public void guardarPerfil(PerfilConfig perfil) {
        ejecutar(() -> {
            perfil.setId(PerfilConfig.ID_UNICO);
            db.perfilDao().guardar(perfil);
        });
    }

    // ---------------- respaldo ----------------

    /** Copia de todos los datos tal como están ahora. */
    public void exportarRespaldo(Resultado<Respaldo> destino) {
        ejecutar(() -> entregar(destino, new Respaldo(
                System.currentTimeMillis(),
                db.perfilDao().obtener(),
                db.compromisoDao().obtenerTodos(),
                db.deudaDao().obtenerTodas(),
                db.pagoDao().obtenerTodos(),
                db.metaDao().obtenerTodas(),
                db.movimientoAhorroDao().obtenerTodos())));
    }

    /**
     * Reemplaza TODOS los datos por los del respaldo, en una sola transacción:
     * si algo falla a la mitad, no cambia nada. Entrega true si salió bien.
     */
    public void restaurarRespaldo(Respaldo r, Resultado<Boolean> destino) {
        ejecutor.execute(() -> {
            boolean ok;
            try {
                db.runInTransaction(() -> {
                    db.movimientoAhorroDao().borrarTodos();
                    db.metaDao().borrarTodas();
                    db.pagoDao().borrarTodos();
                    db.deudaDao().borrarTodas();
                    db.compromisoDao().borrarTodos();
                    db.perfilDao().borrar();

                    db.deudaDao().insertarTodas(r.deudas);
                    db.pagoDao().insertarTodos(r.pagos);
                    db.metaDao().insertarTodas(r.metas);
                    db.movimientoAhorroDao().insertarTodos(r.movimientos);
                    db.compromisoDao().insertarTodos(r.compromisos);
                    if (r.perfil != null) {
                        r.perfil.setId(PerfilConfig.ID_UNICO);
                        db.perfilDao().guardar(r.perfil);
                    }
                });
                ok = true;
            } catch (Exception e) {
                Log.e(TAG, "No se pudo restaurar el respaldo", e);
                ok = false;
            }
            entregar(destino, ok);
        });
    }
}
