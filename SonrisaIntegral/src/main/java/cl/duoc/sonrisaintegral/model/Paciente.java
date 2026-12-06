package cl.duoc.sonrisaintegral.model;

import java.util.Locale;

/**
 * Paciente de la clínica odontológica.
 * <p>
 * Es la entidad relacionada con {@link Atencion}: un paciente puede tener
 * varias atenciones (relación 1:N). El RUT es su identificador único.
 * <p>
 * Los datos se validan en los métodos set: el RUT no puede estar vacío y debe
 * tener un formato válido, el nombre no puede estar vacío y el teléfono debe
 * tener exactamente 9 dígitos.
 */
public class Paciente {

    // RUT sin puntos, por ejemplo 12345678-9 o 9876543-K.
    private static final String PATRON_RUT = "\\d{7,8}-[\\dK]";
    private static final String PATRON_TELEFONO = "\\d{9}";

    private String rut;
    private String nombreCompleto;
    private String telefono;

    public Paciente(String rut, String nombreCompleto, String telefono) {
        setRut(rut);
        setNombreCompleto(nombreCompleto);
        setTelefono(telefono);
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
        String normalizado = rut.trim().replace(".", "").replace(" ", "").toUpperCase(Locale.ROOT);
        if (!normalizado.matches(PATRON_RUT)) {
            throw new IllegalArgumentException("El RUT debe tener el formato 12345678-9.");
        }
        this.rut = normalizado;
    }

    public String getNombreCompleto() {
        return nombreCompleto;
    }

    /** @param nombreCompleto nombre del paciente; no puede ser nulo ni vacío. */
    public void setNombreCompleto(String nombreCompleto) {
        if (nombreCompleto == null || nombreCompleto.isBlank()) {
            throw new IllegalArgumentException("El nombre completo no puede estar vacío.");
        }
        this.nombreCompleto = nombreCompleto.trim();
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

    /** Se usa en el ComboBox de pacientes: "RUT — Nombre completo". */
    @Override
    public String toString() {
        return rut + " — " + nombreCompleto;
    }
}
