package com.renta.model;

/**
 * Cupón promocional con porcentaje de descuento y mínimo de días requeridos.
 * <p>
 * Su descuento alimenta la sobrecarga {@link Vehiculo#calcularCostoRenta(int, double)}.
 * </p>
 */
public class Oferta {

    public static final double DESCUENTO_MIN = 1.0;
    public static final double DESCUENTO_MAX = 50.0;

    private int id;
    private String codigo;
    private String descripcion;
    private double porcentajeDescuento;
    private int diasMinimos;
    private boolean activa;

    public Oferta() {
        this.diasMinimos = 1;
        this.activa = true;
    }

    public Oferta(int id, String codigo, String descripcion, double porcentajeDescuento, int diasMinimos, boolean activa) {
        this.id = id;
        setCodigo(codigo);
        setDescripcion(descripcion);
        setPorcentajeDescuento(porcentajeDescuento);
        setDiasMinimos(diasMinimos);
        this.activa = activa;
    }

    public void validar() {
        setCodigo(codigo);
        setDescripcion(descripcion);
        setPorcentajeDescuento(porcentajeDescuento);
        setDiasMinimos(diasMinimos);
    }

    public int getId() {
        return id;
    }

    public void setId(int id) {
        this.id = id;
    }

    public String getCodigo() {
        return codigo;
    }

    public void setCodigo(String codigo) {
        if (codigo == null || codigo.trim().length() < 3) {
            throw new IllegalArgumentException("El código de oferta debe tener al menos 3 caracteres.");
        }
        this.codigo = codigo.trim().toUpperCase();
    }

    public String getDescripcion() {
        return descripcion;
    }

    public void setDescripcion(String descripcion) {
        if (descripcion == null || descripcion.trim().isEmpty()) {
            throw new IllegalArgumentException("La descripción de la oferta no puede estar vacía.");
        }
        this.descripcion = descripcion.trim();
    }

    public double getPorcentajeDescuento() {
        return porcentajeDescuento;
    }

    public void setPorcentajeDescuento(double porcentajeDescuento) {
        if (porcentajeDescuento < DESCUENTO_MIN || porcentajeDescuento > DESCUENTO_MAX) {
            throw new IllegalArgumentException("El descuento de la oferta debe estar entre 1% y 50%.");
        }
        this.porcentajeDescuento = porcentajeDescuento;
    }

    public int getDiasMinimos() {
        return diasMinimos;
    }

    public void setDiasMinimos(int diasMinimos) {
        if (diasMinimos < 1) {
            throw new IllegalArgumentException("Los días mínimos deben ser al menos 1.");
        }
        this.diasMinimos = diasMinimos;
    }

    public boolean isActiva() {
        return activa;
    }

    public void setActiva(boolean activa) {
        this.activa = activa;
    }
}
