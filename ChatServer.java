import java.net.*;
import java.io.*;
import java.sql.*;
import java.util.*;

public class ChatServer {

    private static final int PORT = 5000;
    static Map<String, PrintWriter> clients = new HashMap<>();
    
    private static final String DB_URL = "jdbc:mysql://localhost:3306/pronet?useSSL=false&serverTimezone=UTC";
    private static final String DB_USER = "root";
    private static final String DB_PASS = "root";

    public static void main(String[] args) {
        System.out.println("Chat Server Started...");
        
        // Reset all users to offline on startup and create history table
        try {
            Class.forName("com.mysql.cj.jdbc.Driver");
            try (Connection conn = DriverManager.getConnection(DB_URL, DB_USER, DB_PASS);
                 Statement stmt = conn.createStatement()) {
                
                // Create table if it doesn't exist
                stmt.executeUpdate("CREATE TABLE IF NOT EXISTS chat_history (" +
                    "id INT AUTO_INCREMENT PRIMARY KEY, " +
                    "sender VARCHAR(255), " +
                    "recipient VARCHAR(255), " +
                    "message TEXT, " +
                    "timestamp TIMESTAMP DEFAULT CURRENT_TIMESTAMP, " +
                    "is_read BOOLEAN DEFAULT 0)");
                
                stmt.executeUpdate("UPDATE users SET is_online = 0");
                System.out.println("Database initialized and user statuses reset.");
            }
        } catch (Exception e) {
            System.err.println("Database initialization error: " + e.getMessage());
        }

        try (ServerSocket server = new ServerSocket(PORT)) {
            while (true) {
                Socket socket = server.accept();
                new ClientHandler(socket).start();
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
    }
}
