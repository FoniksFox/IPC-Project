package javafxmlapplication.views.encargado.listaespera;

import java.io.IOException;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import javafx.beans.binding.BooleanBinding;
import javafx.beans.property.ReadOnlyObjectWrapper;
import javafx.beans.property.ReadOnlyStringWrapper;
import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.ChoiceDialog;
import javafx.scene.control.DatePicker;
import javafx.scene.control.Label;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableRow;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.scene.control.ToggleButton;
import javafx.scene.control.ToggleGroup;
import javafx.scene.layout.HBox;
import javafx.stage.Window;
import javafxmlapplication.shared.model.Reservation;
import javafxmlapplication.shared.model.ReservationChannel;
import javafxmlapplication.shared.model.ReservationStatus;
import javafxmlapplication.shared.model.Shift;
import javafxmlapplication.shared.model.WaitlistEntry;
import javafxmlapplication.shared.service.AvailabilityService;
import javafxmlapplication.shared.service.BookingRequest;
import javafxmlapplication.shared.service.ClientValidation;
import javafxmlapplication.shared.service.RestaurantData;
import javafxmlapplication.shared.service.RestaurantData.Snapshot;
import javafxmlapplication.shared.service.ReservationService;
import javafxmlapplication.shared.service.TableAssignment;
import javafxmlapplication.shared.service.WaitlistService;
import javafxmlapplication.views.encargado.reservas.Pantallas;
import javafxmlapplication.views.encargado.reservas.ReservaDialogoController;

public class ListaEsperaController {

    @FXML private DatePicker fechaDesde;
    @FXML private DatePicker fechaHasta;
    @FXML private ToggleButton todosTurnos;
    @FXML private HBox turnosMenu;
    @FXML private TextField filtroNombre;
    @FXML private TextField filtroTelefono;
    @FXML private ComboBox<String> filtroZona;
    @FXML private ComboBox<String> filtroEstado;
    @FXML private Label resumen;
    @FXML private TableView<WaitlistEntry> tabla;
    @FXML private TableColumn<WaitlistEntry, Integer> colNumero;
    @FXML private TableColumn<WaitlistEntry, String> colDia;
    @FXML private TableColumn<WaitlistEntry, String> colCabe;
    @FXML private TableColumn<WaitlistEntry, String> colNombre;
    @FXML private TableColumn<WaitlistEntry, String> colTelefono;
    @FXML private TableColumn<WaitlistEntry, Integer> colPersonas;
    @FXML private TableColumn<WaitlistEntry, String> colHora;
    @FXML private TableColumn<WaitlistEntry, String> colZona;
    @FXML private TableColumn<WaitlistEntry, String> colApuntado;
    @FXML private TableColumn<WaitlistEntry, String> colEstado;
    @FXML private Button btnQuitar;
    @FXML private Button btnDarMesa;
    @FXML private Label ayudaSeleccion;
    @FXML private Label estadoBarra;

    private final RestaurantData datos = new RestaurantData();
    private final AvailabilityService disponibles = new AvailabilityService();
    private Snapshot foto;
    private String mesaLiberada;
    private String motivo;
    private final ToggleGroup turno = new ToggleGroup();
    private List<Shift> turnos = new ArrayList<>();

