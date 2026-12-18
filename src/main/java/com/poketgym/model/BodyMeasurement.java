package com.poketgym.model;

public record BodyMeasurement(
        String id,
        String userId,
        String measuredAt,
        Double weightKg,
        Double heightCm,
        Double bmi,
        Double abdomenCm,
        Double waistCm,
        Double chestCm,
        Double hipsCm,
        Double neckCm,
        Double leftArmCm,
        Double rightArmCm,
        Double leftThighCm,
        Double rightThighCm,
        Double leftCalfCm,
        Double rightCalfCm,
        String notes,
        String createdAt
) {}
