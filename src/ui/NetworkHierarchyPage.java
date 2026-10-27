package ui;

import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.*;
import javafx.scene.layout.*;
import javafx.scene.paint.Color;
import javafx.scene.text.Font;
import javafx.scene.text.FontWeight;
import utils.AuthenticationManager;
import utils.DonorBST;
import utils.HospitalNetworkGraph;

import java.util.List;
import java.util.Map;

public class NetworkHierarchyPage {
    private final String username;
    private final boolean isAdmin;

    private DonorBST bst;
    private HospitalNetworkGraph graph;

    // Donor Directory Controls
    private TextArea treeVisualArea;
    private TextArea bstOutputArea;
    private TextField bstSearchField;
    private TextField bstInsertNameField;
    private ComboBox<String> bstBloodTypeCombo;
    private TextField bstAmountField;
    private TextField bstDonationsField;
    private Label bstStatusLabel;

    // Hospital Network Controls
    private TextArea graphOutputArea;
    private TextArea matrixArea;
    private ComboBox<String> startHospitalCombo;
    private ComboBox<String> nearestStartCombo;
    private TextField minStockField;
    private Label graphStatusLabel;

    // KPI Summary Labels
    private Label bstCountLabel;
    private Label bstHeightLabel;
    private Label graphNodesLabel;
    private Label graphEdgesLabel;

    public NetworkHierarchyPage(String username) {
        this.username = username == null ? "User" : username;
        this.isAdmin = AuthenticationManager.isAdmin(this.username);
        this.bst = DonorBST.buildFromDonationManager();
        this.graph = HospitalNetworkGraph.getInstance();
    }

    public VBox createDashboardContent() {
        VBox content = new VBox(18);
        content.setPadding(new Insets(30));
        content.setStyle("-fx-background-color: #ffffff;");

        // Header Title & Description
        Label title = new Label("Hospital Distribution Network & Donor Directory");
        title.setFont(Font.font("Segoe UI", FontWeight.BOLD, 26));
        title.setTextFill(Color.web("#2c3e50"));

        Label description = new Label(
                "Multi-hospital emergency dispatch routes, inter-facility transit distance matrix, and high-speed indexed donor lookup directory."
        );
        description.setFont(Font.font("Segoe UI", 13));
        description.setTextFill(Color.web("#666666"));

        // KPI Summary Bar
        HBox kpiBar = createKpiBar();

        // Main Tab Pane
        TabPane tabPane = new TabPane();
        tabPane.setTabClosingPolicy(TabPane.TabClosingPolicy.UNAVAILABLE);
        VBox.setVgrow(tabPane, Priority.ALWAYS);

        Tab bstTab = new Tab("1. Donor Directory & Sorted Lists", createDonorDirectoryView());
        Tab graphTab = new Tab("2. Hospital Network & Emergency Route Dispatch", createHospitalNetworkView());
        Tab matrixTab = new Tab("3. Inter-Hospital Transit Distance Matrix", createDistanceMatrixView());

        tabPane.getTabs().addAll(bstTab, graphTab, matrixTab);

        content.getChildren().addAll(title, description, kpiBar, tabPane);

        refreshAll();
        return content;
    }

    private HBox createKpiBar() {
        HBox box = new HBox(15);
        box.setPadding(new Insets(5, 0, 10, 0));

        bstCountLabel = new Label("0");
        bstHeightLabel = new Label("0");
        graphNodesLabel = new Label("0");
        graphEdgesLabel = new Label("0");

        box.getChildren().addAll(
                createMiniCard("Indexed Donors", bstCountLabel, "#2980b9"),
                createMiniCard("Directory Index Depth", bstHeightLabel, "#8e44ad"),
                createMiniCard("Connected Hospital Centers", graphNodesLabel, "#27ae60"),
                createMiniCard("Active Transit Routes", graphEdgesLabel, "#d35400")
        );
        return box;
    }

