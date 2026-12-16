package com.example.frgmentsbottomnav.datos;

import android.content.Context;

import androidx.room.Database;
import androidx.room.Room;
import androidx.room.RoomDatabase;

import com.example.frgmentsbottomnav.Modelo.Compromiso;
import com.example.frgmentsbottomnav.Modelo.Deuda;
import com.example.frgmentsbottomnav.Modelo.PerfilConfig;

@Database(
        entities = {Deuda.class, Compromiso.class, PerfilConfig.class},
        version = 1,
        exportSchema = true
)
public abstract class AppDatabase extends RoomDatabase {

    private static final String NOMBRE_BD = "finanzas.db";
    private static volatile AppDatabase instancia;

    public abstract DeudaDao deudaDao();

    public abstract CompromisoDao compromisoDao();

    public abstract PerfilDao perfilDao();

    public static AppDatabase obtener(Context context) {
        if (instancia == null) {
            synchronized (AppDatabase.class) {
                if (instancia == null) {
                    instancia = Room.databaseBuilder(
                            context.getApplicationContext(), AppDatabase.class, NOMBRE_BD).build();
                }
            }
        }
        return instancia;
    }
}
