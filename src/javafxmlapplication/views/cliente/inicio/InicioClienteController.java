package javafxmlapplication.views.cliente.inicio;

import java.io.IOException;
import java.util.List;
import javafx.animation.KeyFrame;
import javafx.animation.Timeline;
import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.stage.Stage;
import javafx.util.Duration;
import javafxmlapplication.shared.model.WaitlistEntry;
import javafxmlapplication.shared.service.WaitlistService;
import javafxmlapplication.views.cliente.ClienteSession;

/** Pantalla «Inicio» del cliente: da acceso a «Reservar» y a «Mis reservas». */
public class InicioClienteController {

    @FXML private Button backButton;
    @FXML private Button misReservasButton;
    @FXML private Label offerLabel;

    private Timeline poll;

    @FXML
    private void initialize() {
        ClienteSession.clearBooking();
        // Si el cliente ya se ha identificado, se le avisa aquí también de las mesas libres.
        poll = new Timeline(new KeyFrame(Duration.seconds(5), e -> checkOffers()));
        poll.setCycleCount(Timeline.INDEFINITE);
        poll.play();
        checkOffers();
    }

    private void checkOffers() {
        if (offerLabel.getScene() == null && poll != null) {
            poll.stop();
            return;
        }
        if (ClienteSession.phone == null) {
            return;
        }
        try {
            WaitlistService waitlist = new WaitlistService(ClienteSession.DATA);
            waitlist.refreshOffers();
            List<WaitlistEntry> offers = waitlist.offersFor(ClienteSession.phone);
            boolean any = !offers.isEmpty();
            offerLabel.setText(any ? "Hay espacio libre para una de tus solicitudes de lista de espera. "
                    + "Entra en «Mis reservas» para verla." : "");
            offerLabel.setVisible(any);
            offerLabel.setManaged(any);
        } catch (IOException e) {
            // Si no se pueden leer los datos, el aviso simplemente no aparece.
        }
    }

    @FXML
    private void onReservar(ActionEvent event) {
        poll.stop();
        ClienteSession.clearBooking();
        ClienteSession.show(misReservasButton, ClienteSession.RESERVA);
    }

    @FXML
    private void onMisReservas(ActionEvent event) {
        poll.stop();
        ClienteSession.show(misReservasButton, ClienteSession.MIS_RESERVAS);
    }

    /** Vuelve a la pantalla de elegir cliente o encargado. */
    @FXML
    private void onBack(ActionEvent event) {
        poll.stop();
        Stage stage = (Stage) backButton.getScene().getWindow();
        ClienteSession.show(backButton, ClienteSession.SELECCION_ROL);
        stage.setTitle("Reservas del restaurante");
        stage.setWidth(1100);
        stage.setHeight(720);
        stage.centerOnScreen();
    }
}
