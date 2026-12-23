package javafxmlapplication.views.encargado.reservas;

import java.io.IOException;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;
import java.util.TreeSet;
import java.util.stream.Collectors;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.CheckBox;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Control;
import javafx.scene.control.DateCell;
import javafx.scene.control.DatePicker;
import javafx.scene.control.Label;
import javafx.scene.control.RadioButton;
import javafx.scene.control.Spinner;
import javafx.scene.control.SpinnerValueFactory;
import javafx.scene.control.TextField;
import javafx.scene.control.ToggleGroup;
import javafx.scene.control.Tooltip;
import javafx.stage.Modality;
import javafx.stage.Stage;
import javafx.stage.Window;
import javafxmlapplication.shared.model.Customer;
import javafxmlapplication.shared.model.DiningZone;
import javafxmlapplication.shared.model.Reservation;
import javafxmlapplication.shared.model.ReservationChannel;
import javafxmlapplication.shared.model.ReservationStatus;
import javafxmlapplication.shared.model.Shift;
import javafxmlapplication.shared.model.WaitlistEntry;
import javafxmlapplication.shared.service.AvailabilityService;
import javafxmlapplication.shared.service.BookingRequest;
import javafxmlapplication.shared.service.ClientValidation;
import javafxmlapplication.shared.service.DepositService;
import javafxmlapplication.shared.service.RestaurantData;
import javafxmlapplication.shared.service.RestaurantData.Snapshot;
import javafxmlapplication.shared.service.ReservationService;
import javafxmlapplication.shared.service.TableAssignment;
import javafxmlapplication.shared.service.WaitlistService;
import javafxmlapplication.views.encargado.listaespera.ListaEsperaController;

public class ReservaDialogoController {

    private static final String SIN_MESA = "Sin mesa (se asigna en el plano)";
    private static final String CUALQUIERA = "Cualquiera";
    private static final String INTERIOR = "Interior";
    private static final String TERRAZA = "Terraza";

    @FXML private Label titulo;
    @FXML private Label etiquetaEstado;
    @FXML private Label info;
    @FXML private TextField nombre;
    @FXML private TextField telefono;
    @FXML private TextField correo;
    @FXML private Label clienteConocido;
    @FXML private DatePicker fecha;
    @FXML private ComboBox<Integer> hora;
    @FXML private ComboBox<String> minuto;
    @FXML private Spinner<Integer> personas;
    @FXML private ComboBox<String> zona;
    @FXML private ComboBox<String> mesa;
    @FXML private Label disponibilidad;
    @FXML private TextField observaciones;
    @FXML private ToggleGroup canal;
    @FXML private RadioButton canalTelefono;
    @FXML private RadioButton canalWhatsapp;
    @FXML private RadioButton canalPersona;
    @FXML private RadioButton canalApp;
    @FXML private CheckBox senalPagada;
    @FXML private Label senalAyuda;
    @FXML private Label errores;
    @FXML private Button btnLlegada;
    @FXML private Button btnNoPresentado;
    @FXML private Button btnCerrar;
    @FXML private Button btnGuardar;
    @FXML private Label ayudaPie;

    private final RestaurantData datos = new RestaurantData();
    private final AvailabilityService disponibles = new AvailabilityService();
    private Stage stage;
    private Snapshot foto;
    private Reservation reserva;
    private Reservation creada;
    private boolean noPresentado;
    private boolean mesaTocada;
    private boolean actualizando;
    private final List<TableAssignment> opciones = new ArrayList<>();

    public static Reservation nueva(Window owner, LocalDate dia, Shift turno) {
        ReservaDialogoController c = abrir(owner, "Añadir reserva");
        if (c == null) {
            return null;
        }
        c.prepararNueva(dia, turno);
        c.stage.showAndWait();
        return c.creada;
    }

