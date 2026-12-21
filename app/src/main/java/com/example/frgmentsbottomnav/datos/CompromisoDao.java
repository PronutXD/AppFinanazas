package com.example.frgmentsbottomnav.datos;

import androidx.room.Dao;
import androidx.room.Delete;
import androidx.room.Insert;
import androidx.room.Query;
import androidx.room.Update;

import com.example.frgmentsbottomnav.Modelo.Compromiso;

import java.util.List;

@Dao
public interface CompromisoDao {

    /** Más recientes primero. */
    @Query("SELECT * FROM compromisos ORDER BY id DESC")
    List<Compromiso> obtenerTodos();

    @Query("SELECT COUNT(*) FROM compromisos")
    int contar();

    @Insert
    long insertar(Compromiso compromiso);

    @Query("DELETE FROM compromisos")
    void borrarTodos();

    @Insert
    void insertarTodos(List<Compromiso> compromisos);

    @Update
    void actualizar(Compromiso compromiso);

    @Delete
    void eliminar(Compromiso compromiso);
}
