package com.renta.model;

import com.fasterxml.jackson.annotation.JsonSubTypes;
import com.fasterxml.jackson.annotation.JsonTypeInfo;

/**
 * Entidad base abstracta para cualquier unidad de la flota.
 * <p>
 * <b>Pilares POO aplicados:</b>
 * </p>
 * <ul>
 *   <li><b>Abstracción:</b> define la estructura común y el contrato {@link #calcularCostoRenta(int)} sin permitir instancias directas.</li>
 *   <li><b>Encapsulamiento:</b> atributos {@code private}, tres constructores sobrecargados y setters con validación de invariantes.</li>
 *   <li><b>Polimorfismo:</b> combina polimorfismo dinámico (método abstracto sobreescrito en subclases) y estático (sobrecarga con descuento).</li>
 * </ul>
 *
 * @see Automovil
 * @see Motocicleta
 */
@JsonTypeInfo(
        use = JsonTypeInfo.Id.NAME,
        include = JsonTypeInfo.As.PROPERTY,
        property = "tipo"
)
@JsonSubTypes({
        @JsonSubTypes.Type(value = Automovil.class, name = Automovil.TIPO),
        @JsonSubTypes.Type(value = Motocicleta.class, name = Motocicleta.TIPO)
})
public abstract class Vehiculo {

    public static final int ANIO_MINIMO = 1980;
    public static final int ANIO_MAXIMO = 2027;
    public static final double DESCUENTO_MINIMO = 0.0;
    public static final double DESCUENTO_MAXIMO = 50.0;
    private static final double CIEN_POR_CIENTO = 100.0;

    private int id;
    private String marca;
    private String modelo;
    private int anio;
    private double tarifaDiaria;
    private boolean disponible;
    private boolean danado;
    private String notasDano;

    // ---------- Constructores sobrecargados (Polimorfismo estático) ----------

    /** Constructor sin argumentos requerido por Jackson; marca la unidad como disponible por defecto. */
    protected Vehiculo() {
        this.disponible = true;
    }

    /**
     * Inicializa los atributos comunes validando su estado mediante setters.
     *
     * @param marca        fabricante del vehículo (no vacío)
     * @param modelo       nombre del modelo (no vacío)
     * @param anio         año modelo entre {@value #ANIO_MINIMO} y {@value #ANIO_MAXIMO}
     * @param tarifaDiaria costo base por día mayor a 0
     * @param disponible   {@code true} si puede rentarse inmediatamente
     * @throws IllegalArgumentException si algún parámetro incumple las reglas de dominio
     */
    protected Vehiculo(String marca, String modelo, int anio, double tarifaDiaria, boolean disponible) {
        setMarca(marca);
        setModelo(modelo);
        setAnio(anio);
        setTarifaDiaria(tarifaDiaria);
        this.disponible = disponible;
    }

    /**
     * Inicializa un vehículo ya persistido con su identificador de base de datos.
     *
     * @param id           identificador primario
     * @param marca        fabricante del vehículo
     * @param modelo       nombre del modelo
     * @param anio         año modelo
     * @param tarifaDiaria costo base por día
     * @param disponible   estado de disponibilidad
     */
    protected Vehiculo(int id, String marca, String modelo, int anio, double tarifaDiaria, boolean disponible) {
        this(marca, modelo, anio, tarifaDiaria, disponible);
        this.id = id;
    }

    // ---------- Polimorfismo ----------

    /**
     * Calcula el costo total de renta según las reglas propias de cada tipo de vehículo
     * (<b>Polimorfismo dinámico por sobreescritura</b>).
     *
     * @param dias cantidad de días a rentar (mayor a 0)
     * @return monto total calculado antes de cupones promocionales
     * @throws IllegalArgumentException si {@code dias <= 0}
     */
    public abstract double calcularCostoRenta(int dias);

    /**
     * Calcula el costo de renta aplicando un porcentaje de descuento sobre la tarifa polimórfica
     * (<b>Polimorfismo estático por sobrecarga de métodos</b>).
     *
     * @param dias                cantidad de días a rentar (mayor a 0)
     * @param porcentajeDescuento descuento entre {@value #DESCUENTO_MINIMO}% y {@value #DESCUENTO_MAXIMO}%
     * @return monto final con descuento aplicado
     * @throws IllegalArgumentException si los días o el porcentaje están fuera de rango
     */
    public double calcularCostoRenta(int dias, double porcentajeDescuento) {
        if (porcentajeDescuento < DESCUENTO_MINIMO || porcentajeDescuento > DESCUENTO_MAXIMO) {
            throw new IllegalArgumentException("El descuento debe estar entre 0% y 50%.");
        }
        double costoBase = calcularCostoRenta(dias);
        return costoBase - (costoBase * (porcentajeDescuento / CIEN_POR_CIENTO));
    }

    /**
     * Verifica la integridad completa del objeto antes de guardarlo en SQLite (patrón <i>Template Method</i>).
     *
     * @throws IllegalArgumentException si algún atributo común o específico es inválido
     */
    public final void validar() {
        setMarca(marca);
        setModelo(modelo);
        setAnio(anio);
        setTarifaDiaria(tarifaDiaria);
        validarAtributosEspecificos();
    }

    /** Gancho abstracto para que cada subclase valide sus propios atributos encapsulados. */
    protected abstract void validarAtributosEspecificos();

    // ---------- Getters y Setters con validaciones (Encapsulamiento) ----------

    public int getId() {
        return id;
    }

    public void setId(int id) {
        this.id = id;
    }

    public String getMarca() {
        return marca;
    }

    public void setMarca(String marca) {
        if (marca == null || marca.trim().isEmpty()) {
            throw new IllegalArgumentException("La marca no puede estar vacía.");
        }
        this.marca = marca.trim();
    }

    public String getModelo() {
        return modelo;
    }

    public void setModelo(String modelo) {
        if (modelo == null || modelo.trim().isEmpty()) {
            throw new IllegalArgumentException("El modelo no puede estar vacío.");
        }
        this.modelo = modelo.trim();
    }

    public int getAnio() {
        return anio;
    }

    public void setAnio(int anio) {
        if (anio < ANIO_MINIMO || anio > ANIO_MAXIMO) {
            throw new IllegalArgumentException("El año debe estar entre 1980 y 2027.");
        }
        this.anio = anio;
    }

    public double getTarifaDiaria() {
        return tarifaDiaria;
    }

    public void setTarifaDiaria(double tarifaDiaria) {
        if (tarifaDiaria <= 0) {
            throw new IllegalArgumentException("La tarifa diaria debe ser mayor a 0.");
        }
        this.tarifaDiaria = tarifaDiaria;
    }

    public boolean isDisponible() {
        return disponible;
    }

    public void setDisponible(boolean disponible) {
        this.disponible = disponible;
    }

    public boolean isDanado() {
        return danado;
    }

    public void setDanado(boolean danado) {
        this.danado = danado;
    }

    public String getNotasDano() {
        return notasDano;
    }

    public void setNotasDano(String notasDano) {
        this.notasDano = (notasDano == null || notasDano.trim().isEmpty()) ? null : notasDano.trim();
    }
}
