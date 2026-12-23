package javafxmlapplication.views.cliente.dialogos;

import java.io.IOException;
import java.util.Optional;
import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.control.Control;
import javafx.scene.control.Label;
import javafx.scene.control.TextField;
import javafx.scene.control.TextFormatter;
import javafxmlapplication.shared.service.ClientValidation;
import javafxmlapplication.shared.service.IdentificationService;
import javafxmlapplication.views.cliente.ClienteSession;

/**
 * Ventana «Identificación»: el cliente escribe su teléfono, recibe un código temporal por SMS
 * (simulado) y lo escribe para ver sus reservas.
 */
public class IdentificacionController {

    @FXML private Button closeButton;
    @FXML private TextField phoneField;
    @FXML private Button sendButton;
    @FXML private TextField codeField;
    @FXML private Label hintLabel;
    @FXML private Label errorLabel;
    @FXML private Button validateButton;

    private final IdentificationService identification = new IdentificationService(ClienteSession.DATA);
    private String sentTo;
    private String identifiedPhone;

    @FXML
    private void initialize() {
        errorLabel.visibleProperty().bind(errorLabel.textProperty().isNotEmpty());
        errorLabel.managedProperty().bind(errorLabel.visibleProperty());
        codeField.setTextFormatter(new TextFormatter<String>(change
                -> change.getControlNewText().matches("\\d{0,6}") ? change : null));
        validarAlSalir(phoneField, () -> ClientValidation.phoneError(phoneField.getText()));
        validarAlSalir(codeField, () -> codeField.isDisabled() || codeField.getText().matches("\\d{6}")
                ? null : "El código debe tener 6 cifras.");
        if (ClienteSession.phone != null) {
            phoneField.setText(ClienteSession.phone);
        }
        validateButton.disableProperty().bind(codeField.textProperty().isEmpty());
    }

    @FXML
    private void onEnviar(ActionEvent event) {
        String error = ClientValidation.phoneError(phoneField.getText());
        if (error != null) {
            errorLabel.setText(error);
            phoneField.getStyleClass().add("field-error");
            phoneField.requestFocus();
            return;
        }
        try {
            Optional<String> code = identification.requestCode(phoneField.getText());
            if (!code.isPresent()) {
                errorLabel.setText("No hay ninguna reserva ni solicitud de lista de espera con ese teléfono. "
                        + "Revisa el número.");
                phoneField.getStyleClass().add("field-error");
                phoneField.requestFocus();
                return;
            }
            errorLabel.setText("");
            sentTo = ClientValidation.normalizePhone(phoneField.getText());
            codeField.setDisable(false);
            codeField.requestFocus();
            sendButton.setText("Reenviar código");
            hintLabel.setText("Código enviado al " + sentTo + ". Caduca en "
                    + IdentificationService.CODE_MINUTES + " minutos.");
            // Prototipo: no se manda un SMS de verdad, se enseña el mensaje que llegaría.
            ClienteSession.info(closeButton, "SMS recibido (simulado)",
                    "Restaurante: tu código para consultar tus reservas es " + code.get()
                    + ". Caduca en " + IdentificationService.CODE_MINUTES + " minutos.");
        } catch (IOException e) {
            errorLabel.setText("No se han podido leer los datos del restaurante: " + e.getMessage());
        }
    }

    @FXML
    private void onValidar(ActionEvent event) {
        if (sentTo == null) {
            errorLabel.setText("Primero pulsa «Enviar código por SMS».");
            return;
        }
        if (identification.verify(sentTo, codeField.getText())) {
            identifiedPhone = sentTo;
            ClienteSession.phone = sentTo;
            ClienteSession.close(closeButton);
        } else {
            codeField.clear();
            codeField.getStyleClass().add("field-error");
            errorLabel.setText("El código no es correcto o ha caducado. Revísalo o pide otro con «Reenviar código».");
        }
    }

    @FXML
    private void onCancelar(ActionEvent event) {
        ClienteSession.close(closeButton);
    }

    /** Teléfono identificado, o null si se ha cancelado. */
    public String getIdentifiedPhone() {
        return identifiedPhone;
    }

    private void validarAlSalir(Control campo, java.util.function.Supplier<String> validar) {
        final String[] ultimoErrorDelCampo = {null};
        campo.focusedProperty().addListener((observable, teniaFoco, tieneFoco) -> {
            if (tieneFoco) return;
            String error = validar.get();
            campo.getStyleClass().remove("field-error");
            if (error != null) {
                campo.getStyleClass().add("field-error");
                ultimoErrorDelCampo[0] = error;
                errorLabel.setText(error);
            } else if (ultimoErrorDelCampo[0] != null
                    && ultimoErrorDelCampo[0].equals(errorLabel.getText())) {
                errorLabel.setText("");
                ultimoErrorDelCampo[0] = null;
            }
        });
    }
}
