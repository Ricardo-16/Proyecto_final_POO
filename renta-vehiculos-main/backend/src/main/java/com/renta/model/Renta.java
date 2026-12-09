package com.renta.model;

/**
 * Transacción de renta que relaciona a un {@link Usuario} con un {@link Vehiculo},
 * almacenando el desglose financiero (contado o crédito), el periodo en días simulados
 * y posibles reportes de daños con multa.
 */
public class Renta {

    public static final String ESTADO_ACTIVA = "ACTIVA";
    public static final String ESTADO_FINALIZADA = "FINALIZADA";
    public static final String ESTADO_CON_DANOS = "CON_DANOS";

    public static final String PAGO_CONTADO = "CONTADO";
    public static final String PAGO_CREDITO = "CREDITO";

    private int id;
    private int usuarioId;
    private int vehiculoId;
    private String usuarioNombre;
    private String vehiculoResumen;
    private int diaInicio;
    private int diasContratados;
    private int diaFin;
    private String ofertaCodigo;
    private double descuentoAplicado;
    private double costoTotal;
    private String modalidadPago;
    private int plazosMeses;
    private double interesAplicado;
    private double totalConInteres;
    private double cuotaMensual;
    private String estado;
    private String reporteDanos;
    private String severidadDano;
    private double montoSancion;

    public Renta() {
        this.estado = ESTADO_ACTIVA;
        this.modalidadPago = PAGO_CONTADO;
    }

    public int getId() { return id; }
    public void setId(int id) { this.id = id; }

    public int getUsuarioId() { return usuarioId; }
    public void setUsuarioId(int usuarioId) { this.usuarioId = usuarioId; }

    public int getVehiculoId() { return vehiculoId; }
    public void setVehiculoId(int vehiculoId) { this.vehiculoId = vehiculoId; }

    public String getUsuarioNombre() { return usuarioNombre; }
    public void setUsuarioNombre(String usuarioNombre) { this.usuarioNombre = usuarioNombre; }

    public String getVehiculoResumen() { return vehiculoResumen; }
    public void setVehiculoResumen(String vehiculoResumen) { this.vehiculoResumen = vehiculoResumen; }

    public int getDiaInicio() { return diaInicio; }
    public void setDiaInicio(int diaInicio) { this.diaInicio = diaInicio; }

    public int getDiasContratados() { return diasContratados; }
    public void setDiasContratados(int diasContratados) { this.diasContratados = diasContratados; }

    public int getDiaFin() { return diaFin; }
    public void setDiaFin(int diaFin) { this.diaFin = diaFin; }

    public String getOfertaCodigo() { return ofertaCodigo; }
    public void setOfertaCodigo(String ofertaCodigo) { this.ofertaCodigo = ofertaCodigo; }

    public double getDescuentoAplicado() { return descuentoAplicado; }
    public void setDescuentoAplicado(double descuentoAplicado) { this.descuentoAplicado = descuentoAplicado; }

    public double getCostoTotal() { return costoTotal; }
    public void setCostoTotal(double costoTotal) { this.costoTotal = costoTotal; }

    public String getModalidadPago() { return modalidadPago; }
    public void setModalidadPago(String modalidadPago) { this.modalidadPago = modalidadPago; }

    public int getPlazosMeses() { return plazosMeses; }
    public void setPlazosMeses(int plazosMeses) { this.plazosMeses = plazosMeses; }

    public double getInteresAplicado() { return interesAplicado; }
    public void setInteresAplicado(double interesAplicado) { this.interesAplicado = interesAplicado; }

    public double getTotalConInteres() { return totalConInteres; }
    public void setTotalConInteres(double totalConInteres) { this.totalConInteres = totalConInteres; }

    public double getCuotaMensual() { return cuotaMensual; }
    public void setCuotaMensual(double cuotaMensual) { this.cuotaMensual = cuotaMensual; }

    public String getEstado() { return estado; }
    public void setEstado(String estado) { this.estado = estado; }

    public String getReporteDanos() { return reporteDanos; }
    public void setReporteDanos(String reporteDanos) { this.reporteDanos = reporteDanos; }

    public String getSeveridadDano() { return severidadDano; }
    public void setSeveridadDano(String severidadDano) { this.severidadDano = severidadDano; }

    public double getMontoSancion() { return montoSancion; }
    public void setMontoSancion(double montoSancion) { this.montoSancion = montoSancion; }
}
