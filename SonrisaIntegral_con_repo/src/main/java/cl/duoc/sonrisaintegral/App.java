package cl.duoc.sonrisaintegral;

import cl.duoc.sonrisaintegral.controller.MainController;
import cl.duoc.sonrisaintegral.dao.AtencionDAO;
import cl.duoc.sonrisaintegral.dao.AtencionJdbcDAO;
import cl.duoc.sonrisaintegral.repository.AtencionRepository;
import cl.duoc.sonrisaintegral.util.Estilos;
import javafx.application.Application;
import javafx.fxml.FXMLLoader;
import javafx.scene.Scene;
import javafx.stage.Stage;

/**
 * Arma las dependencias de la aplicación y carga la ventana principal definida
 * en main-view.fxml.
 * <p>
 * Es el único lugar fuera del paquete {@code dao} que conoce la implementación
 * concreta {@link AtencionJdbcDAO}: la crea, la inyecta en el
 * {@link AtencionRepository} y este, a su vez, se inyecta en el {@link MainController}.
 */
public class App extends Application {

    @Override
    public void start(Stage stage) throws Exception {
        // Inyección de dependencias: se elige aquí la implementación del contrato AtencionDAO.
        AtencionDAO dao = new AtencionJdbcDAO();
        AtencionRepository repositorio = new AtencionRepository(dao);

        FXMLLoader loader = new FXMLLoader(App.class.getResource("view/main-view.fxml"));
        // Se usa una controller factory porque FXMLLoader.load() crea el controlador
        // y llama a su initialize() durante la misma carga. Un setter llamado después
        // de load() llegaría tarde: initialize() ya habría usado el repositorio (nulo).
        // Con la factory, el controlador recibe el repositorio en su constructor,
        // antes de que se ejecute initialize().
        loader.setControllerFactory(tipo -> {
            if (tipo == MainController.class) {
                return new MainController(repositorio);
            }
            throw new IllegalStateException("main-view.fxml solo admite MainController como controlador, "
                    + "pero se pidió " + tipo.getName() + ".");
        });

        Scene scene = new Scene(loader.load());
        Estilos.aplicar(scene); // hoja de estilos propia de la aplicación (RF7)
        stage.setTitle("Sonrisa Integral — Atenciones odontológicas");
        stage.setScene(scene);
        stage.show();
    }
}
