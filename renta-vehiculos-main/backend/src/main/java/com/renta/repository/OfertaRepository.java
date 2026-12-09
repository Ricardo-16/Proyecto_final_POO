package com.renta.repository;

import com.renta.interfaces.IRepositorio;
import com.renta.model.Oferta;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Repository;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;

/**
 * Persistencia JDBC SQLite para ofertas/cupones de descuento (incluye 2 ofertas semilla si inicia vacía).
 */
@Repository
public class OfertaRepository implements IRepositorio<Oferta> {

    private static final String SQL_CREAR_TABLA = """
            CREATE TABLE IF NOT EXISTS ofertas (
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                codigo TEXT NOT NULL UNIQUE,
                descripcion TEXT NOT NULL,
                porcentaje_descuento REAL NOT NULL CHECK (porcentaje_descuento >= 1 AND porcentaje_descuento <= 50),
                dias_minimos INTEGER NOT NULL DEFAULT 1,
                activa INTEGER NOT NULL DEFAULT 1
            );
            """;
    private static final String COLUMNAS = "id, codigo, descripcion, porcentaje_descuento, dias_minimos, activa";
    private static final String SQL_INSERTAR = """
            INSERT INTO ofertas (codigo, descripcion, porcentaje_descuento, dias_minimos, activa)
            VALUES (?, ?, ?, ?, ?)
            """;
    private static final String SQL_LISTAR = "SELECT " + COLUMNAS + " FROM ofertas ORDER BY id DESC";
    private static final String SQL_BUSCAR = "SELECT " + COLUMNAS + " FROM ofertas WHERE id = ?";
    private static final String SQL_BUSCAR_CODIGO = "SELECT " + COLUMNAS + " FROM ofertas WHERE UPPER(codigo) = UPPER(?)";
    private static final String SQL_ACTUALIZAR = """
            UPDATE ofertas SET codigo = ?, descripcion = ?, porcentaje_descuento = ?, dias_minimos = ?, activa = ?
            WHERE id = ?
            """;
    private static final String SQL_ELIMINAR = "DELETE FROM ofertas WHERE id = ?";

    private final String url;

    public OfertaRepository(@Value("${renta.db.url:jdbc:sqlite:renta_vehiculos.db}") String url) {
        this.url = url;
        inicializar();
    }

    private Connection conectar() throws SQLException {
        return DriverManager.getConnection(url);
    }

    private void inicializar() {
        try (Connection conn = conectar();
             Statement stmt = conn.createStatement()) {
            stmt.execute(SQL_CREAR_TABLA);
            sembrarOfertasIniciales(conn);
        } catch (SQLException e) {
            throw new IllegalStateException("Error al inicializar tabla ofertas: " + e.getMessage(), e);
        }
    }

    private void sembrarOfertasIniciales(Connection conn) throws SQLException {
        try (Statement st = conn.createStatement();
             ResultSet rs = st.executeQuery("SELECT COUNT(*) FROM ofertas")) {
            if (rs.next() && rs.getInt(1) > 0) {
                return;
            }
        }
        try (PreparedStatement ps = conn.prepareStatement(SQL_INSERTAR)) {
            insertarSemilla(ps, "BIENVENIDO10", "10% de descuento en cualquier renta desde 1 día", 10.0, 1);
            insertarSemilla(ps, "SEMANA20", "20% de descuento en rentas de 5 días o más", 20.0, 5);
        }
    }

    private void insertarSemilla(PreparedStatement ps, String codigo, String desc, double pct, int diasMin)
            throws SQLException {
        ps.setString(1, codigo);
        ps.setString(2, desc);
        ps.setDouble(3, pct);
        ps.setInt(4, diasMin);
        ps.setInt(5, 1);
        ps.executeUpdate();
    }

    @Override
    public Oferta crear(Oferta o) {
        o.validar();
        try (Connection conn = conectar();
             PreparedStatement ps = conn.prepareStatement(SQL_INSERTAR, Statement.RETURN_GENERATED_KEYS)) {
            asignarParametros(ps, o);
            ps.executeUpdate();
            try (ResultSet rs = ps.getGeneratedKeys()) {
                if (rs.next()) {
                    o.setId(rs.getInt(1));
                }
            }
            return o;
        } catch (SQLException e) {
            if (e.getMessage() != null && e.getMessage().contains("UNIQUE")) {
                throw new IllegalArgumentException("Ya existe una oferta con el código: " + o.getCodigo());
            }
            throw new IllegalStateException("Error al crear oferta: " + e.getMessage(), e);
        }
    }

    @Override
    public List<Oferta> obtenerTodos() {
        List<Oferta> lista = new ArrayList<>();
        try (Connection conn = conectar();
             Statement st = conn.createStatement();
             ResultSet rs = st.executeQuery(SQL_LISTAR)) {
            while (rs.next()) {
                lista.add(mapear(rs));
            }
        } catch (SQLException e) {
            throw new IllegalStateException("Error al listar ofertas: " + e.getMessage(), e);
        }
        return lista;
    }

    @Override
    public Oferta obtenerPorId(int id) {
        try (Connection conn = conectar();
             PreparedStatement ps = conn.prepareStatement(SQL_BUSCAR)) {
            ps.setInt(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return mapear(rs);
                }
            }
        } catch (SQLException e) {
            throw new IllegalStateException("Error al buscar oferta: " + e.getMessage(), e);
        }
        return null;
    }

    public Oferta obtenerPorCodigo(String codigo) {
        if (codigo == null || codigo.trim().isEmpty()) {
            return null;
        }
        try (Connection conn = conectar();
             PreparedStatement ps = conn.prepareStatement(SQL_BUSCAR_CODIGO)) {
            ps.setString(1, codigo.trim());
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return mapear(rs);
                }
            }
        } catch (SQLException e) {
            throw new IllegalStateException("Error al buscar oferta por código: " + e.getMessage(), e);
        }
        return null;
    }

    @Override
    public boolean actualizar(int id, Oferta o) {
        o.validar();
        try (Connection conn = conectar();
             PreparedStatement ps = conn.prepareStatement(SQL_ACTUALIZAR)) {
            asignarParametros(ps, o);
            ps.setInt(6, id);
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            if (e.getMessage() != null && e.getMessage().contains("UNIQUE")) {
                throw new IllegalArgumentException("Ya existe otra oferta con el código: " + o.getCodigo());
            }
            throw new IllegalStateException("Error al actualizar oferta: " + e.getMessage(), e);
        }
    }

    @Override
    public boolean eliminar(int id) {
        try (Connection conn = conectar();
             PreparedStatement ps = conn.prepareStatement(SQL_ELIMINAR)) {
            ps.setInt(1, id);
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            throw new IllegalStateException("Error al eliminar oferta: " + e.getMessage(), e);
        }
    }

    private void asignarParametros(PreparedStatement ps, Oferta o) throws SQLException {
        ps.setString(1, o.getCodigo());
        ps.setString(2, o.getDescripcion());
        ps.setDouble(3, o.getPorcentajeDescuento());
        ps.setInt(4, o.getDiasMinimos());
        ps.setInt(5, o.isActiva() ? 1 : 0);
    }

    private Oferta mapear(ResultSet rs) throws SQLException {
        return new Oferta(
                rs.getInt("id"),
                rs.getString("codigo"),
                rs.getString("descripcion"),
                rs.getDouble("porcentaje_descuento"),
                rs.getInt("dias_minimos"),
                rs.getInt("activa") == 1
        );
    }
}
