package com.poketgym.repository;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.poketgym.model.Exercise;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import org.jdbi.v3.core.Jdbi;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.text.Normalizer;
import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

@ApplicationScoped
public class ExerciseRepository {

    private static final Map<String, String> SPANISH_ALIASES = new LinkedHashMap<>();

    static {
        SPANISH_ALIASES.put("press banca inclinado", "Barbell Incline Bench Press");
        SPANISH_ALIASES.put("press inclinado", "Incline Dumbbell Press");
        SPANISH_ALIASES.put("press banca declinado", "Decline Barbell Bench Press");
        SPANISH_ALIASES.put("press banca mancuernas", "Dumbbell Bench Press");
        SPANISH_ALIASES.put("press banca", "Barbell Bench Press");
        SPANISH_ALIASES.put("press de banca", "Barbell Bench Press");
        SPANISH_ALIASES.put("sentadilla bulgara", "Split Squat with Dumbbells");
        SPANISH_ALIASES.put("sentadilla frontal", "Front Barbell Squat");
        SPANISH_ALIASES.put("sentadilla", "Barbell Squat");
        SPANISH_ALIASES.put("peso muerto rumano", "Romanian Deadlift");
        SPANISH_ALIASES.put("peso muerto sumo", "Sumo Deadlift");
        SPANISH_ALIASES.put("peso muerto", "Barbell Deadlift");
        SPANISH_ALIASES.put("dominadas supinas", "Chin-Up");
        SPANISH_ALIASES.put("dominadas", "Pullups");
        SPANISH_ALIASES.put("fondos", "Dips - Chest Version");
        SPANISH_ALIASES.put("flexiones", "Pushups");
        SPANISH_ALIASES.put("press militar", "Standing Military Press");
        SPANISH_ALIASES.put("press hombro", "Dumbbell Shoulder Press");
        SPANISH_ALIASES.put("elevaciones laterales", "Side Lateral Raise");
        SPANISH_ALIASES.put("remo con barra", "Bent Over Barbell Row");
        SPANISH_ALIASES.put("remo mancuerna", "One-Arm Dumbbell Row");
        SPANISH_ALIASES.put("remo en polea", "Seated Cable Rows");
        SPANISH_ALIASES.put("remo", "Bent Over Barbell Row");
        SPANISH_ALIASES.put("jalon al pecho", "Wide-Grip Lat Pulldown");
        SPANISH_ALIASES.put("jalon", "Wide-Grip Lat Pulldown");
        SPANISH_ALIASES.put("curl biceps", "Barbell Curl");
        SPANISH_ALIASES.put("curl martillo", "Hammer Curls");
        SPANISH_ALIASES.put("curl", "Barbell Curl");
        SPANISH_ALIASES.put("extension triceps", "Triceps Pushdown");
        SPANISH_ALIASES.put("triceps", "Triceps Pushdown");
        SPANISH_ALIASES.put("prensa", "Leg Press");
        SPANISH_ALIASES.put("zancadas", "Dumbbell Lunges");
        SPANISH_ALIASES.put("hip thrust", "Barbell Hip Thrust");
        SPANISH_ALIASES.put("gemelos", "Standing Calf Raises");
        SPANISH_ALIASES.put("plancha", "Plank");
        SPANISH_ALIASES.put("abdominales", "Crunches");
        SPANISH_ALIASES.put("aperturas", "Dumbbell Flyes");
        SPANISH_ALIASES.put("face pull", "Face Pull");
    }

    @Inject
    Jdbi jdbi;

    @Inject
    ObjectMapper objectMapper;

    public String translateSpanishAlias(String rawQuery) {
        if (rawQuery == null || rawQuery.isBlank()) return null;
        String norm = normalize(rawQuery);
        for (Map.Entry<String, String> e : SPANISH_ALIASES.entrySet()) {
            if (norm.equals(e.getKey()) || norm.contains(e.getKey())) {
                return e.getValue();
            }
        }
        return null;
    }

