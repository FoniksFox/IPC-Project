package javafxmlapplication.views.cliente;

import java.io.IOException;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.HashSet;
import java.util.Locale;
import java.util.Set;
import javafx.geometry.Pos;
import javafx.fxml.FXMLLoader;
import javafx.scene.Node;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.Label;
import javafx.scene.layout.HBox;
import javafx.stage.Modality;
import javafx.stage.Stage;
import javafx.stage.StageStyle;
import javafx.stage.Window;
import javafxmlapplication.shared.model.DiningZone;
import javafxmlapplication.shared.service.BookingRequest;
import javafxmlapplication.shared.service.PaymentReceipt;
import javafxmlapplication.shared.service.RestaurantData;
import javafxmlapplication.views.cliente.dialogos.AvisoController;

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
        notice(owner, title, text, "Entendido", null);
    }

    public static void error(Node owner, String text) {
        notice(owner, "No se puede continuar", text, "Entendido", null);
    }

    /** Pide confirmación con dos botones; devuelve true si se pulsa el primero. */
    public static boolean confirm(Node owner, String title, String text, String yes, String no) {
        try {
            Dialog<AvisoController> d = dialog(owner, "Aviso.fxml");
            d.controller.setData(title, text, yes, no);
            d.stage.showAndWait();
            return d.controller.isAccepted();
        } catch (IOException e) {
            error(owner, "No se ha podido mostrar el diálogo: " + e.getMessage());
            return false;
        }
    }

    private static void notice(Node owner, String title, String text, String accept, String cancel) {
        try {
            Dialog<AvisoController> d = dialog(owner, "Aviso.fxml");
            d.controller.setData(title, text, accept, cancel);
            d.stage.showAndWait();
        } catch (IOException e) {
            e.printStackTrace();
        }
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

    /** Indicador compacto de progreso del flujo de reserva. */
    public static HBox flowStepper(int pasoActivo, String... nombres) {
        HBox stepper = new HBox(7);
        stepper.setAlignment(Pos.CENTER_LEFT);
        stepper.getStyleClass().add("flow-stepper");
        for (int i = 0; i < nombres.length; i++) {
            HBox paso = new HBox(6);
            paso.setAlignment(Pos.CENTER_LEFT);
            paso.getStyleClass().add("step-item");
            paso.getStyleClass().add(i + 1 == pasoActivo ? "step-current"
                    : (i + 1 < pasoActivo ? "step-complete" : "step-upcoming"));
            Label punto = new Label(String.valueOf(i + 1));
            punto.getStyleClass().add("step-dot");
            Label nombre = new Label(nombres[i]);
            nombre.getStyleClass().add("step-name");
            paso.getChildren().addAll(punto, nombre);
            stepper.getChildren().add(paso);
            if (i < nombres.length - 1) {
                Label conector = new Label("›");
                conector.getStyleClass().add("step-connector");
                stepper.getChildren().add(conector);
            }
        }
        return stepper;
    }

    /** Recibo del pago de la señal en curso, o null si no hay señal. */
    public static PaymentReceipt receipt;
}