    private VBox createMiniCard(String title, Label valueLabel, String color) {
        VBox card = new VBox(4);
        card.setPadding(new Insets(12, 16, 12, 16));
        card.setPrefWidth(220);
        card.setStyle("-fx-background-color: " + color + "; -fx-background-radius: 8; -fx-border-radius: 8;");

        Label t = new Label(title);
        t.setFont(Font.font("Segoe UI", FontWeight.BOLD, 11));
        t.setTextFill(Color.web("#ffffffcc"));

        valueLabel.setFont(Font.font("Segoe UI", FontWeight.BOLD, 22));
        valueLabel.setTextFill(Color.WHITE);

        card.getChildren().addAll(t, valueLabel);
        return card;
    }

    // ==========================================
    // 1. DONOR DIRECTORY VIEW (BST & SORTED DIRECTORY)
    // ==========================================
    private VBox createDonorDirectoryView() {
        VBox container = new VBox(15);
        container.setPadding(new Insets(20));

        bstStatusLabel = new Label();
        bstStatusLabel.setFont(Font.font("Segoe UI", FontWeight.BOLD, 12));

        // Toolbar: Directory Sorting & Synchronization
        HBox traversalToolbar = new HBox(10);
        traversalToolbar.setAlignment(Pos.CENTER_LEFT);

        Button rebuildBtn = createStyledButton("↻ Sync Donor Directory", "#2c3e50");
        Button inorderBtn = createStyledButton("Alphabetical Directory (In-order)", "#27ae60");
        Button preorderBtn = createStyledButton("Hierarchical Backup (Pre-order)", "#2980b9");
        Button postorderBtn = createStyledButton("Storage Audit (Post-order)", "#8e44ad");
        Button levelorderBtn = createStyledButton("Tier-by-Tier Level View", "#e67e22");

        rebuildBtn.setOnAction(e -> {
            bst = DonorBST.buildFromDonationManager();
            refreshBst();
            setBstStatus("✓ Donor directory synchronized successfully with database records.", "#27ae60");
        });

        inorderBtn.setOnAction(e -> runInorderTraversal());
        preorderBtn.setOnAction(e -> runPreorderTraversal());
        postorderBtn.setOnAction(e -> runPostorderTraversal());
        levelorderBtn.setOnAction(e -> runLevelorderTraversal());

        traversalToolbar.getChildren().addAll(rebuildBtn, inorderBtn, preorderBtn, postorderBtn, levelorderBtn);

        // Search & Directory Operations
        HBox searchBox = new HBox(10);
        searchBox.setAlignment(Pos.CENTER_LEFT);
        bstSearchField = new TextField();
        bstSearchField.setPromptText("Enter donor name for instant lookup...");
        bstSearchField.setPrefWidth(280);
        Button searchBtn = createStyledButton("Fast Donor Lookup", "#34495e");
        Button deleteBtn = createStyledButton("Remove from Directory", "#c0392b");

        searchBtn.setOnAction(e -> performBstSearch());
        deleteBtn.setOnAction(e -> performBstDelete());

        searchBox.getChildren().addAll(new Label("Donor Search:"), bstSearchField, searchBtn, deleteBtn);

        // Add Donor Box
        HBox insertBox = new HBox(10);
        insertBox.setAlignment(Pos.CENTER_LEFT);
        bstInsertNameField = new TextField();
        bstInsertNameField.setPromptText("Donor Name");
        bstInsertNameField.setPrefWidth(160);

        bstBloodTypeCombo = new ComboBox<>();
        bstBloodTypeCombo.getItems().addAll("O+", "O-", "A+", "A-", "B+", "B-", "AB+", "AB-");
        bstBloodTypeCombo.setValue("O+");

        bstAmountField = new TextField();
        bstAmountField.setPromptText("Amount ml (1u = 350ml)");
        bstAmountField.setPrefWidth(150);
        bstAmountField.setText("350");

        bstDonationsField = new TextField();
        bstDonationsField.setPromptText("Donations");
        bstDonationsField.setPrefWidth(90);
        bstDonationsField.setText("1");

        Button insertBtn = createStyledButton("+ Add Donor to Directory Index", "#16a085");
        insertBtn.setOnAction(e -> performBstInsert());

        insertBox.getChildren().addAll(new Label("Quick Add:"), bstInsertNameField, bstBloodTypeCombo, bstAmountField, bstDonationsField, insertBtn);

        // Two-column display: Left (Hierarchy Map), Right (Directory Output & Logs)
        HBox displaySplit = new HBox(15);
        VBox.setVgrow(displaySplit, Priority.ALWAYS);

        VBox treeVisualBox = new VBox(6);
        Label treeVisTitle = new Label("Donor Directory Hierarchy Map");
        treeVisTitle.setFont(Font.font("Segoe UI", FontWeight.BOLD, 13));
        treeVisTitle.setTextFill(Color.web("#2c3e50"));
        treeVisualArea = new TextArea();
        treeVisualArea.setEditable(false);
        treeVisualArea.setFont(Font.font("Consolas", 12));
        treeVisualArea.setPrefRowCount(14);
        treeVisualArea.setStyle("-fx-control-inner-background: #f8f9fa; -fx-font-family: 'Consolas', monospace;");
        treeVisualBox.getChildren().addAll(treeVisTitle, treeVisualArea);
        HBox.setHgrow(treeVisualBox, Priority.ALWAYS);

        VBox outputBox = new VBox(6);
        Label outputTitle = new Label("Directory Report & Lookup Analysis");
        outputTitle.setFont(Font.font("Segoe UI", FontWeight.BOLD, 13));
        outputTitle.setTextFill(Color.web("#2c3e50"));
        bstOutputArea = new TextArea();
        bstOutputArea.setEditable(false);
        bstOutputArea.setFont(Font.font("Consolas", 12));
        bstOutputArea.setPrefRowCount(14);
        bstOutputArea.setStyle("-fx-control-inner-background: #fdfefe; -fx-font-family: 'Consolas', monospace;");
        outputBox.getChildren().addAll(outputTitle, bstOutputArea);
        HBox.setHgrow(outputBox, Priority.ALWAYS);

        displaySplit.getChildren().addAll(treeVisualBox, outputBox);

        container.getChildren().addAll(traversalToolbar, searchBox, insertBox, bstStatusLabel, displaySplit);
        return container;
    }

