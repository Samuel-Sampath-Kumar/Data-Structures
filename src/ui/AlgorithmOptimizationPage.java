package ui;

import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.*;
import javafx.scene.layout.*;
import javafx.scene.paint.Color;
import javafx.scene.text.Font;
import javafx.scene.text.FontWeight;
import utils.AlgorithmicProblemSolver;
import utils.DatabaseManager;
import utils.HospitalNetworkGraph;
import utils.InventoryManager;

import java.util.*;

/**
 * Phase 4: Emergency Logistics & Algorithmic Optimization (CLO3)
 * Provides practical clinical tools and interactive visual solvers for:
 * 1. Greedy Paradigm: Dijkstra's Algorithm for Emergency Transit Route Optimization.
 * 2. Dynamic Programming Paradigm: 0/1 Knapsack for Emergency Transit Cooler Packing.
 * 3. Backtracking Paradigm: Multi-Patient Transfusion Matching under Constraint Satisfaction.
 *
 * All blood volume references adhere to the clinical standard: 1 unit = 350 ml.
 */
public class AlgorithmOptimizationPage {
    private final String username;

    private final HospitalNetworkGraph networkGraph;
    private List<AlgorithmicProblemSolver.BloodBagItem> coolerBags = new ArrayList<>();
    private List<AlgorithmicProblemSolver.PatientRequisition> patientQueue = new ArrayList<>();

    // Tab 1 Controls (Dijkstra)
    private ComboBox<String> originCombo;
    private ComboBox<String> destCombo;
    private TextArea dijkstraOutputArea;
    private Label dijkstraMetricsLabel;

    // Tab 2 Controls (Knapsack)
    private TextField coolerCapacityField;
    private TextArea knapsackOutputArea;
    private Label knapsackMetricsLabel;

    // Tab 3 Controls (Backtracking)
    private TextArea matchingOutputArea;
    private Label matchingMetricsLabel;

    // KPI Summary Labels
    private Label networkNodesLabel;
    private Label coolerCapLabel;
    private Label criticalPatientsLabel;
    private Label unitStandardLabel;

    public AlgorithmOptimizationPage(String username) {
        this.username = username != null ? username : "User";
        this.networkGraph = HospitalNetworkGraph.getInstance();
        loadData();
    }

    private void loadData() {
        coolerBags = DatabaseManager.loadCoolerItems();
        patientQueue = DatabaseManager.loadPatientRequisitions();
    }

    public VBox createDashboardContent() {
        VBox content = new VBox(16);
        content.setPadding(new Insets(25));
        content.setStyle("-fx-background-color: #ffffff;");

        // Header Title & Description
        Label title = new Label("Emergency Logistics & Algorithmic Optimization");
        title.setFont(Font.font("Segoe UI", FontWeight.BOLD, 22));
        title.setTextFill(Color.web("#2c3e50"));

        Label description = new Label(
                "Greedy route dispatching, Dynamic Programming transit cooler packing, and Backtracking constraint satisfaction matching."
        );
        description.setFont(Font.font("Segoe UI", 13));
        description.setTextFill(Color.web("#666666"));

        // KPI Summary Bar
        HBox kpiBar = createKpiBar();

        // Tab Navigation
        TabPane tabPane = new TabPane();
        tabPane.setTabClosingPolicy(TabPane.TabClosingPolicy.UNAVAILABLE);
        VBox.setVgrow(tabPane, Priority.ALWAYS);

        Tab dijkstraTab = new Tab("1. Route Dispatch (Dijkstra - Greedy)", createDijkstraView());
        Tab knapsackTab = new Tab("2. Cooler Packing (0/1 Knapsack - DP)", createKnapsackView());
        Tab matchingTab = new Tab("3. Transfusion Matching (Backtracking)", createMatchingView());

        tabPane.getTabs().addAll(dijkstraTab, knapsackTab, matchingTab);

        content.getChildren().addAll(title, description, kpiBar, tabPane);

        updateKpis();
        return content;
    }

