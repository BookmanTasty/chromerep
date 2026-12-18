package com.poketgym.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.poketgym.model.BodyMeasurement;
import com.poketgym.model.User;
import com.poketgym.model.Workout;
import com.poketgym.repository.KycRepository;
import com.poketgym.repository.MeasurementRepository;
import com.poketgym.repository.WorkoutRepository;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import org.jboss.logging.Logger;

import java.util.List;
import java.util.stream.Collectors;

@ApplicationScoped
public class NightCityStoryService {

    private static final Logger LOG = Logger.getLogger(NightCityStoryService.class);

    private static final String[] CHAPTER_TITLES = {
            "Ecos en la Lluvia Ácida",
            "Hierro Bajo el Neón Rojo",
            "Contrato en la Zona de Combate",
            "Sobrecarga de Cromo y Músculo",
            "Fantasmas de la Red Local",
            "Sangre Fría en el Megabloque",
            "Pulso de Acero en Night City",
            "Ascenso del Edgerunner"
    };

    private static final String[] DISTRICT_LORE = {
            "Entre los callejones húmedos de %s, los carteles holográficos parpadean mientras calibras tu biomonitor.",
            "En un sótano clandestino de %s, el olor a ozono y hierro viejo marca el inicio de otro gig.",
            "Con la lluvia roja cayendo sobre %s, la única ventaja real que no puede hackearse es tu propio cuerpo.",
            "Las sirenas de Trauma Team cruzan el cielo de %s, pero aquí abajo solo cuenta cada repetición."
    };

    @Inject
    AiClientService aiClientService;

    @Inject
    WorkoutRepository workoutRepository;

    @Inject
    MeasurementRepository measurementRepository;

    @Inject
    KycRepository kycRepository;

    @Inject
    ObjectMapper objectMapper;

    public record StoryChapter(int chapterNumber, String storyTitle, String narrative, int xpEarned) {}

    public StoryChapter generateChapter(User user, int nextChapterNumber, String district,
                                        List<Workout.WorkoutSet> sets, double totalVolumeKg) {
        String activeDistrict = (district == null || district.isBlank()) ? user.district() : district;
        int totalSets = sets.stream().mapToInt(Workout.WorkoutSet::sets).sum();
        int xp = Math.max(40, Math.min(400, (totalSets * 12) + (int) Math.round(totalVolumeKg / 120.0)));

        // Try dynamic AI narrative with continuity if user has AI configured
        if (aiClientService.resolveConfig(user.id()).isReady()) {
            try {
                StoryChapter aiChapter = generateWithAi(user, nextChapterNumber, activeDistrict, sets, totalVolumeKg, xp);
                if (aiChapter != null) {
                    return aiChapter;
                }
            } catch (Exception e) {
                LOG.warnf(e, "AI Night City Story failed, falling back to local narrative.");
            }
        }

        return generateLocally(user, nextChapterNumber, activeDistrict, sets, totalVolumeKg, xp);
    }

