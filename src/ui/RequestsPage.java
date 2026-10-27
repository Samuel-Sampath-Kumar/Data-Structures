package ui;

import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.*;
import javafx.scene.layout.*;
import javafx.scene.paint.Color;
import javafx.scene.text.Font;
import javafx.scene.text.FontWeight;
import utils.BloodRequestQueue;
import utils.DonationManager;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.List;

public class RequestsPage {
    private final String username;
    private VBox requestCardsContainer;
    private Label summaryLabel;
    private TextField recipientNameField;
    private ComboBox<String> bloodTypeCombo;
    private TextField amountField;
    private TextField contactField;
    private TextField notesField;
    private Label messageLabel;

    public RequestsPage(String username) {
        this.username = username == null ? "User" : username;
    }

    public VBox createDashboardContent() {
        VBox content = new VBox(18);
        content.setPadding(new Insets(30));
        content.setStyle("-fx-background-color: #ffffff;");

        Label title = new Label("Blood Requests (Queue System)");
        title.setFont(Font.font("Segoe UI", FontWeight.BOLD, 28));
        title.setTextFill(Color.web("#333333"));

        Label description = new Label(
                "Recipients can submit blood requests into the FIFO Queue. " +
                "Donors can view pending requests and choose to agree to donate or decline."
        );
        description.setFont(Font.font("Segoe UI", 14));
        description.setTextFill(Color.web("#666666"));

        messageLabel = new Label();
        messageLabel.setFont(Font.font("Segoe UI", FontWeight.BOLD, 13));
        messageLabel.setWrapText(true);

        VBox requestFormCard = createRequestForm();

        summaryLabel = new Label();
        summaryLabel.setFont(Font.font("Segoe UI", FontWeight.BOLD, 14));
        summaryLabel.setTextFill(Color.web("#2c3e50"));

        Label queueHeader = new Label("Pending Blood Requests Queue (First-In-First-Out)");
        queueHeader.setFont(Font.font("Segoe UI", FontWeight.BOLD, 18));
        queueHeader.setTextFill(Color.web("#333333"));

        requestCardsContainer = new VBox(12);
        requestCardsContainer.setPadding(new Insets(10, 0, 10, 0));

        ScrollPane scrollPane = new ScrollPane(requestCardsContainer);
        scrollPane.setFitToWidth(true);
        scrollPane.setStyle("-fx-background-color: transparent; -fx-background: transparent; -fx-border-color: #e0e0e0; -fx-border-radius: 6;");
        scrollPane.setPrefHeight(350);
        VBox.setVgrow(scrollPane, Priority.ALWAYS);

        content.getChildren().addAll(title, description, messageLabel, requestFormCard, summaryLabel, queueHeader, scrollPane);
        refreshRequestList();
        return content;
    }

    private VBox createRequestForm() {
        VBox card = new VBox(12);
        card.setPadding(new Insets(18));
        card.setStyle("-fx-background-color: #fcf8f2; -fx-border-color: #f39c12; -fx-border-width: 1; -fx-border-radius: 8; -fx-background-radius: 8;");

        Label formTitle = new Label("Submit a New Blood Request (Recipient)");
        formTitle.setFont(Font.font("Segoe UI", FontWeight.BOLD, 16));
        formTitle.setTextFill(Color.web("#d35400"));

        GridPane grid = new GridPane();
        grid.setHgap(12);
        grid.setVgap(10);
        grid.setAlignment(Pos.CENTER_LEFT);

        recipientNameField = new TextField(username);
        recipientNameField.setPromptText("Recipient Name");
        recipientNameField.setPrefWidth(180);

        bloodTypeCombo = new ComboBox<>();
        bloodTypeCombo.getItems().addAll("O+", "O-", "A+", "A-", "B+", "B-", "AB+", "AB-");
        bloodTypeCombo.setPromptText("Blood Type");
        bloodTypeCombo.setPrefWidth(120);

        amountField = new TextField();
        amountField.setPromptText("Amount ml (1u = 350ml)");
        amountField.setPrefWidth(140);

        contactField = new TextField();
        contactField.setPromptText("Contact / Phone");
        contactField.setPrefWidth(150);

        notesField = new TextField();
        notesField.setPromptText("Hospital / Reason / Urgency");
        notesField.setPrefWidth(220);

        Button submitButton = new Button("Submit Request to Queue");
        submitButton.setStyle("-fx-background-color: #f39c12; -fx-text-fill: white; -fx-font-weight: bold; -fx-padding: 8 16; -fx-cursor: hand; -fx-background-radius: 5;");
        submitButton.setOnAction(e -> handleAddRequest());

        grid.add(new Label("Recipient:"), 0, 0);
        grid.add(recipientNameField, 1, 0);
        grid.add(new Label("Blood Type:"), 2, 0);
        grid.add(bloodTypeCombo, 3, 0);
        grid.add(new Label("Amount ml (1u = 350ml):"), 4, 0);
        grid.add(amountField, 5, 0);

        grid.add(new Label("Contact:"), 0, 1);
        grid.add(contactField, 1, 1);
        grid.add(new Label("Notes:"), 2, 1);
        grid.add(notesField, 3, 1, 2, 1);
        grid.add(submitButton, 5, 1);

        card.getChildren().addAll(formTitle, grid);
        return card;
    }

