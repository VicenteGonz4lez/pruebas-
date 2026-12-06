package cl.duoc.sonrisaintegral.conexion;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;

/**
 * Reúne los datos de conexión a MySQL y entrega conexiones abiertas.
 * Ninguna otra clase debe contener estos datos.
 */
public class ConexionBD {

    // Datos de conexión del laboratorio. Ajústalos si tu MySQL usa otro puerto,
    // otro usuario o una clave distinta.
    private static final String URL = "jdbc:mysql://localhost:3306/sonrisaintegral";
    private static final String USUARIO = "root";
    private static final String CLAVE = "";

    private ConexionBD() {
        // Clase de utilidad: no se instancia.
    }

    /**
     * @return una conexión abierta a la base de datos. Quien la utiliza debe cerrarla.
     * @throws SQLException si no es posible conectarse.
     */
    public static Connection getConnection() throws SQLException {
        return DriverManager.getConnection(URL, USUARIO, CLAVE);
    }
}
