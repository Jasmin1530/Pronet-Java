import java.rmi.Remote;
import java.rmi.RemoteException;

public interface IClientCallback extends Remote {
    void receiveAlert(String msg) throws RemoteException;
    void updateUserStatus(String name, boolean online) throws RemoteException;
}
