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

    @Update
    void actualizar(Deuda deuda);

    @Delete
    void eliminar(Deuda deuda);
}
