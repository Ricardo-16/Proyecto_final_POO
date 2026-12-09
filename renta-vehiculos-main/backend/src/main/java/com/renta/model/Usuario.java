package com.renta.model;

/**
 * Entidad cliente que contrata rentas de vehículos.
 * <p>
 * <b>Encapsulamiento:</b> atributos privados, constructores sobrecargados y validaciones
 * de correo, licencia, saldo disponible, línea de crédito y estado de sanción.
 * </p>
 */
public class Usuario {

    public static final double SALDO_INICIAL_DEFECTO = 5000.0;
    public static final double LIMITE_CREDITO_DEFECTO = 15000.0;

    private int id;
    private String nombre;
    private String correo;
    private String licencia;
    private double saldoCredito;
    private double limiteCredito;
    private double creditoUsado;
    private boolean sancionado;
    private double multaPendiente;
    private String motivoSancion;

    public Usuario() {
        this.saldoCredito = SALDO_INICIAL_DEFECTO;
        this.limiteCredito = LIMITE_CREDITO_DEFECTO;
        this.creditoUsado = 0.0;
        this.sancionado = false;
        this.multaPendiente = 0.0;
    }

    public Usuario(int id, String nombre, String correo, String licencia,
                   double saldoCredito, double limiteCredito, double creditoUsado,
                   boolean sancionado, double multaPendiente, String motivoSancion) {
        this.id = id;
        setNombre(nombre);
        setCorreo(correo);
        setLicencia(licencia);
        setSaldoCredito(saldoCredito);
        setLimiteCredito(limiteCredito);
        setCreditoUsado(creditoUsado);
        this.sancionado = sancionado;
        setMultaPendiente(multaPendiente);
        setMotivoSancion(motivoSancion);
    }

    public void validar() {
        setNombre(nombre);
        setCorreo(correo);
        setLicencia(licencia);
        setSaldoCredito(saldoCredito);
        setLimiteCredito(limiteCredito);
        setCreditoUsado(creditoUsado);
        setMultaPendiente(multaPendiente);
    }

    public double getCreditoDisponible() {
        return Math.max(0.0, limiteCredito - creditoUsado);
    }

    public int getId() {
        return id;
    }

    public void setId(int id) {
        this.id = id;
    }

    public String getNombre() {
        return nombre;
    }

    public void setNombre(String nombre) {
        if (nombre == null || nombre.trim().isEmpty()) {
            throw new IllegalArgumentException("El nombre del usuario no puede estar vacío.");
        }
        this.nombre = nombre.trim();
    }

    public String getCorreo() {
        return correo;
    }

    public void setCorreo(String correo) {
        if (correo == null || !correo.trim().contains("@")) {
            throw new IllegalArgumentException("El correo del usuario no es válido.");
        }
        this.correo = correo.trim().toLowerCase();
    }

    public String getLicencia() {
        return licencia;
    }

    public void setLicencia(String licencia) {
        if (licencia == null || licencia.trim().length() < 4) {
            throw new IllegalArgumentException("La licencia debe tener al menos 4 caracteres.");
        }
        this.licencia = licencia.trim().toUpperCase();
    }

    public double getSaldoCredito() {
        return saldoCredito;
    }

    public void setSaldoCredito(double saldoCredito) {
        if (saldoCredito < 0) {
            throw new IllegalArgumentException("El saldo no puede ser negativo.");
        }
        this.saldoCredito = saldoCredito;
    }

    public double getLimiteCredito() {
        return limiteCredito;
    }

    public void setLimiteCredito(double limiteCredito) {
        if (limiteCredito < 0) {
            throw new IllegalArgumentException("El límite de crédito no puede ser negativo.");
        }
        this.limiteCredito = limiteCredito;
    }

    public double getCreditoUsado() {
        return creditoUsado;
    }

    public void setCreditoUsado(double creditoUsado) {
        if (creditoUsado < 0) {
            throw new IllegalArgumentException("El crédito usado no puede ser negativo.");
        }
        this.creditoUsado = creditoUsado;
    }

    public boolean isSancionado() {
        return sancionado;
    }

    public void setSancionado(boolean sancionado) {
        this.sancionado = sancionado;
    }

    public double getMultaPendiente() {
        return multaPendiente;
    }

    public void setMultaPendiente(double multaPendiente) {
        if (multaPendiente < 0) {
            throw new IllegalArgumentException("La multa pendiente no puede ser negativa.");
        }
        this.multaPendiente = multaPendiente;
    }

    public String getMotivoSancion() {
        return motivoSancion;
    }

    public void setMotivoSancion(String motivoSancion) {
        this.motivoSancion = (motivoSancion == null || motivoSancion.trim().isEmpty()) ? null : motivoSancion.trim();
    }
}