    private void runInorderTraversal() {
        List<DonorBST.Node> nodes = bst.inorderTraversal();
        StringBuilder sb = new StringBuilder();
        sb.append("=== ALPHABETICAL DONOR DIRECTORY (IN-ORDER SORT) ===\n");
        sb.append("Generated sorted donor list in alphabetical sequence (Standard Clinical Conversion: 1 Unit = 350 ml):\n");
        sb.append("Total Registered Donors: ").append(nodes.size()).append("\n\n");
        int idx = 1;
        for (DonorBST.Node n : nodes) {
            sb.append(String.format("%2d. %-22s | Blood Group: %-4s | Contributed: %4d ml (%.1f units, 1 unit = 350 ml) | Donations: %d\n",
                    idx++, n.donorName, n.bloodType, n.totalAmountMl, (double) n.totalAmountMl / 350.0, n.donationCount));
        }
        bstOutputArea.setText(sb.toString());
        setBstStatus("✓ Alphabetical donor directory generated (" + nodes.size() + " donors listed).", "#27ae60");
    }

    private void runPreorderTraversal() {
        List<DonorBST.Node> nodes = bst.preorderTraversal();
        StringBuilder sb = new StringBuilder();
        sb.append("=== DIRECTORY HIERARCHICAL BACKUP (PRE-ORDER TRAVERSAL) ===\n");
        sb.append("Structured sequence preserving root-first hierarchy for record replication (1 unit = 350 ml):\n");
        sb.append("Total Registered Donors: ").append(nodes.size()).append("\n\n");
        int idx = 1;
        for (DonorBST.Node n : nodes) {
            sb.append(String.format("%2d. %-22s | Blood Group: %-4s | Contributed: %4d ml (%.1f units, 1 unit = 350 ml)\n", idx++, n.donorName, n.bloodType, n.totalAmountMl, (double) n.totalAmountMl / 350.0));
        }
        bstOutputArea.setText(sb.toString());
        setBstStatus("✓ Hierarchical directory backup sequence generated (" + nodes.size() + " donors).", "#2980b9");
    }

