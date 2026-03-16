package com.splitapp.controller;

import com.splitapp.App;
import com.splitapp.dao.*;
import com.splitapp.model.*;
import com.splitapp.service.DebtCalculationService;
import com.splitapp.service.PdfExportService;
import com.splitapp.util.SessionManager;
import javafx.application.Platform;
import javafx.collections.FXCollections;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.geometry.Insets;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.chart.*;
import javafx.scene.control.*;
import javafx.scene.control.cell.PropertyValueFactory;
import javafx.scene.layout.*;
import javafx.stage.FileChooser;
import javafx.stage.Modality;
import javafx.stage.Stage;

import java.io.File;
import java.math.BigDecimal;
import java.util.*;
import java.util.stream.Collectors;

public class GroupDetailController {

    @FXML private Label             groupNameLabel;
    @FXML private Label             groupDescLabel;
    @FXML private Label             inviteCodeLabel;

    // Expenses tab
    @FXML private TableView<Expense>               expenseTable;
    @FXML private TableColumn<Expense, String>     colDate, colDesc, colCategory, colPaidBy;
    @FXML private TableColumn<Expense, BigDecimal> colAmount;
    @FXML private ComboBox<String>                 filterCategory;
    @FXML private TextField                        filterSearch;

    // Balances tab
    @FXML private VBox  balancesBox;

    // Debts tab
    @FXML private VBox  debtsBox;

    // Charts tab
    @FXML private PieChart              pieChart;
    @FXML private BarChart<String, Number> barChart;
    @FXML private CategoryAxis          barXAxis;
    @FXML private NumberAxis            barYAxis;

    // Members tab
    @FXML private ListView<String>      membersList;

    private Group group;
    private List<Expense> allExpenses   = new ArrayList<>();
    private List<User>    members       = new ArrayList<>();

    private final GroupDAO              groupDAO   = new GroupDAO();
    private final ExpenseDAO            expenseDAO = new ExpenseDAO();
    private final GroupMemberDAO        memberDAO  = new GroupMemberDAO();
    private final UserDAO               userDAO    = new UserDAO();
    private final DebtCalculationService debtSvc   = new DebtCalculationService();

    public void setGroup(Group g) {
        this.group = g;
        groupNameLabel.setText(g.getName());
        groupDescLabel.setText(g.getDescription() != null ? g.getDescription() : "");
        inviteCodeLabel.setText("Invite code: " + g.getInviteCode());
        loadAll();
    }

    @FXML public void initialize() {
        colDate.setCellValueFactory(d ->
            new javafx.beans.property.SimpleStringProperty(d.getValue().getExpenseDate().toString()));
        colDesc.setCellValueFactory(new PropertyValueFactory<>("description"));
        colCategory.setCellValueFactory(d ->
            new javafx.beans.property.SimpleStringProperty(d.getValue().getCategory().name()));
        colPaidBy.setCellValueFactory(d ->
            new javafx.beans.property.SimpleStringProperty(
                d.getValue().getPaidByName() != null ? d.getValue().getPaidByName() : "—"));
        colAmount.setCellValueFactory(new PropertyValueFactory<>("amount"));
        colAmount.setCellFactory(col -> new TableCell<>() {
            @Override protected void updateItem(BigDecimal v, boolean empty) {
                super.updateItem(v, empty);
                setText(empty || v == null ? null : String.format("%.2f MDL", v));
            }
        });

        filterCategory.getItems().add("All");
        for (Expense.Category c : Expense.Category.values()) filterCategory.getItems().add(c.name());
        filterCategory.getSelectionModel().selectFirst();
        filterCategory.setOnAction(e -> applyFilter());
        filterSearch.textProperty().addListener((obs, o, n) -> applyFilter());
    }