    public static void ver(Window owner, String codigo) {
        ReservaDialogoController c = abrir(owner, "Reserva " + codigo);
        if (c == null || !c.prepararExistente(codigo)) {
            return;
        }
        c.stage.showAndWait();
        if (c.noPresentado && owner != null) {
            Reservation r = c.reserva;
            MesaLiberada.avisar(owner.getScene().getRoot(), c.datos, r.getDate(), r.getTime(),
                    Pantallas.mesaTexto(c.foto.tables, r.getTableId()),
                    r.getCustomerName() + " (" + r.getCode() + ") no se ha presentado.");
        }
    }

    private static ReservaDialogoController abrir(Window owner, String tituloVentana) {
        try {
            FXMLLoader loader = new FXMLLoader(ReservaDialogoController.class.getResource("ReservaDialogo.fxml"));
            Parent root = loader.load();
            ReservaDialogoController c = loader.getController();
            c.foto = c.datos.snapshot();
            c.stage = new Stage();
            if (owner != null) {
                c.stage.initOwner(owner);
            }
            c.stage.initModality(Modality.WINDOW_MODAL);
            c.stage.setTitle(tituloVentana);
            c.stage.setScene(new Scene(root));
            c.stage.setResizable(false);
            return c;
        } catch (IOException e) {
            Pantallas.error(owner, "No se ha podido abrir la ventana", e.getMessage());
            return null;
        }
    }

    @FXML
    private void initialize() {
        Pantallas.formatoFecha(fecha);
        hora.setButtonCell(celdaHora());
        hora.setCellFactory(list -> celdaHora());
        minuto.setButtonCell(celdaMinuto());
        minuto.setCellFactory(list -> celdaMinuto());
        personas.setValueFactory(new SpinnerValueFactory.IntegerSpinnerValueFactory(1, ClientValidation.MAX_PARTY, 2));
        zona.getItems().setAll(CUALQUIERA, INTERIOR, TERRAZA);
        fecha.setDayCellFactory(dp -> new DateCell() {
            @Override
            public void updateItem(LocalDate d, boolean empty) {
                super.updateItem(d, empty);
                setDisable(empty || (reserva == null && foto != null && d.isBefore(foto.now.toLocalDate())));
            }
        });
        fecha.valueProperty().addListener((o, a, b) -> {
            actualizarHoras();
            actualizarMesas();
        });
        hora.valueProperty().addListener((o, a, b) -> {
            actualizarMinutos(null);
            actualizarMesas();
        });
        minuto.valueProperty().addListener((o, a, b) -> actualizarMesas());
        zona.valueProperty().addListener((o, a, b) -> actualizarMesas());
        personas.valueProperty().addListener((o, a, b) -> {
            actualizarMesas();
            actualizarSenal();
        });
        telefono.textProperty().addListener((o, a, b) -> rellenarCliente());
        mesa.valueProperty().addListener((o, a, b) -> {
            if (!actualizando) {
                mesaTocada = true;
            }
        });
        canalApp.setVisible(false);
        canalApp.setManaged(false);
    }

    private javafx.scene.control.ListCell<Integer> celdaHora() {
        return new javafx.scene.control.ListCell<Integer>() {
            @Override
            protected void updateItem(Integer item, boolean empty) {
                super.updateItem(item, empty);
                setText(empty || item == null ? "" : String.format("%02d", item));
            }
        };
    }

    private javafx.scene.control.ListCell<String> celdaMinuto() {
        return new javafx.scene.control.ListCell<String>() {
            @Override
            protected void updateItem(String item, boolean empty) {
                super.updateItem(item, empty);
                setText(empty || item == null ? "" : item);
            }
        };
    }

