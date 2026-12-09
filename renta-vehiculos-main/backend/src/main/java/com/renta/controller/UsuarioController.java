package com.renta.controller;

import com.renta.interfaces.IRepositorio;
import com.renta.model.Usuario;
import com.renta.service.RentaService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

/**
 * Controlador REST para administración de clientes, recargas de saldo y pago de sanciones ({@code /api/usuarios}).
 */
@RestController
@RequestMapping("/api/usuarios")
@CrossOrigin(origins = "*")
public class UsuarioController {

    /** DTO inmutable para abonos de saldo. */
    public record RecargaDto(double monto) {}

    private final IRepositorio<Usuario> repoUsuarios;
    private final RentaService servicioRenta;

    public UsuarioController(IRepositorio<Usuario> repoUsuarios, RentaService servicioRenta) {
        this.repoUsuarios = repoUsuarios;
        this.servicioRenta = servicioRenta;
    }

    @GetMapping
    public List<Usuario> listarUsuarios() {
        return repoUsuarios.obtenerTodos();
    }

    @GetMapping("/{id}")
    public ResponseEntity<Object> buscarUsuario(@PathVariable int id) {
        Usuario encontrado = repoUsuarios.obtenerPorId(id);
        return encontrado != null
                ? ResponseEntity.ok(encontrado)
                : ResponseEntity.status(HttpStatus.NOT_FOUND).body(Map.of("error", "Usuario no encontrado."));
    }

    @PostMapping
    public ResponseEntity<Usuario> registrarUsuario(@RequestBody Usuario nuevo) {
        return ResponseEntity.status(HttpStatus.CREATED).body(repoUsuarios.crear(nuevo));
    }

    @PutMapping("/{id}")
    public ResponseEntity<Object> editarUsuario(@PathVariable int id, @RequestBody Usuario datos) {
        if (!repoUsuarios.actualizar(id, datos)) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND).body(Map.of("error", "Usuario no encontrado."));
        }
        datos.setId(id);
        return ResponseEntity.ok(datos);
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Object> borrarUsuario(@PathVariable int id) {
        if (!repoUsuarios.eliminar(id)) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND).body(Map.of("error", "Usuario no encontrado."));
        }
        return ResponseEntity.ok(Map.of("mensaje", "Usuario eliminado."));
    }

    @PostMapping("/{id}/recargar")
    public Usuario abonarSaldo(@PathVariable int id, @RequestBody RecargaDto dto) {
        return servicioRenta.recargarSaldo(id, dto.monto());
    }

    @PostMapping("/{id}/pagar-sancion")
    public Usuario liquidarSancion(@PathVariable int id) {
        return servicioRenta.pagarSancion(id);
    }
}
