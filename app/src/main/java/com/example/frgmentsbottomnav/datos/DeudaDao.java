package com.example.frgmentsbottomnav.datos;

import androidx.room.Dao;
import androidx.room.Delete;
import androidx.room.Insert;
import androidx.room.Query;
import androidx.room.Update;

import com.example.frgmentsbottomnav.Modelo.Deuda;

import java.util.List;

@Dao
public interface DeudaDao {

    /** Más recientes primero (el id crece con cada deuda nueva). */
    @Query("SELECT * FROM deudas ORDER BY id DESC")
    List<Deuda> obtenerTodas();

    @Query("SELECT COUNT(*) FROM deudas")
    int contar();

    @Insert
    long insertar(Deuda deuda);

    @Query("DELETE FROM deudas")
    void borrarTodas();

    /** Para restaurar un respaldo: conserva los ids que traen las deudas. */
    @Insert
    void insertarTodas(List<Deuda> deudas);

    @Update
    void actualizar(Deuda deuda);

    @Delete
    void eliminar(Deuda deuda);
}