    private HBox createKpiBar() {
        HBox box = new HBox(15);
        box.setPadding(new Insets(4, 0, 8, 0));

        networkNodesLabel = new Label("0");
        coolerCapLabel = new Label("2100 ml (6u)");
        criticalPatientsLabel = new Label("0");
        unitStandardLabel = new Label("1u = " + InventoryManager.ML_PER_UNIT + " ml");

        box.getChildren().addAll(
                createMiniCard("Connected Facilities", networkNodesLabel, "#2980b9"),
                createMiniCard("Transit Cooler Capacity", coolerCapLabel, "#8e44ad"),
                createMiniCard("Critical Requisitions", criticalPatientsLabel, "#c0392b"),
                createMiniCard("Clinical Unit Standard", unitStandardLabel, "#d35400")
        );
        return box;
    }

    private VBox createMiniCard(String title, Label valueLabel, String color) {
        VBox card = new VBox(4);
        card.setPadding(new Insets(10, 14, 10, 14));
        card.setPrefWidth(220);
        card.setStyle("-fx-background-color: " + color + "; -fx-background-radius: 8; -fx-border-radius: 8;");

        Label t = new Label(title);
        t.setFont(Font.font("Segoe UI", FontWeight.BOLD, 11));
        t.setTextFill(Color.web("#ffffffcc"));

        valueLabel.setFont(Font.font("Segoe UI", FontWeight.BOLD, 20));
        valueLabel.setTextFill(Color.WHITE);

        card.getChildren().addAll(t, valueLabel);
        return card;
    }

    private void updateKpis() {
        networkNodesLabel.setText(String.valueOf(networkGraph.getNodeCount()));
        criticalPatientsLabel.setText(String.valueOf(patientQueue.size()));
        unitStandardLabel.setText("1u = " + InventoryManager.ML_PER_UNIT + " ml");
    }

    // =========================================================================
    // TAB 1: DIJKSTRA'S SHORTEST PATH EMERGENCY ROUTE OPTIMIZATION
    // =========================================================================

    private VBox createDijkstraView() {
        VBox container = new VBox(14);
        container.setPadding(new Insets(18));

        HBox toolbar = new HBox(10);
        toolbar.setAlignment(Pos.CENTER_LEFT);

        Label originLabel = new Label("Dispatch Origin:");
        originLabel.setFont(Font.font("Segoe UI", FontWeight.BOLD, 12));

        originCombo = new ComboBox<>();
        destCombo = new ComboBox<>();

        populateFacilityCombos();

        Label destLabel = new Label("Destination Center:");
        destLabel.setFont(Font.font("Segoe UI", FontWeight.BOLD, 12));

        Button routeBtn = createStyledButton("⚡ Calculate Minimum Route (Dijkstra)", "#2980b9");
        routeBtn.setOnAction(e -> handleDijkstraCalculation());

        toolbar.getChildren().addAll(originLabel, originCombo, destLabel, destCombo, routeBtn);

        dijkstraMetricsLabel = new Label("Select dispatch origin and destination to compute minimum transit distance and time.");
        dijkstraMetricsLabel.setFont(Font.font("Segoe UI", FontWeight.BOLD, 12));
        dijkstraMetricsLabel.setTextFill(Color.web("#2c3e50"));

        dijkstraOutputArea = new TextArea();
        dijkstraOutputArea.setFont(Font.font("Consolas", 12));
        dijkstraOutputArea.setEditable(false);
        dijkstraOutputArea.setPrefHeight(360);
        dijkstraOutputArea.setStyle("-fx-control-inner-background: #fdfdfd; -fx-border-color: #e0e0e0;");

        container.getChildren().addAll(toolbar, dijkstraMetricsLabel, dijkstraOutputArea);
        return container;
    }

    private void populateFacilityCombos() {
        List<String> names = new ArrayList<>(networkGraph.getNodeMap().keySet());
        originCombo.getItems().setAll(names);
        destCombo.getItems().setAll(names);

        if (!names.isEmpty()) {
            originCombo.setValue(names.get(0));
            destCombo.setValue(names.size() > 1 ? names.get(names.size() - 1) : names.get(0));
        }
    }

