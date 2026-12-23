package javafxmlapplication.views.encargado.configuracion;

import java.io.IOException;
import java.time.DayOfWeek;
import java.time.DateTimeException;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.format.TextStyle;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.EnumSet;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.function.Supplier;
import java.util.stream.Collectors;
import javafx.collections.FXCollections;
import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonType;
import javafx.scene.control.CheckBox;
import javafx.scene.control.ComboBox;
import javafx.scene.control.DatePicker;
import javafx.scene.control.Dialog;
import javafx.scene.control.Label;
import javafx.scene.Node;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextArea;
import javafx.scene.control.TextField;
import javafx.scene.control.TextFormatter;
import javafx.scene.control.Tooltip;
import javafx.scene.control.ToggleButton;
import javafx.scene.control.ToggleGroup;
import javafx.scene.control.cell.PropertyValueFactory;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;
import javafx.stage.Window;
import javafxmlapplication.shared.model.DepositPolicy;
import javafxmlapplication.shared.model.DiningTable;
import javafxmlapplication.shared.model.DiningZone;
import javafxmlapplication.shared.model.Reservation;
import javafxmlapplication.shared.model.ReservationStatus;
import javafxmlapplication.shared.model.Shift;
import javafxmlapplication.shared.model.WaitlistEntry;
import javafxmlapplication.shared.service.AvailabilityService;
import javafxmlapplication.shared.service.ClientValidation;
import javafxmlapplication.shared.service.RestaurantData;

public class ConfiguracionController {

    private static final List<DayOfWeek> DIAS = Arrays.asList(DayOfWeek.values());
    private static final List<String> ETIQUETAS_DIAS = Arrays.asList("Lu", "Ma", "Mi", "Ju", "Vi", "Sá", "Do");
    private final RestaurantData datos = new RestaurantData();
    private List<DiningTable> mesas = new ArrayList<>();
    private List<Reservation> reservas = new ArrayList<>();
    private List<WaitlistEntry> listaEspera = new ArrayList<>();
    private LocalDate fechaActual = LocalDate.now();
    private List<Shift> turnos = new ArrayList<>();
    private DepositPolicy politica = new DepositPolicy();
    private final ToggleGroup seccionesGrupo = new ToggleGroup();

    @FXML private ToggleButton mesasTab;
    @FXML private ToggleButton turnosTab;
    @FXML private ToggleButton senalTab;
    @FXML private VBox seccionMesas;
    @FXML private VBox seccionTurnos;
    @FXML private VBox seccionSenal;
    @FXML private Label estadoTurnos;
    @FXML private TableView<DiningTable> tablaInterior;
    @FXML private TableView<DiningTable> tablaTerraza;
    @FXML private TableColumn<DiningTable, String> colMesaInterior;
    @FXML private TableColumn<DiningTable, Integer> colAforoInterior;
    @FXML private TableColumn<DiningTable, String> colEstadoInterior;
    @FXML private TableColumn<DiningTable, String> colReservaInterior;
    @FXML private TableColumn<DiningTable, String> colMesaTerraza;
    @FXML private TableColumn<DiningTable, Integer> colAforoTerraza;
    @FXML private TableColumn<DiningTable, String> colEstadoTerraza;
    @FXML private TableColumn<DiningTable, String> colReservaTerraza;
    @FXML private VBox listaTurnos;
    @FXML private Label resumen;
    @FXML private VBox detalleMesaContenido;
    @FXML private Button editarMesa;
    @FXML private Button unirMesas;
    @FXML private Button eliminarMesa;
    @FXML private CheckBox senalActiva;
    @FXML private TextField importeSenal;
    @FXML private TextField minimoSenal;
    @FXML private TextField horasCancelacion;
    @FXML private Label estadoSenal;
    @FXML private Button guardarSenalButton;
    @FXML private Button restablecerSenalButton;

    @FXML
    private void initialize() {
        mesasTab.setToggleGroup(seccionesGrupo);
        turnosTab.setToggleGroup(seccionesGrupo);
        senalTab.setToggleGroup(seccionesGrupo);
        senalActiva.selectedProperty().addListener((obs, oldValue, newValue) -> cambiosSenal());
        importeSenal.textProperty().addListener((obs, oldValue, newValue) -> cambiosSenal());
        minimoSenal.textProperty().addListener((obs, oldValue, newValue) -> cambiosSenal());
        horasCancelacion.textProperty().addListener((obs, oldValue, newValue) -> cambiosSenal());
        importeSenal.setTextFormatter(new TextFormatter<String>(change
                -> change.getControlNewText().matches("\\d{0,6}([.,]\\d{0,2})?") ? change : null));
        minimoSenal.setTextFormatter(new TextFormatter<String>(change
                -> change.getControlNewText().matches("\\d{0,3}") ? change : null));
        horasCancelacion.setTextFormatter(new TextFormatter<String>(change
                -> change.getControlNewText().matches("\\d{0,3}") ? change : null));
        colMesaInterior.setCellValueFactory(c -> new javafx.beans.property.ReadOnlyStringWrapper(c.getValue().getDisplayId()));
        colAforoInterior.setCellValueFactory(new PropertyValueFactory<>("capacity"));
        colEstadoInterior.setCellValueFactory(c -> new javafx.beans.property.ReadOnlyStringWrapper(estadoMesa(c.getValue())));
        colReservaInterior.setCellValueFactory(c -> new javafx.beans.property.ReadOnlyStringWrapper(textoReservaActiva(c.getValue())));
        colMesaTerraza.setCellValueFactory(c -> new javafx.beans.property.ReadOnlyStringWrapper(c.getValue().getDisplayId()));
        colAforoTerraza.setCellValueFactory(new PropertyValueFactory<>("capacity"));
        colEstadoTerraza.setCellValueFactory(c -> new javafx.beans.property.ReadOnlyStringWrapper(estadoMesa(c.getValue())));
        colReservaTerraza.setCellValueFactory(c -> new javafx.beans.property.ReadOnlyStringWrapper(textoReservaActiva(c.getValue())));
        tablaInterior.getSelectionModel().selectedItemProperty().addListener((obs, anterior, mesa) -> {
            if (mesa != null) tablaTerraza.getSelectionModel().clearSelection();
            actualizarDetalleMesa(mesa != null ? mesa : tablaTerraza.getSelectionModel().getSelectedItem());
        });
        tablaTerraza.getSelectionModel().selectedItemProperty().addListener((obs, anterior, mesa) -> {
            if (mesa != null) tablaInterior.getSelectionModel().clearSelection();
            actualizarDetalleMesa(mesa != null ? mesa : tablaInterior.getSelectionModel().getSelectedItem());
        });
        cargar();
        mostrarMesas();
    }

