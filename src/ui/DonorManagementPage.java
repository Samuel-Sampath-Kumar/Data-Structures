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

import java.util.List;

public class DonorManagementPage {
    private final String username;
    private final boolean isAdmin;
    private VBox donorListContainer;
    private Label summaryLabel;
    private Label messageLabel;
    private ComboBox<String> bloodTypeCombo;
    private TextField amountField;
    private CheckBox healthCheckBox;
    private TextField donorNameField;

    public DonorManagementPage(String username) {
        this.username = username == null ? "Unknown User" : username;
        this.isAdmin = AuthenticationManager.isAdmin(this.username);
    }

    public VBox createDashboardContent() {
        VBox content = new VBox(16);
        content.setPadding(new Insets(30));
        content.setStyle("-fx-background-color: #ffffff;");

        Label title = new Label("Donor Management" + (isAdmin ? " (Admin Mode)" : ""));
        title.setFont(Font.font("Segoe UI", FontWeight.BOLD, 28));
        title.setTextFill(Color.web("#333333"));

        Label description = new Label(
                isAdmin
                        ? "Admin privileges: Track donations, edit existing donor details, and manage records. Note: Admins cannot register themselves as donors."
                        : "Track blood donations, donated quantity, donation frequency, and blood type."
        );
        description.setFont(Font.font("Segoe UI", 14));
        description.setTextFill(Color.web("#666666"));

        messageLabel = new Label();
        messageLabel.setFont(Font.font("Segoe UI", FontWeight.BOLD, 13));

        VBox formCard = createDonationForm();

        summaryLabel = new Label();
        summaryLabel.setFont(Font.font("Segoe UI", FontWeight.BOLD, 14));
        summaryLabel.setTextFill(Color.web("#2c3e50"));

        Label donorListHeader = new Label("Registered Donors");
        donorListHeader.setFont(Font.font("Segoe UI", FontWeight.BOLD, 18));
        donorListHeader.setTextFill(Color.web("#333333"));

        donorListContainer = new VBox(10);
        donorListContainer.setPadding(new Insets(10, 0, 10, 0));

        ScrollPane scrollPane = new ScrollPane(donorListContainer);
        scrollPane.setFitToWidth(true);
        scrollPane.setStyle("-fx-background-color: transparent; -fx-background: transparent; -fx-border-color: #e0e0e0; -fx-border-radius: 6;");
        scrollPane.setPrefHeight(350);
        VBox.setVgrow(scrollPane, Priority.ALWAYS);

        content.getChildren().addAll(title, description, messageLabel, formCard, summaryLabel, donorListHeader, scrollPane);
        refreshRecords();
        return content;
    }

    private VBox createDonationForm() {
        VBox card = new VBox(10);
        card.setPadding(new Insets(15));
        card.setStyle("-fx-background-color: #f5f7fa; -fx-border-color: #d9e1ea; -fx-border-radius: 8; -fx-background-radius: 8;");

        Label formTitle = new Label("Record a Blood Donation");
        formTitle.setFont(Font.font("Segoe UI", FontWeight.BOLD, 15));

        HBox form = new HBox(10);
        form.setAlignment(Pos.CENTER_LEFT);

        // If admin, leave blank with placeholder because admin cannot add their own name
        if (isAdmin) {
            donorNameField = new TextField();
            donorNameField.setPromptText("Donor name (Admin cannot add own name)");
        } else {
            donorNameField = new TextField(username);
            donorNameField.setPromptText("Donor name");
        }
        donorNameField.setPrefWidth(240);

        bloodTypeCombo = new ComboBox<>();
        bloodTypeCombo.getItems().addAll("O+", "O-", "A+", "A-", "B+", "B-", "AB+", "AB-");
        bloodTypeCombo.setPromptText("Blood type");
        bloodTypeCombo.setPrefWidth(120);

        amountField = new TextField();
        amountField.setPromptText("Amount ml (1u = 350ml)");
        amountField.setPrefWidth(140);

        healthCheckBox = new CheckBox("No underlying conditions");
        healthCheckBox.setSelected(true);

        Button recordButton = new Button("Record Donation");
        recordButton.setStyle("-fx-background-color: #7e57c2; -fx-text-fill: white; -fx-font-weight: bold; -fx-padding: 8 14; -fx-cursor: hand; -fx-background-radius: 5;");
        recordButton.setOnAction(e -> recordDonation());

        form.getChildren().addAll(donorNameField, bloodTypeCombo, amountField, healthCheckBox, recordButton);
        card.getChildren().addAll(formTitle, form);
        return card;
    }

