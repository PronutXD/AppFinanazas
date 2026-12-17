package com.example.frgmentsbottomnav.Modelo;

import androidx.room.Entity;
import androidx.room.ForeignKey;
import androidx.room.Ignore;
import androidx.room.Index;
import androidx.room.PrimaryKey;

/**
 * Un pago confirmado por el usuario. No está atado a un número de cuota:
 * los pagos van cubriendo las cuotas en orden, así un abono extra adelanta
 * cuotas sin trámite extra. Si se borra la deuda, se borran sus pagos.
 */
@Entity(
        tableName = "pagos",
        foreignKeys = @ForeignKey(
                entity = Deuda.class,
                parentColumns = "id",
                childColumns = "deudaId",
                onDelete = ForeignKey.CASCADE),
        indices = {@Index("deudaId")}
)
public class Pago {

    @PrimaryKey(autoGenerate = true)
    private long id;

    private long deudaId;
    private double monto;
    private long fechaMillis;

    public Pago() {
    }

    @Ignore
    public Pago(long deudaId, double monto, long fechaMillis) {
        this.deudaId = deudaId;
        this.monto = monto;
        this.fechaMillis = fechaMillis;
    }

    public long getId() { return id; }
    public void setId(long id) { this.id = id; }

    public long getDeudaId() { return deudaId; }
    public void setDeudaId(long deudaId) { this.deudaId = deudaId; }

    public double getMonto() { return monto; }
    public void setMonto(double monto) { this.monto = monto; }

    public long getFechaMillis() { return fechaMillis; }
    public void setFechaMillis(long fechaMillis) { this.fechaMillis = fechaMillis; }
}
