import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.io.PrintWriter;
import java.net.Socket;
import java.sql.*;

public class ClientHandler extends Thread {

    private Socket socket;
    private String username;
    private BufferedReader in;
    private PrintWriter out;
    
    private static final String DB_URL = "jdbc:mysql://localhost:3306/pronet?useSSL=false&serverTimezone=UTC";
    private static final String DB_USER = "root";
    private static final String DB_PASS = "root";

    public ClientHandler(Socket socket) {
        this.socket = socket;
    }

    public void run() {
        try {
            in = new BufferedReader(new InputStreamReader(socket.getInputStream()));
            out = new PrintWriter(socket.getOutputStream(), true);

            username = in.readLine();
            if (username != null) {
                // Sync currently online users to this new client
                for (String onlineUser : ChatServer.clients.keySet()) {
                    out.println("STATUS|" + onlineUser + "|ONLINE");
                }

                ChatServer.clients.put(username, out);
                updateOnlineStatus(username, true);
                broadcast("STATUS|" + username + "|ONLINE");
                
                // Fetch and send unread messages from history
                sendOfflineMessages(username);
            }

            String msg;
            while ((msg = in.readLine()) != null) {
                System.out.println("Server Received from " + username + ": " + msg);
                handleMessage(msg);
            }
        } catch (java.net.SocketException | java.io.EOFException e) {
            System.out.println("User disconnected: " + username);
        } catch (Exception e) {
            e.printStackTrace();
        } finally {
            if (username != null) {
                ChatServer.clients.remove(username);
                updateOnlineStatus(username, false);
                broadcast("STATUS|" + username + "|OFFLINE");
            }
            try { socket.close(); } catch (Exception ignored) {}
        }
    }

    private void sendOfflineMessages(String user) {
        try (Connection conn = DriverManager.getConnection(DB_URL, DB_USER, DB_PASS);
             PreparedStatement ps = conn.prepareStatement("SELECT sender, message, timestamp FROM chat_history WHERE recipient = ? AND is_read = 0 ORDER BY timestamp")) {
            ps.setString(1, user);
            try (ResultSet rs = ps.executeQuery()) {
                boolean hasNew = false;
                while (rs.next()) {
                    if (!hasNew) {
                        out.println("SYSTEM|--- While you were away ---");
                        hasNew = true;
                    }
                    String sender = rs.getString("sender");
                    String message = rs.getString("message");
                    String time = rs.getTimestamp("timestamp").toString();
                    out.println("PRIVATE|" + sender + "|[" + time + "] " + message);
                }
                if (hasNew) {
                    out.println("SYSTEM|---------------------------");
                    // Mark as read
                    try (PreparedStatement updatePs = conn.prepareStatement("UPDATE chat_history SET is_read = 1 WHERE recipient = ?")) {
                        updatePs.setString(1, user);
                        updatePs.executeUpdate();
                    }
                }
            }
        } catch (SQLException e) {
            System.err.println("Error fetching offline messages: " + e.getMessage());
        }
    }

    private void saveToHistory(String from, String to, String msg) {
        try (Connection conn = DriverManager.getConnection(DB_URL, DB_USER, DB_PASS);
             PreparedStatement ps = conn.prepareStatement("INSERT INTO chat_history (sender, recipient, message) VALUES (?, ?, ?)")) {
            ps.setString(1, from);
            ps.setString(2, to);
            ps.setString(3, msg);
            ps.executeUpdate();
        } catch (SQLException e) {
            System.err.println("Error saving to history: " + e.getMessage());
        }
    }

    private void updateOnlineStatus(String user, boolean online) {
        // 1. Update Database
        try (Connection conn = DriverManager.getConnection(DB_URL, DB_USER, DB_PASS);
             PreparedStatement ps = conn.prepareStatement("UPDATE users SET is_online = ? WHERE name = ?")) {
            ps.setInt(1, online ? 1 : 0);
            ps.setString(2, user);
            ps.executeUpdate();
        } catch (SQLException e) {
            System.err.println("Error updating online status for " + user + ": " + e.getMessage());
        }

        // 2. Notify Rhythmic RMI (Push Idea C)
        try {
            java.rmi.registry.Registry registry = java.rmi.registry.LocateRegistry.getRegistry("localhost", 1099);
            IUserService userService = (IUserService) registry.lookup("UserService");
            userService.reportStatusChange(user, online);
        } catch (Exception e) {
            System.err.println("RMI callback failed for " + user + ": " + e.getMessage());
            // It's okay if RMI server isn't up, the chat will still function.
        }
    }

    private void handleMessage(String msg) {
        if (msg.startsWith("TYPING|")) {
            broadcast(msg);
            return;
        }

        if (msg.startsWith("PRIVATE|")) {
            String[] parts = msg.split("\\|", 4);
            // Protocol: PRIVATE|recipient|sender|message
            if (parts.length >= 4) {
                String to = parts[1];
                String from = parts[2];
                String content = parts[3];
                
                // Always save to history
                saveToHistory(from, to, content);
                
                if (ChatServer.clients.containsKey(to)) {
                    sendTo(to, "PRIVATE|" + from + "|" + content);
                } else {
                    // Notify sender that the user is offline
                    sendTo(from, "SYSTEM|User " + to + " is currently offline. Message saved for later.");
                }
            }
        } 
        else if (msg.startsWith("GROUP|")) {
            String[] parts = msg.split("\\|", 3);
            // Protocol: GROUP|sender|message
            if (parts.length >= 3) {
                broadcast("GROUP|" + parts[1] + "|" + parts[2]);
            }
        }
    }

    private void sendTo(String user, String msg) {
        PrintWriter pw = ChatServer.clients.get(user);
        if (pw != null) pw.println(msg);
    }

    private void broadcast(String msg) {
        for (PrintWriter pw : ChatServer.clients.values())
            pw.println(msg);
    }
}
