package ui;

import javafx.application.Platform;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.scene.effect.DropShadow;
import javafx.scene.layout.*;
import javafx.scene.paint.Color;
import javafx.scene.text.Font;
import javafx.scene.text.FontWeight;
import javafx.stage.Stage;
import javafx.animation.FadeTransition;
import javafx.util.Duration;
import utils.AuthenticationManager;

public class SignupPage {
    private Stage stage;
    private TextField usernameField;
    private PasswordField passwordField;
    private TextField emailField;
    private Label errorLabel;
    private Button signupButton;

    public void show() {
        stage = new Stage();
        stage.setTitle("Blood Bank Management System - Create Account");
        stage.setWidth(1400);
        stage.setHeight(750);
        stage.setResizable(false);

        HBox root = new HBox();
        root.setStyle("-fx-background-color: #f5f5f5;");

        VBox leftPanel = createLeftPanel();
        leftPanel.setStyle("-fx-background-color: #27ae60;");
        leftPanel.setPrefWidth(500);

        VBox rightPanel = createRightPanel();
        rightPanel.setStyle("-fx-background-color: #ffffff;");
        rightPanel.setPrefWidth(900);

        root.getChildren().addAll(leftPanel, rightPanel);
        HBox.setHgrow(leftPanel, Priority.SOMETIMES);
        HBox.setHgrow(rightPanel, Priority.ALWAYS);

        Scene scene = new Scene(root);
        stage.setScene(scene);
        stage.show();
    }

    private VBox createLeftPanel() {
        VBox panel = new VBox();
        panel.setAlignment(Pos.CENTER);
        panel.setPadding(new Insets(60));
        panel.setSpacing(30);

        Label iconLabel = new Label("BB");
        iconLabel.setStyle("-fx-font-size: 40px; -fx-font-weight: bold;");
        iconLabel.setTextFill(Color.WHITE);

        Label titleLabel = new Label("Join Us");
        titleLabel.setFont(Font.font("Segoe UI", FontWeight.BOLD, 42));
        titleLabel.setTextFill(Color.WHITE);

        Label subtitleLabel = new Label("Blood Bank Management");
        subtitleLabel.setFont(Font.font("Segoe UI", FontWeight.LIGHT, 20));
        subtitleLabel.setTextFill(Color.web("#d5f4e6"));

        Label descriptionLabel = new Label(
                "Create your account to access the blood bank dashboard.\n\n" +
                        "You can register a donation or request blood from the Requests page.\n\n" +
                        "Fast, easy, and secure registration process."
        );
        descriptionLabel.setFont(Font.font("Segoe UI", 14));
        descriptionLabel.setTextFill(Color.web("#ffffff"));
        descriptionLabel.setWrapText(true);
        descriptionLabel.setLineSpacing(8);

        VBox benefitsBox = new VBox();
        benefitsBox.setSpacing(15);
        benefitsBox.setPadding(new Insets(30, 0, 0, 0));
        benefitsBox.setStyle("-fx-border-color: rgba(255,255,255,0.3); -fx-border-width: 2 0 0 0;");

        String[] benefits = {
                "✓ Quick Registration",
                "✓ Secure Account",
                "✓ Contribute to Society"
        };

        for (String benefit : benefits) {
            Label benefitLabel = new Label(benefit);
            benefitLabel.setFont(Font.font("Segoe UI", 13));
            benefitLabel.setTextFill(Color.web("#d5f4e6"));
            benefitsBox.getChildren().add(benefitLabel);
        }

        panel.getChildren().addAll(iconLabel, titleLabel, subtitleLabel, descriptionLabel, benefitsBox);
        VBox.setVgrow(benefitsBox, Priority.ALWAYS);

        return panel;
    }