    private void handleDijkstraCalculation() {
        String origin = originCombo.getValue();
        String dest = destCombo.getValue();

        if (origin == null || dest == null) {
            dijkstraMetricsLabel.setText("Please select both origin and destination facilities.");
            return;
        }

        AlgorithmicProblemSolver.DijkstraResult res =
                AlgorithmicProblemSolver.dijkstraShortestRoute(networkGraph, origin, dest);

        dijkstraMetricsLabel.setText(String.format("Optimal Route Found: %.1f km | Est. Transit Time: %d mins",
                res.totalDistanceKm, res.estimatedTransitMinutes));

        StringBuilder sb = new StringBuilder();
        sb.append(res.dispatchLog).append("\n");
        sb.append("----------------------------------------------------------------------------------------\n");
        sb.append(String.format("RECOMMENDED DISPATCH PATH: %s\n", res.getPathString()));
        sb.append(String.format("TOTAL DISTANCE: %.1f km  |  TRANSIT TIME: %d mins\n", res.totalDistanceKm, res.estimatedTransitMinutes));
        sb.append("----------------------------------------------------------------------------------------\n");

        dijkstraOutputArea.setText(sb.toString());
    }

    // =========================================================================
    // TAB 2: 0/1 KNAPSACK FOR TRANSIT COOLERS
    // =========================================================================

    private VBox createKnapsackView() {
        VBox container = new VBox(14);
        container.setPadding(new Insets(18));

        HBox toolbar = new HBox(12);
        toolbar.setAlignment(Pos.CENTER_LEFT);

        Label capLabel = new Label("Cooler Capacity (ml):");
        capLabel.setFont(Font.font("Segoe UI", FontWeight.BOLD, 12));

        coolerCapacityField = new TextField("2100");
        coolerCapacityField.setPrefWidth(90);

        Label unitHint = new Label(String.format("(e.g., 2100 ml = 6 units @ %d ml/unit)", InventoryManager.ML_PER_UNIT));
        unitHint.setFont(Font.font("Segoe UI", 12));
        unitHint.setTextFill(Color.web("#666666"));

        Button solveKnapsackBtn = createStyledButton("📦 Solve Optimal Cooler Packing (0/1 Knapsack)", "#8e44ad");
        solveKnapsackBtn.setOnAction(e -> handleKnapsackSolve());

        toolbar.getChildren().addAll(capLabel, coolerCapacityField, unitHint, solveKnapsackBtn);

        knapsackMetricsLabel = new Label("Candidate blood bags ready. Click button to maximize clinical urgency value under capacity constraint.");
        knapsackMetricsLabel.setFont(Font.font("Segoe UI", FontWeight.BOLD, 12));
        knapsackMetricsLabel.setTextFill(Color.web("#2c3e50"));

        knapsackOutputArea = new TextArea();
        knapsackOutputArea.setFont(Font.font("Consolas", 12));
        knapsackOutputArea.setEditable(false);
        knapsackOutputArea.setPrefHeight(360);
        knapsackOutputArea.setStyle("-fx-control-inner-background: #fdfdfd; -fx-border-color: #e0e0e0;");

        displayCandidateBagsInitial();

        container.getChildren().addAll(toolbar, knapsackMetricsLabel, knapsackOutputArea);
        return container;
    }

    private void displayCandidateBagsInitial() {
        StringBuilder sb = new StringBuilder();
        sb.append("=== AVAILABLE CANDIDATE BLOOD BAGS FOR EMERGENCY TRANSIT COOLER ===\n");
        sb.append(String.format("%-8s | %-12s | %-20s | %-16s | %-32s\n",
                "Bag ID", "Blood Group", "Volume ml (Units)", "Urgency Score", "Clinical Notes"));
        sb.append(new String(new char[95]).replace('\0', '-')).append("\n");

        for (AlgorithmicProblemSolver.BloodBagItem item : coolerBags) {
            double units = (double) item.volumeMl / InventoryManager.ML_PER_UNIT;
            sb.append(String.format("%-8s | %-12s | %-6d ml (%-4.1f units) | %-4d / 100        | %s\n",
                    item.bagId, item.bloodType, item.volumeMl, units, item.urgencyScore, item.notes));
        }

        sb.append("\nTotal Candidate Bags Available: ").append(coolerBags.size())
                .append(" (Standard: 1 unit = ").append(InventoryManager.ML_PER_UNIT).append(" ml)\n");
        knapsackOutputArea.setText(sb.toString());
    }

