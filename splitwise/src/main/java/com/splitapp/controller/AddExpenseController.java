package com.splitapp.controller;

import com.splitapp.dao.ExpenseDAO;
import com.splitapp.model.*;
import com.splitapp.util.SessionManager;
import javafx.fxml.FXML;
import javafx.geometry.Insets;
import javafx.scene.control.*;
import javafx.scene.layout.*;
import javafx.stage.Stage;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

public class AddExpenseController {

    @FXML private TextField         amountField, descField;
    @FXML private ComboBox<String>  categoryCombo, splitCombo;
    @FXML private ComboBox<User>    payerCombo;
    @FXML private DatePicker        datePicker;
    @FXML private VBox              participantsBox;
    @FXML private Label             statusLabel;
    @FXML private Button            saveButton;

    private Group group;
    private List<User> members;
    private final ExpenseDAO expenseDAO = new ExpenseDAO();

    // Checkboxes + optional share fields
    private List<CheckBox>   participantChecks = new ArrayList<>();
    private List<TextField>  shareFields       = new ArrayList<>();

    public void init(Group group, List<User> members) {
        this.group   = group;
        this.members = members;

        for (Expense.Category c : Expense.Category.values()) categoryCombo.getItems().add(c.name());
        categoryCombo.getSelectionModel().selectLast(); // Other

        splitCombo.getItems().addAll("Equal", "Percentage");
        splitCombo.getSelectionModel().selectFirst();
        splitCombo.setOnAction(e -> rebuildParticipants());

        payerCombo.getItems().addAll(members);
        // Default to current user
        members.stream()
            .filter(u -> u.getId() == SessionManager.getInstance().getCurrentUser().getId())
            .findFirst().ifPresent(u -> payerCombo.getSelectionModel().select(u));

        datePicker.setValue(LocalDate.now());
        statusLabel.setText("");

        rebuildParticipants();
    }

    private void rebuildParticipants() {
        participantsBox.getChildren().clear();
        participantChecks.clear();
        shareFields.clear();

        boolean isPercentage = "Percentage".equals(splitCombo.getValue());

        for (User u : members) {
            HBox row = new HBox(10);
            row.setAlignment(javafx.geometry.Pos.CENTER_LEFT);
            row.setPadding(new Insets(4, 0, 4, 0));

            CheckBox cb = new CheckBox(u.getDisplayName());
            cb.setSelected(true);
            cb.setStyle("-fx-text-fill: #e0e0e0;");
            cb.setPrefWidth(180);
            participantChecks.add(cb);

            if (isPercentage) {
                TextField tf = new TextField("0");
                tf.setPrefWidth(70);
                tf.setPromptText("%");
                tf.getStyleClass().add("text-input");
                shareFields.add(tf);
                row.getChildren().addAll(cb, new Label("%"), tf);
            } else {
                shareFields.add(null);
                row.getChildren().add(cb);
            }
            participantsBox.getChildren().add(row);
        }
    }

    @FXML private void handleSave() {
        statusLabel.setText("");
        BigDecimal amount;
        try {
            amount = new BigDecimal(amountField.getText().trim().replace(",", "."));
            if (amount.compareTo(BigDecimal.ZERO) <= 0) throw new NumberFormatException();
        } catch (NumberFormatException e) {
            statusLabel.setText("Invalid amount."); return;
        }

        String desc = descField.getText().trim();
        if (desc.isEmpty()) { statusLabel.setText("Description is required."); return; }

        User payer = payerCombo.getValue();
        if (payer == null) { statusLabel.setText("Select who paid."); return; }

        boolean isPercentage = "Percentage".equals(splitCombo.getValue());

        // Collect selected participants
        List<User> selected = new ArrayList<>();
        for (int i = 0; i < members.size(); i++) {
            if (participantChecks.get(i).isSelected()) selected.add(members.get(i));
        }
        if (selected.isEmpty()) { statusLabel.setText("Select at least one participant."); return; }

        List<ExpenseParticipant> participants = new ArrayList<>();

        if (isPercentage) {
            double totalPct = 0;
            for (int i = 0; i < members.size(); i++) {
                if (!participantChecks.get(i).isSelected()) continue;
                try { totalPct += Double.parseDouble(shareFields.get(i).getText().trim()); }
                catch (NumberFormatException e) { statusLabel.setText("Invalid percentage for " + members.get(i).getDisplayName()); return; }
            }
            if (Math.abs(totalPct - 100.0) > 0.01) { statusLabel.setText("Percentages must sum to 100%."); return; }

            for (int i = 0; i < members.size(); i++) {
                if (!participantChecks.get(i).isSelected()) continue;
                double pct   = Double.parseDouble(shareFields.get(i).getText().trim());
                BigDecimal share = amount.multiply(BigDecimal.valueOf(pct / 100.0)).setScale(2, RoundingMode.HALF_UP);
                participants.add(new ExpenseParticipant(members.get(i).getId(), members.get(i).getDisplayName(), share));
            }
        } else {
            BigDecimal share = amount.divide(BigDecimal.valueOf(selected.size()), 2, RoundingMode.HALF_UP);
            for (User u : selected) participants.add(new ExpenseParticipant(u.getId(), u.getDisplayName(), share));
        }

        Expense expense = new Expense();
        expense.setGroupId(group.getId());
        expense.setPaidByUserId(payer.getId());
        expense.setAmount(amount);
        expense.setDescription(desc);
        expense.setCategory(Expense.Category.valueOf(categoryCombo.getValue()));
        expense.setExpenseDate(datePicker.getValue());
        expense.setSplitType(isPercentage ? Expense.SplitType.percentage : Expense.SplitType.equal);
        expense.setCreatedBy(SessionManager.getInstance().getCurrentUser().getId());

        saveButton.setDisable(true);
        new Thread(() -> {
            try {
                int id = expenseDAO.save(expense);
                expenseDAO.saveParticipants(id, participants);
                javafx.application.Platform.runLater(this::closeWindow);
            } catch (Exception e) {
                javafx.application.Platform.runLater(() -> {
                    statusLabel.setText("Error: " + e.getMessage());
                    saveButton.setDisable(false);
                });
            }
        }).start();
    }

    @FXML private void handleCancel() { closeWindow(); }

    private void closeWindow() {
        ((Stage) amountField.getScene().getWindow()).close();
    }
}
