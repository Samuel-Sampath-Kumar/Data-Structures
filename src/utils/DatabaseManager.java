package utils;

import java.sql.*;
import java.util.ArrayList;
import java.util.List;

/**
 * Manages direct JDBC database operations exclusively with MySQL schema 'bloodbank'.
 * Provides full CRUD for:
 * 1. users (id, status, name, email, contact, password)
 * 2. donor_management (id, name, bloodtype, amount, donations, userid)
 * 3. donor_response / blood_requests (id, name, bloodtype, amount, contact, notes, donor_response, donor_id)
 */
public class DatabaseManager {
    private static final String DB_NAME = "bloodbank";
    private static final String BASE_URL = "jdbc:mysql://localhost:3306/";
    private static final String DB_URL = BASE_URL + DB_NAME + "?allowPublicKeyRetrieval=true&useSSL=false&serverTimezone=UTC&createDatabaseIfNotExist=true";

    private static String dbUser = "root";
    private static String dbPassword = "Samuel";
    private static boolean isDatabaseAvailable = false;
    private static boolean initialized = false;

    static {
        initializeDatabase();
    }

    public static synchronized void setCredentials(String user, String password) {
        dbUser = user;
        dbPassword = password;
        initialized = false;
        initializeDatabase();
    }

    public static synchronized boolean isAvailable() {
        if (!initialized) {
            initializeDatabase();
        }
        return isDatabaseAvailable;
    }

    public static Connection getConnection() throws SQLException {
        try {
            Class.forName("com.mysql.cj.jdbc.Driver");
        } catch (ClassNotFoundException e) {
            // Driver loaded via ServiceLoader/DriverManager
        }

        SQLException lastException = null;
        String[] passwordCandidates = new String[]{dbPassword, "Samuel", "root", "admin", "password", ""};

        for (String pwd : passwordCandidates) {
            if (pwd == null) continue;
            try {
                Connection conn = DriverManager.getConnection(DB_URL, dbUser, pwd);
                dbPassword = pwd;
                return conn;
            } catch (SQLException ex) {
                lastException = ex;
            }
        }
        throw lastException != null ? lastException : new SQLException("Unable to connect to MySQL database.");
    }

    public static synchronized void initializeDatabase() {
        try (Connection conn = getConnection();
             Statement stmt = conn.createStatement()) {

            stmt.execute("CREATE DATABASE IF NOT EXISTS " + DB_NAME);
            stmt.execute("USE " + DB_NAME);

            // 1. users table
            stmt.execute("CREATE TABLE IF NOT EXISTS users (" +
                    "id INT AUTO_INCREMENT PRIMARY KEY, " +
                    "status VARCHAR(50) NOT NULL, " +
                    "name VARCHAR(100) NOT NULL, " +
                    "email VARCHAR(255) NOT NULL, " +
                    "contact VARCHAR(20), " +
                    "password VARCHAR(255) NOT NULL" +
                    ")");

            // 2. donor_management table
            stmt.execute("CREATE TABLE IF NOT EXISTS donor_management (" +
                    "id INT AUTO_INCREMENT PRIMARY KEY, " +
                    "name VARCHAR(100) NOT NULL, " +
                    "bloodtype CHAR(3) NOT NULL, " +
                    "amount DECIMAL(10,2) NOT NULL, " +
                    "donations INT NOT NULL DEFAULT 1, " +
                    "userid INT DEFAULT NULL" +
                    ")");

            // Check if donor_response or blood_requests table exists
            boolean hasDonorResponse = false;
            try (ResultSet rs = stmt.executeQuery("SHOW TABLES LIKE 'donor_response'")) {
                if (rs.next()) {
                    hasDonorResponse = true;
                }
            }

            if (!hasDonorResponse) {
                stmt.execute("CREATE TABLE IF NOT EXISTS blood_requests (" +
                        "id INT AUTO_INCREMENT PRIMARY KEY, " +
                        "name VARCHAR(100) NOT NULL, " +
                        "bloodtype CHAR(3) NOT NULL, " +
                        "amount DECIMAL(10,2) NOT NULL, " +
                        "contact VARCHAR(20), " +
                        "notes VARCHAR(255), " +
                        "donor_response CHAR(3)" +
                        ")");
            }

            // 4. hospital_network table (Graph Nodes)
            stmt.execute("CREATE TABLE IF NOT EXISTS hospital_network (" +
                    "id INT AUTO_INCREMENT PRIMARY KEY, " +
                    "center_name VARCHAR(100) NOT NULL UNIQUE, " +
                    "location VARCHAR(100) NOT NULL, " +
                    "available_stock_ml INT NOT NULL DEFAULT 1000, " +
                    "contact VARCHAR(50)" +
                    ")");

            // 5. transit_routes table (Graph Edges)
            stmt.execute("CREATE TABLE IF NOT EXISTS transit_routes (" +
                    "id INT AUTO_INCREMENT PRIMARY KEY, " +
                    "source_center VARCHAR(100) NOT NULL, " +
                    "dest_center VARCHAR(100) NOT NULL, " +
                    "distance_km DECIMAL(6,2) NOT NULL, " +
                    "transit_time_mins INT NOT NULL, " +
                    "UNIQUE KEY unique_route (source_center, dest_center)" +
                    ")");

            // 6. blood_compatibility table (Graph Compatibility Edges)
            stmt.execute("CREATE TABLE IF NOT EXISTS blood_compatibility (" +
                    "id INT AUTO_INCREMENT PRIMARY KEY, " +
                    "donor_group CHAR(3) NOT NULL, " +
                    "recipient_group CHAR(3) NOT NULL, " +
                    "UNIQUE KEY unique_compat (donor_group, recipient_group)" +
                    ")");

            // 7. transit_cooler_items table (Phase 4 0/1 Knapsack)
            stmt.execute("CREATE TABLE IF NOT EXISTS transit_cooler_items (" +
                    "id INT AUTO_INCREMENT PRIMARY KEY, " +
                    "bag_id VARCHAR(50) NOT NULL UNIQUE, " +
                    "blood_type VARCHAR(10) NOT NULL, " +
                    "volume_ml INT NOT NULL, " +
                    "urgency_value INT NOT NULL, " +
                    "notes VARCHAR(255)" +
                    ")");

            // 8. patient_matching_queue table (Phase 4 Backtracking)
            stmt.execute("CREATE TABLE IF NOT EXISTS patient_matching_queue (" +
                    "id INT AUTO_INCREMENT PRIMARY KEY, " +
                    "patient_id VARCHAR(50) NOT NULL UNIQUE, " +
                    "patient_name VARCHAR(100) NOT NULL, " +
                    "blood_type VARCHAR(10) NOT NULL, " +
                    "units_required INT NOT NULL DEFAULT 1, " +
                    "priority_rank INT NOT NULL DEFAULT 2" +
                    ")");

            seedGraphDataIfEmpty(stmt);
            seedPhase4DataIfEmpty(stmt);

            isDatabaseAvailable = true;
            initialized = true;
            System.out.println("[DatabaseManager] Connected and verified tables in MySQL schema '" + DB_NAME + "'.");
        } catch (Exception e) {
            isDatabaseAvailable = false;
            initialized = true;
            System.err.println("[DatabaseManager] MySQL connection failed: " + e.getMessage());
        }
    }

