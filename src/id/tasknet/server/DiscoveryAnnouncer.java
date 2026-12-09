package id.tasknet.server;

import id.tasknet.common.util.AppLog;
import id.tasknet.common.util.Constants;
import java.net.DatagramPacket;
import java.net.DatagramSocket;
import java.net.InetAddress;
import java.net.InterfaceAddress;
import java.net.NetworkInterface;
import java.net.SocketException;
import java.net.UnknownHostException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public final class DiscoveryAnnouncer {
    private final int port;
    private volatile boolean running = true;
    private Thread thread;

    public DiscoveryAnnouncer(int port) {
        this.port = port;
    }

    public void start() {
        thread = new Thread(this::loop, "srv-discovery");
        thread.setDaemon(true);
        thread.start();
    }

    public void stop() {
        running = false;
        if (thread != null) {
            thread.interrupt();
        }
    }

    private void loop() {
        try (DatagramSocket socket = new DatagramSocket()) {
            socket.setBroadcast(true);
            String host;
            try {
                host = InetAddress.getLocalHost().getHostName();
            } catch (UnknownHostException e) {
                host = "tasknet-server";
            }
            byte[] data = ("TASKNET|" + Constants.PROTOCOL_VERSION + "|" + host + "|" + port)
                    .getBytes(StandardCharsets.UTF_8);
            while (running) {
                for (InetAddress address : broadcastAddresses()) {
                    try {
                        socket.send(new DatagramPacket(data, data.length, address,
                                Constants.DISCOVERY_PORT));
                    } catch (Exception ignored) {
                        // satu alamat gagal tidak menghentikan yang lain
                    }
                }
                try {
                    Thread.sleep(3000);
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                    return;
                }
            }
        } catch (Exception e) {
            if (running) {
                AppLog.warn("Discovery UDP tidak aktif: " + e.getMessage());
            }
        }
    }

    private static List<InetAddress> broadcastAddresses() {
        List<InetAddress> result = new ArrayList<>();
        try {
            result.add(InetAddress.getByName("255.255.255.255"));
        } catch (UnknownHostException ignored) {
            // abaikan
        }
        try {
            for (NetworkInterface network : Collections.list(NetworkInterface.getNetworkInterfaces())) {
                if (!network.isUp() || network.isLoopback()) {
                    continue;
                }
                for (InterfaceAddress address : network.getInterfaceAddresses()) {
                    if (address.getBroadcast() != null) {
                        result.add(address.getBroadcast());
                    }
                }
            }
        } catch (SocketException ignored) {
            // abaikan
        }
        return result;
    }
}
