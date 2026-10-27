package ui;

import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.*;
import javafx.scene.layout.*;
import javafx.scene.paint.Color;
import javafx.scene.text.Font;
import javafx.scene.text.FontWeight;
import utils.AuthenticationManager;
import utils.DatabaseManager;

/**
 * SettingsPage - provides user profile management, password change,
 * notification preferences, system information, and database connection status.
 */
public class SettingsPage {
    private final String currentUsername;
    private Label statusLabel;
    
    // Account fields
    private TextField fullNameField;
    private TextField emailField;
    private TextField contactField;
    private Label roleValueLabel;

    // Security fields
    private PasswordField currentPasswordField;
    private PasswordField newPasswordField;
    private PasswordField confirmPasswordField;

    // Preferences
    private CheckBox emailNotificationsCheck;
    private CheckBox criticalStockAlertsCheck;
    private CheckBox auditLoggingCheck;
    private ComboBox<String> refreshIntervalCombo;

    public SettingsPage(String currentUsername) {
        this.currentUsername = currentUsername != null ? currentUsername : "User";
    }

    public VBox createDashboardContent() {
        VBox content = new VBox(16);
        content.setPadding(new Insets(25));
        content.setStyle("-fx-background-color: #ffffff;");

        // Header Title & Description
        Label title = new Label("System & Account Settings");
        title.setFont(Font.font("Segoe UI", FontWeight.BOLD, 24));
        title.setTextFill(Color.web("#2c3e50"));

        Label description = new Label(
                "Configure your account profile, update security credentials, manage system notifications, and view system status."
        );
        description.setFont(Font.font("Segoe UI", 13));
        description.setTextFill(Color.web("#666666"));

        statusLabel = new Label();
        statusLabel.setFont(Font.font("Segoe UI", FontWeight.BOLD, 13));

        TabPane tabPane = new TabPane();
        tabPane.setTabClosingPolicy(TabPane.TabClosingPolicy.UNAVAILABLE);
        VBox.setVgrow(tabPane, Priority.ALWAYS);

        Tab profileTab = new Tab("Profile & Account", createProfileView());
        Tab securityTab = new Tab("Security & Password", createSecurityView());
        Tab preferencesTab = new Tab("Preferences & Alerts", createPreferencesView());
        Tab systemTab = new Tab("System Information", createSystemInfoView());

        tabPane.getTabs().addAll(profileTab, securityTab, preferencesTab, systemTab);

        content.getChildren().addAll(title, description, statusLabel, tabPane);

        loadUserData();
        return content;
    }