    // ==========================================
    // 1. USERS TABLE OPERATIONS
    // ==========================================
    public static List<AuthenticationManager.User> loadUsers() {
        List<AuthenticationManager.User> list = new ArrayList<>();
        if (!isAvailable()) return list;

        String query = "SELECT id, status, name, email, contact, password FROM users ORDER BY id ASC";
        try (Connection conn = getConnection();
             Statement stmt = conn.createStatement();
             ResultSet rs = stmt.executeQuery(query)) {

            while (rs.next()) {
                String rawStatus = rs.getString("status");
                String name = rs.getString("name");
                String email = rs.getString("email");
                String contact = rs.getString("contact");
                String password = rs.getString("password");

                String status = ("admin".equalsIgnoreCase(rawStatus) || "administrator".equalsIgnoreCase(rawStatus)) ? "admin" : "user";
                String username = (name != null && !name.trim().isEmpty()) ? name : "user" + rs.getInt("id");

                AuthenticationManager.User u = new AuthenticationManager.User(username, password, email != null ? email : "", "O+", status, name, contact != null ? contact : "");
                list.add(u);
            }
        } catch (SQLException e) {
            System.err.println("[DatabaseManager] Error loading users: " + e.getMessage());
        }
        return list;
    }

    public static AuthenticationManager.User getUser(String identifier) {
        if (!isAvailable() || identifier == null || identifier.trim().isEmpty()) return null;

        String idClean = identifier.trim().toLowerCase();
        String idNoSpaceOrUnderscore = idClean.replaceAll("[\\s_]+", "");

        String query = "SELECT id, status, name, email, contact, password FROM users " +
                "WHERE LOWER(name) = ? OR LOWER(email) = ? " +
                "OR REPLACE(REPLACE(LOWER(name), ' ', ''), '_', '') = ? " +
                "LIMIT 1";
        try (Connection conn = getConnection();
             PreparedStatement ps = conn.prepareStatement(query)) {
            ps.setString(1, idClean);
            ps.setString(2, idClean);
            ps.setString(3, idNoSpaceOrUnderscore);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    String rawStatus = rs.getString("status");
                    String name = rs.getString("name");
                    String email = rs.getString("email");
                    String contact = rs.getString("contact");
                    String password = rs.getString("password");
                    String status = ("admin".equalsIgnoreCase(rawStatus) || "administrator".equalsIgnoreCase(rawStatus)) ? "admin" : "user";
                    return new AuthenticationManager.User(name, password, email != null ? email : "", "O+", status, name, contact != null ? contact : "");
                }
            }
        } catch (SQLException e) {
            System.err.println("[DatabaseManager] Error getting user: " + e.getMessage());
        }
        return null;
    }

    public static AuthenticationManager.User authenticate(String identifier, String password) {
        if (!isAvailable() || identifier == null || password == null) return null;

        String idClean = identifier.trim().toLowerCase();
        String idNoSpaceOrUnderscore = idClean.replaceAll("[\\s_]+", "");

        String query = "SELECT id, status, name, email, contact, password FROM users " +
                "WHERE (LOWER(name) = ? OR LOWER(email) = ? OR REPLACE(REPLACE(LOWER(name), ' ', ''), '_', '') = ?) " +
                "AND password = ? LIMIT 1";
        try (Connection conn = getConnection();
             PreparedStatement ps = conn.prepareStatement(query)) {
            ps.setString(1, idClean);
            ps.setString(2, idClean);
            ps.setString(3, idNoSpaceOrUnderscore);
            ps.setString(4, password);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    String rawStatus = rs.getString("status");
                    String name = rs.getString("name");
                    String email = rs.getString("email");
                    String contact = rs.getString("contact");
                    String pwd = rs.getString("password");
                    String status = ("admin".equalsIgnoreCase(rawStatus) || "administrator".equalsIgnoreCase(rawStatus)) ? "admin" : "user";
                    return new AuthenticationManager.User(name, pwd, email != null ? email : "", "O+", status, name, contact != null ? contact : "");
                }
            }
        } catch (SQLException e) {
            System.err.println("[DatabaseManager] Error authenticating user: " + e.getMessage());
        }
        return null;
    }

    public static boolean userExists(String username, String email) {
        if (!isAvailable()) return false;
        String query = "SELECT COUNT(*) FROM users WHERE LOWER(name) = LOWER(?) OR (email IS NOT NULL AND email != '' AND LOWER(email) = LOWER(?))";
        try (Connection conn = getConnection();
             PreparedStatement ps = conn.prepareStatement(query)) {
            ps.setString(1, username != null ? username.trim() : "");
            ps.setString(2, email != null ? email.trim() : "");
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return rs.getInt(1) > 0;
                }
            }
        } catch (SQLException e) {
            System.err.println("[DatabaseManager] Error checking user existence: " + e.getMessage());
        }
        return false;
    }

    public static boolean saveUser(String status, String name, String email, String contact, String password) {
        if (!isAvailable()) return false;
        String normalizedStatus = ("admin".equalsIgnoreCase(status) || "administrator".equalsIgnoreCase(status)) ? "admin" : "user";
        String sql = "INSERT INTO users (status, name, email, contact, password) VALUES (?, ?, ?, ?, ?)";
        try (Connection conn = getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, normalizedStatus);
            ps.setString(2, name);
            ps.setString(3, email != null ? email : "");
            ps.setString(4, contact != null ? contact : "");
            ps.setString(5, password != null ? password : "");
            ps.executeUpdate();
            return true;
        } catch (SQLException e) {
            System.err.println("[DatabaseManager] Error inserting user: " + e.getMessage());
            return false;
        }
    }

    public static boolean updateUser(String currentName, String newStatus, String newName, String newEmail, String newContact, String newPassword) {
        if (!isAvailable()) return false;
        String normalizedStatus = ("admin".equalsIgnoreCase(newStatus) || "administrator".equalsIgnoreCase(newStatus)) ? "admin" : "user";
        String sql;
        if (newPassword != null && !newPassword.trim().isEmpty()) {
            sql = "UPDATE users SET status = ?, name = ?, email = ?, contact = ?, password = ? WHERE name = ? OR email = ?";
        } else {
            sql = "UPDATE users SET status = ?, name = ?, email = ?, contact = ? WHERE name = ? OR email = ?";
        }
        try (Connection conn = getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, normalizedStatus);
            ps.setString(2, newName);
            ps.setString(3, newEmail != null ? newEmail : "");
            ps.setString(4, newContact != null ? newContact : "");
            if (newPassword != null && !newPassword.trim().isEmpty()) {
                ps.setString(5, newPassword);
                ps.setString(6, currentName);
                ps.setString(7, currentName);
            } else {
                ps.setString(5, currentName);
                ps.setString(6, currentName);
            }
            int rows = ps.executeUpdate();
            return rows > 0;
        } catch (SQLException e) {
            System.err.println("[DatabaseManager] Error updating user: " + e.getMessage());
            return false;
        }
    }

    public static boolean deleteUser(String name) {
        if (!isAvailable() || name == null) return false;
        String idClean = name.trim().toLowerCase();
        String idNoSpaceOrUnderscore = idClean.replaceAll("[\\s_]+", "");
        String sql = "DELETE FROM users WHERE LOWER(name) = ? OR LOWER(email) = ? OR REPLACE(REPLACE(LOWER(name), ' ', ''), '_', '') = ?";
        try (Connection conn = getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, idClean);
            ps.setString(2, idClean);
            ps.setString(3, idNoSpaceOrUnderscore);
            int rows = ps.executeUpdate();
            return rows > 0;
        } catch (SQLException e) {
            System.err.println("[DatabaseManager] Error deleting user: " + e.getMessage());
            return false;
        }
    }

    // ==========================================
    // 2. DONOR MANAGEMENT TABLE OPERATIONS
    // ==========================================
    public static List<DonationManager.DonationRecord> loadDonors() {
        List<DonationManager.DonationRecord> list = new ArrayList<>();
        if (!isAvailable()) return list;

        String query = "SELECT id, name, bloodtype, amount, donations FROM donor_management ORDER BY id ASC";
        try (Connection conn = getConnection();
             Statement stmt = conn.createStatement();
             ResultSet rs = stmt.executeQuery(query)) {

            while (rs.next()) {
                String name = rs.getString("name");
                String bloodType = rs.getString("bloodtype");
                int amount = (int) Math.round(rs.getDouble("amount"));
                int donations = rs.getInt("donations");
                list.add(new DonationManager.DonationRecord(name, bloodType, amount, donations));
            }
        } catch (SQLException e) {
            System.err.println("[DatabaseManager] Error loading donors: " + e.getMessage());
        }
        return list;
    }

    public static int getOrCreateDonorId(String name, String bloodType) {
        if (!isAvailable()) return 1;
        String query = "SELECT id FROM donor_management WHERE name = ? LIMIT 1";
        try (Connection conn = getConnection();
             PreparedStatement ps = conn.prepareStatement(query)) {
            ps.setString(1, name);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return rs.getInt("id");
                }
            }
        } catch (SQLException ignored) {
        }

        // Try getting any existing donor id
        try (Connection conn = getConnection();
             Statement stmt = conn.createStatement();
             ResultSet rs = stmt.executeQuery("SELECT id FROM donor_management LIMIT 1")) {
            if (rs.next()) {
                return rs.getInt("id");
            }
        } catch (SQLException ignored) {
        }

        // Insert new donor
        String insertSql = "INSERT INTO donor_management (name, bloodtype, amount, donations) VALUES (?, ?, ?, ?)";
        try (Connection conn = getConnection();
             PreparedStatement ps = conn.prepareStatement(insertSql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, name != null ? name : "Default Donor");
            ps.setString(2, bloodType != null ? bloodType : "O+");
            ps.setDouble(3, 350.0);
            ps.setInt(4, 1);
            ps.executeUpdate();
            try (ResultSet rs = ps.getGeneratedKeys()) {
                if (rs.next()) {
                    return rs.getInt(1);
                }
            }
        } catch (SQLException e) {
            System.err.println("[DatabaseManager] Error creating donor: " + e.getMessage());
        }
        return 1;
    }

    public static boolean saveOrUpdateDonor(String name, String bloodType, int amountMl, int donations) {
        if (!isAvailable()) return false;
        String checkSql = "SELECT id FROM donor_management WHERE name = ?";
        try (Connection conn = getConnection();
             PreparedStatement checkPs = conn.prepareStatement(checkSql)) {
            checkPs.setString(1, name);
            try (ResultSet rs = checkPs.executeQuery()) {
                if (rs.next()) {
                    int id = rs.getInt("id");
                    String updateSql = "UPDATE donor_management SET bloodtype = ?, amount = ?, donations = ? WHERE id = ?";
                    try (PreparedStatement updatePs = conn.prepareStatement(updateSql)) {
                        updatePs.setString(1, bloodType);
                        updatePs.setDouble(2, amountMl);
                        updatePs.setInt(3, donations);
                        updatePs.setInt(4, id);
                        updatePs.executeUpdate();
                        return true;
                    }
                } else {
                    String insertSql = "INSERT INTO donor_management (name, bloodtype, amount, donations) VALUES (?, ?, ?, ?)";
                    try (PreparedStatement insertPs = conn.prepareStatement(insertSql)) {
                        insertPs.setString(1, name);
                        insertPs.setString(2, bloodType);
                        insertPs.setDouble(3, amountMl);
                        insertPs.setInt(4, donations);
                        insertPs.executeUpdate();
                        return true;
                    }
                }
            }
        } catch (SQLException e) {
            System.err.println("[DatabaseManager] Error saving donor: " + e.getMessage());
            return false;
        }
    }

    public static boolean deleteDonor(String name) {
        if (!isAvailable()) return false;
        String sql = "DELETE FROM donor_management WHERE name = ?";
        try (Connection conn = getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, name);
            int rows = ps.executeUpdate();
            return rows > 0;
        } catch (SQLException e) {
            System.err.println("[DatabaseManager] Error deleting donor: " + e.getMessage());
            return false;
        }
    }

    public static void syncAllDonors(List<DonationManager.DonationRecord> donorList) {
        if (!isAvailable() || donorList == null) return;
        for (DonationManager.DonationRecord r : donorList) {
            saveOrUpdateDonor(r.donorName, r.bloodType, r.totalAmountMl, r.donationCount);
        }
    }

    // ==========================================
    // 3. BLOOD REQUESTS / DONOR RESPONSE TABLE OPERATIONS
    // ==========================================
    private static boolean isDonorResponseTable() {
        if (!isAvailable()) return false;
        try (Connection conn = getConnection();
             Statement stmt = conn.createStatement();
             ResultSet rs = stmt.executeQuery("SHOW TABLES LIKE 'donor_response'")) {
            return rs.next();
        } catch (SQLException e) {
            return false;
        }
    }

    public static List<BloodRequestQueue.BloodRequest> loadRequests() {
        List<BloodRequestQueue.BloodRequest> list = new ArrayList<>();
        if (!isAvailable()) return list;

        String tableName = isDonorResponseTable() ? "donor_response" : "blood_requests";
        String query = "SELECT id, name, bloodtype, amount, contact, notes, donor_response FROM " + tableName + " ORDER BY id ASC";
        try (Connection conn = getConnection();
             Statement stmt = conn.createStatement();
             ResultSet rs = stmt.executeQuery(query)) {

            while (rs.next()) {
                int id = rs.getInt("id");
                String name = rs.getString("name");
                String bloodType = rs.getString("bloodtype");
                int amount = (int) Math.round(rs.getDouble("amount"));
                String contact = rs.getString("contact");
                String notes = rs.getString("notes");
                String donorResponse = rs.getString("donor_response");

                BloodRequestQueue.BloodRequest req = new BloodRequestQueue.BloodRequest("REQ-" + id, name, bloodType, amount, contact, notes);
                if ("YES".equalsIgnoreCase(donorResponse) || "ACC".equalsIgnoreCase(donorResponse)) {
                    req.status = "ACCEPTED";
                } else if ("NO".equalsIgnoreCase(donorResponse) || "DEC".equalsIgnoreCase(donorResponse)) {
                    req.status = "DECLINED";
                } else {
                    req.status = "PENDING";
                }
                list.add(req);
            }
        } catch (SQLException e) {
            System.err.println("[DatabaseManager] Error loading requests: " + e.getMessage());
        }
        return list;
    }

    public static int saveRequest(String name, String bloodType, int amount, String contact, String notes, String donorResponse) {
        if (!isAvailable()) return -1;
        boolean isDonorResp = isDonorResponseTable();
        String sql;
        int donorId = -1;
        if (isDonorResp) {
            donorId = getOrCreateDonorId(name, bloodType);
            sql = "INSERT INTO donor_response (name, bloodtype, amount, contact, notes, donor_response, donor_id) VALUES (?, ?, ?, ?, ?, ?, ?)";
        } else {
            sql = "INSERT INTO blood_requests (name, bloodtype, amount, contact, notes, donor_response) VALUES (?, ?, ?, ?, ?, ?)";
        }

        try (Connection conn = getConnection();
             PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, name);
            ps.setString(2, bloodType);
            ps.setDouble(3, amount);
            ps.setString(4, contact != null ? contact : "");
            ps.setString(5, notes != null ? notes : "");
            ps.setString(6, donorResponse != null ? donorResponse : "PEN");
            if (isDonorResp) {
                ps.setInt(7, donorId);
            }
            ps.executeUpdate();
            try (ResultSet rs = ps.getGeneratedKeys()) {
                if (rs.next()) {
                    return rs.getInt(1);
                }
            }
        } catch (SQLException e) {
            System.err.println("[DatabaseManager] Error saving request: " + e.getMessage());
        }
        return -1;
    }

    public static boolean updateRequestStatus(int id, String donorResponse) {
        if (!isAvailable()) return false;
        String tableName = isDonorResponseTable() ? "donor_response" : "blood_requests";
        String sql = "UPDATE " + tableName + " SET donor_response = ? WHERE id = ?";
        try (Connection conn = getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, donorResponse);
            ps.setInt(2, id);
            int rows = ps.executeUpdate();
            return rows > 0;
        } catch (SQLException e) {
            System.err.println("[DatabaseManager] Error updating request: " + e.getMessage());
            return false;
        }
    }

    public static boolean deleteRequest(int id) {
        if (!isAvailable()) return false;
        String tableName = isDonorResponseTable() ? "donor_response" : "blood_requests";
        String sql = "DELETE FROM " + tableName + " WHERE id = ?";
        try (Connection conn = getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, id);
            int rows = ps.executeUpdate();
            return rows > 0;
        } catch (SQLException e) {
            System.err.println("[DatabaseManager] Error deleting request: " + e.getMessage());
            return false;
        }
    }

    public static void syncAllRequests(List<BloodRequestQueue.BloodRequest> requestList) {
        if (!isAvailable() || requestList == null) return;
        for (BloodRequestQueue.BloodRequest req : requestList) {
            String resp = "PEN";
            if ("ACCEPTED".equalsIgnoreCase(req.status)) resp = "YES";
            else if ("DECLINED".equalsIgnoreCase(req.status)) resp = "NO";
            saveRequest(req.recipientName, req.bloodType, req.amountMl, req.contact, req.notes, resp);
        }
    }

    // ==========================================
    // 4. GRAPH & HOSPITAL NETWORK OPERATIONS (PHASE 2)
    // ==========================================
    public static class HospitalNodeRecord {
        public int id;
        public String centerName;
        public String location;
        public int availableStockMl;
        public String contact;

        public HospitalNodeRecord(int id, String centerName, String location, int availableStockMl, String contact) {
            this.id = id;
            this.centerName = centerName;
            this.location = location;
            this.availableStockMl = availableStockMl;
            this.contact = contact != null ? contact : "";
        }
    }

    public static class TransitRouteRecord {
        public int id;
        public String sourceCenter;
        public String destCenter;
        public double distanceKm;
        public int transitTimeMins;

        public TransitRouteRecord(int id, String sourceCenter, String destCenter, double distanceKm, int transitTimeMins) {
            this.id = id;
            this.sourceCenter = sourceCenter;
            this.destCenter = destCenter;
            this.distanceKm = distanceKm;
            this.transitTimeMins = transitTimeMins;
        }
    }

    private static void seedGraphDataIfEmpty(Statement stmt) {
        try {
            // Seed Hospital Nodes if empty
            try (ResultSet rs = stmt.executeQuery("SELECT COUNT(*) FROM hospital_network")) {
                if (rs.next() && rs.getInt(1) == 0) {
                    stmt.execute("INSERT IGNORE INTO hospital_network (center_name, location, available_stock_ml, contact) VALUES " +
                            "('Central Blood Bank', 'Downtown Sector 1', 4500, '555-0101'), " +
                            "('City General Hospital', 'Uptown Medical Block', 2200, '555-0102'), " +
                            "('Metro Trauma Center', 'East Corridor', 1800, '555-0103'), " +
                            "('St. Jude Community Clinic', 'West Suburb', 900, '555-0104'), " +
                            "('Red Cross Regional Hub', 'South District', 3600, '555-0105'), " +
                            "('North Care Emergency Center', 'North Highway', 1200, '555-0106')");
                }
            }

            // Seed Transit Routes if empty
            try (ResultSet rs = stmt.executeQuery("SELECT COUNT(*) FROM transit_routes")) {
                if (rs.next() && rs.getInt(1) == 0) {
                    stmt.execute("INSERT IGNORE INTO transit_routes (source_center, dest_center, distance_km, transit_time_mins) VALUES " +
                            "('Central Blood Bank', 'City General Hospital', 4.5, 12), " +
                            "('City General Hospital', 'Central Blood Bank', 4.5, 12), " +
                            "('Central Blood Bank', 'Metro Trauma Center', 7.2, 18), " +
                            "('Metro Trauma Center', 'Central Blood Bank', 7.2, 18), " +
                            "('Central Blood Bank', 'Red Cross Regional Hub', 5.8, 15), " +
                            "('Red Cross Regional Hub', 'Central Blood Bank', 5.8, 15), " +
                            "('City General Hospital', 'St. Jude Community Clinic', 3.2, 8), " +
                            "('St. Jude Community Clinic', 'City General Hospital', 3.2, 8), " +
                            "('Metro Trauma Center', 'North Care Emergency Center', 6.0, 14), " +
                            "('North Care Emergency Center', 'Metro Trauma Center', 6.0, 14), " +
                            "('Red Cross Regional Hub', 'North Care Emergency Center', 8.5, 22), " +
                            "('North Care Emergency Center', 'Red Cross Regional Hub', 8.5, 22), " +
                            "('St. Jude Community Clinic', 'Red Cross Regional Hub', 9.1, 24), " +
                            "('Red Cross Regional Hub', 'St. Jude Community Clinic', 9.1, 24)");
                }
            }

            // Seed Blood Compatibility if empty
            try (ResultSet rs = stmt.executeQuery("SELECT COUNT(*) FROM blood_compatibility")) {
                if (rs.next() && rs.getInt(1) == 0) {
                    stmt.execute("INSERT IGNORE INTO blood_compatibility (donor_group, recipient_group) VALUES " +
                            "('O-', 'O-'), ('O-', 'O+'), ('O-', 'A-'), ('O-', 'A+'), ('O-', 'B-'), ('O-', 'B+'), ('O-', 'AB-'), ('O-', 'AB+'), " +
                            "('O+', 'O+'), ('O+', 'A+'), ('O+', 'B+'), ('O+', 'AB+'), " +
                            "('A-', 'A-'), ('A-', 'A+'), ('A-', 'AB-'), ('A-', 'AB+'), " +
                            "('A+', 'A+'), ('A+', 'AB+'), " +
                            "('B-', 'B-'), ('B-', 'B+'), ('B-', 'AB-'), ('B-', 'AB+'), " +
                            "('B+', 'B+'), ('B+', 'AB+'), " +
                            "('AB-', 'AB-'), ('AB-', 'AB+'), " +
                            "('AB+', 'AB+')");
                }
            }
        } catch (SQLException e) {
            System.err.println("[DatabaseManager] Note on graph seed: " + e.getMessage());
        }
    }

    public static List<HospitalNodeRecord> loadHospitalNodes() {
        List<HospitalNodeRecord> list = new ArrayList<>();
        if (!isAvailable()) return list;

        String query = "SELECT id, center_name, location, available_stock_ml, contact FROM hospital_network ORDER BY id ASC";
        try (Connection conn = getConnection();
             Statement stmt = conn.createStatement();
             ResultSet rs = stmt.executeQuery(query)) {
            while (rs.next()) {
                list.add(new HospitalNodeRecord(
                        rs.getInt("id"),
                        rs.getString("center_name"),
                        rs.getString("location"),
                        rs.getInt("available_stock_ml"),
                        rs.getString("contact")
                ));
            }
        } catch (SQLException e) {
            System.err.println("[DatabaseManager] Error loading hospital nodes: " + e.getMessage());
        }
        return list;
    }

    public static boolean saveHospitalNode(String centerName, String location, int availableStockMl, String contact) {
        if (!isAvailable() || centerName == null || centerName.trim().isEmpty()) return false;
        String sql = "INSERT INTO hospital_network (center_name, location, available_stock_ml, contact) VALUES (?, ?, ?, ?) " +
                "ON DUPLICATE KEY UPDATE location = VALUES(location), available_stock_ml = VALUES(available_stock_ml), contact = VALUES(contact)";
        try (Connection conn = getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, centerName.trim());
            ps.setString(2, location != null ? location.trim() : "General");
            ps.setInt(3, availableStockMl);
            ps.setString(4, contact != null ? contact.trim() : "");
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            System.err.println("[DatabaseManager] Error saving hospital node: " + e.getMessage());
            return false;
        }
    }

    public static List<TransitRouteRecord> loadTransitRoutes() {
        List<TransitRouteRecord> list = new ArrayList<>();
        if (!isAvailable()) return list;

        String query = "SELECT id, source_center, dest_center, distance_km, transit_time_mins FROM transit_routes ORDER BY id ASC";
        try (Connection conn = getConnection();
             Statement stmt = conn.createStatement();
             ResultSet rs = stmt.executeQuery(query)) {
            while (rs.next()) {
                list.add(new TransitRouteRecord(
                        rs.getInt("id"),
                        rs.getString("source_center"),
                        rs.getString("dest_center"),
                        rs.getDouble("distance_km"),
                        rs.getInt("transit_time_mins")
                ));
            }
        } catch (SQLException e) {
            System.err.println("[DatabaseManager] Error loading transit routes: " + e.getMessage());
        }
        return list;
    }

    public static boolean saveTransitRoute(String source, String dest, double distanceKm, int transitTimeMins) {
        if (!isAvailable() || source == null || dest == null) return false;
        String sql = "INSERT INTO transit_routes (source_center, dest_center, distance_km, transit_time_mins) VALUES (?, ?, ?, ?) " +
                "ON DUPLICATE KEY UPDATE distance_km = VALUES(distance_km), transit_time_mins = VALUES(transit_time_mins)";
        try (Connection conn = getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, source.trim());
            ps.setString(2, dest.trim());
            ps.setDouble(3, distanceKm);
            ps.setInt(4, transitTimeMins);
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            System.err.println("[DatabaseManager] Error saving transit route: " + e.getMessage());
            return false;
        }
    }

    public static boolean deleteTransitRoute(String source, String dest) {
        if (!isAvailable() || source == null || dest == null) return false;
        String sql = "DELETE FROM transit_routes WHERE (source_center = ? AND dest_center = ?) OR (source_center = ? AND dest_center = ?)";
        try (Connection conn = getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, source);
            ps.setString(2, dest);
            ps.setString(3, dest);
            ps.setString(4, source);
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            System.err.println("[DatabaseManager] Error deleting route: " + e.getMessage());
            return false;
        }
    }

    public static List<String[]> loadBloodCompatibility() {
        List<String[]> list = new ArrayList<>();
        if (!isAvailable()) return list;

        String query = "SELECT donor_group, recipient_group FROM blood_compatibility ORDER BY donor_group, recipient_group";
        try (Connection conn = getConnection();
             Statement stmt = conn.createStatement();
             ResultSet rs = stmt.executeQuery(query)) {
            while (rs.next()) {
                list.add(new String[]{rs.getString("donor_group"), rs.getString("recipient_group")});
            }
        } catch (SQLException e) {
            System.err.println("[DatabaseManager] Error loading compatibility: " + e.getMessage());
        }
        return list;
    }

    // ==========================================
    // 7. PHASE 4 PERSISTENCE & SEEDING (COOLERS & MATCHING)
    // ==========================================
    private static void seedPhase4DataIfEmpty(Statement stmt) {
        try {
            // Seed transit cooler items if empty
            try (ResultSet rs = stmt.executeQuery("SELECT COUNT(*) FROM transit_cooler_items")) {
                if (rs.next() && rs.getInt(1) == 0) {
                    stmt.execute("INSERT IGNORE INTO transit_cooler_items (bag_id, blood_type, volume_ml, urgency_value, notes) VALUES " +
                            "('BAG-01', 'O-', 350, 95, 'Universal donor emergency reserve (1u=350ml)'), " +
                            "('BAG-02', 'A+', 350, 75, 'Trauma ICU standard unit (1u=350ml)'), " +
                            "('BAG-03', 'O+', 700, 85, 'Double red cell batch (2u=700ml)'), " +
                            "('BAG-04', 'B+', 350, 70, 'Surgical reserve (1u=350ml)'), " +
                            "('BAG-05', 'AB-', 350, 90, 'Rare blood type pediatric emergency (1u=350ml)'), " +
                            "('BAG-06', 'A-', 350, 80, 'Obstetric hemorrhage reserve (1u=350ml)'), " +
                            "('BAG-07', 'O-', 350, 95, 'Critical ambulance dispatch unit (1u=350ml)'), " +
                            "('BAG-08', 'B-', 350, 85, 'Rare group cardiac surgery unit (1u=350ml)')");
                }
            }

            // Seed patient matching queue if empty
            try (ResultSet rs = stmt.executeQuery("SELECT COUNT(*) FROM patient_matching_queue")) {
                if (rs.next() && rs.getInt(1) == 0) {
                    stmt.execute("INSERT IGNORE INTO patient_matching_queue (patient_id, patient_name, blood_type, units_required, priority_rank) VALUES " +
                            "('REQ-P01', 'David Miller', 'O-', 1, 1), " +
                            "('REQ-P02', 'Sarah Jenkins', 'A+', 2, 2), " +
                            "('REQ-P03', 'Robert Chen', 'B+', 1, 1), " +
                            "('REQ-P04', 'Emma Watson', 'AB-', 1, 2), " +
                            "('REQ-P05', 'Michael Brown', 'O+', 1, 3)");
                }
            }
        } catch (SQLException e) {
            System.err.println("[DatabaseManager] Note on Phase 4 seed: " + e.getMessage());
        }
    }

    public static List<AlgorithmicProblemSolver.BloodBagItem> loadCoolerItems() {
        List<AlgorithmicProblemSolver.BloodBagItem> list = new ArrayList<>();
        if (!isAvailable()) {
            return getFallbackCoolerItems();
        }

        String query = "SELECT bag_id, blood_type, volume_ml, urgency_value, notes FROM transit_cooler_items ORDER BY id ASC";
        try (Connection conn = getConnection();
             Statement stmt = conn.createStatement();
             ResultSet rs = stmt.executeQuery(query)) {
            while (rs.next()) {
                list.add(new AlgorithmicProblemSolver.BloodBagItem(
                        rs.getString("bag_id"),
                        rs.getString("blood_type"),
                        rs.getInt("volume_ml"),
                        rs.getInt("urgency_value"),
                        rs.getString("notes")
                ));
            }
        } catch (SQLException e) {
            System.err.println("[DatabaseManager] Error loading cooler items: " + e.getMessage());
            return getFallbackCoolerItems();
        }

        if (list.isEmpty()) {
            return getFallbackCoolerItems();
        }
        return list;
    }

    public static boolean saveCoolerItem(AlgorithmicProblemSolver.BloodBagItem item) {
        if (!isAvailable() || item == null) return false;
        String sql = "INSERT INTO transit_cooler_items (bag_id, blood_type, volume_ml, urgency_value, notes) VALUES (?, ?, ?, ?, ?) " +
                "ON DUPLICATE KEY UPDATE blood_type = VALUES(blood_type), volume_ml = VALUES(volume_ml), urgency_value = VALUES(urgency_value), notes = VALUES(notes)";
        try (Connection conn = getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, item.bagId);
            ps.setString(2, item.bloodType);
            ps.setInt(3, item.volumeMl);
            ps.setInt(4, item.urgencyScore);
            ps.setString(5, item.notes);
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            System.err.println("[DatabaseManager] Error saving cooler item: " + e.getMessage());
            return false;
        }
    }

    public static List<AlgorithmicProblemSolver.BloodBagItem> getFallbackCoolerItems() {
        List<AlgorithmicProblemSolver.BloodBagItem> list = new ArrayList<>();
        list.add(new AlgorithmicProblemSolver.BloodBagItem("BAG-01", "O-", 350, 95, "Universal donor reserve"));
        list.add(new AlgorithmicProblemSolver.BloodBagItem("BAG-02", "A+", 350, 75, "Trauma ICU standard unit"));
        list.add(new AlgorithmicProblemSolver.BloodBagItem("BAG-03", "O+", 700, 85, "Double red cell batch"));
        list.add(new AlgorithmicProblemSolver.BloodBagItem("BAG-04", "B+", 350, 70, "Surgical reserve"));
        list.add(new AlgorithmicProblemSolver.BloodBagItem("BAG-05", "AB-", 350, 90, "Rare blood pediatric unit"));
        list.add(new AlgorithmicProblemSolver.BloodBagItem("BAG-06", "A-", 350, 80, "Obstetric reserve"));
        list.add(new AlgorithmicProblemSolver.BloodBagItem("BAG-07", "O-", 350, 95, "Ambulance emergency unit"));
        list.add(new AlgorithmicProblemSolver.BloodBagItem("BAG-08", "B-", 350, 85, "Cardiac surgery unit"));
        return list;
    }

    public static List<AlgorithmicProblemSolver.PatientRequisition> loadPatientRequisitions() {
        List<AlgorithmicProblemSolver.PatientRequisition> list = new ArrayList<>();
        if (!isAvailable()) {
            return getFallbackPatientRequisitions();
        }

        String query = "SELECT patient_id, patient_name, blood_type, units_required, priority_rank FROM patient_matching_queue ORDER BY priority_rank ASC, id ASC";
        try (Connection conn = getConnection();
             Statement stmt = conn.createStatement();
             ResultSet rs = stmt.executeQuery(query)) {
            while (rs.next()) {
                list.add(new AlgorithmicProblemSolver.PatientRequisition(
                        rs.getString("patient_id"),
                        rs.getString("patient_name"),
                        rs.getString("blood_type"),
                        rs.getInt("units_required"),
                        rs.getInt("priority_rank")
                ));
            }
        } catch (SQLException e) {
            System.err.println("[DatabaseManager] Error loading patient requisitions: " + e.getMessage());
            return getFallbackPatientRequisitions();
        }

        if (list.isEmpty()) {
            return getFallbackPatientRequisitions();
        }
        return list;
    }

    public static boolean savePatientRequisition(AlgorithmicProblemSolver.PatientRequisition req) {
        if (!isAvailable() || req == null) return false;
        String sql = "INSERT INTO patient_matching_queue (patient_id, patient_name, blood_type, units_required, priority_rank) VALUES (?, ?, ?, ?, ?) " +
                "ON DUPLICATE KEY UPDATE patient_name = VALUES(patient_name), blood_type = VALUES(blood_type), units_required = VALUES(units_required), priority_rank = VALUES(priority_rank)";
        try (Connection conn = getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, req.patientId);
            ps.setString(2, req.patientName);
            ps.setString(3, req.bloodType);
            ps.setInt(4, req.unitsRequired);
            ps.setInt(5, req.priorityRank);
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            System.err.println("[DatabaseManager] Error saving patient requisition: " + e.getMessage());
            return false;
        }
    }

    public static List<AlgorithmicProblemSolver.PatientRequisition> getFallbackPatientRequisitions() {
        List<AlgorithmicProblemSolver.PatientRequisition> list = new ArrayList<>();
        list.add(new AlgorithmicProblemSolver.PatientRequisition("REQ-P01", "David Miller", "O-", 1, 1));
        list.add(new AlgorithmicProblemSolver.PatientRequisition("REQ-P02", "Sarah Jenkins", "A+", 2, 2));
        list.add(new AlgorithmicProblemSolver.PatientRequisition("REQ-P03", "Robert Chen", "B+", 1, 1));
        list.add(new AlgorithmicProblemSolver.PatientRequisition("REQ-P04", "Emma Watson", "AB-", 1, 2));
        list.add(new AlgorithmicProblemSolver.PatientRequisition("REQ-P05", "Michael Brown", "O+", 1, 3));
        return list;
    }
}
