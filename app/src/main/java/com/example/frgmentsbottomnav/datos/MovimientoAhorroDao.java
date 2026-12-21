package com.example.frgmentsbottomnav.datos;

import androidx.room.Dao;
import androidx.room.Delete;
import androidx.room.Insert;
import androidx.room.Query;
import androidx.room.Update;

import com.example.frgmentsbottomnav.Modelo.MovimientoAhorro;

import java.util.List;

@Dao
public interface MovimientoAhorroDao {

    /** Más recientes primero. */
    @Query("SELECT * FROM movimientos_ahorro ORDER BY fechaMillis DESC, id DESC")
    List<MovimientoAhorro> obtenerTodos();

    @Query("DELETE FROM movimientos_ahorro WHERE metaId = :metaId")
    void eliminarDeMeta(long metaId);

    @Insert
    long insertar(MovimientoAhorro movimiento);

    @Query("DELETE FROM movimientos_ahorro")
    void borrarTodos();

    @Insert
    void insertarTodos(List<MovimientoAhorro> movimientos);

    @Update
    void actualizar(MovimientoAhorro movimiento);

    @Delete
    void eliminar(MovimientoAhorro movimiento);
}
