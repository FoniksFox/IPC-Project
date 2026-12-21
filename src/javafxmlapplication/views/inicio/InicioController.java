package javafxmlapplication.views.inicio;

import java.io.IOException;
import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafxmlapplication.app.AppNavigation;

public class InicioController {

    @FXML
    private void openCustomer(ActionEvent event) throws IOException {
        AppNavigation.show(event,
                "/javafxmlapplication/views/cliente/inicio/InicioCliente.fxml",
                "Reservas - Cliente", 390.0, 844.0);
    }

    @FXML
    private void openStaff(ActionEvent event) throws IOException {
        AppNavigation.show(event,
                "/javafxmlapplication/views/encargado/inicio/InicioEncargado.fxml",
                "Reservas - Encargado", 1366.0, 768.0);
    }
}
