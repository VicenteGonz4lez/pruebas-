package cl.duoc.sonrisaintegral.dao;

import cl.duoc.sonrisaintegral.conexion.ConexionBD;
import cl.duoc.sonrisaintegral.model.Atencion;
import cl.duoc.sonrisaintegral.model.EndodonciaRestauracion;
import cl.duoc.sonrisaintegral.model.LimpiezaProfilaxis;
import cl.duoc.sonrisaintegral.model.Paciente;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.SQLIntegrityConstraintViolationException;
import java.sql.Statement;
import java.sql.Types;
import java.util.ArrayList;
import java.util.List;

/**
 * Implementación de {@link AtencionDAO} sobre MySQL mediante JDBC.
 * <p>
 * La tabla {@code atencion} guarda toda la jerarquía en una sola tabla
 * (<i>single table inheritance</i>): las columnas comunes están siempre, y las
 * columnas propias de Limpieza o de Endodoncia quedan en {@code NULL} cuando no
 * corresponden. La columna {@code id_tipo} es el discriminador que permite saber
 * qué subclase crear al leer.
 * <p>
 * La clave primaria {@code id_atencion} es AUTO_INCREMENT: al insertar no se
 * envía y se recupera la clave generada. Después no se modifica: el UPDATE la usa
 * solo en el {@code WHERE}.
 * <p>
 * Esta clase no aplica reglas de negocio; las reglas de capacidad las valida
 * {@code AtencionRepository} antes de llamar al DAO.
 */
public class AtencionJdbcDAO implements AtencionDAO {

    // Identificadores del catálogo tipo_atencion (datos iniciales del script).
    private static final int TIPO_LIMPIEZA = 1;
    private static final int TIPO_ENDODONCIA = 2;

    private static final String SQL_SELECT =
            "SELECT a.id_atencion, a.fecha_atencion, a.profesional, a.id_tipo, a.id_estado, "
            + "a.cuadrantes, a.aplica_fluor, a.conductos, a.radiografia_periapical, "
            + "p.rut, p.nombres, p.apellido_paterno, p.apellido_materno, p.telefono "
            + "FROM atencion a JOIN paciente p ON p.rut = a.rut_paciente "
            + "ORDER BY a.id_atencion";

    private static final String SQL_SELECT_PACIENTES =
            "SELECT rut, nombres, apellido_paterno, apellido_materno, telefono FROM paciente "
            + "ORDER BY apellido_paterno, apellido_materno, nombres";

    private static final String SQL_INSERT_PACIENTE =
            "INSERT INTO paciente (rut, nombres, apellido_paterno, apellido_materno, telefono) "
            + "VALUES (?, ?, ?, ?, ?)";

    private static final String SQL_INSERT =
            "INSERT INTO atencion (rut_paciente, id_tipo, fecha_atencion, profesional, "
            + "id_estado, cuadrantes, aplica_fluor, conductos, radiografia_periapical) "
            + "VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?)";

    private static final String SQL_UPDATE =
            "UPDATE atencion SET rut_paciente = ?, id_tipo = ?, fecha_atencion = ?, "
            + "profesional = ?, id_estado = ?, cuadrantes = ?, aplica_fluor = ?, conductos = ?, "
            + "radiografia_periapical = ? WHERE id_atencion = ?";

    private static final String SQL_DELETE =
            "DELETE FROM atencion WHERE id_atencion = ?";

