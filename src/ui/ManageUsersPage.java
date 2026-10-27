package ui;

import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.*;
import javafx.scene.layout.*;
import javafx.scene.paint.Color;
import javafx.scene.text.Font;
import javafx.scene.text.FontWeight;
import utils.AuthenticationManager;
import utils.DeletedUserStack;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.List;

public class ManageUsersPage {
    private final String currentUsername;
    private VBox userListContainer;
    private VBox deletedListContainer;
    private Label statusLabel;
    private Label userCountLabel;
    private Label deletedCountLabel;
    private TextField searchField;

    public ManageUsersPage(String currentUsername) {
        this.currentUsername = currentUsername == null ? "admin" : currentUsername;
    }

    public VBox createDashboardContent() {
        if (!AuthenticationManager.isAdmin(currentUsername)) {
            VBox accessDenied = new VBox(20);
            accessDenied.setPadding(new Insets(40));
            accessDenied.setStyle("-fx-background-color: #ffffff;");
            Label errorTitle = new Label("Access Denied");
            errorTitle.setFont(Font.font("Segoe UI", FontWeight.BOLD, 28));
            errorTitle.setTextFill(Color.web("#e74c3c"));
            Label errorMsg = new Label("You do not have administrative privileges to view the Manage Users page.");
            errorMsg.setFont(Font.font("Segoe UI", 14));
            errorMsg.setTextFill(Color.web("#666666"));
            accessDenied.getChildren().addAll(errorTitle, errorMsg);
            return accessDenied;
        }

        VBox content = new VBox(16);
        content.setPadding(new Insets(30));
        content.setStyle("-fx-background-color: #ffffff;");

        Label title = new Label("Manage Users (Administrator)");
        title.setFont(Font.font("Segoe UI", FontWeight.BOLD, 28));
        title.setTextFill(Color.web("#333333"));

        Label description = new Label(
                "View, manage, create, and delete system users. " +
                "Deleted users are placed onto a LIFO Stack and can be restored in reverse deletion order."
        );
        description.setFont(Font.font("Segoe UI", 14));
        description.setTextFill(Color.web("#666666"));

        statusLabel = new Label();
        statusLabel.setFont(Font.font("Segoe UI", FontWeight.BOLD, 13));

        TabPane tabPane = new TabPane();
        tabPane.setTabClosingPolicy(TabPane.TabClosingPolicy.UNAVAILABLE);
        VBox.setVgrow(tabPane, Priority.ALWAYS);

        Tab activeUsersTab = new Tab("Active Users", createActiveUsersView());
        Tab deletedUsersTab = new Tab("Deleted Users Stack (LIFO)", createDeletedUsersView());

        tabPane.getTabs().addAll(activeUsersTab, deletedUsersTab);
        content.getChildren().addAll(title, description, statusLabel, tabPane);

        refreshAll();
        return content;
    }

