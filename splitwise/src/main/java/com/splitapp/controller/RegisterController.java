package com.splitapp.controller;

import com.splitapp.App;
import com.splitapp.dao.UserDAO;
import com.splitapp.util.PasswordUtil;
import javafx.application.Platform;
import javafx.fxml.FXML;
import javafx.scene.control.*;

public class RegisterController {
    @FXML private TextField     nameField, emailField;
    @FXML private PasswordField passwordField, confirmField;
    @FXML private Label         errorLabel;
    @FXML private Button        registerButton;

    private final UserDAO userDAO = new UserDAO();

    @FXML public void initialize() { errorLabel.setText(""); }

    @FXML private void handleRegister() {
        String name  = nameField.getText().trim();
        String email = emailField.getText().trim();
        String pass  = passwordField.getText();
        String conf  = confirmField.getText();
        errorLabel.setText("");

        if (name.isEmpty() || email.isEmpty() || pass.isEmpty()) { errorLabel.setText("All fields are required."); return; }
        if (!email.matches("^[\\w.+\\-]+@[\\w\\-]+\\.[a-zA-Z]{2,}$")) { errorLabel.setText("Invalid email address."); return; }
        if (pass.length() < 6) { errorLabel.setText("Password must be at least 6 characters."); return; }
        if (!pass.equals(conf)) { errorLabel.setText("Passwords do not match."); return; }

        registerButton.setDisable(true);
        new Thread(() -> {
            try {
                if (userDAO.emailExists(email)) {
                    Platform.runLater(() -> { errorLabel.setText("Email already registered."); registerButton.setDisable(false); });
                    return;
                }
                userDAO.create(email, PasswordUtil.hash(pass), name);
                Platform.runLater(() -> {
                    new Alert(Alert.AlertType.INFORMATION, "Account created! Please sign in.", ButtonType.OK).showAndWait();
                    App.navigateTo("fxml/login.fxml", 540, 420);
                });
            } catch (Exception e) {
                Platform.runLater(() -> { errorLabel.setText("Error: " + e.getMessage()); registerButton.setDisable(false); });
            }
        }).start();
    }

    @FXML private void goToLogin() { App.navigateTo("fxml/login.fxml", 540, 420); }
}
