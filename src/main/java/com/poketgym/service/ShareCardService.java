package com.poketgym.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.poketgym.model.BodyMeasurement;
import com.poketgym.model.RpgModels.CyberwareItem;
import com.poketgym.model.RpgModels.RpgBundle;
import com.poketgym.model.User;
import com.poketgym.model.Workout;
import com.poketgym.repository.MeasurementRepository;
import com.poketgym.repository.ShareCardRepository;
import com.poketgym.repository.WorkoutRepository;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import org.eclipse.microprofile.config.inject.ConfigProperty;

import java.security.SecureRandom;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.Base64;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

@ApplicationScoped
public class ShareCardService {

    private static final SecureRandom RANDOM = new SecureRandom();

    @ConfigProperty(name = "poketgym.public-url", defaultValue = "https://chromerep.bookmantasty.top")
    String publicBaseUrl;

    @Inject
    ShareCardRepository shareCardRepository;

    @Inject
    WorkoutRepository workoutRepository;

    @Inject
    MeasurementRepository measurementRepository;

    @Inject
    RpgService rpgService;

    @Inject
    ImageCompressionWorker imageCompressionWorker;

    @Inject
    ObjectMapper objectMapper;

    public record ExerciseDelta(
            String exerciseId,
            String exerciseName,
            int sets,
            int reps,
            int totalReps,
            Double weightKg,
            double volumeKg,
            Double prevWeightKg,
            Integer prevTotalReps,
            Double weightDeltaKg,
            Integer repsDelta,
            Double volumeDeltaKg,
            boolean firstTime
    ) {}

    public record PublishedCard(
            String token,
            String shareUrl,
            String jsonUrl,
            String expiresAt,
            String webpCompression,
            List<ExerciseDelta> exerciseDeltas,
            Double sessionVolumeDeltaKg
    ) {}

    public PublishedCard publishCard(User user, String title, String summaryText,
                                     String imageUrl, String imageBase64, String imageMimeType,
                                     Integer expiresInHours, Boolean compressWebp) {
        int hours = expiresInHours == null ? 24 : Math.max(1, Math.min(168, expiresInHours));

        byte[] tokenBytes = new byte[24];
        RANDOM.nextBytes(tokenBytes);
        String token = Base64.getUrlEncoder().withoutPadding().encodeToString(tokenBytes);

        // Save image on HDD storage and keep ONLY a lightweight reference in SQLite
        String imageRef = null;
        if (imageBase64 != null && !imageBase64.isBlank()) {
            imageRef = imageCompressionWorker.storeBase64ToDisk(token, imageBase64, imageMimeType);
        } else if (imageUrl != null && !imageUrl.isBlank()) {
            String u = imageUrl.trim();
            if (u.startsWith("http://") || u.startsWith("https://")) {
                imageRef = u;
            }
        }

        List<Workout> workouts = workoutRepository.findByUser(user.id(), 30);
        Workout latestWorkout = workouts.isEmpty() ? null : workouts.get(0);
        Workout prevWorkout = workouts.size() > 1 ? workouts.get(1) : null;

        List<ExerciseDelta> deltas = computeExerciseDeltas(latestWorkout, workouts);
        Double sessionVolumeDelta = (latestWorkout != null && prevWorkout != null)
                ? round1(latestWorkout.totalVolumeKg() - prevWorkout.totalVolumeKg())
                : null;

        RpgBundle rpg = rpgService.getBundle(user);
        List<BodyMeasurement> meas = measurementRepository.findByUser(user.id(), 2);
        BodyMeasurement latestBio = meas.isEmpty() ? null : meas.get(0);
        BodyMeasurement prevBio = meas.size() > 1 ? meas.get(1) : null;

        Map<String, Object> snapshot = new LinkedHashMap<>();
        snapshot.put("user", user.toView());
        snapshot.put("rpgSheet", rpg.sheet());
        snapshot.put("cyberware", rpg.cyberware().stream().filter(CyberwareItem::equipped).toList());
        snapshot.put("latestWorkout", latestWorkout);
        snapshot.put("sessionVolumeDeltaKg", sessionVolumeDelta);
        snapshot.put("exerciseDeltas", deltas);
        snapshot.put("latestMeasurement", latestBio);
        if (latestBio != null && prevBio != null) {
            Map<String, Object> bioDeltas = new LinkedHashMap<>();
            if (latestBio.weightKg() != null && prevBio.weightKg() != null) {
                bioDeltas.put("weightDeltaKg", round1(latestBio.weightKg() - prevBio.weightKg()));
            }
            if (latestBio.abdomenCm() != null && prevBio.abdomenCm() != null) {
                bioDeltas.put("abdomenDeltaCm", round1(latestBio.abdomenCm() - prevBio.abdomenCm()));
            }
            snapshot.put("bioDeltas", bioDeltas);
        }

        Instant now = Instant.now();
        String expiresAt = now.plus(hours, ChronoUnit.HOURS).toString();
        String cleanTitle = (title != null && !title.isBlank())
                ? title.trim()
                : (latestWorkout != null ? latestWorkout.storyTitle() + " · " + user.handle()
                : "Dossier Edgerunner · " + user.handle());

        shareCardRepository.insert(new ShareCardRepository.ShareCardRecord(
                token,
                user.id(),
                cleanTitle,
                summaryText == null ? null : summaryText.trim(),
                imageRef,
                toJson(snapshot),
                expiresAt,
                now.toString()
        ));

        boolean wantWebp = (compressWebp == null || compressWebp) && imageCompressionWorker.isEnabled();
        String webpStatus = "SKIPPED";
        if (wantWebp && imageRef != null) {
            imageCompressionWorker.enqueueCardCompression(token, imageRef);
            webpStatus = "QUEUED";
        }

        String base = publicBaseUrl.endsWith("/") ? publicBaseUrl.substring(0, publicBaseUrl.length() - 1) : publicBaseUrl;
        return new PublishedCard(
                token,
                base + "/api/cards/" + token,
                base + "/api/cards/" + token + "/json",
                expiresAt,
                webpStatus,
                deltas,
                sessionVolumeDelta
        );
    }

