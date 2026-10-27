package ui;

import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;
import javafx.scene.paint.Color;
import javafx.scene.text.Font;
import javafx.scene.text.FontWeight;
import javafx.stage.Stage;
import utils.AuthenticationManager;

public class Dashboard {
    private Stage stage;
    private final String username;
    private BorderPane root;

    public Dashboard(String username) {
        this.username = username;
    }

    public void show() {
        stage = new Stage();
        stage.setTitle("Blood Bank Management System - Dashboard");
        stage.setWidth(1200);
        stage.setHeight(700);

        root = new BorderPane();
        root.setTop(createHeader());
        root.setLeft(createSidebar());
        root.setCenter(createMainContent());

        stage.setScene(new Scene(root));
        stage.show();
    }

    private HBox createHeader() {
        HBox header = new HBox(20);
        header.setPadding(new Insets(20));
        header.setStyle("-fx-background-color: #c41e3a;");
        header.setAlignment(Pos.CENTER_LEFT);

        Label titleLabel = new Label("Blood Bank Management System");
        titleLabel.setFont(Font.font("Segoe UI", FontWeight.BOLD, 22));
        titleLabel.setTextFill(Color.WHITE);

        HBox rightSection = new HBox(15);
        rightSection.setAlignment(Pos.CENTER_RIGHT);
        Label userLabel = new Label("Welcome, " + username + " (" + AuthenticationManager.getUserRole(username) + ")");
        userLabel.setFont(Font.font("Segoe UI", 13));
        userLabel.setTextFill(Color.web("#ffcccc"));

        Button logoutButton = new Button("Logout");
        logoutButton.setStyle("-fx-padding: 8 16; -fx-font-size: 12; -fx-background-color: rgba(255,255,255,0.2); -fx-text-fill: white; -fx-border-radius: 5; -fx-background-radius: 5;");
        logoutButton.setOnAction(e -> handleLogout());
        rightSection.getChildren().addAll(userLabel, logoutButton);

        header.getChildren().addAll(titleLabel, rightSection);
        HBox.setHgrow(rightSection, Priority.ALWAYS);
        return header;
    }

    private VBox createSidebar() {
        VBox sidebar = new VBox(10);
        sidebar.setPrefWidth(280);
        sidebar.setStyle("-fx-background-color: #f5f5f5; -fx-border-right: 1px solid #ddd;");
        sidebar.setPadding(new Insets(20));

        Label menuLabel = new Label("Menu");
        menuLabel.setFont(Font.font("Segoe UI", FontWeight.BOLD, 16));
        menuLabel.setTextFill(Color.web("#333333"));

        Button dashboard = createMenuButton("[Dashboard]", "#c41e3a");
        Button donors = createMenuButton("[Donor Mgmt]", "#7e57c2");
        Button inventory = createMenuButton("[Inventory]", "#3498db");
        Button requests = createMenuButton("[Requests]", "#f39c12");
        Button networkTree = createMenuButton("[Hospital Network & Directory]", "#27ae60");
        Button searchSort = createMenuButton("[Record Search & Sorting]", "#8e44ad");
        Button algoOpt = createMenuButton("[Emergency Logistics & Matching]", "#d35400");
        Button settings = createMenuButton("[Settings]", "#16a085");

        dashboard.setOnAction(e -> root.setCenter(createMainContent()));
        donors.setOnAction(e -> root.setCenter(new DonorManagementPage(username).createDashboardContent()));
        inventory.setOnAction(e -> root.setCenter(new InventoryPage(username).createDashboardContent()));
        requests.setOnAction(e -> root.setCenter(new RequestsPage(username).createDashboardContent()));
        networkTree.setOnAction(e -> root.setCenter(new NetworkHierarchyPage(username).createDashboardContent()));
        searchSort.setOnAction(e -> root.setCenter(new SearchSortPage(username).createDashboardContent()));
        algoOpt.setOnAction(e -> root.setCenter(new AlgorithmOptimizationPage(username).createDashboardContent()));
        settings.setOnAction(e -> root.setCenter(new SettingsPage(username).createDashboardContent()));

        sidebar.getChildren().addAll(menuLabel, dashboard, donors, inventory, requests, networkTree, searchSort, algoOpt);

        // Manage Users button only appears for Admins
        boolean isAdmin = AuthenticationManager.isAdmin(username);
        if (isAdmin) {
            Button manageUsers = createMenuButton("[Manage Users]", "#e74c3c");
            manageUsers.setOnAction(e -> root.setCenter(new ManageUsersPage(username).createDashboardContent()));
            sidebar.getChildren().add(manageUsers);
        }

        sidebar.getChildren().add(settings);
        return sidebar;
    }

    private Button createMenuButton(String text, String color) {
        Button button = new Button(text);
        button.setPrefWidth(Double.MAX_VALUE);
        button.setWrapText(true);
        button.setStyle("-fx-padding: 12; -fx-font-size: 13; -fx-background-color: " + color + "; -fx-text-fill: white; -fx-border-radius: 5; -fx-background-radius: 5;");
        return button;
    }

    private void showPlaceholder(String title) {
        VBox content = new VBox(12);
        content.setPadding(new Insets(40));
        content.setStyle("-fx-background-color: #ffffff;");
        Label titleLabel = new Label(title);
        titleLabel.setFont(Font.font("Segoe UI", FontWeight.BOLD, 28));
        titleLabel.setTextFill(Color.web("#333333"));
        Label messageLabel = new Label(title + " management will appear here.");
        messageLabel.setFont(Font.font("Segoe UI", 14));
        messageLabel.setTextFill(Color.web("#666666"));
        content.getChildren().addAll(titleLabel, messageLabel);
        root.setCenter(content);
    }

