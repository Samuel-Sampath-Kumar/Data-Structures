package utils;

import java.util.LinkedList;
import java.util.List;

public class AuthenticationManager {
    
    // User credential class
    public static class User {
        public String username;
        public String password;
        public String role;
        public String email;
        public String bloodType;
        public String fullName;
        public String contactNumber;
        
        public User(String username, String password, String role) {
            this(username, password, "", "", role, username, "");
        }
        
        public User(String username, String password, String email, String bloodType, String role) {
            this(username, password, email, bloodType, role, username, "");
        }

        public User(String username, String password, String email, String bloodType, String role, String fullName, String contactNumber) {
            this.username = username;
            this.password = password;
            this.email = email != null ? email : "";
            this.bloodType = bloodType != null ? bloodType : "O+";
            this.role = ("admin".equalsIgnoreCase(role) || "administrator".equalsIgnoreCase(role)) ? "admin" : "user";
            this.fullName = fullName != null && !fullName.isEmpty() ? fullName : username;
            this.contactNumber = contactNumber != null ? contactNumber : "";
        }
    }

    public static boolean isAdmin(String username) {
        String role = getUserRole(username);
        return "admin".equalsIgnoreCase(role) || "administrator".equalsIgnoreCase(role);
    }

    public static User getUser(String username) {
        return DatabaseManager.getUser(username);
    }
    
    public static boolean authenticate(String username, String password) {
        User user = DatabaseManager.authenticate(username, password);
        return user != null;
    }
    
    public static String getUserRole(String username) {
        User user = DatabaseManager.getUser(username);
        if (user != null) {
            return ("admin".equalsIgnoreCase(user.role) || "administrator".equalsIgnoreCase(user.role)) ? "admin" : "user";
        }
        return "user";
    }
    
    public static String getUserEmail(String username) {
        User user = DatabaseManager.getUser(username);
        return user != null ? user.email : "";
    }
    
    public static String getUserBloodType(String username) {
        User user = DatabaseManager.getUser(username);
        return user != null ? user.bloodType : "";
    }
    
    public static boolean isValidUsername(String username) {
        return username != null && username.length() >= 3 && username.matches("^[a-zA-Z0-9_]+$");
    }
    
    public static boolean isValidPassword(String password) {
        return password != null && password.length() >= 4;
    }
    
    // Add a new user directly to MySQL database
    public static boolean addUser(String username, String password, String email, String bloodType, String role) {
        return addUser(username, password, email, bloodType, role, username, "");
    }

    public static boolean addUser(String username, String password, String email, String bloodType, String role, String fullName, String contactNumber) {
        if (DatabaseManager.userExists(username, email)) {
            return false;
        }
        String normalizedRole = ("admin".equalsIgnoreCase(role) || "administrator".equalsIgnoreCase(role)) ? "admin" : "user";
        String nameToSave = (fullName != null && !fullName.trim().isEmpty()) ? fullName.trim() : username;
        return DatabaseManager.saveUser(normalizedRole, nameToSave, email, contactNumber, password);
    }
    
    // Overloaded method for backward compatibility
    public static boolean addUser(String username, String password, String role) {
        return addUser(username, password, "", "", role);
    }
    
    // Update user details directly in MySQL database
    public static boolean updateUser(String username, String email, String bloodType, String role, String fullName, String contactNumber) {
        String nameToSave = (fullName != null && !fullName.trim().isEmpty()) ? fullName.trim() : username;
        return DatabaseManager.updateUser(username, role, nameToSave, email, contactNumber, null);
    }

    // Remove a user directly from MySQL database and push to DeletedUserStack
    public static boolean removeUser(String username) {
        User user = DatabaseManager.getUser(username);
        if (user != null) {
            DeletedUserStack.pushDeletedUser(user);
            return DatabaseManager.deleteUser(username);
        }
        return false;
    }
    
    // Get all users directly from MySQL database
    public static LinkedList<User> getAllUsers() {
        return new LinkedList<>(DatabaseManager.loadUsers());
    }
}
