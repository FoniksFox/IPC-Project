package javafxmlapplication.views.cliente.misreservas;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Function;
import javafx.animation.KeyFrame;
import javafx.animation.Timeline;
import javafx.beans.property.ReadOnlyStringWrapper;
import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.control.Hyperlink;
import javafx.scene.control.Label;
import javafx.scene.control.TableCell;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.util.Duration;
import javafxmlapplication.shared.model.Reservation;
import javafxmlapplication.shared.model.ReservationStatus;
import javafxmlapplication.shared.model.WaitlistEntry;
import javafxmlapplication.shared.service.BookingRequest;
import javafxmlapplication.shared.service.DepositService;
import javafxmlapplication.shared.service.ReservationService;
import javafxmlapplication.shared.service.WaitlistService;
import javafxmlapplication.views.cliente.ClienteSession;
import javafxmlapplication.views.cliente.ReservaFlow;
import javafxmlapplication.views.cliente.dialogos.AvisoEspacioController;
import javafxmlapplication.views.cliente.dialogos.IdentificacionController;
import javafxmlapplication.views.cliente.dialogos.ListaEsperaClienteController;

/**
 * Pantalla «Mis Reservas»: reservas actuales (con las solicitudes de lista de espera) e historial
 * del cliente identificado. El estado se pulsa para ver la reserva o la solicitud.
 */
public class MisReservasController {

    /** Una fila de las tablas: una reserva o una solicitud de lista de espera. */
    public static final class Fila {
        final Reservation reservation;
        final WaitlistEntry entry;
        final boolean offered;

        Fila(Reservation r) {
            this.reservation = r;
            this.entry = null;
            this.offered = false;
        }

        Fila(WaitlistEntry e, boolean offered) {
            this.reservation = null;
            this.entry = e;
            this.offered = offered;
        }

        String fecha() {
            return ClienteSession.shortDate(reservation != null ? reservation.getDate() : entry.getDate());
        }

        String hora() {
            return (reservation != null ? reservation.getTime() : entry.getDesiredTime()).toString();
        }

        String nombre() {
            return reservation != null ? reservation.getCustomerName() : entry.getCustomerName();
        }

        String pers() {
            return String.valueOf(reservation != null ? reservation.getPartySize() : entry.getPartySize());
        }

        String zona() {
            return ClienteSession.zoneLabel(reservation != null ? reservation.getPreferredZone() : entry.getZone());
        }

        String mesa() {
            if (reservation == null) {
                return "-";
            }
            String t = reservation.getTableId();
            return t == null || t.isBlank() ? "-" : t;
        }

        String estado() {
            if (entry != null) {
                return offered ? "Espacio libre" : "En espera";
            }
            switch (reservation.getStatus()) {
                case CONFIRMED:
                    return "Confirmada";
                case ARRIVED:
                    return "Llegada";
                case NO_SHOW:
                    return "No presentado";
                default:
                    return "Cancelada";
            }
        }

        /** Se puede pulsar: reservas confirmadas y solicitudes de lista de espera. */
        boolean clickable() {
            return entry != null || reservation.getStatus() == ReservationStatus.CONFIRMED;
        }
    }

    @FXML private Button backButton;
    @FXML private TableView<Fila> currentTable;
    @FXML private TableColumn<Fila, String> cFecha, cHora, cNombre, cPers, cZona, cMesa, cEstado;
    @FXML private TableView<Fila> historyTable;
    @FXML private TableColumn<Fila, String> hFecha, hHora, hNombre, hPers, hZona, hMesa, hEstado;
    @FXML private Label whoLabel;
    @FXML private Button identifyButton;

    private final ReservationService reservations = new ReservationService(ClienteSession.DATA);
    private final WaitlistService waitlist = new WaitlistService(ClienteSession.DATA);
    private Timeline poll;
    private boolean dialogOpen;