    private void cargar() {
        try {
            RestaurantData.Snapshot snapshot = datos.snapshot();
            mesas = new ArrayList<>(snapshot.tables);
            reservas = new ArrayList<>(snapshot.reservations);
            listaEspera = new ArrayList<>(snapshot.waitlist);
            fechaActual = snapshot.now.toLocalDate();
            turnos = new ArrayList<>(snapshot.shifts);
            politica = snapshot.policy;
            actualizarTablas();
            actualizarTurnos();
            mostrarPolitica();
            actualizarResumenMesas();
            cambiosSenal();
        } catch (IOException ex) {
            error("No se pudo cargar la configuración", ex.getMessage());
        }
    }

    @FXML private void mostrarMesas() { mostrar(seccionMesas, mesasTab); }
    @FXML private void mostrarTurnos() { mostrar(seccionTurnos, turnosTab); }
    @FXML private void mostrarSenal() { mostrar(seccionSenal, senalTab); }

    private void mostrar(VBox seccion, ToggleButton tab) {
        seccionMesas.setVisible(seccion == seccionMesas);
        seccionMesas.setManaged(seccion == seccionMesas);
        seccionTurnos.setVisible(seccion == seccionTurnos);
        seccionTurnos.setManaged(seccion == seccionTurnos);
        seccionSenal.setVisible(seccion == seccionSenal);
        seccionSenal.setManaged(seccion == seccionSenal);
        tab.setSelected(true);
    }

    private void actualizarDetalleMesa(DiningTable mesa) {
        boolean seleccionada = mesa != null;
        if (!seleccionada) {
            editarMesa.setDisable(true);
            unirMesas.setDisable(true);
            eliminarMesa.setDisable(true);
            detalleMesaContenido.getChildren().setAll(new Label("Selecciona una mesa para ver sus detalles."));
            return;
        }
        boolean reservaActiva = tieneReservaActiva(mesa);
        boolean ofertaActiva = tieneOfertaActiva(mesa);
        boolean esComponente = esComponenteDeUnion(mesa);
        editarMesa.setDisable(esComponente);
        unirMesas.setDisable(mesa.isCombination() || !mesa.isActive());
        eliminarMesa.setDisable(esComponente || reservaActiva || ofertaActiva);
        String estadoMesa = estadoMesa(mesa);
        Label resumenMesa = new Label(mesa.getDisplayId() + " · " + mesa.getCapacity()
                + " pers. · " + zonaTexto(mesa.getZone())
                + "\n" + estadoMesa
                + (mesa.isCombination() ? "\nUnión de: " + String.join(" y ", mesa.getComponentIds())
                : "\nPuede unirse con cualquier mesa libre de la misma zona.")
                + (mesa.isCombination() ? "\nVigencia: " + textoRango(mesa) : "")
                + "\n\nDetalles:\n" + (mesa.getDescription().isBlank()
                        ? "Sin detalles añadidos." : mesa.getDescription()));
        resumenMesa.setWrapText(true);
        resumenMesa.getStyleClass().add("table-detail-text");
        detalleMesaContenido.getChildren().clear();
        detalleMesaContenido.getChildren().add(resumenMesa);
        List<Reservation> activas = reservasDeMesa(mesa);
        if (!activas.isEmpty()) {
            Label cabecera = new Label("Reservas activas · " + activas.size());
            cabecera.getStyleClass().add("table-detail-heading");
            detalleMesaContenido.getChildren().add(cabecera);
            for (Reservation reserva : activas) {
                Button abrirReserva = new Button(reserva.getDate().format(
                        java.time.format.DateTimeFormatter.ofPattern("dd/MM"))
                        + " · " + reserva.getTime() + " · " + reserva.getCustomerName()
                        + " · " + reserva.getPartySize() + " pers.");
                abrirReserva.getStyleClass().add("table-reservation-button");
                abrirReserva.setMaxWidth(Double.MAX_VALUE);
                abrirReserva.setWrapText(true);
                abrirReserva.setTooltip(new Tooltip("Abrir reserva " + reserva.getCode()));
                String codigo = reserva.getCode();
                String mesaId = mesa.getId();
                abrirReserva.setOnAction(event -> {
                    javafxmlapplication.views.encargado.reservas.ReservaDialogoController.ver(ventana(), codigo);
                    cargar();
                    seleccionarMesa(mesaId);
                });
                detalleMesaContenido.getChildren().add(abrirReserva);
            }
        } else {
            Label reservaLabel = new Label(detalleReservaActiva(mesa));
            reservaLabel.setWrapText(true);
            reservaLabel.getStyleClass().add("table-detail-text");
            detalleMesaContenido.getChildren().add(reservaLabel);
        }
    }

    private void seleccionarMesa(String id) {
        DiningTable actualizada = buscarMesa(id);
        if (actualizada == null) return;
        if (actualizada.getZone() == DiningZone.INTERIOR) {
            tablaInterior.getSelectionModel().select(actualizada);
        } else {
            tablaTerraza.getSelectionModel().select(actualizada);
        }
        actualizarDetalleMesa(actualizada);
    }

    private String textoReservaActiva(DiningTable mesa) {
        List<Reservation> activas = reservasDeMesa(mesa);
        if (esComponenteDeUnion(mesa)) {
            DiningTable union = mesas.stream().filter(DiningTable::isCombination)
                    .filter(t -> t.getComponentIds().contains(mesa.getId()))
                    .filter(t -> t.getValidUntil() == null || !t.getValidUntil().isBefore(fechaActual))
                    .findFirst().orElse(null);
            if (union != null) return "Unida desde " + textoRango(union);
        }
        if (activas.isEmpty()) return tieneOfertaActiva(mesa) ? "Oferta de lista de espera" : "Libre";
        Reservation primera = activas.get(0);
        String texto = primera.getCustomerName() + " · " + primera.getDate().format(java.time.format.DateTimeFormatter.ofPattern("dd/MM"))
                + " " + primera.getTime();
        return activas.size() == 1 ? texto : texto + " (+" + (activas.size() - 1) + ")";
    }

