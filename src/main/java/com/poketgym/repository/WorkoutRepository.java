package com.poketgym.repository;

import com.poketgym.model.Workout;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import org.jdbi.v3.core.Jdbi;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

@ApplicationScoped
public class WorkoutRepository {

    @Inject
    Jdbi jdbi;

    public void insert(Workout workout) {
        jdbi.useTransaction(h -> {
            h.createUpdate("""
                            INSERT INTO workouts (
                                id, user_id, title, raw_text, parser_mode, performed_at, district,
                                story_chapter_number, story_title, story_narrative, xp_earned, total_volume_kg, created_at
                            ) VALUES (
                                :id, :userId, :title, :rawText, :parserMode, :performedAt, :district,
                                :chapter, :storyTitle, :storyNarrative, :xpEarned, :totalVolumeKg, :createdAt
                            )
                            """)
                    .bind("id", workout.id())
                    .bind("userId", workout.userId())
                    .bind("title", workout.title())
                    .bind("rawText", workout.rawText())
                    .bind("parserMode", workout.parserMode())
                    .bind("performedAt", workout.performedAt())
                    .bind("district", workout.district())
                    .bind("chapter", workout.storyChapterNumber())
                    .bind("storyTitle", workout.storyTitle())
                    .bind("storyNarrative", workout.storyNarrative())
                    .bind("xpEarned", workout.xpEarned())
                    .bind("totalVolumeKg", workout.totalVolumeKg())
                    .bind("createdAt", workout.createdAt())
                    .execute();

            var batch = h.prepareBatch("""
                    INSERT INTO workout_sets (
                        id, workout_id, exercise_id, exercise_name, sets, reps, weight_kg, notes, sort_order
                    ) VALUES (
                        :id, :workoutId, :exerciseId, :exerciseName, :sets, :reps, :weightKg, :notes, :sortOrder
                    )
                    """);
            for (Workout.WorkoutSet set : workout.sets()) {
                batch.bind("id", set.id())
                        .bind("workoutId", workout.id())
                        .bind("exerciseId", set.exerciseId())
                        .bind("exerciseName", set.exerciseName())
                        .bind("sets", set.sets())
                        .bind("reps", set.reps())
                        .bind("weightKg", set.weightKg())
                        .bind("notes", set.notes())
                        .bind("sortOrder", set.sortOrder())
                        .add();
            }
            if (!workout.sets().isEmpty()) {
                batch.execute();
            }
        });
    }

    public List<Workout> findByUser(String userId, int limit) {
        return jdbi.withHandle(h -> {
            List<Workout> base = h.createQuery("""
                            SELECT id, user_id, title, raw_text, parser_mode, performed_at, district,
                                   story_chapter_number, story_title, story_narrative, xp_earned, total_volume_kg, created_at
                            FROM workouts
                            WHERE user_id = :userId
                            ORDER BY performed_at DESC, created_at DESC
                            LIMIT :limit
                            """)
                    .bind("userId", userId)
                    .bind("limit", Math.min(Math.max(limit, 1), 100))
                    .map((rs, ctx) -> new Workout(
                            rs.getString("id"),
                            rs.getString("user_id"),
                            rs.getString("title"),
                            rs.getString("raw_text"),
                            rs.getString("parser_mode"),
                            rs.getString("performed_at"),
                            rs.getString("district"),
                            rs.getInt("story_chapter_number"),
                            rs.getString("story_title"),
                            rs.getString("story_narrative"),
                            rs.getInt("xp_earned"),
                            rs.getDouble("total_volume_kg"),
                            rs.getString("created_at"),
                            List.of()
                    ))
                    .list();

            List<Workout> full = new ArrayList<>(base.size());
            for (Workout w : base) {
                List<Workout.WorkoutSet> sets = h.createQuery("""
                                SELECT id, workout_id, exercise_id, exercise_name, sets, reps, weight_kg, notes, sort_order
                                FROM workout_sets
                                WHERE workout_id = :workoutId
                                ORDER BY sort_order ASC
                                """)
                        .bind("workoutId", w.id())
                        .map((rs, ctx) -> new Workout.WorkoutSet(
                                rs.getString("id"),
                                rs.getString("workout_id"),
                                rs.getString("exercise_id"),
                                rs.getString("exercise_name"),
                                rs.getInt("sets"),
                                rs.getInt("reps"),
                                rs.getObject("weight_kg") == null ? null : rs.getDouble("weight_kg"),
                                rs.getString("notes"),
                                rs.getInt("sort_order")
                        ))
                        .list();
                full.add(new Workout(
                        w.id(), w.userId(), w.title(), w.rawText(), w.parserMode(), w.performedAt(),
                        w.district(), w.storyChapterNumber(), w.storyTitle(), w.storyNarrative(),
                        w.xpEarned(), w.totalVolumeKg(), w.createdAt(), sets
                ));
            }
            return full;
        });
    }

    public int countByUser(String userId) {
        return jdbi.withHandle(h -> h.createQuery("SELECT COUNT(*) FROM workouts WHERE user_id = :userId")
                .bind("userId", userId)
                .mapTo(Integer.class)
                .one());
    }

    public boolean deleteById(String userId, String workoutId) {
        int rows = jdbi.withHandle(h -> h.createUpdate("DELETE FROM workouts WHERE id = :id AND user_id = :userId")
                .bind("id", workoutId)
                .bind("userId", userId)
                .execute());
        return rows > 0;
    }

    public Optional<Workout> findById(String userId, String workoutId) {
        return findByUser(userId, 100).stream().filter(w -> w.id().equals(workoutId)).findFirst();
    }
}
