import java.net.*;
import java.io.*;
import javafx.application.Platform;

public class ChatClient {

    private Socket socket;
    private BufferedReader in;
    private PrintWriter out;
    private String localUser;

    public interface Listener {
        void onMessage(String msg);
    }

    public ChatClient(String user, Listener listener) throws Exception {
        this.localUser = user;
        socket = new Socket("localhost", 5000);
        in = new BufferedReader(new InputStreamReader(socket.getInputStream()));
        out = new PrintWriter(socket.getOutputStream(), true);

        out.println(user);

        new Thread(() -> {
            try {
                String msg;
                while ((msg = in.readLine()) != null) {
                    String m = msg;
                    Platform.runLater(() -> listener.onMessage(m));
                }
            } catch (Exception ignored) {}
        }).start();
    }

    public void sendPrivate(String to, String msg) {
        String protocolMsg = "PRIVATE|" + to + "|" + this.localUser + "|" + msg;
        System.out.println("Client Sending: " + protocolMsg);
        out.println(protocolMsg);
    }

    public void sendGroup(String msg) {
        String protocolMsg = "GROUP|" + this.localUser + "|" + msg;
        System.out.println("Client Sending: " + protocolMsg);
        out.println(protocolMsg);
    }

    public void sendTyping(String user) {
        out.println("TYPING|" + user);
    }

    public void close() {
        try {
            if (out != null) out.close();
            if (in != null) in.close();
            if (socket != null) socket.close();
        } catch (IOException e) {
            e.printStackTrace();
        }
    }
}