    private void runPostorderTraversal() {
        List<DonorBST.Node> nodes = bst.postorderTraversal();
        StringBuilder sb = new StringBuilder();
        sb.append("=== STORAGE AUDIT & CLEANUP (POST-ORDER TRAVERSAL) ===\n");
        sb.append("Bottom-up verification sequence for storage consistency and verification (1 unit = 350 ml):\n");
        sb.append("Total Registered Donors: ").append(nodes.size()).append("\n\n");
        int idx = 1;
        for (DonorBST.Node n : nodes) {
            sb.append(String.format("%2d. %-22s | Blood Group: %-4s | Contributed: %4d ml (%.1f units, 1 unit = 350 ml)\n", idx++, n.donorName, n.bloodType, n.totalAmountMl, (double) n.totalAmountMl / 350.0));
        }
        bstOutputArea.setText(sb.toString());
        setBstStatus("✓ Storage audit sequence generated (" + nodes.size() + " donors).", "#8e44ad");
    }

    private void runLevelorderTraversal() {
        List<DonorBST.Node> nodes = bst.levelOrderTraversal();
        StringBuilder sb = new StringBuilder();
        sb.append("=== TIER-BY-TIER DIRECTORY (LEVEL-ORDER OVERVIEW) ===\n");
        sb.append("Broad multi-tier directory inspection (1 unit = 350 ml):\n");
        sb.append("Total Registered Donors: ").append(nodes.size()).append(" | Hierarchy Depth: ").append(bst.getHeight()).append("\n\n");
        int idx = 1;
        for (DonorBST.Node n : nodes) {
            sb.append(String.format("%2d. %-22s | Blood Group: %-4s | Contributed: %4d ml (%.1f units, 1 unit = 350 ml)\n", idx++, n.donorName, n.bloodType, n.totalAmountMl, (double) n.totalAmountMl / 350.0));
        }
        bstOutputArea.setText(sb.toString());
        setBstStatus("✓ Tier-by-tier directory generated (" + nodes.size() + " donors).", "#e67e22");
    }

    private void performBstSearch() {
        String query = bstSearchField.getText();
        if (query == null || query.trim().isEmpty()) {
            setBstStatus("Please enter a donor name to search.", "#c0392b");
            return;
        }
        long startTime = System.nanoTime();
        DonorBST.Node result = bst.search(query.trim());
        long elapsedNanos = System.nanoTime() - startTime;

        StringBuilder sb = new StringBuilder();
        sb.append("=== FAST DONOR LOOKUP EXECUTION ===\n");
        sb.append("Searched Name:     '").append(query.trim()).append("'\n");
        sb.append("Lookup Speed:      ").append(elapsedNanos).append(" nanoseconds\n\n");

        if (result != null) {
            sb.append("Status: MATCH FOUND ✓\n");
            sb.append("Donor Name:        ").append(result.donorName).append("\n");
            sb.append("Blood Group:       ").append(result.bloodType).append("\n");
            sb.append("Contributed Units: ").append(result.totalAmountMl).append(" ml (")
                    .append(String.format("%.1f", (double) result.totalAmountMl / 350.0))
                    .append(" units, 1 unit = 350 ml)\n");
            sb.append("Donation Count:    ").append(result.donationCount).append("\n");
            sb.append("Left Sub-branch:   ").append(result.left != null ? result.left.donorName : "(None)").append("\n");
            sb.append("Right Sub-branch:  ").append(result.right != null ? result.right.donorName : "(None)").append("\n");
            setBstStatus("✓ Donor '" + result.donorName + "' found in " + elapsedNanos + " ns.", "#27ae60");
        } else {
            sb.append("Status: NOT FOUND ✗\n");
            sb.append("Donor '").append(query.trim()).append("' is not registered in the current active directory.\n");
            setBstStatus("✗ Donor '" + query.trim() + "' not found in directory.", "#c0392b");
        }
        bstOutputArea.setText(sb.toString());
    }