    private void handleKnapsackSolve() {
        int cap;
        try {
            cap = Integer.parseInt(coolerCapacityField.getText().trim());
            if (cap <= 0) cap = 2100;
        } catch (NumberFormatException e) {
            cap = 2100;
            coolerCapacityField.setText("2100");
        }

        coolerCapLabel.setText(String.format("%d ml (%.1fu)", cap, (double) cap / InventoryManager.ML_PER_UNIT));

        AlgorithmicProblemSolver.KnapsackResult res =
                AlgorithmicProblemSolver.solveTransitCoolerKnapsack(coolerBags, cap);

        knapsackMetricsLabel.setText(String.format("Knapsack DP Solved: Packed %d bags (%d ml / %.1f units) | Max Clinical Score: %d",
                res.selectedBags.size(), res.totalPackedVolumeMl, res.getPackedUnits(), res.totalUrgencyScore));

        StringBuilder sb = new StringBuilder();
        sb.append(res.computationLog).append("\n");
        sb.append("----------------------------------------------------------------------------------------\n");
        sb.append("SELECTED BLOOD BAGS TO LOAD INTO TEMPERATURE-CONTROLLED COOLER:\n");
        sb.append("----------------------------------------------------------------------------------------\n");

        int idx = 1;
        for (AlgorithmicProblemSolver.BloodBagItem bag : res.selectedBags) {
            double units = (double) bag.volumeMl / InventoryManager.ML_PER_UNIT;
            sb.append(String.format("#%d. %s  |  Group: %-4s  |  Volume: %4d ml (%.1f units, 1u=%dml)  |  Priority Score: %d/100  |  %s\n",
                    idx++, bag.bagId, bag.bloodType, bag.volumeMl, units, InventoryManager.ML_PER_UNIT, bag.urgencyScore, bag.notes));
        }
        sb.append("----------------------------------------------------------------------------------------\n");
        sb.append(String.format("TOTAL PACKED VOLUME: %d ml / %d ml capacity (%.1f%% cooler utilization)\n",
                res.totalPackedVolumeMl, res.maxCapacityMl, (double) res.totalPackedVolumeMl / res.maxCapacityMl * 100.0));
        sb.append(String.format("MAX LIFE-SAVING URGENCY VALUE: %d points\n", res.totalUrgencyScore));

        knapsackOutputArea.setText(sb.toString());
    }

    // =========================================================================
    // TAB 3: BACKTRACKING MULTI-PATIENT TRANSFUSION MATCHING
    // =========================================================================

    private VBox createMatchingView() {
        VBox container = new VBox(14);
        container.setPadding(new Insets(18));

        HBox toolbar = new HBox(12);
        toolbar.setAlignment(Pos.CENTER_LEFT);

        Button solveMatchingBtn = createStyledButton("🧩 Solve Conflict-Free Matching (Backtracking)", "#27ae60");
        solveMatchingBtn.setOnAction(e -> handleMatchingSolve());

        Button reloadQueueBtn = createStyledButton("↻ Reload Requisitions", "#34495e");
        reloadQueueBtn.setOnAction(e -> {
            patientQueue = DatabaseManager.loadPatientRequisitions();
            displayPatientQueueInitial();
            matchingMetricsLabel.setText("Patient requisitions reloaded.");
        });

        toolbar.getChildren().addAll(solveMatchingBtn, reloadQueueBtn);

        matchingMetricsLabel = new Label("Requisition queue ready. Click button to compute optimal conflict-free matching.");
        matchingMetricsLabel.setFont(Font.font("Segoe UI", FontWeight.BOLD, 12));
        matchingMetricsLabel.setTextFill(Color.web("#2c3e50"));

        matchingOutputArea = new TextArea();
        matchingOutputArea.setFont(Font.font("Consolas", 12));
        matchingOutputArea.setEditable(false);
        matchingOutputArea.setPrefHeight(360);
        matchingOutputArea.setStyle("-fx-control-inner-background: #fdfdfd; -fx-border-color: #e0e0e0;");

        displayPatientQueueInitial();

        container.getChildren().addAll(toolbar, matchingMetricsLabel, matchingOutputArea);
        return container;
    }

