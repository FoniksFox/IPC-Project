package javafxmlapplication.views.cliente;

import java.io.IOException;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.HashSet;
import java.util.Locale;
import java.util.Set;
import javafx.fxml.FXMLLoader;
import javafx.scene.Node;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.Alert;
import javafx.scene.control.ButtonBar;
import javafx.scene.control.ButtonType;
import javafx.stage.Modality;
import javafx.stage.Stage;
import javafx.stage.StageStyle;
import javafx.stage.Window;
import javafx.scene.control.Alert.AlertType;
import javafx.scene.control.DialogPane;
import javafxmlapplication.shared.model.DiningZone;
import javafxmlapplication.shared.service.BookingRequest;
import javafxmlapplication.shared.service.PaymentReceipt;
import javafxmlapplication.shared.service.RestaurantData;

/**
 * Estado compartido de la parte cliente mientras la ventana móvil está abierta
 * (cliente identificado, reserva en curso...) y utilidades de navegación entre sus pantallas.
 */
public final class ClienteSession {

    public static final String INICIO = "/javafxmlapplication/views/cliente/inicio/InicioCliente.fxml";
    public static final String RESERVA = "/javafxmlapplication/views/cliente/reserva/ReservaCliente.fxml";
    public static final String PAGO = "/javafxmlapplication/views/cliente/pago/PagoSenal.fxml";
    public static final String MIS_RESERVAS = "/javafxmlapplication/views/cliente/misreservas/MisReservas.fxml";
    public static final String DIALOGOS = "/javafxmlapplication/views/cliente/dialogos/";
    public static final String SELECCION_ROL = "/javafxmlapplication/views/inicio/Inicio.fxml";

    /** Acceso a los ficheros de la carpeta data. */
    public static final RestaurantData DATA = new RestaurantData();

    /** Teléfono del cliente identificado en «Mis reservas», o null. */
    public static String phone;
    /** Reserva que se está creando (entre «Reservar» y «Confirma tu reserva»). */
    public static BookingRequest pending;
    /** Solicitud de lista de espera cuya mesa ofrecida se está aceptando, o null. */
    public static String waitlistEntryId;
    /** Código de la reserva que se está modificando en «Mi reserva», o null para una reserva nueva. */
    public static String editingCode;
    /** Ofertas de mesa que ya se han enseñado, para no repetir el aviso cada pocos segundos. */
    public static final Set<String> shownOffers = new HashSet<>();

    private static final Locale ES = new Locale("es", "ES");
    private static final DateTimeFormatter LONG_DATE = DateTimeFormatter.ofPattern("d 'de' MMMM 'de' yyyy", ES);
    private static final DateTimeFormatter SHORT_DATE = DateTimeFormatter.ofPattern("dd/MM", ES);

    private ClienteSession() {
    }

    /** Olvida la reserva en curso (no el cliente identificado). */
    public static void clearBooking() {
        pending = null;
        waitlistEntryId = null;
        editingCode = null;
    }

    /** Cambia la pantalla de la ventana móvil por otra, sin abrir ventanas nuevas. */
    public static void show(Node from, String fxml) {
        try {
            Parent root = FXMLLoader.load(ClienteSession.class.getResource(fxml));
            from.getScene().setRoot(root);
        } catch (IOException e) {
            error(from, "No se ha podido abrir la pantalla: " + e.getMessage());
        }
    }

    /** Ventana emergente (sin marco del sistema) cargada de un FXML de la carpeta dialogos. */
    public static final class Dialog<T> {
        public final Stage stage;
        public final T controller;

        Dialog(Stage stage, T controller) {
            this.stage = stage;
            this.controller = controller;
        }
    }

    public static <T> Dialog<T> dialog(Node owner, String fxmlName) throws IOException {
        FXMLLoader loader = new FXMLLoader(ClienteSession.class.getResource(DIALOGOS + fxmlName));
        Parent root = loader.load();
        Stage stage = new Stage(StageStyle.UNDECORATED);
        Window window = owner.getScene().getWindow();
        if (window != null) {
            stage.initOwner(window);
        }
        stage.initModality(Modality.WINDOW_MODAL);
        stage.setScene(new Scene(root));
        stage.setOnShown(e -> {
            if (window == null) {
                return;
            }
            stage.setX(window.getX() + (window.getWidth() - stage.getWidth()) / 2);
            stage.setY(window.getY() + (window.getHeight() - stage.getHeight()) / 3);
        });
        return new Dialog<>(stage, loader.getController());
    }

    /** Cierra la ventana que contiene ese nodo. */
    public static void close(Node node) {
        ((Stage) node.getScene().getWindow()).close();
    }

    public static void info(Node owner, String title, String text) {
        Alert a = alert(owner, AlertType.INFORMATION, title, text);
        a.showAndWait();
    }

    public static void error(Node owner, String text) {
        Alert a = alert(owner, AlertType.WARNING, "No se puede continuar", text);
        a.showAndWait();
    }

    /** Pide confirmación con dos botones; devuelve true si se pulsa el primero. */
    public static boolean confirm(Node owner, String title, String text, String yes, String no) {
        Alert a = alert(owner, AlertType.CONFIRMATION, title, text);
        ButtonType si = new ButtonType(yes, ButtonBar.ButtonData.OK_DONE);
        ButtonType nope = new ButtonType(no, ButtonBar.ButtonData.CANCEL_CLOSE);
        a.getButtonTypes().setAll(si, nope);
        return a.showAndWait().orElse(nope) == si;
    }

    private static Alert alert(Node owner, AlertType type, String title, String text) {
        Alert a = new Alert(type);
        if (owner != null && owner.getScene() != null) {
            a.initOwner(owner.getScene().getWindow());
        }
        a.setTitle(title);
        a.setHeaderText(title);
        a.setContentText(text);
        // Mismo aspecto que el resto de la aplicación (colores, letra y botones del estilo común).
        a.setGraphic(null);
        DialogPane pane = a.getDialogPane();
        pane.getStylesheets().add(ClienteSession.class.getResource(DIALOGOS + "alertas.css").toExternalForm());
        pane.getStyleClass().add("app-alert");
        pane.setMinWidth(340);
        pane.setPrefWidth(360);
        return a;
    }

    /** Nombre de la zona tal y como lo ve el cliente; null es «Cualquiera». */
    public static String zoneLabel(DiningZone zone) {
        if (zone == null) {
            return "Cualquiera";
        }
        return zone == DiningZone.TERRACE ? "Exterior" : "Interior";
    }

    /** «21 de diciembre de 2026». */
    public static String longDate(LocalDate date) {
        return LONG_DATE.format(date);
    }

    /** «21/12». */
    public static String shortDate(LocalDate date) {
        return SHORT_DATE.format(date);
    }

    /** «60,00 €». */
    public static String euros(double amount) {
        return String.format(ES, "%.2f €", amount);
    }

    /** Recibo del pago de la señal en curso, o null si no hay señal. */
    public static PaymentReceipt receipt;
}
