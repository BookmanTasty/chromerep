package com.poketgym.model;

import java.util.List;

public record Exercise(
        String id,
        String name,
        String category,
        String level,
        String force,
        String mechanic,
        String equipment,
        String primaryMuscles,
        String secondaryMuscles,
        List<String> instructions,
        boolean custom,
        String userId
) {}
