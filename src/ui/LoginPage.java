package ui;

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

public class LoginPage {
    private Stage stage;
    private TextField usernameField;
    private PasswordField passwordField;
    private Label errorLabel;
    private Button loginButton;

    public void show() {
        stage = new Stage();
        stage.setTitle("Blood Bank Management System");
        stage.setWidth(1400);
        stage.setHeight(750);
        stage.setResizable(false);

        // Create root container
        HBox root = new HBox();
        root.setStyle("-fx-background-color: #f5f5f5;");

        // Left side - Information panel
        VBox leftPanel = createLeftPanel();
        leftPanel.setStyle("-fx-background-color: #c41e3a;");
        DropShadow gradient = new DropShadow();
        gradient.setColor(Color.web("#a01729"));
        leftPanel.setStyle("-fx-background-color: #c41e3a;");
        leftPanel.setPrefWidth(500);

        // Right side - Login form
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

        // Logo/Icon
        Label iconLabel = new Label("🩸");
        iconLabel.setStyle("-fx-font-size: 80px;");
        iconLabel.setTextFill(Color.WHITE);

        // Title
        Label titleLabel = new Label("Blood Bank");
        titleLabel.setFont(Font.font("Segoe UI", FontWeight.BOLD, 42));
        titleLabel.setTextFill(Color.WHITE);

        // Subtitle
        Label subtitleLabel = new Label("Management System");
        subtitleLabel.setFont(Font.font("Segoe UI", FontWeight.LIGHT, 20));
        subtitleLabel.setTextFill(Color.web("#ffcccc"));

        // Description
        Label descriptionLabel = new Label("Welcome to our comprehensive\nblood bank management platform.\n\nEfficiently manage donors, inventory,\nand patient requests with ease.");
        descriptionLabel.setFont(Font.font("Segoe UI", 14));
        descriptionLabel.setTextFill(Color.web("#ffffff"));
        descriptionLabel.setWrapText(true);
        descriptionLabel.setLineSpacing(8);

        // Benefits section
        VBox benefitsBox = new VBox();
        benefitsBox.setSpacing(15);
        benefitsBox.setPadding(new Insets(30, 0, 0, 0));
        benefitsBox.setStyle("-fx-border-color: rgba(255,255,255,0.3); -fx-border-width: 2 0 0 0;");

        String[] benefits = {
                "✓ Secure Donor Management",
                "✓ Real-time Inventory Tracking",
                "✓ Request Processing System"
        };

        for (String benefit : benefits) {
            Label benefitLabel = new Label(benefit);
            benefitLabel.setFont(Font.font("Segoe UI", 13));
            benefitLabel.setTextFill(Color.web("#ffcccc"));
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

        // Welcome text
        Label welcomeLabel = new Label("Welcome Back");
        welcomeLabel.setFont(Font.font("Segoe UI", FontWeight.BOLD, 32));
        welcomeLabel.setTextFill(Color.web("#333333"));

        Label subtextLabel = new Label("Sign in to your account");
        subtextLabel.setFont(Font.font("Segoe UI", 14));
        subtextLabel.setTextFill(Color.web("#777777"));

        // Form Container
        VBox formContainer = new VBox();
        formContainer.setSpacing(15);
        formContainer.setPadding(new Insets(40, 0, 0, 0));

        // Username field
        Label usernameLabel = new Label("Username");
        usernameLabel.setFont(Font.font("Segoe UI", FontWeight.BOLD, 12));
        usernameLabel.setTextFill(Color.web("#555555"));

        usernameField = new TextField();
        usernameField.setPromptText("Enter your username");
        usernameField.setStyle(getTextFieldStyle());
        usernameField.setPrefHeight(45);
        usernameField.setFont(Font.font("Segoe UI", 14));

        // Password field
        Label passwordLabel = new Label("Password");
        passwordLabel.setFont(Font.font("Segoe UI", FontWeight.BOLD, 12));
        passwordLabel.setTextFill(Color.web("#555555"));

        passwordField = new PasswordField();
        passwordField.setPromptText("Enter your password");
        passwordField.setStyle(getTextFieldStyle());
        passwordField.setPrefHeight(45);
        passwordField.setFont(Font.font("Segoe UI", 14));

        // Error label
        errorLabel = new Label();
        errorLabel.setFont(Font.font("Segoe UI", 12));
        errorLabel.setTextFill(Color.web("#c41e3a"));
        errorLabel.setWrapText(true);
        errorLabel.setManaged(false);
        errorLabel.setVisible(false);

        // Remember me & Forgot password
        HBox optionsBox = new HBox();
        optionsBox.setSpacing(15);
        optionsBox.setAlignment(Pos.CENTER_LEFT);

        CheckBox rememberMeCheckBox = new CheckBox("Remember me");
        rememberMeCheckBox.setFont(Font.font("Segoe UI", 12));
        rememberMeCheckBox.setTextFill(Color.web("#666666"));
        rememberMeCheckBox.setStyle("-fx-text-fill: #666666;");

        Hyperlink forgotPasswordLink = new Hyperlink("Forgot password?");
        forgotPasswordLink.setFont(Font.font("Segoe UI", 12));
        forgotPasswordLink.setStyle("-fx-text-fill: #c41e3a; -fx-underline: false;");
        forgotPasswordLink.setOnAction(e -> handleForgotPassword());

        optionsBox.getChildren().addAll(rememberMeCheckBox, forgotPasswordLink);
        HBox.setHgrow(rememberMeCheckBox, Priority.ALWAYS);

        // Login button
        loginButton = new Button("Sign In");
        loginButton.setPrefWidth(Double.MAX_VALUE);
        loginButton.setPrefHeight(50);
        loginButton.setFont(Font.font("Segoe UI", FontWeight.BOLD, 14));
        loginButton.setStyle("-fx-background-color: #c41e3a; " +
                "-fx-text-fill: white; " +
                "-fx-cursor: hand; " +
                "-fx-border-radius: 8; " +
                "-fx-background-radius: 8;");

        loginButton.setOnMouseEntered(e -> loginButton.setStyle(
                "-fx-background-color: #a01729; " +
                        "-fx-text-fill: white; " +
                        "-fx-cursor: hand; " +
                        "-fx-border-radius: 8; " +
                        "-fx-background-radius: 8;"));
        loginButton.setOnMouseExited(e -> loginButton.setStyle(
                "-fx-background-color: #c41e3a; " +
                        "-fx-text-fill: white; " +
                        "-fx-cursor: hand; " +
                        "-fx-border-radius: 8; " +
                        "-fx-background-radius: 8;"));

        loginButton.setOnAction(e -> handleLogin());

        // Add shadow effect
        DropShadow shadow = new DropShadow();
        shadow.setColor(Color.web("#00000020"));
        shadow.setRadius(10);
        loginButton.setEffect(shadow);

        // Sign up section
        HBox signupBox = new HBox();
        signupBox.setAlignment(Pos.CENTER);
        signupBox.setSpacing(5);
        signupBox.setPadding(new Insets(30, 0, 0, 0));

        Label signupTextLabel = new Label("Don't have an account?");
        signupTextLabel.setFont(Font.font("Segoe UI", 12));
        signupTextLabel.setTextFill(Color.web("#666666"));

        Hyperlink signupLink = new Hyperlink("Sign up");
        signupLink.setFont(Font.font("Segoe UI", FontWeight.BOLD, 12));
        signupLink.setStyle("-fx-text-fill: #c41e3a; -fx-underline: false;");
        signupLink.setOnAction(e -> handleSignup());

        signupBox.getChildren().addAll(signupTextLabel, signupLink);

        formContainer.getChildren().addAll(
                usernameLabel,
                usernameField,
                passwordLabel,
                passwordField,
                errorLabel,
                optionsBox,
                loginButton,
                signupBox
        );

        panel.getChildren().addAll(welcomeLabel, subtextLabel, formContainer);
        VBox.setVgrow(formContainer, Priority.ALWAYS);

        return panel;
    }

    private String getTextFieldStyle() {
        return "-fx-padding: 12 15; " +
                "-fx-border-color: #e0e0e0; " +
                "-fx-border-width: 1; " +
                "-fx-border-radius: 6; " +
                "-fx-background-radius: 6; " +
                "-fx-font-size: 14; " +
                "-fx-text-fill: #333333; " +
                "-fx-control-inner-background: #ffffff; " +
                "-fx-focus-color: #c41e3a; " +
                "-fx-faint-focus-color: rgba(196, 30, 58, 0.1);";
    }

    private void handleLogin() {
        String username = usernameField.getText().trim();
        String password = passwordField.getText().trim();

        errorLabel.setVisible(false);

        // Validation
        if (username.isEmpty()) {
            showError("Please enter your username");
            return;
        }

        if (password.isEmpty()) {
            showError("Please enter your password");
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

        // Authenticate user
        if (!AuthenticationManager.authenticate(username, password)) {
            showError("Invalid username or password");
            return;
        }

        Dashboard dashboard = new Dashboard(username);
        dashboard.show();
        stage.close();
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

    private void handleForgotPassword() {
        Alert alert = new Alert(Alert.AlertType.INFORMATION);
        alert.setTitle("Password Recovery");
        alert.setHeaderText("Reset Your Password");
        alert.setContentText("A password reset link has been sent to your registered email address.");
        alert.showAndWait();
    }

    private void handleSignup() {
        stage.close();
        SignupPage signupPage = new SignupPage();
        signupPage.show();
    }
}
