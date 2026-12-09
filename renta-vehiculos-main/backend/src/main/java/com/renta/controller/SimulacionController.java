package com.renta.controller;

import com.renta.repository.SimulacionRepository;
import com.renta.service.RentaService;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

/**
 * Controlador REST del reloj simulado del sistema ({@code /api/simulacion}).
 */
@RestController
@RequestMapping("/api/simulacion")
@CrossOrigin(origins = "*")
public class SimulacionController {

    private final SimulacionRepository repoSimulacion;
    private final RentaService servicioRenta;

    public SimulacionController(SimulacionRepository repoSimulacion, RentaService servicioRenta) {
        this.repoSimulacion = repoSimulacion;
        this.servicioRenta = servicioRenta;
    }

    @GetMapping
    public Map<String, Object> consultarReloj() {
        return Map.of("diaActual", repoSimulacion.obtenerDiaActual());
    }

    @PostMapping("/avanzar")
    public Map<String, Object> avanzarReloj(@RequestParam(defaultValue = "1") int dias) {
        return servicioRenta.avanzarDias(dias);
    }
}