    private VBox createRightPanel() {
        VBox panel = new VBox();
        panel.setAlignment(Pos.CENTER);
        panel.setPadding(new Insets(50, 80, 50, 80));
        panel.setSpacing(20);

        Label welcomeLabel = new Label("Create Account");
        welcomeLabel.setFont(Font.font("Segoe UI", FontWeight.BOLD, 32));
        welcomeLabel.setTextFill(Color.web("#333333"));

        Label subtextLabel = new Label("Create your account to access the dashboard");
        subtextLabel.setFont(Font.font("Segoe UI", 14));
        subtextLabel.setTextFill(Color.web("#777777"));

        VBox formContainer = new VBox();
        formContainer.setSpacing(15);
        formContainer.setPadding(new Insets(40, 0, 0, 0));

        Label usernameLabel = new Label("Username");
        usernameLabel.setFont(Font.font("Segoe UI", FontWeight.BOLD, 12));
        usernameLabel.setTextFill(Color.web("#555555"));

        usernameField = new TextField();
        usernameField.setPromptText("Enter your username (3+ characters)");
        usernameField.setStyle(getTextFieldStyle());
        usernameField.setPrefHeight(45);
        usernameField.setFont(Font.font("Segoe UI", 14));

        Label emailLabel = new Label("Email");
        emailLabel.setFont(Font.font("Segoe UI", FontWeight.BOLD, 12));
        emailLabel.setTextFill(Color.web("#555555"));

        emailField = new TextField();
        emailField.setPromptText("Enter your email address");
        emailField.setStyle(getTextFieldStyle());
        emailField.setPrefHeight(45);
        emailField.setFont(Font.font("Segoe UI", 14));

        Label passwordLabel = new Label("Password");
        passwordLabel.setFont(Font.font("Segoe UI", FontWeight.BOLD, 12));
        passwordLabel.setTextFill(Color.web("#555555"));

        passwordField = new PasswordField();
        passwordField.setPromptText("Enter your password (6+ characters)");
        passwordField.setStyle(getTextFieldStyle());
        passwordField.setPrefHeight(45);
        passwordField.setFont(Font.font("Segoe UI", 14));

        errorLabel = new Label();
        errorLabel.setFont(Font.font("Segoe UI", 12));
        errorLabel.setTextFill(Color.web("#c41e3a"));
        errorLabel.setWrapText(true);
        errorLabel.setManaged(false);
        errorLabel.setVisible(false);

        HBox termsBox = new HBox();
        termsBox.setSpacing(5);
        termsBox.setAlignment(Pos.CENTER_LEFT);

        CheckBox termsCheckBox = new CheckBox("I agree to the terms and conditions");
        termsCheckBox.setFont(Font.font("Segoe UI", 12));
        termsCheckBox.setTextFill(Color.web("#666666"));

        termsBox.getChildren().add(termsCheckBox);

        signupButton = new Button("Create Account");
        signupButton.setPrefWidth(Double.MAX_VALUE);
        signupButton.setPrefHeight(50);
        signupButton.setFont(Font.font("Segoe UI", FontWeight.BOLD, 14));
        signupButton.setStyle("-fx-background-color: #27ae60; -fx-text-fill: white; -fx-cursor: hand; -fx-border-radius: 8; -fx-background-radius: 8;");

        signupButton.setOnMouseEntered(e -> signupButton.setStyle("-fx-background-color: #1e8449; -fx-text-fill: white; -fx-cursor: hand; -fx-border-radius: 8; -fx-background-radius: 8;"));
        signupButton.setOnMouseExited(e -> signupButton.setStyle("-fx-background-color: #27ae60; -fx-text-fill: white; -fx-cursor: hand; -fx-border-radius: 8; -fx-background-radius: 8;"));

        signupButton.setOnAction(e -> handleSignup(termsCheckBox));

        DropShadow shadow = new DropShadow();
        shadow.setColor(Color.web("#00000020"));
        shadow.setRadius(10);
        signupButton.setEffect(shadow);

        HBox loginBox = new HBox();
        loginBox.setAlignment(Pos.CENTER);
        loginBox.setSpacing(5);
        loginBox.setPadding(new Insets(30, 0, 0, 0));

        Label loginTextLabel = new Label("Already have an account?");
        loginTextLabel.setFont(Font.font("Segoe UI", 12));
        loginTextLabel.setTextFill(Color.web("#666666"));

        Hyperlink loginLink = new Hyperlink("Sign in");
        loginLink.setFont(Font.font("Segoe UI", FontWeight.BOLD, 12));
        loginLink.setStyle("-fx-text-fill: #27ae60; -fx-underline: false;");
        loginLink.setOnAction(e -> handleBackToLogin());

        loginBox.getChildren().addAll(loginTextLabel, loginLink);

        formContainer.getChildren().addAll(
                usernameLabel, usernameField,
                emailLabel, emailField,
                passwordLabel, passwordField,
                errorLabel, termsBox,
                signupButton, loginBox
        );

        panel.getChildren().addAll(welcomeLabel, subtextLabel, formContainer);
        VBox.setVgrow(formContainer, Priority.ALWAYS);

        return panel;
    }

