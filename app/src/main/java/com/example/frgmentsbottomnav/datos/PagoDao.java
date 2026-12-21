package com.example.frgmentsbottomnav.datos;

import androidx.room.Dao;
import androidx.room.Delete;
import androidx.room.Insert;
import androidx.room.Query;
import androidx.room.Update;

import com.example.frgmentsbottomnav.Modelo.Pago;

import java.util.List;

@Dao
public interface PagoDao {

    /** Más recientes primero. */
    @Query("SELECT * FROM pagos ORDER BY fechaMillis DESC, id DESC")
    List<Pago> obtenerTodos();

    @Query("SELECT * FROM pagos WHERE deudaId = :deudaId ORDER BY fechaMillis DESC, id DESC")
    List<Pago> obtenerDeDeuda(long deudaId);

    @Query("DELETE FROM pagos WHERE deudaId = :deudaId")
    void eliminarDeDeuda(long deudaId);

    @Insert
    long insertar(Pago pago);

    @Query("DELETE FROM pagos")
    void borrarTodos();

    @Insert
    void insertarTodos(List<Pago> pagos);

    @Update
    void actualizar(Pago pago);

    @Delete
    void eliminar(Pago pago);
}