    private void actualizarHoras() {
        Integer horaSeleccionada = hora.getValue();
        String minutoSeleccionado = minuto.getValue();
        List<LocalTime> horas = fecha.getValue() == null
                ? new ArrayList<>()
                : disponibles.bookableTimes(foto, fecha.getValue());
        if (reserva != null && fecha.getValue() != null
                && fecha.getValue().equals(reserva.getDate()) && !horas.contains(reserva.getTime())) {
            horas.add(reserva.getTime());
            horas = horas.stream().sorted().collect(Collectors.toList());
        }
        TreeSet<Integer> disponiblesHoras = new TreeSet<>();
        horas.forEach(t -> disponiblesHoras.add(t.getHour()));
        hora.getItems().setAll(disponiblesHoras);
        Integer reservaHora = reserva != null && fecha.getValue() != null
                && fecha.getValue().equals(reserva.getDate()) ? reserva.getTime().getHour() : null;
        hora.setValue(horaSeleccionada != null && disponiblesHoras.contains(horaSeleccionada)
                ? horaSeleccionada : (reservaHora != null && disponiblesHoras.contains(reservaHora) ? reservaHora : null));
        actualizarMinutos(minutoSeleccionado);
    }

    private void actualizarMinutos(String preferido) {
        String conservar = preferido != null ? preferido : minuto.getValue();
        Integer horaSeleccionada = hora.getValue();
        List<String> minutos = new ArrayList<>();
        if (horaSeleccionada != null && fecha.getValue() != null) {
            for (LocalTime t : disponibles.bookableTimes(foto, fecha.getValue())) {
                if (t.getHour() == horaSeleccionada) {
                    minutos.add(String.format("%02d", t.getMinute()));
                }
            }
            if (reserva != null && fecha.getValue().equals(reserva.getDate())
                    && reserva.getTime().getHour() == horaSeleccionada
                    && !minutos.contains(String.format("%02d", reserva.getTime().getMinute()))) {
                minutos.add(String.format("%02d", reserva.getTime().getMinute()));
                minutos.sort(String::compareTo);
            }
        }
        minuto.getItems().setAll(minutos);
        minuto.setValue(minutos.contains(conservar) ? conservar : (minutos.isEmpty() ? null : minutos.get(0)));
    }

    private void prepararNueva(LocalDate dia, Shift turno) {
        etiquetaEstado.setVisible(false);
        etiquetaEstado.setManaged(false);
        info.setVisible(false);
        info.setManaged(false);
        LocalDate hoy = foto.now.toLocalDate();
        fecha.setValue(dia == null || dia.isBefore(hoy) ? hoy : dia);
        LocalTime sugerida = disponibles.bookableTimes(foto, fecha.getValue()).stream()
                .filter(t -> turno != null && turno.appliesTo(fecha.getValue()) && turno.contains(t))
                .findFirst().orElse(null);
        actualizarHoras();
        hora.setValue(sugerida == null ? null : sugerida.getHour());
        actualizarMinutos(sugerida == null ? null : String.format("%02d", sugerida.getMinute()));
        zona.setValue(CUALQUIERA);
        canalTelefono.setSelected(true);
        btnLlegada.setVisible(false);
        btnLlegada.setManaged(false);
        btnNoPresentado.setVisible(false);
        btnNoPresentado.setManaged(false);
        ayudaPie.setText("Si no queda ninguna mesa libre, el sistema lo avisa y ofrece apuntar al cliente en la lista de espera.");
        actualizarMesas();
        actualizarSenal();
    }