    private String detalleReservaActiva(DiningTable mesa) {
        List<Reservation> activas = reservasDeMesa(mesa);
        if (esComponenteDeUnion(mesa)) {
            List<String> unions = mesas.stream().filter(DiningTable::isCombination)
                    .filter(t -> t.getComponentIds().contains(mesa.getId()))
                    .map(t -> "Unida con " + t.getDisplayId() + " (" + textoRango(t) + ")")
                    .collect(Collectors.toList());
            if (!unions.isEmpty()) return String.join("; ", unions);
        }
        if (!activas.isEmpty()) {
            return "Reserva activa: " + activas.stream().map(r -> r.getCustomerName() + " · "
                    + r.getDate().format(java.time.format.DateTimeFormatter.ofPattern("dd/MM"))
                    + " " + r.getTime() + " · " + r.getPartySize() + " pers.")
                    .collect(Collectors.joining("; "));
        }
        return tieneOfertaActiva(mesa) ? "Oferta activa de lista de espera." : "Sin reservas activas.";
    }

    private List<Reservation> reservasDeMesa(DiningTable mesa) {
        return reservas.stream()
                .filter(r -> r.getStatus() == ReservationStatus.CONFIRMED || r.getStatus() == ReservationStatus.ARRIVED)
                .filter(r -> !r.getDate().isBefore(fechaActual))
                .filter(r -> !mesa.isCombination() || dentroDelRango(r.getDate(),
                        mesa.getValidFrom() == null ? LocalDate.MIN : mesa.getValidFrom(), mesa.getValidUntil()))
                .filter(r -> !java.util.Collections.disjoint(expandTableIds(r.getTableId()), expandTableIds(mesa.getId())))
                .sorted(Comparator.comparing(Reservation::getDate).thenComparing(Reservation::getTime))
                .collect(Collectors.toList());
    }

    private boolean tieneReservaActiva(DiningTable mesa) {
        return !reservasDeMesa(mesa).isEmpty();
    }

    private boolean tieneOfertaActiva(DiningTable mesa) {
        return listaEspera.stream().anyMatch(e -> e.isOffered()
                && (!mesa.isCombination() || dentroDelRango(e.getDate(),
                        mesa.getValidFrom() == null ? LocalDate.MIN : mesa.getValidFrom(), mesa.getValidUntil()))
                && !java.util.Collections.disjoint(expandTableIds(e.getOfferedTableId()), expandTableIds(mesa.getId())));
    }

    private List<String> expandTableIds(String id) {
        List<String> result = new ArrayList<>();
        expandTableIds(id, result, new HashSet<>());
        return result;
    }

    private void expandTableIds(String id, List<String> result, Set<String> seen) {
        if (id == null || id.isBlank() || !seen.add(id)) return;
        if (id.contains("+")) {
            for (String part : id.split("\\+")) expandTableIds(part, result, seen);
            return;
        }
        DiningTable table = buscarMesa(id);
        if (table == null || !table.isCombination()) result.add(id);
        else for (String component : table.getComponentIds()) expandTableIds(component, result, seen);
    }

    @FXML
    private void anadirMesa() {
        mostrarDialogoMesa(null);
    }

    @FXML
    private void modificarMesa() {
        DiningTable mesa = mesaSeleccionada();
        if (mesa != null) mostrarDialogoMesa(mesa);
    }

    private void mostrarDialogoMesa(DiningTable existente) {
        if (existente != null && esComponenteDeUnion(existente)) {
            error("Mesa no editable", "Elimina primero la unión que contiene esta mesa original.");
            return;
        }
        TextField id = new TextField(existente == null ? "" : existente.getId());
        id.setPromptText("Por ejemplo, M21");
        id.setMaxWidth(Double.MAX_VALUE);
        TextField aforo = new TextField(existente == null ? "" : String.valueOf(existente.getCapacity()));
        aforo.setPromptText("Número de personas");
        aforo.setTextFormatter(new TextFormatter<String>(change
                -> change.getControlNewText().matches("\\d{0,3}") ? change : null));
        aforo.setMaxWidth(Double.MAX_VALUE);
        TextArea descripcion = new TextArea(existente == null ? "" : existente.getDescription());
        descripcion.setPromptText("Accesibilidad, trona, ubicación, montaje u otras notas");
        descripcion.setWrapText(true);
        descripcion.setPrefRowCount(4);
        descripcion.setMaxWidth(Double.MAX_VALUE);
        ComboBox<DiningZone> zona = new ComboBox<>(FXCollections.observableArrayList(DiningZone.values()));
        zona.setValue(existente == null ? DiningZone.INTERIOR : existente.getZone());
        zona.setMaxWidth(Double.MAX_VALUE);
        CheckBox activa = new CheckBox("Mesa activa");
        activa.setSelected(existente == null || existente.isActive());
        boolean estructuraBloqueada = existente != null
                && (existente.isCombination() || tieneReservaActiva(existente) || tieneOfertaActiva(existente));
        id.setDisable(estructuraBloqueada);
        aforo.setDisable(estructuraBloqueada);
        zona.setDisable(estructuraBloqueada);
        activa.setDisable(estructuraBloqueada);
        Label feedback = feedbackFormulario();
        VBox form = formulario();
        form.getChildren().addAll(
                campoFormulario("Identificador", id, "Código corto, por ejemplo M21 o T8."),
                campoFormulario("Aforo máximo", aforo, "Número de comensales que caben en la mesa."),
                campoFormulario("Zona", zona, null),
                activa,
                campoFormulario("Detalles / notas", descripcion, null),
                feedback);
        final DiningTable mesaEditada = existente;
        Dialog<ButtonType> dialog = dialogo(existente == null ? "Añadir mesa" : "Modificar mesa", form, feedback, () -> {
            String nuevoId = id.getText().trim().toUpperCase(Locale.ROOT);
            if (nuevoId.isEmpty() || nuevoId.contains(";")) {
                return "Escribe un identificador de mesa (por ejemplo, M21).";
            }
            int capacidad;
            try {
                capacidad = Integer.parseInt(aforo.getText().trim());
            } catch (NumberFormatException ex) {
                return "Escribe el aforo como un número entero positivo.";
            }
            if (capacidad < 1) return "El aforo debe ser de al menos una persona.";
            if (zona.getValue() == null) return "Selecciona la zona de la mesa.";
            boolean duplicado = mesas.stream().anyMatch(otra -> otra != mesaEditada
                    && otra.getId().equalsIgnoreCase(nuevoId));
            if (duplicado) return "Ya existe una mesa con el identificador " + nuevoId + ".";
            return null;
        });
        if (!dialog.showAndWait().filter(ButtonType.OK::equals).isPresent()) return;

        String nuevoId = id.getText().trim().toUpperCase();
        int capacidad = Integer.parseInt(aforo.getText().trim());
        if (existente == null) {
            existente = new DiningTable(nuevoId, zona.getValue(), capacidad);
            mesas.add(existente);
        }
        existente.setId(nuevoId);
        existente.setZone(zona.getValue());
        existente.setCapacity(capacidad);
        existente.setActive(activa.isSelected());
        existente.setDescription(descripcion.getText().trim());
        guardarMesas("Mesa guardada.");
    }

