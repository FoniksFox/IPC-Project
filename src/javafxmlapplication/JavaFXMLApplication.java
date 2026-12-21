/*
 * To change this license header, choose License Headers in Project Properties.
 * To change this template file, choose Tools | Templates
 * and open the template in the editor.
 */
package javafxmlapplication;

import java.io.IOException;
import java.net.URL;
import javafx.application.Application;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.stage.Stage;


public class JavaFXMLApplication extends Application {
    
    @Override
    public void start(Stage stage) throws IOException {
        URL startScreen = getClass().getResource(
                "/javafxmlapplication/views/inicio/Inicio.fxml");
        Parent root = FXMLLoader.load(startScreen);

        stage.setScene(new Scene(root));
        stage.setTitle("Reservas del restaurante");
        stage.setWidth(1100.0);
        stage.setHeight(720.0);
        stage.centerOnScreen();
        stage.show();
    }

    /**
     * @param args the command line arguments
     */
    public static void main(String[] args) {
        launch(args);
        
    }


    
}
