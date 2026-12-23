package javafxmlapplication.views.encargado.reservas;

import java.io.IOException;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.List;
import java.util.Optional;
import java.util.function.Consumer;
import javafx.fxml.FXMLLoader;
import javafx.scene.Node;
import javafx.scene.Parent;
import javafx.scene.layout.StackPane;
import javafx.scene.control.Alert;
import javafx.scene.control.ButtonBar.ButtonData;
import javafx.scene.control.ButtonType;
import javafx.scene.control.DatePicker;
import javafx.scene.layout.Region;
import javafx.stage.Window;
import javafx.util.StringConverter;
import javafxmlapplication.shared.model.DiningTable;
import javafxmlapplication.shared.model.DiningZone;
import javafxmlapplication.shared.model.Reservation;
import javafxmlapplication.shared.model.ReservationChannel;
import javafxmlapplication.shared.model.ReservationStatus;
import javafxmlapplication.shared.model.WaitlistEntry;
import javafxmlapplication.shared.model.WaitlistStatus;
import javafxmlapplication.shared.service.AvailabilityService;
import javafxmlapplication.shared.service.ClientValidation;
import javafxmlapplication.shared.service.RestaurantData;
import javafxmlapplication.shared.service.RestaurantData.Snapshot;

public final class Pantallas {

    public static final String RESERVAS = "/javafxmlapplication/views/encargado/reservas/Reservas.fxml";
    public static final String HISTORIAL = "/javafxmlapplication/views/encargado/historial/Historial.fxml";
    public static final String LISTA_ESPERA = "/javafxmlapplication/views/encargado/listaespera/ListaEspera.fxml";

    public static final int MINUTOS_NO_PRESENTADO = 30;
    public static final int MINUTOS_AVISO_RETRASO = 15;
    public static final LocalTime HORA_COMIDA = LocalTime.of(13, 0);
    public static final LocalTime HORA_CENA = LocalTime.of(21, 0);
    public static final DateTimeFormatter FECHA = DateTimeFormatter.ofPattern("dd/MM/yyyy");
    public static final DateTimeFormatter FECHA_CORTA = DateTimeFormatter.ofPattern("dd/MM");

    private Pantallas() {
    }

    public static <T> void ir(Node origen, String ruta, Consumer<T> preparar) {
        try {
            FXMLLoader loader = new FXMLLoader(Pantallas.class.getResource(ruta));
            Parent vista = loader.load();
            if (preparar != null) {
                preparar.accept(loader.getController());
            }
            origen.getScene().setRoot(vista);
        } catch (IOException e) {
            error(origen.getScene().getWindow(), "No se ha podido abrir la pantalla", e.getMessage());
        }
    }

    /**
     * Cambia el contenido dentro del marco del encargado cuando está abierto.
     * Si la vista se abrió de forma aislada, conserva la navegación anterior.
     */
    public static <T> void irEnMarcoEncargado(Node origen, String ruta, Consumer<T> preparar) {
        try {
            Parent raiz = origen.getScene().getRoot();
            Node host = raiz.lookup("#contentHost");
            FXMLLoader loader = new FXMLLoader(Pantallas.class.getResource(ruta));
            Parent vista = loader.load();
            if (preparar != null) {
                preparar.accept(loader.getController());
            }
            if (host instanceof StackPane) {
                ((StackPane) host).getChildren().setAll(vista);
            } else {
                origen.getScene().setRoot(vista);
            }
        } catch (IOException e) {
            error(origen.getScene().getWindow(), "No se ha podido abrir la pantalla", e.getMessage());
        }
    }

    public static boolean confirmar(Window owner, String cabecera, String texto, String aceptar) {
        ButtonType si = new ButtonType(aceptar, ButtonData.OK_DONE);
        ButtonType no = new ButtonType("Volver", ButtonData.CANCEL_CLOSE);
        Alert a = alerta(Alert.AlertType.CONFIRMATION, owner, cabecera, texto, si, no);
        Optional<ButtonType> r = a.showAndWait();
        return r.isPresent() && r.get() == si;
    }

    public static boolean elegir(Window owner, String cabecera, String texto, String opcion, String otra) {
        ButtonType si = new ButtonType(opcion, ButtonData.OK_DONE);
        ButtonType no = new ButtonType(otra, ButtonData.CANCEL_CLOSE);
        Optional<ButtonType> r = alerta(Alert.AlertType.CONFIRMATION, owner, cabecera, texto, si, no).showAndWait();
        return r.isPresent() && r.get() == si;
    }

    public static void info(Window owner, String cabecera, String texto) {
        alerta(Alert.AlertType.INFORMATION, owner, cabecera, texto, new ButtonType("Aceptar", ButtonData.OK_DONE))
                .showAndWait();
    }

