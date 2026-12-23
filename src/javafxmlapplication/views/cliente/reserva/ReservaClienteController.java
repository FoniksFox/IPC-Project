package javafxmlapplication.views.cliente.reserva;

import java.io.IOException;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;
import java.util.StringJoiner;
import java.util.TreeSet;
import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Control;
import javafx.scene.control.DateCell;
import javafx.scene.control.DatePicker;
import javafx.scene.control.Label;
import javafx.scene.control.ListCell;
import javafx.scene.control.RadioButton;
import javafx.scene.control.TextField;
import javafx.scene.control.TextFormatter;
import javafx.scene.control.ToggleGroup;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;
import javafx.util.StringConverter;
import javafxmlapplication.shared.model.DiningZone;
import javafxmlapplication.shared.model.DepositPolicy;
import javafxmlapplication.shared.model.Reservation;
import javafxmlapplication.shared.model.Shift;
import javafxmlapplication.shared.service.AvailabilityService;
import javafxmlapplication.shared.service.BookingRequest;
import javafxmlapplication.shared.service.ClientValidation;
import javafxmlapplication.shared.service.DepositService;
import javafxmlapplication.shared.service.NoTableAvailableException;
import javafxmlapplication.shared.service.ReservationService;
import javafxmlapplication.shared.service.RestaurantData.Snapshot;
import javafxmlapplication.shared.service.WaitlistService;
import javafxmlapplication.shared.model.WaitlistEntry;
import javafxmlapplication.views.cliente.ClienteSession;
import javafxmlapplication.views.cliente.ReservaFlow;
import javafxmlapplication.views.cliente.dialogos.CancelarReservaController;
import javafxmlapplication.views.cliente.dialogos.SinEspacioController;

/**
 * Pantalla «Reservar» (reserva nueva) y «Mi reserva» (ver, modificar o cancelar una reserva confirmada).
 */
public class ReservaClienteController {

    @FXML private Label titleLabel;
    @FXML private Button backButton;
    @FXML private TextField partyField;
    @FXML private DatePicker datePicker;
    @FXML private ComboBox<Integer> hourCombo;
    @FXML private ComboBox<String> minuteCombo;
    @FXML private VBox zoneBox;
    @FXML private ToggleGroup zoneGroup;
    @FXML private RadioButton interiorRadio;
    @FXML private RadioButton exteriorRadio;
    @FXML private RadioButton anyRadio;
    @FXML private Label hoursHint;
    @FXML private HBox flowSteps;
    @FXML private Label flowHint;
    @FXML private TextField nameField;
    @FXML private TextField emailField;
    @FXML private TextField phoneField;
    @FXML private Label depositLabel;
    @FXML private Label errorLabel;
    @FXML private HBox createBox;
    @FXML private HBox editBox;

    private final ReservationService reservations = new ReservationService(ClienteSession.DATA);
    private final AvailabilityService availability = new AvailabilityService();
    private List<LocalTime> times = new ArrayList<>();
    private Reservation editing;
    private DepositPolicy depositPolicy = new DepositPolicy();