    private boolean prepararExistente(String codigo) {
        reserva = Pantallas.buscar(foto.reservations, codigo);
        if (reserva == null) {
            Pantallas.error(stage.getOwner(), "No se encuentra la reserva " + codigo, "Puede que se haya borrado del fichero.");
            return false;
        }
        Reservation r = reserva;
        titulo.setText("Reserva " + r.getCode());
        etiquetaEstado.setText(Pantallas.estado(r.getStatus()));
        nombre.setText(r.getCustomerName());
        telefono.setText(Pantallas.telefono(r.getPhone()));
        fecha.setValue(r.getDate());
        actualizarHoras();
        hora.setValue(r.getTime().getHour());
        actualizarMinutos(String.format("%02d", r.getTime().getMinute()));
        personas.getValueFactory().setValue(r.getPartySize());
        zona.setValue(r.getPreferredZone() == null ? CUALQUIERA : Pantallas.zona(r.getPreferredZone()));
        observaciones.setText(sinSenal(r.getNotes()));
        senalPagada.setSelected(DepositService.isPaid(r));
        ReservationChannel c = r.getChannel();
        if (c == ReservationChannel.WHATSAPP) {
            canalWhatsapp.setSelected(true);
        } else if (c == ReservationChannel.IN_PERSON) {
            canalPersona.setSelected(true);
        } else if (c == ReservationChannel.APP) {
            canalApp.setVisible(true);
            canalApp.setManaged(true);
            canalApp.setSelected(true);
        } else {
            canalTelefono.setSelected(true);
        }
        actualizarMesas();
        if (r.hasTable()) {
            String etiqueta = etiquetaDe(r.getTableId());
            if (!mesa.getItems().contains(etiqueta)) {
                mesa.getItems().add(etiqueta);
            }
            mesa.setValue(etiqueta);
        } else {
            mesa.setValue(SIN_MESA);
        }
        mesaTocada = true;
        actualizarSenal();

        long retraso = Pantallas.minutosRetraso(r, foto);
        info.setText("Canal: " + Pantallas.canal(c) + (retraso > 0 ? " · sin llegar, " + retraso + " min de retraso" : ""));
        boolean confirmada = r.getStatus() == ReservationStatus.CONFIRMED;
        boolean hoy = r.getDate().equals(foto.now.toLocalDate());
        btnLlegada.setDisable(!confirmada || !hoy);
        btnNoPresentado.setDisable(!confirmada || retraso < Pantallas.MINUTOS_NO_PRESENTADO);
        if (confirmada && retraso < Pantallas.MINUTOS_NO_PRESENTADO) {
            btnNoPresentado.setTooltip(new Tooltip("Se activa " + Pantallas.MINUTOS_NO_PRESENTADO
                    + " min después de la hora de la reserva si el cliente no ha llegado."));
        }
        btnCerrar.setText("Cerrar");
        btnGuardar.setText("Guardar cambios");
        ayudaPie.setText("«Marcar no presentado» se activa " + Pantallas.MINUTOS_NO_PRESENTADO
                + " min después de la hora de la reserva. Pide confirmación y libera la mesa.");
        if (!Pantallas.activa(r)) {
            for (Control campo : new Control[]{nombre, telefono, correo, fecha, hora, minuto, personas, zona, mesa,
                    observaciones, canalTelefono, canalWhatsapp, canalPersona, canalApp, senalPagada}) {
                campo.setDisable(true);
            }
            btnGuardar.setVisible(false);
            btnGuardar.setManaged(false);
            disponibilidad.setVisible(false);
            disponibilidad.setManaged(false);
            ayudaPie.setText("Esta reserva está " + Pantallas.estado(r.getStatus()).toLowerCase() + ": solo se puede consultar.");
        }
        return true;
    }

    private void rellenarCliente() {
        String tel = ClientValidation.normalizePhone(telefono.getText());
        if (tel.length() != 9) {
            clienteConocido.setText("");
            return;
        }
        String nombreConocido = null;
        String correoConocido = "";
        try {
            for (Customer c : datos.loadCustomers()) {
                if (ClientValidation.normalizePhone(c.getPhone()).equals(tel)) {
                    nombreConocido = c.getName();
                    correoConocido = c.getEmail();
                }
            }
        } catch (IOException e) {
            nombreConocido = null;
        }
        int veces = 0;
        for (Reservation r : foto.reservations) {
            if (ClientValidation.normalizePhone(r.getPhone()).equals(tel)) {
                veces++;
                if (nombreConocido == null) {
                    nombreConocido = r.getCustomerName();
                }
            }
        }
        if (nombreConocido == null) {
            clienteConocido.setText("Cliente nuevo.");
            return;
        }
        if (nombre.getText().isBlank()) {
            nombre.setText(nombreConocido);
        }
        if (correo.getText().isBlank() && correoConocido != null) {
            correo.setText(correoConocido);
        }
        clienteConocido.setText("Cliente conocido · " + veces + (veces == 1 ? " reserva" : " reservas"));
    }

