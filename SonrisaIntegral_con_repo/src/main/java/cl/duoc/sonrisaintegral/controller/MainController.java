package cl.duoc.sonrisaintegral.controller;

import cl.duoc.sonrisaintegral.App;
import cl.duoc.sonrisaintegral.dao.PersistenciaException;
import cl.duoc.sonrisaintegral.model.Atencion;
import cl.duoc.sonrisaintegral.model.EndodonciaRestauracion;
import cl.duoc.sonrisaintegral.model.LimpiezaProfilaxis;
import cl.duoc.sonrisaintegral.model.Paciente;
import cl.duoc.sonrisaintegral.repository.AtencionRepository;
import cl.duoc.sonrisaintegral.util.Estilos;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.collections.ListChangeListener;
import javafx.collections.transformation.FilteredList;
import javafx.collections.transformation.SortedList;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonBar;
import javafx.scene.control.ButtonType;
import javafx.scene.control.CheckBox;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableRow;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.scene.input.KeyCode;
import javafx.scene.input.KeyEvent;
import javafx.stage.Modality;
import javafx.stage.Stage;

import java.io.IOException;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.time.format.ResolverStyle;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.Optional;

/**
 * Controlador de la ventana principal: formulario, tabla y área de mensajes.
 * <p>
 * Accede a los datos únicamente a través de {@link AtencionRepository}, que recibe
 * en el constructor. No conoce el DAO, no contiene SQL ni datos de conexión: esa
 * responsabilidad está en el repositorio, la capa DAO y {@code ConexionBD}.
 * La tabla y el ComboBox de pacientes muestran directamente las colecciones del
 * repositorio, así que se actualizan solos después de cada operación.
 */
public class MainController {

    /** Único punto de acceso a los datos; lo inyecta {@code App}. */
    private final AtencionRepository repositorio;

    private static final Locale LOCALE_CL = Locale.forLanguageTag("es-CL");
    private static final DateTimeFormatter FORMATO_FECHA =
            DateTimeFormatter.ofPattern("dd-MM-uuuu").withResolverStyle(ResolverStyle.STRICT);

    @FXML private ComboBox<Paciente> cbPaciente;
    @FXML private ComboBox<String> cbTipo;
    @FXML private TextField txtFecha;
    @FXML private TextField txtProfesional;
    @FXML private ComboBox<String> cbEstado;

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

    @FXML private TextField txtBuscarCodigo;
    @FXML private TextField txtBuscarNombre;
    @FXML private Label lblBusqueda;

    /** Atención que se está editando; null cuando el formulario registra una nueva. */
    private Atencion atencionEnEdicion;

    /** Vista filtrada de las atenciones del repositorio según los criterios de búsqueda. */
    private FilteredList<Atencion> atencionesFiltradas;

    private static final String MSG_CODIGO_INVALIDO =
            "Código no válido: debe comenzar con ODO- seguido de 4 dígitos (ej.: ODO-1024).";
    private static final String MSG_NOMBRE_INVALIDO =
            "Nombre no válido: usa solo letras y espacios (sin números ni símbolos).";

    private final Label placeholderSinDatos = new Label("No hay atenciones para mostrar.");
    private final Label placeholderSinResultados = new Label("Sin resultados para la búsqueda.");

    /**
     * Tipos de mensaje de los Label. Cada uno guarda el nombre de su clase CSS de
     * estilos.css; los colores están solo en la hoja de estilos.
     */
    private enum TipoMensaje {
        EXITO("mensaje-exito"),
        INFO("mensaje-info"),
        ERROR("mensaje-error");

        private final String claseCss;

        TipoMensaje(String claseCss) {
            this.claseCss = claseCss;
        }
    }

    /** Clases CSS de tipo de mensaje; un Label tiene a lo más una de ellas. */
    private static final List<String> CLASES_MENSAJE =
            Arrays.stream(TipoMensaje.values()).map(tipo -> tipo.claseCss).toList();

    /** Clases CSS que colorean cada fila de la tabla según el estado de la atención. */
    private static final String CLASE_AGENDADA = "estado-agendada";
    private static final String CLASE_EN_ATENCION = "estado-en-atencion";
    private static final String CLASE_ALTA_CLINICA = "estado-alta-clinica";
    private static final String CLASE_CERRADA = "estado-cerrada";
    private static final List<String> CLASES_ESTADO =
            List.of(CLASE_AGENDADA, CLASE_EN_ATENCION, CLASE_ALTA_CLINICA, CLASE_CERRADA);

