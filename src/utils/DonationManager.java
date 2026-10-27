package utils;

import java.util.ArrayList;
import java.util.List;

public class DonationManager {
    public static class DonationRecord {
        public String donorName;
        public String bloodType;
        public int totalAmountMl;
        public int donationCount;

        public DonationRecord(String donorName, String bloodType, int amountMl, int donationCount) {
            this.donorName = donorName;
            this.bloodType = bloodType;
            this.totalAmountMl = amountMl;
            this.donationCount = donationCount;
        }
    }

    private static final List<DonationRecord> donations = new ArrayList<>();
    private static boolean isLoaded = false;

    static {
        loadData();
    }

    private static synchronized void loadData() {
        if (isLoaded) return;
        if (DatabaseManager.isAvailable()) {
            List<DonationRecord> dbDonors = DatabaseManager.loadDonors();
            if (dbDonors != null && !dbDonors.isEmpty()) {
                donations.clear();
                donations.addAll(dbDonors);
                isLoaded = true;
                return;
            }
        }

        donations.clear();
        donations.add(new DonationRecord("Aarav Sharma", "O+", 700, 2));
        donations.add(new DonationRecord("Priya Patel", "A+", 350, 1));
        donations.add(new DonationRecord("Rahul Verma", "B-", 1050, 3));
        isLoaded = true;

        if (DatabaseManager.isAvailable()) {
            DatabaseManager.syncAllDonors(donations);
        }
    }

    public static synchronized List<DonationRecord> getDonationRecords() {
        if (DatabaseManager.isAvailable()) {
            List<DonationRecord> dbDonors = DatabaseManager.loadDonors();
            if (dbDonors != null && !dbDonors.isEmpty()) {
                donations.clear();
                donations.addAll(dbDonors);
            }
        }
        return new ArrayList<>(donations);
    }

    public static synchronized DonationRecord getDonationRecord(String donorName) {
        for (DonationRecord record : getDonationRecords()) {
            if (record.donorName.equalsIgnoreCase(donorName)) {
                return record;
            }
        }
        return null;
    }

    public static synchronized void recordDonation(String donorName, String bloodType, int amountMl) {
        for (DonationRecord record : donations) {
            if (record.donorName.equalsIgnoreCase(donorName) && record.bloodType.equalsIgnoreCase(bloodType)) {
                record.totalAmountMl += amountMl;
                record.donationCount++;
                if (DatabaseManager.isAvailable()) {
                    DatabaseManager.saveOrUpdateDonor(record.donorName, record.bloodType, record.totalAmountMl, record.donationCount);
                }
                return;
            }
        }
        DonationRecord newRec = new DonationRecord(donorName, bloodType, amountMl, 1);
        donations.add(newRec);
        if (DatabaseManager.isAvailable()) {
            DatabaseManager.saveOrUpdateDonor(newRec.donorName, newRec.bloodType, newRec.totalAmountMl, newRec.donationCount);
        }
    }

    public static synchronized boolean updateDonationRecord(String oldName, String newName, String newBloodType, int totalAmountMl, int donationCount) {
        for (DonationRecord record : donations) {
            if (record.donorName.equalsIgnoreCase(oldName)) {
                record.donorName = newName != null && !newName.isEmpty() ? newName : record.donorName;
                record.bloodType = newBloodType != null && !newBloodType.isEmpty() ? newBloodType : record.bloodType;
                record.totalAmountMl = totalAmountMl >= 0 ? totalAmountMl : record.totalAmountMl;
                record.donationCount = donationCount >= 0 ? donationCount : record.donationCount;

                if (DatabaseManager.isAvailable()) {
                    if (!record.donorName.equalsIgnoreCase(oldName)) {
                        DatabaseManager.deleteDonor(oldName);
                    }
                    DatabaseManager.saveOrUpdateDonor(record.donorName, record.bloodType, record.totalAmountMl, record.donationCount);
                }
                return true;
            }
        }
        return false;
    }

    public static synchronized boolean deleteDonationRecord(String donorName) {
        DonationRecord target = null;
        for (DonationRecord record : donations) {
            if (record.donorName.equalsIgnoreCase(donorName)) {
                target = record;
                break;
            }
        }
        if (target != null) {
            donations.remove(target);
            if (DatabaseManager.isAvailable()) {
                DatabaseManager.deleteDonor(donorName);
            }
            return true;
        }
        return false;
    }
}