    @FXML
    private void initialize() {
        // El recuadro de error solo ocupa sitio cuando hay un mensaje.
        errorLabel.visibleProperty().bind(errorLabel.textProperty().isNotEmpty());
        errorLabel.managedProperty().bind(errorLabel.visibleProperty());
        partyField.setTextFormatter(new TextFormatter<String>(change
                -> change.getControlNewText().matches("\\d{0,2}") ? change : null));
        validarAlSalir(partyField, () -> ClientValidation.partyError(partyField.getText()));
        validarAlSalir(datePicker, () -> datePicker.getValue() == null
                ? "Elige la fecha de la reserva en el calendario." : null);
        validarAlSalir(hourCombo, () -> selectedTime() == null
                ? "Elige la hora y los minutos de la reserva." : null);
        validarAlSalir(nameField, () -> ClientValidation.nameError(nameField.getText()));
        validarAlSalir(emailField, () -> ClientValidation.emailError(emailField.getText()));
        validarAlSalir(phoneField, () -> ClientValidation.phoneError(phoneField.getText()));
        partyField.textProperty().addListener((o, a, b) -> actualizarIndicacionFlujo());
        try {
            depositPolicy = ClienteSession.DATA.snapshot().policy;
        } catch (IOException ignored) {
            // Se muestra la indicación genérica hasta que se puedan leer las condiciones.
        }
        actualizarIndicacionFlujo();
        hourCombo.setButtonCell(comboCell(h -> String.format("%02d", h)));
        hourCombo.setCellFactory(list -> comboCell(h -> String.format("%02d", h)));
        minuteCombo.setButtonCell(comboCell(m -> m));
        minuteCombo.setCellFactory(list -> comboCell(m -> m));
        datePicker.setConverter(new StringConverter<LocalDate>() {
            private final java.time.format.DateTimeFormatter f =
                    java.time.format.DateTimeFormatter.ofPattern("dd/MM/yyyy");

            @Override
            public String toString(LocalDate d) {
                return d == null ? "" : f.format(d);
            }

            @Override
            public LocalDate fromString(String s) {
                try {
                    return s == null || s.isBlank() ? null : LocalDate.parse(s.trim(), f);
                } catch (RuntimeException e) {
                    return null;
                }
            }
        });
        LocalDate today = ClienteSession.DATA.now().toLocalDate();
        datePicker.setDayCellFactory(p -> new DateCell() {
            @Override
            public void updateItem(LocalDate item, boolean empty) {
                super.updateItem(item, empty);
                setDisable(empty || item.isBefore(today));
            }
        });
        datePicker.valueProperty().addListener((o, a, b) -> refreshTimes());
        hourCombo.valueProperty().addListener((o, a, b) -> refreshMinutes());
        minuteCombo.setPromptText("");
        refreshTimes();

        if (ClienteSession.editingCode != null) {
            loadForEdit(ClienteSession.editingCode);
        } else if (ClienteSession.pending != null) {
            fill(ClienteSession.pending);
        }
    }

    private <T> ListCell<T> comboCell(java.util.function.Function<T, String> display) {
        ListCell<T> cell = new ListCell<T>() {
            @Override
            protected void updateItem(T item, boolean empty) {
                super.updateItem(item, empty);
                setText(empty || item == null ? "" : display.apply(item));
            }
        };
        cell.getStyleClass().add("time-combo-cell");
        return cell;
    }

    // ---------------------------------------------------------------- horas

    /** Rellena «Hora» con las horas de los turnos de ese día y escribe el horario debajo. */
    private void refreshTimes() {
        Integer keepHour = hourCombo.getValue();
        String keepMinute = minuteCombo.getValue();
        LocalDate date = datePicker.getValue();
        try {
            Snapshot s = ClienteSession.DATA.snapshot();
            LocalDate day = date != null ? date : s.now.toLocalDate().plusDays(1);
            times = availability.bookableTimes(s, day);
            StringJoiner shifts = new StringJoiner(" · ");
            for (Shift sh : s.shifts) {
                if (sh.appliesTo(day)) {
                    shifts.add(sh.getName() + " " + sh.getStart() + "–" + sh.getEnd());
                }
            }
            if (date == null) {
                hoursHint.setText("Elige la fecha para ver los horarios de ese día.");
            } else if (times.isEmpty()) {
                hoursHint.setText("Ese día no quedan horas para reservar. Elige otro día.");
            } else {
                hoursHint.setText("Horario ese día: " + shifts + ". Se reserva cada 15 minutos.");
            }
        } catch (IOException e) {
            times = new ArrayList<>();
            hoursHint.setText("No se han podido leer los turnos del restaurante.");
        }
        TreeSet<Integer> hours = new TreeSet<>();
        for (LocalTime t : times) {
            hours.add(t.getHour());
        }
        hourCombo.getItems().setAll(hours);
        hourCombo.setValue(keepHour != null && hours.contains(keepHour) ? keepHour : null);
        refreshMinutes();
        if (keepMinute != null && minuteCombo.getItems().contains(keepMinute)) {
            minuteCombo.setValue(keepMinute);
        }
    }

    private void actualizarIndicacionFlujo() {
        if (flowHint == null) return;
        if (editing != null) {
            flowSteps.setVisible(false);
            flowSteps.setManaged(false);
            flowHint.setVisible(false);
            flowHint.setManaged(false);
            return;
        }
        flowSteps.setVisible(true);
        flowSteps.setManaged(true);
        Integer personas = ClientValidation.parseParty(partyField.getText());
        if (personas == null || personas < 1 || personas > ClientValidation.MAX_PARTY) {
            flowSteps.getChildren().setAll(ClienteSession.flowStepper(1, "Datos", "Confirmación").getChildren());
            flowHint.setText("Si el tamaño del grupo requiere señal, se añadirá antes de confirmar.");
        } else if (depositPolicy.requiresDeposit(personas)) {
            flowSteps.getChildren().setAll(ClienteSession.flowStepper(1, "Datos", "Señal", "Confirmación").getChildren());
            flowHint.setText("Para " + personas + " personas se solicitará una señal de "
                    + ClienteSession.euros(depositPolicy.depositFor(personas)) + ".");
        } else {
            flowSteps.getChildren().setAll(ClienteSession.flowStepper(1, "Datos", "Confirmación").getChildren());
            flowHint.setText("Este grupo no requiere señal.");
        }
    }

