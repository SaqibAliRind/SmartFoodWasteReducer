package com.smartfoodwaste.ui.controller;

import com.smartfoodwaste.main.UserSession;
import com.smartfoodwaste.manager.UserManager;
import com.smartfoodwaste.model.AccountStatus;
import com.smartfoodwaste.model.Role;
import com.smartfoodwaste.model.User;
import com.smartfoodwaste.model.UserFactory;
import com.smartfoodwaste.ui.util.AlertHelper;
import com.smartfoodwaste.ui.util.AnimationHelper;
import com.smartfoodwaste.ui.util.SceneManager;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.collections.transformation.FilteredList;
import javafx.collections.transformation.SortedList;
import javafx.fxml.FXML;
import javafx.geometry.Insets;
import javafx.scene.control.ButtonBar;
import javafx.scene.control.ButtonType;
import javafx.scene.control.ChoiceDialog;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Dialog;
import javafx.scene.control.Label;
import javafx.scene.control.PasswordField;
import javafx.scene.control.TableCell;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.scene.layout.GridPane;

import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Optional;

public class UserManagementController {

    private static final DateTimeFormatter DATE_FMT =
            DateTimeFormatter.ofPattern("yyyy-MM-dd").withZone(ZoneId.systemDefault());

    @FXML private Label totalUsersLabel;
    @FXML private Label activeUsersLabel;
    @FXML private Label inactiveUsersLabel;
    @FXML private Label donorUsersLabel;

    @FXML private TextField searchField;
    @FXML private ComboBox<String> roleFilterCombo;
    @FXML private ComboBox<String> statusFilterCombo;
    @FXML private Label countLabel;

    @FXML private TableView<User> usersTable;
    @FXML private TableColumn<User, String> colId;
    @FXML private TableColumn<User, String> colFullName;
    @FXML private TableColumn<User, String> colUsername;
    @FXML private TableColumn<User, String> colEmail;
    @FXML private TableColumn<User, String> colPhone;
    @FXML private TableColumn<User, String> colRole;
    @FXML private TableColumn<User, String> colStatus;
    @FXML private TableColumn<User, String> colCreated;

    private final ObservableList<User> masterUsers = FXCollections.observableArrayList();
    private FilteredList<User> filteredUsers;

