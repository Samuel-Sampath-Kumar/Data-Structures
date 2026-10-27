package utils;

import java.util.ArrayList;
import java.util.LinkedList;
import java.util.List;
import java.util.Queue;

/**
 * Phase 2 - Hierarchical Structures: Binary Search Tree (BST)
 * Organizes donor data in a hierarchical tree structure ordered lexicographically by donor name.
 * Provides:
 * 1. O(log n) average time search, insert, and delete.
 * 2. Tree Traversals: In-order, Pre-order, Post-order, and Level-order.
 * 3. ASCII visual rendering for graphical display.
 */
public class DonorBST {

    public static class Node {
        public String donorName;
        public String bloodType;
        public int totalAmountMl;
        public int donationCount;
        public Node left;
        public Node right;

        public Node(String donorName, String bloodType, int totalAmountMl, int donationCount) {
            this.donorName = donorName != null ? donorName.trim() : "Unknown";
            this.bloodType = bloodType != null ? bloodType.trim().toUpperCase() : "O+";
            this.totalAmountMl = Math.max(0, totalAmountMl);
            this.donationCount = Math.max(1, donationCount);
            this.left = null;
            this.right = null;
        }

        public Node(DonationManager.DonationRecord record) {
            this(record.donorName, record.bloodType, record.totalAmountMl, record.donationCount);
        }

        @Override
        public String toString() {
            return "[" + donorName + " (" + bloodType + ", " + totalAmountMl + "ml, " + donationCount + " donations)]";
        }
    }

    private Node root;
    private int nodeCount;

    public DonorBST() {
        this.root = null;
        this.nodeCount = 0;
    }

    /**
     * Inserts a new donor record into the Binary Search Tree.
     * Uses case-insensitive comparison of donorName.
     */
    public synchronized boolean insert(String donorName, String bloodType, int amountMl, int donationCount) {
        if (donorName == null || donorName.trim().isEmpty()) return false;
        Node newNode = new Node(donorName, bloodType, amountMl, donationCount);
        if (root == null) {
            root = newNode;
            nodeCount++;
            return true;
        }

        Node current = root;
        Node parent = null;
        while (current != null) {
            parent = current;
            int cmp = donorName.trim().compareToIgnoreCase(current.donorName);
            if (cmp < 0) {
                current = current.left;
            } else if (cmp > 0) {
                current = current.right;
            } else {
                // Key already exists: update existing node values
                current.bloodType = bloodType;
                current.totalAmountMl = amountMl;
                current.donationCount = donationCount;
                return true;
            }
        }

        int cmp = donorName.trim().compareToIgnoreCase(parent.donorName);
        if (cmp < 0) {
            parent.left = newNode;
        } else {
            parent.right = newNode;
        }
        nodeCount++;
        return true;
    }

    public synchronized boolean insert(DonationManager.DonationRecord record) {
        if (record == null) return false;
        return insert(record.donorName, record.bloodType, record.totalAmountMl, record.donationCount);
    }

    /**
     * Searches for a donor node by name in O(log n) average time.
     */
    public synchronized Node search(String donorName) {
        if (donorName == null || root == null) return null;
        Node current = root;
        while (current != null) {
            int cmp = donorName.trim().compareToIgnoreCase(current.donorName);
            if (cmp == 0) {
                return current;
            } else if (cmp < 0) {
                current = current.left;
            } else {
                current = current.right;
            }
        }
        return null;
    }

    public synchronized boolean contains(String donorName) {
        return search(donorName) != null;
    }

    /**
     * Deletes a donor node from the BST, handling leaf, 1-child, and 2-child cases.
     */
    public synchronized boolean delete(String donorName) {
        if (donorName == null || root == null) return false;
        int initialCount = nodeCount;
        root = deleteRecursive(root, donorName.trim());
        return nodeCount < initialCount;
    }

    private Node deleteRecursive(Node current, String donorName) {
        if (current == null) return null;

        int cmp = donorName.compareToIgnoreCase(current.donorName);
        if (cmp < 0) {
            current.left = deleteRecursive(current.left, donorName);
        } else if (cmp > 0) {
            current.right = deleteRecursive(current.right, donorName);
        } else {
            // Node found
            nodeCount--;

            // Case 1: Leaf node (no children)
            if (current.left == null && current.right == null) {
                return null;
            }

            // Case 2: One child
            if (current.left == null) {
                return current.right;
            }
            if (current.right == null) {
                return current.left;
            }

            // Case 3: Two children -> find in-order successor (smallest in right subtree)
            Node successor = findMin(current.right);
            current.donorName = successor.donorName;
            current.bloodType = successor.bloodType;
            current.totalAmountMl = successor.totalAmountMl;
            current.donationCount = successor.donationCount;
            // Delete successor from right subtree
            nodeCount++; // compensate because deleteRecursive will decrement nodeCount again
            current.right = deleteRecursive(current.right, successor.donorName);
        }
        return current;
    }

