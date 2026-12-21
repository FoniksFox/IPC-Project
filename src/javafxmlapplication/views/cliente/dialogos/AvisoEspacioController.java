package javafxmlapplication.views.cliente.dialogos;

import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafxmlapplication.shared.model.WaitlistEntry;
import javafxmlapplication.shared.service.WaitlistService;
import javafxmlapplication.views.cliente.ClienteSession;

/** Ventana «Aviso: Espacio libre»: se ofrece una mesa a una solicitud de la lista de espera. */
public class AvisoEspacioController {

    /** Respuesta del cliente. */
    public enum Answer { YES, NO, LATER }

    @FXML private Button closeButton;
    @FXML private Label messageLabel;
    @FXML private Label summaryLabel;
    @FXML private Label questionLabel;
    @FXML private Label timeLeftLabel;

    private Answer answer = Answer.LATER;

    public void setData(WaitlistEntry entry) {
        String table = entry.getOfferedTableId();
        messageLabel.setText("Tiene disponible la mesa " + table + " para su solicitud en lista de espera.");
        summaryLabel.setText("Nombre: " + entry.getCustomerName() + "\n"
                + ClienteSession.longDate(entry.getDate()) + " a las " + entry.getDesiredTime() + "\n"
                + entry.getPartySize() + " personas · " + ClienteSession.zoneLabel(entry.getZone()));
        questionLabel.setText("¿Aceptar la mesa " + table + "?");
        int minutes = WaitlistService.minutesLeft(entry, ClienteSession.DATA.now());
        timeLeftLabel.setText("Dispone de " + minutes + (minutes == 1 ? " minuto" : " minutos") + " para confirmar");
    }

    public Answer getAnswer() {
        return answer;
    }

    @FXML
    private void onSi(ActionEvent event) {
        answer = Answer.YES;
        ClienteSession.close(closeButton);
    }

    @FXML
    private void onNo(ActionEvent event) {
        answer = Answer.NO;
        ClienteSession.close(closeButton);
    }

    @FXML
    private void onMasTarde(ActionEvent event) {
        answer = Answer.LATER;
        ClienteSession.close(closeButton);
    }
}
