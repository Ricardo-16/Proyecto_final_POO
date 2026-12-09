package com.renta.controller;

import com.renta.model.Renta;
import com.renta.repository.RentaRepository;
import com.renta.service.RentaService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

/**
 * Controlador REST para simulación financiera, contratación de rentas, historial y reporte de daños ({@code /api/rentas}).
 */
@RestController
@RequestMapping("/api/rentas")
@CrossOrigin(origins = "*")
public class RentaController {

    /** Datos de entrada para contratar una nueva renta. */
    public record SolicitudRentaDto(
            int usuarioId,
            int vehiculoId,
            int dias,
            String ofertaCodigo,
            String modalidadPago,
            Integer plazosMeses
    ) {}

    /** Datos de entrada para reportar daños y sancionar al cliente responsable. */
    public record ReporteDanoDto(
            String descripcion,
            String severidad,
            Double montoMulta,
            boolean enTaller
    ) {}

    private final RentaRepository repoRentas;
    private final RentaService servicioRenta;

    public RentaController(RentaRepository repoRentas, RentaService servicioRenta) {
        this.repoRentas = repoRentas;
        this.servicioRenta = servicioRenta;
    }

    @GetMapping
    public List<Renta> historial(@RequestParam(required = false) Integer usuarioId) {
        return usuarioId != null
                ? repoRentas.obtenerPorUsuario(usuarioId)
                : repoRentas.obtenerTodos();
    }

    @GetMapping("/simular")
    public Map<String, Object> simularPlan(
            @RequestParam int vehiculoId,
            @RequestParam int dias,
            @RequestParam(required = false) String ofertaCodigo,
            @RequestParam(defaultValue = "CONTADO") String modalidadPago,
            @RequestParam(required = false) Integer plazosMeses) {
        return servicioRenta.simularRenta(vehiculoId, dias, ofertaCodigo, modalidadPago, plazosMeses);
    }

    @PostMapping
    public ResponseEntity<Renta> contratarRenta(@RequestBody SolicitudRentaDto dto) {
        Renta creada = servicioRenta.crearRenta(
                dto.usuarioId(),
                dto.vehiculoId(),
                dto.dias(),
                dto.ofertaCodigo(),
                dto.modalidadPago(),
                dto.plazosMeses()
        );
        return ResponseEntity.status(HttpStatus.CREATED).body(creada);
    }

    @PostMapping("/{id}/reportar-danos")
    public Renta registrarDano(@PathVariable int id, @RequestBody ReporteDanoDto dto) {
        return servicioRenta.reportarDanos(
                id,
                dto.descripcion(),
                dto.severidad(),
                dto.montoMulta(),
                dto.enTaller()
        );
    }
}
