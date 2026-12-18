package javafxmlapplication.views.encargado.planosala;

import java.io.IOException;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;
import javafx.fxml.FXML;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonType;
import javafx.scene.control.DatePicker;
import javafx.scene.control.Label;
import javafx.scene.control.ListCell;
import javafx.scene.control.ListView;
import javafx.scene.control.ToggleButton;
import javafx.scene.control.ToggleGroup;
import javafx.scene.control.Tooltip;
import javafx.scene.layout.FlowPane;
import javafx.scene.layout.VBox;
import javafxmlapplication.data.CsvReservationRepository;
import javafxmlapplication.data.CsvTableRepository;
import javafxmlapplication.data.DataRepository;
import javafxmlapplication.shared.model.DiningTable;
import javafxmlapplication.shared.model.DiningZone;
import javafxmlapplication.shared.model.Reservation;
import javafxmlapplication.shared.model.ReservationStatus;

/**
 * Parte 2: plano de sala y asignación de mesas.
 * Plano con el estado de cada mesa, lista de reservas del turno y detalle de la mesa elegida.
 */
public class PlanoSalaController {

    /** Estado de una mesa en un turno concreto. */
    enum TableState {
        FREE("L", "Libre", "table-free"),
        RESERVED("R", "Reservada", "table-reserved"),
        OCCUPIED("O", "Ocupada", "table-occupied"),
        CONFLICT("C", "Conflicto", "table-conflict");

        final String letter;
        final String label;
        final String styleClass;

        TableState(String letter, String label, String styleClass) {
            this.letter = letter;
            this.label = label;
            this.styleClass = styleClass;
        }
    }

    /** Las reservas antes de esta hora son del turno de comida; las demás, de cena. */
    static final LocalTime DINNER_START = LocalTime.of(17, 0);

    @FXML private DatePicker datePicker;
    @FXML private ToggleGroup shiftGroup;
    @FXML private ToggleButton lunchToggle;
    @FXML private ToggleButton dinnerToggle;
    @FXML private FlowPane interiorPane;
    @FXML private FlowPane terracePane;
    @FXML private Label statusLabel;

    @FXML private ListView<Reservation> reservationList;
    @FXML private Button assignButton;

    @FXML private Label sideHint;
    @FXML private VBox detailBox;
    @FXML private Label detailTitle;
    @FXML private Label detailInfo;
    @FXML private Label detailReservation;
    @FXML private Button arrivedButton;
    @FXML private Button noShowButton;
    @FXML private Button releaseButton;

    private final DataRepository<DiningTable> tableRepo = new CsvTableRepository();
    private final DataRepository<Reservation> reservationRepo = new CsvReservationRepository();

    private List<DiningTable> tables = new ArrayList<>();
    private List<Reservation> reservations = new ArrayList<>();
    private DiningTable selectedTable;

    @FXML
    private void initialize() {
        loadData();

        datePicker.setValue(LocalDate.now());
        // Si ya es hora de cena, se abre directamente en el turno de cena.
        if (!LocalTime.now().isBefore(DINNER_START)) {
            dinnerToggle.setSelected(true);
        }

        datePicker.valueProperty().addListener((obs, oldV, newV) -> {
            selectedTable = null;
            refresh();
        });
        shiftGroup.selectedToggleProperty().addListener((obs, oldT, newT) -> {
            if (newT == null) {
                oldT.setSelected(true);   // siempre tiene que haber un turno elegido
            } else {
                selectedTable = null;
                refresh();
            }
        });

        reservationList.setCellFactory(lv -> new ReservationCell());
        reservationList.getSelectionModel().selectedItemProperty()
                .addListener((obs, oldR, newR) -> onReservationSelected(newR));
        assignButton.setDisable(true);

        refresh();
    }

    // ---------------------------------------------------------------- datos

    private void loadData() {
        try {
            tables = tableRepo.loadAll();
            reservations = reservationRepo.loadAll();
        } catch (IOException | RuntimeException e) {
            showError("No se han podido leer los datos",
                    "Revisa los ficheros data/mesas.csv y data/reservas.csv.\n" + e.getMessage());
        }
    }

    private boolean saveReservations() {
        try {
            reservationRepo.saveAll(reservations);
            return true;
        } catch (IOException e) {
            showError("No se han podido guardar los cambios", e.getMessage());
            return false;
        }
    }

