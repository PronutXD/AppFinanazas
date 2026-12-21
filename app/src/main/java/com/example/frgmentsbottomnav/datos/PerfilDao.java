package com.example.frgmentsbottomnav.datos;

import androidx.room.Dao;
import androidx.room.Insert;
import androidx.room.OnConflictStrategy;
import androidx.room.Query;

import com.example.frgmentsbottomnav.Modelo.PerfilConfig;

@Dao
public interface PerfilDao {

    /** Devuelve null si el usuario aún no ha configurado su ingreso. */
    @Query("SELECT * FROM perfil WHERE id = 1")
    PerfilConfig obtener();

    @Query("DELETE FROM perfil")
    void borrar();

    /** Crea la fila o la reemplaza si ya existe. */
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    void guardar(PerfilConfig perfil);
}
