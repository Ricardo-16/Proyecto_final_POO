package com.renta.model;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

/**
 * Pruebas unitarias del dominio: sobreescritura, sobrecarga y encapsulamiento.
 */
class VehiculoTest {

    private static final double DELTA = 0.001;

    private Automovil auto(boolean conAire) {
        return new Automovil(1, "Nissan", "Versa", 2022, 500.0, true, 4, conAire);
    }

    private Motocicleta moto(int cc, boolean casco) {
        return new Motocicleta(2, "Italika", "FT150", 2023, 300.0, true, cc, casco);
    }

    // ---------- Camino feliz (sobreescritura polimórfica) ----------

    @Test
    void automovilConAireCobraCargoPorDia() {
        // Arrange
        Vehiculo v = auto(true);
        // Act
        double costo = v.calcularCostoRenta(3);
        // Assert: 500*3 + 150*3
        assertEquals(1950.0, costo, DELTA);
    }

    @Test
    void motocicletaAltaCilindradaConCascoAplicaSeguroYTarifaFija() {
        Vehiculo v = moto(600, true);
        double costo = v.calcularCostoRenta(2);
        // 300*2*1.15 + 80
        assertEquals(770.0, costo, DELTA);
    }

    @Test
    void motocicletaBajaCilindradaSinCascoCobraTarifaBase() {
        assertEquals(600.0, moto(250, false).calcularCostoRenta(2), DELTA);
    }

    // ---------- Casos borde ----------

    @Test
    void automovilRentaSemanalExactaAplicaDiezPorCiento() {
        // Límite: 7 días -> (3500 + 1050) * 0.90
        assertEquals(4095.0, auto(true).calcularCostoRenta(7), DELTA);
        // 6 días sin descuento semanal
        assertEquals(3000.0, auto(false).calcularCostoRenta(6), DELTA);
    }

    @Test
    void sobrecargaConDescuentoEnLimites() {
        Vehiculo v = auto(true);
        assertEquals(1950.0, v.calcularCostoRenta(3, 0.0), DELTA);
        assertEquals(975.0, v.calcularCostoRenta(3, 50.0), DELTA);
        assertEquals(1755.0, v.calcularCostoRenta(3, 10.0), DELTA);
    }

    @Test
    void motocicletaEnLimiteDeQuinientosCcPagaSeguro() {
        assertEquals(690.0, moto(500, false).calcularCostoRenta(2), DELTA);
    }

    // ---------- Fallos controlados ----------

    @Test
    void diasCeroONegativosLanzanExcepcion() {
        assertThrows(IllegalArgumentException.class, () -> auto(false).calcularCostoRenta(0));
        assertThrows(IllegalArgumentException.class, () -> moto(150, false).calcularCostoRenta(-1));
    }

    @Test
    void descuentoFueraDeRangoLanzaExcepcion() {
        Vehiculo v = auto(false);
        assertThrows(IllegalArgumentException.class, () -> v.calcularCostoRenta(3, 60.0));
        assertThrows(IllegalArgumentException.class, () -> v.calcularCostoRenta(3, -5.0));
    }

    @Test
    void settersRechazanValoresInvalidos() {
        Automovil a = new Automovil();
        assertThrows(IllegalArgumentException.class, () -> a.setMarca("   "));
        assertThrows(IllegalArgumentException.class, () -> a.setModelo(null));
        assertThrows(IllegalArgumentException.class, () -> a.setAnio(1979));
        assertThrows(IllegalArgumentException.class, () -> a.setTarifaDiaria(0));
        assertThrows(IllegalArgumentException.class, () -> a.setNumPuertas(6));
        assertThrows(IllegalArgumentException.class, () -> new Motocicleta().setCilindrada(49));
    }

    @Test
    void validarDetectaObjetoIncompletoCreadoConConstructorVacio() {
        Automovil incompleto = new Automovil();
        assertThrows(IllegalArgumentException.class, incompleto::validar);

        Motocicleta sinCilindrada = new Motocicleta();
        sinCilindrada.setMarca("Honda");
        sinCilindrada.setModelo("CBR");
        sinCilindrada.setAnio(2020);
        sinCilindrada.setTarifaDiaria(400);
        assertThrows(IllegalArgumentException.class, sinCilindrada::validar);

        assertDoesNotThrow(() -> auto(true).validar());
    }
}