    @FXML
    private void eliminarMesa() {
        DiningTable mesa = mesaSeleccionada();
        if (mesa == null) return;
        try {
            RestaurantData.Snapshot snapshot = datos.snapshot();
            List<String> physicalIds = expandTableIds(mesa.getId());
            for (Reservation reserva : snapshot.reservations) {
                boolean enRangoUnion = !mesa.isCombination() || dentroDelRango(
                        reserva.getDate(), mesa.getValidFrom() == null ? LocalDate.MIN : mesa.getValidFrom(), mesa.getValidUntil());
                if (enRangoUnion && !java.util.Collections.disjoint(physicalIds,
                        AvailabilityService.expandTableIds(snapshot, reserva.getTableId()))
                        && (reserva.getStatus() == ReservationStatus.CONFIRMED
                        || reserva.getStatus() == ReservationStatus.ARRIVED)) {
                    error("No se puede eliminar", "La mesa " + mesa.getDisplayId()
                            + " tiene una reserva activa asociada al rango de la unión.");
                    return;
                }
            }
            if (mesa.isCombination()) {
                if (!confirmar("¿Eliminar la unión " + mesa.getDisplayId() + "?",
                        "Las mesas originales seguirán disponibles fuera de las fechas reservadas por otras uniones.")) return;
                mesas.remove(mesa);
                guardarMesas("Unión eliminada.");
                return;
            }
            if (esComponenteDeUnion(mesa)) {
                error("Mesa incluida en una unión", "Elimina primero la unión para poder eliminar esta mesa.");
                return;
            }
            if (!confirmar("¿Eliminar la mesa " + mesa.getId() + "?", "Esta acción no se puede deshacer.")) return;
            mesas.remove(mesa);
            guardarMesas("Mesa eliminada.");
        } catch (IOException ex) {
            error("No se pudo comprobar las reservas", ex.getMessage());
        }
    }

    @FXML
    private void unirMesas() {
        DiningTable primera = mesaSeleccionada();
        if (primera == null || primera.isCombination()) return;
        List<DiningTable> candidatas = mesas.stream()
                .filter(m -> m != primera && m.isActive() && !m.isCombination()
                        && primera.isActive() && m.getZone() == primera.getZone())
                .collect(Collectors.toList());
        if (candidatas.isEmpty()) {
            error("No hay mesas compatibles", "Solo se pueden unir mesas activas de la misma zona.");
            return;
        }
        ComboBox<DiningTable> segunda = new ComboBox<>(FXCollections.observableArrayList(candidatas));
        segunda.getSelectionModel().selectFirst();
        DatePicker desde = new DatePicker(fechaActual);
        DatePicker hasta = new DatePicker();
        javafxmlapplication.views.encargado.reservas.Pantallas.formatoFecha(desde);
        javafxmlapplication.views.encargado.reservas.Pantallas.formatoFecha(hasta);
        Label aforo = new Label();
        Runnable actualizarAforo = () -> aforo.setText(segunda.getValue() == null ? "" :
                (primera.getCapacity() + segunda.getValue().getCapacity()) + " personas");
        segunda.valueProperty().addListener((obs, old, value) -> actualizarAforo.run());
        actualizarAforo.run();
        Label feedback = feedbackFormulario();
        VBox form = formulario();
        form.getChildren().addAll(
                campoFormulario("Primera mesa", new Label(primera.getId() + " · " + zonaTexto(primera.getZone())), null),
                campoFormulario("Otra mesa", segunda, null),
                campoFormulario("Capacidad resultante", aforo, null),
                campoFormulario("Unir desde (inclusive)", desde, null),
                campoFormulario("Separar hasta (inclusive; vacío significa sin fecha final)", hasta, null),
                new Label("Sin fecha final, la unión se mantiene hasta eliminarla. Las mesas originales siguen disponibles fuera del rango."),
                feedback);
        Dialog<ButtonType> dialog = dialogo("Crear mesa unida", form, feedback, () -> {
            if (segunda.getValue() == null) return "Selecciona la otra mesa que quieres unir.";
            LocalDate inicio = desde.getValue();
            LocalDate fin = hasta.getValue();
            if (inicio == null) return "Indica desde qué fecha estará vigente la unión.";
            if (fin != null && fin.isBefore(inicio)) return "La fecha final debe ser igual o posterior a la inicial.";
            Set<String> componentes = new HashSet<>(Arrays.asList(primera.getId(), segunda.getValue().getId()));
            for (DiningTable unionExistente : mesas) {
                if (unionExistente.isCombination()
                        && !java.util.Collections.disjoint(componentes, unionExistente.getComponentIds())
                        && rangosSeSolapan(inicio, fin, unionExistente.getValidFrom(), unionExistente.getValidUntil())) {
                    return "Una de esas mesas ya forma parte de otra unión durante parte del rango ("
                            + textoRango(unionExistente) + "). Cambia las fechas o la mesa.";
                }
            }
            try {
                RestaurantData.Snapshot snapshot = datos.snapshot();
                for (Reservation reserva : snapshot.reservations) {
                    if ((reserva.getStatus() == ReservationStatus.CONFIRMED || reserva.getStatus() == ReservationStatus.ARRIVED)
                            && dentroDelRango(reserva.getDate(), inicio, fin)
                            && !java.util.Collections.disjoint(componentes,
                                    AvailabilityService.expandTableIds(snapshot, reserva.getTableId()))) {
                        return "La mesa " + reserva.getTableId() + " tiene una reserva activa en ese rango. "
                                + "Reasigna la reserva o ajusta las fechas.";
                    }
                }
                for (WaitlistEntry solicitud : snapshot.waitlist) {
                    if (solicitud.isOffered() && dentroDelRango(solicitud.getDate(), inicio, fin)
                            && !java.util.Collections.disjoint(componentes,
                                    AvailabilityService.expandTableIds(snapshot, solicitud.getOfferedTableId()))) {
                        return "Hay una oferta activa de lista de espera para una de esas mesas en ese rango.";
                    }
                }
            } catch (IOException ex) {
                return "No se pudieron comprobar las reservas. Inténtalo de nuevo.";
            }
            return null;
        });
        if (!dialog.showAndWait().filter(ButtonType.OK::equals).isPresent() || segunda.getValue() == null) return;
        DiningTable otra = segunda.getValue();
        LocalDate inicio = desde.getValue();
        LocalDate fin = hasta.getValue();
        Set<String> componentes = new HashSet<>(Arrays.asList(primera.getId(), otra.getId()));
        if (!confirmar("¿Crear la mesa " + primera.getId() + "+" + otra.getId() + "?",
                "La unión estará vigente " + fechaTexto(inicio) + " – " + (fin == null ? "sin fecha final" : fechaTexto(fin))
                        + ". Fuera de ese periodo las mesas podrán usarse por separado.", "Crear unión")) return;
        DiningTable union = new DiningTable(nuevoIdUnion(), primera.getZone(),
                primera.getCapacity() + otra.getCapacity());
        union.setComponentIds(Arrays.asList(primera.getId(), otra.getId()));
        union.setActive(true);
        union.setValidFrom(inicio);
        union.setValidUntil(fin);
        mesas.add(union);
        guardarMesas("Mesa unida " + union.getDisplayId() + " creada.");
        if (union.getZone() == DiningZone.INTERIOR) tablaInterior.getSelectionModel().select(union);
        else tablaTerraza.getSelectionModel().select(union);
    }

