package com.poketgym.repository;

import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import org.jdbi.v3.core.Jdbi;

import java.time.Instant;
import java.util.Optional;

@ApplicationScoped
public class SessionRepository {

    @Inject
    Jdbi jdbi;

    public void insert(String tokenHash, String userId, String expiresAt, String createdAt) {
        jdbi.useHandle(h -> h.createUpdate("""
                        INSERT INTO user_sessions (token_hash, user_id, expires_at, created_at)
                        VALUES (:tokenHash, :userId, :expiresAt, :createdAt)
                        """)
                .bind("tokenHash", tokenHash)
                .bind("userId", userId)
                .bind("expiresAt", expiresAt)
                .bind("createdAt", createdAt)
                .execute());
    }

    public Optional<String> findValidUserId(String tokenHash) {
        String now = Instant.now().toString();
        return jdbi.withHandle(h -> h.createQuery("""
                        SELECT user_id FROM user_sessions
                        WHERE token_hash = :tokenHash AND expires_at > :now
                        """)
                .bind("tokenHash", tokenHash)
                .bind("now", now)
                .mapTo(String.class)
                .findFirst());
    }

    public void delete(String tokenHash) {
        jdbi.useHandle(h -> h.createUpdate("DELETE FROM user_sessions WHERE token_hash = :tokenHash")
                .bind("tokenHash", tokenHash)
                .execute());
    }

    public void deleteExpired() {
        String now = Instant.now().toString();
        jdbi.useHandle(h -> h.createUpdate("DELETE FROM user_sessions WHERE expires_at <= :now")
                .bind("now", now)
                .execute());
    }
}
