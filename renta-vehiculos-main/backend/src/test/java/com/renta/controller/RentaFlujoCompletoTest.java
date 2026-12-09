package com.renta.controller;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import java.nio.file.Path;

import static org.hamcrest.Matchers.greaterThanOrEqualTo;
import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Pruebas integrales de usuarios, ofertas, crédito, avance de días y reporte de daños/sanciones.
 */
@SpringBootTest
@AutoConfigureMockMvc
class RentaFlujoCompletoTest {

    @TempDir
    static Path tempDir;

    @DynamicPropertySource
    static void dbProps(DynamicPropertyRegistry registry) {
        registry.add("renta.db.url", () -> "jdbc:sqlite:" + tempDir.resolve("rentas_test.db"));
    }

    @Autowired
    private MockMvc mvc;

    @Autowired
    private ObjectMapper mapper;

    private int postJsonObtenerId(String ruta, String json) throws Exception {
        MvcResult r = mvc.perform(post(ruta).contentType(MediaType.APPLICATION_JSON).content(json))
                .andExpect(status().isCreated())
                .andReturn();
        JsonNode nodo = mapper.readTree(r.getResponse().getContentAsString());
        return nodo.get("id").asInt();
    }

    @Test
    void ofertasSemillaInicialesExisten() throws Exception {
        mvc.perform(get("/api/ofertas"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(greaterThanOrEqualTo(2))));
    }