    private String nuevoIdUnion() {
        int n = 1;
        while (buscarMesa("U" + n) != null) n++;
        return "U" + n;
    }

    private DiningTable buscarMesa(String id) {
        return mesas.stream().filter(m -> m.getId().equals(id)).findFirst().orElse(null);
    }

    private boolean esComponenteDeUnion(DiningTable mesa) {
        return mesas.stream().anyMatch(t -> t.isCombination() && t.getComponentIds().contains(mesa.getId()));
    }

    private static boolean rangosSeSolapan(LocalDate inicioA, LocalDate finA, LocalDate inicioB, LocalDate finB) {
        LocalDate aFin = finA == null ? LocalDate.MAX : finA;
        LocalDate bFin = finB == null ? LocalDate.MAX : finB;
        LocalDate aInicio = inicioA == null ? LocalDate.MIN : inicioA;
        LocalDate bInicio = inicioB == null ? LocalDate.MIN : inicioB;
        return !aInicio.isAfter(bFin) && !bInicio.isAfter(aFin);
    }

    private static boolean dentroDelRango(LocalDate fecha, LocalDate inicio, LocalDate fin) {
        return !fecha.isBefore(inicio) && (fin == null || !fecha.isAfter(fin));
    }

    private String textoRango(DiningTable union) {
        return (union.getValidFrom() == null ? "sin inicio" : fechaTexto(union.getValidFrom()))
                + " – " + (union.getValidUntil() == null ? "sin fecha final" : fechaTexto(union.getValidUntil()));
    }

    private static String fechaTexto(LocalDate fecha) {
        return fecha.format(java.time.format.DateTimeFormatter.ofPattern("dd/MM/yyyy", Locale.forLanguageTag("es")));
    }

    private String estadoMesa(DiningTable mesa) {
        if (!mesa.isActive()) return "Inactiva";
        if (!mesa.isCombination()) return "Activa";
        if (mesa.getValidFrom() != null && fechaActual.isBefore(mesa.getValidFrom())) return "Programada";
        if (mesa.getValidUntil() != null && fechaActual.isAfter(mesa.getValidUntil())) return "Finalizada";
        return "Activa";
    }

    private void guardarMesas(String mensaje) {
        try {
            datos.saveTables(mesas);
            actualizarTablas();
            actualizarResumenMesas();
            actualizarDetalleMesa(mesaSeleccionada());
        } catch (IOException ex) {
            error("No se pudieron guardar las mesas", ex.getMessage());
        }
    }

    private void actualizarTablas() {
        Comparator<DiningTable> porId = Comparator.comparing(DiningTable::getId, String.CASE_INSENSITIVE_ORDER);
        List<DiningTable> interior = mesas.stream().filter(m -> m.getZone() == DiningZone.INTERIOR)
                .sorted(porId).collect(Collectors.toList());
        List<DiningTable> terraza = mesas.stream().filter(m -> m.getZone() == DiningZone.TERRACE)
                .sorted(porId).collect(Collectors.toList());
        tablaInterior.setItems(FXCollections.observableArrayList(interior));
        tablaTerraza.setItems(FXCollections.observableArrayList(terraza));
    }

    private void actualizarResumenMesas() {
        List<DiningTable> activas = mesas.stream()
                .filter(t -> t.isActiveOn(fechaActual))
                .filter(t -> t.isCombination() || !mesas.stream().anyMatch(u -> u.isCombination()
                        && u.isActiveOn(fechaActual) && u.getComponentIds().contains(t.getId())))
                .collect(Collectors.toList());
        resumen.setText(activas.size() + (activas.size() == 1 ? " mesa activa · aforo " : " mesas activas · aforo ")
                + activas.stream().mapToInt(DiningTable::getCapacity).sum() + " pers.");
    }

    private DiningTable mesaSeleccionada() {
        DiningTable mesa = tablaInterior.getSelectionModel().getSelectedItem();
        return mesa == null ? tablaTerraza.getSelectionModel().getSelectedItem() : mesa;
    }

