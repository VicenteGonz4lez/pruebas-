package cl.duoc.sonrisaintegral.controller;

import cl.duoc.sonrisaintegral.dao.AtencionDAO;
import cl.duoc.sonrisaintegral.dao.AtencionJdbcDAO;
import cl.duoc.sonrisaintegral.dao.PersistenciaException;
import cl.duoc.sonrisaintegral.model.Atencion;
import cl.duoc.sonrisaintegral.model.EndodonciaRestauracion;
import cl.duoc.sonrisaintegral.model.LimpiezaProfilaxis;
import cl.duoc.sonrisaintegral.model.Paciente;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.control.CheckBox;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.time.format.ResolverStyle;
import java.util.Locale;

/**
 * Controlador de la ventana principal: formulario, tabla y área de mensajes.
 * <p>
 * Accede a los datos únicamente a través de la interfaz {@link AtencionDAO}.
 * No contiene SQL ni datos de conexión: esa responsabilidad está en la capa DAO
 * y en {@code ConexionBD}.
 */
public class MainController {

    // Se asigna la implementación JDBC de AtencionDAO.
    private final AtencionDAO dao = new AtencionJdbcDAO();

    private static final Locale LOCALE_CL = Locale.forLanguageTag("es-CL");
    private static final DateTimeFormatter FORMATO_FECHA =
            DateTimeFormatter.ofPattern("dd-MM-uuuu").withResolverStyle(ResolverStyle.STRICT);

    @FXML private ComboBox<Paciente> cbPaciente;
    @FXML private ComboBox<String> cbTipo;
    @FXML private TextField txtFecha;
    @FXML private TextField txtProfesional;
    @FXML private ComboBox<String> cbEstado;

    @FXML private TextField txtRutPaciente;
    @FXML private TextField txtNombrePaciente;
    @FXML private TextField txtTelefonoPaciente;

    @FXML private TextField txtCuadrantes;
    @FXML private CheckBox chkFluor;
    @FXML private TextField txtConductos;
    @FXML private CheckBox chkRadiografia;

    @FXML private Button btnRegistrar;
    @FXML private Button btnCancelar;

    @FXML private TableView<Atencion> tabla;
    @FXML private TableColumn<Atencion, String> colCodigo;
    @FXML private TableColumn<Atencion, String> colPaciente;
    @FXML private TableColumn<Atencion, String> colTipo;
    @FXML private TableColumn<Atencion, String> colFecha;
    @FXML private TableColumn<Atencion, String> colProfesional;
    @FXML private TableColumn<Atencion, String> colEstado;
    @FXML private TableColumn<Atencion, String> colCosto;

    @FXML private Label lblMensaje;

    /** Atención que se está editando; null cuando el formulario registra una nueva. */
    private Atencion atencionEnEdicion;

