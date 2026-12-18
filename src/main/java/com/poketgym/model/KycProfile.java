package com.poketgym.model;

public record KycProfile(
        String userId,
        String fullName,
        String documentType,
        String documentNumber,
        String birthDate,
        String phone,
        String city,
        String emergencyContact,
        String fitnessGoal,
        String medicalNotes,
        String kycStatus,
        String verifiedAt,
        String updatedAt
) {}
