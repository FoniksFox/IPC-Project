package javafxmlapplication.views.encargado.planosala;

import javafx.application.Application;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.stage.Stage;

/**
 * Lanzador provisional para probar el plano de sala por separado,
 * mientras la ventana principal no enlaza todavía con las pantallas.
 * En NetBeans: clic derecho en este archivo › Run File (Mayús+F6).
 */
public class PruebaPlanoSala extends Application {

    @Override
    public void start(Stage stage) throws Exception {
        Parent root = FXMLLoader.load(getClass().getResource("PlanoSala.fxml"));
        stage.setScene(new Scene(root));
        stage.setTitle("Plano de sala - Restaurante");
        stage.setMinWidth(900);
        stage.setMinHeight(600);
        stage.show();
    }

    public static void main(String[] args) {
        launch(args);
    }
}