    public List<Exercise> search(String userId, String query, String muscle, String equipment, int limit, int offset) {
        String alias = translateSpanishAlias(query);
        StringBuilder sql = new StringBuilder("""
                SELECT id, name, category, level, force, mechanic, equipment,
                       primary_muscles, secondary_muscles, instructions, is_custom, user_id
                FROM exercises
                WHERE (is_custom = 0 OR user_id = :userId)
                """);

        if (query != null && !query.isBlank()) {
            if (alias != null) {
                sql.append("""
                         AND (lower(name) LIKE lower(:q) OR lower(name) LIKE lower(:aliasQ)
                              OR lower(primary_muscles) LIKE lower(:q) OR lower(equipment) LIKE lower(:q)
                              OR id IN (SELECT exercise_id FROM user_exercise_aliases WHERE user_id = :userId AND alias_normalized LIKE :normQ))
                        """);
            } else {
                sql.append("""
                         AND (lower(name) LIKE lower(:q) OR lower(primary_muscles) LIKE lower(:q) OR lower(equipment) LIKE lower(:q)
                              OR id IN (SELECT exercise_id FROM user_exercise_aliases WHERE user_id = :userId AND alias_normalized LIKE :normQ))
                        """);
            }
        }
        if (muscle != null && !muscle.isBlank()) {
            sql.append(" AND (lower(primary_muscles) LIKE lower(:muscle) OR lower(secondary_muscles) LIKE lower(:muscle))");
        }
        if (equipment != null && !equipment.isBlank()) {
            sql.append(" AND lower(equipment) LIKE lower(:equipment)");
        }
        sql.append(" ORDER BY is_custom DESC, name ASC LIMIT :limit OFFSET :offset");

        return jdbi.withHandle(h -> {
            var q = h.createQuery(sql.toString())
                    .bind("userId", userId)
                    .bind("limit", Math.min(Math.max(limit, 1), 100))
                    .bind("offset", Math.max(offset, 0));
            if (query != null && !query.isBlank()) {
                q.bind("q", "%" + query.trim() + "%");
                q.bind("normQ", "%" + normalize(query) + "%");
                if (alias != null) {
                    q.bind("aliasQ", "%" + alias + "%");
                }
            }
            if (muscle != null && !muscle.isBlank()) {
                q.bind("muscle", "%" + muscle.trim() + "%");
            }
            if (equipment != null && !equipment.isBlank()) {
                q.bind("equipment", "%" + equipment.trim() + "%");
            }
            return q.map((rs, ctx) -> mapRow(rs)).list();
        });
    }

    public void saveUserAlias(String userId, String aliasDisplay, String exerciseId) {
        if (userId == null || aliasDisplay == null || aliasDisplay.isBlank() || exerciseId == null) return;
        String norm = normalize(aliasDisplay);
        if (norm.length() < 2) return;
        jdbi.useHandle(h -> h.createUpdate("""
                        INSERT INTO user_exercise_aliases (user_id, alias_normalized, alias_display, exercise_id, created_at)
                        VALUES (:userId, :norm, :display, :exerciseId, :now)
                        ON CONFLICT(user_id, alias_normalized) DO UPDATE SET
                            alias_display = excluded.alias_display,
                            exercise_id = excluded.exercise_id
                        """)
                .bind("userId", userId)
                .bind("norm", norm)
                .bind("display", aliasDisplay.trim())
                .bind("exerciseId", exerciseId)
                .bind("now", Instant.now().toString())
                .execute());
    }

    public Optional<Exercise> findByUserAlias(String userId, String rawName) {
        if (userId == null || rawName == null || rawName.isBlank()) return Optional.empty();
        String norm = normalize(rawName);
        return jdbi.withHandle(h -> h.createQuery("""
                        SELECT e.id, e.name, e.category, e.level, e.force, e.mechanic, e.equipment,
                               e.primary_muscles, e.secondary_muscles, e.instructions, e.is_custom, e.user_id
                        FROM user_exercise_aliases a
                        JOIN exercises e ON e.id = a.exercise_id
                        WHERE a.user_id = :userId AND a.alias_normalized = :norm
                        LIMIT 1
                        """)
                .bind("userId", userId)
                .bind("norm", norm)
                .map((rs, ctx) -> mapRow(rs))
                .findFirst());
    }

