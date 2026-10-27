package utils;

import java.util.*;

/**
 * Phase 3: Searching and Sorting Operations (CLO2)
 * Provides practical implementations and empirical benchmarking for:
 * 1. Linear Search (O(n)): Multi-attribute search across unsorted fields.
 * 2. Binary Search (O(log n)): High-speed lookup on sorted arrays/lists.
 * 3. Merge Sort (O(n log n)): Stable divide-and-conquer sorting.
 * 4. Quick Sort (O(n log n)): High-speed in-place divide-and-conquer sorting.
 * 5. Insertion Sort (O(n^2)): Adaptive sorting for small or nearly-sorted batches.
 * 6. Empirical Benchmarks: Side-by-side performance comparison for search and sort algorithms.
 *
 * All blood volume references adhere to the clinical standard: 1 unit = 350 ml.
 */
public class SearchAndSortEngine {

    // =========================================================================
    // 1. SEARCH BENCHMARK & RESULT WRAPPERS
    // =========================================================================

    public static class SearchResult<T> {
        public final List<T> results;
        public final int comparisons;
        public final long executionTimeNs;
        public final String algorithmName;

        public SearchResult(List<T> results, int comparisons, long executionTimeNs, String algorithmName) {
            this.results = results != null ? results : new ArrayList<>();
            this.comparisons = comparisons;
            this.executionTimeNs = executionTimeNs;
            this.algorithmName = algorithmName;
        }

        public double getExecutionTimeMicros() {
            return executionTimeNs / 1000.0;
        }

        @Override
        public String toString() {
            return String.format("[%s] Found %d match(es) in %d comparisons (%.2f μs)",
                    algorithmName, results.size(), comparisons, getExecutionTimeMicros());
        }
    }

    public static class SearchComparisonReport {
        public final SearchResult<DonationManager.DonationRecord> linearResult;
        public final SearchResult<DonationManager.DonationRecord> binaryResult;
        public final String summaryMessage;

        public SearchComparisonReport(SearchResult<DonationManager.DonationRecord> linearResult,
                                      SearchResult<DonationManager.DonationRecord> binaryResult,
                                      String summaryMessage) {
            this.linearResult = linearResult;
            this.binaryResult = binaryResult;
            this.summaryMessage = summaryMessage;
        }
    }

    // =========================================================================
    // 2. SEARCH ALGORITHMS
    // =========================================================================

    /**
     * Linear Search (O(n)):
     * Scans records sequentially. Support.s multi-attribute matching across:
     * - Donor Name (partial substring, case-insensitive)
     * - Blood Group (exact or partial)
     * - Minimum Volume (ml)
     */
    public static SearchResult<DonationManager.DonationRecord> linearSearch(
            List<DonationManager.DonationRecord> list,
            String query,
            String attribute) {

        long startTime = System.nanoTime();
        int comparisons = 0;
        List<DonationManager.DonationRecord> matches = new ArrayList<>();

        if (list == null || list.isEmpty() || query == null) {
            long elapsed = System.nanoTime() - startTime;
            return new SearchResult<>(matches, 0, elapsed, "Linear Search O(n)");
        }

        String q = query.trim().toLowerCase();
        String attr = attribute != null ? attribute.trim().toLowerCase() : "name";

        for (DonationManager.DonationRecord rec : list) {
            comparisons++;
            boolean matched = false;

            switch (attr) {
                case "bloodtype":
                case "blood group":
                    if (rec.bloodType != null && rec.bloodType.toLowerCase().contains(q)) {
                        matched = true;
                    }
                    break;
                case "minvolume":
                case "volume":
                    try {
                        int minVol = Integer.parseInt(q);
                        if (rec.totalAmountMl >= minVol) {
                            matched = true;
                        }
                    } catch (NumberFormatException ignored) {
                        if (String.valueOf(rec.totalAmountMl).contains(q)) {
                            matched = true;
                        }
                    }
                    break;
                case "donations":
                    try {
                        int minDonations = Integer.parseInt(q);
                        if (rec.donationCount >= minDonations) {
                            matched = true;
                        }
                    } catch (NumberFormatException ignored) {
                        if (String.valueOf(rec.donationCount).contains(q)) {
                            matched = true;
                        }
                    }
                    break;
                case "name":
                default:
                    if (rec.donorName != null && rec.donorName.toLowerCase().contains(q)) {
                        matched = true;
                    }
                    break;
            }

            if (matched) {
                matches.add(rec);
            }
        }

        long elapsed = System.nanoTime() - startTime;
        return new SearchResult<>(matches, comparisons, elapsed, "Linear Search O(n)");
    }