    private VBox createActiveUsersView() {
        VBox panel = new VBox(14);
        panel.setPadding(new Insets(20));

        // Action Toolbar
        HBox toolbar = new HBox(12);
        toolbar.setAlignment(Pos.CENTER_LEFT);

        Button addUserBtn = new Button("+ Add New User");
        addUserBtn.setStyle("-fx-background-color: #27ae60; -fx-text-fill: white; -fx-font-weight: bold; -fx-padding: 8 16; -fx-cursor: hand; -fx-background-radius: 5;");
        addUserBtn.setOnAction(e -> showAddUserDialog());

        Button restoreLastBtn = new Button("↺ Restore Last Deleted User (Stack Pop)");
        restoreLastBtn.setStyle("-fx-background-color: #2980b9; -fx-text-fill: white; -fx-font-weight: bold; -fx-padding: 8 16; -fx-cursor: hand; -fx-background-radius: 5;");
        restoreLastBtn.setOnAction(e -> handleRestoreLastUser());

        Button refreshBtn = new Button("Refresh");
        refreshBtn.setStyle("-fx-background-color: #7f8c8d; -fx-text-fill: white; -fx-padding: 8 14; -fx-cursor: hand; -fx-background-radius: 5;");
        refreshBtn.setOnAction(e -> refreshAll());

        searchField = new TextField();
        searchField.setPromptText("Search by username, name, or role...");
        searchField.setPrefWidth(260);
        searchField.textProperty().addListener((obs, oldV, newV) -> refreshActiveUsersList());

        userCountLabel = new Label();
        userCountLabel.setFont(Font.font("Segoe UI", FontWeight.BOLD, 13));
        userCountLabel.setTextFill(Color.web("#555555"));

        toolbar.getChildren().addAll(addUserBtn, restoreLastBtn, refreshBtn, searchField, userCountLabel);

        userListContainer = new VBox(10);
        userListContainer.setPadding(new Insets(10, 0, 10, 0));

        ScrollPane scrollPane = new ScrollPane(userListContainer);
        scrollPane.setFitToWidth(true);
        scrollPane.setStyle("-fx-background-color: transparent; -fx-background: transparent; -fx-border-color: #e0e0e0; -fx-border-radius: 6;");
        scrollPane.setPrefHeight(380);
        VBox.setVgrow(scrollPane, Priority.ALWAYS);

        panel.getChildren().addAll(toolbar, scrollPane);
        return panel;
    }

    private VBox createDeletedUsersView() {
        VBox panel = new VBox(14);
        panel.setPadding(new Insets(20));

        HBox toolbar = new HBox(12);
        toolbar.setAlignment(Pos.CENTER_LEFT);

        Button restoreTopBtn = new Button("Restore Most Recent (Pop Stack)");
        restoreTopBtn.setStyle("-fx-background-color: #27ae60; -fx-text-fill: white; -fx-font-weight: bold; -fx-padding: 8 16; -fx-cursor: hand; -fx-background-radius: 5;");
        restoreTopBtn.setOnAction(e -> handleRestoreLastUser());

        Button clearStackBtn = new Button("Clear All Deleted Users");
        clearStackBtn.setStyle("-fx-background-color: #c0392b; -fx-text-fill: white; -fx-font-weight: bold; -fx-padding: 8 14; -fx-cursor: hand; -fx-background-radius: 5;");
        clearStackBtn.setOnAction(e -> handleClearStack());

        deletedCountLabel = new Label();
        deletedCountLabel.setFont(Font.font("Segoe UI", FontWeight.BOLD, 13));
        deletedCountLabel.setTextFill(Color.web("#555555"));

        toolbar.getChildren().addAll(restoreTopBtn, clearStackBtn, deletedCountLabel);

        deletedListContainer = new VBox(10);
        deletedListContainer.setPadding(new Insets(10, 0, 10, 0));

        ScrollPane scrollPane = new ScrollPane(deletedListContainer);
        scrollPane.setFitToWidth(true);
        scrollPane.setStyle("-fx-background-color: transparent; -fx-background: transparent; -fx-border-color: #e0e0e0; -fx-border-radius: 6;");
        scrollPane.setPrefHeight(380);
        VBox.setVgrow(scrollPane, Priority.ALWAYS);

        panel.getChildren().addAll(toolbar, scrollPane);
        return panel;
    }

    private void refreshAll() {
        refreshActiveUsersList();
        refreshDeletedUsersList();
    }

