package javafxmlapplication.views.encargado.reservas;

import java.io.IOException;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import javafx.beans.binding.Bindings;
import javafx.beans.binding.BooleanBinding;
import javafx.beans.property.ReadOnlyObjectWrapper;
import javafx.beans.property.ReadOnlyStringWrapper;
import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.control.DatePicker;
import javafx.scene.control.Label;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableRow;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.scene.control.ToggleButton;
import javafx.scene.control.ToggleGroup;
import javafx.scene.input.KeyCode;
import javafx.scene.input.MouseButton;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Pane;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;
import javafx.stage.Window;
import javafxmlapplication.shared.model.Reservation;
import javafxmlapplication.shared.model.ReservationStatus;
import javafxmlapplication.shared.service.AvailabilityService;
import javafxmlapplication.shared.service.ClientValidation;
import javafxmlapplication.shared.service.DepositService;
import javafxmlapplication.shared.service.RestaurantData;
import javafxmlapplication.shared.service.RestaurantData.Snapshot;
import javafxmlapplication.shared.service.ReservationService;
import javafxmlapplication.views.encargado.historial.HistorialController;

public class ReservasController {

    @FXML private DatePicker fecha;
    @FXML private ToggleGroup turno;
    @FXML private ToggleButton comida;
    @FXML private ToggleButton cena;
    @FXML private TextField buscar;
    @FXML private Label resumen;
    @FXML private TableView<Reservation> tabla;
    @FXML private TableColumn<Reservation, LocalTime> colHora;
    @FXML private TableColumn<Reservation, String> colCodigo;
    @FXML private TableColumn<Reservation, String> colNombre;
    @FXML private TableColumn<Reservation, String> colTelefono;
    @FXML private TableColumn<Reservation, Integer> colPersonas;
    @FXML private TableColumn<Reservation, String> colZona;
    @FXML private TableColumn<Reservation, String> colMesa;
    @FXML private TableColumn<Reservation, String> colCanal;
    @FXML private TableColumn<Reservation, String> colSenal;
    @FXML private TableColumn<Reservation, String> colEstado;
    @FXML private Button btnVer;
    @FXML private Button btnCancelar;
    @FXML private Button btnHistorial;
    @FXML private Label ayudaSeleccion;
    @FXML private VBox porHora;
    @FXML private Label estadoBarra;

    private final RestaurantData datos = new RestaurantData();
    private final ReservationService reservas = new ReservationService(datos);
    private Snapshot foto;

    @FXML
    private void initialize() {
        Pantallas.formatoFecha(fecha);
        LocalDateTime ahora = datos.now();
        fecha.setValue(ahora.toLocalDate());
        if (ahora.toLocalTime().isBefore(AvailabilityService.DINNER_START)) {
            comida.setSelected(true);
        } else {
            cena.setSelected(true);
        }

        tabla.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY);
        colHora.setCellValueFactory(c -> new ReadOnlyObjectWrapper<>(c.getValue().getTime()));
        colCodigo.setCellValueFactory(c -> new ReadOnlyStringWrapper(c.getValue().getCode()));
        colNombre.setCellValueFactory(c -> new ReadOnlyStringWrapper(c.getValue().getCustomerName()));
        colTelefono.setCellValueFactory(c -> new ReadOnlyStringWrapper(Pantallas.telefono(c.getValue().getPhone())));
        colPersonas.setCellValueFactory(c -> new ReadOnlyObjectWrapper<>(c.getValue().getPartySize()));
        colZona.setCellValueFactory(c -> new ReadOnlyStringWrapper(Pantallas.zona(c.getValue().getPreferredZone())));
        colMesa.setCellValueFactory(c -> new ReadOnlyStringWrapper(
                c.getValue().hasTable() ? c.getValue().getTableId() : "Sin mesa"));
        colCanal.setCellValueFactory(c -> new ReadOnlyStringWrapper(Pantallas.canal(c.getValue().getChannel())));
        colSenal.setCellValueFactory(c -> new ReadOnlyStringWrapper(textoSenal(c.getValue())));
        colEstado.setCellValueFactory(c -> new ReadOnlyStringWrapper(textoEstado(c.getValue())));