    @FXML
    private void initialize() {
        cbTipo.setItems(FXCollections.observableArrayList(
                LimpiezaProfilaxis.TIPO, EndodonciaRestauracion.TIPO));
        cbTipo.valueProperty().addListener((obs, anterior, actual) -> actualizarCamposPorTipo());
        cbEstado.setItems(FXCollections.observableArrayList(Atencion.ESTADOS));

        colCodigo.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getCodigo()));
        colPaciente.setCellValueFactory(c ->
                new SimpleStringProperty(c.getValue().getPaciente().getNombreCompleto()));
        colTipo.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getTipoAtencion()));
        colFecha.setCellValueFactory(c ->
                new SimpleStringProperty(c.getValue().getFechaAtencion().format(FORMATO_FECHA)));
        colProfesional.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getProfesional()));
        colEstado.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getEstado()));
        // Llamada polimórfica: cada subclase calcula su propio costo estimado.
        colCosto.setCellValueFactory(c ->
                new SimpleStringProperty(formatearCosto(c.getValue().calcularCostoEstimado())));
        tabla.setPlaceholder(new Label("No hay atenciones para mostrar."));

        cargarPacientes();
        cargarTabla();
        limpiarFormulario();
    }

    // ---------------------------------------------------------------- acciones

    @FXML
    private void onRegistrarPaciente() {
        try {
            Paciente paciente = new Paciente(
                    txtRutPaciente.getText(),
                    txtNombrePaciente.getText(),
                    txtTelefonoPaciente.getText());

            dao.insertarPaciente(paciente);
            cargarPacientes();
            seleccionarPaciente(paciente.getRut());
            limpiarCamposPaciente();
            mostrarExito("Paciente " + paciente.getNombreCompleto() + " registrado correctamente.");
        } catch (IllegalArgumentException e) {
            mostrarError(e.getMessage());
        } catch (PersistenciaException e) {
            mostrarError(e.getMessage());
        }
    }

    @FXML
    private void onRegistrar() {
        Atencion atencion;
        try {
            atencion = crearAtencionDesdeFormulario();
        } catch (IllegalArgumentException e) {
            mostrarError(e.getMessage());
            return;
        }

        try {
            if (atencionEnEdicion == null) {
                dao.insertar(atencion);
                cargarTabla();
                limpiarFormulario();
                mostrarExito("Atención (" + atencion.getTipoAtencion() + ") registrada correctamente. "
                        + detalleCosto(atencion));
            } else {
                dao.actualizar(atencionEnEdicion.getId(), atencion);
                cargarTabla();
                limpiarFormulario();
                mostrarExito(describir(atencion) + " actualizada correctamente. "
                        + detalleCosto(atencion));
            }
        } catch (PersistenciaException e) {
            mostrarError(e.getMessage());
        }
    }

    @FXML
    private void onEditar() {
        Atencion seleccionada = tabla.getSelectionModel().getSelectedItem();
        if (seleccionada == null) {
            mostrarError("Selecciona una atención de la tabla para editar.");
            return;
        }

        atencionEnEdicion = seleccionada;
        seleccionarPaciente(seleccionada.getPaciente().getRut());
        cbTipo.setValue(seleccionada.getTipoAtencion());
        cbTipo.setDisable(true); // Un objeto no cambia de clase: el tipo queda fijo.
        txtFecha.setText(seleccionada.getFechaAtencion().format(FORMATO_FECHA));
        txtProfesional.setText(seleccionada.getProfesional());
        cbEstado.setValue(seleccionada.getEstado());

        if (seleccionada instanceof LimpiezaProfilaxis limpieza) {
            txtCuadrantes.setText(String.valueOf(limpieza.getCantidadCuadrantes()));
            chkFluor.setSelected(limpieza.isAplicaFluor());
        } else if (seleccionada instanceof EndodonciaRestauracion endodoncia) {
            txtConductos.setText(String.valueOf(endodoncia.getCantidadConductos()));
            chkRadiografia.setSelected(endodoncia.isRequiereRadiografia());
        }

        actualizarCamposPorTipo();
        btnRegistrar.setText("Guardar cambios");
        btnCancelar.setDisable(false);
        txtProfesional.requestFocus();
        mostrarInfo("Editando " + describir(seleccionada)
                + ". Modifica los datos y presiona Guardar cambios.");
    }

    @FXML
    private void onCancelar() {
        limpiarFormulario();
        mostrarInfo("Edición cancelada.");
    }

    @FXML
    private void onEliminar() {
        Atencion seleccionada = tabla.getSelectionModel().getSelectedItem();
        if (seleccionada == null) {
            mostrarError("Selecciona una atención de la tabla para eliminar.");
            return;
        }
        try {
            dao.eliminar(seleccionada.getId());
            if (atencionEnEdicion != null
                    && atencionEnEdicion.getId() == seleccionada.getId()) {
                limpiarFormulario();
            }
            cargarTabla();
            mostrarExito(describir(seleccionada) + " eliminada correctamente.");
        } catch (PersistenciaException e) {
            mostrarError(e.getMessage());
        }
    }

    // ---------------------------------------------------------------- apoyo

    /** Vuelve a leer todas las atenciones desde MySQL y las muestra en la tabla. */
    private void cargarTabla() {
        try {
            tabla.setItems(FXCollections.observableArrayList(dao.obtenerTodas()));
        } catch (PersistenciaException e) {
            tabla.getItems().clear();
            mostrarError("Error al leer la información: " + e.getMessage());
        }
    }

    /** Vuelve a leer los pacientes y los deja disponibles en el ComboBox. */
    private void cargarPacientes() {
        try {
            cbPaciente.setItems(FXCollections.observableArrayList(dao.obtenerPacientes()));
        } catch (PersistenciaException e) {
            cbPaciente.setItems(FXCollections.observableArrayList());
            mostrarError("Error al leer los pacientes: " + e.getMessage());
        }
    }

    private void seleccionarPaciente(String rut) {
        for (Paciente paciente : cbPaciente.getItems()) {
            if (paciente.getRut().equals(rut)) {
                cbPaciente.setValue(paciente);
                return;
            }
        }
        cbPaciente.setValue(null);
    }

    private void limpiarCamposPaciente() {
        txtRutPaciente.clear();
        txtNombrePaciente.clear();
        txtTelefonoPaciente.clear();
    }

    /**
     * Construye la subclase correcta a partir del formulario.
     * El controlador solo valida lo que el modelo no puede validar (opciones
     * elegidas y números); los rangos y formatos los revisan los constructores.
     */
    private Atencion crearAtencionDesdeFormulario() {
        Paciente paciente = cbPaciente.getValue();
        if (paciente == null) {
            throw new IllegalArgumentException("Selecciona el paciente de la atención.");
        }
        String tipo = cbTipo.getValue();
        if (tipo == null) {
            throw new IllegalArgumentException("Selecciona el tipo de atención.");
        }
        // Al registrar, el id lo genera la base de datos (AUTO_INCREMENT);
        // al editar, se conserva el id interno de la atención seleccionada.
        int id = atencionEnEdicion == null
                ? Atencion.ID_SIN_ASIGNAR
                : atencionEnEdicion.getId();
        LocalDate fecha = leerFecha(txtFecha.getText());
        String estado = cbEstado.getValue();
        if (estado == null) {
            throw new IllegalArgumentException("Debes seleccionar el estado de la atención.");
        }

        if (LimpiezaProfilaxis.TIPO.equals(tipo)) {
            int cuadrantes = leerEntero(txtCuadrantes.getText(),
                    "La cantidad de cuadrantes debe ser un número entero entre 1 y 4.");
            return new LimpiezaProfilaxis(
                    id,
                    paciente,
                    fecha,
                    txtProfesional.getText(),
                    estado,
                    cuadrantes,
                    chkFluor.isSelected());
        }

        int conductos = leerEntero(txtConductos.getText(),
                "La cantidad de conductos debe ser un número entero entre 1 y 6.");
        return new EndodonciaRestauracion(
                id,
                paciente,
                fecha,
                txtProfesional.getText(),
                estado,
                conductos,
                chkRadiografia.isSelected());
    }

    private int leerEntero(String texto, String mensajeError) {
        try {
            return Integer.parseInt(texto.trim());
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException(mensajeError);
        }
    }

    private LocalDate leerFecha(String texto) {
        try {
            return LocalDate.parse(texto.trim(), FORMATO_FECHA);
        } catch (DateTimeParseException e) {
            throw new IllegalArgumentException("La fecha debe tener el formato dd-mm-aaaa.");
        }
    }

    /** Habilita solo los campos propios del tipo de atención elegido. */
    private void actualizarCamposPorTipo() {
        boolean esLimpieza = LimpiezaProfilaxis.TIPO.equals(cbTipo.getValue());
        boolean esEndodoncia = EndodonciaRestauracion.TIPO.equals(cbTipo.getValue());
        txtCuadrantes.setDisable(!esLimpieza);
        chkFluor.setDisable(!esLimpieza);
        txtConductos.setDisable(!esEndodoncia);
        chkRadiografia.setDisable(!esEndodoncia);
    }

    private void limpiarFormulario() {
        atencionEnEdicion = null;
        cbPaciente.setValue(null);
        cbTipo.setDisable(false);
        cbTipo.setValue(null);
        txtFecha.clear();
        txtProfesional.clear();
        cbEstado.setValue(null);
        txtCuadrantes.clear();
        chkFluor.setSelected(false);
        txtConductos.clear();
        chkRadiografia.setSelected(false);
        btnRegistrar.setText("Registrar");
        btnCancelar.setDisable(true);
        actualizarCamposPorTipo();
        tabla.getSelectionModel().clearSelection();
    }

    private String describir(Atencion atencion) {
        return "Atención " + atencion.getCodigo() + " (" + atencion.getTipoAtencion() + ")";
    }

    private String detalleCosto(Atencion atencion) {
        return "Costo estimado: " + formatearCosto(atencion.calcularCostoEstimado())
                + ". " + atencion.getDetalleRecargo() + ".";
    }

    private String formatearCosto(double costo) {
        return String.format(LOCALE_CL, "$%,.0f", costo);
    }

    private void mostrarExito(String mensaje) {
        mostrarMensaje(mensaje, "#eef5ec", "#a9cfa1", "#1e4620");
    }

    private void mostrarInfo(String mensaje) {
        mostrarMensaje(mensaje, "#eef3f8", "#a8c1d9", "#1f3a56");
    }

    private void mostrarError(String mensaje) {
        mostrarMensaje(mensaje, "#fbeeee", "#e0a3a3", "#8a1f1f");
    }

    private void mostrarMensaje(String mensaje, String fondo, String borde, String texto) {
        lblMensaje.setStyle("-fx-padding: 8 10 8 10; -fx-background-color: " + fondo
                + "; -fx-border-color: " + borde + "; -fx-text-fill: " + texto + ";");
        lblMensaje.setText(mensaje);
    }
}
