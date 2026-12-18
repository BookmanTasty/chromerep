package com.poketgym.service;

import com.poketgym.model.BodyMeasurement;
import com.poketgym.model.RpgModels.*;
import com.poketgym.model.User;
import com.poketgym.repository.AvatarRepository;
import com.poketgym.repository.MeasurementRepository;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;

@ApplicationScoped
public class AvatarService {

    private static final String DEFAULT_VISUAL_STYLE =
            "Cyberpunk RED 2045 illustration, high-contrast anime cel-shaded with crisp ink lines, crimson red and electric cyan neon rim lighting, rain-slicked Night City atmosphere, 8k detailed character portrait";

    private static final String DEFAULT_NEGATIVE_PROMPT =
            "blurry, lowres, deformed hands, extra limbs, cartoon childish, watermark, text overlay, bright daylight";

    @Inject
    AvatarRepository avatarRepository;

    @Inject
    MeasurementRepository measurementRepository;

    @Inject
    RpgService rpgService;

    public AvatarProfile ensureProfile(User user) {
        return avatarRepository.findProfile(user.id()).orElseGet(() -> {
            AvatarProfile profile = new AvatarProfile(
                    user.id(),
                    "Edgerunner",
                    "Athletic street-trained physique",
                    "Short undercut with subtle neon highlights",
                    "Sharp focused eyes with faint cyberoptic glow",
                    "Tactical synth-leather jacket with red collar lining and utility straps",
                    "Subdermal forearm biomonitor glowing cyan",
                    DEFAULT_VISUAL_STYLE,
                    "Rainy neon alley in " + user.district() + ", Night City 2045",
                    "Confident battle-ready posture",
                    Instant.now().toString()
            );
            avatarRepository.upsertProfile(profile);
            return profile;
        });
    }

    public AvatarBundle getBundle(User user) {
        AvatarProfile profile = ensureProfile(user);
        List<AvatarPrompt> prompts = avatarRepository.listPrompts(user.id(), 20);
        return new AvatarBundle(profile, prompts);
    }

    public AvatarProfile updateProfile(User user, UpdateAvatarProfileRequest req) {
        AvatarProfile cur = ensureProfile(user);
        AvatarProfile updated = new AvatarProfile(
                user.id(),
                pick(req.genderPresentation(), cur.genderPresentation()),
                pick(req.buildDescription(), cur.buildDescription()),
                pick(req.hair(), cur.hair()),
                pick(req.eyes(), cur.eyes()),
                pick(req.clothingStyle(), cur.clothingStyle()),
                pick(req.cyberwareVisuals(), cur.cyberwareVisuals()),
                pick(req.visualStyle(), cur.visualStyle()),
                pick(req.backgroundScene(), cur.backgroundScene()),
                pick(req.extraTraits(), cur.extraTraits()),
                Instant.now().toString()
        );
        avatarRepository.upsertProfile(updated);
        return updated;
    }

    public AvatarPrompt generateAndSavePrompt(User user, GeneratePromptRequest req, String createdBy) {
        AvatarProfile profile = ensureProfile(user);
        RpgBundle rpg = rpgService.getBundle(user);
        List<BodyMeasurement> measList = measurementRepository.findByUser(user.id(), 1);
        BodyMeasurement latestBio = measList.isEmpty() ? null : measList.get(0);

        String promptText;
        if (req.customPromptText() != null && !req.customPromptText().isBlank()) {
            promptText = req.customPromptText().trim();
        } else {
            promptText = composeStructuredPrompt(user, profile, rpg, latestBio, req.sceneOverride(), req.styleOverride());
        }

        String title = (req.title() != null && !req.title().isBlank())
                ? req.title().trim()
                : String.format("%s · %s (Cred Lv.%d)", user.handle(), user.roleClass(), user.streetCred());

        String stylePreset = (req.styleOverride() != null && !req.styleOverride().isBlank())
                ? req.styleOverride().trim()
                : profile.visualStyle();

        String negative = (req.negativePrompt() != null && !req.negativePrompt().isBlank())
                ? req.negativePrompt().trim()
                : DEFAULT_NEGATIVE_PROMPT;

        AvatarPrompt saved = new AvatarPrompt(
                UUID.randomUUID().toString(),
                user.id(),
                title,
                promptText,
                negative,
                stylePreset,
                createdBy == null ? "agent" : createdBy,
                Instant.now().toString()
        );
        avatarRepository.insertPrompt(saved);
        return saved;
    }

