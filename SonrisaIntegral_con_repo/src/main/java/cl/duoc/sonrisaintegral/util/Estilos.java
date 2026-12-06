package cl.duoc.sonrisaintegral.util;

import javafx.collections.ObservableList;
import javafx.scene.Scene;
import javafx.scene.control.DialogPane;

import java.net.URL;

/**
 * Aplica la hoja de estilos propia de la aplicación ({@code estilos.css}) a las
 * vistas (requisito RF7).
 * <p>
 * Ofrece el método {@code aplicar} <b>sobrecargado</b>: una versión recibe una
 * {@link Scene} (ventana principal y ventana de paciente) y otra un
 * {@link DialogPane} (diálogos {@code Alert}, cuya escena crea JavaFX).
 * <p>
 * Es una clase utilitaria: no se instancia.
 */
public final class Estilos {

    /** Ruta de la hoja de estilos dentro de los recursos (classpath). */
    public static final String RUTA_HOJA = "/cl/duoc/sonrisaintegral/css/estilos.css";

    private Estilos() {
        // Clase utilitaria: solo métodos estáticos.
    }

    /**
     * Agrega la hoja de estilos a una escena. Si ya estaba agregada, no la duplica.
     *
     * @param escena escena de una ventana de la aplicación.
     * @throws IllegalStateException si no se encuentra el archivo {@link #RUTA_HOJA}.
     */
    public static void aplicar(Scene escena) {
        agregarSinDuplicar(escena.getStylesheets());
    }

    /**
     * Agrega la hoja de estilos al panel de un diálogo ({@code alerta.getDialogPane()}).
     * Si ya estaba agregada, no la duplica.
     *
     * @param panel panel del diálogo.
     * @throws IllegalStateException si no se encuentra el archivo {@link #RUTA_HOJA}.
     */
    public static void aplicar(DialogPane panel) {
        agregarSinDuplicar(panel.getStylesheets());
    }

    private static void agregarSinDuplicar(ObservableList<String> hojas) {
        String hoja = urlHoja();
        if (!hojas.contains(hoja)) {
            hojas.add(hoja);
        }
    }

    /** @return la URL de la hoja en formato texto, como la espera {@code getStylesheets()}. */
    private static String urlHoja() {
        URL url = Estilos.class.getResource(RUTA_HOJA);
        if (url == null) {
            throw new IllegalStateException("No se encontró la hoja de estilos en el classpath: " + RUTA_HOJA);
        }
        return url.toExternalForm();
    }
}