    private LocalTime horaElegida() {
        if (hora.getValue() == null || minuto.getValue() == null) return null;
        try {
            return LocalTime.of(hora.getValue(), Integer.parseInt(minuto.getValue()));
        } catch (NumberFormatException | java.time.DateTimeException ex) {
            return null;
        }
    }

    private DiningZone zonaElegida() {
        if (INTERIOR.equals(zona.getValue())) {
            return DiningZone.INTERIOR;
        }
        if (TERRAZA.equals(zona.getValue())) {
            return DiningZone.TERRACE;
        }
        return null;
    }

    private String etiquetaDe(String id) {
        int aforo = 0;
        for (String parte : AvailabilityService.tableIdsOf(id)) {
            var t = Pantallas.mesa(foto.tables, parte);
            if (t != null) {
                aforo += t.getCapacity();
            }
        }
        return Pantallas.mesaTexto(foto.tables, id) + " · " + aforo + " pers.";
    }

    private void actualizarMesas() {
        actualizando = true;
        try {
            rellenarMesas();
        } finally {
            actualizando = false;
        }
    }

    private void rellenarMesas() {
        String antes = mesa.getValue();
        opciones.clear();
        List<String> items = new ArrayList<>();
        items.add(SIN_MESA);
        LocalTime horaSeleccionada = horaElegida();
        if (fecha.getValue() == null || horaSeleccionada == null) {
            mesa.getItems().setAll(items);
            mesa.setValue(SIN_MESA);
            disponibilidad.setText("Selecciona una hora disponible para ver las mesas libres.");
            return;
        }
        String ignorar = reserva == null ? null : reserva.getCode();
        opciones.addAll(disponibles.options(foto, fecha.getValue(), horaSeleccionada, personas.getValue(),
                zonaElegida(), ignorar, null));
        for (TableAssignment a : opciones) {
            items.add(etiquetaDe(a.id()));
        }
        mesa.getItems().setAll(items);
        if (antes != null && items.contains(antes) && (mesaTocada || !SIN_MESA.equals(antes))) {
            mesa.setValue(antes);
        } else {
            mesa.setValue(opciones.isEmpty() ? SIN_MESA : items.get(1));
        }
        String turno = Pantallas.turno(horaSeleccionada).toLowerCase();
        if (opciones.isEmpty()) {
            disponibilidad.setText("No hay mesas libres para " + personas.getValue() + " personas en la "
                    + turno + (zonaElegida() == null ? "" : " (" + zona.getValue().toLowerCase() + ")") + ".");
        } else {
            disponibilidad.setText("Hay sitio: " + opciones.size() + (opciones.size() == 1 ? " opción libre" : " opciones libres")
                    + " para " + personas.getValue() + " personas en la " + turno + ".");
        }
    }

    private void actualizarSenal() {
        int p = personas.getValue();
        if (foto.policy.requiresDeposit(p)) {
            senalPagada.setDisable(reserva != null && !Pantallas.activa(reserva));
            senalAyuda.setText(String.format("Importe: %.2f € (%.2f € por persona a partir de %d personas)",
                    foto.policy.depositFor(p), foto.policy.getAmountPerPerson(), foto.policy.getMinPartySize()));
        } else if (reserva != null && DepositService.isPaid(reserva)) {
            senalPagada.setSelected(true);
            senalPagada.setDisable(true);
            senalAyuda.setText("La señal de esta reserva ya consta como pagada; el cambio de política no la elimina.");
        } else {
            senalPagada.setSelected(false);
            senalPagada.setDisable(true);
            senalAyuda.setText(foto.policy.isActive()
                    ? "No se pide: menos de " + foto.policy.getMinPartySize() + " personas."
                    : "La señal está desactivada.");
        }
    }

    private String mesaElegida() {
        int i = mesa.getItems().indexOf(mesa.getValue());
        if (i <= 0) {
            return null;
        }
        if (i - 1 < opciones.size()) {
            return opciones.get(i - 1).id();
        }
        return reserva != null ? reserva.getTableId() : null;
    }