    /**
     * Binary Search (O(log n)):
     * High-speed logarithmic lookup on a pre-sorted list by donor name (case-insensitive).
     * If the input list is not sorted, this method operates on an internally sorted copy.
     */
    public static SearchResult<DonationManager.DonationRecord> binarySearchByName(
            List<DonationManager.DonationRecord> list,
            String targetName) {

        long startTime = System.nanoTime();
        int comparisons = 0;
        List<DonationManager.DonationRecord> matches = new ArrayList<>();

        if (list == null || list.isEmpty() || targetName == null || targetName.trim().isEmpty()) {
            long elapsed = System.nanoTime() - startTime;
            return new SearchResult<>(matches, 0, elapsed, "Binary Search O(log n)");
        }

        // Create sorted working array by donor name
        List<DonationManager.DonationRecord> sorted = new ArrayList<>(list);
        sorted.sort(Comparator.comparing(r -> r.donorName.toLowerCase()));

        String target = targetName.trim().toLowerCase();
        int low = 0;
        int high = sorted.size() - 1;

        while (low <= high) {
            comparisons++;
            int mid = low + (high - low) / 2;
            DonationManager.DonationRecord midRec = sorted.get(mid);
            int cmp = midRec.donorName.toLowerCase().compareTo(target);

            if (cmp == 0) {
                matches.add(midRec);

                // Collect any adjacent duplicates if multiple donations exist under exact same name
                int left = mid - 1;
                while (left >= 0 && sorted.get(left).donorName.equalsIgnoreCase(target)) {
                    comparisons++;
                    matches.add(0, sorted.get(left));
                    left--;
                }
                int right = mid + 1;
                while (right < sorted.size() && sorted.get(right).donorName.equalsIgnoreCase(target)) {
                    comparisons++;
                    matches.add(sorted.get(right));
                    right++;
                }
                break;
            } else if (cmp < 0) {
                low = mid + 1;
            } else {
                high = mid - 1;
            }
        }

        long elapsed = System.nanoTime() - startTime;
        return new SearchResult<>(matches, comparisons, elapsed, "Binary Search O(log n)");
    }

    /**
     * Executes side-by-side empirical search benchmark on donor records.
     */
    public static SearchComparisonReport compareSearchByName(
            List<DonationManager.DonationRecord> list,
            String targetName) {

        SearchResult<DonationManager.DonationRecord> linearRes = linearSearch(list, targetName, "name");
        SearchResult<DonationManager.DonationRecord> binaryRes = binarySearchByName(list, targetName);

        String summary = String.format(
                "Search Benchmark on %d records:\n" +
                "• Linear Search:  %d comparisons, %.2f μs (Checks every record sequentially)\n" +
                "• Binary Search:  %d comparisons, %.2f μs (Halves search space each step)\n" +
                "Efficiency Gain: Binary Search required %s comparisons (O(log n) vs O(n)).",
                list.size(),
                linearRes.comparisons, linearRes.getExecutionTimeMicros(),
                binaryRes.comparisons, binaryRes.getExecutionTimeMicros(),
                linearRes.comparisons > 0 ? String.format("%.1fx fewer", (double) linearRes.comparisons / Math.max(1, binaryRes.comparisons)) : "equal"
        );

        return new SearchComparisonReport(linearRes, binaryRes, summary);
    }

    // =========================================================================
    // 3. SORT BENCHMARK & RESULT WRAPPERS
    // =========================================================================

    public static class SortResult<T> {
        public final List<T> sortedList;
        public final long comparisons;
        public final long swaps;
        public final long executionTimeNs;
        public final String algorithmName;

