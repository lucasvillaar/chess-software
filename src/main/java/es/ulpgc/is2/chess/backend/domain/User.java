package es.ulpgc.is2.chess.backend.domain;

import java.util.Objects;
import java.util.UUID;

public record User(String id, String username) {
    public User {
        Objects.requireNonNull(id, "User id cannot be null");
        if (username == null || username.isBlank()) {
            throw new IllegalArgumentException("Username cannot be empty");
        }
        username = username.trim();
    }

    public static User create(String username) {
        return new User(UUID.randomUUID().toString(), username);
    }
}