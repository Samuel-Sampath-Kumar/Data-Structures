package utils;

import java.util.*;

public class InventoryManager {
    public static final String[] ALL_BLOOD_TYPES = {"O+", "O-", "A+", "A-", "B+", "B-", "AB+", "AB-"};
    public static final int TARGET_STOCK_PER_TYPE_ML = 2500; // Optimal target level
    public static final int ML_PER_UNIT = 350; // Standard clinical conversion: 1 unit of whole blood = 350 ml

    public static class BloodGroupStock {
        public String bloodType;
        public int totalCollectedMl;
        public int totalDispatchedMl;
        public int currentStockMl;
        public int donorCount;
        public int pendingRequestsMl;
        public String status; // "SUFFICIENT", "MODERATE", "LOW", "CRITICAL"
        public List<String> canDonateTo;
        public List<String> canReceiveFrom;

        public BloodGroupStock(String bloodType, int totalCollectedMl, int totalDispatchedMl, int donorCount, int pendingRequestsMl) {
            this.bloodType = bloodType;
            this.totalCollectedMl = Math.max(0, totalCollectedMl);
            this.totalDispatchedMl = Math.max(0, totalDispatchedMl);
            this.currentStockMl = Math.max(0, this.totalCollectedMl - this.totalDispatchedMl);
            this.donorCount = donorCount;
            this.pendingRequestsMl = pendingRequestsMl;
            this.status = calculateStatus(this.currentStockMl);
            this.canDonateTo = getCompatibleRecipients(bloodType);
            this.canReceiveFrom = getCompatibleDonors(bloodType);
        }

        public double getUnitsAvailable() {
            return (double) currentStockMl / ML_PER_UNIT;
        }

        public String getUnitsDescription() {
            return String.format("%.1f Units (1 unit = %d ml)", getUnitsAvailable(), ML_PER_UNIT);
        }

        public double getStockPercentage() {
            return Math.min(1.0, (double) currentStockMl / TARGET_STOCK_PER_TYPE_ML);
        }
    }

    private static String calculateStatus(int stockMl) {
        if (stockMl <= 0) {
            return "CRITICAL";
        } else if (stockMl < 500) {
            return "CRITICAL";
        } else if (stockMl < 1000) {
            return "LOW";
        } else if (stockMl < 2000) {
            return "MODERATE";
        } else {
            return "SUFFICIENT";
        }
    }

    public static synchronized List<BloodGroupStock> getInventorySummary() {
        List<DonationManager.DonationRecord> donations = DonationManager.getDonationRecords();
        List<BloodRequestQueue.BloodRequest> requests = BloodRequestQueue.getAllRequests();

        Map<String, Integer> collectedMap = new HashMap<>();
        Map<String, Integer> donorCountMap = new HashMap<>();
        Map<String, Integer> dispatchedMap = new HashMap<>();
        Map<String, Integer> pendingMap = new HashMap<>();

        for (String bt : ALL_BLOOD_TYPES) {
            collectedMap.put(bt, 0);
            donorCountMap.put(bt, 0);
            dispatchedMap.put(bt, 0);
            pendingMap.put(bt, 0);
        }

        for (DonationManager.DonationRecord dr : donations) {
            if (dr.bloodType != null) {
                String bt = dr.bloodType.trim().toUpperCase();
                collectedMap.put(bt, collectedMap.getOrDefault(bt, 0) + dr.totalAmountMl);
                donorCountMap.put(bt, donorCountMap.getOrDefault(bt, 0) + 1);
            }
        }

        for (BloodRequestQueue.BloodRequest br : requests) {
            if (br.bloodType != null) {
                String bt = br.bloodType.trim().toUpperCase();
                if ("ACCEPTED".equalsIgnoreCase(br.status)) {
                    dispatchedMap.put(bt, dispatchedMap.getOrDefault(bt, 0) + br.amountMl);
                } else if ("PENDING".equalsIgnoreCase(br.status)) {
                    pendingMap.put(bt, pendingMap.getOrDefault(bt, 0) + br.amountMl);
                }
            }
        }

        List<BloodGroupStock> list = new ArrayList<>();
        for (String bt : ALL_BLOOD_TYPES) {
            list.add(new BloodGroupStock(
                    bt,
                    collectedMap.getOrDefault(bt, 0),
                    dispatchedMap.getOrDefault(bt, 0),
                    donorCountMap.getOrDefault(bt, 0),
                    pendingMap.getOrDefault(bt, 0)
            ));
        }
        return list;
    }

