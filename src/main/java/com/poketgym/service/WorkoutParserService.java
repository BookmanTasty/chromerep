package com.poketgym.service;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.poketgym.repository.ExerciseRepository;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import org.jboss.logging.Logger;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

@ApplicationScoped
public class WorkoutParserService {

    private static final Logger LOG = Logger.getLogger(WorkoutParserService.class);

    private static final Pattern NAME_FIRST = Pattern.compile(
            "^(.+?)\\s+(\\d{1,2})\\s*[xX×]\\s*(\\d{1,3})(?:\\s*(?:@|con|a)?\\s*(\\d+(?:[.,]\\d+)?)\\s*(kg|kilos|lb|lbs)?)?(?:\\s*[-:]\\s*(.*))?$",
            Pattern.CASE_INSENSITIVE
    );

    private static final Pattern SETS_FIRST = Pattern.compile(
            "^(\\d{1,2})\\s*[xX×]\\s*(\\d{1,3})\\s+(?:de\\s+)?(.+?)(?:\\s+(?:@|con|a)?\\s*(\\d+(?:[.,]\\d+)?)\\s*(kg|kilos|lb|lbs))?(?:\\s*[-:]\\s*(.*))?$",
            Pattern.CASE_INSENSITIVE
    );

    private static final Pattern NATURAL_SPANISH = Pattern.compile(
            "(\\d{1,2})\\s*(?:series|sets)\\s*(?:de\\s+)?(.+?)\\s*(?:a|de|x)?\\s*(\\d{1,3})\\s*(?:reps|repeticiones)(?:.*?(\\d+(?:[.,]\\d+)?)\\s*(kg|kilos|lb|lbs))?",
            Pattern.CASE_INSENSITIVE
    );

    @Inject
    AiClientService aiClientService;

    @Inject
    ExerciseRepository exerciseRepository;

    @Inject
    ObjectMapper objectMapper;

    public record ParsedSet(
            String exerciseId,
            String exerciseName,
            int sets,
            int reps,
            Double weightKg,
            String notes
    ) {}

    public record ParseResult(
            String modeUsed,
            boolean aiAvailable,
            List<ParsedSet> sets,
            List<String> warnings
    ) {}

    public boolean isAiAvailable(String userId) {
        return aiClientService.resolveConfig(userId).isReady();
    }

    public ParseResult parse(String userId, String rawText, boolean preferAi) {
        boolean ready = isAiAvailable(userId);
        if (rawText == null || rawText.isBlank()) {
            return new ParseResult("local", ready, List.of(), List.of("Texto vacío."));
        }

        if (preferAi && ready) {
            try {
                List<ParsedSet> aiSets = parseWithAi(userId, rawText);
                if (!aiSets.isEmpty()) {
                    return new ParseResult("ai", true, aiSets, List.of());
                }
            } catch (Exception e) {
                LOG.warnf(e, "AI workout parser failed, falling back to local offline parser.");
            }
        }

        return parseLocally(userId, rawText, ready);
    }

    public ParseResult parseLocally(String userId, String rawText, boolean aiReady) {
        List<ParsedSet> result = new ArrayList<>();
        List<String> warnings = new ArrayList<>();

        String[] lines = rawText.split("[\\r\\n;]+");
        for (String rawLine : lines) {
            String line = rawLine.trim().replaceAll("^[-*•\\d.)]+\\s*", "");
            if (line.isBlank()) continue;

            ParsedSet parsed = matchLine(userId, line);
            if (parsed != null) {
                result.add(parsed);
            } else {
                warnings.add("No se pudo interpretar: \"" + line + "\" (usa formato ej: Press banca 4x10 80kg)");
            }
        }
        return new ParseResult("local", aiReady, result, warnings);
    }

    private ParsedSet matchLine(String userId, String line) {
        Matcher m1 = NAME_FIRST.matcher(line);
        if (m1.matches()) {
            return buildParsedSet(userId, m1.group(1), m1.group(2), m1.group(3), m1.group(4), m1.group(5), m1.group(6));
        }

        Matcher m2 = SETS_FIRST.matcher(line);
        if (m2.matches()) {
            return buildParsedSet(userId, m2.group(3), m2.group(1), m2.group(2), m2.group(4), m2.group(5), m2.group(6));
        }

        Matcher m3 = NATURAL_SPANISH.matcher(line);
        if (m3.find()) {
            return buildParsedSet(userId, m3.group(2), m3.group(1), m3.group(3), m3.group(4), m3.group(5), null);
        }

        return null;
    }

    private ParsedSet buildParsedSet(String userId, String rawName, String setsStr, String repsStr,
                                     String weightStr, String unit, String notes) {
        String cleanName = rawName.trim().replaceAll("\\s+", " ");
        int sets = Integer.parseInt(setsStr);
        int reps = Integer.parseInt(repsStr);
        Double weightKg = null;
        if (weightStr != null && !weightStr.isBlank()) {
            double val = Double.parseDouble(weightStr.replace(',', '.'));
            if (unit != null && unit.toLowerCase().startsWith("lb")) {
                val = Math.round(val * 0.45359237 * 10.0) / 10.0;
            }
            weightKg = val;
        }

        var matched = exerciseRepository.findBestMatch(userId, cleanName);
        String exerciseId = matched.map(e -> e.id()).orElse(null);
        String displayName = formatCanonicalName(cleanName, matched.map(e -> e.name()).orElse(null));
        return new ParsedSet(exerciseId, displayName, sets, reps, weightKg, notes == null ? null : notes.trim());
    }

    private String formatCanonicalName(String rawName, String canonicalEnglish) {
        if (canonicalEnglish == null || canonicalEnglish.isBlank()) {
            return rawName;
        }
        if (rawName.toLowerCase().contains(canonicalEnglish.toLowerCase()) || rawName.contains("(")) {
            return rawName;
        }
        return rawName + " (" + canonicalEnglish + ")";
    }

    private List<ParsedSet> parseWithAi(String userId, String rawText) throws Exception {
        String systemPrompt = """
                Eres un parser de entrenamientos de gimnasio. Extrae los ejercicios del texto del usuario y responde SOLO con un JSON array válido.
                Cada elemento debe tener exactamente: {"exerciseName": string, "sets": int, "reps": int, "weightKg": number|null, "notes": string|null}.
                Convierte libras a kg si aparecen. No añadas texto fuera del JSON.
                """;

        String content = aiClientService.chat(userId, systemPrompt, rawText, 0.1);
        if (content.startsWith("```")) {
            content = content.replaceAll("^```(?:json)?\\s*", "").replaceAll("\\s*```$", "");
        }

        List<Map<String, Object>> parsedList = objectMapper.readValue(content, new TypeReference<>() {});
        List<ParsedSet> result = new ArrayList<>();
        for (Map<String, Object> item : parsedList) {
            String name = String.valueOf(item.getOrDefault("exerciseName", "Ejercicio")).trim();
            int sets = ((Number) item.getOrDefault("sets", 1)).intValue();
            int reps = ((Number) item.getOrDefault("reps", 1)).intValue();
            Double weightKg = item.get("weightKg") instanceof Number n ? n.doubleValue() : null;
            String notes = item.get("notes") == null ? null : String.valueOf(item.get("notes"));
            String exId = exerciseRepository.findBestMatch(userId, name).map(e -> e.id()).orElse(null);
            result.add(new ParsedSet(exId, name, sets, reps, weightKg, notes));
        }
        return result;
    }
}