    private ReservationChannel canalElegido() {
        if (canalWhatsapp.isSelected()) {
            return ReservationChannel.WHATSAPP;
        }
        if (canalPersona.isSelected()) {
            return ReservationChannel.IN_PERSON;
        }
        if (canalApp.isSelected()) {
            return ReservationChannel.APP;
        }
        return ReservationChannel.PHONE;
    }

    private static String sinSenal(String notas) {
        if (notas == null) {
            return "";
        }
        String n = notas.replace(". " + DepositService.PAID_NOTE, "").replace(DepositService.PAID_NOTE, "");
        return n.trim();
    }

    private String notasFinales() {
        Reservation tmp = new Reservation();
        tmp.setNotes(observaciones.getText().trim());
        if (senalPagada.isSelected()) {
            DepositService.markPaid(tmp);
        }
        return tmp.getNotes();
    }

    private boolean validar() {
        List<String> fallos = new ArrayList<>();
        for (Control c : new Control[]{nombre, telefono, correo, fecha, hora, minuto}) {
            c.getStyleClass().remove("field-error");
        }
        String e = ClientValidation.nameError(nombre.getText());
        if (e != null) {
            nombre.getStyleClass().add("field-error");
            fallos.add("Escribe el nombre del cliente.");
        }
        e = ClientValidation.phoneError(telefono.getText());
        if (e != null) {
            telefono.getStyleClass().add("field-error");
            fallos.add("El teléfono es obligatorio y tiene 9 cifras, por ejemplo 612345678.");
        }
        if (!correo.getText().isBlank() && ClientValidation.emailError(correo.getText()) != null) {
            correo.getStyleClass().add("field-error");
            fallos.add("El correo no es válido. Escribe uno como nombre@correo.es o déjalo vacío.");
        }
        if (fecha.getValue() == null) {
            fecha.getStyleClass().add("field-error");
            fallos.add("Elige la fecha.");
        } else if (reserva == null && fecha.getValue().isBefore(foto.now.toLocalDate())) {
            fecha.getStyleClass().add("field-error");
            fallos.add("La fecha no puede ser anterior a hoy.");
        }
        LocalTime horaSeleccionada = horaElegida();
        if (horaSeleccionada == null) {
            hora.getStyleClass().add("field-error");
            minuto.getStyleClass().add("field-error");
            fallos.add("Selecciona una hora y sus minutos disponibles para ese día.");
        } else if (fecha.getValue() != null
                && !estaDentroDeTurno(horaSeleccionada, fecha.getValue())
                && !(reserva != null && fecha.getValue().equals(reserva.getDate())
                        && horaSeleccionada.equals(reserva.getTime()))) {
            hora.getStyleClass().add("field-error");
            minuto.getStyleClass().add("field-error");
            fallos.add("La hora debe estar dentro de un turno activo para ese día.");
        } else if (reserva == null && fecha.getValue() != null
                && fecha.getValue().equals(foto.now.toLocalDate())
                && !horaSeleccionada.isAfter(foto.now.toLocalTime())) {
            hora.getStyleClass().add("field-error");
            fallos.add("Para hoy, la hora debe ser posterior a la hora actual.");
        }
        if (fallos.isEmpty()) {
            errores.setVisible(false);
            errores.setManaged(false);
            return true;
        }
        errores.setText(String.join("\n", fallos));
        errores.setVisible(true);
        errores.setManaged(true);
        stage.sizeToScene();
        return false;
    }

    private boolean estaDentroDeTurno(LocalTime horaElegida, LocalDate dia) {
        return foto.shifts.stream().anyMatch(turno -> turno.isActive()
                && turno.appliesTo(dia) && turno.contains(horaElegida));
    }

    @FXML
    private void guardar() {
        if (!validar()) {
            return;
        }
        try {
            if (reserva == null) {
                guardarNueva();
            } else {
                guardarCambios();
            }
        } catch (IOException e) {
            Pantallas.error(stage, "No se han podido guardar los datos", e.getMessage());
        }
    }

