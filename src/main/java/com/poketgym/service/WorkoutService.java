package com.poketgym.service;

import com.poketgym.model.User;
import com.poketgym.model.Workout;
import com.poketgym.repository.UserRepository;
import com.poketgym.repository.WorkoutRepository;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;

import java.time.Instant;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@ApplicationScoped
public class WorkoutService {

    @Inject
    WorkoutRepository workoutRepository;

    @Inject
    UserRepository userRepository;

    @Inject
    WorkoutParserService parserService;

    @Inject
    NightCityStoryService storyService;

    @Inject
    RpgService rpgService;

    public record CreateWorkoutRequest(
            String title,
            String rawText,
            String performedAt,
            String district,
            boolean preferAi,
            List<WorkoutParserService.ParsedSet> setsOverride
    ) {}

    public record WorkoutCreationResponse(
            Workout workout,
            User.UserView updatedUser,
            List<String> warnings
    ) {}

    public WorkoutParserService.ParseResult previewParse(String userId, String rawText, boolean preferAi) {
        return parserService.parse(userId, rawText, preferAi);
    }

    public WorkoutCreationResponse createWorkout(User user, CreateWorkoutRequest req) {
        if ((req.rawText() == null || req.rawText().isBlank())
                && (req.setsOverride() == null || req.setsOverride().isEmpty())) {
            throw new IllegalArgumentException("Escribe al menos un ejercicio y repeticiones.");
        }

        String mode = "local";
        List<String> warnings = List.of();
        List<WorkoutParserService.ParsedSet> parsedSets;

        if (req.setsOverride() != null && !req.setsOverride().isEmpty()) {
            parsedSets = req.setsOverride();
        } else {
            var parseRes = parserService.parse(user.id(), req.rawText(), req.preferAi());
            mode = parseRes.modeUsed();
            warnings = parseRes.warnings();
            parsedSets = parseRes.sets();
        }

        if (parsedSets.isEmpty()) {
            throw new IllegalArgumentException(
                    "No se detectaron ejercicios válidos. Ejemplo: Press banca 4x10 80kg");
        }

        String workoutId = UUID.randomUUID().toString();
        List<Workout.WorkoutSet> sets = new ArrayList<>();
        double totalVolume = 0.0;
        int order = 0;
        for (var ps : parsedSets) {
            double weight = ps.weightKg() != null ? ps.weightKg() : 0.0;
            totalVolume += ps.sets() * ps.reps() * weight;
            sets.add(new Workout.WorkoutSet(
                    UUID.randomUUID().toString(),
                    workoutId,
                    ps.exerciseId(),
                    ps.exerciseName(),
                    ps.sets(),
                    ps.reps(),
                    ps.weightKg(),
                    ps.notes(),
                    order++
            ));
        }

        int chapterNumber = workoutRepository.countByUser(user.id()) + 1;
        String district = (req.district() == null || req.district().isBlank()) ? user.district() : req.district().trim();
        var story = storyService.generateChapter(user, chapterNumber, district, sets, totalVolume);

        String performedAt = (req.performedAt() == null || req.performedAt().isBlank())
                ? LocalDate.now().toString()
                : req.performedAt().trim();
        String title = (req.title() == null || req.title().isBlank())
                ? "Gig #" + chapterNumber + " · " + district
                : req.title().trim();
        String now = Instant.now().toString();

        Workout workout = new Workout(
                workoutId,
                user.id(),
                title,
                req.rawText() == null ? "" : req.rawText().trim(),
                mode,
                performedAt,
                district,
                story.chapterNumber(),
                story.storyTitle(),
                story.narrative(),
                story.xpEarned(),
                Math.round(totalVolume * 10.0) / 10.0,
                now,
                sets
        );

        workoutRepository.insert(workout);
        userRepository.addXpAndRecalcCred(user.id(), story.xpEarned());
        User updatedUser = userRepository.findById(user.id()).orElse(user);
        rpgService.onWorkoutCompleted(updatedUser, workout);

        return new WorkoutCreationResponse(workout, updatedUser.toView(), warnings);
    }

    public List<Workout> listWorkouts(String userId, int limit) {
        return workoutRepository.findByUser(userId, limit);
    }

    public boolean deleteWorkout(String userId, String workoutId) {
        return workoutRepository.deleteById(userId, workoutId);
    }
}