    /** Reservas activas (confirmadas o con el cliente ya en el local) de la fecha y turno elegidos. */
    List<Reservation> reservationsOfShift() {
        LocalDate date = datePicker.getValue();
        boolean dinner = dinnerToggle.isSelected();
        return reservations.stream()
                .filter(r -> r.getDate().equals(date))
                .filter(r -> r.getTime().isBefore(DINNER_START) != dinner)
                .filter(r -> r.getStatus() == ReservationStatus.CONFIRMED
                          || r.getStatus() == ReservationStatus.ARRIVED)
                .sorted((a, b) -> a.getTime().compareTo(b.getTime()))
                .collect(Collectors.toList());
    }

    List<Reservation> reservationsOfTable(DiningTable table) {
        return reservationsOfShift().stream()
                .filter(r -> table.getId().equals(r.getTableId()))
                .collect(Collectors.toList());
    }

    TableState stateOf(DiningTable table) {
        List<Reservation> own = reservationsOfTable(table);
        if (own.size() > 1) {
            return TableState.CONFLICT;
        }
        if (own.isEmpty()) {
            return TableState.FREE;
        }
        return own.get(0).getStatus() == ReservationStatus.ARRIVED
                ? TableState.OCCUPIED : TableState.RESERVED;
    }

    private DiningTable findTable(String id) {
        return tables.stream().filter(t -> t.getId().equals(id)).findFirst().orElse(null);
    }

    // ---------------------------------------------------------------- vista

    private void refresh() {
        Reservation keep = reservationList.getSelectionModel().getSelectedItem();
        List<Reservation> shift = reservationsOfShift();
        reservationList.getItems().setAll(shift);
        if (keep != null && shift.contains(keep)) {
            reservationList.getSelectionModel().select(keep);
        }

        interiorPane.getChildren().clear();
        terracePane.getChildren().clear();
        for (DiningTable t : tables) {
            Button tile = createTile(t);
            (t.getZone() == DiningZone.TERRACE ? terracePane : interiorPane).getChildren().add(tile);
        }
        showDetail();
        updateStatus();
    }

    private Button createTile(DiningTable table) {
        TableState state = stateOf(table);
        StringBuilder text = new StringBuilder();
        String letter = table.isActive() ? state.letter : "–";
        text.append(table.getId()).append("   ").append(letter).append('\n')
            .append(table.getCapacity()).append(" pers.");
        if (!table.isActive()) {
            text.append("\nInactiva");
        } else {
            List<Reservation> own = reservationsOfTable(table);
            if (!own.isEmpty()) {
                Reservation r = own.get(0);
                text.append('\n').append(r.getCustomerName()).append(" ").append(r.getTime());
            }
        }

        Button tile = new Button(text.toString());
        tile.getStyleClass().addAll("table-tile", state.styleClass);
        if (table.getCapacity() >= 6) {
            tile.getStyleClass().add("table-large");
        }
        if (!table.isActive()) {
            tile.getStyleClass().add("table-inactive");
        }
        if (table == selectedTable) {
            tile.getStyleClass().add("table-selected");
        }
        tile.setTooltip(new Tooltip("Mesa " + table.getId() + " · " + state.label));
        tile.setOnAction(e -> selectTable(table));
        return tile;
    }

    private void selectTable(DiningTable table) {
        selectedTable = table;
        refresh();
    }

    /** Al elegir una reserva con mesa, se marca su mesa en el plano. */
    private void onReservationSelected(Reservation r) {
        assignButton.setDisable(r == null);
        if (r == null) {
            return;
        }
        assignButton.setText(r.hasTable() ? "Cambiar de mesa" : "Asignar mesa");
        if (r.hasTable()) {
            DiningTable t = findTable(r.getTableId());
            if (t != null && t != selectedTable) {
                selectedTable = t;
                refresh();
            }
        }
    }

    /** Rellena el panel «Detalle de mesa» con la mesa seleccionada. */
    private void showDetail() {
        boolean has = selectedTable != null;
        sideHint.setVisible(!has);
        sideHint.setManaged(!has);
        detailBox.setVisible(has);
        detailBox.setManaged(has);
        if (!has) {
            return;
        }
        DiningTable t = selectedTable;
        TableState state = stateOf(t);
        detailTitle.setText("Mesa " + t.getId());
        String zone = t.getZone() == DiningZone.TERRACE ? "Terraza" : "Sala";
        String joinable = t.getJoinableWith().isEmpty() ? "ninguna" : String.join(", ", t.getJoinableWith());
        detailInfo.setText(zone + " · " + t.getCapacity() + " personas\n"
                + "Estado: " + (t.isActive() ? state.label : "Inactiva") + "\n"
                + "Se puede unir con: " + joinable);

        List<Reservation> own = reservationsOfTable(t);
        Reservation r = own.isEmpty() ? null : own.get(0);
        if (r == null) {
            detailReservation.setText("Sin reserva asignada en este turno.");
        } else {
            StringBuilder sb = new StringBuilder();
            if (own.size() > 1) {
                sb.append("¡Atención! Esta mesa tiene ").append(own.size())
                  .append(" reservas en el mismo turno.\n\n");
            }
            sb.append(r.getCode()).append(" · ").append(r.getCustomerName()).append('\n')
              .append(r.getTime()).append(" · ").append(r.getPartySize()).append(" comensales\n")
              .append("Tel. ").append(r.getPhone());
            if (!r.getNotes().isBlank()) {
                sb.append('\n').append("Observaciones: ").append(r.getNotes());
            }
            detailReservation.setText(sb.toString());
        }
        arrivedButton.setDisable(r == null || r.getStatus() == ReservationStatus.ARRIVED);
        noShowButton.setDisable(r == null || r.getStatus() == ReservationStatus.ARRIVED);
        releaseButton.setDisable(r == null);
    }

