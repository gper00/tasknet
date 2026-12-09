package id.tasknet.server;

import id.tasknet.common.model.User;
import id.tasknet.common.util.Ids;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/** Roster user: nama adalah identitas, id stabil antar reconnect dan restart. */
public final class UserRegistry {
    private final Map<String, User> byName = new LinkedHashMap<>();

    public synchronized User resolve(String rawName) {
        String key = key(rawName);
        User existing = byName.get(key);
        if (existing != null) {
            return existing;
        }
        User created = new User(Ids.newId(), rawName.trim());
        byName.put(key, created);
        return created;
    }

    public synchronized boolean exists(String userId) {
        return byName.values().stream().anyMatch(user -> user.id().equals(userId));
    }

    public synchronized List<User> snapshot() {
        return new ArrayList<>(byName.values());
    }

    public synchronized void restore(List<User> users) {
        byName.clear();
        for (User user : users) {
            byName.put(key(user.name()), user);
        }
    }

    private static String key(String name) {
        return name.trim().toLowerCase(Locale.ROOT);
    }
}