    public static void error(Window owner, String cabecera, String texto) {
        alerta(Alert.AlertType.ERROR, owner, cabecera, texto, new ButtonType("Aceptar", ButtonData.OK_DONE))
                .showAndWait();
    }

    private static Alert alerta(Alert.AlertType tipo, Window owner, String cabecera, String texto, ButtonType... botones) {
        Alert a = new Alert(tipo, texto, botones);
        if (owner != null) {
            a.initOwner(owner);
        }
        a.setTitle("Reservas");
        a.setHeaderText(cabecera);
        a.getDialogPane().setMinWidth(500);
        a.getDialogPane().setMinHeight(Region.USE_PREF_SIZE);
        a.getDialogPane().getStylesheets().add(Pantallas.class
                .getResource("/javafxmlapplication/shared/ui/styles/common.css").toExternalForm());
        a.getDialogPane().getStyleClass().add("app-dialog");
        a.setResizable(true);
        return a;
    }

    public static void formatoFecha(DatePicker picker) {
        picker.setPromptText("dd/mm/aaaa");
        picker.setConverter(new StringConverter<LocalDate>() {
            @Override
            public String toString(LocalDate d) {
                return d == null ? "" : d.format(FECHA);
            }

            @Override
            public LocalDate fromString(String s) {
                if (s == null || s.isBlank()) {
                    return null;
                }
                try {
                    return LocalDate.parse(s.trim(), FECHA);
                } catch (DateTimeParseException e) {
                    return picker.getValue();
                }
            }
        });
    }

    public static String telefono(String phone) {
        String d = ClientValidation.normalizePhone(phone);
        if (d.length() == 9) {
            return d.substring(0, 3) + " " + d.substring(3, 6) + " " + d.substring(6);
        }
        return phone == null ? "" : phone;
    }

    public static String zona(DiningZone z) {
        if (z == null) {
            return "Cualquiera";
        }
        return z == DiningZone.INTERIOR ? "Interior" : "Terraza";
    }

    public static String canal(ReservationChannel c) {
        if (c == null) {
            return "";
        }
        switch (c) {
            case APP: return "App";
            case WHATSAPP: return "WhatsApp";
            case IN_PERSON: return "En persona";
            default: return "Teléfono";
        }
    }

    public static String estado(ReservationStatus s) {
        switch (s) {
            case ARRIVED: return "Llegada";
            case NO_SHOW: return "No presentado";
            case CANCELLED: return "Cancelada";
            default: return "Confirmada";
        }
    }

    public static String estado(WaitlistStatus s) {
        return s == WaitlistStatus.OFFERED ? "Avisado" : "Esperando";
    }

    public static boolean activa(Reservation r) {
        return r.getStatus() == ReservationStatus.CONFIRMED || r.getStatus() == ReservationStatus.ARRIVED;
    }

    public static String turno(LocalTime hora) {
        try {
            for (javafxmlapplication.shared.model.Shift shift : new RestaurantData().snapshot().shifts) {
                if (shift.isActive() && shift.contains(hora)) return shift.getName();
            }
        } catch (IOException ignored) {
            // Fallback for dialogs that still need to show a readable shift label.
        }
        return "COMIDA".equals(AvailabilityService.shiftKey(hora)) ? "Comida" : "Cena";
    }

    public static LocalTime horaDeTurno(boolean cena) {
        return cena ? HORA_CENA : HORA_COMIDA;
    }

    public static long minutosRetraso(Reservation r, Snapshot s) {
        if (r.getStatus() != ReservationStatus.CONFIRMED || !r.getDate().equals(s.now.toLocalDate())) {
            return 0;
        }
        long m = java.time.Duration.between(r.getTime(), s.now.toLocalTime()).toMinutes();
        return Math.max(0, m);
    }

    public static Reservation buscar(List<Reservation> lista, String codigo) {
        for (Reservation r : lista) {
            if (r.getCode().equalsIgnoreCase(codigo)) {
                return r;
            }
        }
        return null;
    }

    public static WaitlistEntry buscarSolicitud(List<WaitlistEntry> lista, String id) {
        for (WaitlistEntry e : lista) {
            if (e.getId().equals(id)) {
                return e;
            }
        }
        return null;
    }

    public static DiningTable mesa(List<DiningTable> mesas, String id) {
        for (DiningTable t : mesas) {
            if (t.getId().equals(id)) {
                return t;
            }
        }
        return null;
    }

    public static String mesaTexto(List<DiningTable> mesas, String id) {
        DiningTable mesa = mesa(mesas, id);
        return mesa == null ? id : mesa.getDisplayId();
    }
}
