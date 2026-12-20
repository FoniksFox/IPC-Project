package javafxmlapplication.views.encargado.planosala;

import java.io.IOException;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.stream.Collectors;
import javafx.fxml.FXML;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonBar.ButtonData;
import javafx.scene.control.ButtonType;
import javafx.scene.control.ChoiceDialog;
import javafx.scene.control.ComboBox;
import javafx.scene.control.DatePicker;
import javafx.scene.control.Label;
import javafx.scene.control.ListCell;
import javafx.scene.control.ListView;
import javafx.scene.control.TextField;
import javafx.scene.control.ToggleButton;
import javafx.scene.control.ToggleGroup;
import javafx.scene.control.Tooltip;
import javafx.scene.layout.FlowPane;
import javafx.scene.layout.HBox;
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
 *
 * Contenedores (entrega 2): Plano de sala ►► Reservas del turno ►► Detalle de mesa,
 * ► Elegir mesa ► Aviso de conflicto.
 *
 * Dos mesas unidas se guardan en la reserva como "M3+M4".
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

    static final String ZONE_ALL = "Todas";
    static final String ZONE_INTERIOR = "Interior";
    static final String ZONE_TERRACE = "Terraza";

    // Barra superior y plano
    @FXML private DatePicker datePicker;
    @FXML private ToggleGroup shiftGroup;
    @FXML private ToggleButton lunchToggle;
    @FXML private ToggleButton dinnerToggle;
    @FXML private ComboBox<String> zoneFilter;
    @FXML private HBox chooseBanner;
    @FXML private Label chooseLabel;
    @FXML private VBox interiorBox;
    @FXML private VBox terraceBox;
    @FXML private FlowPane interiorPane;
    @FXML private FlowPane terracePane;
    @FXML private Label statusLabel;

    // Reservas del turno
    @FXML private TextField searchField;
    @FXML private ListView<Reservation> reservationList;
    @FXML private Button assignButton;

    // Detalle de mesa
    @FXML private Label sideHint;
    @FXML private VBox detailBox;
    @FXML private Label detailTitle;
    @FXML private Label detailInfo;
    @FXML private Label detailReservation;
    @FXML private Button tableActionButton;
    @FXML private Button releaseButton;

    private final DataRepository<DiningTable> tableRepo = new CsvTableRepository();
    private final DataRepository<Reservation> reservationRepo = new CsvReservationRepository();

    private List<DiningTable> tables = new ArrayList<>();
    private List<Reservation> reservations = new ArrayList<>();
    private DiningTable selectedTable;
    /** Reserva a la que se está buscando mesa (modo «Elegir mesa»), o null. */
    private Reservation choosingFor;
    /** Evita que la selección de la lista vuelva a refrescar mientras se redibuja. */
    private boolean refreshing;

    @FXML
    private void initialize() {
        loadData();

        datePicker.setValue(LocalDate.now());
        // Si ya es hora de cena, se abre directamente en el turno de cena.
        if (!LocalTime.now().isBefore(DINNER_START)) {
            dinnerToggle.setSelected(true);
        }
        zoneFilter.getItems().setAll(ZONE_ALL, ZONE_INTERIOR, ZONE_TERRACE);
        zoneFilter.setValue(ZONE_ALL);

        datePicker.valueProperty().addListener((obs, oldV, newV) -> resetAndRefresh());
        shiftGroup.selectedToggleProperty().addListener((obs, oldT, newT) -> {
            if (newT == null) {
                oldT.setSelected(true);   // siempre tiene que haber un turno elegido
            } else {
                resetAndRefresh();
            }
        });
        zoneFilter.valueProperty().addListener((obs, oldV, newV) -> refresh());
        searchField.textProperty().addListener((obs, oldV, newV) -> refresh());

        reservationList.setCellFactory(lv -> new ReservationCell());
        reservationList.getSelectionModel().selectedItemProperty()
                .addListener((obs, oldR, newR) -> onReservationSelected(newR));
        assignButton.setDisable(true);

        refresh();
    }

    private void resetAndRefresh() {
        selectedTable = null;
        choosingFor = null;
        refresh();
    }

    // ================================================================= datos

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

    /** Reservas activas (confirmadas o con el cliente ya en el local) del día y turno elegidos. */
    List<Reservation> reservationsOfShift() {
        LocalDate date = datePicker.getValue();
        boolean dinner = dinnerToggle.isSelected();
        return reservations.stream()
                .filter(r -> r.getDate().equals(date))
                .filter(r -> r.getTime().isBefore(DINNER_START) != dinner)
                .filter(r -> r.getStatus() == ReservationStatus.CONFIRMED
                          || r.getStatus() == ReservationStatus.ARRIVED)
                .sorted(Comparator.comparing(Reservation::getTime))
                .collect(Collectors.toList());
    }

    /** Códigos de mesa de una reserva ("M3+M4" son dos mesas unidas). */
    static List<String> tableIdsOf(Reservation r) {
        return r.hasTable() ? Arrays.asList(r.getTableId().split("\\+")) : new ArrayList<>();
    }

    List<Reservation> reservationsOfTable(DiningTable table) {
        return reservationsOfShift().stream()
                .filter(r -> tableIdsOf(r).contains(table.getId()))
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

    private boolean isFree(DiningTable t) {
        return t.isActive() && reservationsOfTable(t).isEmpty();
    }

    private boolean zoneVisible(DiningZone zone) {
        String z = zoneFilter.getValue();
        return z == null || ZONE_ALL.equals(z)
                || (ZONE_TERRACE.equals(z) == (zone == DiningZone.TERRACE));
    }

    // ================================================================= elegir mesa: opciones

    /**
     * Una opción de mesa para una reserva: una mesa sola o dos mesas que se pueden unir.
     */
    static final class TableOption {
        final List<DiningTable> tables;

        TableOption(DiningTable... t) {
            this.tables = Arrays.asList(t);
        }

        int capacity() {
            return tables.stream().mapToInt(DiningTable::getCapacity).sum();
        }

        String id() {
            return tables.stream().map(DiningTable::getId).collect(Collectors.joining("+"));
        }

        String label() {
            return tables.size() == 1 ? tables.get(0).getId()
                    : tables.get(0).getId() + " y " + tables.get(1).getId();
        }

        DiningZone zone() {
            return tables.get(0).getZone();
        }
    }

    /**
     * Todas las opciones libres con sitio para la reserva, de mejor a peor:
     * primero las de la zona pedida, luego las mesas solas y, por último, las más ajustadas.
     */
    List<TableOption> options(Reservation r) {
        List<TableOption> list = new ArrayList<>();
        List<String> current = tableIdsOf(r);
        for (DiningTable t : tables) {
            if (!isFree(t) || current.contains(t.getId())) {
                continue;
            }
            if (t.getCapacity() >= r.getPartySize()) {
                list.add(new TableOption(t));
            }
            for (String otherId : t.getJoinableWith()) {
                DiningTable o = findTable(otherId);
                // cada pareja una sola vez, y solo si ninguna de las dos basta sola
                if (o != null && t.getId().compareTo(o.getId()) < 0 && isFree(o)
                        && !current.contains(o.getId()) && o.getZone() == t.getZone()
                        && t.getCapacity() < r.getPartySize() && o.getCapacity() < r.getPartySize()
                        && t.getCapacity() + o.getCapacity() >= r.getPartySize()) {
                    list.add(new TableOption(t, o));
                }
            }
        }
        list.sort(Comparator
                .comparing((TableOption op) -> op.zone() != r.getPreferredZone())
                .thenComparing(op -> op.tables.size())
                .thenComparingInt(TableOption::capacity));
        return list;
    }

    /** Mejor opción que incluye esta mesa, o null si la mesa no sirve para la reserva. */
    TableOption optionWith(DiningTable t, Reservation r) {
        return options(r).stream().filter(op -> op.tables.contains(t)).findFirst().orElse(null);
    }

    // ================================================================= vista

    private void refresh() {
        refreshing = true;
        Reservation keep = reservationList.getSelectionModel().getSelectedItem();
        String q = searchField.getText() == null ? "" : searchField.getText().trim().toLowerCase(Locale.ROOT);
        List<Reservation> shown = reservationsOfShift().stream()
                .filter(r -> q.isEmpty()
                        || r.getCustomerName().toLowerCase(Locale.ROOT).contains(q)
                        || r.getPhone().contains(q)
                        || r.getCode().toLowerCase(Locale.ROOT).contains(q))
                .collect(Collectors.toList());
        reservationList.getItems().setAll(shown);
        if (keep != null && shown.contains(keep)) {
            reservationList.getSelectionModel().select(keep);
        }
        refreshing = false;
        updateAssignButton();

        interiorPane.getChildren().clear();
        terracePane.getChildren().clear();
        for (DiningTable t : tables) {
            (t.getZone() == DiningZone.TERRACE ? terracePane : interiorPane).getChildren().add(createTile(t));
        }
        boolean showInterior = zoneVisible(DiningZone.INTERIOR);
        boolean showTerrace = zoneVisible(DiningZone.TERRACE);
        interiorBox.setVisible(showInterior);
        interiorBox.setManaged(showInterior);
        terraceBox.setVisible(showTerrace);
        terraceBox.setManaged(showTerrace);

        chooseBanner.setVisible(choosingFor != null);
        chooseBanner.setManaged(choosingFor != null);
        if (choosingFor != null) {
            long n = tables.stream().filter(t -> optionWith(t, choosingFor) != null).count();
            String action = choosingFor.hasTable() ? "Cambiar de mesa a " : "Elegir mesa para ";
            chooseLabel.setText(action + choosingFor.getCustomerName() + " · "
                    + choosingFor.getPartySize() + " comensales · " + choosingFor.getTime() + "\n"
                    + (n == 0 ? "No hay ninguna mesa libre con sitio suficiente."
                              : "Pulsa una de las mesas con borde discontinuo."));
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
                if (tableIdsOf(r).size() > 1) {
                    text.append("\nUnida (").append(r.getTableId()).append(")");
                }
            }
        }

        Button tile = new Button();
        tile.getStyleClass().addAll("table-tile", state.styleClass);
        if (table.getCapacity() >= 6) {
            tile.getStyleClass().add("table-large");
        }
        if (!table.isActive()) {
            tile.getStyleClass().add("table-inactive");
        }
        if (choosingFor != null) {
            TableOption op = optionWith(table, choosingFor);
            if (op != null) {
                tile.getStyleClass().add("table-candidate");
                if (op.tables.size() == 1) {
                    text.append("\n✓ Asignable");
                } else {
                    DiningTable other = op.tables.get(0) == table ? op.tables.get(1) : op.tables.get(0);
                    text.append("\n✓ Unir a ").append(other.getId());
                }
            } else {
                tile.getStyleClass().add("table-not-candidate");
            }
        } else if (table == selectedTable) {
            tile.getStyleClass().add("table-selected");
        }
        tile.setText(text.toString());
        tile.setTooltip(new Tooltip("Mesa " + table.getId() + " · " + state.label));
        tile.setOnAction(e -> {
            if (choosingFor != null) {
                chooseTable(table);
            } else {
                selectedTable = table;
                refresh();
            }
        });
        return tile;
    }

    /** Al elegir una reserva con mesa, se marca su mesa en el plano. */
    private void onReservationSelected(Reservation r) {
        if (refreshing) {
            return;
        }
        updateAssignButton();
        if (r == null) {
            return;
        }
        if (choosingFor != null && choosingFor != r) {
            choosingFor = r;          // se cambia la reserva para la que se busca mesa
            refresh();
            return;
        }
        if (r.hasTable()) {
            DiningTable t = findTable(tableIdsOf(r).get(0));
            if (t != null && t != selectedTable) {
                selectedTable = t;
                refresh();
            }
        }
    }

    private void updateAssignButton() {
        Reservation r = reservationList.getSelectionModel().getSelectedItem();
        assignButton.setDisable(r == null);
        // Cambio tras la evaluación: si la reserva ya tiene mesa, el botón pasa a «Cambiar de mesa».
        assignButton.setText(r != null && r.hasTable() ? "Cambiar de mesa" : "Asignar mesa");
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
        String zone = t.getZone() == DiningZone.TERRACE ? "Terraza" : "Interior";
        String joinable = t.getJoinableWith().isEmpty() ? "ninguna" : String.join(", ", t.getJoinableWith());
        detailInfo.setText(zone + " · aforo máximo " + t.getCapacity() + " personas\n"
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
            if (tableIdsOf(r).size() > 1) {
                sb.append('\n').append("Mesas unidas: ").append(String.join(" y ", tableIdsOf(r)));
            }
            if (!r.getNotes().isBlank()) {
                sb.append('\n').append("Observaciones: ").append(r.getNotes());
            }
            detailReservation.setText(sb.toString());
        }
        // Mesa libre: «Asignar reserva». Mesa con reserva: «Cambiar de mesa».
        tableActionButton.setText(r == null ? "Asignar reserva" : "Cambiar de mesa");
        tableActionButton.setDisable(!t.isActive() || choosingFor != null);
        releaseButton.setDisable(r == null || choosingFor != null);
    }

    private void updateStatus() {
        List<Reservation> shift = reservationsOfShift();
        long withoutTable = shift.stream().filter(r -> !r.hasTable()).count();
        long free = tables.stream().filter(this::isFree).count();
        statusLabel.setText(shift.size() + " reservas en el turno · "
                + withoutTable + " sin mesa · " + free + " mesas libres");
    }

    // ================================================================= acciones

    /** Botón del panel «Reservas del turno»: entra en «Elegir mesa» para la reserva elegida. */
    @FXML
    private void onAssign() {
        Reservation r = reservationList.getSelectionModel().getSelectedItem();
        if (r != null) {
            startChoosing(r);
        }
    }

    private void startChoosing(Reservation r) {
        choosingFor = r;
        selectedTable = null;
        refresh();
    }

    @FXML
    private void onCancelChoose() {
        choosingFor = null;
        refresh();
    }

    /** Botón del «Detalle de mesa»: asignar una reserva a la mesa libre, o cambiar la reserva de mesa. */
    @FXML
    private void onTableAction() {
        DiningTable t = selectedTable;
        if (t == null) {
            return;
        }
        List<Reservation> own = reservationsOfTable(t);
        if (!own.isEmpty()) {
            startChoosing(own.get(0));
            return;
        }
        // Mesa libre: reservas del turno sin mesa que caben en ella.
        List<Reservation> fit = reservationsOfShift().stream()
                .filter(r -> !r.hasTable() && r.getPartySize() <= t.getCapacity())
                .collect(Collectors.toList());
        if (fit.isEmpty()) {
            showWarning("Asignar reserva", "No hay reservas sin mesa en este turno para "
                    + t.getCapacity() + " personas o menos.");
            return;
        }
        ChoiceDialog<Reservation> dialog = new ChoiceDialog<>(fit.get(0), fit);
        dialog.setTitle("Asignar reserva");
        dialog.setHeaderText("¿Qué reserva quieres asignar a la mesa " + t.getId() + "?");
        dialog.setContentText("Reserva:");
        dialog.showAndWait().ifPresent(r -> confirmAndAssign(r, new TableOption(t)));
    }

    /** Pulsación sobre una mesa en el modo «Elegir mesa». */
    private void chooseTable(DiningTable t) {
        Reservation r = choosingFor;
        if (!t.isActive()) {
            showWarning("Mesa no disponible", "La mesa " + t.getId() + " está inactiva y no se puede asignar.");
            return;
        }
        if (tableIdsOf(r).contains(t.getId())) {
            showWarning("Misma mesa", r.getCustomerName() + " ya tiene asignada la mesa " + t.getId() + ".");
            return;
        }
        List<Reservation> own = reservationsOfTable(t);
        if (!own.isEmpty()) {
            showConflict(t, own.get(0), r);
            return;
        }
        TableOption op = optionWith(t, r);
        if (op == null) {
            List<TableOption> all = options(r);
            String alt = all.isEmpty() ? "No queda ninguna mesa libre con sitio suficiente en este turno."
                    : "Mesas con sitio: " + all.stream().map(TableOption::label)
                            .collect(Collectors.joining(", ")) + ".";
            showWarning("Mesa demasiado pequeña", "La mesa " + t.getId() + " es para " + t.getCapacity()
                    + " personas y la reserva es de " + r.getPartySize() + ".\n" + alt);
            return;
        }
        confirmAndAssign(r, op);
    }

    /** Pide confirmación con el resumen del cambio y, si se acepta, asigna. */
    private void confirmAndAssign(Reservation r, TableOption op) {
        String before = r.hasTable() ? String.join(" y ", tableIdsOf(r)) : "sin mesa";
        Alert alert = new Alert(Alert.AlertType.CONFIRMATION);
        alert.setTitle(r.hasTable() ? "Cambiar de mesa" : "Asignar mesa");
        alert.setHeaderText(r.hasTable() ? "¿Cambiar la reserva de mesa?" : "¿Asignar esta mesa?");
        alert.setContentText("Reserva: " + r.getCode() + " · " + r.getCustomerName() + " · "
                + r.getPartySize() + " comensales · " + r.getTime() + "\n"
                + "Mesa anterior: " + before + "\n"
                + "Mesa nueva: " + op.label() + " (" + op.capacity() + " personas"
                + (op.tables.size() > 1 ? ", mesas unidas" : "") + ")");
        ButtonType ok = new ButtonType("Asignar " + op.label(), ButtonData.OK_DONE);
        alert.getButtonTypes().setAll(ok, new ButtonType("Cancelar", ButtonData.CANCEL_CLOSE));
        Optional<ButtonType> res = alert.showAndWait();
        if (res.isPresent() && res.get() == ok) {
            assign(r, op);
        }
    }

    /** «Aviso de conflicto»: la mesa ya está asignada. Propone hasta 3 opciones libres. */
    private void showConflict(DiningTable t, Reservation other, Reservation r) {
        Alert alert = new Alert(Alert.AlertType.WARNING);
        alert.setTitle("Aviso de conflicto");
        alert.setHeaderText("La mesa " + t.getId() + " ya está asignada");
        List<TableOption> all = options(r);
        List<TableOption> shown = all.subList(0, Math.min(3, all.size()));
        String text = "Asignada a: " + other.getCustomerName() + " · " + other.getTime()
                + " · " + other.getPartySize() + " personas.";
        text += shown.isEmpty() ? "\n\nNo queda ninguna mesa libre con sitio para "
                + r.getPartySize() + " personas en este turno."
                : "\n\nMesas libres sugeridas para " + r.getCustomerName()
                  + " (" + r.getPartySize() + " comensales):";
        alert.setContentText(text);

        // Cambio tras la evaluación: el botón dice «Asignar M3» en lugar de «Elegir».
        List<ButtonType> buttons = new ArrayList<>();
        for (TableOption op : shown) {
            buttons.add(new ButtonType("Asignar " + op.label(), ButtonData.OTHER));
        }
        alert.getButtonTypes().setAll(buttons);
        alert.getButtonTypes().add(new ButtonType("Cancelar", ButtonData.CANCEL_CLOSE));

        Optional<ButtonType> res = alert.showAndWait();
        if (res.isPresent() && buttons.contains(res.get())) {
            assign(r, shown.get(buttons.indexOf(res.get())));
        }
    }

    private void assign(Reservation r, TableOption op) {
        String previous = r.getTableId();
        r.setTableId(op.id());
        if (!saveReservations()) {
            r.setTableId(previous);
            return;
        }
        choosingFor = null;
        selectedTable = op.tables.get(0);
        refresh();
        reservationList.getSelectionModel().select(r);
        statusLabel.setText((op.tables.size() == 1 ? "Mesa " + op.label() + " asignada a "
                                                   : "Mesas " + op.label() + " unidas y asignadas a ")
                + r.getCustomerName()
                + (previous == null ? "" : " (antes " + previous.replace("+", " y ") + ")")
                + ".   " + statusLabel.getText());
    }

    @FXML
    private void onRelease() {
        DiningTable t = selectedTable;
        List<Reservation> own = t == null ? new ArrayList<>() : reservationsOfTable(t);
        if (own.isEmpty()) {
            return;
        }
        Reservation r = own.get(0);
        Alert alert = new Alert(Alert.AlertType.CONFIRMATION);
        alert.setTitle("Liberar mesa");
        alert.setHeaderText("¿Liberar la mesa " + t.getId() + "?");
        alert.setContentText("La reserva de " + r.getCustomerName() + " (" + r.getTime()
                + ") se quedará sin mesa asignada y aparecerá destacada en Reservas del turno.");
        ButtonType ok = new ButtonType("Liberar mesa", ButtonData.OK_DONE);
        alert.getButtonTypes().setAll(ok, new ButtonType("Cancelar", ButtonData.CANCEL_CLOSE));
        Optional<ButtonType> res = alert.showAndWait();
        if (res.isPresent() && res.get() == ok) {
            String previous = r.getTableId();
            r.setTableId(null);
            if (!saveReservations()) {
                r.setTableId(previous);
            }
            refresh();
        }
    }

    // ================================================================= utilidades

    private void showWarning(String header, String content) {
        Alert alert = new Alert(Alert.AlertType.WARNING);
        alert.setTitle("Plano de sala");
        alert.setHeaderText(header);
        alert.setContentText(content);
        alert.showAndWait();
    }

    private void showError(String header, String content) {
        Alert alert = new Alert(Alert.AlertType.ERROR);
        alert.setTitle("Plano de sala");
        alert.setHeaderText(header);
        alert.setContentText(content);
        alert.showAndWait();
    }

    /** Fila de la lista de reservas: hora, nombre, comensales, zona y mesa. */
    private static class ReservationCell extends ListCell<Reservation> {
        @Override
        protected void updateItem(Reservation r, boolean empty) {
            super.updateItem(r, empty);
            getStyleClass().remove("no-table");
            if (empty || r == null) {
                setText(null);
                return;
            }
            String table = r.hasTable() ? "Mesa " + r.getTableId().replace("+", " y ") : "Sin mesa";
            String zone = r.getPreferredZone() == null ? ""
                    : (r.getPreferredZone() == DiningZone.TERRACE ? " · Terraza" : " · Interior");
            String arrived = r.getStatus() == ReservationStatus.ARRIVED ? " · Llegó" : "";
            setText(r.getTime() + "  " + r.getCustomerName() + " · " + r.getPartySize() + " pers."
                    + zone + "\n" + r.getCode() + " · " + table + arrived);
            if (!r.hasTable()) {
                getStyleClass().add("no-table");
            }
        }
    }
}
