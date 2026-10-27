package ui;

import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.*;
import javafx.scene.layout.*;
import javafx.scene.paint.Color;
import javafx.scene.text.Font;
import javafx.scene.text.FontWeight;
import utils.AuthenticationManager;
import utils.DonationManager;
import utils.InventoryManager;

import java.util.List;

public class InventoryPage {
    private final String username;
    private final boolean isAdmin;

    private Label totalStockCardValue;
    private Label criticalCardValue;
    private Label totalCollectedCardValue;
    private Label totalDispatchedCardValue;

    private FlowPane cardsContainer;
    private VBox tableContainer;
    private Label messageLabel;
    private ComboBox<String> filterTypeCombo;
    private ComboBox<String> filterStatusCombo;

    public InventoryPage(String username) {
        this.username = username == null ? "User" : username;
        this.isAdmin = AuthenticationManager.isAdmin(this.username);
    }

    public VBox createDashboardContent() {
        VBox content = new VBox(18);
        content.setPadding(new Insets(30));
        content.setStyle("-fx-background-color: #ffffff;");

        // Header Title & Description
        Label title = new Label("Blood Bank Inventory & Stock Management");
        title.setFont(Font.font("Segoe UI", FontWeight.BOLD, 28));
        title.setTextFill(Color.web("#333333"));

        Label description = new Label(
                "Real-time inventory levels, critical blood stock alerts, blood compatibility matrix, and stock management. (Standard Clinical Conversion: 1 Unit = 350 ml)"
        );
        description.setFont(Font.font("Segoe UI", 14));
        description.setTextFill(Color.web("#666666"));

        messageLabel = new Label();
        messageLabel.setFont(Font.font("Segoe UI", FontWeight.BOLD, 13));

        // KPI Summary Stats Bar
        HBox kpiBox = createKpiStatsBar();

        // Action Toolbar
        HBox toolbar = createToolbar();

        // Main Tab Pane (Grid View, Detailed Table, Compatibility Chart)
        TabPane tabPane = new TabPane();
        tabPane.setTabClosingPolicy(TabPane.TabClosingPolicy.UNAVAILABLE);
        VBox.setVgrow(tabPane, Priority.ALWAYS);

        Tab gridTab = new Tab("Stock Cards Grid", createCardsGridView());
        Tab tableTab = new Tab("Detailed Inventory Table", createTableView());
        Tab compatibilityTab = new Tab("Compatibility Matrix & Guide", createCompatibilityView());

        tabPane.getTabs().addAll(gridTab, tableTab, compatibilityTab);

        content.getChildren().addAll(title, description, messageLabel, kpiBox, toolbar, tabPane);

        refreshInventory();
        return content;
    }

    private HBox createKpiStatsBar() {
        HBox box = new HBox(15);
        box.setPadding(new Insets(5, 0, 10, 0));

        VBox totalStockCard = createStatCard("Total Available Stock", "0 ml", "#3498db");
        totalStockCardValue = (Label) totalStockCard.getChildren().get(1);

        VBox criticalCard = createStatCard("Critical / Low Groups", "0 groups", "#e74c3c");
        criticalCardValue = (Label) criticalCard.getChildren().get(1);

        VBox collectedCard = createStatCard("Total Collected", "0 ml", "#27ae60");
        totalCollectedCardValue = (Label) collectedCard.getChildren().get(1);

        VBox dispatchedCard = createStatCard("Total Dispatched", "0 ml", "#8e44ad");
        totalDispatchedCardValue = (Label) dispatchedCard.getChildren().get(1);

        box.getChildren().addAll(totalStockCard, criticalCard, collectedCard, dispatchedCard);
        return box;
    }

