package cl.duoc.viviendas.controller;

import cl.duoc.viviendas.model.Casa;
import cl.duoc.viviendas.model.Departamento;
import cl.duoc.viviendas.model.Vivienda;
import cl.duoc.viviendas.repository.ViviendaRepository;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.fxml.FXML;
import javafx.scene.control.CheckBox;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.scene.control.TitledPane;
import javafx.scene.control.cell.PropertyValueFactory;

import java.text.NumberFormat;
import java.util.Locale;

public class MainViewController {
    private static final String TIPO_DEPARTAMENTO = "Departamento";
    private static final String TIPO_CASA = "Casa";

    private final ViviendaRepository repository = new ViviendaRepository();

    private final NumberFormat formatoMoneda = NumberFormat.getCurrencyInstance(Locale.of("es", "CL"));

    @FXML
    private ComboBox<String> cbTipo;
    @FXML
    private TextField txtCodigo;
    @FXML
    private TextField txtSuperficie;
    @FXML
    private TextField txtHabitaciones;

    @FXML
    private TitledPane paneDepartamento;
    @FXML
    private TextField txtPiso;
    @FXML
    private CheckBox chkGastoComun;
    @FXML
    private CheckBox chkEstacionamiento;

    @FXML
    private TitledPane paneCasa;
    @FXML
    private CheckBox chkPatio;

    @FXML
    private TableView<Vivienda> tabla;
    @FXML
    private TableColumn<Vivienda, String> colTipo;
    @FXML
    private TableColumn<Vivienda, String> colCodigo;
    @FXML
    private TableColumn<Vivienda, Double> colSuperficie;
    @FXML
    private TableColumn<Vivienda, Integer> colHabitaciones;
    @FXML
    private TableColumn<Vivienda, String> colCosto;

    @FXML
    private Label lblMensaje;

    private final ObservableList<Vivienda> viviendas = FXCollections.observableArrayList();

    @FXML
    public void initialize() {
        cbTipo.getItems().addAll(TIPO_DEPARTAMENTO, TIPO_CASA);

        colTipo.setCellValueFactory(new PropertyValueFactory<>("tipo"));
        colCodigo.setCellValueFactory(new PropertyValueFactory<>("codigo"));
        colSuperficie.setCellValueFactory(new PropertyValueFactory<>("superficie"));
        colHabitaciones.setCellValueFactory(new PropertyValueFactory<>("habitaciones"));

        colCosto.setCellValueFactory(cell -> new SimpleStringProperty(
                formatoMoneda.format(cell.getValue().calcularCostoArriendo())
        ));

        tabla.setItems(viviendas);

        paneDepartamento.setDisable(true);
        paneCasa.setDisable(true);

        // CAMBIO (SQL): antes se cargaban los archivos JSON; ahora se leen las viviendas de la base de datos
        try {
            viviendas.setAll(repository.listar());
        } catch (RuntimeException e) {
            mostrarError("Error al leer la base de datos: " + e.getMessage());
        }
    }

    @FXML
    public void cambiarTipo() {
        String tipo = cbTipo.getValue();
        paneDepartamento.setDisable(!TIPO_DEPARTAMENTO.equals(tipo));
        paneCasa.setDisable(!TIPO_CASA.equals(tipo));
    }

    @FXML
    public void registrar() {
        String tipo = cbTipo.getValue();
        if (tipo == null) {
            mostrarError("Tipo: debe seleccionar Departamento o Casa.");
            return;
        }

        String codigo = txtCodigo.getText();
        if (codigo == null || codigo.trim().isEmpty()) {
            mostrarError("Código: no puede estar vacío ni contener solo espacios.");
            return;
        }

        double superficie;
        try {
            superficie = Double.parseDouble(txtSuperficie.getText().trim().replace(',', '.'));
        } catch (NumberFormatException e) {
            mostrarError("Superficie: debe ser un número entre 20 y 500.");
            return;
        }
        if (Double.isNaN(superficie) || superficie < 20 || superficie > 500) {
            mostrarError("Superficie: debe ser un número entre 20 y 500.");
            return;
        }

        int habitaciones;
        try {
            habitaciones = Integer.parseInt(txtHabitaciones.getText().trim());
        } catch (NumberFormatException e) {
            mostrarError("Habitaciones: debe ser un número entero mayor que cero.");
            return;
        }
        if (habitaciones <= 0) {
            mostrarError("Habitaciones: debe ser un número entero mayor que cero.");
            return;
        }

        int piso = 0;
        if (tipo.equals(TIPO_DEPARTAMENTO)) {
            try {
                piso = Integer.parseInt(txtPiso.getText().trim());
            } catch (NumberFormatException e) {
                mostrarError("Piso: debe ser un número entero mayor que cero.");
                return;
            }
            if (piso <= 0) {
                mostrarError("Piso: debe ser un número entero mayor que cero.");
                return;
            }
        }

        Vivienda nueva;
        try {
            if (tipo.equals(TIPO_DEPARTAMENTO)) {
                Departamento departamento = new Departamento(codigo, superficie, habitaciones, piso,
                        chkGastoComun.isSelected());
                if (chkEstacionamiento.isSelected()) {
                    departamento.asignarEstacionamiento();
                }
                nueva = departamento;
            } else {
                nueva = new Casa(codigo, superficie, habitaciones, chkPatio.isSelected());
            }
        } catch (IllegalArgumentException e) {
            mostrarError(e.getMessage());
            return;
        }

        // CAMBIO (SQL): antes se agregaba a la tabla y se reescribían los JSON (y se deshacía si fallaba).
        // Ahora se inserta primero en la base de datos y, solo si resulta bien, se agrega a la tabla.
        try {
            repository.insertar(nueva);
        } catch (RuntimeException e) {
            mostrarError("Error al guardar en la base de datos: " + e.getMessage());
            return;
        }
        viviendas.add(nueva);

        mostrarExito(nueva.getCodigo() + " (" + nueva.getTipo() + ") registrada correctamente.");
        limpiarFormulario();
    }

    @FXML
    public void eliminar() {
        Vivienda seleccionada = tabla.getSelectionModel().getSelectedItem();
        if (seleccionada == null) {
            mostrarError("Debe seleccionar una vivienda de la tabla para eliminarla.");
            return;
        }

        // CAMBIO (SQL): se elimina primero en la base de datos (por código) y luego de la tabla.
        // Ya no hace falta recordar la posición para volver a insertarla si falla.
        try {
            repository.eliminar(seleccionada.getCodigo());
        } catch (RuntimeException e) {
            mostrarError("Error al eliminar en la base de datos: " + e.getMessage());
            return;
        }
        viviendas.remove(seleccionada);

        mostrarExito(seleccionada.getCodigo() + " (" + seleccionada.getTipo() + ") eliminada correctamente.");
    }

    private void limpiarFormulario() {
        cbTipo.setValue(null);
        txtCodigo.clear();
        txtSuperficie.clear();
        txtHabitaciones.clear();
        txtPiso.clear();
        chkGastoComun.setSelected(false);
        chkEstacionamiento.setSelected(false);
        chkPatio.setSelected(false);
        paneDepartamento.setDisable(true);
        paneCasa.setDisable(true);
    }

    private void mostrarExito(String mensaje) {
        lblMensaje.setText(mensaje);
        lblMensaje.setStyle("-fx-text-fill: #1b7a2b; -fx-font-weight: bold;");
    }

    private void mostrarError(String mensaje) {
        lblMensaje.setText(mensaje);
        lblMensaje.setStyle("-fx-text-fill: #c62828; -fx-font-weight: bold;");
    }
}
