package cl.duoc.sonrisaintegral.model;

import java.text.Normalizer;
import java.util.Locale;

/**
 * Paciente de la clínica odontológica.
 * <p>
 * Es la entidad relacionada con {@link Atencion}: un paciente puede tener
 * varias atenciones (relación 1:N). El RUT es su identificador único.
 * <p>
 * Los datos se validan en los métodos set: el RUT debe tener un formato válido,
 * los nombres y el apellido paterno son obligatorios, el apellido materno es
 * opcional y el teléfono debe tener exactamente 9 dígitos.
 */
public class Paciente {

    // RUT sin puntos, por ejemplo 12345678-9 o 9876543-K.
    private static final String PATRON_RUT = "\\d{7,8}-[\\dK]";
    // Parte inicial de un RUT que todavía puede completarse (se usa al buscar).
    private static final String PATRON_INICIO_RUT = "\\d{0,8}|\\d{7,8}-[\\dK]?";
    private static final String PATRON_TELEFONO = "\\d{9}";
    // Letras (incluye tildes, diéresis y ñ), espacios, apóstrofo y guion.
    private static final String PATRON_NOMBRE = "[\\p{L} '-]+";
    private static final int MAX_LARGO_NOMBRE = 50;
    // Búsqueda por nombre: mismas letras que PATRON_NOMBRE más marcas diacríticas
    // sueltas (\p{M}), por si el texto llega descompuesto (NFD).
    private static final String PATRON_BUSQUEDA_NOMBRE = "[\\p{L}\\p{M} '-]*";
    private static final int MAX_LARGO_BUSQUEDA_NOMBRE = 100;

    private String rut;
    private String nombres;
    private String apellidoPaterno;
    private String apellidoMaterno;
    private String telefono;

    /**
     * Crea un paciente con sus dos apellidos.
     *
     * @param apellidoMaterno opcional: si es nulo o vacío se guarda como {@code null}.
     */
    public Paciente(String rut, String nombres, String apellidoPaterno,
                    String apellidoMaterno, String telefono) {
        setRut(rut);
        setNombres(nombres);
        setApellidoPaterno(apellidoPaterno);
        setApellidoMaterno(apellidoMaterno);
        setTelefono(telefono);
    }

    /** Sobrecarga: crea un paciente sin apellido materno. */
    public Paciente(String rut, String nombres, String apellidoPaterno, String telefono) {
        this(rut, nombres, apellidoPaterno, null, telefono);
    }

    public String getRut() {
        return rut;
    }

    /**
     * @param rut RUT del paciente. Se aceptan puntos y se normaliza sin ellos.
     */
    public void setRut(String rut) {
        if (rut == null || rut.isBlank()) {
            throw new IllegalArgumentException("El RUT no puede estar vacío.");
        }
        String normalizado = normalizarRut(rut);
        if (!esRutCompleto(normalizado)) {
            throw new IllegalArgumentException("El RUT debe tener el formato 12345678-9.");
        }
        this.rut = normalizado;
    }

    // ------------------------------------------------ reglas de formato del RUT

    /**
     * Normaliza un RUT escrito por el usuario: quita espacios, puntos y pasa la K
     * a mayúscula ("12.345.678-k " -> "12345678-K").
     *
     * @param texto texto ingresado; puede ser {@code null}.
     * @return el RUT normalizado, o una cadena vacía si {@code texto} es nulo.
     */
    public static String normalizarRut(String texto) {
        if (texto == null) {
            return "";
        }
        return texto.trim().replace(".", "").replace(" ", "").toUpperCase(Locale.ROOT);
    }

    /**
     * Indica si el texto es un RUT completo con formato válido: 7 u 8 dígitos,
     * guion y dígito verificador (0-9 o K). No valida el dígito verificador
     * (módulo 11): solo el formato.
     *
     * @param texto texto ingresado; se normaliza con {@link #normalizarRut(String)}.
     * @return true si cumple el formato {@code 12345678-9}.
     */
    public static boolean esRutCompleto(String texto) {
        return normalizarRut(texto).matches(PATRON_RUT);
    }

    /**
     * Indica si el texto todavía puede completarse hasta formar un RUT válido,
     * para validar mientras el usuario escribe. Reglas: solo dígitos, a lo más
     * un guion, el guion solo después de 7 u 8 dígitos, como máximo un carácter
     * después del guion y la K solo como dígito verificador.
     * <p>
     * Válidos: {@code 1}, {@code 12.345}, {@code 12345678-}, {@code 9876543-k}.
     * Inválidos: {@code A1}, {@code 12-3}, {@code 123456789}, {@code 1234K}.
     * Un texto vacío se considera un inicio válido.
     *
     * @param texto texto ingresado; se normaliza con {@link #normalizarRut(String)}.
     * @return true si es un prefijo de algún RUT con formato válido.
     */
    public static boolean esInicioDeRutValido(String texto) {
        // Hasta 8 dígitos sin guion, o 7-8 dígitos + guion + (opcional) verificador.
        return normalizarRut(texto).matches(PATRON_INICIO_RUT);
    }

    public String getNombres() {
        return nombres;
    }

    /** @param nombres obligatorio; solo letras, espacios, apóstrofo y guion, máximo 50 caracteres. */
    public void setNombres(String nombres) {
        this.nombres = validarNombre(nombres, "Nombres");
    }

    public String getApellidoPaterno() {
        return apellidoPaterno;
    }

    /** @param apellidoPaterno obligatorio; mismas reglas que los nombres. */
    public void setApellidoPaterno(String apellidoPaterno) {
        this.apellidoPaterno = validarNombre(apellidoPaterno, "Apellido paterno");
    }

    /** @return el apellido materno, o {@code null} si no fue informado. */
    public String getApellidoMaterno() {
        return apellidoMaterno;
    }