    private void performBstDelete() {
        String query = bstSearchField.getText();
        if (query == null || query.trim().isEmpty()) {
            setBstStatus("Please enter a donor name to remove.", "#c0392b");
            return;
        }
        boolean deleted = bst.delete(query.trim());
        if (deleted) {
            refreshBst();
            setBstStatus("✓ Successfully removed '" + query.trim() + "' from donor directory.", "#27ae60");
            bstOutputArea.setText("Record for '" + query.trim() + "' was removed from the active directory index.\nTree hierarchy updated.");
        } else {
            setBstStatus("✗ Cannot remove: Donor '" + query.trim() + "' not found in directory.", "#c0392b");
        }
    }

    private void performBstInsert() {
        String name = bstInsertNameField.getText();
        String bloodType = bstBloodTypeCombo.getValue();
        String amountStr = bstAmountField.getText();
        String donationsStr = bstDonationsField.getText();

        if (name == null || name.trim().isEmpty()) {
            setBstStatus("Please enter a valid donor name.", "#c0392b");
            return;
        }
        int amount = 350;
        int donations = 1;
        try {
            amount = Integer.parseInt(amountStr.trim());
            donations = Integer.parseInt(donationsStr.trim());
        } catch (NumberFormatException ignored) {}

        boolean inserted = bst.insert(name.trim(), bloodType, amount, donations);
        if (inserted) {
            bstInsertNameField.clear();
            refreshBst();
            setBstStatus("✓ Added '" + name.trim() + "' to donor directory index.", "#27ae60");
            runInorderTraversal();
        }
    }

    private void refreshBst() {
        treeVisualArea.setText(bst.getTreeVisualString());
        bstCountLabel.setText(String.valueOf(bst.size()));
        bstHeightLabel.setText(String.valueOf(bst.getHeight()));
    }

    private void setBstStatus(String msg, String color) {
        bstStatusLabel.setText(msg);
        bstStatusLabel.setStyle("-fx-text-fill: " + color + ";");
    }