    private void refreshActiveUsersList() {
        userListContainer.getChildren().clear();
        List<AuthenticationManager.User> users = AuthenticationManager.getAllUsers();
        String search = searchField != null && searchField.getText() != null ? searchField.getText().trim().toLowerCase() : "";

        int matchingCount = 0;
        for (AuthenticationManager.User u : users) {
            if (!search.isEmpty()) {
                boolean match = (u.username != null && u.username.toLowerCase().contains(search))
                        || (u.fullName != null && u.fullName.toLowerCase().contains(search))
                        || (u.role != null && u.role.toLowerCase().contains(search))
                        || (u.bloodType != null && u.bloodType.toLowerCase().contains(search));
                if (!match) continue;
            }
            matchingCount++;

            HBox card = new HBox(15);
            card.setPadding(new Insets(12, 16, 12, 16));
            card.setAlignment(Pos.CENTER_LEFT);
            card.setStyle("-fx-background-color: #fafbfc; -fx-border-color: #e1e4e8; -fx-border-radius: 6; -fx-background-radius: 6;");

            VBox infoBox = new VBox(4);
            HBox titleLine = new HBox(10);
            titleLine.setAlignment(Pos.CENTER_LEFT);

            Label nameLabel = new Label((u.fullName != null && !u.fullName.isEmpty() ? u.fullName : u.username));
            nameLabel.setFont(Font.font("Segoe UI", FontWeight.BOLD, 14));
            nameLabel.setTextFill(Color.web("#2c3e50"));

            Label usernameBadge = new Label("@" + u.username);
            usernameBadge.setFont(Font.font("Segoe UI", 12));
            usernameBadge.setTextFill(Color.web("#7f8c8d"));

            Label roleBadge = new Label(" " + u.role + " ");
            String roleColor = ("admin".equalsIgnoreCase(u.role) || "Administrator".equalsIgnoreCase(u.role)) ? "#8e44ad" : "#27ae60";
            roleBadge.setStyle("-fx-background-color: " + roleColor + "; -fx-text-fill: white; -fx-font-weight: bold; -fx-padding: 2 6; -fx-background-radius: 4; -fx-font-size: 11;");

            titleLine.getChildren().addAll(nameLabel, usernameBadge, roleBadge);

            String blood = (u.bloodType != null && !u.bloodType.isEmpty()) ? u.bloodType : "Not Specified";
            String email = (u.email != null && !u.email.isEmpty()) ? u.email : "No Email";
            String contact = (u.contactNumber != null && !u.contactNumber.isEmpty()) ? u.contactNumber : "No Contact";

            Label detailsLabel = new Label("Blood: " + blood + "  |  Email: " + email + "  |  Contact: " + contact);
            detailsLabel.setFont(Font.font("Segoe UI", 12));
            detailsLabel.setTextFill(Color.web("#666666"));

            infoBox.getChildren().addAll(titleLine, detailsLabel);
            HBox.setHgrow(infoBox, Priority.ALWAYS);

            HBox actionsBox = new HBox(8);
            actionsBox.setAlignment(Pos.CENTER_RIGHT);

            Button editBtn = new Button("Edit");
            editBtn.setStyle("-fx-background-color: #3498db; -fx-text-fill: white; -fx-padding: 6 12; -fx-cursor: hand; -fx-background-radius: 4;");
            editBtn.setOnAction(e -> showEditUserDialog(u));

            Button deleteBtn = new Button("Delete");
            deleteBtn.setStyle("-fx-background-color: #e74c3c; -fx-text-fill: white; -fx-padding: 6 12; -fx-cursor: hand; -fx-background-radius: 4;");
            deleteBtn.setOnAction(e -> handleDeleteUser(u));

            // Prevent deleting current user
            if (u.username.equalsIgnoreCase(currentUsername)) {
                deleteBtn.setDisable(true);
                deleteBtn.setText("Current");
            }

            actionsBox.getChildren().addAll(editBtn, deleteBtn);
            card.getChildren().addAll(infoBox, actionsBox);
            userListContainer.getChildren().add(card);
        }

        userCountLabel.setText("Active Users: " + matchingCount + " / " + users.size());
    }

