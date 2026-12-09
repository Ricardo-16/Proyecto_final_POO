package com.renta.controller;

import com.renta.interfaces.IRepositorio;
import com.renta.model.Vehiculo;
import com.renta.repository.VehiculoRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.CrossOrigin;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * Controlador REST del catálogo de vehículos ({@code /api/vehiculos}).
 * <p>
 * Recibe e inyecta la abstracción {@link IRepositorio} y expone el cotizador que demuestra
 * tanto la sobreescritura polimórfica como la sobrecarga con descuento de {@link Vehiculo}.
 * </p>
 */
@RestController
@RequestMapping("/api/vehiculos")
@CrossOrigin(origins = "*")
public class VehiculoController {

    private static final Logger LOG = LoggerFactory.getLogger(VehiculoController.class);
    private static final String CLAVE_ERROR = "error";
    private static final double FACTOR_REDONDEO = 100.0;

    private final IRepositorio<Vehiculo> repositorio;

    public VehiculoController(IRepositorio<Vehiculo> repositorio) {
        this.repositorio = repositorio;
    }

    @GetMapping
    public ResponseEntity<List<Vehiculo>> listar() {
        return ResponseEntity.ok(repositorio.obtenerTodos());
    }

    /** Lista solo los vehículos disponibles (filtrado con ciclo for). */
    @GetMapping("/disponibles")
    public ResponseEntity<List<Vehiculo>> listarDisponibles() {
        List<Vehiculo> todos = repositorio.obtenerTodos();
        List<Vehiculo> disponibles = new ArrayList<>();
        for (Vehiculo v : todos) {
            if (v.isDisponible()) {
                disponibles.add(v);
            }
        }
        return ResponseEntity.ok(disponibles);
    }

    @GetMapping("/{id}")
    public ResponseEntity<Object> obtenerPorId(@PathVariable int id) {
        Vehiculo v = repositorio.obtenerPorId(id);
        if (v == null) {
            return error(HttpStatus.NOT_FOUND, "Vehículo no encontrado con ID: " + id);
        }
        return ResponseEntity.ok(v);
    }

    @PostMapping
    public ResponseEntity<Object> crear(@RequestBody Vehiculo vehiculo) {
        try {
            Vehiculo creado = repositorio.crear(vehiculo);
            return ResponseEntity.status(HttpStatus.CREATED).body(creado);
        } catch (IllegalArgumentException e) {
            return error(HttpStatus.BAD_REQUEST, e.getMessage());
        } catch (Exception e) {
            LOG.error("Error interno al crear vehículo", e);
            return error(HttpStatus.INTERNAL_SERVER_ERROR, "Error interno al crear vehículo.");
        }
    }

    @PutMapping("/{id}")
    public ResponseEntity<Object> actualizar(@PathVariable int id, @RequestBody Vehiculo vehiculo) {
        try {
            if (!repositorio.actualizar(id, vehiculo)) {
                return error(HttpStatus.NOT_FOUND, "Vehículo no encontrado para actualizar.");
            }
            vehiculo.setId(id);
            return ResponseEntity.ok(vehiculo);
        } catch (IllegalArgumentException e) {
            return error(HttpStatus.BAD_REQUEST, e.getMessage());
        } catch (Exception e) {
            LOG.error("Error interno al actualizar vehículo {}", id, e);
            return error(HttpStatus.INTERNAL_SERVER_ERROR, "Error interno al actualizar vehículo.");
        }
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Object> eliminar(@PathVariable int id) {
        try {
            if (!repositorio.eliminar(id)) {
                return error(HttpStatus.NOT_FOUND, "Vehículo no encontrado para eliminar.");
            }
            return ResponseEntity.ok(Map.of("mensaje", "Vehículo eliminado correctamente."));
        } catch (IllegalArgumentException e) {
            return error(HttpStatus.BAD_REQUEST, e.getMessage());
        }
    }

    /** Marca un vehículo dañado / en taller como reparado y disponible nuevamente. */
    @PatchMapping("/{id}/reparar")
    public ResponseEntity<Object> reparar(@PathVariable int id) {
        Vehiculo v = repositorio.obtenerPorId(id);
        if (v == null) {
            return error(HttpStatus.NOT_FOUND, "Vehículo no encontrado.");
        }
        if (repositorio instanceof VehiculoRepository repoConcreto) {
            repoConcreto.actualizarEstadoDano(id, false, null, true);
        }
        return ResponseEntity.ok(repositorio.obtenerPorId(id));
    }

    /** Cotizador: demuestra sobreescritura (por subclase) y sobrecarga (con/sin descuento). */
    @GetMapping("/{id}/cotizar")
    public ResponseEntity<Object> cotizar(
            @PathVariable int id,
            @RequestParam int dias,
            @RequestParam(required = false) Double descuento) {
        try {
            Vehiculo v = repositorio.obtenerPorId(id);
            if (v == null) {
                return error(HttpStatus.NOT_FOUND, "Vehículo no encontrado.");
            }
            double total = (descuento != null)
                    ? v.calcularCostoRenta(dias, descuento)
                    : v.calcularCostoRenta(dias);

            return ResponseEntity.ok(Map.of(
                    "vehiculoId", id,
                    "dias", dias,
                    "descuentoAplicado", descuento != null ? descuento : 0.0,
                    "costoTotal", Math.round(total * FACTOR_REDONDEO) / FACTOR_REDONDEO
            ));
        } catch (IllegalArgumentException e) {
            return error(HttpStatus.BAD_REQUEST, e.getMessage());
        }
    }

    private static ResponseEntity<Object> error(HttpStatus status, String mensaje) {
        return ResponseEntity.status(status).body(Map.of(CLAVE_ERROR, mensaje));
    }
}
