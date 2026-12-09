package com.renta.repository;

import com.renta.interfaces.IRepositorio;
import com.renta.model.Automovil;
import com.renta.model.Motocicleta;
import com.renta.model.Vehiculo;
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
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * Repositorio JDBC SQLite que implementa {@link IRepositorio} para la jerarquía {@link Vehiculo}.
 * <p>
 * Utiliza estrategia de herencia <i>Single-Table</i> con columna discriminadora {@code tipo}
 * ({@code AUTOMOVIL} / {@code MOTOCICLETA}), consultas parametrizadas ({@link PreparedStatement})
 * y reconstrucción polimórfica mediante {@code switch}.
 * </p>
 */
@Repository
public class VehiculoRepository implements IRepositorio<Vehiculo> {

    private static final int IDX_TIPO = 1;
    private static final int IDX_MARCA = 2;
    private static final int IDX_MODELO = 3;
    private static final int IDX_ANIO = 4;
    private static final int IDX_TARIFA = 5;
    private static final int IDX_DISPONIBLE = 6;
    private static final int IDX_NUM_PUERTAS = 7;
    private static final int IDX_TIENE_AC = 8;
    private static final int IDX_CILINDRADA = 9;
    private static final int IDX_INCLUYE_CASCO = 10;
    private static final int IDX_DANADO = 11;
    private static final int IDX_NOTAS_DANO = 12;
    private static final int IDX_WHERE_ID = 13;

    private static final String SQL_CREAR_TABLA = """
            CREATE TABLE IF NOT EXISTS vehiculos (
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                tipo TEXT NOT NULL CHECK (tipo IN ('AUTOMOVIL', 'MOTOCICLETA')),
                marca TEXT NOT NULL,
                modelo TEXT NOT NULL,
                anio INTEGER NOT NULL,
                tarifa_diaria REAL NOT NULL,
                disponible INTEGER NOT NULL,
                num_puertas INTEGER,
                tiene_ac INTEGER,
                cilindrada INTEGER,
                incluye_casco INTEGER,
                danado INTEGER NOT NULL DEFAULT 0,
                notas_dano TEXT
            );
            """;
    private static final String SQL_INSERTAR = """
            INSERT INTO vehiculos (tipo, marca, modelo, anio, tarifa_diaria, disponible,
                                   num_puertas, tiene_ac, cilindrada, incluye_casco, danado, notas_dano)
            VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
            """;
    private static final String COLUMNAS = "id, tipo, marca, modelo, anio, tarifa_diaria, disponible, "
            + "num_puertas, tiene_ac, cilindrada, incluye_casco, danado, notas_dano";
    private static final String SQL_LISTAR = "SELECT " + COLUMNAS + " FROM vehiculos ORDER BY id DESC";
    private static final String SQL_BUSCAR = "SELECT " + COLUMNAS + " FROM vehiculos WHERE id = ?";
    private static final String SQL_ACTUALIZAR = """
            UPDATE vehiculos SET tipo = ?, marca = ?, modelo = ?, anio = ?, tarifa_diaria = ?,
                   disponible = ?, num_puertas = ?, tiene_ac = ?, cilindrada = ?, incluye_casco = ?,
                   danado = ?, notas_dano = ?
            WHERE id = ?
            """;
    private static final String SQL_ACTUALIZAR_DISPONIBLE = "UPDATE vehiculos SET disponible = ? WHERE id = ?";
    private static final String SQL_ACTUALIZAR_DANO =
            "UPDATE vehiculos SET danado = ?, notas_dano = ?, disponible = ? WHERE id = ?";
    private static final String SQL_ELIMINAR = "DELETE FROM vehiculos WHERE id = ?";

    private final String url;

    public VehiculoRepository(@Value("${renta.db.url:jdbc:sqlite:renta_vehiculos.db}") String url) {
        this.url = url;
        inicializarBaseDeDatos();
    }

