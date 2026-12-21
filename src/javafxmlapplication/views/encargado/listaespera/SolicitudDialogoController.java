package javafxmlapplication.views.encargado.listaespera;

import java.io.IOException;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.Spinner;
import javafx.scene.control.SpinnerValueFactory;
import javafx.scene.control.TextField;
import javafx.stage.Modality;
import javafx.stage.Stage;
import javafx.stage.Window;
import javafxmlapplication.shared.model.DiningZone;
import javafxmlapplication.shared.model.Shift;
import javafxmlapplication.shared.service.AvailabilityService;
import javafxmlapplication.shared.service.BookingRequest;
import javafxmlapplication.shared.service.ClientValidation;
import javafxmlapplication.shared.service.RestaurantData;
import javafxmlapplication.views.encargado.reservas.Pantallas;

public class SolicitudDialogoController {

    private static final String CUALQUIERA = "Cualquiera";
    private static final String INTERIOR = "Interior";
    private static final String TERRAZA = "Terraza";

    @FXML private Label cuando;
    @FXML private TextField nombre;
    @FXML private TextField telefono;
    @FXML private Spinner<Integer> personas;
    @FXML private ComboBox<LocalTime> hora;
    @FXML private ComboBox<String> zona;
    @FXML private Label errores;

    private Stage stage;
    private LocalDate dia;
    private BookingRequest resultado;

    public static BookingRequest abrir(Window owner, LocalDate dia, Shift turno) {
        try {
            FXMLLoader loader = new FXMLLoader(SolicitudDialogoController.class.getResource("SolicitudDialogo.fxml"));
            Parent root = loader.load();
            SolicitudDialogoController c = loader.getController();
            c.stage = new Stage();
            if (owner != null) {
                c.stage.initOwner(owner);
            }
            c.stage.initModality(Modality.WINDOW_MODAL);
            c.stage.setTitle("Añadir a la lista de espera");
            c.stage.setScene(new Scene(root));
            c.stage.setResizable(false);
            c.preparar(dia, turno);
            c.stage.showAndWait();
            return c.resultado;
        } catch (IOException e) {
            Pantallas.error(owner, "No se ha podido abrir la ventana", e.getMessage());
            return null;
        }
    }

    private void preparar(LocalDate d, Shift turno) throws IOException {
        if (d == null) {
            d = new RestaurantData().now().toLocalDate();
        }
        dia = d;
        cuando.setText("Para el " + d.format(Pantallas.FECHA) + " · " + (turno == null ? "sin turno" : turno.getName()));
        personas.setValueFactory(new SpinnerValueFactory.IntegerSpinnerValueFactory(1, ClientValidation.MAX_PARTY, 2));
        RestaurantData datos = new RestaurantData();
        List<LocalTime> horas = new ArrayList<>();
        for (LocalTime t : new AvailabilityService().bookableTimes(datos.snapshot(), d)) {
            if (turno == null || (turno.appliesTo(d) && turno.contains(t))) {
                horas.add(t);
            }
        }
        hora.getItems().setAll(horas);
        if (!horas.isEmpty()) {
            hora.setValue(horas.get(0));
        }
        zona.getItems().setAll(CUALQUIERA, INTERIOR, TERRAZA);
        zona.setValue(CUALQUIERA);
    }

    @FXML
    private void aceptar() {
        List<String> fallos = new ArrayList<>();
        nombre.getStyleClass().remove("field-error");
        telefono.getStyleClass().remove("field-error");
        hora.getStyleClass().remove("field-error");
        if (ClientValidation.nameError(nombre.getText()) != null) {
            nombre.getStyleClass().add("field-error");
            fallos.add("Escribe el nombre.");
        }
        if (ClientValidation.phoneError(telefono.getText()) != null) {
            telefono.getStyleClass().add("field-error");
            fallos.add("El teléfono es obligatorio y tiene 9 cifras, por ejemplo 612345678.");
        }
        if (hora.getValue() == null) {
            hora.getStyleClass().add("field-error");
            fallos.add(hora.getItems().isEmpty()
                    ? "En este día y turno ya no quedan horas en las que reservar."
                    : "Elige la hora deseada.");
        }
        if (!fallos.isEmpty()) {
            errores.setText(String.join("\n", fallos));
            errores.setVisible(true);
            errores.setManaged(true);
            stage.sizeToScene();
            return;
        }
        BookingRequest req = new BookingRequest();
        req.setName(nombre.getText());
        req.setPhone(telefono.getText());
        req.setDate(dia);
        req.setTime(hora.getValue());
        req.setPartySize(personas.getValue());
        req.setZone(INTERIOR.equals(zona.getValue()) ? DiningZone.INTERIOR
                : TERRAZA.equals(zona.getValue()) ? DiningZone.TERRACE : null);
        resultado = req;
        stage.close();
    }

    @FXML
    private void cancelar() {
        stage.close();
    }
}
