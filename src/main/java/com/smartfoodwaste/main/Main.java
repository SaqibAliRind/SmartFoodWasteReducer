package com.smartfoodwaste.main;

import com.smartfoodwaste.ui.util.SceneManager;
import javafx.application.Application;
import javafx.stage.Stage;

public class Main extends Application {

    @Override
    public void start(Stage primaryStage) {
        SceneManager.setPrimaryStage(primaryStage);
        SceneManager.switchScene(
                "/fxml/login.fxml",
                "Smart Food Waste Reducer - Login",
                960,
                600,
                true
        );
    }

    public static void main(String[] args) {
        launch(args);
    }
}
