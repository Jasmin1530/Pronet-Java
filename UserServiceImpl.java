import java.rmi.RemoteException;
import java.rmi.server.UnicastRemoteObject;
import java.sql.*;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class UserServiceImpl extends UnicastRemoteObject implements IUserService {
    
    private static final String DB_URL = "jdbc:mysql://localhost:3306/pronet?useSSL=false&serverTimezone=UTC";
    private static final String DB_USER = "root";
    private static final String DB_PASS = "root";

    private static final Map<String, IClientCallback> callbacks = new HashMap<>();
    public static UserServiceImpl instance;

    protected UserServiceImpl() throws RemoteException {
        super();
        try {
            Class.forName("com.mysql.cj.jdbc.Driver");
        } catch (ClassNotFoundException e) {
            System.err.println("MySQL Driver not found in UserServiceImpl: " + e.getMessage());
        }
        instance = this;
    }

    @Override
    public String getUserStatus(String name) throws RemoteException {
        try (Connection conn = DriverManager.getConnection(DB_URL, DB_USER, DB_PASS);
             PreparedStatement ps = conn.prepareStatement("SELECT is_online FROM users WHERE name = ?")) {
            ps.setString(1, name);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    boolean online = rs.getInt(1) == 1;
                    return name + " is currently " + (online ? "ONLINE 🟢" : "OFFLINE ⚪");
                }
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return "User " + name + " not found.";
    }

    @Override
    public int getActiveUserCount() throws RemoteException {
        int count = 0;
        try (Connection conn = DriverManager.getConnection(DB_URL, DB_USER, DB_PASS);
             Statement stmt = conn.createStatement();
             ResultSet rs = stmt.executeQuery("SELECT COUNT(*) FROM users WHERE is_online = 1")) {
            if (rs.next()) {
                count = rs.getInt(1);
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return count;
    }

    @Override
    public List<String> getAllUsernames() throws RemoteException {
        List<String> names = new ArrayList<>();
        try (Connection conn = DriverManager.getConnection(DB_URL, DB_USER, DB_PASS);
             Statement stmt = conn.createStatement();
             ResultSet rs = stmt.executeQuery("SELECT name FROM users")) {
            while (rs.next()) {
                names.add(rs.getString("name"));
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return names;
    }

    @Override
    public void registerCallback(IClientCallback callback, String username) throws RemoteException {
        synchronized (callbacks) {
            callbacks.put(username, callback);
            System.out.println("Callback registered for user: " + username);
            
            // Push initial online status of everyone else to this new user
            try (Connection conn = DriverManager.getConnection(DB_URL, DB_USER, DB_PASS);
                 Statement stmt = conn.createStatement();
                 ResultSet rs = stmt.executeQuery("SELECT name FROM users WHERE is_online = 1")) {
                while (rs.next()) {
                    String onlineUser = rs.getString("name");
                    try {
                        callback.updateUserStatus(onlineUser, true);
                    } catch (RemoteException e) {
                        // If this specific callback fails, it will be cleaned up later
                    }
                }
            } catch (SQLException e) {
                System.err.println("Error pushing initial status: " + e.getMessage());
            }
        }
    }

    @Override
    public void unregisterCallback(String username) throws RemoteException {
        synchronized (callbacks) {
            callbacks.remove(username);
            System.out.println("Callback removed for user: " + username);
        }
    }

    public void notifyStatusChange(String name, boolean online) {
        synchronized (callbacks) {
            List<String> toRemove = new ArrayList<>();
            for (Map.Entry<String, IClientCallback> entry : callbacks.entrySet()) {
                try {
                    entry.getValue().updateUserStatus(name, online);
                } catch (RemoteException e) {
                    System.err.println("Removing dead callback for user: " + entry.getKey());
                    toRemove.add(entry.getKey());
                }
            }
            for (String key : toRemove) callbacks.remove(key);
        }
    }

    public void sendGlobalAlert(String msg) {
        synchronized (callbacks) {
            List<String> toRemove = new ArrayList<>();
            for (Map.Entry<String, IClientCallback> entry : callbacks.entrySet()) {
                try {
                    entry.getValue().receiveAlert(msg);
                } catch (RemoteException e) {
                    System.err.println("Removing dead callback for user: " + entry.getKey());
                    toRemove.add(entry.getKey());
                }
            }
            for (String key : toRemove) callbacks.remove(key);
        }
    }

    @Override
    public void reportStatusChange(String name, boolean online) throws RemoteException {
        System.out.println("Status change reported for " + name + ": " + (online ? "Online" : "Offline"));
        notifyStatusChange(name, online);
    }
}
