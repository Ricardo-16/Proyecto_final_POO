package com.renta.repository;

import com.renta.interfaces.IRepositorio;
import com.renta.model.Usuario;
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
 * Repositorio JDBC SQLite para entidades {@link Usuario} (implementa {@link IRepositorio}).
 */
@Repository
public class UsuarioRepository implements IRepositorio<Usuario> {

    private static final String SQL_CREAR_TABLA = """
            CREATE TABLE IF NOT EXISTS usuarios (
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                nombre TEXT NOT NULL,
                correo TEXT NOT NULL UNIQUE,
                licencia TEXT NOT NULL,
                saldo_credito REAL NOT NULL DEFAULT 5000,
                limite_credito REAL NOT NULL DEFAULT 15000,
                credito_usado REAL NOT NULL DEFAULT 0,
                sancionado INTEGER NOT NULL DEFAULT 0,
                multa_pendiente REAL NOT NULL DEFAULT 0,
                motivo_sancion TEXT
            );
            """;
    private static final String COLUMNAS = "id, nombre, correo, licencia, saldo_credito, "
            + "limite_credito, credito_usado, sancionado, multa_pendiente, motivo_sancion";
    private static final String SQL_INSERTAR = """
            INSERT INTO usuarios (nombre, correo, licencia, saldo_credito, limite_credito,
                                  credito_usado, sancionado, multa_pendiente, motivo_sancion)
            VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?)
            """;
    private static final String SQL_LISTAR = "SELECT " + COLUMNAS + " FROM usuarios ORDER BY id DESC";
    private static final String SQL_BUSCAR = "SELECT " + COLUMNAS + " FROM usuarios WHERE id = ?";
    private static final String SQL_ACTUALIZAR = """
            UPDATE usuarios SET nombre = ?, correo = ?, licencia = ?, saldo_credito = ?,
                   limite_credito = ?, credito_usado = ?, sancionado = ?, multa_pendiente = ?, motivo_sancion = ?
            WHERE id = ?
            """;
    private static final String SQL_ELIMINAR = "DELETE FROM usuarios WHERE id = ?";

    private final String url;

    public UsuarioRepository(@Value("${renta.db.url:jdbc:sqlite:renta_vehiculos.db}") String url) {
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
            throw new IllegalStateException("Error al inicializar tabla usuarios: " + e.getMessage(), e);
        }
    }

    @Override
    public Usuario crear(Usuario u) {
        u.validar();
        try (Connection conn = conectar();
             PreparedStatement ps = conn.prepareStatement(SQL_INSERTAR, Statement.RETURN_GENERATED_KEYS)) {
            asignarParametros(ps, u);
            ps.executeUpdate();
            try (ResultSet rs = ps.getGeneratedKeys()) {
                if (rs.next()) {
                    u.setId(rs.getInt(1));
                }
            }
            return u;
        } catch (SQLException e) {
            if (e.getMessage() != null && e.getMessage().contains("UNIQUE")) {
                throw new IllegalArgumentException("Ya existe un usuario registrado con ese correo.");
            }
            throw new IllegalStateException("Error al crear usuario: " + e.getMessage(), e);
        }
    }

    @Override
    public List<Usuario> obtenerTodos() {
        List<Usuario> lista = new ArrayList<>();
        try (Connection conn = conectar();
             Statement st = conn.createStatement();
             ResultSet rs = st.executeQuery(SQL_LISTAR)) {
            while (rs.next()) {
                lista.add(mapear(rs));
            }
        } catch (SQLException e) {
            throw new IllegalStateException("Error al listar usuarios: " + e.getMessage(), e);
        }
        return lista;
    }

    @Override
    public Usuario obtenerPorId(int id) {
        try (Connection conn = conectar();
             PreparedStatement ps = conn.prepareStatement(SQL_BUSCAR)) {
            ps.setInt(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return mapear(rs);
                }
            }
        } catch (SQLException e) {
            throw new IllegalStateException("Error al buscar usuario: " + e.getMessage(), e);
        }
        return null;
    }

    @Override
    public boolean actualizar(int id, Usuario u) {
        u.validar();
        try (Connection conn = conectar();
             PreparedStatement ps = conn.prepareStatement(SQL_ACTUALIZAR)) {
            asignarParametros(ps, u);
            ps.setInt(10, id);
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            if (e.getMessage() != null && e.getMessage().contains("UNIQUE")) {
                throw new IllegalArgumentException("Ya existe otro usuario con ese correo.");
            }
            throw new IllegalStateException("Error al actualizar usuario: " + e.getMessage(), e);
        }
    }

    @Override
    public boolean eliminar(int id) {
        try (Connection conn = conectar();
             PreparedStatement ps = conn.prepareStatement(SQL_ELIMINAR)) {
            ps.setInt(1, id);
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            if (e.getMessage() != null && e.getMessage().contains("FOREIGN KEY")) {
                throw new IllegalArgumentException("No se puede eliminar el usuario porque tiene rentas registradas.");
            }
            throw new IllegalStateException("Error al eliminar usuario: " + e.getMessage(), e);
        }
    }

    private void asignarParametros(PreparedStatement ps, Usuario u) throws SQLException {
        ps.setString(1, u.getNombre());
        ps.setString(2, u.getCorreo());
        ps.setString(3, u.getLicencia());
        ps.setDouble(4, u.getSaldoCredito());
        ps.setDouble(5, u.getLimiteCredito());
        ps.setDouble(6, u.getCreditoUsado());
        ps.setInt(7, u.isSancionado() ? 1 : 0);
        ps.setDouble(8, u.getMultaPendiente());
        if (u.getMotivoSancion() == null) {
            ps.setNull(9, Types.VARCHAR);
        } else {
            ps.setString(9, u.getMotivoSancion());
        }
    }

    private Usuario mapear(ResultSet rs) throws SQLException {
        return new Usuario(
                rs.getInt("id"),
                rs.getString("nombre"),
                rs.getString("correo"),
                rs.getString("licencia"),
                rs.getDouble("saldo_credito"),
                rs.getDouble("limite_credito"),
                rs.getDouble("credito_usado"),
                rs.getInt("sancionado") == 1,
                rs.getDouble("multa_pendiente"),
                rs.getString("motivo_sancion")
        );
    }
}