    private Connection conectar() throws SQLException {
        Connection conn = DriverManager.getConnection(url);
        try (Statement st = conn.createStatement()) {
            st.execute("PRAGMA foreign_keys = ON");
        }
        return conn;
    }

    private void inicializarBaseDeDatos() {
        try (Connection conn = conectar();
             Statement stmt = conn.createStatement()) {
            stmt.execute(SQL_CREAR_TABLA);
            migrarColumnasDanoSiFaltan(conn);
        } catch (SQLException e) {
            throw new IllegalStateException("Error al inicializar SQLite: " + e.getMessage(), e);
        }
    }

    private void migrarColumnasDanoSiFaltan(Connection conn) throws SQLException {
        Set<String> columnas = new HashSet<>();
        try (Statement st = conn.createStatement();
             ResultSet rs = st.executeQuery("PRAGMA table_info(vehiculos)")) {
            while (rs.next()) {
                columnas.add(rs.getString("name"));
            }
        }
        try (Statement st = conn.createStatement()) {
            if (!columnas.contains("danado")) {
                st.execute("ALTER TABLE vehiculos ADD COLUMN danado INTEGER NOT NULL DEFAULT 0");
            }
            if (!columnas.contains("notas_dano")) {
                st.execute("ALTER TABLE vehiculos ADD COLUMN notas_dano TEXT");
            }
        }
    }

    @Override
    public Vehiculo crear(Vehiculo v) {
        v.validar();
        try (Connection conn = conectar();
             PreparedStatement ps = conn.prepareStatement(SQL_INSERTAR, Statement.RETURN_GENERATED_KEYS)) {
            asignarParametros(ps, v);
            ps.executeUpdate();
            try (ResultSet rs = ps.getGeneratedKeys()) {
                if (rs.next()) {
                    v.setId(rs.getInt(1));
                }
            }
            return v;
        } catch (SQLException e) {
            throw new IllegalStateException("Error al guardar vehículo (SQL " + e.getErrorCode() + "): " + e.getMessage(), e);
        }
    }

    @Override
    public List<Vehiculo> obtenerTodos() {
        List<Vehiculo> lista = new ArrayList<>();
        try (Connection conn = conectar();
             Statement stmt = conn.createStatement();
             ResultSet rs = stmt.executeQuery(SQL_LISTAR)) {
            while (rs.next()) {
                lista.add(mapearVehiculo(rs));
            }
        } catch (SQLException e) {
            throw new IllegalStateException("Error al consultar vehículos (SQL " + e.getErrorCode() + "): " + e.getMessage(), e);
        }
        return lista;
    }