        tabla.setRowFactory(tv -> {
            TableRow<Reservation> fila = new TableRow<>() {
                @Override
                protected void updateItem(Reservation r, boolean empty) {
                    super.updateItem(r, empty);
                    getStyleClass().removeAll("row-late", "row-inactive", "row-no-table");
                    if (empty || r == null || foto == null) {
                        return;
                    }
                    if (Pantallas.minutosRetraso(r, foto) >= Pantallas.MINUTOS_AVISO_RETRASO) {
                        getStyleClass().add("row-late");
                    } else if (!Pantallas.activa(r)) {
                        getStyleClass().add("row-inactive");
                    }
                    if (Pantallas.activa(r) && !r.hasTable()) {
                        getStyleClass().add("row-no-table");
                    }
                }
            };
            fila.setOnMouseClicked(e -> {
                if (e.getButton() == MouseButton.PRIMARY && e.getClickCount() == 2 && !fila.isEmpty()) {
                    ver();
                }
            });
            return fila;
        });
        tabla.setOnKeyPressed(e -> {
            if (e.getCode() == KeyCode.ENTER && seleccionada() != null) {
                ver();
            }
        });

        BooleanBinding sinSeleccion = tabla.getSelectionModel().selectedItemProperty().isNull();
        btnVer.disableProperty().bind(sinSeleccion);
        btnHistorial.disableProperty().bind(sinSeleccion);
        btnCancelar.disableProperty().bind(Bindings.createBooleanBinding(() -> {
            Reservation r = seleccionada();
            return r == null || r.getStatus() != ReservationStatus.CONFIRMED;
        }, tabla.getSelectionModel().selectedItemProperty()));
        ayudaSeleccion.visibleProperty().bind(sinSeleccion);
        ayudaSeleccion.managedProperty().bind(sinSeleccion);