    @FXML
    private void initialize() {
        Pantallas.formatoFecha(fechaDesde);
        Pantallas.formatoFecha(fechaHasta);
        configurarTurnos();
        filtroZona.getItems().setAll("Zonas", "Interior", "Terraza");
        filtroZona.setValue("Zonas");
        filtroEstado.getItems().setAll("Estados", "Esperando", "Avisado");
        filtroEstado.setValue("Estados");
        tabla.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY);
        colNumero.setCellValueFactory(c -> new ReadOnlyObjectWrapper<>(tabla.getItems().indexOf(c.getValue()) + 1));
        colDia.setCellValueFactory(c -> new ReadOnlyStringWrapper(c.getValue().getDate().format(Pantallas.FECHA)));
        colCabe.setCellValueFactory(c -> new ReadOnlyStringWrapper(cabe(c.getValue()) ? "*" : ""));
        colNombre.setCellValueFactory(c -> new ReadOnlyStringWrapper(c.getValue().getCustomerName()));
        colTelefono.setCellValueFactory(c -> new ReadOnlyStringWrapper(Pantallas.telefono(c.getValue().getPhone())));
        colPersonas.setCellValueFactory(c -> new ReadOnlyObjectWrapper<>(c.getValue().getPartySize()));
        colHora.setCellValueFactory(c -> new ReadOnlyStringWrapper(c.getValue().getDesiredTime().toString()));
        colZona.setCellValueFactory(c -> new ReadOnlyStringWrapper(Pantallas.zona(c.getValue().getZone())));
        colApuntado.setCellValueFactory(c -> new ReadOnlyStringWrapper(c.getValue().getSignedUpAt() == null ? ""
                : c.getValue().getSignedUpAt().toLocalDate().format(Pantallas.FECHA) + " "
                + c.getValue().getSignedUpAt().toLocalTime().withSecond(0)));
        colEstado.setCellValueFactory(c -> new ReadOnlyStringWrapper(textoEstado(c.getValue())));
        tabla.setRowFactory(tv -> new TableRow<>() {
            @Override
            protected void updateItem(WaitlistEntry e, boolean empty) {
                super.updateItem(e, empty);
                getStyleClass().remove("row-fits");
                if (!empty && e != null && cabe(e)) {
                    getStyleClass().add("row-fits");
                }
            }
        });

        BooleanBinding sinSeleccion = tabla.getSelectionModel().selectedItemProperty().isNull();
        btnQuitar.disableProperty().bind(sinSeleccion);
        btnDarMesa.disableProperty().bind(sinSeleccion);
        ayudaSeleccion.visibleProperty().bind(sinSeleccion);
        ayudaSeleccion.managedProperty().bind(sinSeleccion);

