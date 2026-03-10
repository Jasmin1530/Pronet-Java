import java.net.*;
import java.sql.*;
import java.util.*;

public class UDPAnnounceServer {

    private static final String DB_URL =
            "jdbc:mysql://localhost:3306/pronet?useSSL=false&serverTimezone=UTC";
    private static final String DB_USER = "root";
    private static final String DB_PASS = "root";

    private static final int PORT = 6000;
    private static final String GROUP = "230.0.0.1";

    public static void main(String[] args) {

        try {
            Class.forName("com.mysql.cj.jdbc.Driver");

            DatagramSocket socket = new DatagramSocket();
            InetAddress group = InetAddress.getByName(GROUP);

            System.out.println("UDP Announcement Server Started...");

            while (true) {

                List<String> users = getUsers();

                for (String name : users) {
                    String msg = "Hey " + name + "! There is an upcoming event. Don't miss it 🚀";
                    byte[] buffer = msg.getBytes();

                    DatagramPacket packet =
                            new DatagramPacket(buffer, buffer.length, group, PORT);

                    socket.send(packet);
                    System.out.println("Sent: " + msg);

                    Thread.sleep(2000);
                }

                Thread.sleep(15000); // resend every 15 seconds
            }

        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    private static List<String> getUsers() throws Exception {

        List<String> list = new ArrayList<>();

        Connection con = DriverManager.getConnection(DB_URL, DB_USER, DB_PASS);
        Statement st = con.createStatement();
        ResultSet rs = st.executeQuery("SELECT name FROM users");

        while (rs.next()) {
            list.add(rs.getString("name"));
        }

        rs.close();
        st.close();
        con.close();

        return list;
    }
}
