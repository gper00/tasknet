package id.tasknet;

import id.tasknet.client.TaskNetClient;
import id.tasknet.server.TaskNetServer;
import java.util.Arrays;

public final class App {
    private App() {
    }

    public static void main(String[] args) throws Exception {
        if (args.length > 0 && "server".equalsIgnoreCase(args[0])) {
            TaskNetServer.main(Arrays.copyOfRange(args, 1, args.length));
            return;
        }
        if (args.length > 0 && "client".equalsIgnoreCase(args[0])) {
            new TaskNetClient().start();
            return;
        }
        new TaskNetClient().start();
    }
}