        turno.selectedToggleProperty().addListener((o, antes, ahora) -> {
            if (ahora != null) {
                mesaLiberada = null;
                refrescar();
            }
        });
        fechaDesde.valueProperty().addListener((o, a, b) -> {
            mesaLiberada = null;
            refrescar();
        });
        fechaHasta.valueProperty().addListener((o, a, b) -> {
            mesaLiberada = null;
            refrescar();
        });
        filtroNombre.textProperty().addListener((o, a, b) -> refrescar());
        filtroTelefono.textProperty().addListener((o, a, b) -> refrescar());
        filtroZona.valueProperty().addListener((o, a, b) -> refrescar());
        filtroEstado.valueProperty().addListener((o, a, b) -> refrescar());
        refrescar();
    }

    private void configurarTurnos() {
        try {
            turnos = datos.snapshot().shifts.stream().filter(Shift::isActive).collect(java.util.stream.Collectors.toList());
            todosTurnos.setToggleGroup(turno);
            todosTurnos.setUserData(null);
            todosTurnos.setSelected(true);
            for (Shift shift : turnos) {
                ToggleButton boton = new ToggleButton(shift.getName());
                boton.getStyleClass().add("shift-toggle");
                boton.setToggleGroup(turno);
                boton.setUserData(shift);
                turnosMenu.getChildren().add(boton);
            }
        } catch (IOException ex) {
            estadoBarra.setText("No se pudieron cargar los turnos: " + ex.getMessage());
        }
    }

    private Shift turnoSeleccionado() {
        return turno.getSelectedToggle() == null ? null : (Shift) turno.getSelectedToggle().getUserData();
    }

    private void seleccionarTurno(LocalTime hora) {
        for (javafx.scene.Node node : turnosMenu.getChildren()) {
            ToggleButton boton = (ToggleButton) node;
            if (((Shift) boton.getUserData()).contains(hora)) {
                boton.setSelected(true);
                return;
            }
        }
    }

    @FXML
    private void limpiarFiltros() {
        fechaDesde.setValue(null);
        fechaHasta.setValue(null);
        todosTurnos.setSelected(true);
        filtroNombre.clear();
        filtroTelefono.clear();
        filtroZona.setValue("Zonas");
        filtroEstado.setValue("Estados");
        refrescar();
    }

    public void mostrar(LocalDate dia, LocalTime hora, String mesa, String porque, String seleccionar) {
        fechaDesde.setValue(dia);
        fechaHasta.setValue(dia);
        seleccionarTurno(hora);
        mesaLiberada = mesa;
        motivo = porque;
        filtroNombre.clear();
        filtroTelefono.clear();
        filtroZona.setValue("Zonas");
        filtroEstado.setValue("Estados");
        estadoBarra.setText(porque == null ? "" : porque);
        refrescar();
        for (WaitlistEntry e : tabla.getItems()) {
            if (e.getId().equals(seleccionar)) {
                tabla.getSelectionModel().select(e);
                tabla.scrollTo(e);
            }
        }
    }

    private boolean cabe(WaitlistEntry e) {
        return foto != null && disponibles.best(foto, e.getDate(), e.getDesiredTime(), e.getPartySize(),
                e.getZone(), null, e.getId()) != null;
    }

    private String textoEstado(WaitlistEntry e) {
        if (!e.isOffered()) {
            return Pantallas.estado(e.getStatus());
        }
        if (foto != null && WaitlistService.isExpired(e, foto.now)) {
            return "Avisado · oferta caducada";
        }
        int quedan = foto == null ? 0 : WaitlistService.minutesLeft(e, foto.now);
        return "Avisado · " + Pantallas.mesaTexto(foto.tables, e.getOfferedTableId()) + " · quedan " + quedan + " min";
    }

    private Window ventana() {
        return tabla.getScene() == null ? null : tabla.getScene().getWindow();
    }

    private void refrescar() {
        String idAntes = tabla.getSelectionModel().getSelectedItem() == null ? null
                : tabla.getSelectionModel().getSelectedItem().getId();
        try {
            foto = datos.snapshot();
        } catch (IOException e) {
            estadoBarra.setText(e.getMessage());
            tabla.getItems().clear();
            return;
        }
        LocalDate desde = fechaDesde.getValue();
        LocalDate hasta = fechaHasta.getValue();
        Shift shift = turnoSeleccionado();
        String nombre = filtroNombre.getText() == null ? "" : filtroNombre.getText().trim().toLowerCase(java.util.Locale.ROOT);
        String telefono = filtroTelefono.getText() == null ? "" : ClientValidation.normalizePhone(filtroTelefono.getText());
        List<WaitlistEntry> lista = new ArrayList<>();
        for (WaitlistEntry e : foto.waitlist) {
            if ((desde != null && e.getDate().isBefore(desde))
                    || (hasta != null && e.getDate().isAfter(hasta))
                    || (shift != null && (!shift.appliesTo(e.getDate()) || !shift.contains(e.getDesiredTime())))) continue;
            if (!nombre.isEmpty() && !e.getCustomerName().toLowerCase(java.util.Locale.ROOT).contains(nombre)) continue;
            if (!telefono.isEmpty() && !ClientValidation.normalizePhone(e.getPhone()).contains(telefono)) continue;
            if (!"Zonas".equals(filtroZona.getValue())
                    && !Pantallas.zona(e.getZone()).equals(filtroZona.getValue())) continue;
            if (!"Estados".equals(filtroEstado.getValue())
                    && !Pantallas.estado(e.getStatus()).equals(filtroEstado.getValue())) continue;
            lista.add(e);
        }
        lista.sort(Comparator.comparing(WaitlistEntry::getSignedUpAt,
                Comparator.nullsLast(Comparator.naturalOrder()))
                .thenComparing(WaitlistEntry::getDate)
                .thenComparing(WaitlistEntry::getDesiredTime)
                .thenComparing(WaitlistEntry::getId));
        tabla.getItems().setAll(lista);
        for (WaitlistEntry e : lista) {
            if (e.getId().equals(idAntes)) {
                tabla.getSelectionModel().select(e);
            }
        }
        tabla.refresh();
        resumen.setText(lista.size() + (lista.size() == 1 ? " solicitud" : " solicitudes") + " en espera");

        estadoBarra.setText((motivo == null ? "" : motivo + " · ")
                + "Hora actual: " + foto.now.toLocalDate().format(Pantallas.FECHA) + " " + foto.now.toLocalTime());
    }

    @FXML
    private void anadir() {
        LocalDate dia = fechaDesde.getValue() == null ? datos.now().toLocalDate() : fechaDesde.getValue();
        BookingRequest req = SolicitudDialogoController.abrir(ventana(), dia, turnoSeleccionado());
        if (req == null) {
            return;
        }
        try {
            WaitlistEntry e = new WaitlistService(datos).join(req);
            refrescar();
            for (WaitlistEntry x : tabla.getItems()) {
                if (x.getId().equals(e.getId())) {
                    tabla.getSelectionModel().select(x);
                }
            }
        } catch (IOException ex) {
            Pantallas.error(ventana(), "No se ha podido guardar la solicitud", ex.getMessage());
        }
    }

    @FXML
    private void quitar() {
        WaitlistEntry e = tabla.getSelectionModel().getSelectedItem();
        if (e == null) {
            return;
        }
        if (!Pantallas.confirmar(ventana(), "¿Quitar a " + e.getCustomerName() + " de la lista de espera?",
                e.getPartySize() + " personas · " + e.getDesiredTime() + " · " + Pantallas.telefono(e.getPhone()),
                "Quitar de la lista")) {
            return;
        }
        try {
            new WaitlistService(datos).leave(e.getId());
        } catch (IOException ex) {
            Pantallas.error(ventana(), "No se ha podido quitar la solicitud", ex.getMessage());
        }
        refrescar();
    }

    @FXML
    private void darMesa() {
        WaitlistEntry e = tabla.getSelectionModel().getSelectedItem();
        if (e == null) {
            return;
        }
        List<TableAssignment> opciones = disponibles.options(foto, e.getDate(), e.getDesiredTime(), e.getPartySize(),
                e.getZone(), null, e.getId());
        if (opciones.isEmpty()) {
            Pantallas.info(ventana(), "No hay ninguna mesa libre para esta solicitud",
                    e.getCustomerName() + " necesita mesa para " + e.getPartySize() + " personas"
                            + (e.getZone() == null ? "" : " en " + Pantallas.zona(e.getZone()).toLowerCase())
                            + ". La solicitud sigue en la lista.");
            return;
        }
        TableAssignment elegida = opciones.get(0);
        if (mesaLiberada != null) {
            for (TableAssignment a : opciones) {
                if (a.id().equals(mesaLiberada)) {
                    elegida = a;
                }
            }
        }
        if (opciones.size() > 1) {
            ChoiceDialog<TableAssignment> dialogo = new ChoiceDialog<>(elegida, opciones);
            dialogo.initOwner(ventana());
            dialogo.setTitle("Dar mesa");
            dialogo.setHeaderText("¿Qué mesa das a " + e.getCustomerName() + "?");
            dialogo.setContentText("Mesa:");
            Optional<TableAssignment> r = dialogo.showAndWait();
            if (r.isEmpty()) {
                return;
            }
            elegida = r.get();
        }
        if (!Pantallas.confirmar(ventana(), "¿Dar la mesa " + elegida.label() + " a " + e.getCustomerName() + "?",
                e.getPartySize() + " personas · " + e.getDate().format(Pantallas.FECHA_CORTA) + " " + e.getDesiredTime()
                        + " · " + Pantallas.telefono(e.getPhone())
                        + "\nLlama antes al cliente para avisarle. Se creará una reserva confirmada y la solicitud saldrá de la lista.",
                "Dar mesa")) {
            return;
        }
        Reservation nueva;
        try {
            Snapshot s = datos.snapshot();
            WaitlistEntry x = Pantallas.buscarSolicitud(s.waitlist, e.getId());
            if (x == null) {
                Pantallas.error(ventana(), "La solicitud ya no está en la lista", "Puede que el cliente se haya quitado.");
                refrescar();
                return;
            }
            nueva = new Reservation();
            nueva.setCode(new ReservationService(datos).nextCode());
            nueva.setCustomerName(x.getCustomerName());
            nueva.setPhone(x.getPhone());
            nueva.setDate(x.getDate());
            nueva.setTime(x.getDesiredTime());
            nueva.setPartySize(x.getPartySize());
            nueva.setPreferredZone(x.getZone());
            nueva.setChannel(ReservationChannel.PHONE);
            nueva.setStatus(ReservationStatus.CONFIRMED);
            nueva.setTableId(elegida.id());
            nueva.setNotes("");
            s.reservations.add(nueva);
            s.waitlist.remove(x);
            datos.saveReservations(s.reservations);
            datos.saveWaitlist(s.waitlist);
            datos.rememberCustomer(nueva.getCustomerName(), nueva.getPhone(), "");
        } catch (IOException ex) {
            Pantallas.error(ventana(), "No se ha podido crear la reserva", ex.getMessage());
            return;
        }
        mesaLiberada = null;
        motivo = null;
        refrescar();
        ReservaDialogoController.ver(ventana(), nueva.getCode());
        refrescar();
    }

}
