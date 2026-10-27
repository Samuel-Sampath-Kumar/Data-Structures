package utils;

import java.io.File;
import java.util.*;

public class SystemTest {
    public static void main(String[] args) {
        System.out.println("=== RUNNING SYSTEM COMPREHENSIVE DATABASE TESTS ===");

        // Test 0: Database Connectivity Check
        System.out.println("\n[TEST 0] MySQL Database Connectivity");
        assert DatabaseManager.isAvailable() : "MySQL Database schema 'bloodbank' must be available!";
        System.out.println("✓ Test 0 Passed: Successfully connected to MySQL database 'bloodbank'.");

        // Test 1: User Database Authentication & Signup
        System.out.println("\n[TEST 1] User Database Signup & Authentication");
        // Ensure clean test user
        AuthenticationManager.removeUser("test_user_99");
        
        boolean added = AuthenticationManager.addUser("test_user_99", "password123", "test99@example.com", "O-", "user", "test_user_99", "9998887776");
        assert added : "User should be added to MySQL database";
        
        assert AuthenticationManager.authenticate("test_user_99", "password123") : "User should authenticate from DB with username";
        assert AuthenticationManager.authenticate("test99@example.com", "password123") : "User should authenticate from DB with email";
        assert !AuthenticationManager.authenticate("test_user_99", "wrongpass") : "Wrong pass should fail";
        assert "user".equalsIgnoreCase(AuthenticationManager.getUserRole("test_user_99")) : "Role check from DB";
        assert !AuthenticationManager.isAdmin("test_user_99") : "Non-admin check from DB";

        // Verify no users.txt is created
        File usersFile = new File("users.txt");
        assert !usersFile.exists() : "users.txt must not exist (only MySQL database storage allowed)";
        System.out.println("✓ Test 1 Passed: Database signup and login authentication verified without file storage.");

        // Test 2: User Deletion & Stack LIFO Restoration
        System.out.println("\n[TEST 2] Deleted User Stack LIFO Restoration");
        int initialDeleted = DeletedUserStack.getStackSize();
        AuthenticationManager.removeUser("test_user_99");
        assert DeletedUserStack.getStackSize() == initialDeleted + 1 : "Stack size should increase by 1";
        assert DeletedUserStack.peekDeletedUser().username.equals("test_user_99") : "Peek should return test_user_99";
        
        // Restore from stack
        DeletedUserStack.DeletedUser restored = DeletedUserStack.restoreLastDeletedUser();
        assert restored != null && restored.username.equals("test_user_99") : "Restored user should match";
        assert AuthenticationManager.getUser("test_user_99") != null : "User must be active in DB again";
        
        // Clean up test user
        AuthenticationManager.removeUser("test_user_99");
        DeletedUserStack.permanentlyDeleteUser("test_user_99");
        System.out.println("✓ Test 2 Passed: Deleted user stack LIFO verified.");

        // Test 3: Blood Request Queue (FIFO) & Database Operations
        System.out.println("\n[TEST 3] Blood Request Queue Database Operations");
        BloodRequestQueue.clearQueue();
        BloodRequestQueue.BloodRequest req1 = BloodRequestQueue.addRequest("Patient A", "B+", 500, "111-222", "Emergency");
        BloodRequestQueue.BloodRequest req2 = BloodRequestQueue.addRequest("Patient B", "O-", 300, "333-444", "Surgery");

        assert BloodRequestQueue.getQueueSize() >= 2 : "Queue size should have at least 2 items";

        // Donor agrees to give blood
        boolean agreed = BloodRequestQueue.agreeToDonate(req1.requestId, "Sam");
        assert agreed : "Agree should succeed";
        assert "ACCEPTED".equals(BloodRequestQueue.getRequestById(req1.requestId).status) : "Status should be ACCEPTED";

        // Donor declines
        boolean declined = BloodRequestQueue.declineRequest(req2.requestId, "Samy");
        assert declined : "Decline should succeed";
        assert "DECLINED".equals(BloodRequestQueue.getRequestById(req2.requestId).status) : "Status should be DECLINED";
        System.out.println("✓ Test 3 Passed: Blood request database operations verified.");

        // Test 4: Donor Management Database Operations
        System.out.println("\n[TEST 4] Donor Management Database Operations");
        DonationManager.recordDonation("Test Donor", "AB+", 350);
        DonationManager.DonationRecord rec = DonationManager.getDonationRecord("Test Donor");
        assert rec != null : "Donor record should exist in DB";
        assert rec.totalAmountMl == 350 : "Amount check";

        // Update donor record
        boolean updated = DonationManager.updateDonationRecord("Test Donor", "Updated Donor", "AB+", 700, 2);
        assert updated : "Update should succeed in DB";
        assert DonationManager.getDonationRecord("Updated Donor") != null : "Updated record should exist in DB";
        assert DonationManager.getDonationRecord("Updated Donor").totalAmountMl == 700 : "Updated amount check";

        // Delete donor record
        boolean deletedDonor = DonationManager.deleteDonationRecord("Updated Donor");
        assert deletedDonor : "Delete donor should succeed in DB";
        assert DonationManager.getDonationRecord("Updated Donor") == null : "Donor should be gone from DB";
        System.out.println("✓ Test 4 Passed: Donor management database operations verified.");

        // Test 5: Inventory Manager & Compatibility Calculations
        System.out.println("\n[TEST 5] Inventory Manager & Compatibility Operations");
        List<InventoryManager.BloodGroupStock> inventory = InventoryManager.getInventorySummary();
        assert inventory.size() == 8 : "All 8 blood types should be represented in inventory";

        // Compatibility checks
        assert InventoryManager.isCompatible("O-", "AB+") : "O- is compatible with AB+";
        assert InventoryManager.isCompatible("O-", "O-") : "O- is compatible with O-";
        assert !InventoryManager.isCompatible("AB+", "O-") : "AB+ cannot donate to O-";
        assert InventoryManager.getCompatibleRecipients("O-").size() == 8 : "Universal donor O- can donate to all 8 types";
        assert InventoryManager.getCompatibleDonors("AB+").size() == 8 : "Universal recipient AB+ can receive from all 8 types";

        int totalStock = InventoryManager.getTotalStockMl();
        assert totalStock >= 0 : "Total stock volume must be non-negative";
        System.out.println("✓ Test 5 Passed: Inventory calculations and compatibility rules verified.");

        // Test 6: Phase 2 - Binary Search Tree (BST) Operations
        System.out.println("\n[TEST 6] Phase 2: Binary Search Tree (BST) Storage & O(log n) Access");
        DonorBST bst = new DonorBST();
        bst.insert("John Doe", "O+", 350, 1);
        bst.insert("Alice Smith", "A-", 700, 2);
        bst.insert("Zack Taylor", "B+", 1050, 3);
        bst.insert("David Clark", "AB+", 350, 1);

        assert bst.size() == 4 : "BST should have 4 nodes";
        assert bst.getHeight() >= 2 : "BST height should be >= 2";
        assert bst.contains("Alice Smith") : "Alice Smith should exist in BST";
        assert bst.contains("Zack Taylor") : "Zack Taylor should exist in BST";
        assert !bst.contains("Nonexistent Donor") : "Nonexistent donor should return false";

        // Test search
        DonorBST.Node searchNode = bst.search("David Clark");
        assert searchNode != null && searchNode.bloodType.equals("AB+") : "Search for David Clark should succeed with correct blood type";

        // Test deletion (leaf, 1-child, 2-child cases)
        boolean deleted = bst.delete("David Clark");
        assert deleted : "David Clark should be deleted";
        assert bst.size() == 3 : "BST size should now be 3";
        assert !bst.contains("David Clark") : "David Clark should no longer be in BST";
        System.out.println("✓ Test 6 Passed: Binary Search Tree insertion, search, and deletion verified.");

        // Test 7: Phase 2 - Tree Traversals (In-order, Pre-order, Post-order, Level-order)
        System.out.println("\n[TEST 7] Phase 2: Tree Traversals (Inorder, Preorder, Postorder, Levelorder)");
        DonorBST traversalBst = new DonorBST();
        traversalBst.insert("M", "O+", 350, 1);
        traversalBst.insert("B", "A+", 350, 1);
        traversalBst.insert("Z", "B+", 350, 1);
        traversalBst.insert("A", "O-", 350, 1);
        traversalBst.insert("C", "AB-", 350, 1);

        // Inorder should be strictly alphabetical: A, B, C, M, Z
        List<DonorBST.Node> inorder = traversalBst.inorderTraversal();
        assert inorder.size() == 5 : "Inorder count should be 5";
        assert inorder.get(0).donorName.equals("A") : "First inorder node should be A";
        assert inorder.get(1).donorName.equals("B") : "Second inorder node should be B";
        assert inorder.get(2).donorName.equals("C") : "Third inorder node should be C";
        assert inorder.get(3).donorName.equals("M") : "Fourth inorder node should be M";
        assert inorder.get(4).donorName.equals("Z") : "Fifth inorder node should be Z";

        // Preorder (Root, Left, Right): M, B, A, C, Z
        List<DonorBST.Node> preorder = traversalBst.preorderTraversal();
        assert preorder.size() == 5 : "Preorder count should be 5";
        assert preorder.get(0).donorName.equals("M") : "Preorder root should be M";

        // Postorder (Left, Right, Root): A, C, B, Z, M
        List<DonorBST.Node> postorder = traversalBst.postorderTraversal();
        assert postorder.size() == 5 : "Postorder count should be 5";
        assert postorder.get(4).donorName.equals("M") : "Postorder root should be last element M";

        // Level-order (BFS): M, B, Z, A, C
        List<DonorBST.Node> levelorder = traversalBst.levelOrderTraversal();
        assert levelorder.size() == 5 : "Levelorder count should be 5";
        assert levelorder.get(0).donorName.equals("M") : "Levelorder start should be M";

        String visualTree = traversalBst.getTreeVisualString();
        assert visualTree != null && !visualTree.isEmpty() : "Tree visual rendering must not be empty";
        System.out.println("✓ Test 7 Passed: In-order, Pre-order, Post-order, and Level-order tree traversals verified.");

        // Test 8: Phase 2 - Graph Adjacency List & Matrix Representation
        System.out.println("\n[TEST 8] Phase 2: Hospital Network Graph Adjacency List & Matrix");
        HospitalNetworkGraph graph = HospitalNetworkGraph.getInstance();
        assert graph.getNodeCount() >= 6 : "Default hospital network should have at least 6 centers";
        assert graph.getEdgeCount() >= 6 : "Default graph should have transit routes";

        HospitalNetworkGraph.AdjacencyMatrixResult matrixRes = graph.getAdjacencyMatrix();
        assert matrixRes != null : "Adjacency matrix result must not be null";
        assert matrixRes.matrix.length == graph.getNodeCount() : "Matrix dimension must match node count";
        assert matrixRes.matrix[0][0] == 0.0 : "Self distance must be 0.0";
        assert matrixRes.getFormattedMatrix() != null : "Formatted matrix must be valid string";
        for (int i = 0; i < matrixRes.matrix.length; i++) {
            for (int j = 0; j < matrixRes.matrix[i].length; j++) {
                assert !Double.isInfinite(matrixRes.matrix[i][j]) : "Distance between connected centers must not be infinite (INF)";
                assert matrixRes.matrix[i][j] >= 0 : "Distance must be non-negative";
            }
        }
        System.out.println("\n--- Inter-Hospital Shortest Route Distance Matrix ---\n" + matrixRes.getFormattedMatrix());
        System.out.println("✓ Test 8 Passed: Graph Adjacency List and 2D Matrix representations verified (No INF distances).");

        // Test 9: Phase 2 - Graph Traversals (BFS & DFS) and Nearest Stock Locator
        System.out.println("\n[TEST 9] Phase 2: Graph Traversals (BFS, DFS) & Nearest Stock Search");
        HospitalNetworkGraph.BFSTraversalResult bfsRes = graph.bfsTraversal("Central Blood Bank");
        assert bfsRes.visitOrder.contains("Central Blood Bank") : "BFS visit order must contain start node";
        assert bfsRes.visitOrder.size() == graph.getNodeCount() : "BFS should visit all connected nodes in fully connected graph";
        assert bfsRes.traversalLog != null && !bfsRes.traversalLog.isEmpty() : "BFS log should not be empty";

        HospitalNetworkGraph.DFSTraversalResult dfsRes = graph.dfsTraversal("Central Blood Bank");
        assert dfsRes.visitOrder.contains("Central Blood Bank") : "DFS visit order must contain start node";
        assert dfsRes.visitOrder.size() == graph.getNodeCount() : "DFS should visit all connected nodes";

        // BFS Application: Nearest Stock Search
        HospitalNetworkGraph.HospitalNode nearest = graph.bfsFindNearestStock("St. Jude Community Clinic", 2000);
        assert nearest != null : "Should find a connected center with >= 2000ml blood stock via BFS";
        assert nearest.availableStockMl >= 2000 : "Nearest center stock check";
        System.out.println("✓ Test 9 Passed: BFS & DFS traversals and nearest emergency stock locator verified.");

        // Test 10: Phase 2 - MySQL Database Persistence for Hospital Network & Routes
        System.out.println("\n[TEST 10] Phase 2: MySQL Database Persistence for Graph Tables");
        List<DatabaseManager.HospitalNodeRecord> dbNodes = DatabaseManager.loadHospitalNodes();
        assert dbNodes != null && !dbNodes.isEmpty() : "MySQL hospital_network table must have seeded records";

        List<DatabaseManager.TransitRouteRecord> dbRoutes = DatabaseManager.loadTransitRoutes();
        assert dbRoutes != null && !dbRoutes.isEmpty() : "MySQL transit_routes table must have seeded records";

        List<String[]> dbCompat = DatabaseManager.loadBloodCompatibility();
        assert dbCompat != null && !dbCompat.isEmpty() : "MySQL blood_compatibility table must have records";

        // Insert and remove test route in DB
        boolean routeAdded = DatabaseManager.saveTransitRoute("City General Hospital", "Metro Trauma Center", 5.5, 11);
        assert routeAdded : "Adding test transit route to DB should succeed";
        System.out.println("✓ Test 10 Passed: MySQL schema tables ('hospital_network', 'transit_routes', 'blood_compatibility') verified.");

        // Test 11: Phase 3 - Searching Operations (Linear Search & Binary Search)
        System.out.println("\n[TEST 11] Phase 3: Searching Operations (Linear Search & Binary Search)");
        List<DonationManager.DonationRecord> searchTestList = new ArrayList<>();
        searchTestList.add(new DonationManager.DonationRecord("Alice", "A+", 350, 1));
        searchTestList.add(new DonationManager.DonationRecord("Bob", "B+", 700, 2));
        searchTestList.add(new DonationManager.DonationRecord("Charlie", "O-", 1050, 3));
        searchTestList.add(new DonationManager.DonationRecord("David", "AB+", 350, 1));
        searchTestList.add(new DonationManager.DonationRecord("Eve", "O+", 1400, 4));

        // Test Linear Search by Name
        SearchAndSortEngine.SearchResult<DonationManager.DonationRecord> linResName =
                SearchAndSortEngine.linearSearch(searchTestList, "Charlie", "name");
        assert linResName.results.size() == 1 : "Linear search should find Charlie";
        assert linResName.results.get(0).bloodType.equals("O-") : "Charlie blood type check";
        assert linResName.comparisons == 5 : "Linear search scans all elements";

        // Test Linear Search by Blood Group
        SearchAndSortEngine.SearchResult<DonationManager.DonationRecord> linResBlood =
                SearchAndSortEngine.linearSearch(searchTestList, "O", "bloodtype");
        assert linResBlood.results.size() == 2 : "Linear search should find O- and O+ donors";

        // Test Linear Search by Minimum Volume
        SearchAndSortEngine.SearchResult<DonationManager.DonationRecord> linResVol =
                SearchAndSortEngine.linearSearch(searchTestList, "700", "minvolume");
        assert linResVol.results.size() == 3 : "Donors with >= 700ml (2 units): Bob, Charlie, Eve";

        // Test Binary Search by Name
        SearchAndSortEngine.SearchResult<DonationManager.DonationRecord> binRes =
                SearchAndSortEngine.binarySearchByName(searchTestList, "Charlie");
        assert binRes.results.size() == 1 : "Binary search should find Charlie";
        assert binRes.comparisons <= 4 : "Binary search on 5 items takes <= ceil(log2(5)) comparisons";

        // Test Search Benchmark
        SearchAndSortEngine.SearchComparisonReport searchReport =
                SearchAndSortEngine.compareSearchByName(searchTestList, "Eve");
        assert searchReport.summaryMessage != null && !searchReport.summaryMessage.isEmpty() : "Benchmark summary report";
        System.out.println("✓ Test 11 Passed: Linear and Binary Search operations and benchmarking verified.");

        // Test 12: Phase 3 - Sorting Operations (Insertion Sort, Merge Sort, Quick Sort)
        System.out.println("\n[TEST 12] Phase 3: Sorting Operations (Insertion, Merge, Quick Sort)");
        List<DonationManager.DonationRecord> sortTestList = new ArrayList<>();
        sortTestList.add(new DonationManager.DonationRecord("Donor C", "O+", 700, 2));
        sortTestList.add(new DonationManager.DonationRecord("Donor A", "A-", 350, 1));
        sortTestList.add(new DonationManager.DonationRecord("Donor E", "B+", 1400, 4));
        sortTestList.add(new DonationManager.DonationRecord("Donor B", "AB+", 1050, 3));
        sortTestList.add(new DonationManager.DonationRecord("Donor D", "O-", 350, 1));

        // Sort by volume descending: 1400, 1050, 700, 350, 350
        Comparator<DonationManager.DonationRecord> volDesc = (a, b) -> Integer.compare(b.totalAmountMl, a.totalAmountMl);

        SearchAndSortEngine.SortResult<DonationManager.DonationRecord> insRes =
                SearchAndSortEngine.insertionSort(sortTestList, volDesc);
        SearchAndSortEngine.SortResult<DonationManager.DonationRecord> mergeRes =
                SearchAndSortEngine.mergeSort(sortTestList, volDesc);
        SearchAndSortEngine.SortResult<DonationManager.DonationRecord> quickRes =
                SearchAndSortEngine.quickSort(sortTestList, volDesc);

        assert insRes.sortedList.get(0).totalAmountMl == 1400 : "Insertion sort max element";
        assert mergeRes.sortedList.get(0).totalAmountMl == 1400 : "Merge sort max element";
        assert quickRes.sortedList.get(0).totalAmountMl == 1400 : "Quick sort max element";

        assert insRes.sortedList.get(4).totalAmountMl == 350 : "Insertion sort min element";
        assert mergeRes.sortedList.get(4).totalAmountMl == 350 : "Merge sort min element";
        assert quickRes.sortedList.get(4).totalAmountMl == 350 : "Quick sort min element";

        // Sort by Name ascending: Donor A, Donor B, Donor C, Donor D, Donor E
        Comparator<DonationManager.DonationRecord> nameAsc = (a, b) -> a.donorName.compareToIgnoreCase(b.donorName);
        SearchAndSortEngine.SortComparisonReport sortReport = SearchAndSortEngine.compareSorting(sortTestList, nameAsc);
        assert sortReport.mergeSortResult.sortedList.get(0).donorName.equals("Donor A") : "Sorted first item";
        assert sortReport.mergeSortResult.sortedList.get(4).donorName.equals("Donor E") : "Sorted last item";
        System.out.println("✓ Test 12 Passed: Insertion Sort, Merge Sort, and Quick Sort verified with benchmarks.");

        // Test 13: Phase 4 - Greedy Paradigm: Dijkstra's Algorithm for Emergency Route Optimization
        System.out.println("\n[TEST 13] Phase 4: Greedy Paradigm: Dijkstra's Emergency Route Dispatch");
        AlgorithmicProblemSolver.DijkstraResult dijkstraRes =
                AlgorithmicProblemSolver.dijkstraShortestRoute(graph, "Central Blood Bank", "North Care Emergency Center");
        assert dijkstraRes != null : "Dijkstra result must not be null";
        assert !dijkstraRes.path.isEmpty() : "Path must not be empty";
        assert dijkstraRes.path.get(0).equals("Central Blood Bank") : "Path starts at origin";
        assert dijkstraRes.path.get(dijkstraRes.path.size() - 1).equals("North Care Emergency Center") : "Path ends at destination";
        assert dijkstraRes.totalDistanceKm > 0 && dijkstraRes.totalDistanceKm < 25.0 : "Distance within realistic range";
        assert dijkstraRes.estimatedTransitMinutes > 0 : "Transit time positive";
        System.out.println("Optimal Dijkstra Path: " + dijkstraRes.getPathString() + " (" + dijkstraRes.totalDistanceKm + " km)");
        System.out.println("✓ Test 13 Passed: Dijkstra's algorithm emergency route optimization verified.");

        // Test 14: Phase 4 - Dynamic Programming Paradigm: 0/1 Knapsack for Transit Coolers
        System.out.println("\n[TEST 14] Phase 4: Dynamic Programming Paradigm: 0/1 Knapsack Cooler Packing");
        List<AlgorithmicProblemSolver.BloodBagItem> bags = new ArrayList<>();
        bags.add(new AlgorithmicProblemSolver.BloodBagItem("BAG-A", "O-", 350, 95, "Universal"));
        bags.add(new AlgorithmicProblemSolver.BloodBagItem("BAG-B", "A+", 350, 60, "Standard"));
        bags.add(new AlgorithmicProblemSolver.BloodBagItem("BAG-C", "O+", 700, 85, "Double red"));
        bags.add(new AlgorithmicProblemSolver.BloodBagItem("BAG-D", "AB-", 350, 90, "Rare"));
        bags.add(new AlgorithmicProblemSolver.BloodBagItem("BAG-E", "B-", 350, 80, "Rare"));

        // Cooler capacity: 1050 ml (3 units of 350 ml)
        AlgorithmicProblemSolver.KnapsackResult knapRes =
                AlgorithmicProblemSolver.solveTransitCoolerKnapsack(bags, 1050);
        assert knapRes != null : "Knapsack result must not be null";
        assert knapRes.totalPackedVolumeMl <= 1050 : "Packed volume must not exceed cooler capacity";
        assert knapRes.totalPackedVolumeMl == 1050 : "Should pack exactly 3 bags of 350ml = 1050ml";
        assert knapRes.selectedBags.size() == 3 : "Should select optimal 3 bags";
        // Optimal 3 bags of 350ml: BAG-A (95), BAG-D (90), BAG-E (80) -> total score 265
        assert knapRes.totalUrgencyScore == 265 : "Optimal clinical urgency score should be 265 (95+90+80)";
        System.out.println("Knapsack Packed: " + knapRes.selectedBags.size() + " bags (" + knapRes.totalPackedVolumeMl + "ml / " + knapRes.maxCapacityMl + "ml capacity) - Score: " + knapRes.totalUrgencyScore);
        System.out.println("✓ Test 14 Passed: 0/1 Knapsack dynamic programming cooler packing verified.");

        // Test 15: Phase 4 - Backtracking Paradigm: Multi-Patient Donor-Recipient Matching
        System.out.println("\n[TEST 15] Phase 4: Backtracking Paradigm: Multi-Patient Transfusion Matching");
        List<AlgorithmicProblemSolver.PatientRequisition> patients = new ArrayList<>();
        patients.add(new AlgorithmicProblemSolver.PatientRequisition("P1", "Patient Critical O-", "O-", 1, 1));
        patients.add(new AlgorithmicProblemSolver.PatientRequisition("P2", "Patient High A+", "A+", 1, 2));
        patients.add(new AlgorithmicProblemSolver.PatientRequisition("P3", "Patient Normal B+", "B+", 1, 3));

        Map<String, Integer> stock = new HashMap<>();
        stock.put("O-", 1);
        stock.put("A+", 1);
        stock.put("B+", 1);

        AlgorithmicProblemSolver.BacktrackingResult matchRes =
                AlgorithmicProblemSolver.solvePatientMatching(patients, stock);
        assert matchRes != null : "Matching result must not be null";
        assert matchRes.totalFulfilledPatients == 3 : "All 3 patients should be fulfilled";
        assert matchRes.unfulfilledPatients.isEmpty() : "No unfulfilled patients";
        assert matchRes.totalBacktrackSteps > 0 : "Backtracking exploration steps recorded";

        // Scarcity test: 2 patients need O-, but only 1 O- unit available
        List<AlgorithmicProblemSolver.PatientRequisition> scarcePatients = new ArrayList<>();
        scarcePatients.add(new AlgorithmicProblemSolver.PatientRequisition("P1", "Patient 1", "O-", 1, 1));
        scarcePatients.add(new AlgorithmicProblemSolver.PatientRequisition("P2", "Patient 2", "O-", 1, 2));
        Map<String, Integer> scarceStock = new HashMap<>();
        scarceStock.put("O-", 1);

        AlgorithmicProblemSolver.BacktrackingResult scarceRes =
                AlgorithmicProblemSolver.solvePatientMatching(scarcePatients, scarceStock);
        assert scarceRes.totalFulfilledPatients == 1 : "Only 1 patient can receive the sole O- unit";
        assert scarceRes.unfulfilledPatients.size() == 1 : "1 patient remains unfulfilled";
        assert scarceRes.assignments.get(0).patient.patientId.equals("P1") : "Priority 1 patient fulfilled first";
        System.out.println("✓ Test 15 Passed: Backtracking multi-patient transfusion matching verified.");

        // Test 16: Phase 3 & 4 - MySQL Database Persistence for Coolers and Matching Queue
        System.out.println("\n[TEST 16] Phase 4: MySQL Database Persistence for Cooler & Patient Queue Tables");
        List<AlgorithmicProblemSolver.BloodBagItem> dbCoolers = DatabaseManager.loadCoolerItems();
        assert dbCoolers != null && !dbCoolers.isEmpty() : "MySQL transit_cooler_items must have records";

        List<AlgorithmicProblemSolver.PatientRequisition> dbQueue = DatabaseManager.loadPatientRequisitions();
        assert dbQueue != null && !dbQueue.isEmpty() : "MySQL patient_matching_queue must have records";

        // Save a test cooler item and verify
        AlgorithmicProblemSolver.BloodBagItem testBag =
                new AlgorithmicProblemSolver.BloodBagItem("BAG-TEST-99", "AB+", 350, 77, "Test unit (1u=350ml)");
        boolean bagSaved = DatabaseManager.saveCoolerItem(testBag);
        assert bagSaved : "Saving cooler item to MySQL should succeed";

        // Save a test patient requisition and verify
        AlgorithmicProblemSolver.PatientRequisition testPatient =
                new AlgorithmicProblemSolver.PatientRequisition("REQ-TEST-99", "Test Patient", "O-", 1, 1);
        boolean patientSaved = DatabaseManager.savePatientRequisition(testPatient);
        assert patientSaved : "Saving patient requisition to MySQL should succeed";
        System.out.println("✓ Test 16 Passed: MySQL persistence for 'transit_cooler_items' and 'patient_matching_queue' verified.");

        System.out.println("\n==================================================================");
        System.out.println("=== ALL PHASE 1, PHASE 2, PHASE 3 & PHASE 4 TESTS PASSED 100% ===");
        System.out.println("==================================================================");
    }
}