    @FXML
    private void anadirTurno() {
        TextField nombre = new TextField();
        nombre.setPromptText("Por ejemplo, Comida");
        nombre.setMaxWidth(Double.MAX_VALUE);
        TextField inicio = new TextField("13:00");
        inicio.setPromptText("HH:mm");
        inicio.setTextFormatter(formatoHora());
        TextField fin = new TextField("16:30");
        fin.setPromptText("HH:mm");
        fin.setTextFormatter(formatoHora());
        HBox dias = crearSelectoresDias(EnumSet.allOf(DayOfWeek.class));
        Label feedback = feedbackFormulario();
        VBox form = formulario();
        form.getChildren().addAll(
                campoFormulario("Nombre del turno", nombre, null),
                campoFormulario("Hora de inicio", inicio, "Formato de 24 horas, por ejemplo 13:00."),
                campoFormulario("Hora de fin", fin, "Debe ser posterior a la hora de inicio."),
                campoFormulario("Días aplicables", dias, "Selecciona uno o varios días."),
                feedback);
        validarAlSalir(nombre, () -> errorNombreTurno(nombre.getText()), feedback);
        validarAlSalir(inicio, () -> errorHoraTurno(inicio.getText(), fin.getText(), true), feedback);
        validarAlSalir(fin, () -> errorHoraTurno(inicio.getText(), fin.getText(), false), feedback);
        Dialog<ButtonType> dialog = dialogo("Nuevo turno", form, feedback, () -> {
            try {
                Shift turno = new Shift(nombre.getText().trim(),
                        LocalTime.parse(inicio.getText().trim()), LocalTime.parse(fin.getText().trim()));
                turno.setDays(diasSeleccionados(dias));
                validarTurno(turno, null);
                return null;
            } catch (IllegalArgumentException | DateTimeException ex) {
                return ex.getMessage() == null
                        ? "Comprueba el nombre, las horas y los días seleccionados."
                        : ex.getMessage();
            }
        });
        if (!dialog.showAndWait().filter(ButtonType.OK::equals).isPresent()) return;
        Shift turno = new Shift(nombre.getText().trim(),
                LocalTime.parse(inicio.getText().trim()), LocalTime.parse(fin.getText().trim()));
        turno.setDays(diasSeleccionados(dias));
        turnos.add(turno);
        guardarTurnos("Turno guardado.");
    }

    private void actualizarTurnos() {
        listaTurnos.getChildren().clear();
        if (turnos.isEmpty()) {
            listaTurnos.getChildren().add(new Label("No hay turnos configurados."));
            return;
        }
        for (int i = 0; i < turnos.size(); i += 2) {
            HBox fila = new HBox(12);
            VBox primera = crearTarjetaTurno(turnos.get(i));
            fila.getChildren().add(primera);
            HBox.setHgrow(primera, javafx.scene.layout.Priority.ALWAYS);
            if (i + 1 < turnos.size()) {
                VBox segunda = crearTarjetaTurno(turnos.get(i + 1));
                fila.getChildren().add(segunda);
                HBox.setHgrow(segunda, javafx.scene.layout.Priority.ALWAYS);
            }
            listaTurnos.getChildren().add(fila);
        }
    }

    private VBox crearTarjetaTurno(Shift turno) {
        TextField inicio = new TextField(turno.getStart().toString());
        inicio.setPromptText("HH:mm");
        inicio.setTextFormatter(formatoHora());
        TextField fin = new TextField(turno.getEnd().toString());
        fin.setPromptText("HH:mm");
        fin.setTextFormatter(formatoHora());
        HBox dias = crearSelectoresDias(turno.getDays());
        CheckBox activo = new CheckBox("Activo");
        activo.setSelected(turno.isActive());
        VBox card = new VBox(9);
        card.getStyleClass().add("shift-card");
        HBox titulo = new HBox(8, new Label(turno.getName()), new javafx.scene.layout.Region(), activo);
        ((javafx.scene.layout.Region) titulo.getChildren().get(1)).setMaxWidth(Double.MAX_VALUE);
        HBox.setHgrow(titulo.getChildren().get(1), javafx.scene.layout.Priority.ALWAYS);
        titulo.getStyleClass().add("shift-title-row");
        HBox horas = new HBox(12, campo("Hora de inicio", inicio), campo("Hora de fin", fin));
        HBox.setHgrow(horas.getChildren().get(0), javafx.scene.layout.Priority.ALWAYS);
        HBox.setHgrow(horas.getChildren().get(1), javafx.scene.layout.Priority.ALWAYS);
        VBox diasGroup = campoFormulario("Días de la semana activos", dias, null);
        Label feedback = feedbackFormulario();
        Button guardar = new Button("Guardar turno");
        guardar.getStyleClass().add("secondary-button");
        guardar.setDisable(true);
        Runnable marcarModificado = () -> {
            guardar.setDisable(false);
            feedback.setText("");
            feedback.setVisible(false);
            feedback.setManaged(false);
            estadoTurnos.setText("Hay cambios sin guardar en «" + turno.getName() + "».");
            estadoTurnos.getStyleClass().setAll("shift-feedback", "shift-pending");
            estadoTurnos.setVisible(true);
            estadoTurnos.setManaged(true);
        };
        inicio.textProperty().addListener((o, a, b) -> marcarModificado.run());
        fin.textProperty().addListener((o, a, b) -> marcarModificado.run());
        activo.selectedProperty().addListener((o, a, b) -> marcarModificado.run());
        for (javafx.scene.Node node : dias.getChildren()) {
            ((CheckBox) node).selectedProperty().addListener((o, a, b) -> marcarModificado.run());
        }
        guardar.setOnAction(event -> {
            try {
                Shift actualizado = new Shift(turno.getName(), LocalTime.parse(inicio.getText().trim()), LocalTime.parse(fin.getText().trim()));
                actualizado.setDays(diasSeleccionados(dias));
                actualizado.setActive(activo.isSelected());
                validarTurno(actualizado, turno);
                turno.setStart(actualizado.getStart());
                turno.setEnd(actualizado.getEnd());
                turno.setDays(actualizado.getDays());
                turno.setActive(actualizado.isActive());
                guardarTurnos("Turno «" + turno.getName() + "» guardado.");
            } catch (IllegalArgumentException | DateTimeException ex) {
                feedback.setText(ex.getMessage() == null ? "Comprueba las horas y los días." : ex.getMessage());
                feedback.setVisible(true);
                feedback.setManaged(true);
            }
        });
        Button eliminar = new Button("Eliminar turno");
        eliminar.getStyleClass().add("secondary-button");
        eliminar.setOnAction(event -> {
            if (!confirmar("¿Eliminar el turno «" + turno.getName() + "»?", "Los horarios de reserva dejarán de ofrecer este turno.")) return;
            turnos.remove(turno);
            guardarTurnos("Turno eliminado.");
        });
        HBox acciones = new HBox(8, guardar, eliminar);
        card.getChildren().addAll(titulo, horas, diasGroup, feedback, acciones);
        return card;
    }

