package ui;

import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.*;
import javafx.scene.layout.*;
import javafx.scene.paint.Color;
import javafx.scene.text.Font;
import javafx.scene.text.FontWeight;
import utils.DonationManager;
import utils.InventoryManager;
import utils.SearchAndSortEngine;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/**
 * Phase 3: Search & Sort Analytics Dashboard (CLO2)
 * Provides practical clinical tools and empirical algorithmic benchmarking for:
 * 1. Multi-attribute linear search & indexed binary search.
 * 2. Stable merge sort, fast in-place quick sort, and adaptive insertion sort.
 * 3. Comparative runtime and operation benchmarks.
 *
 * All blood volume references adhere to the clinical standard: 1 unit = 350 ml.
 */
public class SearchSortPage {
    private final String username;

    // Working dataset
    private List<DonationManager.DonationRecord> donorRecords = new ArrayList<>();

    // Controls for Tab 1 (Search)
    private TextField searchField;
    private ComboBox<String> attributeCombo;
    private TextArea searchOutputArea;
    private Label searchMetricsLabel;

    // Controls for Tab 2 (Sort)
    private ComboBox<String> sortKeyCombo;
    private ComboBox<String> algorithmCombo;
    private TextArea sortOutputArea;
    private Label sortMetricsLabel;

    // KPI Summary Labels
    private Label totalRecordsLabel;
    private Label searchSpeedLabel;
    private Label lastSortLabel;
    private Label unitStandardLabel;

    public SearchSortPage(String username) {
        this.username = username != null ? username : "User";
        loadData();
    }

    private void loadData() {
        donorRecords = DonationManager.getDonationRecords();
        if (donorRecords.isEmpty()) {
            DonationManager.recordDonation("Central Reserve Donor", "O+", 1050);
            DonationManager.recordDonation("Alpha Volunteer", "A+", 700);
            DonationManager.recordDonation("Universal Donor X", "O-", 350);
            DonationManager.recordDonation("Beta Contributor", "B-", 350);
            DonationManager.recordDonation("Zeta Benefactor", "AB+", 1400);
            donorRecords = DonationManager.getDonationRecords();
        }
    }

    public VBox createDashboardContent() {
        VBox content = new VBox(16);
        content.setPadding(new Insets(25));
        content.setStyle("-fx-background-color: #ffffff;");

        // Header Title & Description
        Label title = new Label("Record Search & Sorting Analytics");
        title.setFont(Font.font("Segoe UI", FontWeight.BOLD, 22));
        title.setTextFill(Color.web("#2c3e50"));

        Label description = new Label(
                "High-speed donor indexing, multi-attribute querying, and divide-and-conquer inventory ranking with empirical performance benchmarking."
        );
        description.setFont(Font.font("Segoe UI", 13));
        description.setTextFill(Color.web("#666666"));

        // KPI Summary Bar
        HBox kpiBar = createKpiBar();

        // Tab Navigation
        TabPane tabPane = new TabPane();
        tabPane.setTabClosingPolicy(TabPane.TabClosingPolicy.UNAVAILABLE);
        VBox.setVgrow(tabPane, Priority.ALWAYS);

        Tab searchTab = new Tab("1. Multi-Attribute Search & Comparative Benchmark", createSearchView());
        Tab sortTab = new Tab("2. Directory Sorting & Performance Benchmark", createSortView());

        tabPane.getTabs().addAll(searchTab, sortTab);

        content.getChildren().addAll(title, description, kpiBar, tabPane);

        updateKpis();
        return content;
    }

