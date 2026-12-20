package javafxmlapplication.views.encargado.listaespera;

import java.io.IOException;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import javafx.beans.binding.BooleanBinding;
import javafx.beans.property.ReadOnlyObjectWrapper;
import javafx.beans.property.ReadOnlyStringWrapper;
import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.control.ChoiceDialog;
import javafx.scene.control.DatePicker;
import javafx.scene.control.Label;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableRow;
import javafx.scene.control.TableView;
import javafx.scene.control.ToggleButton;
import javafx.scene.control.ToggleGroup;
import javafx.scene.layout.VBox;
import javafx.stage.Window;
import javafxmlapplication.shared.model.DiningTable;
import javafxmlapplication.shared.model.Reservation;
import javafxmlapplication.shared.model.ReservationChannel;
import javafxmlapplication.shared.model.ReservationStatus;
import javafxmlapplication.shared.model.WaitlistEntry;
import javafxmlapplication.shared.service.AvailabilityService;
import javafxmlapplication.shared.service.BookingRequest;
import javafxmlapplication.shared.service.RestaurantData;
import javafxmlapplication.shared.service.RestaurantData.Snapshot;
import javafxmlapplication.shared.service.ReservationService;
import javafxmlapplication.shared.service.TableAssignment;
import javafxmlapplication.shared.service.WaitlistService;
import javafxmlapplication.views.encargado.reservas.Pantallas;
import javafxmlapplication.views.encargado.reservas.ReservaDialogoController;

public class ListaEsperaController {

    @FXML private DatePicker fecha;
    @FXML private ToggleGroup turno;
    @FXML private ToggleButton comida;
    @FXML private ToggleButton cena;
    @FXML private Label resumen;
    @FXML private VBox aviso;
    @FXML private Label avisoTitulo;
    @FXML private Label avisoTexto;
    @FXML private TableView<WaitlistEntry> tabla;
    @FXML private TableColumn<WaitlistEntry, Integer> colNumero;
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

    @FXML
    private void initialize() {
        Pantallas.formatoFecha(fecha);
        fecha.setValue(datos.now().toLocalDate());
        if (datos.now().toLocalTime().isBefore(AvailabilityService.DINNER_START)) {
            comida.setSelected(true);
        } else {
            cena.setSelected(true);
        }
        tabla.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY);
        colNumero.setCellValueFactory(c -> new ReadOnlyObjectWrapper<>(tabla.getItems().indexOf(c.getValue()) + 1));
        colCabe.setCellValueFactory(c -> new ReadOnlyStringWrapper(cabe(c.getValue()) ? "★" : ""));
        colNombre.setCellValueFactory(c -> new ReadOnlyStringWrapper(c.getValue().getCustomerName()));
        colTelefono.setCellValueFactory(c -> new ReadOnlyStringWrapper(Pantallas.telefono(c.getValue().getPhone())));
        colPersonas.setCellValueFactory(c -> new ReadOnlyObjectWrapper<>(c.getValue().getPartySize()));
        colHora.setCellValueFactory(c -> new ReadOnlyStringWrapper(c.getValue().getDesiredTime().toString()));
        colZona.setCellValueFactory(c -> new ReadOnlyStringWrapper(Pantallas.zona(c.getValue().getZone())));
        colApuntado.setCellValueFactory(c -> new ReadOnlyStringWrapper(c.getValue().getSignedUpAt() == null ? ""
                : c.getValue().getSignedUpAt().toLocalTime().withSecond(0).toString()));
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
            if (ahora == null) {
                antes.setSelected(true);
            } else {
                mesaLiberada = null;
                refrescar();
            }
        });
        fecha.valueProperty().addListener((o, a, b) -> {
            mesaLiberada = null;
            refrescar();
        });
        refrescar();
    }

    public void mostrar(LocalDate dia, LocalTime hora, String mesa, String porque, String seleccionar) {
        fecha.setValue(dia);
        if ("CENA".equals(AvailabilityService.shiftKey(hora))) {
            cena.setSelected(true);
        } else {
            comida.setSelected(true);
        }
        mesaLiberada = mesa;
        motivo = porque;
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
        return "Avisado · " + e.getOfferedTableId() + " · quedan " + quedan + " min";
    }

    private Window ventana() {
        return tabla.getScene() == null ? null : tabla.getScene().getWindow();
    }

    private void refrescar() {
        if (fecha.getValue() == null) {
            return;
        }
        String idAntes = tabla.getSelectionModel().getSelectedItem() == null ? null
                : tabla.getSelectionModel().getSelectedItem().getId();
        try {
            foto = datos.snapshot();
        } catch (IOException e) {
            estadoBarra.setText(e.getMessage());
            tabla.getItems().clear();
            return;
        }
        LocalDate dia = fecha.getValue();
        LocalTime horaTurno = Pantallas.horaDeTurno(cena.isSelected());
        String clave = AvailabilityService.shiftKey(horaTurno);
        List<WaitlistEntry> lista = new ArrayList<>();
        for (WaitlistEntry e : foto.waitlist) {
            if (e.getDate().equals(dia) && AvailabilityService.shiftKey(e.getDesiredTime()).equals(clave)) {
                lista.add(e);
            }
        }
        lista.sort(Comparator.comparing(WaitlistEntry::getSignedUpAt).thenComparing(WaitlistEntry::getId));
        tabla.getItems().setAll(lista);
        for (WaitlistEntry e : lista) {
            if (e.getId().equals(idAntes)) {
                tabla.getSelectionModel().select(e);
            }
        }
        tabla.refresh();
        resumen.setText(lista.size() + (lista.size() == 1 ? " solicitud" : " solicitudes") + " en espera");

        Set<String> ocupadas = disponibles.busyTableIds(foto, dia, horaTurno, null, null);
        List<String> libres = new ArrayList<>();
        for (DiningTable t : foto.tables) {
            if (t.isActive() && !ocupadas.contains(t.getId())) {
                libres.add(t.getId() + " (" + t.getCapacity() + " pers., " + Pantallas.zona(t.getZone()).toLowerCase() + ")");
            }
        }
        aviso.getStyleClass().removeAll("banner", "banner-soft");
        if (libres.isEmpty()) {
            aviso.getStyleClass().add("banner-soft");
            avisoTitulo.setText("No hay mesas libres en este turno.");
            avisoTexto.setText("Cuando se cancele una reserva o un cliente no se presente, la mesa aparecerá aquí.");
        } else {
            aviso.getStyleClass().add("banner");
            avisoTitulo.setText((libres.size() == 1 ? "Mesa libre: " : "Mesas libres: ") + String.join(" · ", libres));
            String texto = "Las solicitudes que caben en una mesa libre están marcadas con ★.";
            avisoTexto.setText(mesaLiberada != null && motivo != null ? motivo + " " + texto : texto);
        }
        estadoBarra.setText("Hora actual: " + foto.now.toLocalDate().format(Pantallas.FECHA) + " " + foto.now.toLocalTime());
    }

    @FXML
    private void anadir() {
        BookingRequest req = SolicitudDialogoController.abrir(ventana(), fecha.getValue(), cena.isSelected());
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

    @FXML
    private void irReservas() {
        Pantallas.ir(tabla, Pantallas.RESERVAS, null);
    }
}
