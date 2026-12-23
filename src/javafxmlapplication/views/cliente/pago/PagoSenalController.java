package javafxmlapplication.views.cliente.pago;

import java.io.IOException;
import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.scene.input.MouseEvent;
import javafx.scene.control.Button;
import javafx.scene.control.CheckBox;
import javafx.scene.control.Control;
import javafx.scene.control.Label;
import javafx.scene.control.RadioButton;
import javafx.scene.control.TextField;
import javafx.scene.control.TextFormatter;
import javafx.scene.control.ToggleGroup;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;
import javafxmlapplication.shared.model.DepositPolicy;
import javafxmlapplication.shared.service.BookingRequest;
import javafxmlapplication.shared.service.PaymentReceipt;
import javafxmlapplication.shared.service.PaymentService;
import javafxmlapplication.views.cliente.ClienteSession;
import javafxmlapplication.views.cliente.ReservaFlow;

/** Pantalla «Pago de Señal»: importe, condiciones y pago simulado con Bizum o tarjeta. */
public class PagoSenalController {

    @FXML private Button backButton;
    @FXML private Label perPersonLabel;
    @FXML private Label partyLabel;
    @FXML private Label totalLabel;
    @FXML private ToggleGroup methodGroup;
    @FXML private RadioButton bizumRadio;
    @FXML private RadioButton cardRadio;
    @FXML private VBox cardBox;
    @FXML private TextField cardNumberField;
    @FXML private TextField holderField;
    @FXML private TextField expiryField;
    @FXML private TextField cvvField;
    @FXML private CheckBox acceptCheck;
    @FXML private Label errorLabel;
    @FXML private HBox flowSteps;
    @FXML private Button payButton;

    private final PaymentService payments = new PaymentService();
    private DepositPolicy policy;
    private double total;

    @FXML
    private void initialize() {
        flowSteps.getChildren().setAll(ClienteSession.flowStepper(2, "Datos", "Señal", "Confirmación").getChildren());
        // El recuadro de error solo ocupa sitio cuando hay un mensaje.
        errorLabel.visibleProperty().bind(errorLabel.textProperty().isNotEmpty());
        errorLabel.managedProperty().bind(errorLabel.visibleProperty());
        cardNumberField.setTextFormatter(new TextFormatter<String>(change
                -> change.getControlNewText().matches("\\d{0,19}") ? change : null));
        expiryField.setTextFormatter(new TextFormatter<String>(change
                -> change.getControlNewText().matches("\\d{0,2}(/\\d{0,2})?") ? change : null));
        cvvField.setTextFormatter(new TextFormatter<String>(change
                -> change.getControlNewText().matches("\\d{0,4}") ? change : null));
        validarAlSalir(cardNumberField, () -> payments.cardError(cardNumberField.getText(),
                "titular", "12/99", "123", ClienteSession.DATA.now().toLocalDate()));
        validarAlSalir(holderField, () -> holderField.getText() == null || holderField.getText().isBlank()
                ? "Escribe el nombre del titular tal y como aparece en la tarjeta." : null);
        validarAlSalir(expiryField, () -> payments.cardError("4111111111111111", "titular",
                expiryField.getText(), "123", ClienteSession.DATA.now().toLocalDate()));
        validarAlSalir(cvvField, () -> payments.cardError("4111111111111111", "titular",
                "12/99", cvvField.getText(), ClienteSession.DATA.now().toLocalDate()));
        BookingRequest req = ClienteSession.pending;
        try {
            policy = ClienteSession.DATA.snapshot().policy;
        } catch (IOException e) {
            policy = new DepositPolicy();
        }
        int party = req == null ? 0 : req.getPartySize();
        total = policy.getAmountPerPerson() * party;
        perPersonLabel.setText(ClienteSession.euros(policy.getAmountPerPerson()));
        partyLabel.setText(String.valueOf(party));
        totalLabel.setText(ClienteSession.euros(total));

        // Los datos de la tarjeta solo se activan si se elige pagar con tarjeta.
        cardBox.disableProperty().bind(cardRadio.selectedProperty().not());
        // No se puede pagar sin elegir método ni aceptar las condiciones.
        payButton.disableProperty().bind(methodGroup.selectedToggleProperty().isNull()
                .or(acceptCheck.selectedProperty().not()));
    }

    @FXML
    private void onCondicionesClick(MouseEvent event) {
        onCondiciones(null);
    }

    @FXML
    private void onCondiciones(ActionEvent event) {
        ClienteSession.info(backButton, "Condiciones de cancelación y devolución",
                "Para grupos de " + policy.getMinPartySize() + " personas o más se pide una señal de "
                + ClienteSession.euros(policy.getAmountPerPerson()) + " por comensal.\n\n"
                + "Si cancelas la reserva con al menos " + policy.getCancellationHours()
                + " horas de antelación, se te devuelve la señal entera.\n"
                + "Si cancelas más tarde o no te presentas, el restaurante se queda con la señal.\n\n"
                + "Los datos de tu tarjeta no se guardan.");
    }

    @FXML
    private void onPagar(ActionEvent event) {
        BookingRequest req = ClienteSession.pending;
        if (req == null) {
            ClienteSession.show(backButton, ClienteSession.INICIO);
            return;
        }
        PaymentReceipt receipt;
        if (cardRadio.isSelected()) {
            String error = payments.cardError(cardNumberField.getText(), holderField.getText(),
                    expiryField.getText(), cvvField.getText(), ClienteSession.DATA.now().toLocalDate());
            errorLabel.setText(error == null ? "" : error);
            if (error != null) {
                if (error.startsWith("El número de tarjeta")) {
                    cardNumberField.requestFocus();
                } else if (error.startsWith("Escribe el nombre del titular")) {
                    holderField.requestFocus();
                } else if (error.startsWith("La caducidad")) {
                    expiryField.requestFocus();
                } else {
                    cvvField.requestFocus();
                }
                return;
            }
            receipt = payments.payWithCard(total, cardNumberField.getText(), holderField.getText());
        } else {
            errorLabel.setText("");
            receipt = payments.payWithBizum(total);
        }
        if (ReservaFlow.confirmAndSave(backButton, req, receipt)) {
            ClienteSession.show(backButton, ClienteSession.INICIO);
        }
    }

    @FXML
    private void onBack(ActionEvent event) {
        // Desde una oferta de la lista de espera se vuelve a «Mis reservas»; si no, al formulario.
        if (ClienteSession.waitlistEntryId != null) {
            ClienteSession.clearBooking();
            ClienteSession.show(backButton, ClienteSession.MIS_RESERVAS);
        } else {
            ClienteSession.show(backButton, ClienteSession.RESERVA);
        }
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
