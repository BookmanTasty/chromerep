package com.poketgym.repository;

import com.poketgym.model.RpgModels.AvatarProfile;
import com.poketgym.model.RpgModels.AvatarPrompt;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import org.jdbi.v3.core.Jdbi;

import java.util.List;
import java.util.Optional;

@ApplicationScoped
public class AvatarRepository {

    @Inject
    Jdbi jdbi;

    public Optional<AvatarProfile> findProfile(String userId) {
        return jdbi.withHandle(h -> h.createQuery("""
                        SELECT user_id, gender_presentation, build_description, hair, eyes,
                               clothing_style, cyberware_visuals, visual_style, background_scene,
                               extra_traits, updated_at
                        FROM avatar_profiles WHERE user_id = :userId
                        """)
                .bind("userId", userId)
                .map((rs, ctx) -> new AvatarProfile(
                        rs.getString("user_id"),
                        rs.getString("gender_presentation"),
                        rs.getString("build_description"),
                        rs.getString("hair"),
                        rs.getString("eyes"),
                        rs.getString("clothing_style"),
                        rs.getString("cyberware_visuals"),
                        rs.getString("visual_style"),
                        rs.getString("background_scene"),
                        rs.getString("extra_traits"),
                        rs.getString("updated_at")
                ))
                .findFirst());
    }

    public void upsertProfile(AvatarProfile p) {
        jdbi.useHandle(h -> h.createUpdate("""
                        INSERT INTO avatar_profiles (
                            user_id, gender_presentation, build_description, hair, eyes,
                            clothing_style, cyberware_visuals, visual_style, background_scene,
                            extra_traits, updated_at
                        ) VALUES (
                            :userId, :genderPresentation, :buildDescription, :hair, :eyes,
                            :clothingStyle, :cyberwareVisuals, :visualStyle, :backgroundScene,
                            :extraTraits, :updatedAt
                        )
                        ON CONFLICT(user_id) DO UPDATE SET
                            gender_presentation = excluded.gender_presentation,
                            build_description = excluded.build_description,
                            hair = excluded.hair,
                            eyes = excluded.eyes,
                            clothing_style = excluded.clothing_style,
                            cyberware_visuals = excluded.cyberware_visuals,
                            visual_style = excluded.visual_style,
                            background_scene = excluded.background_scene,
                            extra_traits = excluded.extra_traits,
                            updated_at = excluded.updated_at
                        """)
                .bind("userId", p.userId())
                .bind("genderPresentation", p.genderPresentation())
                .bind("buildDescription", p.buildDescription())
                .bind("hair", p.hair())
                .bind("eyes", p.eyes())
                .bind("clothingStyle", p.clothingStyle())
                .bind("cyberwareVisuals", p.cyberwareVisuals())
                .bind("visualStyle", p.visualStyle())
                .bind("backgroundScene", p.backgroundScene())
                .bind("extraTraits", p.extraTraits())
                .bind("updatedAt", p.updatedAt())
                .execute());
    }

    public List<AvatarPrompt> listPrompts(String userId, int limit) {
        return jdbi.withHandle(h -> h.createQuery("""
                        SELECT id, user_id, title, prompt_text, negative_prompt, style_preset, created_by, created_at
                        FROM avatar_prompts
                        WHERE user_id = :userId
                        ORDER BY created_at DESC
                        LIMIT :limit
                        """)
                .bind("userId", userId)
                .bind("limit", Math.min(Math.max(limit, 1), 50))
                .map((rs, ctx) -> new AvatarPrompt(
                        rs.getString("id"),
                        rs.getString("user_id"),
                        rs.getString("title"),
                        rs.getString("prompt_text"),
                        rs.getString("negative_prompt"),
                        rs.getString("style_preset"),
                        rs.getString("created_by"),
                        rs.getString("created_at")
                ))
                .list());
    }

    public void insertPrompt(AvatarPrompt p) {
        jdbi.useHandle(h -> h.createUpdate("""
                        INSERT INTO avatar_prompts (
                            id, user_id, title, prompt_text, negative_prompt, style_preset, created_by, created_at
                        ) VALUES (
                            :id, :userId, :title, :promptText, :negativePrompt, :stylePreset, :createdBy, :createdAt
                        )
                        """)
                .bind("id", p.id())
                .bind("userId", p.userId())
                .bind("title", p.title())
                .bind("promptText", p.promptText())
                .bind("negativePrompt", p.negativePrompt())
                .bind("stylePreset", p.stylePreset())
                .bind("createdBy", p.createdBy())
                .bind("createdAt", p.createdAt())
                .execute());
    }

    public boolean deletePrompt(String userId, String promptId) {
        return jdbi.withHandle(h -> h.createUpdate("DELETE FROM avatar_prompts WHERE id = :id AND user_id = :userId")
                .bind("id", promptId)
                .bind("userId", userId)
                .execute()) > 0;
    }
}