    private void refreshMinutes() {
        String keep = minuteCombo.getValue();
        List<String> minutes = new ArrayList<>();
        Integer hour = hourCombo.getValue();
        if (hour != null) {
            for (LocalTime t : times) {
                if (t.getHour() == hour) {
                    minutes.add(String.format("%02d", t.getMinute()));
                }
            }
        }
        minuteCombo.getItems().setAll(minutes);
        minuteCombo.setValue(minutes.contains(keep) ? keep : (minutes.isEmpty() ? null : minutes.get(0)));
    }

    private LocalTime selectedTime() {
        if (hourCombo.getValue() == null || minuteCombo.getValue() == null) {
            return null;
        }
        return LocalTime.of(hourCombo.getValue(), Integer.parseInt(minuteCombo.getValue()));
    }

    private DiningZone selectedZone() {
        if (zoneGroup.getSelectedToggle() == exteriorRadio) {
            return DiningZone.TERRACE;
        }
        if (zoneGroup.getSelectedToggle() == anyRadio) {
            return null;
        }
        return DiningZone.INTERIOR;
    }

    private void selectZone(DiningZone zone) {
        if (zone == null) {
            anyRadio.setSelected(true);
        } else if (zone == DiningZone.TERRACE) {
            exteriorRadio.setSelected(true);
        } else {
            interiorRadio.setSelected(true);
        }
    }

    private void fill(BookingRequest req) {
        partyField.setText(req.getPartySize() > 0 ? String.valueOf(req.getPartySize()) : "");
        datePicker.setValue(req.getDate());
        if (req.getTime() != null) {
            hourCombo.setValue(req.getTime().getHour());
            minuteCombo.setValue(String.format("%02d", req.getTime().getMinute()));
        }
        selectZone(req.getZone());
        nameField.setText(req.getName());
        emailField.setText(req.getEmail());
        phoneField.setText(req.getPhone());
    }

    // ---------------------------------------------------------------- reserva nueva

    /** Comprueba los datos del formulario; devuelve el primer error o null. */
    private String formError(boolean withContact) {
        String e = ClientValidation.partyError(partyField.getText());
        if (e != null) {
            return e;
        }
        if (datePicker.getValue() == null) {
            return "Elige la fecha de la reserva en el calendario.";
        }
        if (selectedTime() == null) {
            return "Elige la hora y los minutos de la reserva.";
        }
        if (withContact) {
            e = ClientValidation.nameError(nameField.getText());
            if (e == null) {
                e = ClientValidation.emailError(emailField.getText());
            }
            if (e == null) {
                e = ClientValidation.phoneError(phoneField.getText());
            }
        }
        return e;
    }

    private BookingRequest buildRequest() {
        BookingRequest req = new BookingRequest();
        req.setPartySize(ClientValidation.parseParty(partyField.getText()));
        req.setDate(datePicker.getValue());
        req.setTime(selectedTime());
        req.setZone(selectedZone());
        req.setName(nameField.getText());
        req.setEmail(emailField.getText());
        req.setPhone(ClientValidation.normalizePhone(phoneField.getText()));
        return req;
    }

    private void enfocarPrimerCampoInvalido(boolean conContacto) {
        if (ClientValidation.partyError(partyField.getText()) != null) {
            partyField.requestFocus();
        } else if (datePicker.getValue() == null) {
            datePicker.requestFocus();
        } else if (selectedTime() == null) {
            hourCombo.requestFocus();
        } else if (conContacto && ClientValidation.nameError(nameField.getText()) != null) {
            nameField.requestFocus();
        } else if (conContacto && ClientValidation.emailError(emailField.getText()) != null) {
            emailField.requestFocus();
        } else if (conContacto && ClientValidation.phoneError(phoneField.getText()) != null) {
            phoneField.requestFocus();
        } else {
            hourCombo.requestFocus();
        }
    }

