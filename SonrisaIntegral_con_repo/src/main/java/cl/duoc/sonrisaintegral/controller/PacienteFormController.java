package cl.duoc.sonrisaintegral.controller;

import cl.duoc.sonrisaintegral.model.Paciente;
import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.TextField;
import javafx.stage.Stage;

import java.util.Optional;

/**
 * Controlador de la vista secundaria paciente-view.fxml.
 * <p>
 * Solo valida los datos (a través del modelo {@link Paciente}) y los devuelve a
 * quien abrió la ventana mediante {@link #getResultado()}. No accede a la base
 * de datos ni al DAO: guardar el paciente es responsabilidad de {@link MainController}.
 */
public class PacienteFormController {

    @FXML private TextField txtRut;
    @FXML private TextField txtNombres;
    @FXML private TextField txtApellidoPaterno;
    @FXML private TextField txtApellidoMaterno;
    @FXML private TextField txtTelefono;
    @FXML private Label lblError;
    @FXML private Button btnGuardar;
    @FXML private Button btnCancelar;

    /** Paciente válido construido al guardar; queda null si se canceló o se cerró con la X. */
    private Paciente resultado;

    /** Clase CSS (estilos.css) que da a lblError los colores de error. */
    private static final String CLASE_ERROR = "mensaje-error";

    @FXML
    private void initialize() {
        // lblError solo muestra el recuadro de error cuando tiene texto.
        lblError.textProperty().addListener((obs, anterior, actual) -> {
            lblError.getStyleClass().remove(CLASE_ERROR);
            if (actual != null && !actual.isEmpty()) {
                lblError.getStyleClass().add(CLASE_ERROR);
            }
        });
    }

    @FXML
    private void onGuardar() {
        try {
            resultado = new Paciente(
                    txtRut.getText(),
                    txtNombres.getText(),
                    txtApellidoPaterno.getText(),
                    txtApellidoMaterno.getText(),
                    txtTelefono.getText());
        } catch (IllegalArgumentException e) {
            // Datos inválidos: se informa aquí y la ventana sigue abierta para corregir.
            lblError.setText(e.getMessage());
            return;
        }
        cerrar();
    }

    @FXML
    private void onCancelar() {
        resultado = null;
        cerrar();
    }

    /**
     * @return el paciente ingresado, o un Optional vacío si el usuario canceló
     *         o cerró la ventana sin guardar.
     */
    public Optional<Paciente> getResultado() {
        return Optional.ofNullable(resultado);
    }

    private void cerrar() {
        Stage ventana = (Stage) btnGuardar.getScene().getWindow();
        ventana.close();
    }
}
