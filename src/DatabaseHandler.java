import java.io.PrintWriter;
import java.sql.*;
import java.util.ArrayList;
import javax.swing.table.DefaultTableModel;

public class DatabaseHandler {
    private Connection conn;

    public DatabaseHandler() {
        try {
            Class.forName("org.sqlite.JDBC");
            conn = DriverManager.getConnection("jdbc:sqlite:pharmacy.db");
            conn.createStatement().execute("PRAGMA foreign_keys = ON;");
            initDatabase();
        } catch (Exception e) {
            System.err.println("Database Error: " + e.getMessage());
        }
    }

    private void initDatabase() throws SQLException {
        try (Statement stmt = conn.createStatement()) {
            stmt.execute("CREATE TABLE IF NOT EXISTS ADMIN (AdminID INTEGER PRIMARY KEY AUTOINCREMENT, A_Name TEXT NOT NULL UNIQUE, Password TEXT NOT NULL, LastLogin TEXT)");
            stmt.execute("CREATE TABLE IF NOT EXISTS PHARMACIST (PharmacistID INTEGER PRIMARY KEY AUTOINCREMENT, P_Name TEXT NOT NULL UNIQUE, Password TEXT NOT NULL DEFAULT '123', ShiftTime TEXT CHECK (ShiftTime IN ('Morning', 'Evening', 'Night')))");
            stmt.execute("CREATE TABLE IF NOT EXISTS CATEGORIES (CatID INTEGER PRIMARY KEY AUTOINCREMENT, Cat_Name TEXT NOT NULL UNIQUE, Description TEXT)");
            stmt.execute("CREATE TABLE IF NOT EXISTS SUPPLIERS (SupplierID INTEGER PRIMARY KEY AUTOINCREMENT, CompName TEXT NOT NULL, Phone TEXT, City TEXT)");
            stmt.execute("CREATE TABLE IF NOT EXISTS MEDICINES (MedID INTEGER PRIMARY KEY AUTOINCREMENT, MedName TEXT NOT NULL, Price REAL CHECK (Price > 0), StockQty INTEGER DEFAULT 0, AddedBy_ID INTEGER, CatID INTEGER, FOREIGN KEY (CatID) REFERENCES CATEGORIES(CatID))");
            stmt.execute("CREATE TABLE IF NOT EXISTS INVOICES (InvoiceID INTEGER PRIMARY KEY AUTOINCREMENT, TotalAmt REAL, InvDate TEXT DEFAULT CURRENT_TIMESTAMP, GenBY INTEGER)");
            stmt.execute("CREATE TABLE IF NOT EXISTS INVOICE_DETAILS (InvoiceID INTEGER, MedID INTEGER, QtySold INTEGER, SubTotal REAL, PRIMARY KEY (InvoiceID, MedID))");

            ResultSet rs = stmt.executeQuery("SELECT count(*) FROM ADMIN");
            if (rs.next() && rs.getInt(1) == 0) {
                stmt.execute("INSERT INTO ADMIN (A_Name, Password) VALUES ('admin', 'admin123')");
                stmt.execute("INSERT INTO PHARMACIST (P_Name, Password, ShiftTime) VALUES ('ali', '123', 'Morning')");
                stmt.execute("INSERT INTO CATEGORIES (Cat_Name, Description) VALUES ('Tablet', 'Solid dosage form'), ('Syrup', 'Liquid dosage form')");
                stmt.execute("INSERT INTO SUPPLIERS (CompName, Phone, City) VALUES ('Pfizer', '0300-111', 'Karachi')");
                seedInitialMeds();
            }
        }
    }
    // Paste inside DatabaseHandler.java
    public void addAdmin(String name, String pass) throws SQLException {
        PreparedStatement pst = conn.prepareStatement("INSERT INTO ADMIN (A_Name, Password) VALUES (?, ?)");
        pst.setString(1, name);
        pst.setString(2, pass);
        pst.executeUpdate();
    }

    private void seedInitialMeds() throws SQLException {
        PreparedStatement pst = conn.prepareStatement("INSERT INTO MEDICINES (MedName, Price, StockQty, AddedBy_ID, CatID) VALUES (?, ?, ?, 1, 1)");
        String[] samples = {"Panadol", "Brufen", "Disprin", "Arinac", "Augmentin"};
        for (int i = 1; i <= 30; i++) {
            pst.setString(1, samples[i % 5] + " " + (100 + i) + "mg");
            pst.setDouble(2, 25.0 + i); pst.setInt(3, 10 + i);
            pst.executeUpdate();
        }
    }

    public String login(String user, String pass) {
        try {
            PreparedStatement p1 = conn.prepareStatement("SELECT 'ADMIN' FROM ADMIN WHERE A_Name=? AND Password=?");
            p1.setString(1, user); p1.setString(2, pass);
            if (p1.executeQuery().next()) return "ADMIN";
            PreparedStatement p2 = conn.prepareStatement("SELECT 'PHARMACIST' FROM PHARMACIST WHERE P_Name=? AND Password=?");
            p2.setString(1, user); p2.setString(2, pass);
            if (p2.executeQuery().next()) return "PHARMACIST";
        } catch (SQLException e) { e.printStackTrace(); }
        return null;
    }

    public DefaultTableModel searchMedicine(String name) {
        DefaultTableModel model = new DefaultTableModel(new String[]{"ID", "Name", "Price", "Stock"}, 0);
        try {
            String fuzzy = "%" + String.join("%", name.split("")) + "%";
            PreparedStatement pst = conn.prepareStatement("SELECT MedID, MedName, Price, StockQty FROM MEDICINES WHERE MedName LIKE ? AND StockQty > 0");
            pst.setString(1, fuzzy);
            ResultSet rs = pst.executeQuery();
            while (rs.next()) model.addRow(new Object[]{rs.getInt(1), rs.getString(2), rs.getDouble(3), rs.getInt(4)});
        } catch (SQLException e) { e.printStackTrace(); }
        return model;
    }

