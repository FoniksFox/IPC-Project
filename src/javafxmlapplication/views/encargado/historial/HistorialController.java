package javafxmlapplication.views.encargado.historial;

import java.io.IOException;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import javafx.beans.property.ReadOnlyObjectWrapper;
import javafx.beans.property.ReadOnlyStringWrapper;
import javafx.fxml.FXML;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.scene.layout.HBox;
import javafxmlapplication.shared.model.Customer;
import javafxmlapplication.shared.model.Reservation;
import javafxmlapplication.shared.model.ReservationStatus;
import javafxmlapplication.shared.service.ClientValidation;
import javafxmlapplication.shared.service.RestaurantData;
import javafxmlapplication.shared.service.RestaurantData.Snapshot;
import javafxmlapplication.views.encargado.reservas.Pantallas;

public class HistorialController {

    private static final String MES = "Último mes";
    private static final String TRES_MESES = "Últimos 3 meses";
    private static final String ANO = "Último año";
    private static final String TODO = "Todo";

    @FXML private TextField buscar;
    @FXML private ComboBox<String> periodo;
    @FXML private HBox tarjeta;
    @FXML private Label cliente;
    @FXML private Label telefono;
    @FXML private Label correo;
    @FXML private Label totales;
    @FXML private Label mensaje;
    @FXML private TableView<Reservation> tabla;
    @FXML private TableColumn<Reservation, String> colFecha;
    @FXML private TableColumn<Reservation, String> colHora;
    @FXML private TableColumn<Reservation, String> colCodigo;
    @FXML private TableColumn<Reservation, Integer> colPersonas;
    @FXML private TableColumn<Reservation, String> colZona;
    @FXML private TableColumn<Reservation, String> colMesa;
    @FXML private TableColumn<Reservation, String> colCanal;
    @FXML private TableColumn<Reservation, String> colEstado;
    @FXML private TableColumn<Reservation, String> colNotas;

    private final RestaurantData datos = new RestaurantData();
    private Snapshot foto;
    private String telefonoActual;
    private String codigoOrigen;

