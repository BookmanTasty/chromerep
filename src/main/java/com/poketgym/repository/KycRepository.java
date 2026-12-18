package com.poketgym.repository;

import com.poketgym.model.KycProfile;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import org.jdbi.v3.core.Jdbi;

import java.util.Optional;

@ApplicationScoped
public class KycRepository {

    @Inject
    Jdbi jdbi;

    public Optional<KycProfile> findByUserId(String userId) {
        return jdbi.withHandle(h -> h.createQuery("""
                        SELECT user_id, full_name, document_type, document_number, birth_date, phone, city,
                               emergency_contact, fitness_goal, medical_notes, kyc_status, verified_at, updated_at
                        FROM kyc_profiles WHERE user_id = :userId
                        """)
                .bind("userId", userId)
                .map((rs, ctx) -> new KycProfile(
                        rs.getString("user_id"),
                        rs.getString("full_name"),
                        rs.getString("document_type"),
                        rs.getString("document_number"),
                        rs.getString("birth_date"),
                        rs.getString("phone"),
                        rs.getString("city"),
                        rs.getString("emergency_contact"),
                        rs.getString("fitness_goal"),
                        rs.getString("medical_notes"),
                        rs.getString("kyc_status"),
                        rs.getString("verified_at"),
                        rs.getString("updated_at")
                ))
                .findFirst());
    }

    public void upsert(KycProfile profile) {
        jdbi.useHandle(h -> h.createUpdate("""
                        INSERT INTO kyc_profiles (
                            user_id, full_name, document_type, document_number, birth_date, phone, city,
                            emergency_contact, fitness_goal, medical_notes, kyc_status, verified_at, updated_at
                        ) VALUES (
                            :userId, :fullName, :documentType, :documentNumber, :birthDate, :phone, :city,
                            :emergencyContact, :fitnessGoal, :medicalNotes, :kycStatus, :verifiedAt, :updatedAt
                        )
                        ON CONFLICT(user_id) DO UPDATE SET
                            full_name = excluded.full_name,
                            document_type = excluded.document_type,
                            document_number = excluded.document_number,
                            birth_date = excluded.birth_date,
                            phone = excluded.phone,
                            city = excluded.city,
                            emergency_contact = excluded.emergency_contact,
                            fitness_goal = excluded.fitness_goal,
                            medical_notes = excluded.medical_notes,
                            kyc_status = excluded.kyc_status,
                            verified_at = excluded.verified_at,
                            updated_at = excluded.updated_at
                        """)
                .bind("userId", profile.userId())
                .bind("fullName", profile.fullName())
                .bind("documentType", profile.documentType())
                .bind("documentNumber", profile.documentNumber())
                .bind("birthDate", profile.birthDate())
                .bind("phone", profile.phone())
                .bind("city", profile.city())
                .bind("emergencyContact", profile.emergencyContact())
                .bind("fitnessGoal", profile.fitnessGoal())
                .bind("medicalNotes", profile.medicalNotes())
                .bind("kycStatus", profile.kycStatus())
                .bind("verifiedAt", profile.verifiedAt())
                .bind("updatedAt", profile.updatedAt())
                .execute());
    }
}