    public Optional<ShareCardRepository.ShareCardRecord> findCard(String token) {
        return shareCardRepository.findByToken(token);
    }

    public boolean isExpired(ShareCardRepository.ShareCardRecord card) {
        try {
            return Instant.now().isAfter(Instant.parse(card.expiresAt()));
        } catch (Exception e) {
            return true;
        }
    }

    private List<ExerciseDelta> computeExerciseDeltas(Workout latest, List<Workout> history) {
        if (latest == null) return List.of();
        List<ExerciseDelta> deltas = new ArrayList<>();

        for (Workout.WorkoutSet cur : latest.sets()) {
            int curTotalReps = cur.sets() * cur.reps();
            double curWeight = cur.weightKg() == null ? 0.0 : cur.weightKg();
            double curVol = round1(curTotalReps * curWeight);

            Workout.WorkoutSet prevMatch = findPreviousSet(cur, history);
            if (prevMatch == null) {
                deltas.add(new ExerciseDelta(
                        cur.exerciseId(), cur.exerciseName(), cur.sets(), cur.reps(), curTotalReps,
                        cur.weightKg(), curVol, null, null, null, null, null, true
                ));
            } else {
                int prevTotalReps = prevMatch.sets() * prevMatch.reps();
                double prevWeight = prevMatch.weightKg() == null ? 0.0 : prevMatch.weightKg();
                double prevVol = round1(prevTotalReps * prevWeight);
                Double weightDelta = (cur.weightKg() != null && prevMatch.weightKg() != null)
                        ? round1(cur.weightKg() - prevMatch.weightKg())
                        : null;
                int repsDelta = curTotalReps - prevTotalReps;
                double volDelta = round1(curVol - prevVol);

                deltas.add(new ExerciseDelta(
                        cur.exerciseId(), cur.exerciseName(), cur.sets(), cur.reps(), curTotalReps,
                        cur.weightKg(), curVol, prevMatch.weightKg(), prevTotalReps,
                        weightDelta, repsDelta, volDelta, false
                ));
            }
        }
        return deltas;
    }

    private Workout.WorkoutSet findPreviousSet(Workout.WorkoutSet target, List<Workout> history) {
        for (int i = 1; i < history.size(); i++) {
            for (Workout.WorkoutSet s : history.get(i).sets()) {
                if (target.exerciseId() != null && target.exerciseId().equals(s.exerciseId())) {
                    return s;
                }
                if (target.exerciseId() == null && s.exerciseName().equalsIgnoreCase(target.exerciseName())) {
                    return s;
                }
            }
        }
        return null;
    }

    private double round1(double v) {
        return Math.round(v * 10.0) / 10.0;
    }

    private String toJson(Object obj) {
        try {
            return objectMapper.writeValueAsString(obj);
        } catch (Exception e) {
            return "{}";
        }
    }
}
