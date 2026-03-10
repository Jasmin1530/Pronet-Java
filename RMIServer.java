import java.rmi.registry.LocateRegistry;
import java.rmi.registry.Registry;

public class RMIServer {
    public static void main(String[] args) {
        try {
            Registry registry;
            try {
                // Try to create the registry first
                registry = LocateRegistry.createRegistry(1099);
                System.out.println("RMI Registry created on port 1099.");
            } catch (Exception e) {
                // If it fails, try to get existing one
                registry = LocateRegistry.getRegistry(1099);
                System.out.println("Using existing RMI Registry on port 1099.");
            }
            
            // Create the service implementation
            IUserService userService = new UserServiceImpl();
            
            // Bind the service to the name "UserService"
            registry.rebind("UserService", userService);
            
            System.out.println("RMI User Service is running...");
            System.out.println("ADMIN CONSOLE: Type a message and press Enter to send an alert to all ProNet users.");

            // Idea B: Admin Alert Console
            java.util.Scanner scanner = new java.util.Scanner(System.in);
            while (true) {
                if (scanner.hasNextLine()) {
                    String alertMsg = scanner.nextLine();
                    if (alertMsg.equalsIgnoreCase("exit")) break;
                    if (UserServiceImpl.instance != null) {
                        UserServiceImpl.instance.sendGlobalAlert(alertMsg);
                        System.out.println("Alert sent to all connected users!");
                    }
                }
            }
        } catch (Exception e) {
            System.err.println("RMI Server exception: " + e.toString());
            e.printStackTrace();
        }
    }
}