    // ==========================================
    // 2. HOSPITAL NETWORK & DISPATCH VIEW
    // ==========================================
    private VBox createHospitalNetworkView() {
        VBox container = new VBox(15);
        container.setPadding(new Insets(20));

        graphStatusLabel = new Label();
        graphStatusLabel.setFont(Font.font("Segoe UI", FontWeight.BOLD, 12));

        // Network Traversal Toolbar
        HBox traversalToolbar = new HBox(12);
        traversalToolbar.setAlignment(Pos.CENTER_LEFT);

        startHospitalCombo = new ComboBox<>();
        startHospitalCombo.setPrefWidth(220);

        Button bfsBtn = createStyledButton("▶ Emergency Dispatch Route (BFS)", "#27ae60");
        Button dfsBtn = createStyledButton("▶ Complete Route Trace (DFS)", "#2980b9");
        Button reloadGraphBtn = createStyledButton("↻ Refresh Hospital Network", "#34495e");

        bfsBtn.setOnAction(e -> runGraphBfs());
        dfsBtn.setOnAction(e -> runGraphDfs());
        reloadGraphBtn.setOnAction(e -> {
            graph.reload();
            refreshGraph();
            setGraphStatus("✓ Hospital network reloaded from database.", "#27ae60");
        });

        traversalToolbar.getChildren().addAll(new Label("Dispatch Origin:"), startHospitalCombo, bfsBtn, dfsBtn, reloadGraphBtn);

        // Nearest Stock Locator (Real-World Blood Bank Dispatch Application)
        HBox stockLocatorBox = new HBox(10);
        stockLocatorBox.setAlignment(Pos.CENTER_LEFT);
        stockLocatorBox.setStyle("-fx-background-color: #f4f6f7; -fx-padding: 10; -fx-border-color: #d5dbdb; -fx-border-radius: 6; -fx-background-radius: 6;");

        nearestStartCombo = new ComboBox<>();
        nearestStartCombo.setPrefWidth(200);

        minStockField = new TextField("2000");
        minStockField.setPrefWidth(90);

        Button findNearestBtn = createStyledButton("🔍 Find Closest Hospital with Available Stock (BFS)", "#d35400");
        findNearestBtn.setOnAction(e -> runBfsStockLocator());

        stockLocatorBox.getChildren().addAll(
                new Label("Emergency Need at:"), nearestStartCombo,
                new Label("Min Required Stock ml (1u = 350ml):"), minStockField,
                findNearestBtn
        );

        // Route Directory & Dispatch Log Split View
        HBox graphSplit = new HBox(15);
        VBox.setVgrow(graphSplit, Priority.ALWAYS);

        VBox adjListBox = new VBox(6);
        Label adjTitle = new Label("Hospital Route Directory (Connected Centers & Distances)");
        adjTitle.setFont(Font.font("Segoe UI", FontWeight.BOLD, 13));
        adjTitle.setTextFill(Color.web("#2c3e50"));

        TextArea adjListArea = new TextArea();
        adjListArea.setEditable(false);
        adjListArea.setFont(Font.font("Consolas", 12));
        adjListArea.setPrefRowCount(14);
        adjListArea.setStyle("-fx-control-inner-background: #f8f9fa; -fx-font-family: 'Consolas', monospace;");
        adjListBox.getChildren().addAll(adjTitle, adjListArea);
        HBox.setHgrow(adjListBox, Priority.ALWAYS);

        VBox travOutputBox = new VBox(6);
        Label travTitle = new Label("Dispatch Route & Transit Log");
        travTitle.setFont(Font.font("Segoe UI", FontWeight.BOLD, 13));
        travTitle.setTextFill(Color.web("#2c3e50"));

        graphOutputArea = new TextArea();
        graphOutputArea.setEditable(false);
        graphOutputArea.setFont(Font.font("Consolas", 12));
        graphOutputArea.setPrefRowCount(14);
        graphOutputArea.setStyle("-fx-control-inner-background: #fdfefe; -fx-font-family: 'Consolas', monospace;");
        travOutputBox.getChildren().addAll(travTitle, graphOutputArea);
        HBox.setHgrow(travOutputBox, Priority.ALWAYS);

        graphSplit.getChildren().addAll(adjListBox, travOutputBox);

        container.getChildren().addAll(traversalToolbar, stockLocatorBox, graphStatusLabel, graphSplit);

        // Populate Route Directory
        updateAdjacencyListArea(adjListArea);
        return container;
    }

    private void updateAdjacencyListArea(TextArea area) {
        StringBuilder sb = new StringBuilder();
        sb.append("=== HOSPITAL NETWORK ROUTE DIRECTORY (1 unit = 350 ml) ===\n\n");
        for (Map.Entry<String, List<HospitalNetworkGraph.RouteEdge>> entry : graph.getAdjacencyList().entrySet()) {
            HospitalNetworkGraph.HospitalNode node = graph.getNode(entry.getKey());
            sb.append("● ").append(entry.getKey());
            if (node != null) {
                sb.append(" [Available Stock: ").append(node.availableStockMl).append(" ml (")
                        .append(String.format("%.1f", (double) node.availableStockMl / 350.0))
                        .append(" units, 1 unit = 350 ml)]");
            }
            sb.append("\n");
            for (HospitalNetworkGraph.RouteEdge edge : entry.getValue()) {
                sb.append("   └──> ").append(edge.destination)
                        .append(" (").append(edge.distanceKm).append(" km, ")
                        .append(edge.transitTimeMins).append(" mins transit)\n");
            }
            sb.append("\n");
        }
        area.setText(sb.toString());
    }