    @FXML
    private void initialize() {
        periodo.getItems().setAll(MES, TRES_MESES, ANO, TODO);
        periodo.setValue(ANO);
        periodo.valueProperty().addListener((o, a, b) -> mostrarReservas());
        tabla.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY);
        colFecha.setCellValueFactory(c -> new ReadOnlyStringWrapper(c.getValue().getDate().format(Pantallas.FECHA)));
        colHora.setCellValueFactory(c -> new ReadOnlyStringWrapper(c.getValue().getTime().toString()));
        colCodigo.setCellValueFactory(c -> new ReadOnlyStringWrapper(c.getValue().getCode()));
        colPersonas.setCellValueFactory(c -> new ReadOnlyObjectWrapper<>(c.getValue().getPartySize()));
        colZona.setCellValueFactory(c -> new ReadOnlyStringWrapper(Pantallas.zona(c.getValue().getPreferredZone())));
        colMesa.setCellValueFactory(c -> new ReadOnlyStringWrapper(c.getValue().hasTable() && foto != null
                ? Pantallas.mesaTexto(foto.tables, c.getValue().getTableId()) : "—"));
        colCanal.setCellValueFactory(c -> new ReadOnlyStringWrapper(Pantallas.canal(c.getValue().getChannel())));
        colEstado.setCellValueFactory(c -> new ReadOnlyStringWrapper(Pantallas.estado(c.getValue().getStatus())));
        colNotas.setCellValueFactory(c -> new ReadOnlyStringWrapper(c.getValue().getNotes()));
        vacio("Escribe el teléfono del cliente o el código de una de sus reservas.");
    }

    public void buscar(String texto) {
        buscar.setText(texto == null ? "" : texto);
        buscarPulsado();
    }

    @FXML
    private void buscarPulsado() {
        String t = buscar.getText() == null ? "" : buscar.getText().trim();
        if (t.isEmpty()) {
            vacio("Escribe el teléfono del cliente o el código de una de sus reservas.");
            return;
        }
        Snapshot s;
        try {
            s = datos.snapshot();
            foto = s;
        } catch (IOException e) {
            vacio(e.getMessage());
            return;
        }
        codigoOrigen = null;
        String tel = null;
        if (t.toUpperCase().startsWith("R-")) {
            Reservation r = Pantallas.buscar(s.reservations, t.toUpperCase());
            if (r != null) {
                tel = ClientValidation.normalizePhone(r.getPhone());
                codigoOrigen = r.getCode();
            }
        } else if (ClientValidation.phoneError(t) == null) {
            tel = ClientValidation.normalizePhone(t);
        }
        List<Reservation> suyas = tel == null ? new ArrayList<>() : reservasDe(s, tel);
        if (suyas.isEmpty()) {
            vacio("No hay ninguna reserva con el teléfono o el código «" + t + "».");
            return;
        }
        telefonoActual = tel;
        String nombre = suyas.get(0).getCustomerName();
        String mail = "";
        try {
            for (Customer c : datos.loadCustomers()) {
                if (ClientValidation.normalizePhone(c.getPhone()).equals(tel)) {
                    nombre = c.getName();
                    mail = c.getEmail();
                }
            }
        } catch (IOException e) {
            mail = "";
        }
        long noPresentado = suyas.stream().filter(r -> r.getStatus() == ReservationStatus.NO_SHOW).count();
        long canceladas = suyas.stream().filter(r -> r.getStatus() == ReservationStatus.CANCELLED).count();
        cliente.setText(nombre);
        telefono.setText(Pantallas.telefono(tel));
        correo.setText(mail == null || mail.isBlank() ? "—" : mail);
        totales.setText(suyas.size() + " · " + noPresentado + " no presentado" + (noPresentado == 1 ? "" : "s")
                + " · " + canceladas + " cancelada" + (canceladas == 1 ? "" : "s"));
        tarjeta.setVisible(true);
        tarjeta.setManaged(true);
        mensaje.setVisible(false);
        mensaje.setManaged(false);
        mostrarReservas();
    }

    private List<Reservation> reservasDe(Snapshot s, String tel) {
        List<Reservation> lista = new ArrayList<>();
        for (Reservation r : s.reservations) {
            if (ClientValidation.normalizePhone(r.getPhone()).equals(tel)) {
                lista.add(r);
            }
        }
        lista.sort(Comparator.comparing(Reservation::getDate).thenComparing(Reservation::getTime).reversed());
        return lista;
    }

    private void mostrarReservas() {
        if (telefonoActual == null) {
            return;
        }
        Snapshot s;
        try {
            s = datos.snapshot();
        } catch (IOException e) {
            vacio(e.getMessage());
            return;
        }
        LocalDate hoy = s.now.toLocalDate();
        LocalDate desde;
        if (MES.equals(periodo.getValue())) {
            desde = hoy.minusMonths(1);
        } else if (TRES_MESES.equals(periodo.getValue())) {
            desde = hoy.minusMonths(3);
        } else if (ANO.equals(periodo.getValue())) {
            desde = hoy.minusYears(1);
        } else {
            desde = LocalDate.MIN;
        }
        List<Reservation> lista = new ArrayList<>();
        for (Reservation r : reservasDe(s, telefonoActual)) {
            if (!r.getDate().isBefore(desde)) {
                lista.add(r);
            }
        }
        tabla.getItems().setAll(lista);
        for (Reservation r : lista) {
            if (r.getCode().equals(codigoOrigen)) {
                tabla.getSelectionModel().select(r);
            }
        }
    }

    private void vacio(String texto) {
        telefonoActual = null;
        tarjeta.setVisible(false);
        tarjeta.setManaged(false);
        mensaje.setText(texto);
        mensaje.setVisible(true);
        mensaje.setManaged(true);
        tabla.getItems().clear();
    }

    @FXML
    private void volver() {
        Pantallas.irEnMarcoEncargado(tabla, Pantallas.RESERVAS, null);
    }

    @FXML
    private void irListaEspera() {
        Pantallas.irEnMarcoEncargado(tabla, Pantallas.LISTA_ESPERA, null);
    }
}