        public SortResult(List<T> sortedList, long comparisons, long swaps, long executionTimeNs, String algorithmName) {
            this.sortedList = sortedList;
            this.comparisons = comparisons;
            this.swaps = swaps;
            this.executionTimeNs = executionTimeNs;
            this.algorithmName = algorithmName;
        }

        public double getExecutionTimeMicros() {
            return executionTimeNs / 1000.0;
        }

        public double getExecutionTimeMillis() {
            return executionTimeNs / 1_000_000.0;
        }

        @Override
        public String toString() {
            return String.format("[%s] Sorted %d items in %d comparisons, %d swaps/shifts (%.2f μs)",
                    algorithmName, sortedList.size(), comparisons, swaps, getExecutionTimeMicros());
        }
    }

    public static class SortComparisonReport {
        public final SortResult<DonationManager.DonationRecord> insertionSortResult;
        public final SortResult<DonationManager.DonationRecord> mergeSortResult;
        public final SortResult<DonationManager.DonationRecord> quickSortResult;
        public final String summaryMessage;

        public SortComparisonReport(SortResult<DonationManager.DonationRecord> insertionSortResult,
                                    SortResult<DonationManager.DonationRecord> mergeSortResult,
                                    SortResult<DonationManager.DonationRecord> quickSortResult,
                                    String summaryMessage) {
            this.insertionSortResult = insertionSortResult;
            this.mergeSortResult = mergeSortResult;
            this.quickSortResult = quickSortResult;
            this.summaryMessage = summaryMessage;
        }
    }

    // =========================================================================
    // 4. SORTING ALGORITHMS
    // =========================================================================

    /**
     * Insertion Sort (O(n^2)):
     * Adaptive and simple. Ideal for small or nearly sorted batches of donor records.
     */
    public static <T> SortResult<T> insertionSort(List<T> inputList, Comparator<T> comparator) {
        long startTime = System.nanoTime();
        long comparisons = 0;
        long shifts = 0;

        List<T> list = new ArrayList<>(inputList);
        int n = list.size();

        for (int i = 1; i < n; i++) {
            T key = list.get(i);
            int j = i - 1;

            while (j >= 0) {
                comparisons++;
                if (comparator.compare(list.get(j), key) > 0) {
                    list.set(j + 1, list.get(j));
                    shifts++;
                    j--;
                } else {
                    break;
                }
            }
            list.set(j + 1, key);
        }

        long elapsed = System.nanoTime() - startTime;
        return new SortResult<>(list, comparisons, shifts, elapsed, "Insertion Sort O(n²)");
    }

    /**
     * Merge Sort (O(n log n)):
     * Stable divide-and-conquer sorting algorithm. Ideal for guaranteed performance
     * and preserving existing relative order (e.g. sorting blood records by multiple keys).
     */
    public static <T> SortResult<T> mergeSort(List<T> inputList, Comparator<T> comparator) {
        long startTime = System.nanoTime();
        long[] metrics = new long[2]; // metrics[0] = comparisons, metrics[1] = assignments

        List<T> list = new ArrayList<>(inputList);
        if (list.size() > 1) {
            mergeSortRecursive(list, 0, list.size() - 1, comparator, metrics);
        }

        long elapsed = System.nanoTime() - startTime;
        return new SortResult<>(list, metrics[0], metrics[1], elapsed, "Merge Sort O(n log n)");
    }

    private static <T> void mergeSortRecursive(List<T> list, int left, int right, Comparator<T> comp, long[] metrics) {
        if (left < right) {
            int mid = left + (right - left) / 2;
            mergeSortRecursive(list, left, mid, comp, metrics);
            mergeSortRecursive(list, mid + 1, right, comp, metrics);
            merge(list, left, mid, right, comp, metrics);
        }
    }