    private void runGraphBfs() {
        String start = startHospitalCombo.getValue();
        if (start == null) return;
        HospitalNetworkGraph.BFSTraversalResult res = graph.bfsTraversal(start);
        graphOutputArea.setText(res.traversalLog);
        setGraphStatus("✓ BFS dispatch route generated (" + res.visitOrder.size() + " centers sequenced).", "#27ae60");
    }

    private void runGraphDfs() {
        String start = startHospitalCombo.getValue();
        if (start == null) return;
        HospitalNetworkGraph.DFSTraversalResult res = graph.dfsTraversal(start);
        graphOutputArea.setText(res.traversalLog);
        setGraphStatus("✓ Complete network route trace completed (" + res.visitOrder.size() + " centers reached).", "#2980b9");
    }

    private void runBfsStockLocator() {
        String start = nearestStartCombo.getValue();
        String stockStr = minStockField.getText();
        int minStock = 1500;
        try {
            minStock = Integer.parseInt(stockStr.trim());
        } catch (NumberFormatException ignored) {}

        HospitalNetworkGraph.HospitalNode nearest = graph.bfsFindNearestStock(start, minStock);
        StringBuilder sb = new StringBuilder();
        sb.append("=== EMERGENCY NEAREST BLOOD STOCK LOCATOR ===\n");
        sb.append("Requesting Hospital:     ").append(start).append("\n");
        sb.append("Required Stock Volume:   ").append(minStock).append(" ml (")
                .append(String.format("%.1f", (double) minStock / 350.0))
                .append(" units, 1 unit = 350 ml)\n\n");

        if (nearest != null) {
            sb.append("Dispatch Recommendation: TARGET FACILITY LOCATED ✓\n");
            sb.append("Recommended Center:      ").append(nearest.centerName).append("\n");
            sb.append("Facility Location:       ").append(nearest.location).append("\n");
            sb.append("Current Available Stock: ").append(nearest.availableStockMl).append(" ml (")
                    .append(String.format("%.1f", (double) nearest.availableStockMl / 350.0))
                    .append(" units, 1 unit = 350 ml)\n");
            sb.append("Emergency Contact Line:  ").append(nearest.contact).append("\n\n");
            sb.append("Operational Advantage: Level-by-level route evaluation guarantees closest facility selection to minimize patient wait time.");
            setGraphStatus("✓ Nearest center located: " + nearest.centerName + " (" + nearest.availableStockMl + " ml / " + String.format("%.1f", (double) nearest.availableStockMl / 350.0) + " units)", "#27ae60");
        } else {
            sb.append("Dispatch Recommendation: NO DIRECT EXTERNAL SOURCE FOUND ✗\n");
            sb.append("No neighboring connected centers currently have ").append(minStock).append(" ml (")
                    .append(String.format("%.1f", (double) minStock / 350.0))
                    .append(" units, 1 unit = 350 ml) of stock available.\n");
            setGraphStatus("✗ No center with " + minStock + " ml found in network.", "#c0392b");
        }
        graphOutputArea.setText(sb.toString());
    }