    private void refreshDeletedUsersList() {
        deletedListContainer.getChildren().clear();
        List<DeletedUserStack.DeletedUser> deletedList = DeletedUserStack.getDeletedUsers();
        deletedCountLabel.setText("Stack Size: " + deletedList.size() + " (LIFO Order)");

        if (deletedList.isEmpty()) {
            Label emptyLabel = new Label("No deleted users in the stack.");
            emptyLabel.setFont(Font.font("Segoe UI", 14));
            emptyLabel.setTextFill(Color.web("#888888"));
            deletedListContainer.getChildren().add(emptyLabel);
            return;
        }

        SimpleDateFormat sdf = new SimpleDateFormat("MMM dd, yyyy HH:mm:ss");
        int stackPos = 1;

        for (DeletedUserStack.DeletedUser du : deletedList) {
            HBox card = new HBox(15);
            card.setPadding(new Insets(12, 16, 12, 16));
            card.setAlignment(Pos.CENTER_LEFT);
            card.setStyle("-fx-background-color: #fef9f9; -fx-border-color: #f5c6cb; -fx-border-radius: 6; -fx-background-radius: 6;");

            VBox badgeBox = new VBox(2);
            badgeBox.setAlignment(Pos.CENTER);
            badgeBox.setPrefWidth(60);
            Label topLabel = new Label(stackPos == 1 ? "TOP" : "#" + stackPos);
            topLabel.setFont(Font.font("Segoe UI", FontWeight.BOLD, 12));
            topLabel.setTextFill(Color.web(stackPos == 1 ? "#c0392b" : "#7f8c8d"));
            badgeBox.getChildren().add(topLabel);
            stackPos++;

            VBox infoBox = new VBox(4);
            HBox titleLine = new HBox(10);
            titleLine.setAlignment(Pos.CENTER_LEFT);

            Label nameLabel = new Label(du.fullName + " (@" + du.username + ")");
            nameLabel.setFont(Font.font("Segoe UI", FontWeight.BOLD, 14));
            nameLabel.setTextFill(Color.web("#333333"));

            Label roleBadge = new Label(" " + du.role + " ");
            roleBadge.setStyle("-fx-background-color: #95a5a6; -fx-text-fill: white; -fx-font-weight: bold; -fx-padding: 2 6; -fx-background-radius: 4; -fx-font-size: 11;");

            titleLine.getChildren().addAll(nameLabel, roleBadge);

            Label timeLabel = new Label("Deleted at: " + sdf.format(new Date(du.deletionTime)) + "  |  Blood: " + du.bloodType + "  |  Email: " + du.email);
            timeLabel.setFont(Font.font("Segoe UI", 12));
            timeLabel.setTextFill(Color.web("#777777"));

            infoBox.getChildren().addAll(titleLine, timeLabel);
            HBox.setHgrow(infoBox, Priority.ALWAYS);

            HBox actionsBox = new HBox(8);
            actionsBox.setAlignment(Pos.CENTER_RIGHT);

            Button restoreBtn = new Button("Restore");
            restoreBtn.setStyle("-fx-background-color: #27ae60; -fx-text-fill: white; -fx-padding: 6 12; -fx-cursor: hand; -fx-background-radius: 4;");
            restoreBtn.setOnAction(e -> {
                if (DeletedUserStack.restoreDeletedUser(du.username)) {
                    showStatus("User '" + du.username + "' restored from stack.", false);
                    refreshAll();
                }
            });

            Button permDeleteBtn = new Button("Purge");
            permDeleteBtn.setStyle("-fx-background-color: #7f8c8d; -fx-text-fill: white; -fx-padding: 6 10; -fx-cursor: hand; -fx-background-radius: 4;");
            permDeleteBtn.setOnAction(e -> {
                if (DeletedUserStack.permanentlyDeleteUser(du.username)) {
                    showStatus("User '" + du.username + "' permanently removed from stack.", false);
                    refreshAll();
                }
            });

            actionsBox.getChildren().addAll(restoreBtn, permDeleteBtn);
            card.getChildren().addAll(badgeBox, infoBox, actionsBox);
            deletedListContainer.getChildren().add(card);
        }
    }