    private void displayPatientQueueInitial() {
        StringBuilder sb = new StringBuilder();
        sb.append("=== COMPETING EMERGENCY PATIENT REQUISITION QUEUE ===\n");
        sb.append(String.format("%-10s | %-20s | %-12s | %-22s | %-16s\n",
                "Ticket ID", "Patient Name", "Blood Group", "Units Required", "Priority Rank"));
        sb.append(new String(new char[90]).replace('\0', '-')).append("\n");

        for (AlgorithmicProblemSolver.PatientRequisition req : patientQueue) {
            String rankDesc = req.priorityRank == 1 ? "Rank 1 (Critical)" :
                    (req.priorityRank == 2 ? "Rank 2 (High)" : "Rank 3 (Normal)");
            sb.append(String.format("%-10s | %-20s | %-12s | %d unit(s) [%4d ml]     | %s\n",
                    req.patientId, req.patientName, req.bloodType, req.unitsRequired,
                    req.unitsRequired * InventoryManager.ML_PER_UNIT, rankDesc));
        }

        sb.append("\nNote: Standard blood unit standard: 1 unit = ").append(InventoryManager.ML_PER_UNIT).append(" ml.\n");
        matchingOutputArea.setText(sb.toString());
    }

    private void handleMatchingSolve() {
        // Collect current inventory stock in units
        Map<String, Integer> stockUnits = new HashMap<>();
        stockUnits.put("O-", 2);
        stockUnits.put("O+", 3);
        stockUnits.put("A-", 1);
        stockUnits.put("A+", 4);
        stockUnits.put("B-", 1);
        stockUnits.put("B+", 2);
        stockUnits.put("AB-", 1);
        stockUnits.put("AB+", 3);

        AlgorithmicProblemSolver.BacktrackingResult res =
                AlgorithmicProblemSolver.solvePatientMatching(patientQueue, stockUnits);

        matchingMetricsLabel.setText(String.format("Backtracking Solved: Fulfilled %d / %d patients in %d decision/pruning steps.",
                res.totalFulfilledPatients, patientQueue.size(), res.totalBacktrackSteps));

        StringBuilder sb = new StringBuilder();
        sb.append(res.decisionTreeLog).append("\n");
        sb.append("----------------------------------------------------------------------------------------\n");
        sb.append("OPTIMAL CONFLICT-FREE PATIENT TRANSFUSION ASSIGNMENTS:\n");
        sb.append("----------------------------------------------------------------------------------------\n");

        int idx = 1;
        for (AlgorithmicProblemSolver.MatchingAssignment a : res.assignments) {
            int volMl = a.unitsAllocated * InventoryManager.ML_PER_UNIT;
            String typeNote = a.isUniversalDonorMatch ? "[Cross-Group Compatible]" : "[Exact Match]";
            sb.append(String.format("#%d. Patient: %-18s (Needs %-3s) ➔ Allocated: %d unit(s) [%d ml, 1u=%dml] of %-3s %s\n",
                    idx++, a.patient.patientName, a.patient.bloodType, a.unitsAllocated, volMl, InventoryManager.ML_PER_UNIT,
                    a.allocatedBloodType, typeNote));
        }

        if (!res.unfulfilledPatients.isEmpty()) {
            sb.append("\nUNFULFILLED PATIENTS DUE TO SCARCITY:\n");
            for (AlgorithmicProblemSolver.PatientRequisition u : res.unfulfilledPatients) {
                sb.append(String.format(" • %s (%s, Required %du) - Priority Rank %d\n",
                        u.patientName, u.bloodType, u.unitsRequired, u.priorityRank));
            }
        }

        matchingOutputArea.setText(sb.toString());
    }

    private Button createStyledButton(String text, String color) {
        Button btn = new Button(text);
        btn.setStyle("-fx-padding: 8 14; -fx-font-size: 12; -fx-font-weight: bold; " +
                "-fx-background-color: " + color + "; -fx-text-fill: white; " +
                "-fx-background-radius: 6; -fx-cursor: hand;");
        return btn;
    }
}
