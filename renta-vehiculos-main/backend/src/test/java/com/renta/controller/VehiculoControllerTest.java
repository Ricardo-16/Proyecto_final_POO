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

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.everyItem;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.options;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Pruebas de integración de la API contra una BD SQLite temporal (no toca renta_vehiculos.db).
 */
@SpringBootTest
@AutoConfigureMockMvc
class VehiculoControllerTest {

    private static final String BASE = "/api/vehiculos";

    @TempDir
    static Path carpetaTemporal;

    @DynamicPropertySource
    static void configurarBd(DynamicPropertyRegistry registry) {
        registry.add("renta.db.url", () -> "jdbc:sqlite:" + carpetaTemporal.resolve("test.db"));
    }

    @Autowired
    private MockMvc mvc;

    @Autowired
    private ObjectMapper mapper;

    private static final String AUTO_JSON = """
            {"tipo":"AUTOMOVIL","marca":"Nissan","modelo":"Versa","anio":2022,
             "tarifaDiaria":500,"disponible":true,"numPuertas":4,"tieneAireAcondicionado":true}
            """;
    private static final String MOTO_JSON = """
            {"tipo":"MOTOCICLETA","marca":"Honda","modelo":"CBR","anio":2021,
             "tarifaDiaria":300,"disponible":false,"cilindrada":600,"incluyeCasco":true}
            """;

    private int crear(String json) throws Exception {
        MvcResult r = mvc.perform(post(BASE).contentType(MediaType.APPLICATION_JSON).content(json))
                .andExpect(status().isCreated())
                .andReturn();
        JsonNode nodo = mapper.readTree(r.getResponse().getContentAsString());
        return nodo.get("id").asInt();
    }

    // ---------- Camino feliz: CRUD completo + cotizar ----------

    @Test
    void flujoCrudCompletoConPolimorfismo() throws Exception {
        int idAuto = crear(AUTO_JSON);
        int idMoto = crear(MOTO_JSON);

        mvc.perform(get(BASE + "/" + idAuto))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.tipo").value("AUTOMOVIL"))
                .andExpect(jsonPath("$.numPuertas").value(4))
                .andExpect(jsonPath("$.tieneAireAcondicionado").value(true));

        mvc.perform(get(BASE + "/" + idMoto))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.tipo").value("MOTOCICLETA"))
                .andExpect(jsonPath("$.cilindrada").value(600));

        String autoEditado = AUTO_JSON.replace("\"Versa\"", "\"Sentra\"").replace("\"numPuertas\":4", "\"numPuertas\":2");
        mvc.perform(put(BASE + "/" + idAuto).contentType(MediaType.APPLICATION_JSON).content(autoEditado))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(idAuto))
                .andExpect(jsonPath("$.modelo").value("Sentra"));

        mvc.perform(get(BASE + "/" + idAuto))
                .andExpect(jsonPath("$.modelo").value("Sentra"))
                .andExpect(jsonPath("$.numPuertas").value(2));

        mvc.perform(get(BASE + "/" + idAuto + "/cotizar").param("dias", "3"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.costoTotal").value(1950.0));

        mvc.perform(get(BASE + "/" + idAuto + "/cotizar").param("dias", "3").param("descuento", "10"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.descuentoAplicado").value(10.0))
                .andExpect(jsonPath("$.costoTotal").value(1755.0));

        mvc.perform(get(BASE + "/disponibles"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[*].disponible", everyItem(org.hamcrest.Matchers.is(true))));

        mvc.perform(delete(BASE + "/" + idMoto))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.mensaje").exists());

        mvc.perform(get(BASE + "/" + idMoto))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.error").exists());
    }

    @Test
    void corsPermiteOrigenAngular() throws Exception {
        mvc.perform(options(BASE)
                        .header("Origin", "http://localhost:4200")
                        .header("Access-Control-Request-Method", "POST"))
                .andExpect(status().isOk())
                .andExpect(header().exists("Access-Control-Allow-Origin"));
    }

    // ---------- Casos borde ----------

    @Test
    void setterInvalidoEnJsonDevuelve400ConMensajeReal() throws Exception {
        String json = AUTO_JSON.replace("\"anio\":2022", "\"anio\":1900");
        mvc.perform(post(BASE).contentType(MediaType.APPLICATION_JSON).content(json))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").value("El año debe estar entre 1980 y 2027."));
    }

    @Test
    void campoOmitidoDevuelve400NoError500() throws Exception {
        String sinPuertas = """
                {"tipo":"AUTOMOVIL","marca":"VW","modelo":"Jetta","anio":2020,"tarifaDiaria":400}
                """;
        mvc.perform(post(BASE).contentType(MediaType.APPLICATION_JSON).content(sinPuertas))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").value(containsString("puertas")));
    }

    @Test
    void tipoFaltanteOInvalidoDevuelve400() throws Exception {
        mvc.perform(post(BASE).contentType(MediaType.APPLICATION_JSON).content("{\"marca\":\"X\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").value(containsString("tipo")));

        mvc.perform(post(BASE).contentType(MediaType.APPLICATION_JSON).content("{\"tipo\":\"AVION\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").value(containsString("tipo")));
    }

    @Test
    void cotizarConParametrosInvalidosDevuelve400() throws Exception {
        int id = crear(AUTO_JSON);
        mvc.perform(get(BASE + "/" + id + "/cotizar"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").value(containsString("dias")));
        mvc.perform(get(BASE + "/" + id + "/cotizar").param("dias", "abc"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").value(containsString("dias")));
        mvc.perform(get(BASE + "/" + id + "/cotizar").param("dias", "0"))
                .andExpect(status().isBadRequest());
        mvc.perform(get(BASE + "/" + id + "/cotizar").param("dias", "2").param("descuento", "-5"))
                .andExpect(status().isBadRequest());
    }

    // ---------- Fallo controlado: IDs inexistentes ----------

    @Test
    void idInexistenteDevuelve404EnTodosLosVerbos() throws Exception {
        mvc.perform(get(BASE + "/99999")).andExpect(status().isNotFound());
        mvc.perform(put(BASE + "/99999").contentType(MediaType.APPLICATION_JSON).content(AUTO_JSON))
                .andExpect(status().isNotFound());
        mvc.perform(delete(BASE + "/99999")).andExpect(status().isNotFound());
        mvc.perform(get(BASE + "/99999/cotizar").param("dias", "1")).andExpect(status().isNotFound());
    }
}