    private void handleDeleteUser(AuthenticationManager.User user) {
        if (user.username.equalsIgnoreCase(currentUsername)) {
            showStatus("Cannot delete your own active administrator account.", true);
            return;
        }

        Alert confirm = new Alert(Alert.AlertType.CONFIRMATION);
        confirm.setTitle("Confirm User Deletion");
        confirm.setHeaderText("Delete User: " + user.username);
        confirm.setContentText("User will be pushed onto the Deleted Users Stack (LIFO) and can be restored later. Continue?");

        confirm.showAndWait().ifPresent(res -> {
            if (res == ButtonType.OK) {
                if (AuthenticationManager.removeUser(user.username)) {
                    showStatus("User '" + user.username + "' deleted and pushed to Deleted Users Stack.", false);
                    refreshAll();
                } else {
                    showStatus("Failed to delete user.", true);
                }
            }
        });
    }

    private void handleRestoreLastUser() {
        DeletedUserStack.DeletedUser restored = DeletedUserStack.restoreLastDeletedUser();
        if (restored != null) {
            showStatus("Successfully popped and restored user '" + restored.username + "' from the stack!", false);
            refreshAll();
        } else {
            showStatus("Deleted Users Stack is empty. Nothing to restore.", true);
        }
    }

    private void handleClearStack() {
        if (DeletedUserStack.isEmpty()) {
            showStatus("Deleted Users Stack is already empty.", true);
            return;
        }

        Alert confirm = new Alert(Alert.AlertType.CONFIRMATION);
        confirm.setTitle("Clear Deleted Users");
        confirm.setHeaderText("Clear Deleted Users Stack");
        confirm.setContentText("Permanently remove all records from the deleted users stack? This cannot be undone.");

        confirm.showAndWait().ifPresent(res -> {
            if (res == ButtonType.OK) {
                int count = DeletedUserStack.getStackSize();
                DeletedUserStack.clearStack();
                showStatus("Cleared " + count + " record(s) from deleted users stack.", false);
                refreshAll();
            }
        });
    }

    private void showAddUserDialog() {
        Dialog<Boolean> dialog = new Dialog<>();
        dialog.setTitle("Add New User");
        dialog.setHeaderText("Enter details to create a new user account (Stored in persistent storage)");

        GridPane grid = new GridPane();
        grid.setHgap(10);
        grid.setVgap(10);
        grid.setPadding(new Insets(20));

        TextField usernameInput = new TextField();
        usernameInput.setPromptText("Username (3+ chars)");

        PasswordField passwordInput = new PasswordField();
        passwordInput.setPromptText("Password (6+ chars)");

        TextField fullNameInput = new TextField();
        fullNameInput.setPromptText("Full Name");

        ComboBox<String> roleInput = new ComboBox<>();
        roleInput.getItems().addAll("admin", "user");
        roleInput.setValue("user");

        ComboBox<String> bloodTypeInput = new ComboBox<>();
        bloodTypeInput.getItems().addAll("O+", "O-", "A+", "A-", "B+", "B-", "AB+", "AB-");
        bloodTypeInput.setPromptText("Blood Type");

        TextField emailInput = new TextField();
        emailInput.setPromptText("Email Address");

        TextField contactInput = new TextField();
        contactInput.setPromptText("Contact Number");

        grid.add(new Label("Username:"), 0, 0);
        grid.add(usernameInput, 1, 0);
        grid.add(new Label("Password:"), 0, 1);
        grid.add(passwordInput, 1, 1);
        grid.add(new Label("Full Name:"), 0, 2);
        grid.add(fullNameInput, 1, 2);
        grid.add(new Label("Role:"), 0, 3);
        grid.add(roleInput, 1, 3);
        grid.add(new Label("Blood Type:"), 0, 4);
        grid.add(bloodTypeInput, 1, 4);
        grid.add(new Label("Email:"), 0, 5);
        grid.add(emailInput, 1, 5);
        grid.add(new Label("Contact:"), 0, 6);
        grid.add(contactInput, 1, 6);

        dialog.getDialogPane().setContent(grid);
        dialog.getDialogPane().getButtonTypes().addAll(ButtonType.OK, ButtonType.CANCEL);

        dialog.setResultConverter(btn -> {
            if (btn == ButtonType.OK) {
                String uName = usernameInput.getText() == null ? "" : usernameInput.getText().trim();
                String pwd = passwordInput.getText() == null ? "" : passwordInput.getText().trim();
                String fName = fullNameInput.getText() == null ? "" : fullNameInput.getText().trim();
                String role = roleInput.getValue();
                String blood = bloodTypeInput.getValue() != null ? bloodTypeInput.getValue() : "";
                String email = emailInput.getText() == null ? "" : emailInput.getText().trim();
                String contact = contactInput.getText() == null ? "" : contactInput.getText().trim();

                if (!AuthenticationManager.isValidUsername(uName)) {
                    showStatus("Username must be at least 3 alphanumeric characters.", true);
                    return false;
                }
                if (!AuthenticationManager.isValidPassword(pwd)) {
                    showStatus("Password must be at least 6 characters.", true);
                    return false;
                }

                if (AuthenticationManager.addUser(uName, pwd, email, blood, role, fName, contact)) {
                    showStatus("User '" + uName + "' created successfully and saved to storage.", false);
                    refreshAll();
                    return true;
                } else {
                    showStatus("Username '" + uName + "' already exists.", true);
                    return false;
                }
            }
            return false;
        });

        dialog.showAndWait();
    }