    private void updateStatus() {
        List<Reservation> shift = reservationsOfShift();
        long withoutTable = shift.stream().filter(r -> !r.hasTable()).count();
        long free = tables.stream()
                .filter(DiningTable::isActive)
                .filter(t -> stateOf(t) == TableState.FREE).count();
        statusLabel.setText(shift.size() + " reservas en el turno · "
                + withoutTable + " sin mesa · " + free + " mesas libres");
    }

    // ---------------------------------------------------------------- acciones

    @FXML
    private void onAssign() {
        // Se completa en el paso 4: «Elegir mesa» y «Aviso de conflicto».
        Alert info = new Alert(Alert.AlertType.INFORMATION);
        info.setTitle("Asignar mesa");
        info.setHeaderText(null);
        info.setContentText("La asignación de mesa se añade en el siguiente paso.");
        info.showAndWait();
    }

    @FXML
    private void onArrived() {
        Reservation r = currentTableReservation();
        if (r != null) {
            r.setStatus(ReservationStatus.ARRIVED);
            saveReservations();
            refresh();
        }
    }

    @FXML
    private void onNoShow() {
        Reservation r = currentTableReservation();
        if (r != null && confirm("Marcar como no presentado",
                r.getCustomerName() + " (" + r.getTime() + ") se marcará como no presentado "
                + "y la mesa " + selectedTable.getId() + " quedará libre.")) {
            r.setStatus(ReservationStatus.NO_SHOW);
            r.setTableId(null);
            saveReservations();
            refresh();
        }
    }

    @FXML
    private void onRelease() {
        Reservation r = currentTableReservation();
        if (r != null && confirm("Liberar mesa",
                "La reserva de " + r.getCustomerName() + " se quedará sin mesa asignada.")) {
            r.setTableId(null);
            saveReservations();
            refresh();
        }
    }

    private Reservation currentTableReservation() {
        if (selectedTable == null) {
            return null;
        }
        List<Reservation> own = reservationsOfTable(selectedTable);
        return own.isEmpty() ? null : own.get(0);
    }

    // ---------------------------------------------------------------- utilidades

    private boolean confirm(String title, String text) {
        Alert alert = new Alert(Alert.AlertType.CONFIRMATION, text, ButtonType.OK, ButtonType.CANCEL);
        alert.setTitle(title);
        alert.setHeaderText(null);
        Optional<ButtonType> res = alert.showAndWait();
        return res.isPresent() && res.get() == ButtonType.OK;
    }

    private void showError(String header, String content) {
        Alert alert = new Alert(Alert.AlertType.ERROR);
        alert.setTitle("Plano de sala");
        alert.setHeaderText(header);
        alert.setContentText(content);
        alert.showAndWait();
    }

    /** Fila de la lista de reservas: hora, nombre, comensales y mesa. */
    private static class ReservationCell extends ListCell<Reservation> {
        @Override
        protected void updateItem(Reservation r, boolean empty) {
            super.updateItem(r, empty);
            getStyleClass().remove("no-table");
            if (empty || r == null) {
                setText(null);
                return;
            }
            String table = r.hasTable() ? "Mesa " + r.getTableId() : "Sin mesa";
            String zone = r.getPreferredZone() == null ? ""
                    : (r.getPreferredZone() == DiningZone.TERRACE ? " · Terraza" : " · Sala");
            String arrived = r.getStatus() == ReservationStatus.ARRIVED ? " · Llegó" : "";
            setText(r.getTime() + "  " + r.getCustomerName() + " · " + r.getPartySize() + " pers."
                    + zone + "\n" + table + arrived);
            if (!r.hasTable()) {
                getStyleClass().add("no-table");
            }
        }
    }
}
