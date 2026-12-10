package id.tasknet.client;

import id.tasknet.common.util.Constants;
import java.net.DatagramPacket;
import java.net.DatagramSocket;
import java.net.SocketTimeoutException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

public final class DiscoveryClient {
    public record Found(String name, String host, int port) {
    }

    private DiscoveryClient() {
    }

    public static List<Found> scan(int seconds) {
        List<Found> result = new ArrayList<>();
        try (DatagramSocket socket = new DatagramSocket(Constants.DISCOVERY_PORT)) {
            socket.setSoTimeout(seconds * 1000);
            byte[] buffer = new byte[256];
            long end = System.currentTimeMillis() + seconds * 1000L;
            while (System.currentTimeMillis() < end) {
                DatagramPacket packet = new DatagramPacket(buffer, buffer.length);
                socket.receive(packet);
                String text = new String(packet.getData(), 0, packet.getLength(), StandardCharsets.UTF_8);
                String[] parts = text.split("\\|");
                if (parts.length >= 4 && "TASKNET".equals(parts[0])) {
                    try {
                        int port = Integer.parseInt(parts[3]);
                        result.add(new Found(parts[2], packet.getAddress().getHostAddress(), port));
                    } catch (NumberFormatException ignored) {
                        // paket rusak, abaikan
                    }
                }
            }
        } catch (SocketTimeoutException ignored) {
            // selesai scan
        } catch (Exception ignored) {
            // port 5051 mungkin dipakai; scan gagal bukan error fatal
        }
        return result;
    }
}
