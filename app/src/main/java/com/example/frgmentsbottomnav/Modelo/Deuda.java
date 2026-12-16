package com.example.frgmentsbottomnav.Modelo;

public class Deuda {
    private String nombre;
    private String montoTotal;
    private String tipoDeuda; // "Bancaria" o "Personal"
    private boolean tieneInteres; // Útil principalmente para préstamos personales
    private double tasaInteresAnual; // Porcentaje de interés (ej. 12.5)
    private int tiempoPlazo; // Valor numérico del plazo
    private String unidadTiempo; // "Días", "Meses" o "Años"
    private String cuotaMensual; // Pago mensual estimado/acordado
    private String descripcion;
    private long fechaCreacionMillis; // Marca de tiempo para calcular la amortización progresiva
    private String modoPago; // "CUOTAS" o "UNICO". Null en deudas guardadas por versiones anteriores = CUOTAS

    public static final String MODO_CUOTAS = "CUOTAS";
    public static final String MODO_UNICO = "UNICO";

    // Constructor completo
    public Deuda(String nombre, String montoTotal, String tipoDeuda, boolean tieneInteres,
                 double tasaInteresAnual, int tiempoPlazo, String unidadTiempo,
                 String cuotaMensual, String descripcion) {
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
    }

    // Getters y Setters
    public String getNombre() { return nombre; }
    public void setNombre(String nombre) { this.nombre = nombre; }

    public String getMontoTotal() { return montoTotal; }
    public void setMontoTotal(String montoTotal) { this.montoTotal = montoTotal; }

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

    public String getCuotaMensual() { return cuotaMensual; }
    public void setCuotaMensual(String cuotaMensual) { this.cuotaMensual = cuotaMensual; }

    public String getDescripcion() { return descripcion; }
    public void setDescripcion(String descripcion) { this.descripcion = descripcion; }

    public String getModoPago() { return MODO_UNICO.equals(modoPago) ? MODO_UNICO : MODO_CUOTAS; }
    public void setModoPago(String modoPago) { this.modoPago = modoPago; }
    public boolean esPagoUnico() { return MODO_UNICO.equals(modoPago); }

    public long getFechaCreacionMillis() { return fechaCreacionMillis; }
    public void setFechaCreacionMillis(long fechaCreacionMillis) { this.fechaCreacionMillis = fechaCreacionMillis; }
}