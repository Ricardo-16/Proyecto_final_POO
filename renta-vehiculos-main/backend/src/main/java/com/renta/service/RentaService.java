package com.renta.service;

import com.renta.model.Oferta;
import com.renta.model.Renta;
import com.renta.model.Usuario;
import com.renta.model.Vehiculo;
import com.renta.repository.OfertaRepository;
import com.renta.repository.RentaRepository;
import com.renta.repository.SimulacionRepository;
import com.renta.repository.UsuarioRepository;
import com.renta.repository.VehiculoRepository;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * Servicio de dominio que concentra las reglas de negocio de rentas, crédito, reloj simulado y sanciones.
 * <p>
 * <b>Consumo de Polimorfismo:</b> invoca {@link Vehiculo#calcularCostoRenta(int)} y su sobrecarga
 * {@link Vehiculo#calcularCostoRenta(int, double)} sobre referencias de tipo {@link Vehiculo},
 * delegando en tiempo de ejecución la fórmula concreta de {@code Automovil} o {@code Motocicleta}.
 * </p>
 */
@Service
public class RentaService {

    public static final double TASA_INTERES_ANUAL = 0.10;
    public static final double MULTA_LEVE = 800.0;
    public static final double MULTA_MODERADO = 2500.0;
    public static final double MULTA_GRAVE = 6000.0;
    private static final double REDONDEO = 100.0;

    private final VehiculoRepository vehiculoRepo;
    private final UsuarioRepository usuarioRepo;
    private final OfertaRepository ofertaRepo;
    private final RentaRepository rentaRepo;
    private final SimulacionRepository simulacionRepo;

    public RentaService(VehiculoRepository vehiculoRepo,
                        UsuarioRepository usuarioRepo,
                        OfertaRepository ofertaRepo,
                        RentaRepository rentaRepo,
                        SimulacionRepository simulacionRepo) {
        this.vehiculoRepo = vehiculoRepo;
        this.usuarioRepo = usuarioRepo;
        this.ofertaRepo = ofertaRepo;
        this.rentaRepo = rentaRepo;
        this.simulacionRepo = simulacionRepo;
    }

    /**
     * Simula el costo de renta aplicando polimorfismo ({@link Vehiculo}), cupón y financiamiento opcional.
     *
     * @param vehiculoId    ID del vehículo a cotizar
     * @param dias          días de renta solicitados
     * @param ofertaCodigo  código promocional opcional
     * @param modalidadPago {@code CONTADO} o {@code CREDITO}
     * @param plazosMeses   mensualidades (3, 6 o 12) cuando es a crédito
     * @return mapa con subtotal, descuento, interés, total y mensualidad
     */
    public Map<String, Object> simularRenta(int vehiculoId, int dias, String ofertaCodigo,
                                            String modalidadPago, Integer plazosMeses) {
        Vehiculo vehiculo = exigirVehiculo(vehiculoId);
        double descuento = resolverDescuentoOferta(ofertaCodigo, dias);
        double costoBase = redondear(descuento > 0
                ? vehiculo.calcularCostoRenta(dias, descuento)
                : vehiculo.calcularCostoRenta(dias));

        String modalidad = normalizarModalidad(modalidadPago);
        int plazos = Renta.PAGO_CREDITO.equals(modalidad) ? validarPlazos(plazosMeses) : 1;
        double interes = Renta.PAGO_CREDITO.equals(modalidad)
                ? redondear(costoBase * TASA_INTERES_ANUAL * (plazos / 12.0))
                : 0.0;
        double totalConInteres = redondear(costoBase + interes);
        double cuotaMensual = redondear(totalConInteres / plazos);

        return Map.of(
                "vehiculoId", vehiculoId,
                "dias", dias,
                "ofertaCodigo", ofertaCodigo != null ? ofertaCodigo.trim().toUpperCase() : "",
                "descuentoAplicado", descuento,
                "costoBase", costoBase,
                "modalidadPago", modalidad,
                "plazosMeses", plazos,
                "interesAplicado", interes,
                "totalConInteres", totalConInteres,
                "cuotaMensual", cuotaMensual
        );
    }

    /**
     * Registra una nueva renta activa validando sanciones, disponibilidad y saldo/crédito del cliente.
     *
     * @param usuarioId     ID del cliente
     * @param vehiculoId    ID del vehículo disponible
     * @param dias          duración en días
     * @param ofertaCodigo  cupón promocional opcional
     * @param modalidadPago {@code CONTADO} o {@code CREDITO}
     * @param plazosMeses   plazo en meses si aplica crédito
     * @return entidad {@link Renta} persistida en estado {@code ACTIVA}
     */
    public Renta crearRenta(int usuarioId, int vehiculoId, int dias, String ofertaCodigo,
                            String modalidadPago, Integer plazosMeses) {
        Usuario usuario = exigirUsuario(usuarioId);
        if (usuario.isSancionado()) {
            throw new IllegalArgumentException(
                    "El usuario está sancionado (multa pendiente: $" + usuario.getMultaPendiente()
                            + "). Debe pagar su sanción antes de volver a rentar.");
        }
        Vehiculo vehiculo = exigirVehiculo(vehiculoId);
        if (!vehiculo.isDisponible()) {
            throw new IllegalArgumentException("El vehículo seleccionado no está disponible actualmente.");
        }

        Map<String, Object> sim = simularRenta(vehiculoId, dias, ofertaCodigo, modalidadPago, plazosMeses);
        String modalidad = (String) sim.get("modalidadPago");
        double costoBase = (double) sim.get("costoBase");
        double totalConInteres = (double) sim.get("totalConInteres");

        aplicarCobroAUsuario(usuario, modalidad, costoBase, totalConInteres);

        int diaActual = simulacionRepo.obtenerDiaActual();
        Renta nueva = new Renta();
        nueva.setUsuarioId(usuarioId);
        nueva.setVehiculoId(vehiculoId);
        nueva.setDiaInicio(diaActual);
        nueva.setDiasContratados(dias);
        nueva.setDiaFin(diaActual + dias);
        nueva.setOfertaCodigo(((String) sim.get("ofertaCodigo")).isEmpty() ? null : (String) sim.get("ofertaCodigo"));
        nueva.setDescuentoAplicado((double) sim.get("descuentoAplicado"));
        nueva.setCostoTotal(costoBase);
        nueva.setModalidadPago(modalidad);
        nueva.setPlazosMeses((int) sim.get("plazosMeses"));
        nueva.setInteresAplicado((double) sim.get("interesAplicado"));
        nueva.setTotalConInteres(totalConInteres);
        nueva.setCuotaMensual((double) sim.get("cuotaMensual"));
        nueva.setEstado(Renta.ESTADO_ACTIVA);

        vehiculoRepo.actualizarDisponibilidad(vehiculoId, false);
        return rentaRepo.crear(nueva);
    }

    /**
     * Avanza el reloj simulado {@code dias} unidades, recorre con un ciclo {@code for} las rentas
     * vencidas para finalizarlas y vuelve a marcar sus vehículos como disponibles.
     *
     * @param dias cantidad de días a avanzar (1 a 365)
     * @return resumen con el nuevo día actual y las rentas liberadas
     */
    public Map<String, Object> avanzarDias(int dias) {
        if (dias <= 0 || dias > 365) {
            throw new IllegalArgumentException("Los días a avanzar deben estar entre 1 y 365.");
        }
        int diaAnterior = simulacionRepo.obtenerDiaActual();
        int diaNuevo = simulacionRepo.establecerDiaActual(diaAnterior + dias);

        List<Renta> vencidas = rentaRepo.obtenerActivasVencidas(diaNuevo);
        List<Integer> rentasFinalizadas = new ArrayList<>();
        for (Renta renta : vencidas) {
            renta.setEstado(Renta.ESTADO_FINALIZADA);
            rentaRepo.actualizar(renta.getId(), renta);
            vehiculoRepo.actualizarDisponibilidad(renta.getVehiculoId(), true);
            rentasFinalizadas.add(renta.getId());
        }

        return Map.of(
                "diaAnterior", diaAnterior,
                "diaActual", diaNuevo,
                "rentasFinalizadas", rentasFinalizadas.size(),
                "idsFinalizadas", rentasFinalizadas
        );
    }

    /**
     * Registra daños sobre una renta, sanciona al cliente con multa y define si la unidad pasa a taller.
     *
     * @param rentaId            ID de la renta afectada
     * @param descripcion        detalle del daño sufrido
     * @param severidad          {@code LEVE}, {@code MODERADO} o {@code GRAVE}
     * @param montoMultaOpcional monto manual opcional (si es nulo usa tabulador por severidad)
     * @param dejarEnTaller      {@code true} para inhabilitar el vehículo; {@code false} para dejarlo disponible con aviso
     * @return renta actualizada en estado {@code CON_DANOS}
     */
    public Renta reportarDanos(int rentaId, String descripcion, String severidad,
                               Double montoMultaOpcional, boolean dejarEnTaller) {
        Renta renta = rentaRepo.obtenerPorId(rentaId);
        if (renta == null) {
            throw new IllegalArgumentException("Renta no encontrada con ID: " + rentaId);
        }
        if (Renta.ESTADO_CON_DANOS.equals(renta.getEstado())) {
            throw new IllegalArgumentException("Esta renta ya tiene un reporte de daños registrado.");
        }
        if (descripcion == null || descripcion.trim().isEmpty()) {
            throw new IllegalArgumentException("Debes describir el daño reportado.");
        }

        String sev = normalizarSeveridad(severidad);
        double multa = resolverMontoMulta(sev, montoMultaOpcional);

        renta.setEstado(Renta.ESTADO_CON_DANOS);
        renta.setReporteDanos(descripcion.trim());
        renta.setSeveridadDano(sev);
        renta.setMontoSancion(multa);
        rentaRepo.actualizar(renta.getId(), renta);

        // Disponibilidad del vehículo según decisión: taller (false) o disponible con aviso de daño (true)
        boolean disponible = !dejarEnTaller;
        vehiculoRepo.actualizarEstadoDano(renta.getVehiculoId(), true, descripcion.trim(), disponible);

        // Sancionar al usuario responsable
        Usuario usuario = exigirUsuario(renta.getUsuarioId());
        usuario.setSancionado(true);
        usuario.setMultaPendiente(redondear(usuario.getMultaPendiente() + multa));
        usuario.setMotivoSancion(sev + ": " + descripcion.trim());
        usuarioRepo.actualizar(usuario.getId(), usuario);

        return rentaRepo.obtenerPorId(rentaId);
    }

    /**
     * Recarga saldo simulado al usuario.
     */
    public Usuario recargarSaldo(int usuarioId, double monto) {
        if (monto <= 0) {
            throw new IllegalArgumentException("El monto a recargar debe ser mayor a 0.");
        }
        Usuario usuario = exigirUsuario(usuarioId);
        usuario.setSaldoCredito(redondear(usuario.getSaldoCredito() + monto));
        usuarioRepo.actualizar(usuarioId, usuario);
        return usuarioRepo.obtenerPorId(usuarioId);
    }

    /**
     * Paga la multa pendiente usando el saldo del usuario y levanta la sanción.
     */
    public Usuario pagarSancion(int usuarioId) {
        Usuario usuario = exigirUsuario(usuarioId);
        if (!usuario.isSancionado() && usuario.getMultaPendiente() <= 0) {
            throw new IllegalArgumentException("El usuario no tiene sanciones ni multas pendientes.");
        }
        if (usuario.getSaldoCredito() < usuario.getMultaPendiente()) {
            throw new IllegalArgumentException(
                    "Saldo insuficiente para pagar la multa ($" + usuario.getMultaPendiente()
                            + "). Recarga saldo primero.");
        }
        usuario.setSaldoCredito(redondear(usuario.getSaldoCredito() - usuario.getMultaPendiente()));
        usuario.setMultaPendiente(0.0);
        usuario.setSancionado(false);
        usuario.setMotivoSancion(null);
        usuarioRepo.actualizar(usuarioId, usuario);
        return usuarioRepo.obtenerPorId(usuarioId);
    }

    private void aplicarCobroAUsuario(Usuario usuario, String modalidad, double costoBase, double totalConInteres) {
        if (Renta.PAGO_CONTADO.equals(modalidad)) {
            if (usuario.getSaldoCredito() < costoBase) {
                throw new IllegalArgumentException(
                        "Saldo insuficiente ($" + usuario.getSaldoCredito()
                                + ") para cubrir $" + costoBase + ". Recarga saldo o usa financiamiento a crédito.");
            }
            usuario.setSaldoCredito(redondear(usuario.getSaldoCredito() - costoBase));
        } else {
            if (usuario.getCreditoDisponible() < totalConInteres) {
                throw new IllegalArgumentException(
                        "Crédito disponible insuficiente ($" + usuario.getCreditoDisponible()
                                + ") para financiar $" + totalConInteres + ".");
            }
            usuario.setCreditoUsado(redondear(usuario.getCreditoUsado() + totalConInteres));
        }
        usuarioRepo.actualizar(usuario.getId(), usuario);
    }

    private double resolverDescuentoOferta(String codigo, int dias) {
        if (codigo == null || codigo.trim().isEmpty()) {
            return 0.0;
        }
        Oferta oferta = ofertaRepo.obtenerPorCodigo(codigo);
        if (oferta == null) {
            throw new IllegalArgumentException("No existe la oferta con código: " + codigo.trim().toUpperCase());
        }
        if (!oferta.isActiva()) {
            throw new IllegalArgumentException("La oferta " + oferta.getCodigo() + " no está activa.");
        }
        if (dias < oferta.getDiasMinimos()) {
            throw new IllegalArgumentException(
                    "La oferta " + oferta.getCodigo() + " requiere al menos " + oferta.getDiasMinimos() + " días.");
        }
        return oferta.getPorcentajeDescuento();
    }

    private String normalizarModalidad(String modalidad) {
        if (modalidad == null || modalidad.trim().isEmpty()) {
            return Renta.PAGO_CONTADO;
        }
        String m = modalidad.trim().toUpperCase();
        if (!Renta.PAGO_CONTADO.equals(m) && !Renta.PAGO_CREDITO.equals(m)) {
            throw new IllegalArgumentException("La modalidad de pago debe ser CONTADO o CREDITO.");
        }
        return m;
    }

    private int validarPlazos(Integer plazos) {
        int p = plazos != null ? plazos : 3;
        if (p != 3 && p != 6 && p != 12) {
            throw new IllegalArgumentException("Los plazos de crédito permitidos son 3, 6 o 12 meses.");
        }
        return p;
    }

    private String normalizarSeveridad(String severidad) {
        String s = severidad == null ? "LEVE" : severidad.trim().toUpperCase();
        return switch (s) {
            case "LEVE", "MODERADO", "GRAVE" -> s;
            default -> throw new IllegalArgumentException("Severidad inválida. Usa LEVE, MODERADO o GRAVE.");
        };
    }

    private double resolverMontoMulta(String severidad, Double montoOpcional) {
        if (montoOpcional != null && montoOpcional > 0) {
            return redondear(montoOpcional);
        }
        return switch (severidad) {
            case "MODERADO" -> MULTA_MODERADO;
            case "GRAVE" -> MULTA_GRAVE;
            default -> MULTA_LEVE;
        };
    }

    private Usuario exigirUsuario(int id) {
        Usuario u = usuarioRepo.obtenerPorId(id);
        if (u == null) {
            throw new IllegalArgumentException("Usuario no encontrado con ID: " + id);
        }
        return u;
    }

    private Vehiculo exigirVehiculo(int id) {
        Vehiculo v = vehiculoRepo.obtenerPorId(id);
        if (v == null) {
            throw new IllegalArgumentException("Vehículo no encontrado con ID: " + id);
        }
        return v;
    }

    private static double redondear(double valor) {
        return Math.round(valor * REDONDEO) / REDONDEO;
    }
}
