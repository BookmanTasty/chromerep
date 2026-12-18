package com.poketgym.repository;

import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import org.jdbi.v3.core.Jdbi;

import java.util.Optional;

@ApplicationScoped
public class ShareCardRepository {

    public record ShareCardRecord(
            String token,
            String userId,
            String title,
            String summaryText,
            String imageDataUrl,
            String snapshotJson,
            String expiresAt,
            String createdAt
    ) {}

    @Inject
    Jdbi jdbi;

    public void insert(ShareCardRecord card) {
        jdbi.useHandle(h -> h.createUpdate("""
                        INSERT INTO share_cards (
                            token, user_id, title, summary_text, image_data_url, snapshot_json, expires_at, created_at
                        ) VALUES (
                            :token, :userId, :title, :summaryText, :imageDataUrl, :snapshotJson, :expiresAt, :createdAt
                        )
                        """)
                .bind("token", card.token())
                .bind("userId", card.userId())
                .bind("title", card.title())
                .bind("summaryText", card.summaryText())
                .bind("imageDataUrl", card.imageDataUrl())
                .bind("snapshotJson", card.snapshotJson())
                .bind("expiresAt", card.expiresAt())
                .bind("createdAt", card.createdAt())
                .execute());
    }

    public Optional<ShareCardRecord> findByToken(String token) {
        return jdbi.withHandle(h -> h.createQuery("""
                        SELECT token, user_id, title, summary_text, image_data_url, snapshot_json, expires_at, created_at
                        FROM share_cards WHERE token = :token
                        """)
                .bind("token", token)
                .map((rs, ctx) -> new ShareCardRecord(
                        rs.getString("token"),
                        rs.getString("user_id"),
                        rs.getString("title"),
                        rs.getString("summary_text"),
                        rs.getString("image_data_url"),
                        rs.getString("snapshot_json"),
                        rs.getString("expires_at"),
                        rs.getString("created_at")
                ))
                .findFirst());
    }

    public void updateImage(String token, String imageDataUrl) {
        jdbi.useHandle(h -> h.createUpdate("UPDATE share_cards SET image_data_url = :img WHERE token = :token")
                .bind("img", imageDataUrl)
                .bind("token", token)
                .execute());
    }
}
