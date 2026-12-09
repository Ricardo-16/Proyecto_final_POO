package com.renta.repository;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Repository;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;

/**
 * Persiste el reloj simulado del sistema (dia_actual) en SQLite.
 */
@Repository
public class SimulacionRepository {

    private static final String SQL_CREAR_TABLA = """
            CREATE TABLE IF NOT EXISTS estado_sistema (
                id INTEGER PRIMARY KEY CHECK (id = 1),
                dia_actual INTEGER NOT NULL DEFAULT 1
            );
            """;
    private static final String SQL_INSERT_INICIAL =
            "INSERT OR IGNORE INTO estado_sistema (id, dia_actual) VALUES (1, 1)";
    private static final String SQL_LEER_DIA = "SELECT dia_actual FROM estado_sistema WHERE id = 1";
    private static final String SQL_ACTUALIZAR_DIA = "UPDATE estado_sistema SET dia_actual = ? WHERE id = 1";

    private final String url;

    public SimulacionRepository(@Value("${renta.db.url:jdbc:sqlite:renta_vehiculos.db}") String url) {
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
            stmt.execute(SQL_INSERT_INICIAL);
        } catch (SQLException e) {
            throw new IllegalStateException("Error al inicializar reloj simulado: " + e.getMessage(), e);
        }
    }

    public int obtenerDiaActual() {
        try (Connection conn = conectar();
             Statement st = conn.createStatement();
             ResultSet rs = st.executeQuery(SQL_LEER_DIA)) {
            return rs.next() ? rs.getInt("dia_actual") : 1;
        } catch (SQLException e) {
            throw new IllegalStateException("Error al consultar día actual: " + e.getMessage(), e);
        }
    }

    public int establecerDiaActual(int nuevoDia) {
        if (nuevoDia < 1) {
            throw new IllegalArgumentException("El día simulado debe ser al menos 1.");
        }
        try (Connection conn = conectar();
             PreparedStatement ps = conn.prepareStatement(SQL_ACTUALIZAR_DIA)) {
            ps.setInt(1, nuevoDia);
            ps.executeUpdate();
            return nuevoDia;
        } catch (SQLException e) {
            throw new IllegalStateException("Error al actualizar día simulado: " + e.getMessage(), e);
        }
    }
}
