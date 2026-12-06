package cl.duoc.sonrisaintegral.repository;

import cl.duoc.sonrisaintegral.dao.AtencionDAO;
import cl.duoc.sonrisaintegral.dao.PersistenciaException;
import cl.duoc.sonrisaintegral.model.Atencion;
import cl.duoc.sonrisaintegral.model.Paciente;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;

import java.text.Collator;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Objects;

/**
 * Repositorio de atenciones y pacientes: punto único de acceso a los datos para
 * la capa de presentación.
 * <p>
 * Mantiene en memoria las colecciones de atenciones y pacientes, sincronizadas con
 * la base de datos a través de la interfaz {@link AtencionDAO}, que recibe en el
 * constructor (<b>inyección de dependencias</b>): el repositorio no sabe qué
 * implementación concreta usa ni cómo se conecta a MySQL.
 * <p>
 * Responsabilidades:
 * <ul>
 *   <li>centralizar las operaciones de escritura (agregar, actualizar, eliminar);</li>
 *   <li>validar las reglas de capacidad R2 y R3 contando sobre la colección en memoria;</li>
 *   <li>exponer las colecciones como vistas <b>de solo lectura</b>, que igual notifican
 *       sus cambios a quien las observe (por ejemplo, la tabla).</li>
 * </ul>
 * En toda escritura el orden es <b>primero el DAO, después la colección</b>: si la
 * base de datos rechaza la operación, la colección en memoria no se modifica.
 */
public class AtencionRepository {

    /** Regla R2: máximo de atenciones registradas por paciente. */
    public static final int MAX_ATENCIONES_POR_PACIENTE = 4;

    /**
     * Mismo orden que el SELECT de pacientes del DAO: apellido paterno, apellido
     * materno (los nulos primero, como en MySQL) y nombres. Se usa un
     * {@link Collator} en español para que las tildes no alteren el orden.
     */
    private static final Comparator<Paciente> ORDEN_PACIENTES = crearOrdenPacientes();

    private final AtencionDAO dao;

    private final ObservableList<Atencion> atenciones = FXCollections.observableArrayList();
    private final ObservableList<Paciente> pacientes = FXCollections.observableArrayList();

    private final ObservableList<Atencion> atencionesSoloLectura;
    private final ObservableList<Paciente> pacientesSoloLectura;

    /**
     * @param dao implementación del contrato de acceso a datos; no puede ser nula.
     * @throws IllegalArgumentException si {@code dao} es nulo.
     */
    public AtencionRepository(AtencionDAO dao) {
        if (dao == null) {
            throw new IllegalArgumentException("El repositorio necesita un AtencionDAO (no puede ser nulo).");
        }
        this.dao = dao;
        this.atencionesSoloLectura = FXCollections.unmodifiableObservableList(atenciones);
        this.pacientesSoloLectura = FXCollections.unmodifiableObservableList(pacientes);
    }

    // ------------------------------------------------------------- lectura

    /**
     * Lee desde el DAO todas las atenciones y todos los pacientes y reemplaza el
     * contenido de las colecciones en memoria con {@code setAll}. Las colecciones
     * solo se modifican si ambas lecturas terminan bien.
     *
     * @throws PersistenciaException si no fue posible leer la base de datos.
     */
    public void cargar() throws PersistenciaException {
        List<Atencion> leidas = dao.obtenerTodas();
        List<Paciente> pacientesLeidos = dao.obtenerPacientes();
        pacientes.setAll(pacientesLeidos);
        atenciones.setAll(leidas);
    }

    /**
     * @return vista <b>no modificable</b> de las atenciones. Refleja los cambios del
     *         repositorio y notifica a sus observadores, pero {@code add},
     *         {@code remove}, {@code set} o {@code clear} lanzan
     *         {@link UnsupportedOperationException}.
     */
    public ObservableList<Atencion> getAtenciones() {
        return atencionesSoloLectura;
    }

    /**
     * @return vista <b>no modificable</b> de los pacientes, ordenados por apellido
     *         paterno, apellido materno y nombres. Se comporta igual que
     *         {@link #getAtenciones()}.
     */
    public ObservableList<Paciente> getPacientes() {
        return pacientesSoloLectura;
    }

    /**
     * @param codigo código con formato {@code ODO-1024}.
     * @return true si alguna atención en memoria tiene ese código.
     */
    public boolean existeCodigo(String codigo) {
        return atenciones.stream().anyMatch(atencion -> atencion.getCodigo().equals(codigo));
    }

    /**
     * @param paciente paciente a consultar; se compara por RUT.
     * @return true si el paciente tiene al menos una atención registrada.
     */
    public boolean tieneAtenciones(Paciente paciente) {
        return paciente != null && atenciones.stream()
                .anyMatch(atencion -> atencion.getPaciente().getRut().equals(paciente.getRut()));
    }

    // ------------------------------------------------------------- escritura

    /**
     * Registra una atención nueva: valida las reglas de capacidad, la guarda con el
     * DAO (que le asigna el id generado por la base de datos) y recién entonces la
     * agrega a la colección.
     *
     * @param atencion atención sin id ({@link Atencion#ID_SIN_ASIGNAR}).
     * @throws PersistenciaException si se supera un cupo o la base de datos la rechaza.
     */
    public void agregar(Atencion atencion) throws PersistenciaException {
        Objects.requireNonNull(atencion, "atencion");
        validarCapacidad(atencion, Atencion.ID_SIN_ASIGNAR);
        dao.insertar(atencion);
        atenciones.add(atencion);
    }

