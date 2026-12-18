package com.poketgym.repository;

import com.poketgym.model.User;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import org.jdbi.v3.core.Jdbi;

import java.util.Optional;

@ApplicationScoped
public class UserRepository {

    @Inject
    Jdbi jdbi;

    public Optional<User> findByEmail(String email) {
        return jdbi.withHandle(h -> h.createQuery("""
                        SELECT id, email, password_hash, handle, role_class, district, street_cred, xp, created_at
                        FROM users WHERE lower(email) = lower(:email)
                        """)
                .bind("email", email)
                .map((rs, ctx) -> new User(
                        rs.getString("id"),
                        rs.getString("email"),
                        rs.getString("password_hash"),
                        rs.getString("handle"),
                        rs.getString("role_class"),
                        rs.getString("district"),
                        rs.getInt("street_cred"),
                        rs.getInt("xp"),
                        rs.getString("created_at")
                ))
                .findFirst());
    }

    public Optional<User> findById(String id) {
        return jdbi.withHandle(h -> h.createQuery("""
                        SELECT id, email, password_hash, handle, role_class, district, street_cred, xp, created_at
                        FROM users WHERE id = :id
                        """)
                .bind("id", id)
                .map((rs, ctx) -> new User(
                        rs.getString("id"),
                        rs.getString("email"),
                        rs.getString("password_hash"),
                        rs.getString("handle"),
                        rs.getString("role_class"),
                        rs.getString("district"),
                        rs.getInt("street_cred"),
                        rs.getInt("xp"),
                        rs.getString("created_at")
                ))
                .findFirst());
    }

    public void insert(User user) {
        jdbi.useHandle(h -> h.createUpdate("""
                        INSERT INTO users (id, email, password_hash, handle, role_class, district, street_cred, xp, created_at)
                        VALUES (:id, :email, :passwordHash, :handle, :roleClass, :district, :streetCred, :xp, :createdAt)
                        """)
                .bind("id", user.id())
                .bind("email", user.email())
                .bind("passwordHash", user.passwordHash())
                .bind("handle", user.handle())
                .bind("roleClass", user.roleClass())
                .bind("district", user.district())
                .bind("streetCred", user.streetCred())
                .bind("xp", user.xp())
                .bind("createdAt", user.createdAt())
                .execute());
    }

    public void updateProfile(String userId, String handle, String roleClass, String district) {
        jdbi.useHandle(h -> h.createUpdate("""
                        UPDATE users SET handle = :handle, role_class = :roleClass, district = :district
                        WHERE id = :id
                        """)
                .bind("id", userId)
                .bind("handle", handle)
                .bind("roleClass", roleClass)
                .bind("district", district)
                .execute());
    }

    public void addXpAndRecalcCred(String userId, int xpDelta) {
        jdbi.useHandle(h -> h.createUpdate("""
                        UPDATE users
                        SET xp = xp + :delta,
                            street_cred = MAX(1, ((xp + :delta) / 250) + 1)
                        WHERE id = :id
                        """)
                .bind("id", userId)
                .bind("delta", xpDelta)
                .execute());
    }
}