    private void validarAlSalir(Control campo, java.util.function.Supplier<String> validar) {
        final String[] ultimoErrorDelCampo = {null};
        campo.focusedProperty().addListener((observable, teniaFoco, tieneFoco) -> {
            if (tieneFoco) return;
            String error = validar.get();
            campo.getStyleClass().remove("field-error");
            if (error != null) {
                campo.getStyleClass().add("field-error");
                ultimoErrorDelCampo[0] = error;
                errorLabel.setText(error);
            } else if (ultimoErrorDelCampo[0] != null
                    && ultimoErrorDelCampo[0].equals(errorLabel.getText())) {
                errorLabel.setText("");
                ultimoErrorDelCampo[0] = null;
            }
        });
    }

    @FXML
    private void onCrear(ActionEvent event) {
        String error = formError(true);
        if (error == null) {
            try {
                error = reservations.slotError(datePicker.getValue(), selectedTime());
            } catch (IOException e) {
                error = "No se han podido leer los datos del restaurante: " + e.getMessage();
            }
        }
        errorLabel.setText(error == null ? "" : error);
        if (error != null) {
            enfocarPrimerCampoInvalido(true);
            return;
        }
        BookingRequest req = buildRequest();
        ClienteSession.pending = req;
        try {
            if (reservations.findTable(req) == null) {
                handleNoSpace(req);
                return;
            }
            DepositService deposits = new DepositService(ClienteSession.DATA);
            if (deposits.requiresDeposit(req.getPartySize())) {
                // Avisa antes de cambiar de pantalla: para este grupo hay que pagar una señal.
                boolean irAlPago = ClienteSession.confirm(titleLabel, "Hace falta pagar una señal",
                        "Para " + req.getPartySize() + " comensales el restaurante pide una señal de "
                        + ClienteSession.euros(deposits.amountFor(req.getPartySize())) + ".\n\n"
                        + "Al continuar pasarás a la pantalla «Pago de Señal» para terminar la reserva.",
                        "Ir al pago", "Volver");
                if (irAlPago) {
                    ClienteSession.show(titleLabel, ClienteSession.PAGO);
                }
            } else if (ReservaFlow.confirmAndSave(titleLabel, req, null)) {
                ClienteSession.show(titleLabel, ClienteSession.INICIO);
            }
        } catch (IOException e) {
            errorLabel.setText("No se han podido leer los datos del restaurante: " + e.getMessage());
        }
    }

    /** Aviso «Sin espacio libre»: horarios libres de ese día y opción de lista de espera. */
    private void handleNoSpace(BookingRequest req) throws IOException {
        ClienteSession.Dialog<SinEspacioController> d = ClienteSession.dialog(titleLabel, "SinEspacio.fxml");
        d.controller.setData(req, reservations.freeSlots(req.getDate(), req.getPartySize()));
        d.stage.showAndWait();
        switch (d.controller.getChoice()) {
            case JOIN:
                WaitlistService waitlist = new WaitlistService(ClienteSession.DATA);
                WaitlistEntry entry = waitlist.join(req);
                int position = waitlist.position(entry.getId());
                ClienteSession.info(titleLabel, "Apuntado a la lista de espera",
                        "Te has apuntado a la lista de espera para el " + ClienteSession.longDate(req.getDate())
                        + " a las " + req.getTime() + " (" + req.getPartySize() + " personas).\n\n"
                        + "Tu posición en la lista: " + position + ".\n"
                        + "Si se libera una mesa te avisaremos y tendrás " + WaitlistService.OFFER_MINUTES
                        + " minutos para aceptarla. Puedes consultarla en «Mis reservas».");
                ClienteSession.clearBooking();
                ClienteSession.show(titleLabel, ClienteSession.INICIO);
                break;
            case CANCEL:
                ClienteSession.clearBooking();
                ClienteSession.show(titleLabel, ClienteSession.INICIO);
                break;
            default:
                // «Volver»: se queda en el formulario para cambiar la hora o la zona.
                break;
        }
    }

    // ---------------------------------------------------------------- «Mi reserva»