    private void loadAll() {
        new Thread(() -> {
            try {
                List<Expense> expenses = expenseDAO.findByGroup(group.getId());
                List<User> mems = memberDAO.getMembers(group.getId());
                Platform.runLater(() -> {
                    allExpenses = expenses;
                    members     = mems;
                    applyFilter();
                    refreshBalances();
                    refreshDebts();
                    refreshCharts();
                    refreshMembers();
                });
            } catch (Exception e) {
                Platform.runLater(() -> groupDescLabel.setText("Error loading: " + e.getMessage()));
            }
        }).start();
    }

    // ---- Expenses ----

    private void applyFilter() {
        String cat    = filterCategory.getValue();
        String search = filterSearch.getText().toLowerCase();
        List<Expense> filtered = allExpenses.stream()
            .filter(e -> "All".equals(cat) || e.getCategory().name().equals(cat))
            .filter(e -> search.isEmpty() || e.getDescription().toLowerCase().contains(search))
            .collect(Collectors.toList());
        expenseTable.setItems(FXCollections.observableArrayList(filtered));
    }

    @FXML private void handleAddExpense() {
        try {
            FXMLLoader loader = new FXMLLoader(App.class.getResource("fxml/add-expense.fxml"));
            Parent root = loader.load();
            AddExpenseController ctrl = loader.getController();
            ctrl.init(group, members);
            Stage stage = new Stage();
            stage.setTitle("Add Expense");
            stage.initModality(Modality.APPLICATION_MODAL);
            stage.initOwner(App.getPrimaryStage());
            Scene scene = new Scene(root, 560, 560);
            var css = App.class.getResource("css/style.css");
            if (css != null) scene.getStylesheets().add(css.toExternalForm());
            stage.setScene(scene);
            stage.showAndWait();
            loadAll();
        } catch (Exception e) { e.printStackTrace(); }
    }

    @FXML private void handleDeleteExpense() {
        Expense sel = expenseTable.getSelectionModel().getSelectedItem();
        if (sel == null) { showInfo("Select an expense first."); return; }
        int uid = SessionManager.getInstance().getCurrentUser().getId();
        if (sel.getCreatedBy() != uid && group.getCreatorId() != uid) {
            showInfo("Only the creator of this expense or the group admin can delete it."); return;
        }
        Alert confirm = new Alert(Alert.AlertType.CONFIRMATION, "Delete this expense?", ButtonType.YES, ButtonType.NO);
        confirm.setHeaderText(null);
        confirm.showAndWait().ifPresent(btn -> {
            if (btn == ButtonType.YES) {
                try { expenseDAO.delete(sel.getId()); loadAll(); }
                catch (Exception e) { showInfo("Error: " + e.getMessage()); }
            }
        });
    }

    // ---- Balances ----

    private void refreshBalances() {
        balancesBox.getChildren().clear();
        Map<Integer, BigDecimal> balances = debtSvc.calculateNetBalances(allExpenses, members);
        for (User u : members) {
            BigDecimal bal = balances.getOrDefault(u.getId(), BigDecimal.ZERO);
            HBox row = new HBox(12);
            row.setStyle("-fx-padding: 8 12; -fx-background-radius: 8; -fx-background-color: #16213e;");
            Label name = new Label(u.getDisplayName());
            name.setStyle("-fx-text-fill: #e0e0e0; -fx-font-size: 13; -fx-pref-width: 180;");
            Label balLabel = new Label();
            if (bal.compareTo(BigDecimal.ZERO) > 0) {
                balLabel.setText("+ " + String.format("%.2f MDL", bal) + "  (to receive)");
                balLabel.setStyle("-fx-text-fill: #4ade80; -fx-font-weight: bold;");
            } else if (bal.compareTo(BigDecimal.ZERO) < 0) {
                balLabel.setText("– " + String.format("%.2f MDL", bal.negate()) + "  (owes)");
                balLabel.setStyle("-fx-text-fill: #f87171; -fx-font-weight: bold;");
            } else {
                balLabel.setText("Settled ✓");
                balLabel.setStyle("-fx-text-fill: #888;");
            }
            row.getChildren().addAll(name, balLabel);
            balancesBox.getChildren().add(row);
        }
    }