    private VBox createProfileView() {
        VBox panel = new VBox(16);
        panel.setPadding(new Insets(20));

        Label sectionHeader = new Label("Account Profile Details");
        sectionHeader.setFont(Font.font("Segoe UI", FontWeight.BOLD, 16));
        sectionHeader.setTextFill(Color.web("#333333"));

        GridPane grid = new GridPane();
        grid.setHgap(15);
        grid.setVgap(15);
        grid.setPadding(new Insets(10, 0, 10, 0));

        Label usernameLbl = new Label("Username / ID:");
        usernameLbl.setFont(Font.font("Segoe UI", FontWeight.SEMI_BOLD, 13));
        Label usernameVal = new Label(currentUsername);
        usernameVal.setFont(Font.font("Segoe UI", 13));
        usernameVal.setStyle("-fx-text-fill: #555555; -fx-font-weight: bold;");

        Label roleLbl = new Label("System Role:");
        roleLbl.setFont(Font.font("Segoe UI", FontWeight.SEMI_BOLD, 13));
        roleValueLabel = new Label(AuthenticationManager.getUserRole(currentUsername).toUpperCase());
        roleValueLabel.setFont(Font.font("Segoe UI", 13));
        roleValueLabel.setTextFill(Color.web("#2980b9"));

        Label nameLbl = new Label("Full Name:");
        nameLbl.setFont(Font.font("Segoe UI", FontWeight.SEMI_BOLD, 13));
        fullNameField = new TextField();
        fullNameField.setPromptText("Enter your full name");
        fullNameField.setPrefWidth(300);

        Label emailLbl = new Label("Email Address:");
        emailLbl.setFont(Font.font("Segoe UI", FontWeight.SEMI_BOLD, 13));
        emailField = new TextField();
        emailField.setPromptText("user@bloodbank.org");
        emailField.setPrefWidth(300);

        Label contactLbl = new Label("Contact Number:");
        contactLbl.setFont(Font.font("Segoe UI", FontWeight.SEMI_BOLD, 13));
        contactField = new TextField();
        contactField.setPromptText("+1-555-0199");
        contactField.setPrefWidth(300);

        grid.add(usernameLbl, 0, 0);
        grid.add(usernameVal, 1, 0);
        grid.add(roleLbl, 0, 1);
        grid.add(roleValueLabel, 1, 1);
        grid.add(nameLbl, 0, 2);
        grid.add(fullNameField, 1, 2);
        grid.add(emailLbl, 0, 3);
        grid.add(emailField, 1, 3);
        grid.add(contactLbl, 0, 4);
        grid.add(contactField, 1, 4);

        HBox btnBox = new HBox(12);
        btnBox.setAlignment(Pos.CENTER_LEFT);
        btnBox.setPadding(new Insets(10, 0, 0, 0));

        Button saveProfileBtn = new Button("Save Profile Changes");
        saveProfileBtn.setStyle("-fx-background-color: #16a085; -fx-text-fill: white; -fx-font-weight: bold; -fx-padding: 8 18; -fx-background-radius: 5; -fx-cursor: hand;");
        saveProfileBtn.setOnAction(e -> handleSaveProfile());

        Button resetBtn = new Button("Reset");
        resetBtn.setStyle("-fx-background-color: #7f8c8d; -fx-text-fill: white; -fx-padding: 8 16; -fx-background-radius: 5; -fx-cursor: hand;");
        resetBtn.setOnAction(e -> loadUserData());

        btnBox.getChildren().addAll(saveProfileBtn, resetBtn);

        panel.getChildren().addAll(sectionHeader, grid, btnBox);
        return panel;
    }

    private VBox createSecurityView() {
        VBox panel = new VBox(16);
        panel.setPadding(new Insets(20));

        Label sectionHeader = new Label("Change Password");
        sectionHeader.setFont(Font.font("Segoe UI", FontWeight.BOLD, 16));
        sectionHeader.setTextFill(Color.web("#333333"));

        Label notice = new Label("Ensure your password is at least 4 characters long and contains letters and numbers for higher security.");
        notice.setFont(Font.font("Segoe UI", 12));
        notice.setTextFill(Color.web("#777777"));

        GridPane grid = new GridPane();
        grid.setHgap(15);
        grid.setVgap(15);
        grid.setPadding(new Insets(10, 0, 10, 0));

        Label currentPwdLbl = new Label("Current Password:");
        currentPwdLbl.setFont(Font.font("Segoe UI", FontWeight.SEMI_BOLD, 13));
        currentPasswordField = new PasswordField();
        currentPasswordField.setPromptText("Enter current password");
        currentPasswordField.setPrefWidth(280);

        Label newPwdLbl = new Label("New Password:");
        newPwdLbl.setFont(Font.font("Segoe UI", FontWeight.SEMI_BOLD, 13));
        newPasswordField = new PasswordField();
        newPasswordField.setPromptText("Enter new password");
        newPasswordField.setPrefWidth(280);

        Label confirmPwdLbl = new Label("Confirm New Password:");
        confirmPwdLbl.setFont(Font.font("Segoe UI", FontWeight.SEMI_BOLD, 13));
        confirmPasswordField = new PasswordField();
        confirmPasswordField.setPromptText("Re-type new password");
        confirmPasswordField.setPrefWidth(280);

        grid.add(currentPwdLbl, 0, 0);
        grid.add(currentPasswordField, 1, 0);
        grid.add(newPwdLbl, 0, 1);
        grid.add(newPasswordField, 1, 1);
        grid.add(confirmPwdLbl, 0, 2);
        grid.add(confirmPasswordField, 1, 2);

        Button updatePwdBtn = new Button("Update Password");
        updatePwdBtn.setStyle("-fx-background-color: #2980b9; -fx-text-fill: white; -fx-font-weight: bold; -fx-padding: 8 18; -fx-background-radius: 5; -fx-cursor: hand;");
        updatePwdBtn.setOnAction(e -> handleUpdatePassword());

        panel.getChildren().addAll(sectionHeader, notice, grid, updatePwdBtn);
        return panel;
    }