    private void guardarNueva() throws IOException {
        LocalDate d = fecha.getValue();
        LocalTime h = horaElegida();
        int p = personas.getValue();
        if (opciones.isEmpty()) {
            boolean apuntar = Pantallas.elegir(stage, "No se ha encontrado mesa para " + p + " personas",
                    "El " + d.format(Pantallas.FECHA_CORTA) + " a las " + h + " (" + Pantallas.turno(h).toLowerCase()
                            + ") no hay una mesa individual ni una combinación disponible"
                            + (zonaElegida() == null ? "" : " en " + zona.getValue().toLowerCase())
                            + ".\nAntes de apuntar al cliente, comprueba en el plano de sala si procede configurar una unión para esa fecha."
                            + "\nDespués puedes apuntarlo en la lista de espera o volver a cambiar los datos.",
                    "Apuntar en la lista de espera", "Cambiar los datos");
            if (apuntar) {
                apuntarEnLista(d, h, p);
            }
            return;
        }
        Snapshot s = datos.snapshot();
        Reservation r = new Reservation();
        r.setCode(new ReservationService(datos).nextCode());
        r.setCustomerName(nombre.getText().trim());
        r.setPhone(ClientValidation.normalizePhone(telefono.getText()));
        r.setDate(d);
        r.setTime(h);
        r.setPartySize(p);
        r.setPreferredZone(zonaElegida());
        r.setChannel(canalElegido());
        r.setStatus(ReservationStatus.CONFIRMED);
        r.setTableId(mesaElegida());
        r.setNotes(notasFinales());
        s.reservations.add(r);
        datos.saveReservations(s.reservations);
        datos.rememberCustomer(r.getCustomerName(), r.getPhone(), correo.getText().trim());
        creada = r;
        stage.close();
    }

    private void apuntarEnLista(LocalDate d, LocalTime h, int p) throws IOException {
        BookingRequest req = new BookingRequest();
        req.setName(nombre.getText());
        req.setPhone(telefono.getText());
        req.setEmail(correo.getText());
        req.setDate(d);
        req.setTime(h);
        req.setPartySize(p);
        req.setZone(zonaElegida());
        WaitlistEntry e = new WaitlistService(datos).join(req);
        Window owner = stage.getOwner();
        stage.close();
        if (owner != null) {
            Pantallas.<ListaEsperaController>irEnMarcoEncargado(owner.getScene().getRoot(), Pantallas.LISTA_ESPERA,
                    c -> c.mostrar(d, h, null, null, e.getId()));
        }
    }