    /**
     * @param repositorio repositorio de atenciones y pacientes; no puede ser nulo.
     */
    public MainController(AtencionRepository repositorio) {
        if (repositorio == null) {
            throw new IllegalArgumentException("MainController necesita un AtencionRepository.");
        }
        this.repositorio = repositorio;
    }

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
        tabla.setPlaceholder(placeholderSinDatos);

        // Cada fila lleva la clase CSS de su estado (color de fondo y franja lateral).
        // Las filas se reutilizan al desplazarse, por eso primero se quitan las clases anteriores.
        tabla.setRowFactory(t -> new TableRow<>() {
            @Override
            protected void updateItem(Atencion atencion, boolean vacia) {
                super.updateItem(atencion, vacia);
                getStyleClass().removeAll(CLASES_ESTADO);
                if (!vacia && atencion != null) {
                    getStyleClass().add(claseEstado(atencion.getEstado()));
                }
            }
        });

        // Lista fuente -> FilteredList (búsqueda) -> SortedList (orden por columna) -> tabla.
        // La tabla recibe su lista una sola vez; después solo cambian la fuente y el predicado.
        atencionesFiltradas = new FilteredList<>(repositorio.getAtenciones());
        SortedList<Atencion> atencionesOrdenadas = new SortedList<>(atencionesFiltradas);
        atencionesOrdenadas.comparatorProperty().bind(tabla.comparatorProperty());
        tabla.setItems(atencionesOrdenadas);

        // Búsqueda en tiempo real: cada cambio de texto vuelve a aplicar el filtro.
        txtBuscarCodigo.textProperty().addListener((obs, anterior, actual) -> aplicarFiltro());
        txtBuscarNombre.textProperty().addListener((obs, anterior, actual) -> aplicarFiltro());
        txtBuscarCodigo.addEventHandler(KeyEvent.KEY_PRESSED, this::limpiarBusquedaConEscape);
        txtBuscarNombre.addEventHandler(KeyEvent.KEY_PRESSED, this::limpiarBusquedaConEscape);

        // El ComboBox muestra la colección del repositorio: se asigna una sola vez.
        cbPaciente.setItems(repositorio.getPacientes());

        // Cualquier cambio en las colecciones (agregar, editar, eliminar, nuevo paciente)
        // vuelve a aplicar el filtro para recalcular el mensaje de búsqueda.
        repositorio.getAtenciones().addListener((ListChangeListener<Atencion>) cambio -> aplicarFiltro());
        repositorio.getPacientes().addListener((ListChangeListener<Paciente>) cambio -> aplicarFiltro());