    @FXML
    public void initialize() {
        if (!UserSession.isAdmin()) {
            AlertHelper.showError("Access Denied", "Only Administrators can access User Management.");
            return;
        }

        roleFilterCombo.setItems(FXCollections.observableArrayList("All Roles", "Administrator", "Regular User", "Food Donor"));
        roleFilterCombo.setValue("All Roles");

        statusFilterCombo.setItems(FXCollections.observableArrayList("All Status", "Active", "Inactive", "Suspended"));
        statusFilterCombo.setValue("All Status");

        colId.setCellValueFactory(c -> {
            String id = c.getValue().getId();
            return new SimpleStringProperty(id != null && id.length() > 8 ? id.substring(id.length() - 8) : (id != null ? id : "-"));
        });
        colFullName.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getFullName()));
        colUsername.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getUsername()));
        colEmail.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getEmail()));
        colPhone.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getPhone()));
        colRole.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getRoleEnum().getDisplayName()));
        colStatus.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getAccountStatus().getDisplayName()));
        colCreated.setCellValueFactory(c -> new SimpleStringProperty(
                c.getValue().getCreatedAt() != null ? DATE_FMT.format(c.getValue().getCreatedAt()) : "-"
        ));

        colStatus.setCellFactory(col -> new TableCell<>() {
            private final Label badge = new Label();

            @Override
            protected void updateItem(String status, boolean empty) {
                super.updateItem(status, empty);
                if (empty || status == null) {
                    setGraphic(null);
                    setText(null);
                    return;
                }
                badge.setText(status);
                badge.getStyleClass().removeAll("pill-available", "pill-soon", "pill-expired");
                if ("Active".equalsIgnoreCase(status)) {
                    badge.getStyleClass().add("pill-available");
                } else if ("Inactive".equalsIgnoreCase(status)) {
                    badge.getStyleClass().add("pill-soon");
                } else {
                    badge.getStyleClass().add("pill-expired");
                }
                setGraphic(badge);
                setText(null);
            }
        });

        filteredUsers = new FilteredList<>(masterUsers, u -> true);
        searchField.textProperty().addListener((obs, o, n) -> applyFilters());
        roleFilterCombo.valueProperty().addListener((obs, o, n) -> applyFilters());
        statusFilterCombo.valueProperty().addListener((obs, o, n) -> applyFilters());

        SortedList<User> sorted = new SortedList<>(filteredUsers);
        sorted.comparatorProperty().bind(usersTable.comparatorProperty());
        usersTable.setItems(sorted);

        loadUsers();
    }

    @FXML
    public void loadUsers() {
        if (!UserSession.isAdmin()) {
            return;
        }
        UserManager manager = null;
        try {
            manager = new UserManager();
            List<User> users = manager.getAllUsers();
            masterUsers.setAll(users);
            updateSummaryCards(users);
            applyFilters();
            AnimationHelper.playEntrance(usersTable);
        } catch (Exception ex) {
            AlertHelper.showError("User Management Error", ex.getMessage());
        } finally {
            if (manager != null) {
                manager.closeConnection();
            }
        }
    }

    private void updateSummaryCards(List<User> users) {
        int total = users.size();
        int active = 0;
        int inactive = 0;
        int donors = 0;
        for (User u : users) {
            if (u.getAccountStatus() == AccountStatus.ACTIVE) {
                active++;
            } else {
                inactive++;
            }
            if (u.getRoleEnum() == Role.FOOD_DONOR) {
                donors++;
            }
        }
        AnimationHelper.playCountUp(totalUsersLabel, total, "");
        AnimationHelper.playCountUp(activeUsersLabel, active, "");
        AnimationHelper.playCountUp(inactiveUsersLabel, inactive, "");
        AnimationHelper.playCountUp(donorUsersLabel, donors, "");
    }

    private void applyFilters() {
        String q = searchField.getText() == null ? "" : searchField.getText().trim().toLowerCase();
        String roleFilter = roleFilterCombo.getValue();
        String statusFilter = statusFilterCombo.getValue();

        filteredUsers.setPredicate(u -> {
            if (roleFilter != null && !"All Roles".equals(roleFilter)
                    && !u.getRoleEnum().getDisplayName().equalsIgnoreCase(roleFilter)) {
                return false;
            }
            if (statusFilter != null && !"All Status".equals(statusFilter)
                    && !u.getAccountStatus().getDisplayName().equalsIgnoreCase(statusFilter)) {
                return false;
            }
            if (q.isEmpty()) {
                return true;
            }
            return (u.getFullName() != null && u.getFullName().toLowerCase().contains(q))
                    || (u.getUsername() != null && u.getUsername().toLowerCase().contains(q))
                    || (u.getEmail() != null && u.getEmail().toLowerCase().contains(q));
        });
        countLabel.setText(filteredUsers.size() + " user(s)");
    }

    @FXML
    private void handleAddUser() {
        Dialog<User> dialog = new Dialog<>();
        dialog.setTitle("Add New User");
        dialog.setHeaderText("Create a new user account (Admin)");
        if (SceneManager.getPrimaryStage() != null) {
            dialog.initOwner(SceneManager.getPrimaryStage());
        }

        ButtonType createBtn = new ButtonType("Create User", ButtonBar.ButtonData.OK_DONE);
        dialog.getDialogPane().getButtonTypes().addAll(createBtn, ButtonType.CANCEL);

        GridPane grid = new GridPane();
        grid.setHgap(12);
        grid.setVgap(10);
        grid.setPadding(new Insets(16));

        TextField fullNameField = new TextField();
        TextField usernameField = new TextField();
        TextField emailField = new TextField();
        TextField phoneField = new TextField();
        PasswordField passwordField = new PasswordField();
        ComboBox<Role> roleBox = new ComboBox<>(FXCollections.observableArrayList(Role.values()));
        roleBox.setValue(Role.REGULAR_USER);

        grid.add(new Label("Full Name:"), 0, 0);
        grid.add(fullNameField, 1, 0);
        grid.add(new Label("Username:"), 0, 1);
        grid.add(usernameField, 1, 1);
        grid.add(new Label("Email:"), 0, 2);
        grid.add(emailField, 1, 2);
        grid.add(new Label("Phone:"), 0, 3);
        grid.add(phoneField, 1, 3);
        grid.add(new Label("Password (min 8):"), 0, 4);
        grid.add(passwordField, 1, 4);
        grid.add(new Label("Role:"), 0, 5);
        grid.add(roleBox, 1, 5);

        dialog.getDialogPane().setContent(grid);

        dialog.setResultConverter(btn -> {
            if (btn != createBtn) {
                return null;
            }
            if (usernameField.getText().trim().isEmpty() || emailField.getText().trim().isEmpty()
                    || passwordField.getText().length() < 8) {
                AlertHelper.showWarning("Validation Error", "Username, Email, and 8+ character Password are required.");
                return null;
            }
            return UserFactory.create(
                    null,
                    fullNameField.getText().trim(),
                    usernameField.getText().trim(),
                    emailField.getText().trim(),
                    phoneField.getText().trim(),
                    passwordField.getText(),
                    roleBox.getValue(),
                    AccountStatus.ACTIVE,
                    Instant.now(),
                    Instant.now()
            );
        });

        Optional<User> result = dialog.showAndWait();
        if (result.isEmpty()) {
            return;
        }

        UserManager manager = null;
        try {
            manager = new UserManager();
            manager.createUserByAdmin(result.get());
            AlertHelper.showInfo("User Created", "Account created for " + result.get().getUsername() + ".");
            loadUsers();
        } catch (Exception ex) {
            AlertHelper.showError("Create User Error", ex.getMessage());
        } finally {
            if (manager != null) {
                manager.closeConnection();
            }
        }
    }

    @FXML
    private void handleEditSelected() {
        User selected = usersTable.getSelectionModel().getSelectedItem();
        if (selected == null) {
            AlertHelper.showWarning("Selection Required", "Please select a user to edit.");
            return;
        }

        Dialog<ButtonType> dialog = new Dialog<>();
        dialog.setTitle("Edit User");
        dialog.setHeaderText("Editing: " + selected.getUsername());
        if (SceneManager.getPrimaryStage() != null) {
            dialog.initOwner(SceneManager.getPrimaryStage());
        }

        ButtonType saveBtn = new ButtonType("Save Changes", ButtonBar.ButtonData.OK_DONE);
        dialog.getDialogPane().getButtonTypes().addAll(saveBtn, ButtonType.CANCEL);

        GridPane grid = new GridPane();
        grid.setHgap(12);
        grid.setVgap(10);
        grid.setPadding(new Insets(16));

        TextField fullNameField = new TextField(selected.getFullName());
        TextField emailField = new TextField(selected.getEmail());
        TextField phoneField = new TextField(selected.getPhone());
        ComboBox<Role> roleBox = new ComboBox<>(FXCollections.observableArrayList(Role.values()));
        roleBox.setValue(selected.getRoleEnum());
        ComboBox<AccountStatus> statusBox = new ComboBox<>(FXCollections.observableArrayList(AccountStatus.values()));
        statusBox.setValue(selected.getAccountStatus());

        grid.add(new Label("Full Name:"), 0, 0);
        grid.add(fullNameField, 1, 0);
        grid.add(new Label("Email:"), 0, 1);
        grid.add(emailField, 1, 1);
        grid.add(new Label("Phone:"), 0, 2);
        grid.add(phoneField, 1, 2);
        grid.add(new Label("Role:"), 0, 3);
        grid.add(roleBox, 1, 3);
        grid.add(new Label("Status:"), 0, 4);
        grid.add(statusBox, 1, 4);

        dialog.getDialogPane().setContent(grid);

        Optional<ButtonType> res = dialog.showAndWait();
        if (res.isEmpty() || res.get() != saveBtn) {
            return;
        }

        UserManager manager = null;
        try {
            manager = new UserManager();
            manager.updateUserByAdmin(
                    selected.getUsername(),
                    fullNameField.getText().trim(),
                    emailField.getText().trim(),
                    phoneField.getText().trim(),
                    roleBox.getValue(),
                    statusBox.getValue()
            );
            AlertHelper.showInfo("User Updated", "Updated " + selected.getUsername() + " successfully.");
            loadUsers();
        } catch (Exception ex) {
            AlertHelper.showError("Update Error", ex.getMessage());
        } finally {
            if (manager != null) {
                manager.closeConnection();
            }
        }
    }

    @FXML
    private void handleChangeStatus() {
        User selected = usersTable.getSelectionModel().getSelectedItem();
        if (selected == null) {
            AlertHelper.showWarning("Selection Required", "Please select a user to update status.");
            return;
        }

        ChoiceDialog<AccountStatus> dialog = new ChoiceDialog<>(selected.getAccountStatus(), AccountStatus.values());
        dialog.setTitle("Change Account Status");
        dialog.setHeaderText("User: " + selected.getUsername());
        dialog.setContentText("Account Status:");
        if (SceneManager.getPrimaryStage() != null) {
            dialog.initOwner(SceneManager.getPrimaryStage());
        }

        Optional<AccountStatus> choice = dialog.showAndWait();
        if (choice.isEmpty()) {
            return;
        }

        UserManager manager = null;
        try {
            manager = new UserManager();
            manager.updateAccountStatus(selected.getUsername(), choice.get());
            AlertHelper.showInfo("Status Updated", selected.getUsername() + " is now " + choice.get().getDisplayName() + ".");
            loadUsers();
        } catch (Exception ex) {
            AlertHelper.showError("Status Update Error", ex.getMessage());
        } finally {
            if (manager != null) {
                manager.closeConnection();
            }
        }
    }

    @FXML
    private void handleDeleteSelected() {
        User selected = usersTable.getSelectionModel().getSelectedItem();
        if (selected == null) {
            AlertHelper.showWarning("Selection Required", "Please select a user to delete.");
            return;
        }

        boolean confirmed = AlertHelper.showConfirmation(
                "Confirm User Deletion",
                "Are you sure you want to permanently delete user \"" + selected.getUsername() + "\"?"
        );
        if (!confirmed) {
            return;
        }

        UserManager manager = null;
        try {
            manager = new UserManager();
            manager.deleteUser(selected.getUsername());
            AlertHelper.showInfo("User Deleted", "User \"" + selected.getUsername() + "\" has been removed.");
            loadUsers();
        } catch (Exception ex) {
            AlertHelper.showError("Delete Error", ex.getMessage());
        } finally {
            if (manager != null) {
                manager.closeConnection();
            }
        }
    }
}
