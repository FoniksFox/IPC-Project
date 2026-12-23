package javafxmlapplication.views.cliente.dialogos;

import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;
import javafxmlapplication.shared.service.BookingRequest;
import javafxmlapplication.shared.service.PaymentMethod;
import javafxmlapplication.shared.service.PaymentReceipt;
import javafxmlapplication.views.cliente.ClienteSession;

/** Ventana «Confirma tu reserva»: resumen de la reserva (y de la señal, si la hay) antes de guardarla. */
public class ConfirmaReservaController {

    @FXML private Button closeButton;
    @FXML private Label dateLabel;
    @FXML private HBox flowSteps;
    @FXML private Label timeLabel;
    @FXML private Label partyLabel;
    @FXML private Label zoneLabel;
    @FXML private Label nameLabel;
    @FXML private Label codeLabel;
    @FXML private VBox depositBox;
    @FXML private VBox depositLines;

    private boolean confirmed;

    public void setData(BookingRequest req, String code, PaymentReceipt receipt) {
        flowSteps.getChildren().setAll(receipt == null
                ? ClienteSession.flowStepper(2, "Datos", "Confirmación").getChildren()
                : ClienteSession.flowStepper(3, "Datos", "Señal", "Confirmación").getChildren());
        dateLabel.setText(ClienteSession.longDate(req.getDate()));
        timeLabel.setText(req.getTime().toString());
        partyLabel.setText(req.getPartySize() + (req.getPartySize() == 1 ? " persona" : " personas"));
        zoneLabel.setText(ClienteSession.zoneLabel(req.getZone()));
        nameLabel.setText("Nombre: " + req.getName());
        codeLabel.setText("Código de Reserva: " + code);
        if (receipt != null) {
            depositBox.setVisible(true);
            depositBox.setManaged(true);
            depositLines.getChildren().add(new Label("Importe: " + ClienteSession.euros(receipt.getAmount())));
            depositLines.getChildren().add(new Label("Método pago: " + receipt.getMethod().getLabel()));
            if (receipt.getMethod() == PaymentMethod.CARD) {
                // Ni la caducidad ni el CVV se muestran: los datos bancarios no se guardan.
                depositLines.getChildren().add(new Label("Nº tarjeta: " + receipt.getMaskedCard()));
                depositLines.getChildren().add(new Label("Titular: " + receipt.getHolder()));
            }
        }
    }

    public boolean isConfirmed() {
        return confirmed;
    }

    @FXML
    private void onConfirmar(ActionEvent event) {
        confirmed = true;
        ClienteSession.close(closeButton);
    }

    @FXML
    private void onCancelar(ActionEvent event) {
        confirmed = false;
        ClienteSession.close(closeButton);
    }
}
