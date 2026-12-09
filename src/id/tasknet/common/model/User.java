package id.tasknet.common.model;

import java.io.Serializable;

public record User(String id, String name) implements Serializable {
    public User {
        if (id == null || id.isBlank() || name == null || name.isBlank()) {
            throw new IllegalArgumentException("User tidak valid");
        }
    }
}
