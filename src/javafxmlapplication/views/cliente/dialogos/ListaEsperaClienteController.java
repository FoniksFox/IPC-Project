package javafxmlapplication.views.cliente.dialogos;

import java.io.IOException;
import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafxmlapplication.shared.model.WaitlistEntry;
import javafxmlapplication.shared.service.WaitlistService;
import javafxmlapplication.views.cliente.ClienteSession;

/** Ventana «Lista de espera»: posición de la solicitud y opción de quitarse de la lista. */
public class ListaEsperaClienteController {

    @FXML private Button closeButton;
    @FXML private Label positionLabel;
    @FXML private Label detailLabel;

    private final WaitlistService waitlist = new WaitlistService(ClienteSession.DATA);
    private WaitlistEntry entry;
    private boolean left;

    public void setData(WaitlistEntry entry) {
        this.entry = entry;
        int position;
        try {
            position = waitlist.position(entry.getId());
        } catch (IOException e) {
            position = 0;
        }
        positionLabel.setText("Posición en lista: " + (position > 0 ? position : "-"));
        detailLabel.setText(ClienteSession.longDate(entry.getDate()) + " a las " + entry.getDesiredTime()
                + " · " + entry.getPartySize() + " personas · "
                + ClienteSession.zoneLabel(entry.getZone()) + "\n"
                + "Te avisaremos si se libera una mesa para esta solicitud.");
    }

    public boolean hasLeft() {
        return left;
    }

    @FXML
    private void onQuitarse(ActionEvent event) {
        boolean sure = ClienteSession.confirm(closeButton, "¿Quitarse de la lista de espera?",
                "Se borrará tu solicitud para el " + ClienteSession.longDate(entry.getDate()) + " a las "
                + entry.getDesiredTime() + " (" + entry.getPartySize() + " personas).",
                "Quitarme de la lista", "Volver");
        if (!sure) {
            return;
        }
        try {
            waitlist.leave(entry.getId());
            left = true;
            ClienteSession.info(closeButton, "Lista de espera",
                    "Ya no estás en la lista de espera para esa fecha.");
            ClienteSession.close(closeButton);
        } catch (IOException e) {
            ClienteSession.error(closeButton, e.getMessage());
        }
    }

    @FXML
    private void onVolver(ActionEvent event) {
        ClienteSession.close(closeButton);
    }
}