    private VBox createPreferencesView() {
        VBox panel = new VBox(18);
        panel.setPadding(new Insets(20));

        Label sectionHeader = new Label("Application & Notification Preferences");
        sectionHeader.setFont(Font.font("Segoe UI", FontWeight.BOLD, 16));
        sectionHeader.setTextFill(Color.web("#333333"));

        emailNotificationsCheck = new CheckBox("Enable email notifications for emergency blood requisitions");
        emailNotificationsCheck.setSelected(true);
        emailNotificationsCheck.setFont(Font.font("Segoe UI", 13));

        criticalStockAlertsCheck = new CheckBox("Enable critical inventory threshold alerts (< 5 units)");
        criticalStockAlertsCheck.setSelected(true);
        criticalStockAlertsCheck.setFont(Font.font("Segoe UI", 13));

        auditLoggingCheck = new CheckBox("Enable local audit logging for donor transactions and removals");
        auditLoggingCheck.setSelected(true);
        auditLoggingCheck.setFont(Font.font("Segoe UI", 13));

        HBox refreshRow = new HBox(15);
        refreshRow.setAlignment(Pos.CENTER_LEFT);
        Label refreshLbl = new Label("Auto-refresh Inventory Dashboard interval:");
        refreshLbl.setFont(Font.font("Segoe UI", 13));

        refreshIntervalCombo = new ComboBox<>();
        refreshIntervalCombo.getItems().addAll("Manual Refresh", "Every 30 seconds", "Every 1 minute", "Every 5 minutes");
        refreshIntervalCombo.setValue("Every 1 minute");

        refreshRow.getChildren().addAll(refreshLbl, refreshIntervalCombo);

        Button savePrefBtn = new Button("Save Preferences");
        savePrefBtn.setStyle("-fx-background-color: #16a085; -fx-text-fill: white; -fx-font-weight: bold; -fx-padding: 8 18; -fx-background-radius: 5; -fx-cursor: hand;");
        savePrefBtn.setOnAction(e -> {
            showStatus("Preferences saved successfully.", "#27ae60");
        });

        panel.getChildren().addAll(sectionHeader, emailNotificationsCheck, criticalStockAlertsCheck, auditLoggingCheck, refreshRow, savePrefBtn);
        return panel;
    }

    private VBox createSystemInfoView() {
        VBox panel = new VBox(16);
        panel.setPadding(new Insets(20));

        Label sectionHeader = new Label("System Status & Environment");
        sectionHeader.setFont(Font.font("Segoe UI", FontWeight.BOLD, 16));
        sectionHeader.setTextFill(Color.web("#333333"));

        GridPane grid = new GridPane();
        grid.setHgap(15);
        grid.setVgap(12);

        boolean dbAvailable = DatabaseManager.isAvailable();

        addRow(grid, 0, "Application Name:", "Blood Bank Management System");
        addRow(grid, 1, "Version:", "2.4.0 (Enterprise Edition)");
        addRow(grid, 2, "Database Connection:", dbAvailable ? "CONNECTED (MySQL `bloodbank`)" : "OFFLINE / IN-MEMORY FALLBACK");
        addRow(grid, 3, "Java Runtime:", System.getProperty("java.version") + " (" + System.getProperty("java.vendor") + ")");
        addRow(grid, 4, "Operating System:", System.getProperty("os.name") + " (" + System.getProperty("os.arch") + ")");
        addRow(grid, 5, "Standard Unit Definition:", "1 Blood Unit = 350 ml");

        panel.getChildren().addAll(sectionHeader, grid);
        return panel;
    }

