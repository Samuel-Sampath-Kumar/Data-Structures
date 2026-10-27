package utils;

import java.util.ArrayList;
import java.util.LinkedList;
import java.util.List;
import java.util.Queue;

public class BloodRequestQueue {

    public static class BloodRequest {
        public String requestId;
        public String recipientName;
        public String bloodType;
        public int amountMl;
        public String contact;
        public String notes;
        public String status; // "PENDING", "ACCEPTED", "DECLINED"
        public String donorName;
        public long requestTime;

        public BloodRequest(String requestId, String recipientName, String bloodType, int amountMl, String contact, String notes) {
            this.requestId = requestId;
            this.recipientName = recipientName;
            this.bloodType = bloodType;
            this.amountMl = amountMl;
            this.contact = contact != null ? contact : "";
            this.notes = notes != null ? notes : "";
            this.status = "PENDING";
            this.donorName = "";
            this.requestTime = System.currentTimeMillis();
        }

        @Override
        public String toString() {
            return "BloodRequest{" +
                    "ID='" + requestId + '\'' +
                    ", recipient='" + recipientName + '\'' +
                    ", bloodType='" + bloodType + '\'' +
                    ", amount=" + amountMl + "ml" +
                    ", status='" + status + '\'' +
                    ", donor='" + donorName + '\'' +
                    '}';
        }
    }

    private static final Queue<BloodRequest> requestQueue = new LinkedList<>();
    private static int requestCounter = 1001;
    private static boolean isLoaded = false;

    static {
        loadData();
    }

    private static synchronized void loadData() {
        if (isLoaded) return;
        if (DatabaseManager.isAvailable()) {
            List<BloodRequest> dbReqs = DatabaseManager.loadRequests();
            if (dbReqs != null && !dbReqs.isEmpty()) {
                requestQueue.clear();
                requestQueue.addAll(dbReqs);
                isLoaded = true;
                return;
            }
        }

        // Pre-populate with initial recipient requests in FIFO queue
        requestQueue.clear();
        addRequestInternal("Emily Watson", "O+", 350, "555-0192", "Urgent - City Hospital ICU");
        addRequestInternal("Michael Chang", "A-", 350, "555-0144", "Scheduled Surgery - Metro Clinic");
        addRequestInternal("Sophia Martinez", "B+", 500, "555-0188", "Emergency Need - General Hospital");
        isLoaded = true;

        if (DatabaseManager.isAvailable()) {
            DatabaseManager.syncAllRequests(new ArrayList<>(requestQueue));
        }
    }

    private static synchronized BloodRequest addRequestInternal(String recipientName, String bloodType, int amountMl, String contact, String notes) {
        String reqId = "REQ-" + (requestCounter++);
        BloodRequest req = new BloodRequest(reqId, recipientName, bloodType, amountMl, contact, notes);
        requestQueue.add(req);
        return req;
    }

    public static synchronized BloodRequest addRequest(String recipientName, String bloodType, int amountMl, String contact, String notes) {
        String reqId = "REQ-" + (requestCounter++);
        BloodRequest req = new BloodRequest(reqId, recipientName, bloodType, amountMl, contact, notes);
        requestQueue.add(req);

        if (DatabaseManager.isAvailable()) {
            int dbId = DatabaseManager.saveRequest(recipientName, bloodType, amountMl, contact, notes, "PEN");
            if (dbId > 0) {
                req.requestId = "REQ-" + dbId;
            }
        }

        System.out.println("Blood request " + req.requestId + " added to queue for recipient: " + recipientName);
        return req;
    }

    public static synchronized void addRequest(BloodRequest request) {
        if (request != null) {
            requestQueue.add(request);
            if (DatabaseManager.isAvailable()) {
                String resp = "PEN";
                if ("ACCEPTED".equalsIgnoreCase(request.status)) resp = "YES";
                else if ("DECLINED".equalsIgnoreCase(request.status)) resp = "NO";
                DatabaseManager.saveRequest(request.recipientName, request.bloodType, request.amountMl, request.contact, request.notes, resp);
            }
        }
    }

