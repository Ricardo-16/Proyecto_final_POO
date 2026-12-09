package com.renta.repository;

import com.renta.interfaces.IRepositorio;
import com.renta.model.Renta;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Repository;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Types;
import java.util.ArrayList;
import java.util.List;

/**
 * Persistencia JDBC SQLite del historial de rentas con llaves foráneas a usuarios y vehículos.
 */
@Repository
public class RentaRepository implements IRepositorio<Renta> {

    private static final String SQL_CREAR_TABLA = """
            CREATE TABLE IF NOT EXISTS rentas (
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                usuario_id INTEGER NOT NULL,
                vehiculo_id INTEGER NOT NULL,
                dia_inicio INTEGER NOT NULL,
                dias_contratados INTEGER NOT NULL,
                dia_fin INTEGER NOT NULL,
                oferta_codigo TEXT,
                descuento_aplicado REAL NOT NULL DEFAULT 0,
                costo_total REAL NOT NULL,
                modalidad_pago TEXT NOT NULL CHECK (modalidad_pago IN ('CONTADO', 'CREDITO')),
                plazos_meses INTEGER NOT NULL DEFAULT 1,
                interes_aplicado REAL NOT NULL DEFAULT 0,
                total_con_interes REAL NOT NULL,
                cuota_mensual REAL NOT NULL,
                estado TEXT NOT NULL CHECK (estado IN ('ACTIVA', 'FINALIZADA', 'CON_DANOS')),
                reporte_danos TEXT,
                severidad_dano TEXT,
                monto_sancion REAL NOT NULL DEFAULT 0,
                CONSTRAINT FK_rentas_usuario FOREIGN KEY (usuario_id) REFERENCES usuarios(id),
                CONSTRAINT FK_rentas_vehiculo FOREIGN KEY (vehiculo_id) REFERENCES vehiculos(id)
            );
            """;

    private static final String SELECT_JOIN = """
            SELECT r.id, r.usuario_id, r.vehiculo_id, u.nombre AS usuario_nombre,
                   (v.marca || ' ' || v.modelo || ' (' || v.tipo || ')') AS vehiculo_resumen,
                   r.dia_inicio, r.dias_contratados, r.dia_fin, r.oferta_codigo,
                   r.descuento_aplicado, r.costo_total, r.modalidad_pago, r.plazos_meses,
                   r.interes_aplicado, r.total_con_interes, r.cuota_mensual, r.estado,
                   r.reporte_danos, r.severidad_dano, r.monto_sancion
            FROM rentas r
            INNER JOIN usuarios u ON u.id = r.usuario_id
            INNER JOIN vehiculos v ON v.id = r.vehiculo_id
            """;

    private static final String SQL_INSERTAR = """
            INSERT INTO rentas (usuario_id, vehiculo_id, dia_inicio, dias_contratados, dia_fin,
                                oferta_codigo, descuento_aplicado, costo_total, modalidad_pago,
                                plazos_meses, interes_aplicado, total_con_interes, cuota_mensual,
                                estado, reporte_danos, severidad_dano, monto_sancion)
            VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
            """;
    private static final String SQL_ACTUALIZAR = """
            UPDATE rentas SET estado = ?, reporte_danos = ?, severidad_dano = ?, monto_sancion = ?
            WHERE id = ?
            """;
    private static final String SQL_ELIMINAR = "DELETE FROM rentas WHERE id = ?";

    private final String url;

    public RentaRepository(
            @Value("${renta.db.url:jdbc:sqlite:renta_vehiculos.db}") String url,
            UsuarioRepository usuarioRepository,
            VehiculoRepository vehiculoRepository) {
        this.url = url;
        inicializar();
    }

    private Connection conectar() throws SQLException {
        Connection conn = DriverManager.getConnection(url);
        try (Statement st = conn.createStatement()) {
            st.execute("PRAGMA foreign_keys = ON");
        }
        return conn;
    }

    private void inicializar() {
        try (Connection conn = conectar();
             Statement stmt = conn.createStatement()) {
            stmt.execute(SQL_CREAR_TABLA);
        } catch (SQLException e) {
            throw new IllegalStateException("Error al inicializar tabla rentas: " + e.getMessage(), e);
        }
    }