    private VBox createStatCard(String title, String value, String color) {
        VBox card = new VBox(8);
        card.setPrefWidth(240);
        card.setPadding(new Insets(15, 20, 15, 20));
        card.setStyle("-fx-background-color: " + color + "; -fx-border-radius: 8; -fx-background-radius: 8;");

        Label titleLabel = new Label(title);
        titleLabel.setFont(Font.font("Segoe UI", 12));
        titleLabel.setTextFill(Color.web("#ffffffcc"));

        Label valueLabel = new Label(value);
        valueLabel.setFont(Font.font("Segoe UI", FontWeight.BOLD, 22));
        valueLabel.setTextFill(Color.WHITE);

        card.getChildren().addAll(titleLabel, valueLabel);
        HBox.setHgrow(card, Priority.ALWAYS);
        return card;
    }

    private HBox createToolbar() {
        HBox toolbar = new HBox(12);
        toolbar.setAlignment(Pos.CENTER_LEFT);
        toolbar.setPadding(new Insets(5, 0, 5, 0));

        Label filterLabel = new Label("Filter:");
        filterLabel.setFont(Font.font("Segoe UI", FontWeight.BOLD, 13));
        filterLabel.setTextFill(Color.web("#555555"));

        filterTypeCombo = new ComboBox<>();
        filterTypeCombo.getItems().add("All Blood Types");
        filterTypeCombo.getItems().addAll(InventoryManager.ALL_BLOOD_TYPES);
        filterTypeCombo.setValue("All Blood Types");
        filterTypeCombo.setOnAction(e -> filterInventoryViews());

        filterStatusCombo = new ComboBox<>();
        filterStatusCombo.getItems().addAll("All Statuses", "CRITICAL", "LOW", "MODERATE", "SUFFICIENT");
        filterStatusCombo.setValue("All Statuses");
        filterStatusCombo.setOnAction(e -> filterInventoryViews());

        Button addStockBtn = new Button("+ Record Blood Stock Entry");
        addStockBtn.setStyle("-fx-background-color: #27ae60; -fx-text-fill: white; -fx-font-weight: bold; -fx-padding: 8 16; -fx-cursor: hand; -fx-background-radius: 5;");
        addStockBtn.setOnAction(e -> showAddStockDialog());

        Button compatibilityBtn = new Button("Compatibility Checker");
        compatibilityBtn.setStyle("-fx-background-color: #3498db; -fx-text-fill: white; -fx-font-weight: bold; -fx-padding: 8 14; -fx-cursor: hand; -fx-background-radius: 5;");
        compatibilityBtn.setOnAction(e -> showCompatibilityCheckerDialog());

        Button refreshBtn = new Button("Refresh");
        refreshBtn.setStyle("-fx-background-color: #7f8c8d; -fx-text-fill: white; -fx-padding: 8 14; -fx-cursor: hand; -fx-background-radius: 5;");
        refreshBtn.setOnAction(e -> refreshInventory());

        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);