    private void showEditUserDialog(AuthenticationManager.User user) {
        Dialog<Boolean> dialog = new Dialog<>();
        dialog.setTitle("Edit User Details");
        dialog.setHeaderText("Editing details for: " + user.username);

        GridPane grid = new GridPane();
        grid.setHgap(10);
        grid.setVgap(10);
        grid.setPadding(new Insets(20));

        TextField fullNameInput = new TextField(user.fullName != null ? user.fullName : user.username);
        ComboBox<String> roleInput = new ComboBox<>();
        roleInput.getItems().addAll("admin", "user");
        roleInput.setValue(("admin".equalsIgnoreCase(user.role) || "Administrator".equalsIgnoreCase(user.role)) ? "admin" : "user");

        ComboBox<String> bloodTypeInput = new ComboBox<>();
        bloodTypeInput.getItems().addAll("O+", "O-", "A+", "A-", "B+", "B-", "AB+", "AB-");
        bloodTypeInput.setValue(user.bloodType);

        TextField emailInput = new TextField(user.email != null ? user.email : "");
        TextField contactInput = new TextField(user.contactNumber != null ? user.contactNumber : "");

        grid.add(new Label("Full Name:"), 0, 0);
        grid.add(fullNameInput, 1, 0);
        grid.add(new Label("Role:"), 0, 1);
        grid.add(roleInput, 1, 1);
        grid.add(new Label("Blood Type:"), 0, 2);
        grid.add(bloodTypeInput, 1, 2);
        grid.add(new Label("Email:"), 0, 3);
        grid.add(emailInput, 1, 3);
        grid.add(new Label("Contact:"), 0, 4);
        grid.add(contactInput, 1, 4);

        dialog.getDialogPane().setContent(grid);
        dialog.getDialogPane().getButtonTypes().addAll(ButtonType.OK, ButtonType.CANCEL);

        dialog.setResultConverter(btn -> {
            if (btn == ButtonType.OK) {
                String fName = fullNameInput.getText() == null ? "" : fullNameInput.getText().trim();
                String role = roleInput.getValue();
                String blood = bloodTypeInput.getValue() != null ? bloodTypeInput.getValue() : "";
                String email = emailInput.getText() == null ? "" : emailInput.getText().trim();
                String contact = contactInput.getText() == null ? "" : contactInput.getText().trim();

                if (AuthenticationManager.updateUser(user.username, email, blood, role, fName, contact)) {
                    showStatus("User '" + user.username + "' updated successfully.", false);
                    refreshAll();
                    return true;
                } else {
                    showStatus("Failed to update user.", true);
                    return false;
                }
            }
            return false;
        });

        dialog.showAndWait();
    }

    private void showStatus(String message, boolean isError) {
        statusLabel.setText(message);
        statusLabel.setTextFill(isError ? Color.web("#c41e3a") : Color.web("#27ae60"));
    }
}