    private void guardarCambios() throws IOException {
        Reservation r = reserva;
        LocalDate d = fecha.getValue();
        LocalTime h = horaElegida();
        int p = personas.getValue();
        String m = mesaElegida();
        List<String> cambios = new ArrayList<>();
        if (!nombre.getText().trim().equals(r.getCustomerName())) {
            cambios.add("Nombre: " + nombre.getText().trim());
        }
        if (!ClientValidation.normalizePhone(telefono.getText()).equals(ClientValidation.normalizePhone(r.getPhone()))) {
            cambios.add("Teléfono: " + Pantallas.telefono(telefono.getText()));
        }
        if (!d.equals(r.getDate())) {
            cambios.add("Fecha: " + r.getDate().format(Pantallas.FECHA_CORTA) + " → " + d.format(Pantallas.FECHA_CORTA));
        }
        if (!h.equals(r.getTime())) {
            cambios.add("Hora: " + r.getTime() + " → " + h);
        }
        if (p != r.getPartySize()) {
            cambios.add("Personas: " + r.getPartySize() + " → " + p);
        }
        if (zonaElegida() != r.getPreferredZone()) {
            cambios.add("Zona: " + Pantallas.zona(r.getPreferredZone()) + " → " + Pantallas.zona(zonaElegida()));
        }
        String mesaAntes = r.hasTable() ? r.getTableId() : null;
        if (m == null ? mesaAntes != null : !m.equals(mesaAntes)) {
            cambios.add("Mesa: " + (mesaAntes == null ? "sin mesa" : mesaAntes) + " → " + (m == null ? "sin mesa" : m));
        }
        if (!notasFinales().equals(r.getNotes())) {
            cambios.add(senalPagada.isSelected() != DepositService.isPaid(r)
                    ? "Señal: " + (senalPagada.isSelected() ? "pagada" : "pendiente") : "Observaciones");
        }
        if (canalElegido() != r.getChannel()) {
            cambios.add("Canal: " + Pantallas.canal(canalElegido()));
        }
        if (cambios.isEmpty() && correo.getText().isBlank()) {
            stage.close();
            return;
        }
        boolean cambiaHueco = !d.equals(r.getDate()) || !h.equals(r.getTime()) || p != r.getPartySize()
                || zonaElegida() != r.getPreferredZone();
        if (cambiaHueco && m == null && opciones.isEmpty()) {
            Pantallas.info(stage, "No quedan mesas libres con esos datos",
                    "Para " + p + " personas el " + d.format(Pantallas.FECHA_CORTA) + " a las " + h
                            + " no hay ninguna mesa libre. La reserva no se ha cambiado.");
            return;
        }
        if (!cambios.isEmpty() && !Pantallas.confirmar(stage, "¿Guardar los cambios de la reserva " + r.getCode() + "?",
                String.join("\n", cambios), "Guardar cambios")) {
            return;
        }
        Snapshot s = datos.snapshot();
        Reservation x = Pantallas.buscar(s.reservations, r.getCode());
        if (x == null) {
            Pantallas.error(stage, "No se encuentra la reserva " + r.getCode(), "Puede que se haya borrado del fichero.");
            return;
        }
        x.setCustomerName(nombre.getText().trim());
        x.setPhone(ClientValidation.normalizePhone(telefono.getText()));
        x.setDate(d);
        x.setTime(h);
        x.setPartySize(p);
        x.setPreferredZone(zonaElegida());
        x.setTableId(m);
        x.setNotes(notasFinales());
        x.setChannel(canalElegido());
        datos.saveReservations(s.reservations);
        datos.rememberCustomer(x.getCustomerName(), x.getPhone(), correo.getText().trim());
        stage.close();
    }

    @FXML
    private void marcarLlegada() {
        Reservation r = reserva;
        if (!Pantallas.confirmar(stage, "¿Marcar la llegada de la reserva " + r.getCode() + "?", resumen(r), "Marcar llegada")) {
            return;
        }
        if (cambiarEstado(ReservationStatus.ARRIVED)) {
            stage.close();
        }
    }

    @FXML
    private void marcarNoPresentado() {
        Reservation r = reserva;
        if (!Pantallas.confirmar(stage, "¿Marcar la reserva " + r.getCode() + " como «No presentado»?",
                resumen(r) + "\nLleva " + Pantallas.minutosRetraso(r, foto) + " min de retraso. La mesa quedará libre.",
                "Marcar no presentado")) {
            return;
        }
        if (cambiarEstado(ReservationStatus.NO_SHOW)) {
            noPresentado = true;
            stage.close();
        }
    }

    private boolean cambiarEstado(ReservationStatus nuevo) {
        try {
            Snapshot s = datos.snapshot();
            Reservation x = Pantallas.buscar(s.reservations, reserva.getCode());
            if (x == null || x.getStatus() != ReservationStatus.CONFIRMED) {
                Pantallas.error(stage, "No se puede cambiar el estado", "La reserva ya no está confirmada.");
                return false;
            }
            x.setStatus(nuevo);
            datos.saveReservations(s.reservations);
            reserva.setStatus(nuevo);
            return true;
        } catch (IOException e) {
            Pantallas.error(stage, "No se han podido guardar los datos", e.getMessage());
            return false;
        }
    }

    private String resumen(Reservation r) {
        return r.getCustomerName() + " · " + r.getPartySize() + " personas · " + r.getTime() + " · "
                + (r.hasTable() ? "mesa " + Pantallas.mesaTexto(foto.tables, r.getTableId()) : "sin mesa");
    }

    @FXML
    private void cerrar() {
        stage.close();
    }
}
