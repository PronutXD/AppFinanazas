package com.example.frgmentsbottomnav.Modelo;

import androidx.room.ColumnInfo;
import androidx.room.Entity;
import androidx.room.Ignore;
import androidx.room.PrimaryKey;

@Entity(tableName = "deudas")
public class Deuda {

    public static final String MODO_CUOTAS = "CUOTAS";
    public static final String MODO_UNICO = "UNICO";

    @PrimaryKey(autoGenerate = true)
    private long id;

    private String nombre;
    private double montoTotal;
    private String tipoDeuda; // "Bancaria" o "Personal"
    private boolean tieneInteres; // Útil principalmente para préstamos personales
    private double tasaInteresAnual; // Porcentaje de interés (ej. 12.5)
    private int tiempoPlazo; // Valor numérico del plazo
    private String unidadTiempo; // "Días", "Meses" o "Años"
    private double cuotaMensual; // Pago mensual estimado/acordado (en pago único = el monto total)
    private String descripcion;
    private long fechaCreacionMillis; // Marca de tiempo para calcular la amortización progresiva
    private String modoPago; // "CUOTAS" o "UNICO"

    // Lo que el usuario ya había pagado antes de empezar a registrar pagos en la app
    @ColumnInfo(defaultValue = "0")
    private double yaPagadoInicial;

    // Día del mes en que se cobra la cuota: 0 = el mismo día en que se registró (deudas antiguas),
    // 1..31 = día fijo, DIA_FIN_DE_MES = último día de cada mes.
    public static final int DIA_FIN_DE_MES = 99;
    @ColumnInfo(defaultValue = "0")
    private int diaCobro;

    // Cuotas completas que ya estaban cubiertas por "yaPagadoInicial" al registrar la deuda.
    // Corren el calendario: la primera cuota pendiente se cobra en el próximo cobro del banco.
    @ColumnInfo(defaultValue = "0")
    private int cuotasCubiertas;

    // Constructor que usa Room para leer filas de la base de datos
    public Deuda() {
        this.modoPago = MODO_CUOTAS;
    }

    // Constructor completo para crear deudas nuevas desde el formulario
    @Ignore
    public Deuda(String nombre, double montoTotal, String tipoDeuda, boolean tieneInteres,
                 double tasaInteresAnual, int tiempoPlazo, String unidadTiempo,
                 double cuotaMensual, String descripcion) {
        this.nombre = nombre;
        this.montoTotal = montoTotal;
        this.tipoDeuda = tipoDeuda;
        this.tieneInteres = tieneInteres;
        this.tasaInteresAnual = tasaInteresAnual;
        this.tiempoPlazo = tiempoPlazo;
        this.unidadTiempo = unidadTiempo;
        this.cuotaMensual = cuotaMensual;
        this.descripcion = descripcion;
        this.fechaCreacionMillis = System.currentTimeMillis(); // Guarda la fecha/hora actual de creación
        this.modoPago = MODO_CUOTAS;
    }

    // Getters y Setters
    public long getId() { return id; }
    public void setId(long id) { this.id = id; }

    public String getNombre() { return nombre; }
    public void setNombre(String nombre) { this.nombre = nombre; }

    public double getMontoTotal() { return montoTotal; }
    public void setMontoTotal(double montoTotal) { this.montoTotal = montoTotal; }

    public String getTipoDeuda() { return tipoDeuda; }
    public void setTipoDeuda(String tipoDeuda) { this.tipoDeuda = tipoDeuda; }

    public boolean isTieneInteres() { return tieneInteres; }
    public void setTieneInteres(boolean tieneInteres) { this.tieneInteres = tieneInteres; }

    public double getTasaInteresAnual() { return tasaInteresAnual; }
    public void setTasaInteresAnual(double tasaInteresAnual) { this.tasaInteresAnual = tasaInteresAnual; }

    public int getTiempoPlazo() { return tiempoPlazo; }
    public void setTiempoPlazo(int tiempoPlazo) { this.tiempoPlazo = tiempoPlazo; }

    public String getUnidadTiempo() { return unidadTiempo; }
    public void setUnidadTiempo(String unidadTiempo) { this.unidadTiempo = unidadTiempo; }

    public double getCuotaMensual() { return cuotaMensual; }
    public void setCuotaMensual(double cuotaMensual) { this.cuotaMensual = cuotaMensual; }

    public String getDescripcion() { return descripcion; }
    public void setDescripcion(String descripcion) { this.descripcion = descripcion; }

    public int getDiaCobro() { return diaCobro; }
    public void setDiaCobro(int diaCobro) { this.diaCobro = diaCobro; }

    public int getCuotasCubiertas() { return cuotasCubiertas; }
    public void setCuotasCubiertas(int cuotasCubiertas) { this.cuotasCubiertas = cuotasCubiertas; }

    public double getYaPagadoInicial() { return yaPagadoInicial; }
    public void setYaPagadoInicial(double yaPagadoInicial) { this.yaPagadoInicial = yaPagadoInicial; }

    public long getFechaCreacionMillis() { return fechaCreacionMillis; }
    public void setFechaCreacionMillis(long fechaCreacionMillis) { this.fechaCreacionMillis = fechaCreacionMillis; }

    public String getModoPago() { return MODO_UNICO.equals(modoPago) ? MODO_UNICO : MODO_CUOTAS; }
    public void setModoPago(String modoPago) { this.modoPago = modoPago; }

    public boolean esPagoUnico() { return MODO_UNICO.equals(modoPago); }
}
