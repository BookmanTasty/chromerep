package com.poketgym.repository;

import com.poketgym.model.RpgModels.McpApiKeyView;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import org.jdbi.v3.core.Jdbi;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

@ApplicationScoped
public class McpApiKeyRepository {

    @Inject
    Jdbi jdbi;

    public void insert(String id, String userId, String label, String keyHash, String keyPrefix, String createdAt) {
        jdbi.useHandle(h -> h.createUpdate("""
                        INSERT INTO mcp_api_keys (id, user_id, label, key_hash, key_prefix, last_used_at, created_at)
                        VALUES (:id, :userId, :label, :keyHash, :keyPrefix, NULL, :createdAt)
                        """)
                .bind("id", id)
                .bind("userId", userId)
                .bind("label", label)
                .bind("keyHash", keyHash)
                .bind("keyPrefix", keyPrefix)
                .bind("createdAt", createdAt)
                .execute());
    }

    public List<McpApiKeyView> listByUser(String userId) {
        return jdbi.withHandle(h -> h.createQuery("""
                        SELECT id, label, key_prefix, last_used_at, created_at
                        FROM mcp_api_keys
                        WHERE user_id = :userId
                        ORDER BY created_at DESC
                        """)
                .bind("userId", userId)
                .map((rs, ctx) -> new McpApiKeyView(
                        rs.getString("id"),
                        rs.getString("label"),
                        rs.getString("key_prefix"),
                        rs.getString("last_used_at"),
                        rs.getString("created_at")
                ))
                .list());
    }

    public Optional<String> findUserIdByHashAndTouch(String keyHash) {
        return jdbi.withHandle(h -> {
            Optional<String> userId = h.createQuery("SELECT user_id FROM mcp_api_keys WHERE key_hash = :keyHash")
                    .bind("keyHash", keyHash)
                    .mapTo(String.class)
                    .findFirst();
            if (userId.isPresent()) {
                h.createUpdate("UPDATE mcp_api_keys SET last_used_at = :now WHERE key_hash = :keyHash")
                        .bind("now", Instant.now().toString())
                        .bind("keyHash", keyHash)
                        .execute();
            }
            return userId;
        });
    }

    public boolean delete(String userId, String keyId) {
        return jdbi.withHandle(h -> h.createUpdate("DELETE FROM mcp_api_keys WHERE id = :id AND user_id = :userId")
                .bind("id", keyId)
                .bind("userId", userId)
                .execute()) > 0;
    }
}
