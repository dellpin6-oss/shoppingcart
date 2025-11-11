package shopingcart;

import java.io.InputStream;
import java.io.IOException;
import java.sql.*;
import java.util.*;

public class ShoppingCartMain {
    private static final Map<Integer, Integer> cart = new HashMap<>();

    public static void main(String[] args) {
        Properties props = new Properties();

        // ✅ Load db.properties from classpath (works for Maven projects)
        try (InputStream input = ShoppingCartMain.class.getClassLoader().getResourceAsStream("db.properties")) {
            if (input == null) {
                System.out.println("❌ Unable to find db.properties in classpath!");
                return;
            }
            props.load(input);
        } catch (IOException e) {
            System.out.println("❌ Error loading db.properties file!");
            e.printStackTrace();
            return;
        }

        String url = props.getProperty("db.url");
        String username = props.getProperty("db.username");
        String password = props.getProperty("db.password");

        try (Connection conn = DriverManager.getConnection(url, username, password);
             Scanner sc = new Scanner(System.in)) {

            System.out.println("✅ Database Connected Successfully!");
            int choice;

            do {
                System.out.println("\n===== SHOPPING CART MENU =====");
                System.out.println("1. Add Product");
                System.out.println("2. Update Product");
                System.out.println("3. Delete Product");
                System.out.println("4. View All Products");
                System.out.println("5. Add to Cart");
                System.out.println("6. View Cart");
                System.out.println("7. Checkout");
                System.out.println("8. Exit");
                System.out.print("Enter your choice: ");
                choice = sc.nextInt();

                switch (choice) {
                    case 1:
                        addProduct(conn, sc);
                        break;
                    case 2:
                        updateProduct(conn, sc);
                        break;
                    case 3:
                        deleteProduct(conn, sc);
                        break;
                    case 4:
                        viewProducts(conn);
                        break;
                    case 5:
                        addToCart(conn, sc);
                        break;
                    case 6:
                        viewCart(conn);
                        break;
                    case 7:
                        checkout(conn);
                        break;
                    case 8:
                        System.out.println("👋 Exiting... Thank you!");
                        break;
                    default:
                        System.out.println("❌ Invalid choice! Please try again.");
                }
            } while (choice != 8);

        } catch (SQLException e) {
            System.out.println("❌ Database connection failed!");
            e.printStackTrace();
        }
    }

    // ================== FUNCTIONS ==================

    private static void addProduct(Connection conn, Scanner sc) throws SQLException {
        System.out.print("Enter product name: ");
        sc.nextLine(); // consume newline
        String name = sc.nextLine();
        System.out.print("Enter price: ");
        double price = sc.nextDouble();

        String sql = "INSERT INTO products (name, price) VALUES (?, ?)";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, name);
            ps.setDouble(2, price);
            ps.executeUpdate();
            System.out.println("✅ Product added successfully!");
        }
    }

    private static void updateProduct(Connection conn, Scanner sc) throws SQLException {
        viewProducts(conn);
        System.out.print("Enter Product ID to update: ");
        int id = sc.nextInt();
        System.out.print("Enter new price: ");
        double newPrice = sc.nextDouble();

        String sql = "UPDATE products SET price = ? WHERE id = ?";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setDouble(1, newPrice);
            ps.setInt(2, id);
            int rows = ps.executeUpdate();
            if (rows > 0)
                System.out.println("✅ Product updated successfully!");
            else
                System.out.println("❌ Product ID not found!");
        }
    }

    private static void deleteProduct(Connection conn, Scanner sc) throws SQLException {
        viewProducts(conn);
        System.out.print("Enter Product ID to delete: ");
        int id = sc.nextInt();

        String sql = "DELETE FROM products WHERE id = ?";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, id);
            int rows = ps.executeUpdate();
            if (rows > 0)
                System.out.println("✅ Product deleted successfully!");
            else
                System.out.println("❌ Product ID not found!");
        }
    }

    private static void viewProducts(Connection conn) throws SQLException {
        String sql = "SELECT * FROM products";
        try (Statement stmt = conn.createStatement();
             ResultSet rs = stmt.executeQuery(sql)) {

            System.out.println("\n📦 Available Products:");
            System.out.println("ID\tName\t\tPrice");
            System.out.println("-----------------------------------");
            while (rs.next()) {
                System.out.printf("%d\t%s\t\t%.2f%n",
                        rs.getInt("id"), rs.getString("name"), rs.getDouble("price"));
            }
        }
    }

    private static void addToCart(Connection conn, Scanner sc) throws SQLException {
        viewProducts(conn);
        System.out.print("Enter Product ID to add to cart: ");
        int id = sc.nextInt();

        System.out.print("Enter quantity: ");
        int qty = sc.nextInt();

        cart.put(id, cart.getOrDefault(id, 0) + qty);
        System.out.println("🛒 Product added to cart!");
    }

    private static void viewCart(Connection conn) throws SQLException {
        if (cart.isEmpty()) {
            System.out.println("🛒 Your cart is empty!");
            return;
        }

        String sql = "SELECT id, name, price FROM products WHERE id = ?";
        double total = 0;

        System.out.println("\n🛍️ CART DETAILS:");
        System.out.println("ID\tName\tQty\tPrice\tSubtotal");
        System.out.println("---------------------------------------------");

        for (Map.Entry<Integer, Integer> entry : cart.entrySet()) {
            int id = entry.getKey();
            int qty = entry.getValue();

            try (PreparedStatement ps = conn.prepareStatement(sql)) {
                ps.setInt(1, id);
                try (ResultSet rs = ps.executeQuery()) {
                    if (rs.next()) {
                        double price = rs.getDouble("price");
                        double subtotal = price * qty;
                        total += subtotal;
                        System.out.printf("%d\t%s\t%d\t%.2f\t%.2f%n",
                                id, rs.getString("name"), qty, price, subtotal);
                    }
                }
            }
        }
        System.out.println("---------------------------------------------");
        System.out.printf("Total: %.2f%n", total);
    }

    private static void checkout(Connection conn) throws SQLException {
        if (cart.isEmpty()) {
            System.out.println("🛒 Your cart is empty!");
            return;
        }

        viewCart(conn);
        System.out.println("✅ Checkout complete! Thank you for shopping!");
        cart.clear();
    }
}