    public boolean deletePrompt(String userId, String promptId) {
        return avatarRepository.deletePrompt(userId, promptId);
    }

    private String composeStructuredPrompt(User user, AvatarProfile profile, RpgBundle rpg,
                                           BodyMeasurement bio, String sceneOverride, String styleOverride) {
        List<String> parts = new ArrayList<>();
        parts.add(String.format("Character portrait of %s, a Cyberpunk RED %s (%s) with Street Cred Level %d",
                user.handle(), user.roleClass(), profile.genderPresentation(), user.streetCred()));

        // Reflect real physique & RPG BODY stat
        StringBuilder build = new StringBuilder();
        if (profile.buildDescription() != null && !profile.buildDescription().isBlank()) {
            build.append(profile.buildDescription());
        }
        if (bio != null && bio.heightCm() != null) {
            build.append(String.format(", %.0fcm tall", bio.heightCm()));
        }
        if (rpg.sheet().bodyStat() >= 8) {
            build.append(", visibly powerful muscular build reflecting high BODY stat");
        } else if (rpg.sheet().moveStat() >= 8) {
            build.append(", lean agile runner build");
        }
        if (!build.isEmpty()) parts.add(build.toString());

        if (notBlank(profile.hair())) parts.add("hair: " + profile.hair());
        if (notBlank(profile.eyes())) parts.add("eyes: " + profile.eyes());
        if (notBlank(profile.clothingStyle())) parts.add("wearing " + profile.clothingStyle());

        String equippedChrome = rpg.cyberware().stream()
                .filter(CyberwareItem::equipped)
                .map(CyberwareItem::name)
                .collect(Collectors.joining(", "));
        if (!equippedChrome.isBlank()) {
            boolean dupBiomonitor = equippedChrome.toLowerCase().contains("biomonitor")
                    && notBlank(profile.cyberwareVisuals())
                    && profile.cyberwareVisuals().toLowerCase().contains("biomonitor");
            String extraVisual = (!dupBiomonitor && notBlank(profile.cyberwareVisuals()))
                    ? ", " + profile.cyberwareVisuals()
                    : "";
            parts.add("visible cyberware implants: " + equippedChrome + extraVisual);
        } else if (notBlank(profile.cyberwareVisuals())) {
            parts.add("visible cyberware: " + profile.cyberwareVisuals());
        }

        if (notBlank(profile.extraTraits())) parts.add(profile.extraTraits());

        String scene = notBlank(sceneOverride) ? sceneOverride.trim() : profile.backgroundScene();
        if (notBlank(scene)) parts.add("setting: " + scene);

        String style = notBlank(styleOverride) ? styleOverride.trim() : profile.visualStyle();
        if (notBlank(style)) parts.add("art style: " + style);

        parts.add("Optional likeness guidance (ONLY if the user explicitly authorized using a reference photo uploaded now or from their chat history): blend and preserve the user's real facial likeness, expression, and natural features seamlessly into this Cyberpunk RED 2045 Edgerunner character");

        return String.join(". ", parts) + ".";
    }

    private boolean notBlank(String s) {
        return s != null && !s.isBlank();
    }

    private String pick(String incoming, String fallback) {
        return (incoming == null || incoming.isBlank()) ? fallback : incoming.trim();
    }

    public record UpdateAvatarProfileRequest(
            String genderPresentation,
            String buildDescription,
            String hair,
            String eyes,
            String clothingStyle,
            String cyberwareVisuals,
            String visualStyle,
            String backgroundScene,
            String extraTraits
    ) {}

    public record GeneratePromptRequest(
            String title,
            String sceneOverride,
            String styleOverride,
            String customPromptText,
            String negativePrompt
    ) {}
}
