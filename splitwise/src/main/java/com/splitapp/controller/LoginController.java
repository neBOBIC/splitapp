package com.splitapp.controller;

import com.splitapp.App;
import com.splitapp.dao.UserDAO;
import com.splitapp.model.User;
import com.splitapp.util.PasswordUtil;
import com.splitapp.util.SessionManager;
import javafx.application.Platform;
import javafx.fxml.FXML;
import javafx.scene.control.*;

public class LoginController {
    @FXML private TextField     emailField;
    @FXML private PasswordField passwordField;
    @FXML private Label         errorLabel;
    @FXML private Button        loginButton;

    private final UserDAO userDAO = new UserDAO();

    @FXML public void initialize() { errorLabel.setText(""); }

    @FXML private void handleLogin() {
        String email = emailField.getText().trim();
        String pass  = passwordField.getText();
        errorLabel.setText("");
        if (email.isEmpty() || pass.isEmpty()) { errorLabel.setText("All fields are required."); return; }

        loginButton.setDisable(true); loginButton.setText("Signing in…");
        new Thread(() -> {
            try {
                User user = userDAO.findByEmail(email);
                if (user == null || !PasswordUtil.verify(pass, user.getPasswordHash())) {
                    Platform.runLater(() -> { errorLabel.setText("Invalid email or password.");
                        loginButton.setDisable(false); loginButton.setText("Sign In"); });
                    return;
                }
                SessionManager.getInstance().setCurrentUser(user);
                Platform.runLater(() -> App.navigateTo("fxml/dashboard.fxml", 1100, 680));
            } catch (Exception e) {
                Platform.runLater(() -> { errorLabel.setText("Error: " + e.getMessage());
                    loginButton.setDisable(false); loginButton.setText("Sign In"); });
            }
        }).start();
    }

    @FXML private void goToRegister() { App.navigateTo("fxml/register.fxml", 540, 460); }
}