    private void handleAddRequest() {
        String recipient = recipientNameField.getText() == null ? "" : recipientNameField.getText().trim();
        String bloodType = bloodTypeCombo.getValue();
        String contact = contactField.getText() == null ? "" : contactField.getText().trim();
        String notes = notesField.getText() == null ? "" : notesField.getText().trim();

        if (recipient.isEmpty()) {
            showMessage("Please enter recipient name.", true);
            return;
        }
        if (bloodType == null || bloodType.isEmpty()) {
            showMessage("Please select a blood type.", true);
            return;
        }

        int amount;
        try {
            amount = Integer.parseInt(amountField.getText().trim());
            if (amount <= 0) {
                showMessage("Amount must be a positive number.", true);
                return;
            }
        } catch (NumberFormatException e) {
            showMessage("Please enter a valid numeric amount in millilitres.", true);
            return;
        }

        BloodRequestQueue.BloodRequest request = BloodRequestQueue.addRequest(recipient, bloodType, amount, contact, notes);
        amountField.clear();
        notesField.clear();
        contactField.clear();
        bloodTypeCombo.setValue(null);
        recipientNameField.setText(username);

        showMessage("Blood request " + request.requestId + " successfully enqueued into the requests queue!", false);
        refreshRequestList();
    }

    private void refreshRequestList() {
        requestCardsContainer.getChildren().clear();
        List<BloodRequestQueue.BloodRequest> requests = BloodRequestQueue.getAllRequests();
        int pendingCount = BloodRequestQueue.getPendingCount();

        summaryLabel.setText("Total Requests: " + requests.size() + "   |   Pending in Queue: " + pendingCount);

        if (requests.isEmpty()) {
            Label emptyLabel = new Label("No blood requests currently in queue.");
            emptyLabel.setFont(Font.font("Segoe UI", 14));
            emptyLabel.setTextFill(Color.web("#888888"));
            requestCardsContainer.getChildren().add(emptyLabel);
            return;
        }

        int queuePosition = 1;
        SimpleDateFormat sdf = new SimpleDateFormat("MMM dd, yyyy HH:mm");

        for (BloodRequestQueue.BloodRequest req : requests) {
            HBox card = new HBox(15);
            card.setPadding(new Insets(14));
            card.setAlignment(Pos.CENTER_LEFT);

            boolean isPending = "PENDING".equalsIgnoreCase(req.status);
            String borderColor = isPending ? "#f39c12" : ("ACCEPTED".equalsIgnoreCase(req.status) ? "#27ae60" : "#e74c3c");
            String bgColor = isPending ? "#fffaf2" : ("ACCEPTED".equalsIgnoreCase(req.status) ? "#f4faf6" : "#fdf4f4");

            card.setStyle("-fx-background-color: " + bgColor + "; -fx-border-color: " + borderColor + "; -fx-border-width: 1; -fx-border-radius: 8; -fx-background-radius: 8;");

            // Queue Position badge
            VBox badgeBox = new VBox(2);
            badgeBox.setAlignment(Pos.CENTER);
            badgeBox.setPrefWidth(70);
            Label posLabel = new Label(isPending ? "#" + queuePosition : req.status);
            posLabel.setFont(Font.font("Segoe UI", FontWeight.BOLD, 14));
            posLabel.setTextFill(Color.web(borderColor));
            Label posSub = new Label(isPending ? "in Queue" : "");
            posSub.setFont(Font.font("Segoe UI", 10));
            posSub.setTextFill(Color.web("#888888"));
            badgeBox.getChildren().addAll(posLabel, posSub);

            // Request Details
            VBox detailsBox = new VBox(4);
            HBox titleLine = new HBox(10);
            titleLine.setAlignment(Pos.CENTER_LEFT);

            Label reqIdLabel = new Label(req.requestId);
            reqIdLabel.setFont(Font.font("Segoe UI", FontWeight.BOLD, 13));
            reqIdLabel.setTextFill(Color.web("#555555"));

            Label recNameLabel = new Label("Recipient: " + req.recipientName);
            recNameLabel.setFont(Font.font("Segoe UI", FontWeight.BOLD, 14));
            recNameLabel.setTextFill(Color.web("#222222"));

            Label bloodBadge = new Label(" " + req.bloodType + " (" + req.amountMl + " ml / " + String.format("%.1f", req.amountMl / 350.0) + " units, 1 unit = 350 ml) ");
            bloodBadge.setStyle("-fx-background-color: #c41e3a; -fx-text-fill: white; -fx-font-weight: bold; -fx-padding: 2 6; -fx-background-radius: 4;");

            titleLine.getChildren().addAll(reqIdLabel, recNameLabel, bloodBadge);

            Label subDetails = new Label(
                    "Contact: " + (req.contact.isEmpty() ? "N/A" : req.contact) +
                    "  |  Notes: " + (req.notes.isEmpty() ? "None" : req.notes) +
                    "  |  Time: " + sdf.format(new Date(req.requestTime))
            );
            subDetails.setFont(Font.font("Segoe UI", 12));
            subDetails.setTextFill(Color.web("#666666"));

            Label statusDetail = new Label();
            statusDetail.setFont(Font.font("Segoe UI", FontWeight.BOLD, 12));
            if ("ACCEPTED".equalsIgnoreCase(req.status)) {
                statusDetail.setText("✓ Fulfilled by donor: " + req.donorName);
                statusDetail.setTextFill(Color.web("#27ae60"));
            } else if ("DECLINED".equalsIgnoreCase(req.status)) {
                statusDetail.setText("✗ " + req.donorName);
                statusDetail.setTextFill(Color.web("#c0392b"));
            } else {
                statusDetail.setText("⏳ Waiting for donor response...");
                statusDetail.setTextFill(Color.web("#d35400"));
            }

            detailsBox.getChildren().addAll(titleLine, subDetails, statusDetail);
            HBox.setHgrow(detailsBox, Priority.ALWAYS);

            // Actions for Donors
            HBox actionsBox = new HBox(8);
            actionsBox.setAlignment(Pos.CENTER_RIGHT);

            if (isPending) {
                queuePosition++;

                Button agreeButton = new Button("Agree to Donate");
                agreeButton.setStyle("-fx-background-color: #27ae60; -fx-text-fill: white; -fx-font-weight: bold; -fx-padding: 7 14; -fx-cursor: hand; -fx-background-radius: 5;");
                agreeButton.setOnAction(e -> handleAgreeToDonate(req));

                Button declineButton = new Button("Decline");
                declineButton.setStyle("-fx-background-color: #e74c3c; -fx-text-fill: white; -fx-padding: 7 12; -fx-cursor: hand; -fx-background-radius: 5;");
                declineButton.setOnAction(e -> handleDecline(req));

                actionsBox.getChildren().addAll(agreeButton, declineButton);
            } else {
                Button removeButton = new Button("Remove");
                removeButton.setStyle("-fx-background-color: #95a5a6; -fx-text-fill: white; -fx-padding: 5 10; -fx-cursor: hand; -fx-background-radius: 4;");
                removeButton.setOnAction(e -> {
                    BloodRequestQueue.removeRequest(req.requestId);
                    showMessage("Request " + req.requestId + " removed.", false);
                    refreshRequestList();
                });
                actionsBox.getChildren().add(removeButton);
            }

            card.getChildren().addAll(badgeBox, detailsBox, actionsBox);
            requestCardsContainer.getChildren().add(card);
        }
    }