    private HBox campo(String etiqueta, TextField input) {
        input.setMaxWidth(Double.MAX_VALUE);
        Label label = new Label(etiqueta);
        label.getStyleClass().add("form-label");
        VBox box = new VBox(5, label, input);
        box.setFillWidth(true);
        return new HBox(box);
    }

    private HBox crearSelectoresDias(Set<DayOfWeek> seleccionados) {
        HBox fila = new HBox(5);
        for (int i = 0; i < DIAS.size(); i++) {
            CheckBox dia = new CheckBox(ETIQUETAS_DIAS.get(i));
            dia.setUserData(DIAS.get(i));
            dia.setTooltip(new Tooltip(DIAS.get(i).getDisplayName(TextStyle.FULL, java.util.Locale.forLanguageTag("es"))));
            dia.setSelected(seleccionados.contains(DIAS.get(i)));
            dia.getStyleClass().add("day-selector");
            fila.getChildren().add(dia);
        }
        return fila;
    }

    private Set<DayOfWeek> diasSeleccionados(HBox fila) {
        Set<DayOfWeek> dias = EnumSet.noneOf(DayOfWeek.class);
        for (javafx.scene.Node node : fila.getChildren()) {
            CheckBox check = (CheckBox) node;
            if (check.isSelected()) dias.add((DayOfWeek) check.getUserData());
        }
        return dias;
    }

    private void validarTurno(Shift turno, Shift ignorado) {
        if (turno.getName().isEmpty() || turno.getName().contains(";")) {
            throw new IllegalArgumentException("Introduce un nombre para el turno.");
        }
        for (Shift otro : turnos) {
            if (otro != ignorado && otro.getName().equalsIgnoreCase(turno.getName())) {
                throw new IllegalArgumentException("Ya existe un turno con ese nombre.");
            }
            if (otro != ignorado
                    && !java.util.Collections.disjoint(turno.getDays(), otro.getDays())
                    && turno.getStart().isBefore(otro.getEnd())
                    && otro.getStart().isBefore(turno.getEnd())) {
                throw new IllegalArgumentException("El horario se solapa con el turno «" + otro.getName()
                        + "» en uno o más días compartidos.");
            }
        }
        if (!turno.getStart().isBefore(turno.getEnd())) {
            throw new IllegalArgumentException("La hora de inicio debe ser anterior a la hora de fin.");
        }
        if (turno.getDays().isEmpty()) throw new IllegalArgumentException("Selecciona al menos un día.");
    }

    private String errorNombreTurno(String valor) {
        String nombre = valor == null ? "" : valor.trim();
        if (nombre.isEmpty() || nombre.contains(";")) {
            return "Introduce un nombre para el turno.";
        }
        if (turnos.stream().anyMatch(otro -> otro.getName().equalsIgnoreCase(nombre))) {
            return "Ya existe un turno con ese nombre.";
        }
        return null;
    }

    private static String errorHoraTurno(String inicio, String fin, boolean esInicio) {
        String valor = esInicio ? inicio : fin;
        try {
            LocalTime.parse(valor == null ? "" : valor.trim());
        } catch (DateTimeException ex) {
            return "Escribe la hora con el formato HH:mm, por ejemplo 13:00.";
        }
        try {
            LocalTime horaInicio = LocalTime.parse(inicio.trim());
            LocalTime horaFin = LocalTime.parse(fin.trim());
            if (!horaInicio.isBefore(horaFin)) {
                return esInicio
                        ? "La hora de inicio debe ser anterior a la hora de fin."
                        : "La hora de fin debe ser posterior a la hora de inicio.";
            }
        } catch (DateTimeException | NullPointerException ex) {
            // El otro campo aún no está completo; se validará cuando pierda el foco.
        }
        return null;
    }

    private static void validarAlSalir(TextField campo, Supplier<String> validar, Label feedback) {
        campo.focusedProperty().addListener((observable, teniaFoco, tieneFoco) -> {
            if (tieneFoco) return;
            String error = validar.get();
            campo.getStyleClass().remove("field-error");
            if (error != null) {
                campo.getStyleClass().add("field-error");
                feedbackFormulario(feedback, error);
            } else {
                feedbackFormulario(feedback, "");
            }
        });
    }

    private static void feedbackFormulario(Label feedback, String mensaje) {
        feedback.setText(mensaje == null ? "" : mensaje);
        feedback.setVisible(mensaje != null && !mensaje.isEmpty());
    }

    private void guardarTurnos(String mensaje) {
        try {
            datos.saveShifts(turnos);
            estadoTurnos.setText(mensaje);
            estadoTurnos.getStyleClass().setAll("shift-feedback", "shift-success");
            estadoTurnos.setVisible(true);
            estadoTurnos.setManaged(true);
            actualizarTurnos();
        } catch (IOException ex) {
            estadoTurnos.setText("No se pudieron guardar los turnos: " + ex.getMessage());
            estadoTurnos.getStyleClass().setAll("shift-feedback", "shift-error");
            estadoTurnos.setVisible(true);
            estadoTurnos.setManaged(true);
            error("No se pudieron guardar los turnos", ex.getMessage());
        }
    }

    private void mostrarPolitica() {
        senalActiva.setSelected(politica.isActive());
        importeSenal.setText(String.format(Locale.forLanguageTag("es-ES"), "%.2f", politica.getAmountPerPerson()));
        minimoSenal.setText(String.valueOf(politica.getMinPartySize()));
        horasCancelacion.setText(String.valueOf(politica.getCancellationHours()));
        cambiosSenal();
    }

    @FXML
    private void restablecerSenal() {
        if (!senalModificada()) return;
        mostrarPolitica();
        feedbackSenal("Cambios descartados. Se muestran los últimos valores guardados.", "signal-success");
    }

    @FXML
    private void guardarSenal() {
        if (!senalModificada()) return;
        try {
            double importe = Double.parseDouble(importeSenal.getText().trim().replace(',', '.'));
            int minimo = Integer.parseInt(minimoSenal.getText().trim());
            int horas = Integer.parseInt(horasCancelacion.getText().trim());
            if (!Double.isFinite(importe) || importe <= 0 || minimo < 1
                    || minimo > ClientValidation.MAX_PARTY || horas < 0) {
                throw new IllegalArgumentException("El importe debe ser positivo, el mínimo debe estar entre 1 y "
                        + ClientValidation.MAX_PARTY + " personas y el plazo no puede ser negativo.");
            }
            DepositPolicy nueva = new DepositPolicy(senalActiva.isSelected(), importe, minimo, horas);
            datos.saveDepositPolicy(nueva);
            politica = nueva;
            mostrarPolitica();
            feedbackSenal("Configuración guardada. Se aplicará a las nuevas reservas y a las cancelaciones.", "signal-success");
        } catch (IllegalArgumentException ex) {
            feedbackSenal(ex.getMessage() == null
                    ? "Introduce un importe numérico, un mínimo positivo y un plazo en horas."
                    : ex.getMessage(), "signal-error");
        } catch (IOException ex) {
            feedbackSenal("No se pudo guardar la configuración: " + ex.getMessage(), "signal-error");
        }
    }