        turno.selectedToggleProperty().addListener((o, antes, ahora2) -> {
            if (ahora2 == null) {
                antes.setSelected(true);
            } else {
                refrescar();
            }
        });
        fecha.valueProperty().addListener((o, a, b) -> refrescar());
        buscar.textProperty().addListener((o, a, b) -> refrescar());
        refrescar();
    }

    public void mostrar(Reservation r) {
        fecha.setValue(r.getDate());
        if ("CENA".equals(AvailabilityService.shiftKey(r.getTime()))) {
            cena.setSelected(true);
        } else {
            comida.setSelected(true);
        }
        buscar.clear();
        refrescar();
        for (Reservation x : tabla.getItems()) {
            if (x.getCode().equals(r.getCode())) {
                tabla.getSelectionModel().select(x);
                tabla.scrollTo(x);
            }
        }
    }

    private Reservation seleccionada() {
        return tabla.getSelectionModel().getSelectedItem();
    }

    private Window ventana() {
        return tabla.getScene() == null ? null : tabla.getScene().getWindow();
    }

    private void refrescar() {
        if (fecha.getValue() == null) {
            return;
        }
        String codigoAntes = seleccionada() == null ? null : seleccionada().getCode();
        try {
            foto = datos.snapshot();
        } catch (IOException e) {
            estadoBarra.setText(e.getMessage());
            tabla.getItems().clear();
            return;
        }
        LocalDate dia = fecha.getValue();
        String clave = AvailabilityService.shiftKey(Pantallas.horaDeTurno(cena.isSelected()));
        String texto = buscar.getText() == null ? "" : buscar.getText().trim().toUpperCase();
        String cifras = ClientValidation.normalizePhone(texto);
        List<Reservation> lista = new ArrayList<>();
        for (Reservation r : foto.reservations) {
            if (!r.getDate().equals(dia) || !AvailabilityService.shiftKey(r.getTime()).equals(clave)) {
                continue;
            }
            boolean coincide = texto.isEmpty() || r.getCode().toUpperCase().contains(texto)
                    || (!cifras.isEmpty() && ClientValidation.normalizePhone(r.getPhone()).contains(cifras));
            if (coincide) {
                lista.add(r);
            }
        }
        lista.sort(Comparator.comparing(Reservation::getTime).thenComparing(Reservation::getCode));
        tabla.getItems().setAll(lista);
        for (Reservation r : lista) {
            if (r.getCode().equals(codigoAntes)) {
                tabla.getSelectionModel().select(r);
            }
        }
        tabla.refresh();

        int total = 0;
        int personas = 0;
        int sinMesa = 0;
        Map<LocalTime, int[]> horas = new TreeMap<>();
        for (Reservation r : lista) {
            if (r.getStatus() == ReservationStatus.CANCELLED) {
                continue;
            }
            total++;
            personas += r.getPartySize();
            if (Pantallas.activa(r) && !r.hasTable()) {
                sinMesa++;
            }
            int[] h = horas.computeIfAbsent(r.getTime(), k -> new int[2]);
            h[0]++;
            h[1] += r.getPartySize();
        }
        resumen.setText(total + (total == 1 ? " reserva · " : " reservas · ") + personas + (personas == 1 ? " persona" : " personas") + (sinMesa > 0 ? " · " + sinMesa + " sin mesa" : ""));
        porHora.getChildren().clear();
        for (Map.Entry<LocalTime, int[]> h : horas.entrySet()) {
            Label izq = new Label(h.getKey().toString());
            Label der = new Label(h.getValue()[0] + (h.getValue()[0] == 1 ? " reserva · " : " reservas · ")
                    + h.getValue()[1] + " pers.");
            Pane hueco = new Pane();
            HBox.setHgrow(hueco, Priority.ALWAYS);
            HBox linea = new HBox(izq, hueco, der);
            linea.getStyleClass().add("hour-line");
            porHora.getChildren().add(linea);
        }
        if (horas.isEmpty()) {
            Label vacio = new Label("Sin reservas en este turno.");
            vacio.getStyleClass().add("hint");
            porHora.getChildren().add(vacio);
        }
        estadoBarra.setText("Hora actual: " + foto.now.toLocalDate().format(Pantallas.FECHA) + " " + foto.now.toLocalTime());
    }

    private String textoSenal(Reservation r) {
        if (foto == null || !foto.policy.requiresDeposit(r.getPartySize())) {
            return "—";
        }
        String importe = String.format("%.0f €", foto.policy.depositFor(r.getPartySize()));
        return (DepositService.isPaid(r) ? "☑ " : "☐ ") + importe;
    }

    private String textoEstado(Reservation r) {
        long retraso = foto == null ? 0 : Pantallas.minutosRetraso(r, foto);
        if (retraso >= Pantallas.MINUTOS_AVISO_RETRASO) {
            return "Confirmada · sin llegar " + retraso + " min";
        }
        return Pantallas.estado(r.getStatus());
    }

    @FXML
    private void anadir() {
        Reservation creada = ReservaDialogoController.nueva(ventana(), fecha.getValue(), cena.isSelected());
        if (creada != null) {
            mostrar(creada);
        } else {
            refrescar();
        }
    }

    @FXML
    private void ver() {
        Reservation r = seleccionada();
        if (r != null) {
            ReservaDialogoController.ver(ventana(), r.getCode());
            refrescar();
        }
    }

    @FXML
    private void cancelar() {
        Reservation r = seleccionada();
        if (r == null || r.getStatus() != ReservationStatus.CONFIRMED) {
            return;
        }
        String senal = "";
        if (DepositService.isPaid(r)) {
            boolean devuelve = foto.policy.isRefundable(LocalDateTime.of(r.getDate(), r.getTime()), foto.now);
            senal = devuelve
                    ? "\nSeñal: se devuelve (cancela con más de " + foto.policy.getCancellationHours() + " h de antelación)."
                    : "\nSeñal: no se devuelve (quedan menos de " + foto.policy.getCancellationHours() + " h).";
        }
        boolean ok = Pantallas.confirmar(ventana(), "¿Cancelar la reserva " + r.getCode() + "?",
                r.getCustomerName() + " · " + r.getPartySize() + " personas · " + r.getDate().format(Pantallas.FECHA_CORTA)
                        + " " + r.getTime() + " · " + (r.hasTable() ? "mesa " + r.getTableId() : "sin mesa")
                        + "\nLa reserva pasará a «Cancelada» y la mesa quedará libre." + senal,
                "Cancelar reserva");
        if (!ok) {
            return;
        }
        String mesa = r.getTableId();
        try {
            reservas.cancel(r.getCode());
        } catch (IOException | IllegalStateException e) {
            Pantallas.error(ventana(), "No se ha podido cancelar la reserva", e.getMessage());
            return;
        }
        refrescar();
        MesaLiberada.avisar(tabla, datos, r.getDate(), r.getTime(), mesa,
                r.getCustomerName() + " (" + r.getCode() + ") ha cancelado.");
    }

    @FXML
    private void historial() {
        Reservation r = seleccionada();
        if (r != null) {
            Pantallas.<HistorialController>ir(tabla, Pantallas.HISTORIAL, c -> c.buscar(r.getPhone()));
        }
    }

    @FXML
    private void irListaEspera() {
        Pantallas.ir(tabla, Pantallas.LISTA_ESPERA, null);
    }
}