    private String getTextFieldStyle() {
        return "-fx-padding: 12 15; -fx-border-color: #e0e0e0; -fx-border-width: 1; -fx-border-radius: 6; -fx-background-radius: 6; -fx-font-size: 14; -fx-text-fill: #333333; -fx-control-inner-background: #ffffff; -fx-focus-color: #27ae60; -fx-faint-focus-color: rgba(39,174,96,0.1);";
    }

    private void handleSignup(CheckBox termsCheckBox) {
        String username = usernameField.getText() == null ? "" : usernameField.getText().trim();
        String email = emailField.getText() == null ? "" : emailField.getText().trim();
        String password = passwordField.getText() == null ? "" : passwordField.getText().trim();

        errorLabel.setVisible(false);
        errorLabel.setManaged(false);

        // Validation
        if (username.isEmpty()) {
            showError("Please enter your username");
            return;
        }

        if (email.isEmpty()) {
            showError("Please enter your email");
            return;
        }

        if (password.isEmpty()) {
            showError("Please enter your password");
            return;
        }

        if (!termsCheckBox.isSelected()) {
            showError("Please accept the terms and conditions");
            return;
        }

        if (!AuthenticationManager.isValidUsername(username)) {
            showError("Username must be 3+ characters and contain only letters, numbers, and underscores");
            return;
        }

        if (!AuthenticationManager.isValidPassword(password)) {
            showError("Password must be at least 6 characters");
            return;
        }

        if (!isValidEmail(email)) {
            showError("Please enter a valid email address");
            return;
        }

        // Create user
        if (!AuthenticationManager.addUser(username, password, email, "", "User")) {
            showError("Username already exists. Please choose a different username");
            return;
        }

        signupButton.setDisable(true);
        signupButton.setText("Account Created...");

        // Fade out and return to login. Use Platform.runLater inside onFinished to avoid showAndWait during animation/layout processing.
        FadeTransition fadeOut = new FadeTransition(Duration.millis(500), stage.getScene().getRoot());
        fadeOut.setFromValue(1.0);
        fadeOut.setToValue(0.0);
        fadeOut.setOnFinished(e -> Platform.runLater(() -> {
            // show modal alert safely on next pulse
            showSuccessAlert(username);

            // After user closes alert, show login and close this stage
            LoginPage loginPage = new LoginPage();
            loginPage.show();
            stage.close();
        }));
        fadeOut.play();
    }

    private void showError(String message) {
        errorLabel.setText(message);
        errorLabel.setVisible(true);
        errorLabel.setManaged(true);

        FadeTransition fadeIn = new FadeTransition(Duration.millis(300), errorLabel);
        fadeIn.setFromValue(0.0);
        fadeIn.setToValue(1.0);
        fadeIn.play();
    }

    private void showSuccessAlert(String username) {
        Alert alert = new Alert(Alert.AlertType.INFORMATION);
        alert.setTitle("Account Created Successfully");
        alert.setHeaderText("Welcome " + username);
        alert.setContentText("Your account has been created successfully!\n\nYou can now login with your credentials.");
        alert.showAndWait();
    }

    private boolean isValidEmail(String email) {
        return email != null && email.matches("^[A-Za-z0-9+_.-]+@(.+)$");
    }

    private void handleBackToLogin() {
        LoginPage loginPage = new LoginPage();
        loginPage.show();
        if (stage != null) {
            stage.close();
        }
    }
}
