package com.poketgym.repository;

import com.poketgym.model.BodyMeasurement;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import org.jdbi.v3.core.Jdbi;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.List;

@ApplicationScoped
public class MeasurementRepository {

    @Inject
    Jdbi jdbi;

    public void insert(BodyMeasurement m) {
        jdbi.useHandle(h -> h.createUpdate("""
                        INSERT INTO body_measurements (
                            id, user_id, measured_at, weight_kg, height_cm, bmi,
                            abdomen_cm, waist_cm, chest_cm, hips_cm, neck_cm,
                            left_arm_cm, right_arm_cm, left_thigh_cm, right_thigh_cm,
                            left_calf_cm, right_calf_cm, notes, created_at
                        ) VALUES (
                            :id, :userId, :measuredAt, :weightKg, :heightCm, :bmi,
                            :abdomenCm, :waistCm, :chestCm, :hipsCm, :neckCm,
                            :leftArmCm, :rightArmCm, :leftThighCm, :rightThighCm,
                            :leftCalfCm, :rightCalfCm, :notes, :createdAt
                        )
                        """)
                .bind("id", m.id())
                .bind("userId", m.userId())
                .bind("measuredAt", m.measuredAt())
                .bind("weightKg", m.weightKg())
                .bind("heightCm", m.heightCm())
                .bind("bmi", m.bmi())
                .bind("abdomenCm", m.abdomenCm())
                .bind("waistCm", m.waistCm())
                .bind("chestCm", m.chestCm())
                .bind("hipsCm", m.hipsCm())
                .bind("neckCm", m.neckCm())
                .bind("leftArmCm", m.leftArmCm())
                .bind("rightArmCm", m.rightArmCm())
                .bind("leftThighCm", m.leftThighCm())
                .bind("rightThighCm", m.rightThighCm())
                .bind("leftCalfCm", m.leftCalfCm())
                .bind("rightCalfCm", m.rightCalfCm())
                .bind("notes", m.notes())
                .bind("createdAt", m.createdAt())
                .execute());
    }

    public List<BodyMeasurement> findByUser(String userId, int limit) {
        return jdbi.withHandle(h -> h.createQuery("""
                        SELECT id, user_id, measured_at, weight_kg, height_cm, bmi,
                               abdomen_cm, waist_cm, chest_cm, hips_cm, neck_cm,
                               left_arm_cm, right_arm_cm, left_thigh_cm, right_thigh_cm,
                               left_calf_cm, right_calf_cm, notes, created_at
                        FROM body_measurements
                        WHERE user_id = :userId
                        ORDER BY measured_at DESC, created_at DESC
                        LIMIT :limit
                        """)
                .bind("userId", userId)
                .bind("limit", Math.min(Math.max(limit, 1), 200))
                .map((rs, ctx) -> mapRow(rs))
                .list());
    }

    public boolean deleteById(String userId, String id) {
        return jdbi.withHandle(h -> h.createUpdate("DELETE FROM body_measurements WHERE id = :id AND user_id = :userId")
                .bind("id", id)
                .bind("userId", userId)
                .execute()) > 0;
    }

    private BodyMeasurement mapRow(ResultSet rs) throws SQLException {
        return new BodyMeasurement(
                rs.getString("id"),
                rs.getString("user_id"),
                rs.getString("measured_at"),
                nullableDouble(rs, "weight_kg"),
                nullableDouble(rs, "height_cm"),
                nullableDouble(rs, "bmi"),
                nullableDouble(rs, "abdomen_cm"),
                nullableDouble(rs, "waist_cm"),
                nullableDouble(rs, "chest_cm"),
                nullableDouble(rs, "hips_cm"),
                nullableDouble(rs, "neck_cm"),
                nullableDouble(rs, "left_arm_cm"),
                nullableDouble(rs, "right_arm_cm"),
                nullableDouble(rs, "left_thigh_cm"),
                nullableDouble(rs, "right_thigh_cm"),
                nullableDouble(rs, "left_calf_cm"),
                nullableDouble(rs, "right_calf_cm"),
                rs.getString("notes"),
                rs.getString("created_at")
        );
    }

    private Double nullableDouble(ResultSet rs, String col) throws SQLException {
        Object val = rs.getObject(col);
        return val == null ? null : ((Number) val).doubleValue();
    }
}
