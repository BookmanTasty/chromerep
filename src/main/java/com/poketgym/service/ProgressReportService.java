package com.poketgym.service;

import com.poketgym.model.User;
import com.poketgym.model.Workout;
import com.poketgym.repository.WorkoutRepository;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

@ApplicationScoped
public class ProgressReportService {

    @Inject
    WorkoutRepository workoutRepository;

    @Inject
    MeasurementService measurementService;

    public Map<String, Object> buildFullReport(User user, int workoutLimit, String exerciseFilter) {
        int safeWorkoutLimit = Math.min(Math.max(workoutLimit, 1), 100);
        int totalWorkouts = workoutRepository.countByUser(user.id());
        List<Workout> workoutsDesc = workoutRepository.findByUser(user.id(), safeWorkoutLimit);

        double totalVolume = 0.0;
        int totalSets = 0;
        int totalReps = 0;
        String filterNorm = (exerciseFilter == null || exerciseFilter.isBlank())
                ? null
                : exerciseFilter.trim().toLowerCase(Locale.ROOT);

        Map<String, ExerciseAccumulator> accMap = new LinkedHashMap<>();

        // Iterate chronologically (oldest -> newest) so firstWeightKg and latestWeightKg are exact
        for (int i = workoutsDesc.size() - 1; i >= 0; i--) {
            Workout w = workoutsDesc.get(i);
            totalVolume += w.totalVolumeKg();
            Map<String, Double> sessionVolumePerEx = new LinkedHashMap<>();

            for (Workout.WorkoutSet s : w.sets()) {
                totalSets += s.sets();
                totalReps += s.sets() * s.reps();

                String exName = s.exerciseName() != null ? s.exerciseName() : "Unknown Exercise";
                String exKey = (s.exerciseId() != null && !s.exerciseId().isBlank())
                        ? s.exerciseId()
                        : exName.toLowerCase(Locale.ROOT).trim();

                if (filterNorm != null
                        && !exName.toLowerCase(Locale.ROOT).contains(filterNorm)
                        && !exKey.toLowerCase(Locale.ROOT).contains(filterNorm)) {
                    continue;
                }

                ExerciseAccumulator acc = accMap.computeIfAbsent(exKey, k -> new ExerciseAccumulator(k, exName));
                acc.exerciseName = exName; // keep latest display name
                acc.lastPerformedAt = w.performedAt();
                acc.workoutIds.add(w.id());

                double weight = s.weightKg() != null ? s.weightKg() : 0.0;
                double setVol = s.sets() * s.reps() * weight;
                sessionVolumePerEx.merge(exKey, setVol, Double::sum);

                if (s.weightKg() != null && s.weightKg() > 0) {
                    if (acc.firstWeightKg == null) {
                        acc.firstWeightKg = s.weightKg();
                    }
                    acc.latestWeightKg = s.weightKg();

                    double e1rm = s.reps() <= 1
                            ? s.weightKg()
                            : Math.round((s.weightKg() * (1.0 + s.reps() / 30.0)) * 10.0) / 10.0;

                    if (s.weightKg() > acc.maxWeightKg
                            || (s.weightKg() == acc.maxWeightKg && s.reps() > acc.bestSetReps)) {
                        acc.maxWeightKg = s.weightKg();
                        acc.bestSetSets = s.sets();
                        acc.bestSetReps = s.reps();
                    }
                    if (e1rm > acc.estimated1RmKg) {
                        acc.estimated1RmKg = e1rm;
                    }
                } else if (s.reps() > acc.bestSetReps) {
                    acc.bestSetSets = s.sets();
                    acc.bestSetReps = s.reps();
                }
            }

            for (var entry : sessionVolumePerEx.entrySet()) {
                ExerciseAccumulator acc = accMap.get(entry.getKey());
                if (acc != null && entry.getValue() > acc.maxSessionVolumeKg) {
                    acc.maxSessionVolumeKg = Math.round(entry.getValue() * 10.0) / 10.0;
                }
            }
        }

        List<Map<String, Object>> exercisePRs = new ArrayList<>();
        accMap.values().stream()
                .sorted(Comparator
                        .comparingDouble((ExerciseAccumulator a) -> a.estimated1RmKg).reversed()
                        .thenComparingInt((ExerciseAccumulator a) -> a.workoutIds.size()).reversed())
                .limit(25)
                .forEach(a -> {
                    Map<String, Object> row = new LinkedHashMap<>();
                    row.put("exerciseKey", a.exerciseKey);
                    row.put("exerciseName", a.exerciseName);
                    row.put("sessions", a.workoutIds.size());
                    row.put("maxWeightKg", a.maxWeightKg > 0 ? a.maxWeightKg : null);
                    row.put("bestSet", a.bestSetSets + "x" + a.bestSetReps);
                    row.put("estimated1RmKg", a.estimated1RmKg > 0 ? a.estimated1RmKg : null);
                    row.put("maxSessionVolumeKg", a.maxSessionVolumeKg > 0 ? a.maxSessionVolumeKg : null);
                    row.put("firstWeightKg", a.firstWeightKg);
                    row.put("latestWeightKg", a.latestWeightKg);
                    if (a.firstWeightKg != null && a.latestWeightKg != null) {
                        row.put("weightProgressKg", Math.round((a.latestWeightKg - a.firstWeightKg) * 100.0) / 100.0);
                    } else {
                        row.put("weightProgressKg", null);
                    }
                    row.put("lastPerformedAt", a.lastPerformedAt);
                    exercisePRs.add(row);
                });

        Map<String, Object> trainingSummary = new LinkedHashMap<>();
        trainingSummary.put("totalWorkoutsAllTime", totalWorkouts);
        trainingSummary.put("analyzedWorkouts", workoutsDesc.size());
        trainingSummary.put("totalVolumeKg", Math.round(totalVolume * 10.0) / 10.0);
        trainingSummary.put("totalSets", totalSets);
        trainingSummary.put("totalReps", totalReps);
        trainingSummary.put("latestWorkoutDate", workoutsDesc.isEmpty() ? null : workoutsDesc.getFirst().performedAt());
        trainingSummary.put("oldestAnalyzedDate", workoutsDesc.isEmpty() ? null : workoutsDesc.getLast().performedAt());

        Map<String, Object> edgerunner = new LinkedHashMap<>();
        edgerunner.put("handle", user.handle());
        edgerunner.put("role", user.roleClass());
        edgerunner.put("xp", user.xp());
        edgerunner.put("streetCred", user.streetCred());
        edgerunner.put("district", user.district());

        Map<String, Object> report = new LinkedHashMap<>();
        report.put("edgerunner", edgerunner);
        report.put("bodyProgress", measurementService.computeBodyProgress(user.id(), 20));
        report.put("trainingSummary", trainingSummary);
        report.put("exercisePRs", exercisePRs);
        report.put("gmHint", "Presenta un reporte táctico claro con: 1) evolución de peso/IMC/medidas (deltas), 2) mejores PRs y 1RM estimado, y 3) próximos objetivos en Night City.");
        return report;
    }

    private static final class ExerciseAccumulator {
        final String exerciseKey;
        String exerciseName;
        final java.util.Set<String> workoutIds = new java.util.HashSet<>();
        double maxWeightKg = 0.0;
        int bestSetSets = 0;
        int bestSetReps = 0;
        double estimated1RmKg = 0.0;
        double maxSessionVolumeKg = 0.0;
        Double firstWeightKg;
        Double latestWeightKg;
        String lastPerformedAt;

        ExerciseAccumulator(String exerciseKey, String exerciseName) {
            this.exerciseKey = exerciseKey;
            this.exerciseName = exerciseName;
        }
    }
}
