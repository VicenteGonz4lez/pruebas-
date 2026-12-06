package cl.duoc.sonrisaintegral.model;

import java.time.LocalDate;
import java.util.List;
import java.util.Locale;

/**
 * Datos comunes de todas las atenciones odontológicas de la clínica.
 * <p>
 * Una atención siempre es de un tipo concreto ({@link LimpiezaProfilaxis} o
 * {@link EndodonciaRestauracion}). Por eso esta clase es <b>abstracta</b>:
 * reúne lo común, valida los datos y deja que cada subclase calcule su costo base.
 * <p>
 * El identificador único es un número <b>autoincremental</b> que genera la base
 * de datos al registrar la atención ({@code id_atencion}). Se muestra como código
 * de atención con el formato {@code ODO-} seguido de cuatro dígitos
 * (id 1024 = {@code ODO-1024}). Una atención nueva todavía no tiene id
 * ({@link #ID_SIN_ASIGNAR}). Una vez registrado, el identificador <b>no puede
 * modificarse</b>: al editar se conserva el id y solo cambian los demás datos.
 * <p>
 * Los métodos set rechazan los datos inválidos con una
 * {@link IllegalArgumentException} cuyo mensaje explica el motivo.
 */
public abstract class Atencion implements Arancelable {

    public static final String PREFIJO_CODIGO = "ODO-";
    // Formato del código de atención: ODO- seguido de cuatro dígitos (ODO-1024).
    private static final String PATRON_CODIGO = "^ODO-\\d{4}$";

    /** Valor del id de una atención que aún no se guarda en la base de datos. */
    public static final int ID_SIN_ASIGNAR = 0;
    public static final int ID_MINIMO = 1;
    public static final int ID_MAXIMO = 9999;

    // Estados permitidos, en el orden definido por la ficha del proyecto.
    public static final String ESTADO_AGENDADA = "Agendada";
    public static final String ESTADO_EN_ATENCION = "En atención";
    public static final String ESTADO_ALTA_CLINICA = "Alta clínica";
    public static final String ESTADO_CERRADA = "Cerrada";
    public static final List<String> ESTADOS = List.of(
            ESTADO_AGENDADA, ESTADO_EN_ATENCION, ESTADO_ALTA_CLINICA, ESTADO_CERRADA);

    private int id;
    private Paciente paciente;
    private LocalDate fechaAtencion;
    private String profesional;
    private String estado;

    /**
     * @param id identificador de la atención, o {@link #ID_SIN_ASIGNAR} si es una
     *           atención nueva cuyo id generará la base de datos.
     */
    protected Atencion(int id, Paciente paciente, LocalDate fechaAtencion,
                       String profesional, String estado) {
        if (id != ID_SIN_ASIGNAR) {
            setId(id);
        }
        setPaciente(paciente);
        setFechaAtencion(fechaAtencion);
        setProfesional(profesional);
        setEstado(estado);
    }

    public int getId() {
        return id;
    }

    /** @param id identificador autoincremental, entre 1 y 9999. */
    public void setId(int id) {
        if (id < ID_MINIMO || id > ID_MAXIMO) {
            throw new IllegalArgumentException("El código de atención debe estar entre ODO-0001 y ODO-9999.");
        }
        this.id = id;
    }

    /** @return true si la atención ya tiene un id asignado por la base de datos. */
    public boolean tieneId() {
        return id != ID_SIN_ASIGNAR;
    }

    /** @return el id con formato de código de atención (ODO-1024), o vacío si aún no tiene id. */
    public String getCodigo() {
        return tieneId() ? formatearCodigo(id) : "";
    }

    /** Convierte un id en su código de atención: 1024 -> "ODO-1024". */
    public static String formatearCodigo(int id) {
        return String.format(Locale.ROOT, "%s%04d", PREFIJO_CODIGO, id);
    }

    /**
     * Convierte el código escrito por el usuario al editar en un id.
     * Verificaciones:
     * <ul>
     *   <li>debe empezar con el prefijo {@code ODO-};</li>
     *   <li>después del prefijo debe tener exactamente cuatro dígitos.</li>
     * </ul>
     * Que el código no esté repetido lo verifica la capa DAO contra la base de datos.
     *
     * @return id entre 1 y 9999.
     */
    public static int leerCodigo(String texto) {
        if (texto == null || texto.isBlank()) {
            throw new IllegalArgumentException("El código de atención no puede estar vacío.");
        }
        String codigo = texto.trim();
        if (!codigo.startsWith(PREFIJO_CODIGO)) {
            throw new IllegalArgumentException("El código de atención debe empezar con " + PREFIJO_CODIGO
                    + " (por ejemplo, ODO-1024).");
        }
        if (!codigo.matches(PATRON_CODIGO)) {
            throw new IllegalArgumentException("Después de " + PREFIJO_CODIGO
                    + " el código debe tener exactamente cuatro dígitos (por ejemplo, ODO-1024).");
        }
        int valor = Integer.parseInt(codigo.substring(PREFIJO_CODIGO.length()));
        if (valor < ID_MINIMO || valor > ID_MAXIMO) {
            throw new IllegalArgumentException("El código de atención debe estar entre ODO-0001 y ODO-9999.");
        }
        return valor;
    }

    // ------------------------------------------------ reglas de formato (búsqueda)