    @Test
    void cicloRentaContadoAvanceDiasYLiberacionAutomatica() throws Exception {
        int idAuto = postJsonObtenerId("/api/vehiculos", """
                {"tipo":"AUTOMOVIL","marca":"Mazda","modelo":"3","anio":2024,
                 "tarifaDiaria":500,"disponible":true,"numPuertas":4,"tieneAireAcondicionado":false}
                """);
        int idUsuario = postJsonObtenerId("/api/usuarios", """
                {"nombre":"Ana Lopez","correo":"ana@test.com","licencia":"LIC9001","saldoCredito":3000}
                """);

        // Renta de 3 días con cupón BIENVENIDO10 (10%): 500*3 = 1500 -> 1350
        int idRenta = postJsonObtenerId("/api/rentas", """
                {"usuarioId":%d,"vehiculoId":%d,"dias":3,"ofertaCodigo":"BIENVENIDO10","modalidadPago":"CONTADO"}
                """.formatted(idUsuario, idAuto));

        // Vehículo pasa a no disponible
        mvc.perform(get("/api/vehiculos/" + idAuto))
                .andExpect(jsonPath("$.disponible").value(false));

        // No permite volver a rentar el mismo vehículo mientras está ocupado
        mvc.perform(post("/api/rentas").contentType(MediaType.APPLICATION_JSON).content("""
                {"usuarioId":%d,"vehiculoId":%d,"dias":1,"modalidadPago":"CONTADO"}
                """.formatted(idUsuario, idAuto)))
                .andExpect(status().isBadRequest());

        // Avanzar 2 días: aún faltaría 1 día -> sigue ACTIVA y no disponible
        mvc.perform(post("/api/simulacion/avanzar").param("dias", "2"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.rentasFinalizadas").value(0));

        mvc.perform(get("/api/vehiculos/" + idAuto))
                .andExpect(jsonPath("$.disponible").value(false));

        // Avanzar 1 día más: llega a diaFin -> FINALIZADA y vehículo disponible otra vez
        mvc.perform(post("/api/simulacion/avanzar").param("dias", "1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.rentasFinalizadas").value(1));

        mvc.perform(get("/api/vehiculos/" + idAuto))
                .andExpect(jsonPath("$.disponible").value(true));

        mvc.perform(get("/api/rentas").param("usuarioId", String.valueOf(idUsuario)))
                .andExpect(jsonPath("$[0].id").value(idRenta))
                .andExpect(jsonPath("$[0].estado").value("FINALIZADA"));
    }

    @Test
    void creditoAPlazosReporteDanoEnTallerYSancionUsuario() throws Exception {
        int idMoto = postJsonObtenerId("/api/vehiculos", """
                {"tipo":"MOTOCICLETA","marca":"Suzuki","modelo":"GSX","anio":2023,
                 "tarifaDiaria":400,"disponible":true,"cilindrada":650,"incluyeCasco":true}
                """);
        int idUsuario = postJsonObtenerId("/api/usuarios", """
                {"nombre":"Carlos Ruiz","correo":"carlos@test.com","licencia":"MOTO77",
                 "saldoCredito":1000,"limiteCredito":10000}
                """);

        // Renta a CREDITO 6 meses (interés 10% anual -> 5% semestral)
        int idRenta = postJsonObtenerId("/api/rentas", """
                {"usuarioId":%d,"vehiculoId":%d,"dias":2,"modalidadPago":"CREDITO","plazosMeses":6}
                """.formatted(idUsuario, idMoto));

        // Reportar daño MODERADO dejando en taller (enTaller = true -> disponible = false, danado = true)
        mvc.perform(post("/api/rentas/" + idRenta + "/reportar-danos")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"descripcion":"Raspón en carenado derecho","severidad":"MODERADO","enTaller":true}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.estado").value("CON_DANOS"))
                .andExpect(jsonPath("$.montoSancion").value(2500.0));

        mvc.perform(get("/api/vehiculos/" + idMoto))
                .andExpect(jsonPath("$.danado").value(true))
                .andExpect(jsonPath("$.disponible").value(false));

        // Reparar vehículo manualmente -> danado = false y disponible = true
        mvc.perform(patch("/api/vehiculos/" + idMoto + "/reparar"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.danado").value(false))
                .andExpect(jsonPath("$.disponible").value(true));

        // Usuario sancionado no puede volver a rentar
        mvc.perform(post("/api/rentas").contentType(MediaType.APPLICATION_JSON).content("""
                {"usuarioId":%d,"vehiculoId":%d,"dias":1,"modalidadPago":"CREDITO","plazosMeses":3}
                """.formatted(idUsuario, idMoto)))
                .andExpect(status().isBadRequest());

        // Saldo insuficiente (1000 < 2500) al intentar pagar sanción -> 400
        mvc.perform(post("/api/usuarios/" + idUsuario + "/pagar-sancion"))
                .andExpect(status().isBadRequest());

        // Recargar 2000 y pagar sanción -> queda rehabilitado
        mvc.perform(post("/api/usuarios/" + idUsuario + "/recargar")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"monto\":2000}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.saldoCredito").value(3000.0));

        mvc.perform(post("/api/usuarios/" + idUsuario + "/pagar-sancion"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.sancionado").value(false))
                .andExpect(jsonPath("$.multaPendiente").value(0.0))
                .andExpect(jsonPath("$.saldoCredito").value(500.0));
    }

    @Test
    void danoConVehiculoDisponibleMantieneAvisoDeDano() throws Exception {
        int idAuto = postJsonObtenerId("/api/vehiculos", """
                {"tipo":"AUTOMOVIL","marca":"Kia","modelo":"Rio","anio":2022,
                 "tarifaDiaria":450,"disponible":true,"numPuertas":4,"tieneAireAcondicionado":true}
                """);
        int idUsuario = postJsonObtenerId("/api/usuarios", """
                {"nombre":"Luis Vega","correo":"luis@test.com","licencia":"KIA123","saldoCredito":5000}
                """);
        int idRenta = postJsonObtenerId("/api/rentas", """
                {"usuarioId":%d,"vehiculoId":%d,"dias":1,"modalidadPago":"CONTADO"}
                """.formatted(idUsuario, idAuto));

        // enTaller = false -> vehículo queda disponible pero marcado como dañado con nota visible
        mvc.perform(post("/api/rentas/" + idRenta + "/reportar-danos")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"descripcion":"Rayón leve en defensa","severidad":"LEVE","enTaller":false}
                                """))
                .andExpect(status().isOk());

        mvc.perform(get("/api/vehiculos/" + idAuto))
                .andExpect(jsonPath("$.disponible").value(true))
                .andExpect(jsonPath("$.danado").value(true))
                .andExpect(jsonPath("$.notasDano").value("Rayón leve en defensa"));
    }
}