    private void recordDonation() {
        String enteredName = donorNameField.getText() == null ? "" : donorNameField.getText().trim();

        if (enteredName.isEmpty()) {
            showMessage("Please enter a donor name.", true);
            return;
        }

        // Check if admin is attempting to add their own name
        if (isAdmin && (enteredName.equalsIgnoreCase(username) || AuthenticationManager.isAdmin(enteredName))) {
            showMessage("Administrator cannot add their own name as a donor.", true);
            return;
        }

        // If non-admin tries to register admin's name
        if (AuthenticationManager.isAdmin(enteredName)) {
            showMessage("Administrator accounts cannot be registered as donors.", true);
            return;
        }

        String finalName;
        if (!isAdmin && !enteredName.equalsIgnoreCase(username)) {
            finalName = enteredName + " (" + username + ")";
        } else {
            finalName = enteredName;
        }

        String bloodType = bloodTypeCombo.getValue();
        int amount;
        try {
            amount = Integer.parseInt(amountField.getText().trim());
        } catch (NumberFormatException exception) {
            showMessage("Enter a valid donation amount in millilitres.", true);
            return;
        }

        if (bloodType == null || amount <= 0) {
            showMessage("Enter a blood type and a positive donation amount.", true);
            return;
        }

        // Create a confirmation dialog
        Dialog<ButtonType> dialog = new Dialog<>();
        dialog.setTitle("Confirm Donation");
        dialog.setHeaderText("Please confirm donation details (1 unit = 350 ml)");

        CheckBox confirmHealth = new CheckBox("I confirm the donor has no underlying medical conditions");
        confirmHealth.setSelected(healthCheckBox.isSelected());

        VBox dialogContent = new VBox(10);
        dialogContent.setPadding(new Insets(10));
        dialogContent.getChildren().addAll(
                new Label("Donor: " + finalName),
                new Label("Blood Type: " + bloodType),
                new Label("Amount: " + amount + " ml (" + String.format("%.2f", (double) amount / 350.0) + " units, 1 unit = 350 ml)"),
                confirmHealth
        );

        dialog.getDialogPane().setContent(dialogContent);
        dialog.getDialogPane().getButtonTypes().addAll(ButtonType.OK, ButtonType.CANCEL);

        dialog.showAndWait().ifPresent(response -> {
            if (response == ButtonType.OK) {
                if (!confirmHealth.isSelected()) {
                    showMessage("Must confirm donor has no underlying conditions before recording.", true);
                    return;
                }
                DonationManager.recordDonation(finalName, bloodType, amount);
                if (isAdmin) {
                    donorNameField.clear();
                } else {
                    donorNameField.setText(username);
                }
                bloodTypeCombo.setValue(null);
                amountField.clear();
                showMessage("Donation of " + amount + " ml (" + String.format("%.1f", (double) amount / 350.0) + " units, 1 unit = 350 ml) of " + bloodType + " recorded for " + finalName + " successfully.", false);
                refreshRecords();
            }
        });
    }

    private void refreshRecords() {
        donorListContainer.getChildren().clear();
        List<DonationManager.DonationRecord> records = DonationManager.getDonationRecords();

        int totalAmount = 0;
        int totalDonations = 0;

        for (DonationManager.DonationRecord r : records) {
            totalAmount += r.totalAmountMl;
            totalDonations += r.donationCount;

            HBox card = new HBox(15);
            card.setPadding(new Insets(12, 16, 12, 16));
            card.setAlignment(Pos.CENTER_LEFT);
            card.setStyle("-fx-background-color: #fafbfc; -fx-border-color: #e1e4e8; -fx-border-radius: 6; -fx-background-radius: 6;");

            VBox infoBox = new VBox(4);
            HBox titleLine = new HBox(10);
            titleLine.setAlignment(Pos.CENTER_LEFT);

            Label nameLabel = new Label(r.donorName);
            nameLabel.setFont(Font.font("Segoe UI", FontWeight.BOLD, 14));
            nameLabel.setTextFill(Color.web("#2c3e50"));

            Label bloodBadge = new Label(" " + r.bloodType + " ");
            bloodBadge.setStyle("-fx-background-color: #c41e3a; -fx-text-fill: white; -fx-font-weight: bold; -fx-padding: 2 6; -fx-background-radius: 4; -fx-font-size: 11;");

            titleLine.getChildren().addAll(nameLabel, bloodBadge);

            Label detailsLabel = new Label("Total Donated: " + r.totalAmountMl + " ml (" + String.format("%.1f", (double) r.totalAmountMl / 350.0) + " units, 1 unit = 350 ml)  |  Donations Count: " + r.donationCount);
            detailsLabel.setFont(Font.font("Segoe UI", 12));
            detailsLabel.setTextFill(Color.web("#666666"));

            infoBox.getChildren().addAll(titleLine, detailsLabel);
            HBox.setHgrow(infoBox, Priority.ALWAYS);

            HBox actionsBox = new HBox(8);
            actionsBox.setAlignment(Pos.CENTER_RIGHT);

            // Edit & Delete actions for Admin
            if (isAdmin) {
                Button editBtn = new Button("Edit Donor");
                editBtn.setStyle("-fx-background-color: #3498db; -fx-text-fill: white; -fx-font-weight: bold; -fx-padding: 6 12; -fx-cursor: hand; -fx-background-radius: 4;");
                editBtn.setOnAction(e -> showEditDonorDialog(r));

                Button deleteBtn = new Button("Delete");
                deleteBtn.setStyle("-fx-background-color: #e74c3c; -fx-text-fill: white; -fx-padding: 6 10; -fx-cursor: hand; -fx-background-radius: 4;");
                deleteBtn.setOnAction(e -> handleDeleteDonor(r));

                actionsBox.getChildren().addAll(editBtn, deleteBtn);
            }

            card.getChildren().addAll(infoBox, actionsBox);
            donorListContainer.getChildren().add(card);
        }

        summaryLabel.setText("Registered Donors: " + records.size()
                + "   |   Total Donated: " + totalAmount + " ml (" + String.format("%.1f", (double) totalAmount / 350.0) + " units, 1 unit = 350 ml)   |   Total Donations: " + totalDonations);
    }