    private boolean senalModificada() {
        boolean importeDiferente;
        try {
            double importe = Double.parseDouble(importeSenal.getText().trim().replace(',', '.'));
            importeDiferente = Double.compare(importe, politica.getAmountPerPerson()) != 0;
        } catch (NumberFormatException ex) {
            importeDiferente = true;
        }
        return senalActiva.isSelected() != politica.isActive()
                || importeDiferente
                || !minimoSenal.getText().trim().equals(String.valueOf(politica.getMinPartySize()))
                || !horasCancelacion.getText().trim().equals(String.valueOf(politica.getCancellationHours()));
    }

    private void cambiosSenal() {
        if (guardarSenalButton == null) return;
        boolean modificada = senalModificada();
        guardarSenalButton.setDisable(!modificada);
        restablecerSenalButton.setDisable(!modificada);
        if (modificada) feedbackSenal("Hay cambios sin guardar.", "signal-pending");
        else feedbackSenal("", "signal-feedback");
    }

    private void feedbackSenal(String mensaje, String clase) {
        estadoSenal.setText(mensaje);
        estadoSenal.getStyleClass().removeAll("signal-feedback", "signal-success", "signal-error", "signal-pending");
        estadoSenal.getStyleClass().add(clase);
        estadoSenal.setVisible(!mensaje.isEmpty());
        estadoSenal.setManaged(!mensaje.isEmpty());
    }

    private static VBox formulario() {
        VBox form = new VBox(12);
        form.setPrefWidth(430);
        form.setFillWidth(true);
        return form;
    }

    private static VBox campoFormulario(String etiqueta, Node control, String ayuda) {
        Label label = new Label(etiqueta);
        label.getStyleClass().add("form-label");
        VBox grupo = new VBox(5);
        grupo.setFillWidth(true);
        if (control instanceof javafx.scene.layout.Region) {
            ((javafx.scene.layout.Region) control).setMaxWidth(Double.MAX_VALUE);
        }
        grupo.getChildren().addAll(label, control);
        if (ayuda != null && !ayuda.isBlank()) {
            Label hint = new Label(ayuda);
            hint.getStyleClass().add("form-hint");
            hint.setWrapText(true);
            grupo.getChildren().add(hint);
        }
        return grupo;
    }

    private static Label feedbackFormulario() {
        Label feedback = new Label();
        feedback.getStyleClass().add("form-error");
        feedback.setWrapText(true);
        feedback.setVisible(false);
        // Reserva un espacio estable para que un error no desplace los botones del diálogo.
        feedback.setMinHeight(46);
        feedback.setPrefHeight(46);
        feedback.setMaxHeight(58);
        return feedback;
    }

    private static TextFormatter<String> formatoHora() {
        return new TextFormatter<>(change -> change.getControlNewText().matches("\\d{0,2}(:\\d{0,2})?")
                ? change : null);
    }

    private static Dialog<ButtonType> dialogo(String titulo, VBox contenido, Label feedback,
            Supplier<String> validar) {
        Dialog<ButtonType> dialog = new Dialog<>();
        dialog.setTitle(titulo);
        dialog.setHeaderText(titulo);
        dialog.getDialogPane().getStylesheets().add(
                ConfiguracionController.class.getResource("configuracion.css").toExternalForm());
        dialog.getDialogPane().getStyleClass().add("config-dialog");
        ScrollPane scroll = new ScrollPane(contenido);
        scroll.setFitToWidth(true);
        scroll.setHbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);
        scroll.setVbarPolicy(ScrollPane.ScrollBarPolicy.AS_NEEDED);
        scroll.setPrefViewportHeight(330);
        dialog.getDialogPane().setContent(scroll);
        dialog.getDialogPane().setPrefSize(480, 430);
        dialog.getDialogPane().setMinHeight(390);
        dialog.getDialogPane().setMaxHeight(500);
        dialog.setResizable(true);
        Button cancelar = new Button("Cancelar");
        cancelar.getStyleClass().add("secondary-button");
        cancelar.setCancelButton(true);
        Button aceptar = new Button("Aceptar");
        aceptar.getStyleClass().add("primary-button");
        aceptar.setDefaultButton(true);
        HBox acciones = new HBox(8, cancelar, aceptar);
        acciones.setAlignment(javafx.geometry.Pos.CENTER_RIGHT);
        acciones.setPadding(new javafx.geometry.Insets(8, 0, 4, 0));
        contenido.getChildren().add(acciones);
        aceptar.setOnAction(event -> {
            String error = validar.get();
            if (error != null) {
                feedback.setText(error);
                feedback.setVisible(true);
                feedback.setManaged(true);
                scroll.setVvalue(1);
            } else {
                feedback.setText("");
                feedback.setVisible(false);
                feedback.setManaged(false);
                dialog.setResult(ButtonType.OK);
                dialog.close();
            }
        });
        cancelar.setOnAction(event -> {
            dialog.setResult(ButtonType.CANCEL);
            dialog.close();
        });
        return dialog;
    }

    private boolean confirmar(String titulo, String mensaje) {
        return confirmar(titulo, mensaje, "Eliminar");
    }

    private boolean confirmar(String titulo, String mensaje, String accion) {
        return javafxmlapplication.views.encargado.reservas.Pantallas
                .confirmar(ventana(), titulo, mensaje, accion);
    }

    private void error(String titulo, String mensaje) {
        javafxmlapplication.views.encargado.reservas.Pantallas.error(ventana(), titulo, mensaje);
    }

    private Window ventana() {
        return tablaInterior.getScene() == null ? null : tablaInterior.getScene().getWindow();
    }

    private static String zonaTexto(DiningZone zona) {
        return zona == DiningZone.TERRACE ? "Terraza" : "Sala interior";
    }
}
