package com.poketgym.service;

import com.poketgym.model.Exercise;
import com.poketgym.repository.ExerciseRepository;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;

import java.util.List;
import java.util.UUID;

@ApplicationScoped
public class ExerciseService {

    @Inject
    ExerciseRepository exerciseRepository;

    public List<Exercise> search(String userId, String query, String muscle, String equipment, int limit, int offset) {
        return exerciseRepository.search(userId, query, muscle, equipment, limit, offset);
    }

    public Exercise createCustom(String userId, CreateExerciseRequest req) {
        if (req.name() == null || req.name().isBlank()) {
            throw new IllegalArgumentException("El nombre del ejercicio es obligatorio.");
        }
        Exercise ex = new Exercise(
                "custom_" + UUID.randomUUID(),
                req.name().trim(),
                defaultOr(req.category(), "strength"),
                defaultOr(req.level(), "intermediate"),
                req.force(),
                req.mechanic(),
                defaultOr(req.equipment(), "body only"),
                defaultOr(req.primaryMuscles(), "full body"),
                req.secondaryMuscles(),
                req.instructions() == null ? List.of() : req.instructions(),
                true,
                userId
        );
        exerciseRepository.insertCustom(ex);
        return ex;
    }

    public int countTotal(String userId) {
        return exerciseRepository.countTotal(userId);
    }

    public List<String> listMuscles() {
        return exerciseRepository.listMuscles();
    }

    private String defaultOr(String val, String fallback) {
        return (val == null || val.isBlank()) ? fallback : val.trim();
    }

    public record CreateExerciseRequest(
            String name,
            String category,
            String level,
            String force,
            String mechanic,
            String equipment,
            String primaryMuscles,
            String secondaryMuscles,
            List<String> instructions
    ) {}
}