    /**
     * Normaliza un código escrito por el usuario: quita espacios al inicio y al
     * final y lo pasa a mayúsculas ("  odo-1024 " -> "ODO-1024").
     *
     * @param texto texto ingresado; puede ser {@code null}.
     * @return el código normalizado, o una cadena vacía si {@code texto} es nulo.
     */
    public static String normalizarCodigo(String texto) {
        return texto == null ? "" : texto.trim().toUpperCase(Locale.ROOT);
    }

    /**
     * Indica si el texto es un código de atención completo y válido: {@code ODO-}
     * seguido de cuatro dígitos, con un número entre {@link #ID_MINIMO} y
     * {@link #ID_MAXIMO}. No consulta la base de datos: solo revisa el formato.
     *
     * @param texto texto ingresado; se normaliza con {@link #normalizarCodigo(String)}.
     * @return true si el código está completo y es válido.
     */
    public static boolean esCodigoCompleto(String texto) {
        String codigo = normalizarCodigo(texto);
        if (!codigo.matches(PATRON_CODIGO)) {
            return false;
        }
        int valor = Integer.parseInt(codigo.substring(PREFIJO_CODIGO.length()));
        return valor >= ID_MINIMO && valor <= ID_MAXIMO;
    }

    /**
     * Indica si el texto todavía puede completarse hasta formar un código válido,
     * para validar mientras el usuario escribe. Ejemplos válidos: {@code O},
     * {@code ODO}, {@code ODO-}, {@code ODO-102}. Inválidos: {@code X}, {@code ODA},
     * {@code ODO1}, {@code ODO-1A}, {@code ODO-12345}.
     * <p>
     * Un texto vacío se considera un inicio válido (aún no se ha escrito nada).
     *
     * @param texto texto ingresado; se normaliza con {@link #normalizarCodigo(String)}.
     * @return true si es un prefijo de algún código válido (máximo 8 caracteres).
     */
    public static boolean esInicioDeCodigoValido(String texto) {
        String codigo = normalizarCodigo(texto);
        int largoCompleto = PREFIJO_CODIGO.length() + 4;
        if (codigo.length() <= PREFIJO_CODIGO.length()) {
            // Todavía se está escribiendo el prefijo: "O", "OD", "ODO", "ODO-".
            return PREFIJO_CODIGO.startsWith(codigo);
        }
        if (codigo.length() == largoCompleto) {
            // Con 8 caracteres ya no se puede completar más: debe ser un código válido.
            return esCodigoCompleto(codigo);
        }
        return codigo.length() < largoCompleto
                && codigo.startsWith(PREFIJO_CODIGO)
                && codigo.substring(PREFIJO_CODIGO.length()).matches("\\d+");
    }

    public Paciente getPaciente() {
        return paciente;
    }

    /** @param paciente paciente al que pertenece la atención; no puede ser nulo. */
    public void setPaciente(Paciente paciente) {
        if (paciente == null) {
            throw new IllegalArgumentException("Debes seleccionar el paciente de la atención.");
        }
        this.paciente = paciente;
    }

    public LocalDate getFechaAtencion() {
        return fechaAtencion;
    }

    /** @param fechaAtencion fecha de la atención; no puede ser nula. */
    public void setFechaAtencion(LocalDate fechaAtencion) {
        if (fechaAtencion == null) {
            throw new IllegalArgumentException("Debes seleccionar la fecha de la atención.");
        }
        this.fechaAtencion = fechaAtencion;
    }

    public String getProfesional() {
        return profesional;
    }

    /** @param profesional nombre del profesional tratante; no puede ser nulo ni vacío. */
    public void setProfesional(String profesional) {
        if (profesional == null || profesional.isBlank()) {
            throw new IllegalArgumentException("El profesional tratante no puede estar vacío.");
        }
        this.profesional = profesional.trim();
    }

    public String getEstado() {
        return estado;
    }

    /** @param estado uno de los valores de {@link #ESTADOS}. */
    public void setEstado(String estado) {
        if (estado == null || estado.isBlank()) {
            throw new IllegalArgumentException("Debes seleccionar el estado de la atención.");
        }
        String normalizado = estado.trim();
        if (!ESTADOS.contains(normalizado)) {
            throw new IllegalArgumentException("El estado debe ser: " + String.join(", ", ESTADOS) + ".");
        }
        this.estado = normalizado;
    }

    /** @return true si la atención está cerrada y, por lo tanto, no ocupa cupo. */
    public boolean estaCerrada() {
        return ESTADO_CERRADA.equals(estado);
    }

    /** @return nombre del tipo de atención: "Limpieza / Profilaxis" o "Endodoncia / Restauración". */
    public abstract String getTipoAtencion();

    /**
     * Cupo del tipo de atención (regla R3): cuántas atenciones de este tipo pueden
     * estar <b>no cerradas</b> al mismo tiempo en la clínica. Cada subclase entrega
     * su propio máximo, así quien valida la regla no necesita preguntar por el tipo
     * concreto ({@code instanceof}).
     *
     * @return máximo de atenciones no cerradas permitidas para este tipo.
     */
    public abstract int getCapacidadMaximaNoCerradas();

    /**
     * Calcula la parte del costo que depende solo del tipo de atención.
     * Es {@code protected} porque es un detalle interno del cálculo.
     */
    protected abstract double calcularCostoBase();

    /**
     * Costo estimado de la atención: costo base del tipo más el recargo clínico.
     * El recargo lo entrega {@link #calcularRecargoClinico()} de la interfaz
     * {@link Arancelable}, implementada por cada subclase.
     *
     * @return costo estimado en pesos.
     */
    public double calcularCostoEstimado() {
        return calcularCostoBase() + calcularRecargoClinico();
    }
}
