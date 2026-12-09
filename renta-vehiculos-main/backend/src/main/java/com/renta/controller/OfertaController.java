package com.renta.controller;

import com.renta.interfaces.IRepositorio;
import com.renta.model.Oferta;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

/**
 * Controlador REST del catálogo de ofertas y cupones de descuento ({@code /api/ofertas}).
 */
@RestController
@RequestMapping("/api/ofertas")
@CrossOrigin(origins = "*")
public class OfertaController {

    private final IRepositorio<Oferta> repoOfertas;

    public OfertaController(IRepositorio<Oferta> repoOfertas) {
        this.repoOfertas = repoOfertas;
    }

    @GetMapping
    public List<Oferta> catalogoOfertas() {
        return repoOfertas.obtenerTodos();
    }

    @PostMapping
    public ResponseEntity<Oferta> altaOferta(@RequestBody Oferta promocion) {
        return ResponseEntity.status(HttpStatus.CREATED).body(repoOfertas.crear(promocion));
    }

    @PutMapping("/{id}")
    public ResponseEntity<Object> modificarOferta(@PathVariable int id, @RequestBody Oferta promocion) {
        if (!repoOfertas.actualizar(id, promocion)) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND).body(Map.of("error", "Oferta no encontrada."));
        }
        promocion.setId(id);
        return ResponseEntity.ok(promocion);
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Object> quitarOferta(@PathVariable int id) {
        if (!repoOfertas.eliminar(id)) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND).body(Map.of("error", "Oferta no encontrada."));
        }
        return ResponseEntity.ok(Map.of("mensaje", "Oferta eliminada."));
    }
}
