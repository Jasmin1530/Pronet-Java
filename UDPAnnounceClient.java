import java.net.*;

public class UDPAnnounceClient {

    public static void main(String[] args) {

        try {
            MulticastSocket socket = new MulticastSocket(6000);
            InetAddress group = InetAddress.getByName("230.0.0.1");
            socket.joinGroup(group);

            System.out.println("Listening for announcements...");

            byte[] buffer = new byte[1024];

            while (true) {
                DatagramPacket packet = new DatagramPacket(buffer, buffer.length);
                socket.receive(packet);

                String msg = new String(packet.getData(), 0, packet.getLength());
                System.out.println("Announcement: " + msg);
            }

        } catch (Exception e) {
            e.printStackTrace();
        }
    }
}