    private Node findMin(Node node) {
        while (node.left != null) {
            node = node.left;
        }
        return node;
    }

    // ==========================================
    // TREE TRAVERSALS (Inorder, Preorder, Postorder, Levelorder)
    // ==========================================

    /**
     * In-order Traversal (Left -> Root -> Right):
     * Returns donor records in sorted ascending alphabetical order.
     */
    public synchronized List<Node> inorderTraversal() {
        List<Node> list = new ArrayList<>();
        inorderHelper(root, list);
        return list;
    }

    private void inorderHelper(Node node, List<Node> list) {
        if (node != null) {
            inorderHelper(node.left, list);
            list.add(node);
            inorderHelper(node.right, list);
        }
    }

    /**
     * Pre-order Traversal (Root -> Left -> Right):
     * Useful for tree serialization and copying tree hierarchy.
     */
    public synchronized List<Node> preorderTraversal() {
        List<Node> list = new ArrayList<>();
        preorderHelper(root, list);
        return list;
    }

    private void preorderHelper(Node node, List<Node> list) {
        if (node != null) {
            list.add(node);
            preorderHelper(node.left, list);
            preorderHelper(node.right, list);
        }
    }

    /**
     * Post-order Traversal (Left -> Right -> Root):
     * Useful for bottom-up calculations, subtree deletion, and cleanup.
     */
    public synchronized List<Node> postorderTraversal() {
        List<Node> list = new ArrayList<>();
        postorderHelper(root, list);
        return list;
    }

    private void postorderHelper(Node node, List<Node> list) {
        if (node != null) {
            postorderHelper(node.left, list);
            postorderHelper(node.right, list);
            list.add(node);
        }
    }

    /**
     * Level-order (BFS) Traversal:
     * Explores nodes level-by-level using a FIFO queue.
     */
    public synchronized List<Node> levelOrderTraversal() {
        List<Node> list = new ArrayList<>();
        if (root == null) return list;

        Queue<Node> queue = new LinkedList<>();
        queue.add(root);
        while (!queue.isEmpty()) {
            Node current = queue.poll();
            list.add(current);
            if (current.left != null) queue.add(current.left);
            if (current.right != null) queue.add(current.right);
        }
        return list;
    }

    // ==========================================
    // TREE METRICS & VISUALIZATION
    // ==========================================

    public synchronized int size() {
        return nodeCount;
    }

    public synchronized boolean isEmpty() {
        return root == null || nodeCount == 0;
    }

    public synchronized int getHeight() {
        return calculateHeight(root);
    }

    private int calculateHeight(Node node) {
        if (node == null) return 0;
        return 1 + Math.max(calculateHeight(node.left), calculateHeight(node.right));
    }

    public synchronized void clear() {
        root = null;
        nodeCount = 0;
    }

    public synchronized Node getRoot() {
        return root;
    }

    /**
     * Produces a readable hierarchical ASCII representation of the tree structure.
     */
    public synchronized String getTreeVisualString() {
        if (root == null) {
            return "(Empty Tree)";
        }
        StringBuilder sb = new StringBuilder();
        buildAsciiTree(root, "", true, sb);
        return sb.toString();
    }

    private void buildAsciiTree(Node node, String prefix, boolean isTail, StringBuilder sb) {
        if (node != null) {
            sb.append(prefix).append(isTail ? "└── " : "├── ").append(node.donorName)
                    .append(" (").append(node.bloodType).append(", ").append(node.totalAmountMl).append("ml)\n");
            List<Node> children = new ArrayList<>();
            if (node.left != null || node.right != null) {
                if (node.left != null) children.add(node.left);
                else children.add(null);
                if (node.right != null) children.add(node.right);
                else children.add(null);
            }
            for (int i = 0; i < children.size(); i++) {
                Node child = children.get(i);
                boolean childIsTail = (i == children.size() - 1);
                if (child != null) {
                    buildAsciiTree(child, prefix + (isTail ? "    " : "│   "), childIsTail, sb);
                } else {
                    sb.append(prefix).append(isTail ? "    " : "│   ").append(childIsTail ? "└── [null]\n" : "├── [null]\n");
                }
            }
        }
    }

    /**
     * Factory method: Builds and populates a DonorBST from the current DonationManager records.
     */
    public static synchronized DonorBST buildFromDonationManager() {
        DonorBST bst = new DonorBST();
        List<DonationManager.DonationRecord> records = DonationManager.getDonationRecords();
        for (DonationManager.DonationRecord r : records) {
            bst.insert(r);
        }
        return bst;
    }
}