        try {
            repositorio.cargar();
        } catch (PersistenciaException e) {
            // La ventana igual se abre, con la tabla y el ComboBox vacíos.
            mostrarError("Error al leer la información: " + e.getMessage());
        }
        aplicarFiltro();
        limpiarFormulario();
    }

    // ---------------------------------------------------------------- acciones

    /**
     * Abre la vista secundaria modal para registrar un paciente. Esa ventana solo
     * valida y devuelve el Paciente; aquí se guarda con el DAO.
     */
    @FXML
    private void onRegistrarPaciente() {
        FXMLLoader loader = new FXMLLoader(App.class.getResource("view/paciente-view.fxml"));
        Parent raiz;
        try {
            raiz = loader.load();
        } catch (IOException e) {
            mostrarError("No fue posible abrir la ventana de registro de pacientes "
                    + "(paciente-view.fxml): " + e.getMessage());
            return;
        }
        PacienteFormController formulario = loader.getController();

        Stage ventana = new Stage();
        ventana.setTitle("Registrar paciente");
        ventana.initOwner(tabla.getScene().getWindow());
        ventana.initModality(Modality.WINDOW_MODAL);
        ventana.setResizable(false);
        Scene escena = new Scene(raiz);
        Estilos.aplicar(escena); // la ventana secundaria usa la misma hoja de estilos
        ventana.setScene(escena);
        ventana.showAndWait(); // Bloquea hasta que la ventana secundaria se cierra.

        Optional<Paciente> resultado = formulario.getResultado();
        if (resultado.isEmpty()) {
            mostrarInfo("Registro de paciente cancelado.");
            return;
        }

        Paciente paciente = resultado.get();
        try {
            repositorio.agregarPaciente(paciente); // el ComboBox se actualiza solo
            seleccionarPaciente(paciente.getRut());
            mostrarExito("Paciente " + paciente.getNombreCompleto() + " registrado correctamente.");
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
                repositorio.agregar(atencion);
                limpiarFormulario();
                mostrarExito("Atención (" + atencion.getTipoAtencion() + ") registrada correctamente. "
                        + detalleCosto(atencion));
            } else {
                repositorio.actualizar(atencion);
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
        if (!confirmarEliminacion(seleccionada)) {
            mostrarInfo("Eliminación cancelada.");
            return;
        }
        try {
            repositorio.eliminar(seleccionada);
            if (atencionEnEdicion != null
                    && atencionEnEdicion.getId() == seleccionada.getId()) {
                limpiarFormulario();
            }
            mostrarExito(describir(seleccionada) + " eliminada correctamente.");
        } catch (PersistenciaException e) {
            mostrarError(e.getMessage());
        }
    }

    // ---------------------------------------------------------------- apoyo

    /**
     * Muestra un diálogo modal que identifica la atención y pide confirmar su eliminación.
     * «Cancelar» queda como botón por defecto para que Enter no elimine por accidente.
     *
     * @return true solo si el usuario pulsó «Eliminar»; false si canceló o cerró la ventana.
     */
    private boolean confirmarEliminacion(Atencion atencion) {
        ButtonType btnEliminar = new ButtonType("Eliminar", ButtonBar.ButtonData.OK_DONE);
        ButtonType btnCancelarDialogo = new ButtonType("Cancelar", ButtonBar.ButtonData.CANCEL_CLOSE);

        Alert alerta = new Alert(Alert.AlertType.CONFIRMATION, null, btnEliminar, btnCancelarDialogo);
        alerta.initOwner(tabla.getScene().getWindow());
        alerta.setTitle("Confirmar eliminación");
        alerta.setHeaderText("¿Eliminar la atención " + atencion.getCodigo() + "?");
        alerta.setContentText("Tipo: " + atencion.getTipoAtencion() + "\n"
                + "Paciente: " + atencion.getPaciente().getNombreCompleto() + "\n\n"
                + "Esta acción no se puede deshacer.");

        Estilos.aplicar(alerta.getDialogPane());

        // Por defecto JavaFX marca OK_DONE como botón por defecto; se traslada a «Cancelar».
        Button botonEliminar = (Button) alerta.getDialogPane().lookupButton(btnEliminar);
        Button botonCancelar = (Button) alerta.getDialogPane().lookupButton(btnCancelarDialogo);
        botonEliminar.setDefaultButton(false);
        botonCancelar.setDefaultButton(true);
        botonEliminar.getStyleClass().add("btn-peligro");
        botonCancelar.getStyleClass().add("btn-secundario");

        Optional<ButtonType> respuesta = alerta.showAndWait();
        return respuesta.isPresent() && respuesta.get() == btnEliminar;
    }

    // ---------------------------------------------------------------- búsqueda

    @FXML
    private void onLimpiarBusqueda() {
        // Los listeners de textProperty vuelven a aplicar el filtro (sin criterios).
        txtBuscarCodigo.clear();
        txtBuscarNombre.clear();
    }

    private void limpiarBusquedaConEscape(KeyEvent evento) {
        if (evento.getCode() == KeyCode.ESCAPE) {
            onLimpiarBusqueda();
            evento.consume();
        }
    }

    /**
     * Arma un solo predicado con todos los criterios de búsqueda, unidos con
     * {@code &&}: una atención se muestra solo si cumple todos. Para agregar otro
     * criterio basta con sumar un método {@code coincideX} al predicado.
     */
    private void aplicarFiltro() {
        String codigo = Atencion.normalizarCodigo(txtBuscarCodigo.getText());
        // Se recorta para mostrarlo en los mensajes; la comparación la normaliza Paciente.
        String nombre = txtBuscarNombre.getText() == null ? "" : txtBuscarNombre.getText().trim();

        atencionesFiltradas.setPredicate(atencion ->
                coincideCodigo(atencion, codigo) && coincideNombre(atencion, nombre));

        boolean hayFiltro = !codigo.isEmpty() || !nombre.isEmpty();
        tabla.setPlaceholder(hayFiltro ? placeholderSinResultados : placeholderSinDatos);
        actualizarMensajeBusqueda(codigo, nombre);
    }

    /** Criterio de código; {@code codigo} ya viene normalizado. */
    private boolean coincideCodigo(Atencion atencion, String codigo) {
        if (codigo.isEmpty()) {
            return true;                                   // sin criterio: no filtra
        }
        if (!Atencion.esInicioDeCodigoValido(codigo)) {
            return false;                                  // formato inválido: ninguna fila
        }
        if (Atencion.esCodigoCompleto(codigo)) {
            return atencion.getCodigo().equals(codigo);    // coincidencia exacta
        }
        return atencion.getCodigo().startsWith(codigo);    // inicio del código
    }

    /** Criterio de nombre del paciente; {@code nombre} ya viene recortado. */
    private boolean coincideNombre(Atencion atencion, String nombre) {
        if (nombre.isEmpty()) {
            return true;                                   // sin criterio: no filtra
        }
        if (!Paciente.esBusquedaDeNombreValida(nombre)) {
            return false;                                  // formato inválido: ninguna fila
        }
        return atencion.getPaciente().coincideConNombre(nombre);
    }

    /** Muestra en lblBusqueda el resultado de la búsqueda o los errores de formato. */
    private void actualizarMensajeBusqueda(String codigo, String nombre) {
        boolean hayCodigo = !codigo.isEmpty();
        boolean hayNombre = !nombre.isEmpty();
        if (!hayCodigo && !hayNombre) {
            lblBusqueda.setText("");
            lblBusqueda.getStyleClass().removeAll(CLASES_MENSAJE);
            return;
        }

        List<String> errores = new ArrayList<>();
        if (hayCodigo && !Atencion.esInicioDeCodigoValido(codigo)) {
            errores.add(MSG_CODIGO_INVALIDO);
        }
        if (hayNombre && !Paciente.esBusquedaDeNombreValida(nombre)) {
            errores.add(MSG_NOMBRE_INVALIDO);
        }
        if (!errores.isEmpty()) {
            mostrarEn(lblBusqueda, String.join("\n", errores), TipoMensaje.ERROR);
            return;
        }

        int encontradas = atencionesFiltradas.size();
        if (encontradas > 0) {
            mostrarEn(lblBusqueda, encontradas + " atención(es) encontrada(s).", TipoMensaje.INFO);
            return;
        }

        // Sin resultados: se explica el motivo cuando un criterio no tiene coincidencias.
        List<String> motivos = new ArrayList<>();
        if (hayNombre) {
            List<Paciente> pacientes = buscarPacientes(nombre);
            if (pacientes.isEmpty()) {
                motivos.add("Consulta no encontrada: no existe un paciente que coincida con \""
                        + nombre + "\".");
            } else if (!hayCodigo && pacientes.stream().noneMatch(repositorio::tieneAtenciones)) {
                motivos.add(pacientes.size() == 1
                        ? "El paciente " + pacientes.get(0).getNombreCompleto()
                                + " no tiene atenciones registradas."
                        : "Los " + pacientes.size()
                                + " pacientes que coinciden no tienen atenciones registradas.");
            }
        }
        if (hayCodigo && Atencion.esCodigoCompleto(codigo) && !repositorio.existeCodigo(codigo)) {
            motivos.add("Consulta no encontrada: no existe una atención con el código " + codigo + ".");
        }

        if (!motivos.isEmpty()) {
            mostrarEn(lblBusqueda, String.join("\n", motivos), TipoMensaje.ERROR);
        } else if (hayCodigo && hayNombre) {
            mostrarEn(lblBusqueda, "Ninguna atención cumple ambos criterios.", TipoMensaje.ERROR);
        } else {
            mostrarEn(lblBusqueda, "No hay atenciones que coincidan con la búsqueda.", TipoMensaje.ERROR);
        }
    }

    /** Pacientes registrados en el repositorio cuyo nombre coincide con la búsqueda. */
    private List<Paciente> buscarPacientes(String nombre) {
        return repositorio.getPacientes().stream()
                .filter(paciente -> paciente.coincideConNombre(nombre))
                .toList();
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
        mostrarEn(lblMensaje, mensaje, TipoMensaje.EXITO);
    }

    private void mostrarInfo(String mensaje) {
        mostrarEn(lblMensaje, mensaje, TipoMensaje.INFO);
    }

    private void mostrarError(String mensaje) {
        mostrarEn(lblMensaje, mensaje, TipoMensaje.ERROR);
    }

    /**
     * Muestra un mensaje en el Label indicado: quita la clase de tipo anterior y
     * agrega la del tipo pedido (los colores están en estilos.css).
     */
    private void mostrarEn(Label etiqueta, String mensaje, TipoMensaje tipo) {
        etiqueta.getStyleClass().removeAll(CLASES_MENSAJE);
        etiqueta.getStyleClass().add(tipo.claseCss);
        etiqueta.setText(mensaje);
    }

    /** @return la clase CSS de la fila según el estado de la atención. */
    private static String claseEstado(String estado) {
        return switch (estado) {
            case Atencion.ESTADO_AGENDADA -> CLASE_AGENDADA;
            case Atencion.ESTADO_EN_ATENCION -> CLASE_EN_ATENCION;
            case Atencion.ESTADO_ALTA_CLINICA -> CLASE_ALTA_CLINICA;
            case Atencion.ESTADO_CERRADA -> CLASE_CERRADA;
            default -> throw new IllegalStateException("Estado de atención desconocido: " + estado);
        };
    }
}
