package com.example.frgmentsbottomnav.datos;

import androidx.room.Dao;
import androidx.room.Delete;
import androidx.room.Insert;
import androidx.room.Query;
import androidx.room.Update;

import com.example.frgmentsbottomnav.Modelo.Meta;

import java.util.List;

@Dao
public interface MetaDao {

    @Query("SELECT * FROM metas ORDER BY id DESC")
    List<Meta> obtenerTodas();

    @Insert
    long insertar(Meta meta);

    @Update
    void actualizar(Meta meta);

    @Delete
    void eliminar(Meta meta);
}