    public Optional<Exercise> findBestMatch(String userId, String name) {
        if (name == null || name.isBlank()) return Optional.empty();
        String trimmed = name.trim();

        // 1. If user/agent supplied "Argot local (Canonical English Name)", match inside parentheses
        //    AND automatically learn the user's local slang alias in SQLite!
        int openParen = trimmed.indexOf('(');
        int closeParen = trimmed.lastIndexOf(')');
        if (openParen >= 0 && closeParen > openParen + 2) {
            String localArgot = trimmed.substring(0, openParen).trim();
            String inside = trimmed.substring(openParen + 1, closeParen).trim();
            Optional<Exercise> byParen = findDirectMatch(userId, inside);
            if (byParen.isPresent()) {
                if (!localArgot.isBlank()) {
                    saveUserAlias(userId, localArgot, byParen.get().id());
                }
                return byParen;
            }
        }

        // 2. Check user's learned personal slang aliases first
        Optional<Exercise> byUserAlias = findByUserAlias(userId, trimmed);
        if (byUserAlias.isPresent()) return byUserAlias;

        // 3. Try direct match in catalog
        Optional<Exercise> direct = findDirectMatch(userId, trimmed);
        if (direct.isPresent()) return direct;

        // 4. Try built-in Spanish -> English alias
        String alias = translateSpanishAlias(trimmed);
        if (alias != null) {
            return findDirectMatch(userId, alias);
        }
        return Optional.empty();
    }

    private Optional<Exercise> findDirectMatch(String userId, String term) {
        return jdbi.withHandle(h -> h.createQuery("""
                        SELECT id, name, category, level, force, mechanic, equipment,
                               primary_muscles, secondary_muscles, instructions, is_custom, user_id
                        FROM exercises
                        WHERE (is_custom = 0 OR user_id = :userId)
                          AND lower(name) LIKE lower(:pattern)
                        ORDER BY
                          CASE WHEN lower(name) = lower(:exact) THEN 0
                               WHEN lower(name) LIKE lower(:prefix) THEN 1
                               ELSE 2 END,
                          length(name) ASC
                        LIMIT 1
                        """)
                .bind("userId", userId)
                .bind("exact", term)
                .bind("prefix", term + "%")
                .bind("pattern", "%" + term + "%")
                .map((rs, ctx) -> mapRow(rs))
                .findFirst());
    }

    public void insertCustom(Exercise ex) {
        jdbi.useHandle(h -> h.createUpdate("""
                        INSERT INTO exercises
                        (id, name, category, level, force, mechanic, equipment, primary_muscles, secondary_muscles, instructions, is_custom, user_id)
                        VALUES (:id, :name, :category, :level, :force, :mechanic, :equipment, :primaryMuscles, :secondaryMuscles, :instructions, 1, :userId)
                        """)
                .bind("id", ex.id())
                .bind("name", ex.name())
                .bind("category", ex.category())
                .bind("level", ex.level())
                .bind("force", ex.force())
                .bind("mechanic", ex.mechanic())
                .bind("equipment", ex.equipment())
                .bind("primaryMuscles", ex.primaryMuscles())
                .bind("secondaryMuscles", ex.secondaryMuscles())
                .bind("instructions", toJsonSafe(ex.instructions()))
                .bind("userId", ex.userId())
                .execute());
    }

    public int countTotal(String userId) {
        return jdbi.withHandle(h -> h.createQuery(
                        "SELECT COUNT(*) FROM exercises WHERE is_custom = 0 OR user_id = :userId")
                .bind("userId", userId)
                .mapTo(Integer.class)
                .one());
    }

    public List<String> listMuscles() {
        return jdbi.withHandle(h -> h.createQuery(
                        "SELECT DISTINCT primary_muscles FROM exercises WHERE primary_muscles IS NOT NULL AND primary_muscles != '' ORDER BY primary_muscles")
                .mapTo(String.class)
                .list());
    }

    private String normalize(String input) {
        String nfd = Normalizer.normalize(input, Normalizer.Form.NFD);
        return nfd.replaceAll("\\p{InCombiningDiacriticalMarks}+", "")
                .toLowerCase()
                .replaceAll("\\s+", " ")
                .trim();
    }

    private Exercise mapRow(ResultSet rs) throws SQLException {
        return new Exercise(
                rs.getString("id"),
                rs.getString("name"),
                rs.getString("category"),
                rs.getString("level"),
                rs.getString("force"),
                rs.getString("mechanic"),
                rs.getString("equipment"),
                rs.getString("primary_muscles"),
                rs.getString("secondary_muscles"),
                parseInstructions(rs.getString("instructions")),
                rs.getInt("is_custom") == 1,
                rs.getString("user_id")
        );
    }

    private List<String> parseInstructions(String raw) {
        if (raw == null || raw.isBlank()) return List.of();
        try {
            return objectMapper.readValue(raw, new TypeReference<>() {});
        } catch (Exception e) {
            return List.of(raw);
        }
    }

    private String toJsonSafe(List<String> list) {
        try {
            return objectMapper.writeValueAsString(list == null ? List.of() : list);
        } catch (Exception e) {
            return "[]";
        }
    }
}
