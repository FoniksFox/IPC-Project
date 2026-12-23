package javafxmlapplication.views.cliente.dialogos;

import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.layout.HBox;
import javafxmlapplication.views.cliente.ClienteSession;

/** Diálogo modal común para avisos, errores y confirmaciones de la parte cliente. */
public class AvisoController {

    @FXML private Label titleLabel;
    @FXML private Label messageLabel;
    @FXML private HBox buttonBox;
    @FXML private Button cancelButton;
    @FXML private Button acceptButton;

    private boolean accepted;

    public void setData(String title, String message, String acceptText, String cancelText) {
        titleLabel.setText(title);
        messageLabel.setText(message);
        acceptButton.setText(acceptText);
        boolean confirmation = cancelText != null;
        cancelButton.setVisible(confirmation);
        cancelButton.setManaged(confirmation);
        if (confirmation) {
            cancelButton.setText(cancelText);
        } else {
            buttonBox.setAlignment(javafx.geometry.Pos.CENTER);
        }
    }

    public boolean isAccepted() {
        return accepted;
    }

    @FXML
    private void onAccept(ActionEvent event) {
        accepted = true;
        ClienteSession.close(acceptButton);
    }

    @FXML
    private void onCancel(ActionEvent event) {
        accepted = false;
        ClienteSession.close(acceptButton);
    }
}
