package com.example.frgmentsbottomnav.datos;

import android.content.Context;
import android.database.Cursor;

import androidx.annotation.NonNull;
import androidx.room.Database;
import androidx.room.Room;
import androidx.room.RoomDatabase;
import androidx.room.migration.Migration;
import androidx.sqlite.db.SupportSQLiteDatabase;

import com.example.frgmentsbottomnav.Modelo.Compromiso;
import com.example.frgmentsbottomnav.Modelo.Deuda;
import com.example.frgmentsbottomnav.Modelo.Pago;
import com.example.frgmentsbottomnav.Modelo.PerfilConfig;
import com.example.frgmentsbottomnav.util.CalculoDeuda;

@Database(
        entities = {Deuda.class, Compromiso.class, PerfilConfig.class, Pago.class},
        version = 3,
        exportSchema = true
)
public abstract class AppDatabase extends RoomDatabase {

    private static final String NOMBRE_BD = "finanzas.db";
    private static volatile AppDatabase instancia;

    public abstract DeudaDao deudaDao();

    public abstract CompromisoDao compromisoDao();

    public abstract PerfilDao perfilDao();

    public abstract PagoDao pagoDao();

    /**
     * Versión 1 -> 2: aparece el historial de pagos.
     * - Tabla "pagos" (se borra en cascada con su deuda).
     * - Columna deudas.yaPagadoInicial: lo que el usuario ya había pagado antes de registrar pagos.
     *   En las deudas que ya existían se llena con lo que la app venía suponiendo pagado,
     *   para que el saldo no cambie de golpe.
     */
    static final Migration MIGRACION_1_2 = new Migration(1, 2) {
        @Override
        public void migrate(@NonNull SupportSQLiteDatabase db) {
            db.execSQL("ALTER TABLE deudas ADD COLUMN yaPagadoInicial REAL NOT NULL DEFAULT 0");
            db.execSQL("CREATE TABLE IF NOT EXISTS pagos ("
                    + "id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, "
                    + "deudaId INTEGER NOT NULL, "
                    + "monto REAL NOT NULL, "
                    + "fechaMillis INTEGER NOT NULL, "
                    + "FOREIGN KEY(deudaId) REFERENCES deudas(id) ON UPDATE NO ACTION ON DELETE CASCADE)");
            db.execSQL("CREATE INDEX IF NOT EXISTS index_pagos_deudaId ON pagos (deudaId)");

            long ahora = System.currentTimeMillis();
            Cursor c = db.query("SELECT id, montoTotal, tieneInteres, tasaInteresAnual, tiempoPlazo, "
                    + "unidadTiempo, cuotaMensual, fechaCreacionMillis, modoPago FROM deudas");
            try {
                while (c.moveToNext()) {
                    Deuda d = new Deuda();
                    long id = c.getLong(0);
                    d.setMontoTotal(c.getDouble(1));
                    d.setTieneInteres(c.getInt(2) != 0);
                    d.setTasaInteresAnual(c.getDouble(3));
                    d.setTiempoPlazo(c.getInt(4));
                    d.setUnidadTiempo(c.isNull(5) ? null : c.getString(5));
                    d.setCuotaMensual(c.getDouble(6));
                    d.setFechaCreacionMillis(c.getLong(7));
                    d.setModoPago(c.isNull(8) ? null : c.getString(8));

                    double pagado = CalculoDeuda.pagadoSupuesto(d, ahora);
                    db.execSQL("UPDATE deudas SET yaPagadoInicial = ? WHERE id = ?",
                            new Object[]{pagado, id});
                }
            } finally {
                c.close();
            }
        }
    };

    /** v3: día de cobro y cuotas ya cubiertas al registrar (calendario de cuotas por día de cobro). */
    static final Migration MIGRACION_2_3 = new Migration(2, 3) {
        @Override
        public void migrate(@NonNull SupportSQLiteDatabase db) {
            db.execSQL("ALTER TABLE deudas ADD COLUMN diaCobro INTEGER NOT NULL DEFAULT 0");
            db.execSQL("ALTER TABLE deudas ADD COLUMN cuotasCubiertas INTEGER NOT NULL DEFAULT 0");
        }
    };

    public static AppDatabase obtener(Context context) {
        if (instancia == null) {
            synchronized (AppDatabase.class) {
                if (instancia == null) {
                    instancia = Room.databaseBuilder(
                                    context.getApplicationContext(), AppDatabase.class, NOMBRE_BD)
                            .addMigrations(MIGRACION_1_2, MIGRACION_2_3)
                            .build();
                }
            }
        }
        return instancia;
    }
}
