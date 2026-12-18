package com.poketgym.config;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import io.quarkus.runtime.StartupEvent;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.enterprise.event.Observes;
import jakarta.inject.Inject;
import org.jboss.logging.Logger;
import org.jdbi.v3.core.Jdbi;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;

@ApplicationScoped
public class DatabaseInitializer {

    private static final Logger LOG = Logger.getLogger(DatabaseInitializer.class);

    @Inject
    Jdbi jdbi;

    @Inject
    ObjectMapper objectMapper;

    void onStart(@Observes StartupEvent ev) {
        initSchema();
        seedExercisesIfEmpty();
    }

    private void initSchema() {
        try (InputStream is = getClass().getClassLoader().getResourceAsStream("db/schema.sql")) {
            if (is == null) {
                throw new IllegalStateException("db/schema.sql not found in classpath");
            }
            String sql = new String(is.readAllBytes(), StandardCharsets.UTF_8);
            jdbi.useHandle(handle -> {
                for (String statement : sql.split(";")) {
                    String trimmed = statement.trim();
                    if (!trimmed.isEmpty()) {
                        handle.execute(trimmed);
                    }
                }
            });
            LOG.info("SQLite schema initialized successfully.");
        } catch (IOException e) {
            throw new RuntimeException("Failed to initialize SQLite schema", e);
        }
    }

    @SuppressWarnings("unchecked")
    private void seedExercisesIfEmpty() {
        int count = jdbi.withHandle(h ->
                h.createQuery("SELECT COUNT(*) FROM exercises WHERE is_custom = 0")
                        .mapTo(Integer.class)
                        .one());
        if (count > 0) {
            LOG.infof("Exercise catalog already seeded (%d exercises).", count);
            return;
        }

        try (InputStream is = getClass().getClassLoader().getResourceAsStream("db/exercises.json")) {
            if (is == null) {
                LOG.warn("db/exercises.json not found; skipping exercise seed.");
                return;
            }
            List<Map<String, Object>> items = objectMapper.readValue(is, new TypeReference<>() {});
            jdbi.useTransaction(handle -> {
                var batch = handle.prepareBatch("""
                        INSERT OR IGNORE INTO exercises
                        (id, name, category, level, force, mechanic, equipment, primary_muscles, secondary_muscles, instructions, is_custom, user_id)
                        VALUES (:id, :name, :category, :level, :force, :mechanic, :equipment, :primaryMuscles, :secondaryMuscles, :instructions, 0, NULL)
                        """);
                for (Map<String, Object> item : items) {
                    List<String> primary = (List<String>) item.getOrDefault("primaryMuscles", List.of());
                    List<String> secondary = (List<String>) item.getOrDefault("secondaryMuscles", List.of());
                    List<String> instructions = (List<String>) item.getOrDefault("instructions", List.of());

                    batch.bind("id", String.valueOf(item.get("id")))
                            .bind("name", String.valueOf(item.get("name")))
                            .bind("category", asNullableString(item.get("category")))
                            .bind("level", asNullableString(item.get("level")))
                            .bind("force", asNullableString(item.get("force")))
                            .bind("mechanic", asNullableString(item.get("mechanic")))
                            .bind("equipment", asNullableString(item.get("equipment")))
                            .bind("primaryMuscles", String.join(", ", primary))
                            .bind("secondaryMuscles", String.join(", ", secondary))
                            .bind("instructions", toJsonSafe(instructions))
                            .add();
                }
                batch.execute();
            });
            LOG.infof("Seeded %d exercises from free-exercise-db into SQLite.", items.size());
        } catch (IOException e) {
            LOG.error("Failed to seed exercises from db/exercises.json", e);
        }
    }

    private String asNullableString(Object val) {
        return val == null ? null : String.valueOf(val);
    }

    private String toJsonSafe(Object obj) {
        try {
            return objectMapper.writeValueAsString(obj);
        } catch (Exception e) {
            return "[]";
        }
    }
}
