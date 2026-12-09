package com.renta.model;

/**
 * Subclase concreta que representa una motocicleta.
 * <p>
 * <b>Herencia y Polimorfismo:</b> hereda de {@link Vehiculo} mediante {@code super(...)}
 * y sobreescribe ({@code @Override}) {@link #calcularCostoRenta(int)} sumando un 15% de seguro
 * para cilindradas desde {@value #CILINDRADA_ALTA}cc y tarifa única de casco ({@value #TARIFA_CASCO}).
 * </p>
 */
public class Motocicleta extends Vehiculo {

    public static final String TIPO = "MOTOCICLETA";
    public static final int CILINDRADA_MINIMA = 50;
    public static final int CILINDRADA_MAXIMA = 2500;
    public static final int CILINDRADA_ALTA = 500;
    public static final double FACTOR_SEGURO_ALTA_CILINDRADA = 1.15;
    public static final double TARIFA_CASCO = 80.0;

    private int cilindrada;
    private boolean incluyeCasco;

    /** Constructor vacío para deserialización JSON. */
    public Motocicleta() {
        super();
    }

    /**
     * Construye una motocicleta completa reutilizando el constructor padre {@link Vehiculo}.
     *
     * @param id           identificador único
     * @param marca        fabricante
     * @param modelo       modelo
     * @param anio         año entre 1980 y 2027
     * @param tarifaDiaria tarifa base por día
     * @param disponible   disponibilidad inicial
     * @param cilindrada   cilindrada en cc ({@value #CILINDRADA_MINIMA} a {@value #CILINDRADA_MAXIMA})
     * @param incluyeCasco {@code true} si entrega casco de protección
     */
    public Motocicleta(int id, String marca, String modelo, int anio, double tarifaDiaria,
                       boolean disponible, int cilindrada, boolean incluyeCasco) {
        super(id, marca, modelo, anio, tarifaDiaria, disponible);
        setCilindrada(cilindrada);
        this.incluyeCasco = incluyeCasco;
    }

    /**
     * Calcula el costo aplicando recargo de seguro (+15%) si {@code cilindrada >= 500}
     * y cargo fijo de {@value #TARIFA_CASCO} cuando incluye casco.
     *
     * @param dias días contratados (mayor a 0)
     * @return monto total para una motocicleta
     */
    @Override
    public double calcularCostoRenta(int dias) {
        if (dias <= 0) {
            throw new IllegalArgumentException("Los días de renta deben ser mayores a 0.");
        }
        double total = getTarifaDiaria() * dias;
        if (cilindrada >= CILINDRADA_ALTA) {
            total *= FACTOR_SEGURO_ALTA_CILINDRADA; // Seguro extra por alta cilindrada
        }
        if (incluyeCasco) {
            total += TARIFA_CASCO; // Tarifa fija por casco
        }
        return total;
    }

    @Override
    protected void validarAtributosEspecificos() {
        setCilindrada(cilindrada);
    }

    public int getCilindrada() {
        return cilindrada;
    }

    public void setCilindrada(int cilindrada) {
        if (cilindrada < CILINDRADA_MINIMA || cilindrada > CILINDRADA_MAXIMA) {
            throw new IllegalArgumentException("La cilindrada debe estar entre 50cc y 2500cc.");
        }
        this.cilindrada = cilindrada;
    }

    public boolean isIncluyeCasco() {
        return incluyeCasco;
    }

    public void setIncluyeCasco(boolean incluyeCasco) {
        this.incluyeCasco = incluyeCasco;
    }
}
