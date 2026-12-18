package com.poketgym.model;

import java.util.List;

public record Workout(
        String id,
        String userId,
        String title,
        String rawText,
        String parserMode,
        String performedAt,
        String district,
        int storyChapterNumber,
        String storyTitle,
        String storyNarrative,
        int xpEarned,
        double totalVolumeKg,
        String createdAt,
        List<WorkoutSet> sets
) {
    public record WorkoutSet(
            String id,
            String workoutId,
            String exerciseId,
            String exerciseName,
            int sets,
            int reps,
            Double weightKg,
            String notes,
            int sortOrder
    ) {}
}