    private void loadForEdit(String code) {
        try {
            editing = reservations.find(code);
        } catch (IOException e) {
            editing = null;
        }
        if (editing == null) {
            errorLabel.setText("No se ha encontrado la reserva " + code + ".");
            return;
        }
        titleLabel.setText("Mi reserva");
        actualizarIndicacionFlujo();
        createBox.setVisible(false);
        createBox.setManaged(false);
        editBox.setVisible(true);
        editBox.setManaged(true);
        partyField.setText(String.valueOf(editing.getPartySize()));
        datePicker.setValue(editing.getDate());
        refreshTimes();
        hourCombo.setValue(editing.getTime().getHour());
        minuteCombo.setValue(String.format("%02d", editing.getTime().getMinute()));
        selectZone(editing.getPreferredZone());
        nameField.setText(editing.getCustomerName());
        phoneField.setText(editing.getPhone());
        emailField.setText("");
        // Solo se pueden cambiar fecha, hora y personas.
        zoneBox.setDisable(true);
        nameField.setDisable(true);
        emailField.setDisable(true);
        phoneField.setDisable(true);
        emailField.setPromptText("(no se modifica)");
        boolean paid = DepositService.isPaid(editing);
        String text = "Código de reserva: " + editing.getCode() + "     Mesa: "
                + (editing.getTableId() == null || editing.getTableId().isBlank() ? "-" : editing.getTableId());
        if (paid) {
            try {
                double amount = ClienteSession.DATA.snapshot().policy.getAmountPerPerson() * editing.getPartySize();
                text += "\nSeñal: pagada (" + ClienteSession.euros(amount) + ")";
            } catch (IOException e) {
                text += "\nSeñal: pagada";
            }
        } else {
            text += "\nSeñal: esta reserva no tiene señal";
        }
        depositLabel.setText(text);
        depositLabel.setVisible(true);
        depositLabel.setManaged(true);
    }

    @FXML
    private void onConfirmarCambios(ActionEvent event) {
        if (editing == null) {
            return;
        }
        String error = formError(false);
        LocalDate date = datePicker.getValue();
        LocalTime time = selectedTime();
        if (error == null) {
            try {
                error = reservations.slotError(date, time);
            } catch (IOException e) {
                error = "No se han podido leer los datos del restaurante: " + e.getMessage();
            }
        }
        errorLabel.setText(error == null ? "" : error);
        if (error != null) {
            enfocarPrimerCampoInvalido(false);
            return;
        }
        int party = ClientValidation.parseParty(partyField.getText());
        if (date.equals(editing.getDate()) && time.equals(editing.getTime()) && party == editing.getPartySize()) {
            errorLabel.setText("No has cambiado ningún dato. Cambia la fecha, la hora o las personas y pulsa «Guardar cambios».");
            return;
        }
        String summary = "Reserva " + editing.getCode() + "\n\n"
                + "Antes: " + ClienteSession.longDate(editing.getDate()) + ", " + editing.getTime() + ", "
                + editing.getPartySize() + " personas\n"
                + "Ahora: " + ClienteSession.longDate(date) + ", " + time + ", " + party + " personas";
        if (!ClienteSession.confirm(titleLabel, "¿Guardar los cambios?", summary, "Guardar cambios", "Volver")) {
            return;
        }
        try {
            Reservation r = reservations.modify(editing.getCode(), date, time, party);
            ClienteSession.info(titleLabel, "Reserva modificada",
                    "Hemos guardado los cambios de tu reserva " + r.getCode() + ":\n"
                    + ClienteSession.longDate(r.getDate()) + " a las " + r.getTime() + ", "
                    + r.getPartySize() + " personas.");
            ClienteSession.clearBooking();
            ClienteSession.show(titleLabel, ClienteSession.MIS_RESERVAS);
        } catch (NoTableAvailableException e) {
            String alternatives;
            try {
                alternatives = ReservaFlow.freeSlotsText(reservations.freeSlots(date, party));
            } catch (IOException io) {
                alternatives = "";
            }
            ClienteSession.error(titleLabel, "No hay mesa libre para esos datos, así que la reserva no ha cambiado.\n\n"
                    + "Horarios y zonas libres ese día:\n" + alternatives);
        } catch (IOException | IllegalStateException e) {
            ClienteSession.error(titleLabel, e.getMessage());
        }
    }

    @FXML
    private void onCancelarReserva(ActionEvent event) {
        if (editing == null) {
            return;
        }
        try {
            ClienteSession.Dialog<CancelarReservaController> d =
                    ClienteSession.dialog(titleLabel, "CancelarReserva.fxml");
            d.controller.setData(editing);
            d.stage.showAndWait();
            if (d.controller.isCancelled()) {
                ClienteSession.clearBooking();
                ClienteSession.show(titleLabel, ClienteSession.MIS_RESERVAS);
            }
        } catch (IOException e) {
            ClienteSession.error(titleLabel, e.getMessage());
        }
    }

    @FXML
    private void onBack(ActionEvent event) {
        boolean wasEditing = ClienteSession.editingCode != null;
        ClienteSession.clearBooking();
        ClienteSession.show(titleLabel, wasEditing ? ClienteSession.MIS_RESERVAS : ClienteSession.INICIO);
    }
}
