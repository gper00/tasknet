package id.tasknet.server;

import id.tasknet.common.model.User;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

public final class PresenceService {
    private final Map<String, ClientSession> byUserId = new ConcurrentHashMap<>();

    public void add(ClientSession session) {
        if (session.getUser() != null) {
            byUserId.put(session.getUser().id(), session);
        }
    }

    public void remove(ClientSession session) {
        if (session.getUser() != null) {
            byUserId.remove(session.getUser().id());
        }
    }

    public boolean isNameOnline(String name) {
        for (ClientSession session : byUserId.values()) {
            User user = session.getUser();
            if (user != null && user.name().equalsIgnoreCase(name.trim())) {
                return true;
            }
        }
        return false;
    }

    public List<User> online() {
        List<User> result = new ArrayList<>();
        for (ClientSession session : byUserId.values()) {
            if (session.getUser() != null) {
                result.add(session.getUser());
            }
        }
        result.sort(Comparator.comparing(User::name, String.CASE_INSENSITIVE_ORDER));
        return result;
    }

    public int count() {
        return byUserId.size();
    }
}