    public static synchronized BloodRequest peekNextRequest() {
        refreshFromDbIfAvailable();
        return requestQueue.peek();
    }

    public static synchronized BloodRequest pollNextRequest() {
        refreshFromDbIfAvailable();
        BloodRequest polled = requestQueue.poll();
        if (polled != null && DatabaseManager.isAvailable()) {
            int id = extractId(polled.requestId);
            if (id > 0) {
                DatabaseManager.deleteRequest(id);
            }
        }
        return polled;
    }

    public static synchronized BloodRequest getRequestById(String requestId) {
        for (BloodRequest req : getAllRequests()) {
            if (req.requestId.equalsIgnoreCase(requestId)) {
                return req;
            }
        }
        return null;
    }

    public static synchronized boolean agreeToDonate(String requestId, String donorName) {
        BloodRequest target = getRequestById(requestId);
        if (target != null && "PENDING".equalsIgnoreCase(target.status)) {
            target.status = "ACCEPTED";
            target.donorName = donorName;
            if (DatabaseManager.isAvailable()) {
                int id = extractId(requestId);
                if (id > 0) {
                    DatabaseManager.updateRequestStatus(id, "YES");
                }
            }
            System.out.println("Donor '" + donorName + "' agreed to fulfill request " + requestId + " (" + target.amountMl + "ml " + target.bloodType + ")");
            return true;
        }
        return false;
    }

    public static synchronized boolean declineRequest(String requestId, String donorName) {
        BloodRequest target = getRequestById(requestId);
        if (target != null && "PENDING".equalsIgnoreCase(target.status)) {
            target.status = "DECLINED";
            target.donorName = "Declined by " + donorName;
            if (DatabaseManager.isAvailable()) {
                int id = extractId(requestId);
                if (id > 0) {
                    DatabaseManager.updateRequestStatus(id, "NO");
                }
            }
            System.out.println("Donor '" + donorName + "' declined request " + requestId);
            return true;
        }
        return false;
    }

    public static synchronized boolean removeRequest(String requestId) {
        BloodRequest target = getRequestById(requestId);
        if (target != null) {
            requestQueue.remove(target);
            if (DatabaseManager.isAvailable()) {
                int id = extractId(requestId);
                if (id > 0) {
                    DatabaseManager.deleteRequest(id);
                }
            }
            System.out.println("Blood request " + requestId + " removed from queue");
            return true;
        }
        return false;
    }

    public static synchronized List<BloodRequest> getAllRequests() {
        refreshFromDbIfAvailable();
        return new ArrayList<>(requestQueue);
    }

    public static synchronized List<BloodRequest> getPendingRequests() {
        List<BloodRequest> pending = new ArrayList<>();
        for (BloodRequest req : getAllRequests()) {
            if ("PENDING".equalsIgnoreCase(req.status)) {
                pending.add(req);
            }
        }
        return pending;
    }

    public static synchronized int getQueueSize() {
        return getAllRequests().size();
    }

    public static synchronized int getPendingCount() {
        int count = 0;
        for (BloodRequest req : getAllRequests()) {
            if ("PENDING".equalsIgnoreCase(req.status)) {
                count++;
            }
        }
        return count;
    }

    public static synchronized boolean isEmpty() {
        return getAllRequests().isEmpty();
    }

    public static synchronized void clearQueue() {
        requestQueue.clear();
        if (DatabaseManager.isAvailable()) {
            DatabaseManager.syncAllRequests(new ArrayList<>());
        }
        System.out.println("Blood request queue cleared");
    }

    private static void refreshFromDbIfAvailable() {
        if (DatabaseManager.isAvailable()) {
            List<BloodRequest> dbReqs = DatabaseManager.loadRequests();
            if (dbReqs != null && !dbReqs.isEmpty()) {
                requestQueue.clear();
                requestQueue.addAll(dbReqs);
            }
        }
    }

    private static int extractId(String requestId) {
        try {
            if (requestId.startsWith("REQ-")) {
                return Integer.parseInt(requestId.substring(4));
            }
            return Integer.parseInt(requestId);
        } catch (NumberFormatException e) {
            return -1;
        }
    }
}