    /**
     * Guarda los cambios de una atención existente. El id identifica la atención y
     * <b>no cambia</b> (condición C5). Valida la capacidad excluyendo a la propia
     * atención del conteo, la actualiza con el DAO y reemplaza en la colección el
     * elemento con el mismo id.
     *
     * @param atencion datos nuevos, con el id de la atención que se edita.
     * @throws PersistenciaException si la atención no está en memoria, se supera un
     *                               cupo o la base de datos rechaza el cambio.
     */
    public void actualizar(Atencion atencion) throws PersistenciaException {
        Objects.requireNonNull(atencion, "atencion");
        // Se ubica antes de escribir: si no está en memoria no se toca la base de datos.
        int indice = indiceDe(atencion.getId());
        if (indice < 0) {
            throw new PersistenciaException("La atención " + atencion.getCodigo()
                    + " no está en la lista. Vuelve a abrir la aplicación para actualizar los datos.");
        }
        validarCapacidad(atencion, atencion.getId());
        dao.actualizar(atencion);
        atenciones.set(indice, atencion);
    }

    /**
     * Elimina una atención de la base de datos y luego de la colección.
     *
     * @param atencion atención a eliminar; se identifica por su id.
     * @throws PersistenciaException si la base de datos no pudo eliminarla.
     */
    public void eliminar(Atencion atencion) throws PersistenciaException {
        Objects.requireNonNull(atencion, "atencion");
        int id = atencion.getId();
        dao.eliminar(id);
        atenciones.removeIf(x -> x.getId() == id);
    }

    /**
     * Registra un paciente nuevo con el DAO y luego lo agrega a la colección,
     * manteniendo el orden por apellido paterno, apellido materno y nombres.
     *
     * @param paciente paciente con sus datos ya validados por el modelo.
     * @throws PersistenciaException si el RUT ya existe o la base de datos lo rechaza.
     */
    public void agregarPaciente(Paciente paciente) throws PersistenciaException {
        Objects.requireNonNull(paciente, "paciente");
        dao.insertarPaciente(paciente);
        pacientes.add(paciente);
        FXCollections.sort(pacientes, ORDEN_PACIENTES);
    }

    // ------------------------------------------------------------- reglas

    /**
     * Valida las reglas de capacidad contando sobre la colección en memoria:
     * <ul>
     *   <li>R2: máximo {@value #MAX_ATENCIONES_POR_PACIENTE} atenciones por paciente;</li>
     *   <li>R3: máximo de atenciones no cerradas del mismo tipo, que entrega cada
     *       subclase con {@link Atencion#getCapacidadMaximaNoCerradas()}. Una atención
     *       cerrada no consume cupo.</li>
     * </ul>
     *
     * @param nueva      atención que se quiere guardar.
     * @param idExcluido id de la atención que se edita (para no contarla dos veces),
     *                   o {@link Atencion#ID_SIN_ASIGNAR} al agregar.
     * @throws PersistenciaException con el motivo, si se supera algún cupo.
     */
    private void validarCapacidad(Atencion nueva, int idExcluido) throws PersistenciaException {
        String rut = nueva.getPaciente().getRut();
        long delPaciente = atenciones.stream()
                .filter(a -> a.getId() != idExcluido)
                .filter(a -> a.getPaciente().getRut().equals(rut))
                .count();
        if (delPaciente >= MAX_ATENCIONES_POR_PACIENTE) {
            throw new PersistenciaException("El paciente " + nueva.getPaciente().getNombreCompleto()
                    + " ya tiene " + MAX_ATENCIONES_POR_PACIENTE + " atenciones registradas (máximo permitido).");
        }

        // Las atenciones cerradas no consumen cupo del tipo.
        if (nueva.estaCerrada()) {
            return;
        }
        int maximo = nueva.getCapacidadMaximaNoCerradas();
        long abiertasDelTipo = atenciones.stream()
                .filter(a -> a.getId() != idExcluido)
                .filter(a -> a.getClass() == nueva.getClass())
                .filter(a -> !a.estaCerrada())
                .count();
        if (abiertasDelTipo >= maximo) {
            throw new PersistenciaException("Ya existen " + maximo + " atenciones de "
                    + nueva.getTipoAtencion() + " no cerradas (máximo permitido). "
                    + "Cierra una atención para liberar cupo.");
        }
    }

    /** @return posición en la colección de la atención con ese id, o -1 si no está. */
    private int indiceDe(int id) {
        for (int i = 0; i < atenciones.size(); i++) {
            if (atenciones.get(i).getId() == id) {
                return i;
            }
        }
        return -1;
    }

    private static Comparator<Paciente> crearOrdenPacientes() {
        Collator collator = Collator.getInstance(Locale.forLanguageTag("es-CL"));
        collator.setStrength(Collator.SECONDARY); // sin distinguir mayúsculas
        Comparator<String> texto = collator::compare;
        return Comparator.comparing(Paciente::getApellidoPaterno, texto)
                .thenComparing(Paciente::getApellidoMaterno, Comparator.nullsFirst(texto))
                .thenComparing(Paciente::getNombres, texto);
    }
}
