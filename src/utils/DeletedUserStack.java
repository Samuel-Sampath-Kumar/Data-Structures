package utils;

import java.util.ArrayList;
import java.util.List;
import java.util.Stack;

public class DeletedUserStack {

    public static class DeletedUser {
        public String username;
        public String password;
        public String role;
        public String email;
        public String bloodType;
        public String fullName;
        public String contactNumber;
        public long deletionTime;

        public DeletedUser(String username, String password, String role) {
            this(username, password, "", "", role, username, "");
        }

        public DeletedUser(String username, String password, String email, String bloodType, String role, String fullName, String contactNumber) {
            this.username = username;
            this.password = password;
            this.email = email != null ? email : "";
            this.bloodType = bloodType != null ? bloodType : "";
            this.role = role != null ? role : "User";
            this.fullName = fullName != null ? fullName : username;
            this.contactNumber = contactNumber != null ? contactNumber : "";
            this.deletionTime = System.currentTimeMillis();
        }

        @Override
        public String toString() {
            return "DeletedUser{" +
                    "username='" + username + '\'' +
                    ", role='" + role + '\'' +
                    ", fullName='" + fullName + '\'' +
                    ", deletedAt=" + new java.util.Date(deletionTime) +
                    '}';
        }
    }

    private static final Stack<DeletedUser> deletedUserStack = new Stack<>();
    private static final int MAX_STACK_SIZE = 100;

    public static synchronized void pushDeletedUser(AuthenticationManager.User user) {
        if (user == null) return;
        pushDeletedUser(user.username, user.password, user.email, user.bloodType, user.role, user.fullName, user.contactNumber);
    }

    public static synchronized void pushDeletedUser(String username, String password, String role) {
        pushDeletedUser(username, password, "", "", role, username, "");
    }

    public static synchronized void pushDeletedUser(String username, String password, String email, String bloodType, String role, String fullName, String contactNumber) {
        if (deletedUserStack.size() >= MAX_STACK_SIZE) {
            // Remove bottom element to maintain max size
            deletedUserStack.remove(0);
        }
        DeletedUser deletedUser = new DeletedUser(username, password, email, bloodType, role, fullName, contactNumber);
        deletedUserStack.push(deletedUser);
        System.out.println("User '" + username + "' pushed to deleted users stack (LIFO)");
    }

    public static synchronized DeletedUser peekDeletedUser() {
        if (deletedUserStack.isEmpty()) {
            return null;
        }
        return deletedUserStack.peek();
    }

    public static synchronized DeletedUser popDeletedUser() {
        if (deletedUserStack.isEmpty()) {
            return null;
        }
        DeletedUser user = deletedUserStack.pop();
        System.out.println("User '" + user.username + "' popped from deleted users stack");
        return user;
    }

    public static synchronized DeletedUser restoreLastDeletedUser() {
        if (deletedUserStack.isEmpty()) {
            return null;
        }
        DeletedUser user = deletedUserStack.pop();
        AuthenticationManager.addUser(user.username, user.password, user.email, user.bloodType, user.role, user.fullName, user.contactNumber);
        System.out.println("User '" + user.username + "' restored from deleted users stack");
        return user;
    }

    public static synchronized boolean restoreDeletedUser(String username) {
        DeletedUser target = null;
        for (DeletedUser u : deletedUserStack) {
            if (u.username.equalsIgnoreCase(username)) {
                target = u;
                break;
            }
        }
        if (target != null) {
            deletedUserStack.remove(target);
            AuthenticationManager.addUser(target.username, target.password, target.email, target.bloodType, target.role, target.fullName, target.contactNumber);
            System.out.println("User '" + username + "' restored from deleted users stack");
            return true;
        }
        return false;
    }

    public static synchronized DeletedUser permanentlyDeleteLast() {
        return popDeletedUser();
    }

    public static synchronized boolean permanentlyDeleteUser(String username) {
        DeletedUser target = null;
        for (DeletedUser u : deletedUserStack) {
            if (u.username.equalsIgnoreCase(username)) {
                target = u;
                break;
            }
        }
        if (target != null) {
            deletedUserStack.remove(target);
            System.out.println("User '" + username + "' permanently deleted from stack");
            return true;
        }
        return false;
    }

    public static synchronized int getStackSize() {
        return deletedUserStack.size();
    }

    public static synchronized List<DeletedUser> getDeletedUsers() {
        // Return in LIFO order (top of stack first)
        List<DeletedUser> list = new ArrayList<>();
        for (int i = deletedUserStack.size() - 1; i >= 0; i--) {
            list.add(deletedUserStack.get(i));
        }
        return list;
    }

    public static synchronized boolean isEmpty() {
        return deletedUserStack.isEmpty();
    }

    public static synchronized void clearStack() {
        deletedUserStack.clear();
        System.out.println("Deleted users stack cleared");
    }

    public static synchronized void displayAllDeletedUsers() {
        if (deletedUserStack.isEmpty()) {
            System.out.println("No deleted users in stack");
            return;
        }
        System.out.println("\n=== Deleted Users Stack (LIFO - Top to Bottom) ===");
        int index = 1;
        for (int i = deletedUserStack.size() - 1; i >= 0; i--) {
            System.out.println(index + ". " + deletedUserStack.get(i));
            index++;
        }
        System.out.println("===================================================\n");
    }
}