    @FXML
    private void initialize() {
        setUp(cFecha, cHora, cNombre, cPers, cZona, cMesa, cEstado, true);
        setUp(hFecha, hHora, hNombre, hPers, hZona, hMesa, hEstado, false);
        currentTable.setPlaceholder(new Label("Identifícate para ver tus reservas"));
        historyTable.setPlaceholder(new Label(""));
        reload();
        // Simula que el sistema avisa solo cuando se libera una mesa para la lista de espera.
        poll = new Timeline(new KeyFrame(Duration.seconds(5), e -> checkOffers()));
        poll.setCycleCount(Timeline.INDEFINITE);
        poll.play();
        javafx.application.Platform.runLater(this::checkOffers);
    }

    private void setUp(TableColumn<Fila, String> fecha, TableColumn<Fila, String> hora,
                       TableColumn<Fila, String> nombre, TableColumn<Fila, String> pers,
                       TableColumn<Fila, String> zona, TableColumn<Fila, String> mesa,
                       TableColumn<Fila, String> estado, boolean links) {
        bind(fecha, Fila::fecha);
        bind(hora, Fila::hora);
        bind(nombre, Fila::nombre);
        bind(pers, Fila::pers);
        bind(zona, Fila::zona);
        bind(mesa, Fila::mesa);
        bind(estado, Fila::estado);
        // El estado es un enlace azul (amarillo si hay espacio libre) que abre la reserva o la solicitud.
        estado.setCellFactory(col -> new TableCell<Fila, String>() {
            @Override
            protected void updateItem(String text, boolean empty) {
                super.updateItem(text, empty);
                setText(null);
                setGraphic(null);
                if (empty || getTableRow() == null || getTableRow().getItem() == null) {
                    return;
                }
                Fila fila = getTableRow().getItem();
                if (links && fila.clickable()) {
                    Hyperlink link = new Hyperlink(text);
                    link.getStyleClass().add(fila.offered ? "state-offer" : "state-link");
                    link.setOnAction(e -> open(fila));
                    setGraphic(link);
                } else {
                    setText(text);
                }
            }
        });
    }

    private static void bind(TableColumn<Fila, String> col, Function<Fila, String> value) {
        col.setCellValueFactory(c -> new ReadOnlyStringWrapper(value.apply(c.getValue())));
        col.setSortable(false);
        col.setReorderable(false);
    }

    /** Vuelve a leer las reservas y solicitudes del cliente identificado. */
    private void reload() {
        String phone = ClienteSession.phone;
        if (phone == null) {
            currentTable.getItems().clear();
            historyTable.getItems().clear();
            whoLabel.setText("");
            identifyButton.setText("Identificarse");
            return;
        }
        try {
            List<Fila> current = new ArrayList<>();
            for (Reservation r : reservations.current(phone)) {
                current.add(new Fila(r));
            }
            List<WaitlistEntry> offers = waitlist.offersFor(phone);
            for (WaitlistEntry e : waitlist.findByPhone(phone)) {
                boolean offered = false;
                for (WaitlistEntry o : offers) {
                    offered |= o.getId().equals(e.getId());
                }
                current.add(new Fila(e, offered));
            }
            current.sort((a, b) -> {
                int c = (a.reservation != null ? a.reservation.getDate() : a.entry.getDate())
                        .compareTo(b.reservation != null ? b.reservation.getDate() : b.entry.getDate());
                return c != 0 ? c : a.hora().compareTo(b.hora());
            });
            List<Fila> history = new ArrayList<>();
            for (Reservation r : reservations.history(phone)) {
                history.add(new Fila(r));
            }
            currentTable.getItems().setAll(current);
            historyTable.getItems().setAll(history);
            currentTable.setPlaceholder(new Label("No tienes reservas actuales"));
            historyTable.setPlaceholder(new Label("Sin reservas anteriores"));
            whoLabel.setText("Reservas del teléfono " + phone + ". Pulsa el estado para ver una reserva.");
            identifyButton.setText("Cambiar de teléfono");
        } catch (IOException e) {
            whoLabel.setText("No se han podido leer las reservas: " + e.getMessage());
        }
    }

