package com.example.frgmentsbottomnav.Modelo;

import androidx.room.Entity;
import androidx.room.ForeignKey;
import androidx.room.Ignore;
import androidx.room.Index;
import androidx.room.PrimaryKey;

/**
 * Un aporte a una meta, o un retiro de ella (con su motivo en {@code nota}).
 * El monto siempre es positivo; el tipo dice si suma o resta.
 */
@Entity(
        tableName = "movimientos_ahorro",
        foreignKeys = @ForeignKey(
                entity = Meta.class,
                parentColumns = "id",
                childColumns = "metaId",
                onDelete = ForeignKey.CASCADE),
        indices = {@Index("metaId")}
)
public class MovimientoAhorro {

    public static final String APORTE = "APORTE";
    public static final String RETIRO = "RETIRO";

    @PrimaryKey(autoGenerate = true)
    private long id;

    private long metaId;
    private double monto;
    private String tipo;
    private long fechaMillis;
    private String nota;

    public MovimientoAhorro() {
    }

    @Ignore
    public MovimientoAhorro(long metaId, double monto, String tipo, long fechaMillis, String nota) {
        this.metaId = metaId;
        this.monto = monto;
        this.tipo = tipo;
        this.fechaMillis = fechaMillis;
        this.nota = nota;
    }

    public boolean esRetiro() { return RETIRO.equals(tipo); }

    /** Efecto sobre lo ahorrado: + aporte, − retiro. */
    public double conSigno() { return esRetiro() ? -monto : monto; }

    public long getId() { return id; }
    public void setId(long id) { this.id = id; }

    public long getMetaId() { return metaId; }
    public void setMetaId(long metaId) { this.metaId = metaId; }

    public double getMonto() { return monto; }
    public void setMonto(double monto) { this.monto = monto; }

    public String getTipo() { return tipo; }
    public void setTipo(String tipo) { this.tipo = tipo; }

    public long getFechaMillis() { return fechaMillis; }
    public void setFechaMillis(long fechaMillis) { this.fechaMillis = fechaMillis; }

    public String getNota() { return nota; }
    public void setNota(String nota) { this.nota = nota; }
}