    private StoryChapter generateWithAi(User user, int chapterNum, String district,
                                        List<Workout.WorkoutSet> sets, double totalVolumeKg, int xp) throws Exception {
        List<Workout> recent = workoutRepository.findByUser(user.id(), 3);
        String previousContext = recent.isEmpty()
                ? "Es el primer capítulo de su historia."
                : recent.stream()
                .map(w -> w.storyTitle() + ": " + w.storyNarrative())
                .collect(Collectors.joining("\n"));

        List<BodyMeasurement> meas = measurementRepository.findByUser(user.id(), 1);
        String bioContext = meas.isEmpty() ? "Sin escaneo corporal reciente."
                : String.format("Peso: %s kg, IMC: %s, Abdomen: %s cm.",
                meas.get(0).weightKg(), meas.get(0).bmi(), meas.get(0).abdomenCm());

        String goal = kycRepository.findByUserId(user.id())
                .map(k -> k.fitnessGoal() != null ? k.fitnessGoal() : "Sobrevivir y hacerse más fuerte")
                .orElse("Sobrevivir y hacerse más fuerte");

        String exercisesSummary = sets.stream()
                .map(s -> s.exerciseName() + " " + s.sets() + "x" + s.reps()
                        + (s.weightKg() != null ? " @ " + formatKg(s.weightKg()) + "kg" : ""))
                .collect(Collectors.joining(", "));

        String systemPrompt = """
                Eres el Game Master de Cyberpunk RED narrando la historia personal de un Edgerunner en Night City (año 2045).
                Cada entrenamiento real del usuario avanza la trama de su vida en Night City.
                Responde SOLO con un JSON válido con dos campos:
                {"title": "CAP.XX // Título corto evocador", "narrative": "Narrativa inmersiva en español (3-4 frases) que continúa la historia previa, integra sus ejercicios de hoy y cierra con un gancho o próximo gig para motivar el siguiente entreno."}
                """;

        String userPrompt = String.format("""
                Edgerunner: %s | Rol: %s | Street Cred: Lv.%d | Distrito actual: %s | Objetivo: %s
                Capítulo actual: %02d
                Biomonitor: %s
                Entrenamiento de hoy: %s (Volumen total: %.0f kg, +%d XP)
                Capítulos anteriores:
                %s
                """, user.handle(), user.roleClass(), user.streetCred(), district, goal,
                chapterNum, bioContext, exercisesSummary, totalVolumeKg, xp, previousContext);

        String content = aiClientService.chat(user.id(), systemPrompt, userPrompt, 0.85);
        if (content.startsWith("```")) {
            content = content.replaceAll("^```(?:json)?\\s*", "").replaceAll("\\s*```$", "");
        }

        JsonNode node = objectMapper.readTree(content);
        String title = node.path("title").asText("").trim();
        String narrative = node.path("narrative").asText("").trim();
        if (title.isBlank() || narrative.isBlank()) return null;

        return new StoryChapter(chapterNum, title, narrative, xp);
    }

    private StoryChapter generateLocally(User user, int nextChapterNumber, String activeDistrict,
                                         List<Workout.WorkoutSet> sets, double totalVolumeKg, int xp) {
        String baseTitle = CHAPTER_TITLES[(nextChapterNumber - 1) % CHAPTER_TITLES.length];
        String storyTitle = String.format("CAP.%02d // %s", nextChapterNumber, baseTitle);

        String opening = String.format(
                DISTRICT_LORE[(nextChapterNumber - 1) % DISTRICT_LORE.length],
                activeDistrict
        );

        int totalSets = sets.stream().mapToInt(Workout.WorkoutSet::sets).sum();
        int totalReps = sets.stream().mapToInt(s -> s.sets() * s.reps()).sum();
        String highlights = sets.stream()
                .limit(3)
                .map(s -> s.exerciseName() + " (" + s.sets() + "x" + s.reps()
                        + (s.weightKg() != null ? " @ " + formatKg(s.weightKg()) + "kg" : "") + ")")
                .collect(Collectors.joining(", "));

        String closing;
        if (totalVolumeKg >= 4000) {
            closing = String.format(
                    "Los fixers de %s ya murmuran el nombre de %s (%s). Mover %.0f kg en una sola sesión deja claro que estás listo para las grandes ligas.",
                    activeDistrict, user.handle(), user.roleClass(), totalVolumeKg
            );
        } else if (totalSets >= 10) {
            closing = String.format(
                    "%s cierra el gig con %d series y %d repeticiones totales. Tu reputación en las calles sube +%d XP.",
                    user.handle(), totalSets, totalReps, xp
            );
        } else {
            closing = String.format(
                    "Sesión táctica completada por %s (%s): mantenimiento preciso de chasis y +%d XP directo al Street Cred.",
                    user.handle(), user.roleClass(), xp
            );
        }

        String narrative = opening + " Hoy el protocolo incluyó " + highlights + ". " + closing;
        return new StoryChapter(nextChapterNumber, storyTitle, narrative, xp);
    }

    private String formatKg(double kg) {
        return kg == Math.floor(kg) ? String.valueOf((int) kg) : String.valueOf(kg);
    }
}