        toolbar.getChildren().addAll(filterLabel, filterTypeCombo, filterStatusCombo, addStockBtn, compatibilityBtn, refreshBtn);
        return toolbar;
    }

    private ScrollPane createCardsGridView() {
        cardsContainer = new FlowPane();
        cardsContainer.setHgap(16);
        cardsContainer.setVgap(16);
        cardsContainer.setPadding(new Insets(15));
        cardsContainer.setAlignment(Pos.TOP_LEFT);

        ScrollPane scrollPane = new ScrollPane(cardsContainer);
        scrollPane.setFitToWidth(true);
        scrollPane.setStyle("-fx-background-color: transparent; -fx-background: transparent; -fx-border-color: #e0e0e0; -fx-border-radius: 6;");
        scrollPane.setPrefHeight(450);
        return scrollPane;
    }

    private ScrollPane createTableView() {
        tableContainer = new VBox(10);
        tableContainer.setPadding(new Insets(15));

        ScrollPane scrollPane = new ScrollPane(tableContainer);
        scrollPane.setFitToWidth(true);
        scrollPane.setStyle("-fx-background-color: transparent; -fx-background: transparent; -fx-border-color: #e0e0e0; -fx-border-radius: 6;");
        scrollPane.setPrefHeight(450);
        return scrollPane;
    }

    private ScrollPane createCompatibilityView() {
        VBox container = new VBox(20);
        container.setPadding(new Insets(20));

        Label sectionTitle = new Label("Blood Transfusion Compatibility Reference");
        sectionTitle.setFont(Font.font("Segoe UI", FontWeight.BOLD, 18));
        sectionTitle.setTextFill(Color.web("#2c3e50"));

        Label explanation = new Label(
                "Universal Donor: O Negative (O-) can donate red blood cells to anyone.\n" +
                "Universal Recipient: AB Positive (AB+) can receive red blood cells from any blood type."
        );
        explanation.setFont(Font.font("Segoe UI", 13));
        explanation.setTextFill(Color.web("#555555"));
        explanation.setStyle("-fx-background-color: #ebf5fb; -fx-padding: 12; -fx-border-color: #3498db; -fx-border-radius: 6; -fx-background-radius: 6;");

        GridPane matrix = new GridPane();
        matrix.setHgap(12);
        matrix.setVgap(10);
        matrix.setPadding(new Insets(15));
        matrix.setStyle("-fx-background-color: #fafbfc; -fx-border-color: #d1d5da; -fx-border-radius: 8; -fx-background-radius: 8;");

        // Header Row
        Label h1 = new Label("Blood Type");
        h1.setFont(Font.font("Segoe UI", FontWeight.BOLD, 14));
        h1.setPrefWidth(100);

        Label h2 = new Label("Can Give Blood To (Recipients)");
        h2.setFont(Font.font("Segoe UI", FontWeight.BOLD, 14));
        h2.setPrefWidth(280);

        Label h3 = new Label("Can Receive Blood From (Donors)");
        h3.setFont(Font.font("Segoe UI", FontWeight.BOLD, 14));
        h3.setPrefWidth(320);

        Label h4 = new Label("Classification");
        h4.setFont(Font.font("Segoe UI", FontWeight.BOLD, 14));
        h4.setPrefWidth(160);

        matrix.addRow(0, h1, h2, h3, h4);

        int rowIdx = 1;
        for (String bt : InventoryManager.ALL_BLOOD_TYPES) {
            Label typeLbl = new Label(bt);
            typeLbl.setFont(Font.font("Segoe UI", FontWeight.BOLD, 14));
            typeLbl.setTextFill(Color.web("#c0392b"));

            Label giveLbl = new Label(String.join(", ", InventoryManager.getCompatibleRecipients(bt)));
            giveLbl.setFont(Font.font("Segoe UI", 13));
            giveLbl.setWrapText(true);

            Label receiveLbl = new Label(String.join(", ", InventoryManager.getCompatibleDonors(bt)));
            receiveLbl.setFont(Font.font("Segoe UI", 13));
            receiveLbl.setWrapText(true);

            String classification = "";
            String badgeStyle = "-fx-padding: 3 8; -fx-font-size: 11; -fx-font-weight: bold; -fx-border-radius: 4; -fx-background-radius: 4; ";
            if ("O-".equals(bt)) {
                classification = "Universal Donor";
                badgeStyle += "-fx-background-color: #27ae60; -fx-text-fill: white;";
            } else if ("AB+".equals(bt)) {
                classification = "Universal Recipient";
                badgeStyle += "-fx-background-color: #2980b9; -fx-text-fill: white;";
            } else {
                classification = "Standard Group";
                badgeStyle += "-fx-background-color: #e0e0e0; -fx-text-fill: #333333;";
            }
            Label classBadge = new Label(classification);
            classBadge.setStyle(badgeStyle);

            matrix.addRow(rowIdx++, typeLbl, giveLbl, receiveLbl, classBadge);
        }

        container.getChildren().addAll(sectionTitle, explanation, matrix);

        ScrollPane scrollPane = new ScrollPane(container);
        scrollPane.setFitToWidth(true);
        scrollPane.setStyle("-fx-background-color: transparent; -fx-background: transparent; -fx-border-color: #e0e0e0; -fx-border-radius: 6;");
        return scrollPane;
    }

    public void refreshInventory() {
        List<InventoryManager.BloodGroupStock> stocks = InventoryManager.getInventorySummary();

        // Update KPIs
        int totalMl = InventoryManager.getTotalStockMl();
        double totalUnits = (double) totalMl / InventoryManager.ML_PER_UNIT;
        totalStockCardValue.setText(String.format("%,d ml (%.1f Units [1u = 350ml])", totalMl, totalUnits));

        int criticalCount = InventoryManager.getCriticalCount();
        criticalCardValue.setText(criticalCount + " of " + InventoryManager.ALL_BLOOD_TYPES.length + " Groups");

        int totalCollected = InventoryManager.getTotalCollectedMl();
        totalCollectedCardValue.setText(String.format("%,d ml (%.1f Units)", totalCollected, (double) totalCollected / InventoryManager.ML_PER_UNIT));

        int totalDispatched = InventoryManager.getTotalDispatchedMl();
        totalDispatchedCardValue.setText(String.format("%,d ml (%.1f Units)", totalDispatched, (double) totalDispatched / InventoryManager.ML_PER_UNIT));

        filterInventoryViews();
    }

    private void filterInventoryViews() {
        String selectedType = filterTypeCombo != null ? filterTypeCombo.getValue() : "All Blood Types";
        String selectedStatus = filterStatusCombo != null ? filterStatusCombo.getValue() : "All Statuses";

        List<InventoryManager.BloodGroupStock> stocks = InventoryManager.getInventorySummary();

        // Update Cards Grid
        cardsContainer.getChildren().clear();
        for (InventoryManager.BloodGroupStock stock : stocks) {
            if (matchesFilter(stock, selectedType, selectedStatus)) {
                cardsContainer.getChildren().add(createStockCard(stock));
            }
        }

        if (cardsContainer.getChildren().isEmpty()) {
            Label noCards = new Label("No blood groups match the current filter criteria.");
            noCards.setFont(Font.font("Segoe UI", 14));
            noCards.setTextFill(Color.web("#888888"));
            cardsContainer.getChildren().add(noCards);
        }

        // Update Detailed Table View
        tableContainer.getChildren().clear();

        // Table Header
        HBox headerRow = new HBox(15);
        headerRow.setPadding(new Insets(10, 15, 10, 15));
        headerRow.setStyle("-fx-background-color: #2c3e50; -fx-border-radius: 6; -fx-background-radius: 6;");
        headerRow.setAlignment(Pos.CENTER_LEFT);

        Label hType = createTableHeadLabel("Blood Group", 100);
        Label hStock = createTableHeadLabel("Current Stock", 130);
        Label hUnits = createTableHeadLabel("Units (1u = 350ml)", 140);
        Label hCollected = createTableHeadLabel("Total Collected", 130);
        Label hDispatched = createTableHeadLabel("Dispatched", 120);
        Label hPending = createTableHeadLabel("Pending Req", 110);
        Label hStatus = createTableHeadLabel("Status", 120);
        Label hAction = createTableHeadLabel("Quick Actions", 140);

        headerRow.getChildren().addAll(hType, hStock, hUnits, hCollected, hDispatched, hPending, hStatus, hAction);
        tableContainer.getChildren().add(headerRow);

        int count = 0;
        for (InventoryManager.BloodGroupStock stock : stocks) {
            if (matchesFilter(stock, selectedType, selectedStatus)) {
                count++;
                HBox row = createTableRow(stock, count % 2 == 0);
                tableContainer.getChildren().add(row);
            }
        }

        if (count == 0) {
            Label noRows = new Label("No matching inventory records found.");
            noRows.setFont(Font.font("Segoe UI", 14));
            noRows.setTextFill(Color.web("#888888"));
            tableContainer.getChildren().add(noRows);
        }
    }

    private boolean matchesFilter(InventoryManager.BloodGroupStock stock, String filterType, String filterStatus) {
        if (filterType != null && !filterType.equals("All Blood Types") && !stock.bloodType.equalsIgnoreCase(filterType)) {
            return false;
        }
        if (filterStatus != null && !filterStatus.equals("All Statuses") && !stock.status.equalsIgnoreCase(filterStatus)) {
            return false;
        }
        return true;
    }

    private VBox createStockCard(InventoryManager.BloodGroupStock stock) {
        VBox card = new VBox(12);
        card.setPrefWidth(260);
        card.setPadding(new Insets(18));
        card.setStyle("-fx-background-color: #ffffff; -fx-border-color: #e1e4e8; -fx-border-width: 1.5; -fx-border-radius: 10; -fx-background-radius: 10; -fx-effect: dropshadow(three-pass-box, rgba(0,0,0,0.04), 8, 0, 0, 2);");

        // Top Row: Badge & Status Pill
        HBox topRow = new HBox();
        topRow.setAlignment(Pos.CENTER_LEFT);

        Label bloodBadge = new Label(stock.bloodType);
        bloodBadge.setFont(Font.font("Segoe UI", FontWeight.BOLD, 22));
        bloodBadge.setTextFill(Color.web("#c0392b"));
        bloodBadge.setStyle("-fx-background-color: #fcebe6; -fx-padding: 4 12; -fx-border-radius: 6; -fx-background-radius: 6;");

        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);

        Label statusPill = new Label(stock.status);
        statusPill.setFont(Font.font("Segoe UI", FontWeight.BOLD, 11));
        statusPill.setStyle(getStatusBadgeStyle(stock.status));

        topRow.getChildren().addAll(bloodBadge, spacer, statusPill);

        // Stock Quantity Display
        VBox stockInfo = new VBox(3);
        Label volumeLabel = new Label(String.format("%,d ml", stock.currentStockMl));
        volumeLabel.setFont(Font.font("Segoe UI", FontWeight.BOLD, 20));
        volumeLabel.setTextFill(Color.web("#2c3e50"));

        Label unitsLabel = new Label(String.format("%.1f Units (1 unit = %d ml)", stock.getUnitsAvailable(), InventoryManager.ML_PER_UNIT));
        unitsLabel.setFont(Font.font("Segoe UI", 12));
        unitsLabel.setTextFill(Color.web("#7f8c8d"));

        stockInfo.getChildren().addAll(volumeLabel, unitsLabel);

        // Progress Bar
        ProgressBar progressBar = new ProgressBar(stock.getStockPercentage());
        progressBar.setPrefWidth(Double.MAX_VALUE);
        progressBar.setStyle(getProgressBarStyle(stock.status));

        // Details / Sub-metrics
        GridPane detailsGrid = new GridPane();
        detailsGrid.setHgap(8);
        detailsGrid.setVgap(4);

        Label colLbl = new Label("Collected: " + stock.totalCollectedMl + " ml");
        colLbl.setFont(Font.font("Segoe UI", 11));
        colLbl.setTextFill(Color.web("#555555"));

        Label dispLbl = new Label("Dispatched: " + stock.totalDispatchedMl + " ml");
        dispLbl.setFont(Font.font("Segoe UI", 11));
        dispLbl.setTextFill(Color.web("#555555"));

        Label donorLbl = new Label("Donors: " + stock.donorCount);
        donorLbl.setFont(Font.font("Segoe UI", 11));
        donorLbl.setTextFill(Color.web("#555555"));

        Label pendLbl = new Label("Pending: " + stock.pendingRequestsMl + " ml");
        pendLbl.setFont(Font.font("Segoe UI", 11));
        pendLbl.setTextFill(Color.web("#e67e22"));

        detailsGrid.addRow(0, colLbl, dispLbl);
        detailsGrid.addRow(1, donorLbl, pendLbl);

        // Compatibility Summary
        Label compatLbl = new Label("Give to: " + String.join(", ", stock.canDonateTo));
        compatLbl.setFont(Font.font("Segoe UI", 11));
        compatLbl.setTextFill(Color.web("#7f8c8d"));
        compatLbl.setWrapText(true);

        // Card Action Button
        Button addBtn = new Button("+ Add " + stock.bloodType + " Stock");
        addBtn.setPrefWidth(Double.MAX_VALUE);
        addBtn.setStyle("-fx-background-color: #f4f6f7; -fx-text-fill: #2c3e50; -fx-font-weight: bold; -fx-border-color: #bdc3c7; -fx-border-radius: 4; -fx-background-radius: 4; -fx-cursor: hand;");
        addBtn.setOnAction(e -> showAddStockDialogForType(stock.bloodType));

        card.getChildren().addAll(topRow, stockInfo, progressBar, detailsGrid, compatLbl, addBtn);
        return card;
    }

    private HBox createTableRow(InventoryManager.BloodGroupStock stock, boolean isEven) {
        HBox row = new HBox(15);
        row.setPadding(new Insets(10, 15, 10, 15));
        String bgColor = isEven ? "#fafafa" : "#ffffff";
        row.setStyle("-fx-background-color: " + bgColor + "; -fx-border-color: #eeeeee; -fx-border-width: 0 0 1 0;");
        row.setAlignment(Pos.CENTER_LEFT);

        Label typeLbl = new Label(stock.bloodType);
        typeLbl.setFont(Font.font("Segoe UI", FontWeight.BOLD, 14));
        typeLbl.setTextFill(Color.web("#c0392b"));
        typeLbl.setPrefWidth(100);

        Label stockLbl = new Label(String.format("%,d ml", stock.currentStockMl));
        stockLbl.setFont(Font.font("Segoe UI", FontWeight.BOLD, 13));
        stockLbl.setPrefWidth(130);

        Label unitsLbl = new Label(String.format("%.1f Units (1u=350ml)", stock.getUnitsAvailable()));
        unitsLbl.setFont(Font.font("Segoe UI", 12));
        unitsLbl.setPrefWidth(140);

        Label colLbl = new Label(String.format("%,d ml", stock.totalCollectedMl));
        colLbl.setFont(Font.font("Segoe UI", 13));
        colLbl.setPrefWidth(130);

        Label dispLbl = new Label(String.format("%,d ml", stock.totalDispatchedMl));
        dispLbl.setFont(Font.font("Segoe UI", 13));
        dispLbl.setPrefWidth(120);

        Label pendLbl = new Label(String.format("%,d ml", stock.pendingRequestsMl));
        pendLbl.setFont(Font.font("Segoe UI", 13));
        pendLbl.setPrefWidth(110);

        Label statusBadge = new Label(stock.status);
        statusBadge.setStyle(getStatusBadgeStyle(stock.status));
        statusBadge.setPrefWidth(130);

        Button actionBtn = new Button("+ Add Stock");
        actionBtn.setStyle("-fx-background-color: #27ae60; -fx-text-fill: white; -fx-font-size: 11; -fx-padding: 4 10; -fx-cursor: hand; -fx-background-radius: 4;");
        actionBtn.setOnAction(e -> showAddStockDialogForType(stock.bloodType));
        actionBtn.setPrefWidth(150);

        row.getChildren().addAll(typeLbl, stockLbl, unitsLbl, colLbl, dispLbl, pendLbl, statusBadge, actionBtn);
        return row;
    }

    private Label createTableHeadLabel(String text, double width) {
        Label lbl = new Label(text);
        lbl.setFont(Font.font("Segoe UI", FontWeight.BOLD, 12));
        lbl.setTextFill(Color.WHITE);
        lbl.setPrefWidth(width);
        return lbl;
    }

    private String getStatusBadgeStyle(String status) {
        String base = "-fx-padding: 4 10; -fx-font-size: 11; -fx-font-weight: bold; -fx-border-radius: 4; -fx-background-radius: 4; ";
        if ("CRITICAL".equalsIgnoreCase(status)) {
            return base + "-fx-background-color: #fde8e8; -fx-text-fill: #e74c3c; -fx-border-color: #e74c3c;";
        } else if ("LOW".equalsIgnoreCase(status)) {
            return base + "-fx-background-color: #fef5e7; -fx-text-fill: #f39c12; -fx-border-color: #f39c12;";
        } else if ("MODERATE".equalsIgnoreCase(status)) {
            return base + "-fx-background-color: #ebf5fb; -fx-text-fill: #3498db; -fx-border-color: #3498db;";
        } else {
            return base + "-fx-background-color: #eafaf1; -fx-text-fill: #27ae60; -fx-border-color: #27ae60;";
        }
    }

    private String getProgressBarStyle(String status) {
        if ("CRITICAL".equalsIgnoreCase(status)) {
            return "-fx-accent: #e74c3c;";
        } else if ("LOW".equalsIgnoreCase(status)) {
            return "-fx-accent: #f39c12;";
        } else if ("MODERATE".equalsIgnoreCase(status)) {
            return "-fx-accent: #3498db;";
        } else {
            return "-fx-accent: #27ae60;";
        }
    }

    private void showAddStockDialog() {
        showAddStockDialogForType("O+");
    }

    private void showAddStockDialogForType(String preselectedType) {
        Dialog<Boolean> dialog = new Dialog<>();
        dialog.setTitle("Record Blood Stock Entry");
        dialog.setHeaderText("Add blood units / volume to inventory (1 unit = 350 ml)");

        ButtonType saveButtonType = new ButtonType("Add to Stock", ButtonBar.ButtonData.OK_DONE);
        dialog.getDialogPane().getButtonTypes().addAll(saveButtonType, ButtonType.CANCEL);

        GridPane grid = new GridPane();
        grid.setHgap(10);
        grid.setVgap(10);
        grid.setPadding(new Insets(20, 150, 10, 10));

        TextField donorField = new TextField(isAdmin ? "" : username);
        donorField.setPromptText("Donor or Supplier Name");

        ComboBox<String> typeBox = new ComboBox<>();
        typeBox.getItems().addAll(InventoryManager.ALL_BLOOD_TYPES);
        typeBox.setValue(preselectedType != null ? preselectedType : "O+");

        TextField amountField = new TextField("350");
        amountField.setPromptText("Volume in ml (1 unit = 350 ml)");

        grid.add(new Label("Donor / Source:"), 0, 0);
        grid.add(donorField, 1, 0);
        grid.add(new Label("Blood Type:"), 0, 1);
        grid.add(typeBox, 1, 1);
        grid.add(new Label("Volume (ml):"), 0, 2);
        grid.add(amountField, 1, 2);

        dialog.getDialogPane().setContent(grid);

        dialog.setResultConverter(dialogButton -> {
            if (dialogButton == saveButtonType) {
                String donor = donorField.getText().trim();
                String type = typeBox.getValue();
                String amtStr = amountField.getText().trim();

                if (donor.isEmpty()) {
                    donor = "Inventory Stock Inflow";
                }
                int amt;
                try {
                    amt = Integer.parseInt(amtStr);
                    if (amt <= 0) throw new NumberFormatException();
                } catch (NumberFormatException e) {
                    showErrorMessage("Invalid volume amount. Please enter a positive integer.");
                    return false;
                }

                DonationManager.recordDonation(donor, type, amt);
                showSuccessMessage("Successfully added " + amt + " ml (" + String.format("%.1f", (double) amt / InventoryManager.ML_PER_UNIT) + " units, 1 unit = 350 ml) of " + type + " blood to inventory.");
                refreshInventory();
                return true;
            }
            return false;
        });

        dialog.showAndWait();
    }

    private void showCompatibilityCheckerDialog() {
        Dialog<Void> dialog = new Dialog<>();
        dialog.setTitle("Blood Compatibility & Availability Checker");
        dialog.setHeaderText("Select a patient's blood type to inspect all compatible donor stock (1 unit = 350 ml)");
        dialog.getDialogPane().getButtonTypes().add(ButtonType.CLOSE);

        VBox content = new VBox(15);
        content.setPadding(new Insets(15));

        HBox selectBox = new HBox(10);
        selectBox.setAlignment(Pos.CENTER_LEFT);
        Label selLbl = new Label("Recipient Blood Type:");
        selLbl.setFont(Font.font("Segoe UI", FontWeight.BOLD, 13));

        ComboBox<String> recipientTypeCombo = new ComboBox<>();
        recipientTypeCombo.getItems().addAll(InventoryManager.ALL_BLOOD_TYPES);
        recipientTypeCombo.setValue("A+");

        selectBox.getChildren().addAll(selLbl, recipientTypeCombo);

        VBox resultsBox = new VBox(10);
        resultsBox.setPadding(new Insets(10));
        resultsBox.setStyle("-fx-background-color: #fafbfc; -fx-border-color: #d1d5da; -fx-border-radius: 6; -fx-background-radius: 6;");

        Runnable updateResults = () -> {
            resultsBox.getChildren().clear();
            String recipientType = recipientTypeCombo.getValue();
            List<String> compatibleTypes = InventoryManager.getCompatibleDonors(recipientType);
            int totalCompatibleMl = InventoryManager.getAvailableCompatibleStockMl(recipientType);

            Label sumLbl = new Label("Total Compatible Stock Available: " + totalCompatibleMl + " ml (" + String.format("%.1f", totalCompatibleMl / 350.0) + " Units, 1 unit = 350 ml)");
            sumLbl.setFont(Font.font("Segoe UI", FontWeight.BOLD, 14));
            sumLbl.setTextFill(Color.web("#27ae60"));

            Label compListLbl = new Label("Compatible Donor Blood Types: " + String.join(", ", compatibleTypes));
            compListLbl.setFont(Font.font("Segoe UI", 13));
            compListLbl.setTextFill(Color.web("#2c3e50"));

            resultsBox.getChildren().addAll(sumLbl, compListLbl, new Separator());

            for (String dt : compatibleTypes) {
                InventoryManager.BloodGroupStock st = InventoryManager.getStockForBloodType(dt);
                if (st != null) {
                    HBox row = new HBox(10);
                    row.setAlignment(Pos.CENTER_LEFT);

                    Label typePill = new Label(dt);
                    typePill.setFont(Font.font("Segoe UI", FontWeight.BOLD, 13));
                    typePill.setTextFill(Color.web("#c0392b"));
                    typePill.setPrefWidth(50);

                    Label stockVal = new Label(st.currentStockMl + " ml (" + String.format("%.1f", st.getUnitsAvailable()) + " units, 1 unit = 350 ml) - " + st.status);
                    stockVal.setFont(Font.font("Segoe UI", 12));
                    stockVal.setTextFill(Color.web("#555555"));

                    row.getChildren().addAll(typePill, stockVal);
                    resultsBox.getChildren().add(row);
                }
            }
        };

        recipientTypeCombo.setOnAction(e -> updateResults.run());
        updateResults.run();

        content.getChildren().addAll(selectBox, resultsBox);
        dialog.getDialogPane().setContent(content);
        dialog.showAndWait();
    }

    private void showSuccessMessage(String msg) {
        messageLabel.setText(msg);
        messageLabel.setTextFill(Color.web("#27ae60"));
    }

    private void showErrorMessage(String msg) {
        messageLabel.setText(msg);
        messageLabel.setTextFill(Color.web("#e74c3c"));
    }
}