    // ==========================================
    // 3. DISTANCE MATRIX VIEW
    // ==========================================
    private VBox createDistanceMatrixView() {
        VBox container = new VBox(15);
        container.setPadding(new Insets(20));

        Label matrixTitle = new Label("Inter-Hospital Shortest Route Distance Matrix (Kilometers)");
        matrixTitle.setFont(Font.font("Segoe UI", FontWeight.BOLD, 15));
        matrixTitle.setTextFill(Color.web("#2c3e50"));

        Label matrixDesc = new Label("Real-time shortest driving distances calculated across all interconnected hospital nodes using multi-hop routing (Floyd-Warshall Algorithm).");
        matrixDesc.setFont(Font.font("Segoe UI", 12));
        matrixDesc.setTextFill(Color.web("#666666"));

        matrixArea = new TextArea();
        matrixArea.setEditable(false);
        matrixArea.setFont(Font.font("Consolas", 12));
        matrixArea.setPrefRowCount(14);
        matrixArea.setStyle("-fx-control-inner-background: #f8f9fa; -fx-font-family: 'Consolas', monospace;");

        // Add Route Toolbar for Admins
        HBox addRouteBox = new HBox(10);
        addRouteBox.setAlignment(Pos.CENTER_LEFT);
        addRouteBox.setStyle("-fx-background-color: #fdfefe; -fx-padding: 12; -fx-border-color: #eaeded; -fx-border-radius: 6;");

        ComboBox<String> srcCombo = new ComboBox<>();
        ComboBox<String> dstCombo = new ComboBox<>();
        TextField distField = new TextField("5.0");
        distField.setPrefWidth(60);
        TextField timeField = new TextField("10");
        timeField.setPrefWidth(60);

        Button addRouteBtn = createStyledButton("+ Connect New Transit Route", "#16a085");
        addRouteBtn.setOnAction(e -> {
            String src = srcCombo.getValue();
            String dst = dstCombo.getValue();
            if (src != null && dst != null && !src.equalsIgnoreCase(dst)) {
                double dist = Double.parseDouble(distField.getText().trim());
                int mins = Integer.parseInt(timeField.getText().trim());
                graph.addRoute(src, dst, dist, mins, true);
                refreshGraph();
                matrixArea.setText(graph.getAdjacencyMatrix().getFormattedMatrix());
            }
        });

        srcCombo.getItems().addAll("Central Blood Bank", "City General Hospital", "Metro Trauma Center", "St. Jude Community Clinic", "Red Cross Regional Hub", "North Care Emergency Center");
        dstCombo.getItems().addAll("Central Blood Bank", "City General Hospital", "Metro Trauma Center", "St. Jude Community Clinic", "Red Cross Regional Hub", "North Care Emergency Center");
        srcCombo.setValue("City General Hospital");
        dstCombo.setValue("Metro Trauma Center");

        addRouteBox.getChildren().addAll(
                new Label("Origin:"), srcCombo,
                new Label("Destination:"), dstCombo,
                new Label("Distance (km):"), distField,
                new Label("Transit (mins):"), timeField,
                addRouteBtn
        );

        container.getChildren().addAll(matrixTitle, matrixDesc, matrixArea, addRouteBox);
        return container;
    }

    private void refreshGraph() {
        graphNodesLabel.setText(String.valueOf(graph.getNodeCount()));
        graphEdgesLabel.setText(String.valueOf(graph.getEdgeCount()));

        List<String> nodeNames = new java.util.ArrayList<>();
        for (HospitalNetworkGraph.HospitalNode n : graph.getAllNodes()) {
            nodeNames.add(n.centerName);
        }

        startHospitalCombo.getItems().clear();
        startHospitalCombo.getItems().addAll(nodeNames);
        if (!nodeNames.isEmpty()) startHospitalCombo.setValue(nodeNames.get(0));

        nearestStartCombo.getItems().clear();
        nearestStartCombo.getItems().addAll(nodeNames);
        if (!nodeNames.isEmpty()) nearestStartCombo.setValue(nodeNames.get(0));

        if (matrixArea != null) {
            matrixArea.setText(graph.getAdjacencyMatrix().getFormattedMatrix());
        }
    }

    private void setGraphStatus(String msg, String color) {
        graphStatusLabel.setText(msg);
        graphStatusLabel.setStyle("-fx-text-fill: " + color + ";");
    }

    private void refreshAll() {
        refreshBst();
        refreshGraph();
        runInorderTraversal();
    }

    private Button createStyledButton(String text, String color) {
        Button btn = new Button(text);
        btn.setStyle("-fx-background-color: " + color + "; -fx-text-fill: white; -fx-font-weight: bold; " +
                "-fx-padding: 7 14; -fx-border-radius: 4; -fx-background-radius: 4; -fx-cursor: hand;");
        return btn;
    }
}
