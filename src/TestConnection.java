import java.sql.Connection;
import java.sql.DriverManager;

public class TestConnection {
    public static void main(String[] args) {
        // 1. Connection Details
        // 'xe' is the default for Oracle Express. If using standard, it might be 'orcl'
        String url = "jdbc:oracle:thin:@localhost:1521:xe";
        String user = "system";
        String pass = "123"; // <--- REPLACE WITH YOUR ACTUAL PASSWORD

        System.out.println("--- Oracle Connection Test ---");

        try {
            // 2. Load the Driver
            Class.forName("oracle.jdbc.driver.OracleDriver");
            System.out.println("1. Driver Loaded Successfully!");

            // 3. Attempt to Connect
            Connection conn = DriverManager.getConnection(url, user, pass);

            if (conn != null) {
                System.out.println("2. Success! Connected to Oracle Database.");
                conn.close(); // Always close the connection
            }

        } catch (Exception e) {
            System.out.println("X. Connection Failed!");
            System.out.println("Error Message: " + e.getMessage());
            e.printStackTrace();
        }
    }
}