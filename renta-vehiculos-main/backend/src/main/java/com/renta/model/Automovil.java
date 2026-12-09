package com.renta.model;

/**
 * Subclase concreta que representa un automóvil de pasajeros.
 * <p>
 * <b>Herencia y Polimorfismo:</b> extiende {@link Vehiculo} reutilizando su estado vía {@code super(...)}
 * y sobreescribe ({@code @Override}) {@link #calcularCostoRenta(int)} agregando cargo por A/C
 * y 10% de descuento en rentas semanales ({@value #DIAS_RENTA_SEMANAL} días o más).
 * </p>
 */
public class Automovil extends Vehiculo {

    public static final String TIPO = "AUTOMOVIL";
    public static final int PUERTAS_MINIMAS = 2;
    public static final int PUERTAS_MAXIMAS = 5;
    public static final double CARGO_AIRE_POR_DIA = 150.0;
    public static final int DIAS_RENTA_SEMANAL = 7;
    public static final double FACTOR_DESCUENTO_SEMANAL = 0.90;

    private int numPuertas;
    private boolean tieneAireAcondicionado;

    /** Constructor vacío para deserialización JSON. */
    public Automovil() {
        super();
    }

    /**
     * Construye un automóvil completo delegando los campos comunes a {@link Vehiculo}.
     *
     * @param id                     identificador único
     * @param marca                  fabricante
     * @param modelo                 modelo
     * @param anio                   año entre 1980 y 2027
     * @param tarifaDiaria           tarifa base por día
     * @param disponible             disponibilidad inicial
     * @param numPuertas             cantidad de puertas ({@value #PUERTAS_MINIMAS} a {@value #PUERTAS_MAXIMAS})
     * @param tieneAireAcondicionado {@code true} si incluye A/C
     */
    public Automovil(int id, String marca, String modelo, int anio, double tarifaDiaria,
                     boolean disponible, int numPuertas, boolean tieneAireAcondicionado) {
        super(id, marca, modelo, anio, tarifaDiaria, disponible);
        setNumPuertas(numPuertas);
        this.tieneAireAcondicionado = tieneAireAcondicionado;
    }

    /**
     * Calcula el costo aplicando cargo diario por A/C ({@value #CARGO_AIRE_POR_DIA})
     * y descuento del 10% a partir de {@value #DIAS_RENTA_SEMANAL} días.
     *
     * @param dias días contratados (mayor a 0)
     * @return monto total para un automóvil
     */
    @Override
    public double calcularCostoRenta(int dias) {
        if (dias <= 0) {
            throw new IllegalArgumentException("Los días de renta deben ser mayores a 0.");
        }
        double total = getTarifaDiaria() * dias;
        if (tieneAireAcondicionado) {
            total += CARGO_AIRE_POR_DIA * dias; // Cargo extra por A/C
        }
        if (dias >= DIAS_RENTA_SEMANAL) {
            total *= FACTOR_DESCUENTO_SEMANAL; // 10% descuento por renta semanal
        }
        return total;
    }

    @Override
    protected void validarAtributosEspecificos() {
        setNumPuertas(numPuertas);
    }

    public int getNumPuertas() {
        return numPuertas;
    }

    public void setNumPuertas(int numPuertas) {
        if (numPuertas < PUERTAS_MINIMAS || numPuertas > PUERTAS_MAXIMAS) {
            throw new IllegalArgumentException("Un automóvil debe tener entre 2 y 5 puertas.");
        }
        this.numPuertas = numPuertas;
    }

    public boolean isTieneAireAcondicionado() {
        return tieneAireAcondicionado;
    }

    public void setTieneAireAcondicionado(boolean tieneAireAcondicionado) {
        this.tieneAireAcondicionado = tieneAireAcondicionado;
    }
}
