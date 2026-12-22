package javafxmlapplication.views.encargado.inicio;

import java.io.IOException;
import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.control.ToggleButton;
import javafx.scene.layout.StackPane;
import javafxmlapplication.app.AppNavigation;

public class InicioEncargadoController {

    @FXML
    private StackPane contentHost;

    @FXML
    private ToggleButton floorPlanTab;

    @FXML
    private void initialize() throws IOException {
        floorPlanTab.setSelected(true);
        showContent("/javafxmlapplication/views/encargado/planosala/PlanoSala.fxml");
    }

    @FXML
    private void showFloorPlan() throws IOException {
        showContent("/javafxmlapplication/views/encargado/planosala/PlanoSala.fxml");
    }

    @FXML
    private void showReservations() throws IOException {
        showContent("/javafxmlapplication/views/encargado/reservas/Reservas.fxml");
    }

    @FXML
    private void showWaitlist() throws IOException {
        showContent("/javafxmlapplication/views/encargado/listaespera/ListaEspera.fxml");
    }

    @FXML
    private void showSettings() throws IOException {
        showContent("/javafxmlapplication/views/encargado/configuracion/Configuracion.fxml");
    }

    @FXML
    private void returnToSelector(ActionEvent event) throws IOException {
        AppNavigation.show(event,
                "/javafxmlapplication/views/inicio/Inicio.fxml",
                "Reservas del restaurante", 1100.0, 720.0);
    }

    private void showContent(String resource) throws IOException {
        Parent view = FXMLLoader.load(getClass().getResource(resource));
        contentHost.getChildren().setAll(view);
    }
}
