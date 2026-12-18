package com.poketgym.repository;

import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import org.jdbi.v3.core.Jdbi;

import java.util.Optional;

@ApplicationScoped
public class AiSettingsRepository {

    public record AiSettings(
            String userId,
            boolean enabled,
            String provider,
            String apiUrl,
            String apiKey,
            String model,
            String updatedAt
    ) {}

    @Inject
    Jdbi jdbi;

    public Optional<AiSettings> findByUserId(String userId) {
        return jdbi.withHandle(h -> h.createQuery("""
                        SELECT user_id, enabled, provider, api_url, api_key, model, updated_at
                        FROM user_ai_settings WHERE user_id = :userId
                        """)
                .bind("userId", userId)
                .map((rs, ctx) -> new AiSettings(
                        rs.getString("user_id"),
                        rs.getInt("enabled") == 1,
                        rs.getString("provider"),
                        rs.getString("api_url"),
                        rs.getString("api_key"),
                        rs.getString("model"),
                        rs.getString("updated_at")
                ))
                .findFirst());
    }

    public void upsert(AiSettings s) {
        jdbi.useHandle(h -> h.createUpdate("""
                        INSERT INTO user_ai_settings (user_id, enabled, provider, api_url, api_key, model, updated_at)
                        VALUES (:userId, :enabled, :provider, :apiUrl, :apiKey, :model, :updatedAt)
                        ON CONFLICT(user_id) DO UPDATE SET
                            enabled = excluded.enabled,
                            provider = excluded.provider,
                            api_url = excluded.api_url,
                            api_key = COALESCE(excluded.api_key, user_ai_settings.api_key),
                            model = excluded.model,
                            updated_at = excluded.updated_at
                        """)
                .bind("userId", s.userId())
                .bind("enabled", s.enabled() ? 1 : 0)
                .bind("provider", s.provider())
                .bind("apiUrl", s.apiUrl())
                .bind("apiKey", s.apiKey())
                .bind("model", s.model())
                .bind("updatedAt", s.updatedAt())
                .execute());
    }
}