    private HBox createKpiBar() {
        HBox box = new HBox(15);
        box.setPadding(new Insets(4, 0, 8, 0));

        totalRecordsLabel = new Label("0");
        searchSpeedLabel = new Label("O(log n)");
        lastSortLabel = new Label("Alphabetical");
        unitStandardLabel = new Label(InventoryManager.ML_PER_UNIT + " ml");

        box.getChildren().addAll(
                createMiniCard("Searchable Donors", totalRecordsLabel, "#2980b9"),
                createMiniCard("Index Search Time", searchSpeedLabel, "#8e44ad"),
                createMiniCard("Active Sort Order", lastSortLabel, "#27ae60"),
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
        totalRecordsLabel.setText(String.valueOf(donorRecords.size()));
        unitStandardLabel.setText("1u = " + InventoryManager.ML_PER_UNIT + " ml");
    }

    // =========================================================================
    // TAB 1: MULTI-ATTRIBUTE SEARCH & BENCHMARK
    // =========================================================================

    private VBox createSearchView() {
        VBox container = new VBox(14);
        container.setPadding(new Insets(18));

        // Toolbar: Search Inputs & Controls
        HBox searchToolbar = new HBox(10);
        searchToolbar.setAlignment(Pos.CENTER_LEFT);

        Label searchLabel = new Label("Query:");
        searchLabel.setFont(Font.font("Segoe UI", FontWeight.BOLD, 12));

        searchField = new TextField();
        searchField.setPromptText("Enter donor name, blood type, or min ml...");
        searchField.setPrefWidth(260);

        attributeCombo = new ComboBox<>();
        attributeCombo.getItems().addAll("Donor Name", "Blood Group", "Minimum Volume (ml)", "Minimum Donations");
        attributeCombo.setValue("Donor Name");
        attributeCombo.setPrefWidth(180);

        Button linearSearchBtn = createStyledButton("⚡ Linear Search O(n)", "#34495e");
        Button binarySearchBtn = createStyledButton("⚡ Binary Search O(log n)", "#2980b9");
        Button compareBtn = createStyledButton("📊 Run Side-by-Side Benchmark", "#8e44ad");

        linearSearchBtn.setOnAction(e -> handleLinearSearch());
        binarySearchBtn.setOnAction(e -> handleBinarySearch());
        compareBtn.setOnAction(e -> handleSearchBenchmark());

        searchToolbar.getChildren().addAll(searchLabel, searchField, attributeCombo, linearSearchBtn, binarySearchBtn, compareBtn);

        // Search Status / Metrics Banner
        searchMetricsLabel = new Label("Ready to search. Select query and click an algorithm to evaluate.");
        searchMetricsLabel.setFont(Font.font("Segoe UI", FontWeight.BOLD, 12));
        searchMetricsLabel.setTextFill(Color.web("#2c3e50"));

        // Output Area
        searchOutputArea = new TextArea();
        searchOutputArea.setFont(Font.font("Consolas", 12));
        searchOutputArea.setEditable(false);
        searchOutputArea.setPrefHeight(360);
        searchOutputArea.setStyle("-fx-control-inner-background: #fdfdfd; -fx-border-color: #e0e0e0;");

        // Initial preview of all donors
        displayAllDonorsInitial();

        container.getChildren().addAll(searchToolbar, searchMetricsLabel, searchOutputArea);
        return container;
    }

    private void displayAllDonorsInitial() {
        StringBuilder sb = new StringBuilder();
        sb.append(String.format("%-6s | %-28s | %-12s | %-22s | %-16s\n",
                "Record", "Donor Name", "Blood Group", "Total Volume", "Donation Count"));
        sb.append(new String(new char[95]).replace('\0', '-')).append("\n");

        int idx = 1;
        for (DonationManager.DonationRecord r : donorRecords) {
            double units = (double) r.totalAmountMl / InventoryManager.ML_PER_UNIT;
            sb.append(String.format("#%-5d | %-28s | %-12s | %-6d ml (%-4.1f units) | %d donation(s)\n",
                    idx++, r.donorName, r.bloodType, r.totalAmountMl, units, r.donationCount));
        }
        sb.append("\nTotal registered donors: ").append(donorRecords.size())
                .append(" (Standard: 1 unit = ").append(InventoryManager.ML_PER_UNIT).append(" ml)\n");
        searchOutputArea.setText(sb.toString());
    }

    private void handleLinearSearch() {
        String query = searchField.getText().trim();
        if (query.isEmpty()) {
            searchMetricsLabel.setText("Please enter a search query.");
            return;
        }

        String attr = attributeCombo.getValue();
        SearchAndSortEngine.SearchResult<DonationManager.DonationRecord> res =
                SearchAndSortEngine.linearSearch(donorRecords, query, attr);

        searchMetricsLabel.setText(String.format("Linear Search Completed: Found %d match(es) in %d comparisons (%.2f μs).",
                res.results.size(), res.comparisons, res.getExecutionTimeMicros()));

        displaySearchResults(res.results, res.algorithmName, res.comparisons, res.getExecutionTimeMicros());
    }

    private void handleBinarySearch() {
        String query = searchField.getText().trim();
        if (query.isEmpty()) {
            searchMetricsLabel.setText("Please enter a donor name to perform Binary Search.");
            return;
        }

        SearchAndSortEngine.SearchResult<DonationManager.DonationRecord> res =
                SearchAndSortEngine.binarySearchByName(donorRecords, query);

        searchMetricsLabel.setText(String.format("Binary Search Completed: Found %d match(es) in %d comparisons (%.2f μs).",
                res.results.size(), res.comparisons, res.getExecutionTimeMicros()));

        displaySearchResults(res.results, res.algorithmName, res.comparisons, res.getExecutionTimeMicros());
    }

    private void handleSearchBenchmark() {
        String query = searchField.getText().trim();
        if (query.isEmpty()) {
            if (!donorRecords.isEmpty()) {
                query = donorRecords.get(0).donorName;
                searchField.setText(query);
            } else {
                searchMetricsLabel.setText("Please enter a query to run benchmark.");
                return;
            }
        }

        SearchAndSortEngine.SearchComparisonReport report =
                SearchAndSortEngine.compareSearchByName(donorRecords, query);

        searchMetricsLabel.setText("Search Benchmark Finished: Comparing Linear vs Binary Search complexity.");

        StringBuilder sb = new StringBuilder();
        sb.append("========================================================================================\n");
        sb.append("              EMPIRICAL SEARCH ALGORITHM BENCHMARK REPORT                               \n");
        sb.append("========================================================================================\n\n");
        sb.append(report.summaryMessage).append("\n\n");
        sb.append("----------------------------------------------------------------------------------------\n");
        sb.append(String.format("%-25s | %-16s | %-18s | %-15s\n",
                "Algorithm", "Time (μs)", "Comparisons Count", "Complexity"));
        sb.append("----------------------------------------------------------------------------------------\n");
        sb.append(String.format("%-25s | %-16.2f | %-18d | %-15s\n",
                "Linear Search", report.linearResult.getExecutionTimeMicros(), report.linearResult.comparisons, "O(n)"));
        sb.append(String.format("%-25s | %-16.2f | %-18d | %-15s\n",
                "Binary Search", report.binaryResult.getExecutionTimeMicros(), report.binaryResult.comparisons, "O(log n)"));
        sb.append("----------------------------------------------------------------------------------------\n\n");

        sb.append("Matched Donor Records (").append(report.binaryResult.results.size()).append("):\n");
        for (DonationManager.DonationRecord r : report.binaryResult.results) {
            double units = (double) r.totalAmountMl / InventoryManager.ML_PER_UNIT;
            sb.append(String.format(" • %s [%s] - %d ml (%.1f units, 1u=%dml), %d donations\n",
                    r.donorName, r.bloodType, r.totalAmountMl, units, InventoryManager.ML_PER_UNIT, r.donationCount));
        }

        searchOutputArea.setText(sb.toString());
    }

    private void displaySearchResults(List<DonationManager.DonationRecord> results, String algoName, int comparisons, double timeMicros) {
        StringBuilder sb = new StringBuilder();
        sb.append(String.format("=== SEARCH RESULTS: %s ===\n", algoName));
        sb.append(String.format("Comparisons Executed: %d | Time Elapsed: %.2f μs | Matches Found: %d\n\n",
                comparisons, timeMicros, results.size()));

        if (results.isEmpty()) {
            sb.append("No matching donor records found for the given criteria.\n");
        } else {
            sb.append(String.format("%-6s | %-28s | %-12s | %-22s | %-16s\n",
                    "Match", "Donor Name", "Blood Group", "Total Volume", "Donation Count"));
            sb.append(new String(new char[95]).replace('\0', '-')).append("\n");

            int idx = 1;
            for (DonationManager.DonationRecord r : results) {
                double units = (double) r.totalAmountMl / InventoryManager.ML_PER_UNIT;
                sb.append(String.format("#%-5d | %-28s | %-12s | %-6d ml (%-4.1f units) | %d donation(s)\n",
                        idx++, r.donorName, r.bloodType, r.totalAmountMl, units, r.donationCount));
            }
        }

        searchOutputArea.setText(sb.toString());
    }

    // =========================================================================
    // TAB 2: DIRECTORY SORTING & PERFORMANCE BENCHMARK
    // =========================================================================

    private VBox createSortView() {
        VBox container = new VBox(14);
        container.setPadding(new Insets(18));

        // Toolbar: Sorting Controls
        HBox sortToolbar = new HBox(10);
        sortToolbar.setAlignment(Pos.CENTER_LEFT);

        Label keyLabel = new Label("Sort By:");
        keyLabel.setFont(Font.font("Segoe UI", FontWeight.BOLD, 12));

        sortKeyCombo = new ComboBox<>();
        sortKeyCombo.getItems().addAll(
                "Donor Name (A-Z)",
                "Donor Name (Z-A)",
                "Total Blood Volume (High to Low)",
                "Total Blood Volume (Low to High)",
                "Donation Count (High to Low)"
        );
        sortKeyCombo.setValue("Donor Name (A-Z)");
        sortKeyCombo.setPrefWidth(220);

        Label algoLabel = new Label("Algorithm:");
        algoLabel.setFont(Font.font("Segoe UI", FontWeight.BOLD, 12));

        algorithmCombo = new ComboBox<>();
        algorithmCombo.getItems().addAll(
                "Merge Sort (Stable O(n log n))",
                "Quick Sort (Fast In-Place O(n log n))",
                "Insertion Sort (Adaptive O(n²))"
        );
        algorithmCombo.setValue("Merge Sort (Stable O(n log n))");
        algorithmCombo.setPrefWidth(240);

        Button sortBtn = createStyledButton("⇅ Sort & Rank Directory", "#27ae60");
        Button benchmarkBtn = createStyledButton("🏁 Run 3-Way Sorting Benchmark", "#d35400");

        sortBtn.setOnAction(e -> handleSortExecution());
        benchmarkBtn.setOnAction(e -> handleSortBenchmark());

        sortToolbar.getChildren().addAll(keyLabel, sortKeyCombo, algoLabel, algorithmCombo, sortBtn, benchmarkBtn);

        // Sort Status / Metrics Banner
        sortMetricsLabel = new Label("Ready to sort. Select sorting key and algorithm to organize donor directory.");
        sortMetricsLabel.setFont(Font.font("Segoe UI", FontWeight.BOLD, 12));
        sortMetricsLabel.setTextFill(Color.web("#2c3e50"));

        // Output Area
        sortOutputArea = new TextArea();
        sortOutputArea.setFont(Font.font("Consolas", 12));
        sortOutputArea.setEditable(false);
        sortOutputArea.setPrefHeight(360);
        sortOutputArea.setStyle("-fx-control-inner-background: #fdfdfd; -fx-border-color: #e0e0e0;");

        container.getChildren().addAll(sortToolbar, sortMetricsLabel, sortOutputArea);
        return container;
    }

    private Comparator<DonationManager.DonationRecord> getSelectedComparator() {
        String key = sortKeyCombo.getValue();
        if (key == null) key = "Donor Name (A-Z)";

        switch (key) {
            case "Donor Name (Z-A)":
                return (a, b) -> b.donorName.compareToIgnoreCase(a.donorName);
            case "Total Blood Volume (High to Low)":
                return (a, b) -> Integer.compare(b.totalAmountMl, a.totalAmountMl);
            case "Total Blood Volume (Low to High)":
                return (a, b) -> Integer.compare(a.totalAmountMl, b.totalAmountMl);
            case "Donation Count (High to Low)":
                return (a, b) -> Integer.compare(b.donationCount, a.donationCount);
            case "Donor Name (A-Z)":
            default:
                return (a, b) -> a.donorName.compareToIgnoreCase(b.donorName);
        }
    }

    private void handleSortExecution() {
        String selectedAlgo = algorithmCombo.getValue();
        Comparator<DonationManager.DonationRecord> comp = getSelectedComparator();

        SearchAndSortEngine.SortResult<DonationManager.DonationRecord> res;
        if (selectedAlgo != null && selectedAlgo.contains("Quick Sort")) {
            res = SearchAndSortEngine.quickSort(donorRecords, comp);
        } else if (selectedAlgo != null && selectedAlgo.contains("Insertion Sort")) {
            res = SearchAndSortEngine.insertionSort(donorRecords, comp);
        } else {
            res = SearchAndSortEngine.mergeSort(donorRecords, comp);
        }

        lastSortLabel.setText(sortKeyCombo.getValue().split(" ")[0]);

        sortMetricsLabel.setText(String.format("Directory Sorted with %s: %d comparisons, %d swaps/shifts (%.2f μs).",
                res.algorithmName, res.comparisons, res.swaps, res.getExecutionTimeMicros()));

        StringBuilder sb = new StringBuilder();
        sb.append(String.format("=== SORTED DONOR DIRECTORY (%s) ===\n", res.algorithmName));
        sb.append(String.format("Key: %s | Comparisons: %d | Swaps/Writes: %d | Runtime: %.2f μs\n\n",
                sortKeyCombo.getValue(), res.comparisons, res.swaps, res.getExecutionTimeMicros()));

        sb.append(String.format("%-6s | %-28s | %-12s | %-22s | %-16s\n",
                "Rank", "Donor Name", "Blood Group", "Total Volume", "Donation Count"));
        sb.append(new String(new char[95]).replace('\0', '-')).append("\n");

        int rank = 1;
        for (DonationManager.DonationRecord r : res.sortedList) {
            double units = (double) r.totalAmountMl / InventoryManager.ML_PER_UNIT;
            sb.append(String.format("#%-5d | %-28s | %-12s | %-6d ml (%-4.1f units) | %d donation(s)\n",
                    rank++, r.donorName, r.bloodType, r.totalAmountMl, units, r.donationCount));
        }

        sb.append("\nNote: Clinical blood standard applied: 1 unit = ").append(InventoryManager.ML_PER_UNIT).append(" ml.\n");
        sortOutputArea.setText(sb.toString());
    }

    private void handleSortBenchmark() {
        Comparator<DonationManager.DonationRecord> comp = getSelectedComparator();
        SearchAndSortEngine.SortComparisonReport report = SearchAndSortEngine.compareSorting(donorRecords, comp);

        sortMetricsLabel.setText("3-Way Sorting Performance Benchmark Finished (Insertion vs Merge vs Quick).");

        StringBuilder sb = new StringBuilder();
        sb.append("========================================================================================\n");
        sb.append("             EMPIRICAL 3-WAY SORTING PERFORMANCE BENCHMARK REPORT                       \n");
        sb.append("========================================================================================\n\n");
        sb.append(report.summaryMessage).append("\n\n");
        sb.append("----------------------------------------------------------------------------------------\n");
        sb.append(String.format("%-25s | %-14s | %-16s | %-16s | %-12s\n",
                "Algorithm", "Time (μs)", "Comparisons", "Swaps / Writes", "Stability"));
        sb.append("----------------------------------------------------------------------------------------\n");
        sb.append(String.format("%-25s | %-14.2f | %-16d | %-16d | %-12s\n",
                "Insertion Sort", report.insertionSortResult.getExecutionTimeMicros(),
                report.insertionSortResult.comparisons, report.insertionSortResult.swaps, "Stable"));
        sb.append(String.format("%-25s | %-14.2f | %-16d | %-16d | %-12s\n",
                "Merge Sort", report.mergeSortResult.getExecutionTimeMicros(),
                report.mergeSortResult.comparisons, report.mergeSortResult.swaps, "Stable"));
        sb.append(String.format("%-25s | %-14.2f | %-16d | %-16d | %-12s\n",
                "Quick Sort", report.quickSortResult.getExecutionTimeMicros(),
                report.quickSortResult.comparisons, report.quickSortResult.swaps, "In-Place"));
        sb.append("----------------------------------------------------------------------------------------\n\n");

        sb.append("Top 5 Ranked Donors (Sorted Preview):\n");
        int count = Math.min(5, report.mergeSortResult.sortedList.size());
        for (int i = 0; i < count; i++) {
            DonationManager.DonationRecord r = report.mergeSortResult.sortedList.get(i);
            double units = (double) r.totalAmountMl / InventoryManager.ML_PER_UNIT;
            sb.append(String.format(" #%d. %s [%s] - %d ml (%.1f units), %d donations\n",
                    i + 1, r.donorName, r.bloodType, r.totalAmountMl, units, r.donationCount));
        }

        sortOutputArea.setText(sb.toString());
    }

    private Button createStyledButton(String text, String color) {
        Button btn = new Button(text);
        btn.setStyle("-fx-padding: 8 14; -fx-font-size: 12; -fx-font-weight: bold; " +
                "-fx-background-color: " + color + "; -fx-text-fill: white; " +
                "-fx-background-radius: 6; -fx-cursor: hand;");
        return btn;
    }
}