    // ---- Debts ----

    private void refreshDebts() {
        debtsBox.getChildren().clear();
        Map<Integer, BigDecimal> balances = debtSvc.calculateNetBalances(allExpenses, members);
        Map<Integer, String> nameMap = new HashMap<>();
        for (User u : members) nameMap.put(u.getId(), u.getDisplayName());
        List<DebtEntry> debts = debtSvc.simplify(balances, nameMap);

        if (debts.isEmpty()) {
            Label ok = new Label("✅ Everyone is settled!");
            ok.setStyle("-fx-text-fill: #4ade80; -fx-font-size: 15; -fx-padding: 20;");
            debtsBox.getChildren().add(ok);
            return;
        }

        for (DebtEntry d : debts) {
            HBox row = new HBox(10);
            row.setStyle("-fx-padding: 10 14; -fx-background-radius: 8; -fx-background-color: #16213e; -fx-alignment: CENTER_LEFT;");
            Label from = new Label(d.getFromName());
            from.setStyle("-fx-text-fill: #f87171; -fx-font-size: 13; -fx-font-weight: bold; -fx-pref-width: 160;");
            Label arrow = new Label("→");
            arrow.setStyle("-fx-text-fill: #888; -fx-font-size: 16;");
            Label to = new Label(d.getToName());
            to.setStyle("-fx-text-fill: #4ade80; -fx-font-size: 13; -fx-font-weight: bold; -fx-pref-width: 160;");
            Label amt = new Label(String.format("%.2f MDL", d.getAmount()));
            amt.setStyle("-fx-text-fill: #facc15; -fx-font-size: 14; -fx-font-weight: bold;");
            row.getChildren().addAll(from, arrow, to, amt);
            debtsBox.getChildren().add(row);
        }
    }

    // ---- Charts ----

    private void refreshCharts() {
        // Pie chart by category
        Map<String, Double> byCategory = new LinkedHashMap<>();
        for (Expense e : allExpenses) {
            byCategory.merge(e.getCategory().name(), e.getAmount().doubleValue(), Double::sum);
        }
        List<PieChart.Data> pieData = byCategory.entrySet().stream()
            .map(en -> new PieChart.Data(en.getKey() + String.format(" (%.0f)", en.getValue()), en.getValue()))
            .collect(Collectors.toList());
        pieChart.setData(FXCollections.observableArrayList(pieData));
        pieChart.setTitle("By Category");
        pieChart.setAnimated(false);

        // Bar chart by member
        barChart.getData().clear();
        XYChart.Series<String, Number> series = new XYChart.Series<>();
        series.setName("Total Paid (MDL)");
        Map<String, Double> byMember = new LinkedHashMap<>();
        for (User u : members) byMember.put(u.getDisplayName(), 0.0);
        for (Expense e : allExpenses) {
            String payer = e.getPaidByName() != null ? e.getPaidByName() : "?";
            byMember.merge(payer, e.getAmount().doubleValue(), Double::sum);
        }
        for (Map.Entry<String, Double> en : byMember.entrySet()) {
            series.getData().add(new XYChart.Data<>(en.getKey(), en.getValue()));
        }
        barChart.getData().add(series);
    }

    // ---- Members ----

    private void refreshMembers() {
        membersList.setItems(FXCollections.observableArrayList(
            members.stream().map(u -> {
                String tag = u.getId() == group.getCreatorId() ? " 👑 Admin" : "";
                return u.getDisplayName() + " (" + u.getEmail() + ")" + tag;
            }).collect(Collectors.toList())));
    }