    @Override
    public List<Atencion> obtenerTodas() throws PersistenciaException {
        List<Atencion> atenciones = new ArrayList<>();
        try (Connection conexion = ConexionBD.getConnection();
             PreparedStatement ps = conexion.prepareStatement(SQL_SELECT);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                atenciones.add(crearAtencion(rs));
            }
            return atenciones;
        } catch (SQLException e) {
            throw new PersistenciaException("No fue posible leer las atenciones.", e);
        }
    }

    @Override
    public List<Paciente> obtenerPacientes() throws PersistenciaException {
        List<Paciente> pacientes = new ArrayList<>();
        try (Connection conexion = ConexionBD.getConnection();
             PreparedStatement ps = conexion.prepareStatement(SQL_SELECT_PACIENTES);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                pacientes.add(crearPaciente(rs));
            }
            return pacientes;
        } catch (SQLException e) {
            throw new PersistenciaException("No fue posible leer los pacientes.", e);
        }
    }

    @Override
    public void insertarPaciente(Paciente paciente) throws PersistenciaException {
        try (Connection conexion = ConexionBD.getConnection();
             PreparedStatement ps = conexion.prepareStatement(SQL_INSERT_PACIENTE)) {
            ps.setString(1, paciente.getRut());
            ps.setString(2, paciente.getNombres());
            ps.setString(3, paciente.getApellidoPaterno());
            if (paciente.getApellidoMaterno() == null) {
                ps.setNull(4, Types.VARCHAR);
            } else {
                ps.setString(4, paciente.getApellidoMaterno());
            }
            ps.setString(5, paciente.getTelefono());
            if (ps.executeUpdate() != 1) {
                throw new PersistenciaException("No fue posible registrar el paciente "
                        + paciente.getRut() + ": la base de datos no confirmó la inserción.");
            }
        } catch (SQLIntegrityConstraintViolationException e) {
            throw new PersistenciaException("Ya existe un paciente con el RUT "
                    + paciente.getRut() + ".", e);
        } catch (SQLException e) {
            throw new PersistenciaException("No fue posible registrar el paciente.", e);
        }
    }

    @Override
    public void insertar(Atencion atencion) throws PersistenciaException {
        try (Connection conexion = ConexionBD.getConnection()) {
            // Transacción: si la base de datos entrega un id fuera del rango
            // ODO-0001..ODO-9999 se deshace la inserción.
            conexion.setAutoCommit(false);
            try (PreparedStatement ps = conexion.prepareStatement(SQL_INSERT,
                    Statement.RETURN_GENERATED_KEYS)) {
                asignarParametros(ps, atencion);
                ps.executeUpdate();
                int idGenerado = leerIdGenerado(ps);
                if (idGenerado > Atencion.ID_MAXIMO) {
                    throw new PersistenciaException("Se alcanzó el máximo de códigos de atención (ODO-9999).");
                }
                conexion.commit();
                atencion.setId(idGenerado);
            } catch (SQLException | PersistenciaException e) {
                conexion.rollback();
                throw e;
            }
        } catch (SQLException e) {
            throw new PersistenciaException("No fue posible registrar la atención. "
                    + "Verifica que el paciente exista.", e);
        }
    }

    @Override
    public void actualizar(Atencion atencion) throws PersistenciaException {
        if (!atencion.tieneId()) {
            throw new PersistenciaException("No se puede actualizar una atención que aún no está registrada.");
        }
        try (Connection conexion = ConexionBD.getConnection();
             PreparedStatement ps = conexion.prepareStatement(SQL_UPDATE)) {
            asignarParametros(ps, atencion);
            ps.setInt(10, atencion.getId()); // WHERE id_atencion = ?: el id no cambia
            if (ps.executeUpdate() == 0) {
                throw new PersistenciaException("La atención " + atencion.getCodigo()
                        + " ya no existe. Actualiza la tabla.");
            }
        } catch (SQLException e) {
            throw new PersistenciaException("No fue posible actualizar la atención. "
                    + "Verifica que el paciente exista.", e);
        }
    }

    @Override
    public void eliminar(int id) throws PersistenciaException {
        try (Connection conexion = ConexionBD.getConnection();
             PreparedStatement ps = conexion.prepareStatement(SQL_DELETE)) {
            ps.setInt(1, id);
            if (ps.executeUpdate() != 1) {
                throw new PersistenciaException("La atención " + Atencion.formatearCodigo(id)
                        + " ya no existe. Actualiza la tabla.");
            }
        } catch (SQLException e) {
            throw new PersistenciaException("No fue posible eliminar la atención.", e);
        }
    }

    // ------------------------------------------------------------- apoyo

    /**
     * Crea un LimpiezaProfilaxis o un EndodonciaRestauracion a partir de la fila
     * actual, según el discriminador id_tipo. También reconstruye el Paciente
     * asociado con los datos obtenidos del JOIN.
     */
    private Atencion crearAtencion(ResultSet rs) throws SQLException {
        Paciente paciente = crearPaciente(rs);

        String estado = obtenerEstado(rs.getInt("id_estado"));

        if (rs.getInt("id_tipo") == TIPO_LIMPIEZA) {
            return new LimpiezaProfilaxis(
                    rs.getInt("id_atencion"),
                    paciente,
                    rs.getDate("fecha_atencion").toLocalDate(),
                    rs.getString("profesional"),
                    estado,
                    rs.getInt("cuadrantes"),
                    rs.getBoolean("aplica_fluor"));
        }
        return new EndodonciaRestauracion(
                rs.getInt("id_atencion"),
                paciente,
                rs.getDate("fecha_atencion").toLocalDate(),
                rs.getString("profesional"),
                estado,
                rs.getInt("conductos"),
                rs.getBoolean("radiografia_periapical"));
    }

    /**
     * Crea un Paciente a partir de la fila actual. Sirve tanto para la consulta
     * de pacientes como para el JOIN de atenciones, porque ambas usan los mismos
     * nombres de columna. El apellido materno puede venir NULL.
     */
    private Paciente crearPaciente(ResultSet rs) throws SQLException {
        return new Paciente(
                rs.getString("rut"),
                rs.getString("nombres"),
                rs.getString("apellido_paterno"),
                rs.getString("apellido_materno"),
                rs.getString("telefono"));
    }

    /**
     * Asigna los parámetros 1 a 9, comunes a INSERT y UPDATE. El id no se
     * incluye: en INSERT lo genera la base de datos y en UPDATE solo va en el WHERE.
     * Las columnas de la otra subclase se envían como NULL explícito.
     */
    private void asignarParametros(PreparedStatement ps, Atencion atencion) throws SQLException {
        ps.setString(1, atencion.getPaciente().getRut());
        ps.setDate(3, java.sql.Date.valueOf(atencion.getFechaAtencion()));
        ps.setString(4, atencion.getProfesional());
        ps.setInt(5, obtenerIdEstado(atencion.getEstado()));

        if (atencion instanceof LimpiezaProfilaxis limpieza) {
            ps.setInt(2, TIPO_LIMPIEZA);
            ps.setInt(6, limpieza.getCantidadCuadrantes());
            ps.setBoolean(7, limpieza.isAplicaFluor());
            ps.setNull(8, Types.INTEGER);
            ps.setNull(9, Types.BOOLEAN);
        } else {
            EndodonciaRestauracion endodoncia = (EndodonciaRestauracion) atencion;
            ps.setInt(2, TIPO_ENDODONCIA);
            ps.setNull(6, Types.INTEGER);
            ps.setNull(7, Types.BOOLEAN);
            ps.setInt(8, endodoncia.getCantidadConductos());
            ps.setBoolean(9, endodoncia.isRequiereRadiografia());
        }
    }

    /** Lee el id AUTO_INCREMENT que la base de datos asignó en el último INSERT. */
    private int leerIdGenerado(PreparedStatement ps) throws SQLException {
        try (ResultSet claves = ps.getGeneratedKeys()) {
            if (claves.next()) {
                return claves.getInt(1);
            }
        }
        throw new SQLException("La base de datos no devolvió el id generado de la atención.");
    }

    /**
     * Convierte el id del catálogo estado_atencion en el texto que usa el modelo.
     * Los ids 1 a 4 coinciden con el orden de {@link Atencion#ESTADOS}.
     */
    private String obtenerEstado(int idEstado) throws SQLException {
        if (idEstado >= 1 && idEstado <= Atencion.ESTADOS.size()) {
            return Atencion.ESTADOS.get(idEstado - 1);
        }
        throw new SQLException("Estado de atención desconocido: " + idEstado);
    }

    /**
     * Convierte el estado del modelo en el id del catálogo estado_atencion.
     */
    private int obtenerIdEstado(String estado) throws SQLException {
        int indice = Atencion.ESTADOS.indexOf(estado);
        if (indice < 0) {
            throw new SQLException("Estado de atención desconocido: " + estado);
        }
        return indice + 1;
    }
}