    /** Pide ofertas nuevas y, si hay una para este cliente que aún no ha visto, le avisa. */
    private void checkOffers() {
        if (currentTable.getScene() == null) {
            poll.stop();
            return;
        }
        if (ClienteSession.phone == null || dialogOpen) {
            return;
        }
        try {
            waitlist.refreshOffers();
            List<WaitlistEntry> offers = waitlist.offersFor(ClienteSession.phone);
            reload();
            for (WaitlistEntry e : offers) {
                String key = e.getId() + "@" + e.getOfferedAt();
                if (!ClienteSession.shownOffers.contains(key)) {
                    ClienteSession.shownOffers.add(key);
                    showOffer(e);
                    return;
                }
            }
        } catch (IOException e) {
            // Se vuelve a intentar en la siguiente comprobación.
        }
    }

    private void open(Fila fila) {
        if (fila.reservation != null) {
            poll.stop();
            ClienteSession.clearBooking();
            ClienteSession.editingCode = fila.reservation.getCode();
            ClienteSession.show(currentTable, ClienteSession.RESERVA);
        } else if (fila.offered) {
            showOffer(fila.entry);
        } else {
            showWaitlist(fila.entry);
        }
    }

    private void showWaitlist(WaitlistEntry entry) {
        try {
            dialogOpen = true;
            ClienteSession.Dialog<ListaEsperaClienteController> d =
                    ClienteSession.dialog(currentTable, "ListaEsperaCliente.fxml");
            d.controller.setData(entry);
            d.stage.showAndWait();
            reload();
        } catch (IOException e) {
            ClienteSession.error(currentTable, e.getMessage());
        } finally {
            dialogOpen = false;
        }
    }

    /** Aviso de espacio libre: con «Sí» la solicitud pasa a reserva (pagando la señal si hace falta). */
    private void showOffer(WaitlistEntry entry) {
        try {
            dialogOpen = true;
            ClienteSession.Dialog<AvisoEspacioController> d = ClienteSession.dialog(currentTable, "AvisoEspacio.fxml");
            d.controller.setData(entry);
            d.stage.showAndWait();
            switch (d.controller.getAnswer()) {
                case YES:
                    acceptOffer(entry);
                    break;
                case NO:
                    waitlist.decline(entry.getId());
                    ClienteSession.info(currentTable, "Lista de espera",
                            "Has rechazado la mesa. Sigues en la lista de espera y te avisaremos si se libera otra.");
                    reload();
                    break;
                default:
                    reload();
                    break;
            }
        } catch (IOException e) {
            ClienteSession.error(currentTable, e.getMessage());
        } finally {
            dialogOpen = false;
        }
    }

    private void acceptOffer(WaitlistEntry entry) throws IOException {
        BookingRequest req = new BookingRequest();
        req.setName(entry.getCustomerName());
        req.setPhone(entry.getPhone());
        req.setDate(entry.getDate());
        req.setTime(entry.getDesiredTime());
        req.setPartySize(entry.getPartySize());
        req.setZone(entry.getZone());
        ClienteSession.clearBooking();
        ClienteSession.pending = req;
        ClienteSession.waitlistEntryId = entry.getId();
        if (new DepositService(ClienteSession.DATA).requiresDeposit(entry.getPartySize())) {
            poll.stop();
            ClienteSession.show(currentTable, ClienteSession.PAGO);
            return;
        }
        ReservaFlow.confirmAndSave(currentTable, req, null);
        ClienteSession.clearBooking();
        reload();
    }

    @FXML
    private void onIdentificarse(ActionEvent event) {
        try {
            dialogOpen = true;
            ClienteSession.Dialog<IdentificacionController> d =
                    ClienteSession.dialog(currentTable, "Identificacion.fxml");
            d.stage.showAndWait();
            reload();
        } catch (IOException e) {
            ClienteSession.error(currentTable, e.getMessage());
        } finally {
            dialogOpen = false;
        }
        checkOffers();
    }

    @FXML
    private void onBack(ActionEvent event) {
        poll.stop();
        ClienteSession.show(currentTable, ClienteSession.INICIO);
    }
}