    @FXML private void handleRemoveMember() {
        int currentUid = SessionManager.getInstance().getCurrentUser().getId();
        if (currentUid != group.getCreatorId()) { showInfo("Only the group admin can remove members."); return; }
        String sel = membersList.getSelectionModel().getSelectedItem();
        if (sel == null) { showInfo("Select a member first."); return; }

        // Find user by matching display in list
        members.stream()
            .filter(u -> sel.contains(u.getEmail()))
            .findFirst().ifPresent(u -> {
                if (u.getId() == group.getCreatorId()) { showInfo("Cannot remove the group admin."); return; }
                Alert confirm = new Alert(Alert.AlertType.CONFIRMATION,
                        "Remove " + u.getDisplayName() + " from group?", ButtonType.YES, ButtonType.NO);
                confirm.setHeaderText(null);
                confirm.showAndWait().ifPresent(btn -> {
                    if (btn == ButtonType.YES) {
                        try { memberDAO.removeMember(group.getId(), u.getId()); loadAll(); }
                        catch (Exception e) { showInfo("Error: " + e.getMessage()); }
                    }
                });
            });
    }

    // ---- PDF Export ----

    @FXML private void handleExportPdf() {
        FileChooser fc = new FileChooser();
        fc.setTitle("Save PDF Report");
        fc.getExtensionFilters().add(new FileChooser.ExtensionFilter("PDF Files", "*.pdf"));
        fc.setInitialFileName(group.getName() + "_report.pdf");
        File file = fc.showSaveDialog(App.getPrimaryStage());
        if (file == null) return;

        Map<Integer, BigDecimal> balances = debtSvc.calculateNetBalances(allExpenses, members);
        Map<Integer, String> nameMap = new HashMap<>();
        for (User u : members) nameMap.put(u.getId(), u.getDisplayName());
        List<DebtEntry> debts = debtSvc.simplify(balances, nameMap);

        try {
            new PdfExportService().export(file.getAbsolutePath(), group, allExpenses, members, balances, debts, null, null);
            showInfo("PDF exported successfully!");
        } catch (Exception e) {
            showInfo("Export failed: " + e.getMessage());
        }
    }

    @FXML private void handleEditGroup() {
        int uid = SessionManager.getInstance().getCurrentUser().getId();
        if (uid != group.getCreatorId()) { showInfo("Only the admin can edit this group."); return; }

        Dialog<ButtonType> d = new Dialog<>();
        d.setTitle("Edit Group");
        d.getDialogPane().getButtonTypes().addAll(ButtonType.OK, ButtonType.CANCEL);
        TextField nameF = new TextField(group.getName());
        TextField descF = new TextField(group.getDescription() != null ? group.getDescription() : "");
        VBox box = new VBox(8, new Label("Name:"), nameF, new Label("Description:"), descF);
        box.setPadding(new Insets(10));
        d.getDialogPane().setContent(box);
        d.showAndWait().ifPresent(btn -> {
            if (btn != ButtonType.OK) return;
            group.setName(nameF.getText().trim());
            group.setDescription(descF.getText().trim());
            try { groupDAO.update(group); groupNameLabel.setText(group.getName()); groupDescLabel.setText(group.getDescription()); }
            catch (Exception e) { showInfo("Error: " + e.getMessage()); }
        });
    }

    @FXML private void handleDeleteGroup() {
        int uid = SessionManager.getInstance().getCurrentUser().getId();
        if (uid != group.getCreatorId()) { showInfo("Only the admin can delete this group."); return; }
        Alert confirm = new Alert(Alert.AlertType.CONFIRMATION,
                "Delete group \"" + group.getName() + "\"? This cannot be undone.", ButtonType.YES, ButtonType.NO);
        confirm.setHeaderText(null);
        confirm.showAndWait().ifPresent(btn -> {
            if (btn == ButtonType.YES) {
                try { groupDAO.delete(group.getId()); App.navigateTo("fxml/dashboard.fxml", 1100, 680); }
                catch (Exception e) { showInfo("Error: " + e.getMessage()); }
            }
        });
    }

    @FXML private void goBack() { App.navigateTo("fxml/dashboard.fxml", 1100, 680); }

    private void showInfo(String msg) {
        Alert a = new Alert(Alert.AlertType.INFORMATION, msg, ButtonType.OK);
        a.setHeaderText(null); a.showAndWait();
    }
}