    private VBox createMainContent() {
        VBox content = new VBox(20);
        content.setPadding(new Insets(30));
        content.setStyle("-fx-background-color: #ffffff;");

        Label welcomeLabel = new Label("Dashboard");
        welcomeLabel.setFont(Font.font("Segoe UI", FontWeight.BOLD, 28));
        welcomeLabel.setTextFill(Color.web("#333333"));
        Label descLabel = new Label("Welcome to Blood Bank Management System. Real-time overview of users, donor management, and blood requests.");
        descLabel.setFont(Font.font("Segoe UI", 14));
        descLabel.setTextFill(Color.web("#666666"));
        descLabel.setWrapText(true);

        java.util.List<utils.DonationManager.DonationRecord> donors = utils.DonationManager.getDonationRecords();
        int totalDonors = donors.size();
        int totalMl = donors.stream().mapToInt(r -> r.totalAmountMl).sum();
        int pendingReqs = utils.BloodRequestQueue.getPendingCount();
        int totalReqs = utils.BloodRequestQueue.getAllRequests().size();
        
        java.util.List<utils.AuthenticationManager.User> allUsers = utils.AuthenticationManager.getAllUsers();
        int activeUsers = allUsers.size();
        long adminCount = allUsers.stream().filter(u -> "admin".equalsIgnoreCase(u.role) || "administrator".equalsIgnoreCase(u.role)).count();
        long regularUserCount = activeUsers - adminCount;

        HBox statsBox = new HBox(15);
        statsBox.setPadding(new Insets(10, 0, 10, 0));
        statsBox.getChildren().addAll(
                 createStatCard("Registered Donors", String.valueOf(totalDonors), "#e74c3c"),
                createStatCard("Total Blood Volume", totalMl + " ml (" + String.format("%.1f", totalMl / 350.0) + "u [1u=350ml])", "#3498db"),
                createStatCard("Pending Requests", pendingReqs + " / " + totalReqs, "#f39c12"),
                createStatCard("Active Users", activeUsers + " (" + adminCount + "a/" + regularUserCount + "u)", "#27ae60"));

        // Overview tables container
        HBox tablesBox = new HBox(20);
        tablesBox.setPadding(new Insets(10, 0, 0, 0));

        // Donor Management Section
        VBox donorBox = new VBox(10);
        donorBox.setStyle("-fx-background-color: #fafbfc; -fx-border-color: #e1e4e8; -fx-border-radius: 8; -fx-background-radius: 8; -fx-padding: 15;");
        Label donorTitle = new Label("Donor Management Overview (1 unit = 350 ml)");
        donorTitle.setFont(Font.font("Segoe UI", FontWeight.BOLD, 15));
        donorTitle.setTextFill(Color.web("#2c3e50"));
        donorBox.getChildren().add(donorTitle);

        for (utils.DonationManager.DonationRecord dr : donors) {
            Label row = new Label(dr.donorName + "  |  Blood: " + dr.bloodType + "  |  " + dr.totalAmountMl + " ml (" + String.format("%.1f", dr.totalAmountMl / 350.0) + " units, 1 unit = 350 ml)  (" + dr.donationCount + " donations)");
            row.setFont(Font.font("Segoe UI", 12));
            row.setTextFill(Color.web("#555555"));
            donorBox.getChildren().add(row);
        }
        HBox.setHgrow(donorBox, Priority.ALWAYS);

        // Blood Requests Section
        VBox reqBox = new VBox(10);
        reqBox.setStyle("-fx-background-color: #fafbfc; -fx-border-color: #e1e4e8; -fx-border-radius: 8; -fx-background-radius: 8; -fx-padding: 15;");
        Label reqTitle = new Label("Blood Requests Overview (1 unit = 350 ml)");
        reqTitle.setFont(Font.font("Segoe UI", FontWeight.BOLD, 15));
        reqTitle.setTextFill(Color.web("#2c3e50"));
        reqBox.getChildren().add(reqTitle);

        for (utils.BloodRequestQueue.BloodRequest br : utils.BloodRequestQueue.getAllRequests()) {
            Label row = new Label(br.requestId + "  |  " + br.recipientName + " (" + br.bloodType + ", " + br.amountMl + " ml / " + String.format("%.1f", br.amountMl / 350.0) + " units, 1 unit = 350 ml) - " + br.status);
            row.setFont(Font.font("Segoe UI", 12));
            row.setTextFill(Color.web("#555555"));
            reqBox.getChildren().add(row);
        }
        HBox.setHgrow(reqBox, Priority.ALWAYS);

        tablesBox.getChildren().addAll(donorBox, reqBox);

        content.getChildren().addAll(welcomeLabel, descLabel, statsBox, tablesBox);
        return content;
    }

    private VBox createStatCard(String title, String value, String color) {
        VBox card = new VBox(10);
        card.setPrefWidth(200);
        card.setPadding(new Insets(20));
        card.setStyle("-fx-background-color: " + color + "; -fx-border-radius: 10; -fx-background-radius: 10;");
        Label titleLabel = new Label(title);
        titleLabel.setFont(Font.font("Segoe UI", 12));
        titleLabel.setTextFill(Color.web("#ffffff99"));
        Label valueLabel = new Label(value);
        valueLabel.setFont(Font.font("Segoe UI", FontWeight.BOLD, 32));
        valueLabel.setTextFill(Color.WHITE);
        card.getChildren().addAll(titleLabel, valueLabel);
        return card;
    }

    private void handleLogout() {
        new LoginPage().show();
        stage.close();
    }
}
