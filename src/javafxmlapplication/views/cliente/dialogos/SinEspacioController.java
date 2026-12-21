package javafxmlapplication.views.cliente.dialogos;

import java.util.List;
import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafxmlapplication.shared.service.AvailabilityService;
import javafxmlapplication.shared.service.BookingRequest;
import javafxmlapplication.views.cliente.ClienteSession;
import javafxmlapplication.views.cliente.ReservaFlow;

/** Ventana «Sin espacio libre»: muestra los horarios libres de ese día y ofrece la lista de espera. */
public class SinEspacioController {

    /** Qué ha elegido el cliente. */
    public enum Choice { JOIN, BACK, CANCEL }

    @FXML private Button closeButton;
    @FXML private Label messageLabel;
    @FXML private Label slotsLabel;

    private Choice choice = Choice.BACK;

    public void setData(BookingRequest req, List<AvailabilityService.FreeSlot> slots) {
        messageLabel.setText("No hay ninguna mesa libre para " + req.getPartySize() + " personas el "
                + ClienteSession.longDate(req.getDate()) + " a las " + req.getTime()
                + " (zona: " + ClienteSession.zoneLabel(req.getZone()).toLowerCase() + ").");
        slotsLabel.setText(ReservaFlow.freeSlotsText(slots)
                + (slots.isEmpty() ? "" : "\nPulsa «Volver» para cambiar la hora o la zona."));
    }

    public Choice getChoice() {
        return choice;
    }

    @FXML
    private void onAceptar(ActionEvent event) {
        choice = Choice.JOIN;
        ClienteSession.close(closeButton);
    }

    @FXML
    private void onVolver(ActionEvent event) {
        choice = Choice.BACK;
        ClienteSession.close(closeButton);
    }

    @FXML
    private void onCancelarReserva(ActionEvent event) {
        choice = Choice.CANCEL;
        ClienteSession.close(closeButton);
    }
}
