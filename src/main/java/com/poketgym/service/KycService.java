package com.poketgym.service;

import com.poketgym.model.KycProfile;
import com.poketgym.model.User;
import com.poketgym.repository.KycRepository;
import com.poketgym.repository.UserRepository;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;

import java.time.Instant;

@ApplicationScoped
public class KycService {

    @Inject
    KycRepository kycRepository;

    @Inject
    UserRepository userRepository;

    public record ProfileBundle(User.UserView user, KycProfile kyc) {}

    public ProfileBundle getProfile(String userId) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new IllegalArgumentException("Usuario no encontrado."));
        KycProfile kyc = kycRepository.findByUserId(userId)
                .orElse(new KycProfile(userId, null, null, null, null, null, "Night City",
                        null, null, null, "PENDING", null, Instant.now().toString()));
        return new ProfileBundle(user.toView(), kyc);
    }

    public User.UserView updateEdgerunnerProfile(String userId, String handle, String roleClass, String district) {
        if (handle == null || handle.isBlank()) {
            throw new IllegalArgumentException("El handle no puede estar vacío.");
        }
        String role = (roleClass == null || roleClass.isBlank()) ? "Solo" : roleClass.trim();
        String dist = (district == null || district.isBlank()) ? "Watson" : district.trim();
        userRepository.updateProfile(userId, handle.trim(), role, dist);
        return userRepository.findById(userId).orElseThrow().toView();
    }

    public KycProfile updateKyc(String userId, KycUpdateRequest req) {
        String now = Instant.now().toString();
        boolean complete = notBlank(req.fullName())
                && notBlank(req.documentType())
                && notBlank(req.documentNumber())
                && notBlank(req.birthDate());

        String status = complete ? "VERIFIED" : "PENDING";
        String verifiedAt = complete ? now : null;

        KycProfile profile = new KycProfile(
                userId,
                clean(req.fullName()),
                clean(req.documentType()),
                clean(req.documentNumber()),
                clean(req.birthDate()),
                clean(req.phone()),
                clean(req.city()),
                clean(req.emergencyContact()),
                clean(req.fitnessGoal()),
                clean(req.medicalNotes()),
                status,
                verifiedAt,
                now
        );
        kycRepository.upsert(profile);
        return profile;
    }

    private boolean notBlank(String s) {
        return s != null && !s.isBlank();
    }

    private String clean(String s) {
        return (s == null || s.isBlank()) ? null : s.trim();
    }

    public record KycUpdateRequest(
            String fullName,
            String documentType,
            String documentNumber,
            String birthDate,
            String phone,
            String city,
            String emergencyContact,
            String fitnessGoal,
            String medicalNotes
    ) {}
}
