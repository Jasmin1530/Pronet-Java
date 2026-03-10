import java.rmi.Remote;
import java.rmi.RemoteException;
import java.util.List;

public interface IUserService extends Remote {
    String getUserStatus(String name) throws RemoteException;
    int getActiveUserCount() throws RemoteException;
    List<String> getAllUsernames() throws RemoteException;
    
    // Callback registration
    void registerCallback(IClientCallback callback, String username) throws RemoteException;
    void unregisterCallback(String username) throws RemoteException;
    
    // Status reporting (called by ChatServer or Admin)
    void reportStatusChange(String name, boolean online) throws RemoteException;
}