    @Override
    public Vehiculo obtenerPorId(int id) {
        try (Connection conn = conectar();
             PreparedStatement ps = conn.prepareStatement(SQL_BUSCAR)) {
            ps.setInt(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return mapearVehiculo(rs);
                }
            }
        } catch (SQLException e) {
            throw new IllegalStateException("Error al buscar vehículo (SQL " + e.getErrorCode() + "): " + e.getMessage(), e);
        }
        return null;
    }

    @Override
    public boolean actualizar(int id, Vehiculo v) {
        v.validar();
        try (Connection conn = conectar();
             PreparedStatement ps = conn.prepareStatement(SQL_ACTUALIZAR)) {
            asignarParametros(ps, v);
            ps.setInt(IDX_WHERE_ID, id);
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            throw new IllegalStateException("Error al actualizar vehículo (SQL " + e.getErrorCode() + "): " + e.getMessage(), e);
        }
    }

    public boolean actualizarDisponibilidad(int id, boolean disponible) {
        try (Connection conn = conectar();
             PreparedStatement ps = conn.prepareStatement(SQL_ACTUALIZAR_DISPONIBLE)) {
            ps.setInt(1, aEntero(disponible));
            ps.setInt(2, id);
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            throw new IllegalStateException("Error al actualizar disponibilidad (SQL " + e.getErrorCode() + "): " + e.getMessage(), e);
        }
    }

    public boolean actualizarEstadoDano(int id, boolean danado, String notasDano, boolean disponible) {
        try (Connection conn = conectar();
             PreparedStatement ps = conn.prepareStatement(SQL_ACTUALIZAR_DANO)) {
            ps.setInt(1, aEntero(danado));
            if (notasDano == null || notasDano.trim().isEmpty()) {
                ps.setNull(2, Types.VARCHAR);
            } else {
                ps.setString(2, notasDano.trim());
            }
            ps.setInt(3, aEntero(disponible));
            ps.setInt(4, id);
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            throw new IllegalStateException("Error al actualizar daño del vehículo (SQL " + e.getErrorCode() + "): " + e.getMessage(), e);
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
                throw new IllegalArgumentException("No se puede eliminar el vehículo porque tiene rentas en el historial.");
            }
            throw new IllegalStateException("Error al eliminar vehículo (SQL " + e.getErrorCode() + "): " + e.getMessage(), e);
        }
    }

    private void asignarParametros(PreparedStatement ps, Vehiculo v) throws SQLException {
        ps.setString(IDX_MARCA, v.getMarca());
        ps.setString(IDX_MODELO, v.getModelo());
        ps.setInt(IDX_ANIO, v.getAnio());
        ps.setDouble(IDX_TARIFA, v.getTarifaDiaria());
        ps.setInt(IDX_DISPONIBLE, aEntero(v.isDisponible()));
        ps.setInt(IDX_DANADO, aEntero(v.isDanado()));
        if (v.getNotasDano() == null) {
            ps.setNull(IDX_NOTAS_DANO, Types.VARCHAR);
        } else {
            ps.setString(IDX_NOTAS_DANO, v.getNotasDano());
        }

        if (v instanceof Automovil auto) {
            ps.setString(IDX_TIPO, Automovil.TIPO);
            ps.setInt(IDX_NUM_PUERTAS, auto.getNumPuertas());
            ps.setInt(IDX_TIENE_AC, aEntero(auto.isTieneAireAcondicionado()));
            ps.setNull(IDX_CILINDRADA, Types.INTEGER);
            ps.setNull(IDX_INCLUYE_CASCO, Types.INTEGER);
        } else if (v instanceof Motocicleta moto) {
            ps.setString(IDX_TIPO, Motocicleta.TIPO);
            ps.setNull(IDX_NUM_PUERTAS, Types.INTEGER);
            ps.setNull(IDX_TIENE_AC, Types.INTEGER);
            ps.setInt(IDX_CILINDRADA, moto.getCilindrada());
            ps.setInt(IDX_INCLUYE_CASCO, aEntero(moto.isIncluyeCasco()));
        } else {
            throw new IllegalArgumentException("Tipo de vehículo no soportado.");
        }
    }

    private Vehiculo mapearVehiculo(ResultSet rs) throws SQLException {
        String tipo = rs.getString("tipo");
        int id = rs.getInt("id");
        String marca = rs.getString("marca");
        String modelo = rs.getString("modelo");
        int anio = rs.getInt("anio");
        double tarifa = rs.getDouble("tarifa_diaria");
        boolean disponible = rs.getInt("disponible") == 1;

        Vehiculo v = switch (tipo) {
            case Automovil.TIPO -> new Automovil(
                    id, marca, modelo, anio, tarifa, disponible,
                    rs.getInt("num_puertas"),
                    rs.getInt("tiene_ac") == 1
            );
            case Motocicleta.TIPO -> new Motocicleta(
                    id, marca, modelo, anio, tarifa, disponible,
                    rs.getInt("cilindrada"),
                    rs.getInt("incluye_casco") == 1
            );
            default -> throw new IllegalStateException("Tipo desconocido en BD: " + tipo);
        };
        v.setDanado(rs.getInt("danado") == 1);
        v.setNotasDano(rs.getString("notas_dano"));
        return v;
    }

    private static int aEntero(boolean valor) {
        return valor ? 1 : 0;
    }
}