    /** @param apellidoMaterno opcional; si viene informado, mismas reglas que los nombres. */
    public void setApellidoMaterno(String apellidoMaterno) {
        if (apellidoMaterno == null || apellidoMaterno.isBlank()) {
            this.apellidoMaterno = null;
            return;
        }
        this.apellidoMaterno = validarNombre(apellidoMaterno, "Apellido materno");
    }

    public String getTelefono() {
        return telefono;
    }

    /** @param telefono número de contacto de exactamente 9 dígitos. */
    public void setTelefono(String telefono) {
        if (telefono == null || telefono.isBlank()) {
            throw new IllegalArgumentException("El teléfono no puede estar vacío.");
        }
        String normalizado = telefono.trim();
        if (!normalizado.matches(PATRON_TELEFONO)) {
            throw new IllegalArgumentException("El teléfono debe tener exactamente 9 dígitos.");
        }
        this.telefono = normalizado;
    }

    /**
     * Método derivado (sin atributo propio): «Nombres ApellidoPaterno ApellidoMaterno».
     * Si no hay apellido materno no quedan espacios dobles ni al final.
     */
    public String getNombreCompleto() {
        String completo = nombres + " " + apellidoPaterno;
        return apellidoMaterno == null ? completo : completo + " " + apellidoMaterno;
    }

    // ------------------------------------------------ reglas de búsqueda por nombre

    /**
     * Normaliza un texto para comparar nombres sin importar mayúsculas, tildes ni
     * espacios: quita espacios al inicio y al final, pasa a minúsculas
     * ({@link Locale#ROOT}), elimina tildes y diacríticos y deja un solo espacio
     * entre palabras ("  María   GONZÁLEZ " -> "maria gonzalez", "Muñoz" -> "munoz").
     * <p>
     * Para quitar las tildes se descompone el texto en forma NFD: cada letra
     * acentuada se separa en la letra base más una marca combinante
     * ({@code á} = {@code a} + {@code ´}); luego se eliminan las marcas ({@code \p{M}}).
     *
     * @param texto texto a normalizar; puede ser {@code null}.
     * @return el texto normalizado, o una cadena vacía si {@code texto} es nulo.
     */
    public static String normalizarParaBusqueda(String texto) {
        if (texto == null) {
            return "";
        }
        String sinTildes = Normalizer.normalize(texto.trim().toLowerCase(Locale.ROOT), Normalizer.Form.NFD)
                .replaceAll("\\p{M}", "");
        return sinTildes.replaceAll("\\s+", " ");
    }

    /**
     * Indica si el texto es una búsqueda de nombre con formato válido: solo letras
     * (incluidas las acentuadas y la ñ), espacios, apóstrofo y guion, con un máximo
     * de 100 caracteres. Inválidos: {@code Mar1a}, {@code Pedro@}, {@code 12345}.
     * <p>
     * Un texto vacío se considera válido (aún no se ha escrito nada).
     *
     * @param texto texto ingresado; puede ser {@code null}.
     * @return true si el texto puede usarse para buscar por nombre.
     */
    public static boolean esBusquedaDeNombreValida(String texto) {
        if (texto == null) {
            return true;
        }
        String recortado = texto.trim();
        return recortado.length() <= MAX_LARGO_BUSQUEDA_NOMBRE
                && recortado.matches(PATRON_BUSQUEDA_NOMBRE);
    }

    /**
     * Indica si este paciente coincide con una búsqueda por nombre. La consulta se
     * normaliza con {@link #normalizarParaBusqueda(String)} y se divide en palabras:
     * el paciente coincide si <b>todas</b> las palabras aparecen en su nombre
     * completo normalizado, en cualquier orden y en cualquier posición
     * ("perez maria" y "ez" coinciden con «María González Pérez»).
     *
     * @param consulta texto buscado; si es nulo o vacío, coincide siempre.
     * @return true si el nombre completo contiene todas las palabras de la consulta.
     */
    public boolean coincideConNombre(String consulta) {
        String normalizada = normalizarParaBusqueda(consulta);
        if (normalizada.isEmpty()) {
            return true;
        }
        String nombre = normalizarParaBusqueda(getNombreCompleto());
        for (String palabra : normalizada.split(" ")) {
            if (!nombre.contains(palabra)) {
                return false;
            }
        }
        return true;
    }

    /**
     * Valida un nombre o apellido y lo devuelve sin espacios sobrantes.
     *
     * @param campo nombre del campo para el mensaje de error, por ejemplo "Nombres".
     */
    private static String validarNombre(String valor, String campo) {
        if (valor == null || valor.isBlank()) {
            throw new IllegalArgumentException("El campo " + campo + " es obligatorio.");
        }
        // Se recorta y se dejan espacios simples entre palabras.
        String normalizado = valor.trim().replaceAll("\\s+", " ");
        if (normalizado.length() > MAX_LARGO_NOMBRE) {
            throw new IllegalArgumentException("El campo " + campo + " no puede superar los "
                    + MAX_LARGO_NOMBRE + " caracteres.");
        }
        if (!normalizado.matches(PATRON_NOMBRE)) {
            throw new IllegalArgumentException("El campo " + campo + " solo puede contener letras, espacios, "
                    + "apóstrofo (') y guion (-). Quita números u otros símbolos.");
        }
        return normalizado;
    }

    /** Se usa en el ComboBox de pacientes: "RUT — ApellidoPaterno ApellidoMaterno, Nombres". */
    @Override
    public String toString() {
        String apellidos = apellidoMaterno == null
                ? apellidoPaterno
                : apellidoPaterno + " " + apellidoMaterno;
        return rut + " — " + apellidos + ", " + nombres;
    }
}