    // --- FIX: ADDED RECEIPT GENERATION LOGIC HERE ---
    public String finalizeSale(double total, DefaultTableModel cart) throws Exception {
        // 1. Database Transaction
        PreparedStatement pst = conn.prepareStatement("INSERT INTO INVOICES (TotalAmt, GenBY) VALUES (?, 1)", Statement.RETURN_GENERATED_KEYS);
        pst.setDouble(1, total); pst.executeUpdate();
        int invId = pst.getGeneratedKeys().next() ? pst.getGeneratedKeys().getInt(1) : 0;

        StringBuilder receiptData = new StringBuilder();
        receiptData.append("*************************************\n");
        receiptData.append("      PHARMACY PRO RECEIPT\n");
        receiptData.append("      Invoice ID: ").append(invId).append("\n");
        receiptData.append("      Date: ").append(new java.util.Date()).append("\n");
        receiptData.append("*************************************\n\n");
        receiptData.append(String.format("%-20s %-5s %-10s\n", "Item", "Qty", "Price"));
        receiptData.append("-------------------------------------\n");

        for (int i = 0; i < cart.getRowCount(); i++) {
            int medId = (int) cart.getValueAt(i, 0);
            String medName = cart.getValueAt(i, 1).toString();
            int qty = (int) cart.getValueAt(i, 2);
            double sub = (double) cart.getValueAt(i, 3);

            // Insert details
            PreparedStatement det = conn.prepareStatement("INSERT INTO INVOICE_DETAILS VALUES (?,?,?,?)");
            det.setInt(1, invId); det.setInt(2, medId); det.setInt(3, qty); det.setDouble(4, sub);
            det.executeUpdate();

            // Update Stock
            conn.createStatement().execute("UPDATE MEDICINES SET StockQty = StockQty - " + qty + " WHERE MedID = " + medId);

            // Add to receipt
            receiptData.append(String.format("%-20s %-5d %-10.2f\n", medName, qty, sub));
        }

        receiptData.append("\n-------------------------------------\n");
        receiptData.append("GRAND TOTAL: Pkr ").append(String.format("%.2f", total)).append("\n");
        receiptData.append("*************************************\n");

        // 2. Write Receipt File
        String filename = "Receipt_" + invId + ".txt";
        PrintWriter writer = new PrintWriter(filename);
        writer.print(receiptData.toString());
        writer.close();

        return filename; // Return filename so GUI can show it
    }


    public void addPharmacist(String name, String pass, String shift) throws SQLException {
        PreparedStatement pst = conn.prepareStatement("INSERT INTO PHARMACIST (P_Name, Password, ShiftTime) VALUES (?, ?, ?)");
        pst.setString(1, name); pst.setString(2, pass); pst.setString(3, shift);
        pst.executeUpdate();
    }

    public void addSupplier(String comp, String phone, String city) throws SQLException {
        PreparedStatement pst = conn.prepareStatement("INSERT INTO SUPPLIERS (CompName, Phone, City) VALUES (?, ?, ?)");
        pst.setString(1, comp); pst.setString(2, phone); pst.setString(3, city);
        pst.executeUpdate();
    }

    public void addCategory(String name, String desc) throws SQLException {
        PreparedStatement pst = conn.prepareStatement("INSERT INTO CATEGORIES (Cat_Name, Description) VALUES (?, ?)");
        pst.setString(1, name); pst.setString(2, desc);
        pst.executeUpdate();
    }

    public void addMedicine(String name, double price, int stock, int catId) throws SQLException {
        PreparedStatement pst = conn.prepareStatement("INSERT INTO MEDICINES (MedName, Price, StockQty, AddedBy_ID, CatID) VALUES (?, ?, ?, 1, ?)");
        pst.setString(1, name); pst.setDouble(2, price); pst.setInt(3, stock); pst.setInt(4, catId);
        pst.executeUpdate();
    }

    public void deleteRecord(String table, String idCol, int id) throws SQLException {
        PreparedStatement pst = conn.prepareStatement("DELETE FROM " + table + " WHERE " + idCol + " = ?");
        pst.setInt(1, id); pst.executeUpdate();
    }

    public DefaultTableModel getTableData(String query, String[] columns) {
        DefaultTableModel model = new DefaultTableModel(columns, 0);
        try (ResultSet rs = conn.createStatement().executeQuery(query)) {
            while (rs.next()) {
                Object[] row = new Object[columns.length];
                for (int i = 0; i < columns.length; i++) row[i] = rs.getObject(i + 1);
                model.addRow(row);
            }
        } catch (SQLException e) { e.printStackTrace(); }
        return model;
    }

    public String[] getCategoryNames() {
        ArrayList<String> list = new ArrayList<>();
        try (ResultSet rs = conn.createStatement().executeQuery("SELECT Cat_Name FROM CATEGORIES")) {
            while (rs.next()) list.add(rs.getString(1));
        } catch (SQLException e) { e.printStackTrace(); }
        return list.toArray(new String[0]);
    }

    public int getCategoryIdByName(String name) {
        try {
            PreparedStatement pst = conn.prepareStatement("SELECT CatID FROM CATEGORIES WHERE Cat_Name = ?");
            pst.setString(1, name);
            ResultSet rs = pst.executeQuery();
            if (rs.next()) return rs.getInt(1);
        } catch (SQLException e) { e.printStackTrace(); }
        return 1;
    }
}