package com.splitapp;

import com.splitapp.util.SessionManager;
import javafx.application.Application;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.stage.Stage;

import java.io.IOException;
import java.net.URL;

public class App extends Application {

    private static Stage primaryStage;

    @Override
    public void start(Stage stage) throws IOException {
        primaryStage = stage;
        primaryStage.setTitle("SplitApp – Shared Expenses");
        primaryStage.setMinWidth(960);
        primaryStage.setMinHeight(640);
        navigateTo("fxml/login.fxml", 540, 420);
        primaryStage.show();
    }

    public static void navigateTo(String fxmlPath, double width, double height) {
        try {
            URL resource = App.class.getResource(fxmlPath);
            if (resource == null) throw new IOException("FXML not found: " + fxmlPath);
            Parent root = FXMLLoader.load(resource);
            Scene scene = new Scene(root, width, height);
            URL css = App.class.getResource("css/style.css");
            if (css != null) scene.getStylesheets().add(css.toExternalForm());
            primaryStage.setScene(scene);
            primaryStage.centerOnScreen();
        } catch (IOException e) {
            e.printStackTrace();
        }
    }

    public static Stage getPrimaryStage() { return primaryStage; }

    public static void main(String[] args) { launch(args); }
}
