package javafxmlapplication.app;

import java.io.IOException;
import javafx.event.ActionEvent;
import javafx.fxml.FXMLLoader;
import javafx.scene.Node;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.stage.Stage;

public final class AppNavigation {

    private AppNavigation() {
    }

    public static void show(ActionEvent event, String resource, String title,
                            double width, double height) throws IOException {
        Parent root = FXMLLoader.load(AppNavigation.class.getResource(resource));
        Stage stage = (Stage) ((Node) event.getSource()).getScene().getWindow();

        stage.setScene(new Scene(root));
        stage.setTitle(title);
        stage.setWidth(width);
        stage.setHeight(height);
        stage.centerOnScreen();
    }
}
