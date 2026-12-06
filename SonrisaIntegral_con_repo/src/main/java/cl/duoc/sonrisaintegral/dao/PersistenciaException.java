package cl.duoc.sonrisaintegral.dao;

/**
 * Error de almacenamiento. Su mensaje se muestra en el área de mensajes de la ventana.
 * <p>
 * Es una excepción <b>checked</b>: quien llama a un método del DAO está obligado
 * a manejarla, porque una operación de base de datos siempre puede fallar.
 */
public class PersistenciaException extends Exception {

    private static final long serialVersionUID = 1L;

    public PersistenciaException(String mensaje) {
        super(mensaje);
    }

    public PersistenciaException(String mensaje, Throwable causa) {
        super(mensaje, causa);
    }
}