    private static <T> void merge(List<T> list, int left, int mid, int right, Comparator<T> comp, long[] metrics) {
        int n1 = mid - left + 1;
        int n2 = right - mid;

        List<T> leftList = new ArrayList<>(n1);
        List<T> rightList = new ArrayList<>(n2);

        for (int i = 0; i < n1; i++) leftList.add(list.get(left + i));
        for (int j = 0; j < n2; j++) rightList.add(list.get(mid + 1 + j));

        int i = 0, j = 0, k = left;
        while (i < n1 && j < n2) {
            metrics[0]++; // comparison
            if (comp.compare(leftList.get(i), rightList.get(j)) <= 0) {
                list.set(k, leftList.get(i));
                i++;
            } else {
                list.set(k, rightList.get(j));
                j++;
            }
            metrics[1]++; // assignment
            k++;
        }

        while (i < n1) {
            list.set(k, leftList.get(i));
            metrics[1]++;
            i++;
            k++;
        }
        while (j < n2) {
            list.set(k, rightList.get(j));
            metrics[1]++;
            j++;
            k++;
        }
    }

    /**
     * Quick Sort (O(n log n)):
     * High-speed in-place divide-and-conquer sorting algorithm.
     */
    public static <T> SortResult<T> quickSort(List<T> inputList, Comparator<T> comparator) {
        long startTime = System.nanoTime();
        long[] metrics = new long[2]; // metrics[0] = comparisons, metrics[1] = swaps

        List<T> list = new ArrayList<>(inputList);
        if (list.size() > 1) {
            quickSortRecursive(list, 0, list.size() - 1, comparator, metrics);
        }

        long elapsed = System.nanoTime() - startTime;
        return new SortResult<>(list, metrics[0], metrics[1], elapsed, "Quick Sort O(n log n)");
    }

    private static <T> void quickSortRecursive(List<T> list, int low, int high, Comparator<T> comp, long[] metrics) {
        if (low < high) {
            int pi = partition(list, low, high, comp, metrics);
            quickSortRecursive(list, low, pi - 1, comp, metrics);
            quickSortRecursive(list, pi + 1, high, comp, metrics);
        }
    }

    private static <T> int partition(List<T> list, int low, int high, Comparator<T> comp, long[] metrics) {
        T pivot = list.get(high);
        int i = low - 1;

        for (int j = low; j < high; j++) {
            metrics[0]++; // comparison
            if (comp.compare(list.get(j), pivot) <= 0) {
                i++;
                Collections.swap(list, i, j);
                metrics[1]++; // swap
            }
        }

        Collections.swap(list, i + 1, high);
        metrics[1]++; // swap
        return i + 1;
    }

    /**
     * Executes a 3-way sorting performance comparison across Insertion Sort, Merge Sort, and Quick Sort.
     */
    public static SortComparisonReport compareSorting(
            List<DonationManager.DonationRecord> inputList,
            Comparator<DonationManager.DonationRecord> comparator) {

        SortResult<DonationManager.DonationRecord> insRes = insertionSort(inputList, comparator);
        SortResult<DonationManager.DonationRecord> mergeRes = mergeSort(inputList, comparator);
        SortResult<DonationManager.DonationRecord> quickRes = quickSort(inputList, comparator);

        String summary = String.format(
                "=== Sorting Performance Benchmark (%d records) ===\n" +
                "1. Insertion Sort O(n²):      %d comparisons, %d shifts | Time: %.2f μs\n" +
                "2. Merge Sort O(n log n):     %d comparisons, %d writes | Time: %.2f μs (Stable)\n" +
                "3. Quick Sort O(n log n):     %d comparisons, %d swaps  | Time: %.2f μs (Fast In-Place)\n\n" +
                "Algorithmic Analysis:\n" +
                "• Insertion Sort scales quadratically (O(n²)); best suited for small/nearly sorted batches.\n" +
                "• Merge Sort guarantees O(n log n) even in worst cases and preserves record stability.\n" +
                "• Quick Sort achieves high in-place partitioning speed with minimal memory overhead.",
                inputList.size(),
                insRes.comparisons, insRes.swaps, insRes.getExecutionTimeMicros(),
                mergeRes.comparisons, mergeRes.swaps, mergeRes.getExecutionTimeMicros(),
                quickRes.comparisons, quickRes.swaps, quickRes.getExecutionTimeMicros()
        );

        return new SortComparisonReport(insRes, mergeRes, quickRes, summary);
    }
}
