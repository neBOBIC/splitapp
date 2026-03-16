package com.splitapp.controller;

import com.splitapp.App;
import com.splitapp.dao.GroupDAO;
import com.splitapp.dao.GroupMemberDAO;
import com.splitapp.model.Group;
import com.splitapp.util.SessionManager;
import javafx.application.Platform;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.geometry.Insets;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.scene.layout.*;
import javafx.stage.Modality;
import javafx.stage.Stage;

import java.util.List;
import java.util.UUID;

public class DashboardController {
    @FXML private Label       welcomeLabel;
    @FXML private FlowPane    groupsPane;
    @FXML private Label       statusLabel;

    private final GroupDAO       groupDAO  = new GroupDAO();
    private final GroupMemberDAO memberDAO = new GroupMemberDAO();

    @FXML public void initialize() {
        welcomeLabel.setText("Hello, " + SessionManager.getInstance().getCurrentUser().getDisplayName() + "!");
        loadGroups();
    }

    private void loadGroups() {
        statusLabel.setText("Loading…");
        new Thread(() -> {
            try {
                int uid = SessionManager.getInstance().getCurrentUser().getId();
                List<Group> groups = groupDAO.findByUser(uid);
                Platform.runLater(() -> {
                    groupsPane.getChildren().clear();
                    if (groups.isEmpty()) {
                        statusLabel.setText("No groups yet. Create or join one!");
                    } else {
                        statusLabel.setText(groups.size() + " group(s)");
                        for (Group g : groups) groupsPane.getChildren().add(buildGroupCard(g));
                    }
                });
            } catch (Exception e) {
                Platform.runLater(() -> statusLabel.setText("Error: " + e.getMessage()));
            }
        }).start();
    }

    private VBox buildGroupCard(Group g) {
        VBox card = new VBox(8);
        card.getStyleClass().add("group-card");
        card.setPrefWidth(220);

        Label name = new Label(g.getName());
        name.getStyleClass().add("group-card-title");
        name.setWrapText(true);

        Label desc = new Label(g.getDescription() != null && !g.getDescription().isBlank()
                ? g.getDescription() : "No description");
        desc.getStyleClass().add("group-card-desc");
        desc.setWrapText(true);

        Label code = new Label("Code: " + g.getInviteCode());
        code.getStyleClass().add("invite-code");

        Button open = new Button("Open Group");
        open.getStyleClass().add("btn-primary");
        open.setMaxWidth(Double.MAX_VALUE);
        open.setOnAction(e -> openGroup(g));

        card.getChildren().addAll(name, desc, code, open);
        card.setOnMouseClicked(e -> { if (e.getClickCount() == 2) openGroup(g); });
        return card;
    }

    private void openGroup(Group g) {
        try {
            FXMLLoader loader = new FXMLLoader(App.class.getResource("fxml/group-detail.fxml"));
            Parent root = loader.load();
            GroupDetailController ctrl = loader.getController();
            ctrl.setGroup(g);
            Scene scene = new Scene(root, 1100, 700);
            var css = App.class.getResource("css/style.css");
            if (css != null) scene.getStylesheets().add(css.toExternalForm());
            App.getPrimaryStage().setScene(scene);
        } catch (Exception e) { e.printStackTrace(); }
    }

    @FXML private void handleCreateGroup() {
        Dialog<ButtonType> d = new Dialog<>();
        d.setTitle("Create New Group");
        d.setHeaderText("Enter group details");
        d.getDialogPane().getButtonTypes().addAll(ButtonType.OK, ButtonType.CANCEL);

        TextField nameF = new TextField(); nameF.setPromptText("Group name");
        TextField descF = new TextField(); descF.setPromptText("Description (optional)");
        VBox box = new VBox(8, new Label("Name:"), nameF, new Label("Description:"), descF);
        box.setPadding(new Insets(10));
        d.getDialogPane().setContent(box);

        d.showAndWait().ifPresent(btn -> {
            if (btn != ButtonType.OK) return;
            String name = nameF.getText().trim();
            if (name.isEmpty()) return;
            try {
                int uid = SessionManager.getInstance().getCurrentUser().getId();
                Group g = new Group();
                g.setName(name);
                g.setDescription(descF.getText().trim());
                g.setCreatorId(uid);
                g.setInviteCode(UUID.randomUUID().toString().substring(0, 8).toUpperCase());
                int id = groupDAO.create(g);
                memberDAO.addMember(id, uid);
                loadGroups();
            } catch (Exception e) {
                new Alert(Alert.AlertType.ERROR, "Error: " + e.getMessage()).showAndWait();
            }
        });
    }

    @FXML private void handleJoinGroup() {
        TextInputDialog d = new TextInputDialog();
        d.setTitle("Join Group");
        d.setHeaderText("Enter the invite code:");
        d.showAndWait().ifPresent(code -> {
            try {
                Group g = groupDAO.findByInviteCode(code.trim().toUpperCase());
                if (g == null) { new Alert(Alert.AlertType.ERROR, "Invalid invite code.").showAndWait(); return; }
                int uid = SessionManager.getInstance().getCurrentUser().getId();
                if (memberDAO.isMember(g.getId(), uid)) {
                    new Alert(Alert.AlertType.INFORMATION, "You are already a member of this group.").showAndWait();
                    return;
                }
                memberDAO.addMember(g.getId(), uid);
                loadGroups();
            } catch (Exception e) {
                new Alert(Alert.AlertType.ERROR, "Error: " + e.getMessage()).showAndWait();
            }
        });
    }

    @FXML private void handleLogout() {
        SessionManager.getInstance().logout();
        App.navigateTo("fxml/login.fxml", 540, 420);
    }
}