    public static synchronized BloodGroupStock getStockForBloodType(String bloodType) {
        if (bloodType == null) return null;
        String normalized = bloodType.trim().toUpperCase();
        for (BloodGroupStock stock : getInventorySummary()) {
            if (stock.bloodType.equalsIgnoreCase(normalized)) {
                return stock;
            }
        }
        return null;
    }

    public static synchronized int getTotalStockMl() {
        int total = 0;
        for (BloodGroupStock stock : getInventorySummary()) {
            total += stock.currentStockMl;
        }
        return total;
    }

    public static synchronized int getTotalCollectedMl() {
        int total = 0;
        for (BloodGroupStock stock : getInventorySummary()) {
            total += stock.totalCollectedMl;
        }
        return total;
    }

    public static synchronized int getTotalDispatchedMl() {
        int total = 0;
        for (BloodGroupStock stock : getInventorySummary()) {
            total += stock.totalDispatchedMl;
        }
        return total;
    }

    public static synchronized int getCriticalCount() {
        int count = 0;
        for (BloodGroupStock stock : getInventorySummary()) {
            if ("CRITICAL".equalsIgnoreCase(stock.status) || "LOW".equalsIgnoreCase(stock.status)) {
                count++;
            }
        }
        return count;
    }

    public static List<String> getCompatibleDonors(String recipientBloodType) {
        if (recipientBloodType == null) return Collections.emptyList();
        String bt = recipientBloodType.trim().toUpperCase();
        switch (bt) {
            case "O-":
                return Collections.singletonList("O-");
            case "O+":
                return Arrays.asList("O+", "O-");
            case "A-":
                return Arrays.asList("A-", "O-");
            case "A+":
                return Arrays.asList("A+", "A-", "O+", "O-");
            case "B-":
                return Arrays.asList("B-", "O-");
            case "B+":
                return Arrays.asList("B+", "B-", "O+", "O-");
            case "AB-":
                return Arrays.asList("AB-", "A-", "B-", "O-");
            case "AB+":
                return Arrays.asList("AB+", "AB-", "A+", "A-", "B+", "B-", "O+", "O-");
            default:
                return Collections.emptyList();
        }
    }

    public static List<String> getCompatibleRecipients(String donorBloodType) {
        if (donorBloodType == null) return Collections.emptyList();
        String bt = donorBloodType.trim().toUpperCase();
        switch (bt) {
            case "O-":
                return Arrays.asList("O-", "O+", "A-", "A+", "B-", "B+", "AB-", "AB+");
            case "O+":
                return Arrays.asList("O+", "A+", "B+", "AB+");
            case "A-":
                return Arrays.asList("A-", "A+", "AB-", "AB+");
            case "A+":
                return Arrays.asList("A+", "AB+");
            case "B-":
                return Arrays.asList("B-", "B+", "AB-", "AB+");
            case "B+":
                return Arrays.asList("B+", "AB+");
            case "AB-":
                return Arrays.asList("AB-", "AB+");
            case "AB+":
                return Collections.singletonList("AB+");
            default:
                return Collections.emptyList();
        }
    }

    public static boolean isCompatible(String donorBloodType, String recipientBloodType) {
        if (donorBloodType == null || recipientBloodType == null) return false;
        List<String> compatibleDonors = getCompatibleDonors(recipientBloodType);
        return compatibleDonors.contains(donorBloodType.trim().toUpperCase());
    }

    public static synchronized int getAvailableCompatibleStockMl(String recipientBloodType) {
        List<String> donors = getCompatibleDonors(recipientBloodType);
        int total = 0;
        for (BloodGroupStock stock : getInventorySummary()) {
            if (donors.contains(stock.bloodType)) {
                total += stock.currentStockMl;
            }
        }
        return total;
    }
}