    private void showEditDonorDialog(DonationManager.DonationRecord record) {
        Dialog<Boolean> dialog = new Dialog<>();
        dialog.setTitle("Edit Donor Details");
        dialog.setHeaderText("Editing details for donor: " + record.donorName + " (1 unit = 350 ml)");

        GridPane grid = new GridPane();
        grid.setHgap(10);
        grid.setVgap(10);
        grid.setPadding(new Insets(20));

        TextField nameInput = new TextField(record.donorName);
        nameInput.setPromptText("Donor Name");

        ComboBox<String> bloodInput = new ComboBox<>();
        bloodInput.getItems().addAll("O+", "O-", "A+", "A-", "B+", "B-", "AB+", "AB-");
        bloodInput.setValue(record.bloodType);

        TextField amountInput = new TextField(String.valueOf(record.totalAmountMl));
        amountInput.setPromptText("Total Amount ml (1u = 350ml)");

        TextField countInput = new TextField(String.valueOf(record.donationCount));
        countInput.setPromptText("Donation Count");

        grid.add(new Label("Donor Name:"), 0, 0);
        grid.add(nameInput, 1, 0);
        grid.add(new Label("Blood Type:"), 0, 1);
        grid.add(bloodInput, 1, 1);
        grid.add(new Label("Total Donated ml (1u = 350ml):"), 0, 2);
        grid.add(amountInput, 1, 2);
        grid.add(new Label("Donation Count:"), 0, 3);
        grid.add(countInput, 1, 3);

        dialog.getDialogPane().setContent(grid);
        dialog.getDialogPane().getButtonTypes().addAll(ButtonType.OK, ButtonType.CANCEL);

        dialog.setResultConverter(btn -> {
            if (btn == ButtonType.OK) {
                String newName = nameInput.getText() == null ? "" : nameInput.getText().trim();
                String newBlood = bloodInput.getValue();

                if (newName.isEmpty()) {
                    showMessage("Donor name cannot be empty.", true);
                    return false;
                }

                // Ensure admin cannot change donor name to admin's own name
                if (newName.equalsIgnoreCase(username) || AuthenticationManager.isAdmin(newName)) {
                    showMessage("Administrator cannot add or change donor name to their own name.", true);
                    return false;
                }

                int newAmount;
                int newCount;
                try {
                    newAmount = Integer.parseInt(amountInput.getText().trim());
                    newCount = Integer.parseInt(countInput.getText().trim());
                    if (newAmount < 0 || newCount < 0) {
                        showMessage("Amount and count must be non-negative.", true);
                        return false;
                    }
                } catch (NumberFormatException e) {
                    showMessage("Please enter valid numeric values for amount and count.", true);
                    return false;
                }

                if (DonationManager.updateDonationRecord(record.donorName, newName, newBlood, newAmount, newCount)) {
                    showMessage("Donor record for '" + newName + "' updated successfully.", false);
                    refreshRecords();
                    return true;
                } else {
                    showMessage("Failed to update donor record.", true);
                    return false;
                }
            }
            return false;
        });

        dialog.showAndWait();
    }

    private void handleDeleteDonor(DonationManager.DonationRecord record) {
        Alert confirm = new Alert(Alert.AlertType.CONFIRMATION);
        confirm.setTitle("Confirm Donor Removal");
        confirm.setHeaderText("Delete Donor Record: " + record.donorName);
        confirm.setContentText("Are you sure you want to remove donor record for " + record.donorName + "?");

        confirm.showAndWait().ifPresent(res -> {
            if (res == ButtonType.OK) {
                if (DonationManager.deleteDonationRecord(record.donorName)) {
                    showMessage("Donor record for " + record.donorName + " deleted.", false);
                    refreshRecords();
                }
            }
        });
    }

    private void showMessage(String message, boolean isError) {
        messageLabel.setText(message);
        messageLabel.setTextFill(isError ? Color.web("#c41e3a") : Color.web("#27ae60"));
    }
}