    @Override
    public Renta crear(Renta r) {
        try (Connection conn = conectar();
             PreparedStatement ps = conn.prepareStatement(SQL_INSERTAR, Statement.RETURN_GENERATED_KEYS)) {
            ps.setInt(1, r.getUsuarioId());
            ps.setInt(2, r.getVehiculoId());
            ps.setInt(3, r.getDiaInicio());
            ps.setInt(4, r.getDiasContratados());
            ps.setInt(5, r.getDiaFin());
            setNullableString(ps, 6, r.getOfertaCodigo());
            ps.setDouble(7, r.getDescuentoAplicado());
            ps.setDouble(8, r.getCostoTotal());
            ps.setString(9, r.getModalidadPago());
            ps.setInt(10, r.getPlazosMeses());
            ps.setDouble(11, r.getInteresAplicado());
            ps.setDouble(12, r.getTotalConInteres());
            ps.setDouble(13, r.getCuotaMensual());
            ps.setString(14, r.getEstado());
            setNullableString(ps, 15, r.getReporteDanos());
            setNullableString(ps, 16, r.getSeveridadDano());
            ps.setDouble(17, r.getMontoSancion());
            ps.executeUpdate();
            try (ResultSet rs = ps.getGeneratedKeys()) {
                if (rs.next()) {
                    return obtenerPorId(rs.getInt(1));
                }
            }
            return r;
        } catch (SQLException e) {
            throw new IllegalStateException("Error al registrar renta: " + e.getMessage(), e);
        }
    }

    @Override
    public List<Renta> obtenerTodos() {
        return consultar(SELECT_JOIN + " ORDER BY r.id DESC", null);
    }

    public List<Renta> obtenerPorUsuario(int usuarioId) {
        return consultar(SELECT_JOIN + " WHERE r.usuario_id = ? ORDER BY r.id DESC", usuarioId);
    }

    public List<Renta> obtenerActivasVencidas(int diaActual) {
        List<Renta> lista = new ArrayList<>();
        String sql = SELECT_JOIN + " WHERE r.estado = 'ACTIVA' AND r.dia_fin <= ? ORDER BY r.id ASC";
        try (Connection conn = conectar();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, diaActual);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    lista.add(mapear(rs));
                }
            }
        } catch (SQLException e) {
            throw new IllegalStateException("Error al consultar rentas vencidas: " + e.getMessage(), e);
        }
        return lista;
    }

    @Override
    public Renta obtenerPorId(int id) {
        List<Renta> res = consultar(SELECT_JOIN + " WHERE r.id = ?", id);
        return res.isEmpty() ? null : res.get(0);
    }

    @Override
    public boolean actualizar(int id, Renta r) {
        try (Connection conn = conectar();
             PreparedStatement ps = conn.prepareStatement(SQL_ACTUALIZAR)) {
            ps.setString(1, r.getEstado());
            setNullableString(ps, 2, r.getReporteDanos());
            setNullableString(ps, 3, r.getSeveridadDano());
            ps.setDouble(4, r.getMontoSancion());
            ps.setInt(5, id);
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            throw new IllegalStateException("Error al actualizar renta: " + e.getMessage(), e);
        }
    }

    @Override
    public boolean eliminar(int id) {
        try (Connection conn = conectar();
             PreparedStatement ps = conn.prepareStatement(SQL_ELIMINAR)) {
            ps.setInt(1, id);
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            throw new IllegalStateException("Error al eliminar renta: " + e.getMessage(), e);
        }
    }

    private List<Renta> consultar(String sql, Integer param) {
        List<Renta> lista = new ArrayList<>();
        try (Connection conn = conectar();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            if (param != null) {
                ps.setInt(1, param);
            }
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    lista.add(mapear(rs));
                }
            }
        } catch (SQLException e) {
            throw new IllegalStateException("Error al consultar rentas: " + e.getMessage(), e);
        }
        return lista;
    }

    private void setNullableString(PreparedStatement ps, int index, String valor) throws SQLException {
        if (valor == null || valor.trim().isEmpty()) {
            ps.setNull(index, Types.VARCHAR);
        } else {
            ps.setString(index, valor.trim());
        }
    }

    private Renta mapear(ResultSet rs) throws SQLException {
        Renta r = new Renta();
        r.setId(rs.getInt("id"));
        r.setUsuarioId(rs.getInt("usuario_id"));
        r.setVehiculoId(rs.getInt("vehiculo_id"));
        r.setUsuarioNombre(rs.getString("usuario_nombre"));
        r.setVehiculoResumen(rs.getString("vehiculo_resumen"));
        r.setDiaInicio(rs.getInt("dia_inicio"));
        r.setDiasContratados(rs.getInt("dias_contratados"));
        r.setDiaFin(rs.getInt("dia_fin"));
        r.setOfertaCodigo(rs.getString("oferta_codigo"));
        r.setDescuentoAplicado(rs.getDouble("descuento_aplicado"));
        r.setCostoTotal(rs.getDouble("costo_total"));
        r.setModalidadPago(rs.getString("modalidad_pago"));
        r.setPlazosMeses(rs.getInt("plazos_meses"));
        r.setInteresAplicado(rs.getDouble("interes_aplicado"));
        r.setTotalConInteres(rs.getDouble("total_con_interes"));
        r.setCuotaMensual(rs.getDouble("cuota_mensual"));
        r.setEstado(rs.getString("estado"));
        r.setReporteDanos(rs.getString("reporte_danos"));
        r.setSeveridadDano(rs.getString("severidad_dano"));
        r.setMontoSancion(rs.getDouble("monto_sancion"));
        return r;
    }
}
