package cl.duoc.sonrisaintegral.dao;

import cl.duoc.sonrisaintegral.model.Atencion;
import cl.duoc.sonrisaintegral.model.Paciente;

import java.util.List;

/**
 * Operaciones de almacenamiento de las atenciones odontológicas.
 * <p>
 * La interfaz trabaja siempre con la superclase {@link Atencion}. Un solo método
 * {@code insertar} sirve para Limpieza / Profilaxis y para Endodoncia / Restauración.
 * También entrega la lista de pacientes, que es la entidad relacionada con cada
 * atención. Si una operación no puede completarse, debe lanzar
 * {@link PersistenciaException} con un mensaje que indique qué ocurrió; la
 * ventana lo muestra al usuario.
 * <p>
 * El DAO solo traduce entre objetos y tablas: no aplica reglas de negocio. Las
 * reglas de capacidad (R2: máximo 4 atenciones por paciente; R3: máximo de
 * atenciones no cerradas por tipo) las valida {@code AtencionRepository} antes de
 * llamar a {@link #insertar(Atencion)} o {@link #actualizar(Atencion)}.
 */
public interface AtencionDAO {

    /**
     * @return todas las atenciones almacenadas, cada una como su subclase
     *         correspondiente, con el paciente asociado y todos sus datos.
     */
    List<Atencion> obtenerTodas() throws PersistenciaException;

    /**
     * @return todos los pacientes registrados, ordenados por apellido paterno,
     *         apellido materno y nombres. Se usan
     *         para llenar el ComboBox del formulario.
     */
    List<Paciente> obtenerPacientes() throws PersistenciaException;

    /**
     * Guarda un paciente nuevo. El RUT no puede repetirse y el teléfono debe
     * tener 9 dígitos.
     */
    void insertarPaciente(Paciente paciente) throws PersistenciaException;

    /**
     * Guarda una atención nueva. El id no se envía: lo genera la base de datos
     * (AUTO_INCREMENT) y se asigna a la atención recibida, para que quien llama
     * conozca su código.
     */
    void insertar(Atencion atencion) throws PersistenciaException;

    /**
     * Modifica los datos de la atención identificada por {@code atencion.getId()}.
     * El id <b>no se modifica</b>: una vez registrado, el identificador de la
     * atención es permanente (condición C5).
     *
     * @param atencion datos nuevos de la atención, con el id de la atención existente.
     * @throws PersistenciaException si la atención ya no existe o no pudo guardarse.
     */
    void actualizar(Atencion atencion) throws PersistenciaException;

    /**
     * Elimina la atención con el id indicado.
     *
     * @throws PersistenciaException si la atención ya no existe o no pudo eliminarse.
     */
    void eliminar(int id) throws PersistenciaException;
}