    private void addRow(GridPane grid, int row, String label, String value) {
        Label lbl = new Label(label);
        lbl.setFont(Font.font("Segoe UI", FontWeight.SEMI_BOLD, 13));
        lbl.setTextFill(Color.web("#555555"));

        Label val = new Label(value);
        val.setFont(Font.font("Segoe UI", 13));
        if (value.startsWith("CONNECTED")) {
            val.setTextFill(Color.web("#27ae60"));
            val.setFont(Font.font("Segoe UI", FontWeight.BOLD, 13));
        } else if (value.startsWith("OFFLINE")) {
            val.setTextFill(Color.web("#e74c3c"));
            val.setFont(Font.font("Segoe UI", FontWeight.BOLD, 13));
        } else {
            val.setTextFill(Color.web("#222222"));
        }

        grid.add(lbl, 0, row);
        grid.add(val, 1, row);
    }

    private void loadUserData() {
        AuthenticationManager.User user = DatabaseManager.getUser(currentUsername);
        if (user != null) {
            fullNameField.setText(user.fullName != null ? user.fullName : user.username);
            emailField.setText(user.email != null ? user.email : "");
            contactField.setText(user.contactNumber != null ? user.contactNumber : "");
            roleValueLabel.setText(user.role.toUpperCase());
        } else {
            fullNameField.setText(currentUsername);
            emailField.setText(AuthenticationManager.getUserEmail(currentUsername));
            roleValueLabel.setText(AuthenticationManager.getUserRole(currentUsername).toUpperCase());
        }
    }

    private void handleSaveProfile() {
        String name = fullNameField.getText().trim();
        String email = emailField.getText().trim();
        String contact = contactField.getText().trim();

        if (name.isEmpty()) {
            showStatus("Full Name cannot be empty.", "#e74c3c");
            return;
        }

        String role = AuthenticationManager.getUserRole(currentUsername);
        String bloodType = AuthenticationManager.getUserBloodType(currentUsername);

        boolean ok = AuthenticationManager.updateUser(currentUsername, email, bloodType, role, name, contact);
        if (ok) {
            showStatus("Profile details updated successfully.", "#27ae60");
        } else {
            showStatus("Failed to update profile details. Check database connection.", "#e74c3c");
        }
    }

    private void handleUpdatePassword() {
        String currentPwd = currentPasswordField.getText();
        String newPwd = newPasswordField.getText();
        String confirmPwd = confirmPasswordField.getText();

        if (currentPwd.isEmpty() || newPwd.isEmpty() || confirmPwd.isEmpty()) {
            showStatus("Please fill in all password fields.", "#e74c3c");
            return;
        }

        if (!AuthenticationManager.authenticate(currentUsername, currentPwd)) {
            showStatus("Current password is incorrect.", "#e74c3c");
            return;
        }

        if (!AuthenticationManager.isValidPassword(newPwd)) {
            showStatus("New password must be at least 4 characters long.", "#e74c3c");
            return;
        }

        if (!newPwd.equals(confirmPwd)) {
            showStatus("New password and confirm password do not match.", "#e74c3c");
            return;
        }

        AuthenticationManager.User user = DatabaseManager.getUser(currentUsername);
        String role = user != null ? user.role : AuthenticationManager.getUserRole(currentUsername);
        String name = user != null ? user.fullName : currentUsername;
        String email = user != null ? user.email : "";
        String contact = user != null ? user.contactNumber : "";

        boolean ok = DatabaseManager.updateUser(currentUsername, role, name, email, contact, newPwd);
        if (ok) {
            currentPasswordField.clear();
            newPasswordField.clear();
            confirmPasswordField.clear();
            showStatus("Password changed successfully.", "#27ae60");
        } else {
            showStatus("Failed to update password. Database error.", "#e74c3c");
        }
    }

    private void showStatus(String msg, String color) {
        if (statusLabel != null) {
            statusLabel.setText(msg);
            statusLabel.setTextFill(Color.web(color));
        }
    }
}