    private void handleAgreeToDonate(BloodRequestQueue.BloodRequest req) {
        // Confirmation dialog
        Alert confirm = new Alert(Alert.AlertType.CONFIRMATION);
        confirm.setTitle("Confirm Blood Donation");
        confirm.setHeaderText("Agree to Donate Blood (1 unit = 350 ml)");
        confirm.setContentText(
                "Are you willing to donate " + req.amountMl + " ml (" + String.format("%.1f", req.amountMl / 350.0) + " units, 1 unit = 350 ml) of " + req.bloodType +
                " blood for recipient " + req.recipientName + "?"
        );

        confirm.showAndWait().ifPresent(response -> {
            if (response == ButtonType.OK) {
                BloodRequestQueue.agreeToDonate(req.requestId, username);
                // Also record the donor's contribution in DonationManager
                DonationManager.recordDonation(username, req.bloodType, req.amountMl);
                showMessage("Thank you! You agreed to donate " + req.amountMl + " ml (" + String.format("%.1f", req.amountMl / 350.0) + " units, 1 unit = 350 ml) of " + req.bloodType + " for " + req.recipientName + ".", false);
                refreshRequestList();
            }
        });
    }

    private void handleDecline(BloodRequestQueue.BloodRequest req) {
        Alert confirm = new Alert(Alert.AlertType.CONFIRMATION);
        confirm.setTitle("Decline Request");
        confirm.setHeaderText("Decline Blood Request");
        confirm.setContentText("Are you sure you want to decline request " + req.requestId + "?");

        confirm.showAndWait().ifPresent(response -> {
            if (response == ButtonType.OK) {
                BloodRequestQueue.declineRequest(req.requestId, username);
                showMessage("You declined request " + req.requestId + ".", false);
                refreshRequestList();
            }
        });
    }

    private void showMessage(String text, boolean isError) {
        messageLabel.setText(text);
        messageLabel.setTextFill(isError ? Color.web("#c41e3a") : Color.web("#27ae60"));
    }
}
