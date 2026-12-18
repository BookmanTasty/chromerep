package com.poketgym.service;

import com.poketgym.model.RpgModels.*;
import com.poketgym.model.User;
import com.poketgym.model.Workout;
import com.poketgym.repository.RpgRepository;
import com.poketgym.repository.UserRepository;
import com.poketgym.repository.WorkoutRepository;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

@ApplicationScoped
public class RpgService {

    @Inject
    RpgRepository rpgRepository;

    @Inject
    UserRepository userRepository;

    @Inject
    WorkoutRepository workoutRepository;

    @Inject
    CyberpunkRulesService rulesService;

    public RpgSheet ensureSheet(User user) {
        return rpgRepository.findSheet(user.id()).orElseGet(() -> {
            String now = Instant.now().toString();
            String ability = rulesService.roleAbilityFor(user.roleClass());
            RpgSheet sheet = RpgSheet.withDerived(
                    user.id(), ability, 4,
                    6, 6, 6, 5, 6, 6, 6, 6, 6, 6,
                    60, 60, 500,
                    "Edgerunner recién llegado a " + user.district() + " buscando hacerse un nombre en Night City.",
                    "Inicio de campaña en el Time of the Red (2045).",
                    now
            );
            rpgRepository.upsertSheet(sheet);

            // Starter Fashionware: Biomonitor
            rpgRepository.insertCyberware(new CyberwareItem(
                    UUID.randomUUID().toString(),
                    user.id(),
                    "Biomonitor Subdérmico",
                    "Fashionware",
                    "Antebrazo",
                    "Common",
                    0,
                    "Lectura LED en tiempo real de pulso, volumen y métricas corporales.",
                    "Equipo estándar de todo Edgerunner que entrena en serio en Night City.",
                    "Inicio de campaña",
                    true,
                    now
            ));
            return sheet;
        });
    }

    public RpgBundle getBundle(User user) {
        RpgSheet sheet = ensureSheet(user);
        List<CyberwareItem> cyberware = rpgRepository.listCyberware(user.id());
        List<NightCityGig> gigs = rpgRepository.listGigs(user.id());
        return new RpgBundle(sheet, cyberware, gigs);
    }

    public RpgSheet updateSheet(User user, UpdateSheetRequest req) {
        RpgSheet cur = ensureSheet(user);
        int emp = clampStat(req.empStat() != null ? req.empStat() : cur.empStat());
        int maxHum = emp * 10;
        int hum = req.humanity() != null ? Math.max(0, Math.min(maxHum, req.humanity())) : Math.min(cur.humanity(), maxHum);
        int eddies = req.eddiesDelta() != null
                ? Math.max(0, cur.eddies() + req.eddiesDelta())
                : (req.eddies() != null ? Math.max(0, req.eddies()) : cur.eddies());

        RpgSheet updated = RpgSheet.withDerived(
                user.id(),
                req.roleAbility() != null && !req.roleAbility().isBlank() ? req.roleAbility().trim() : cur.roleAbility(),
                req.roleRank() != null ? Math.max(1, Math.min(10, req.roleRank())) : cur.roleRank(),
                clampStat(req.intStat() != null ? req.intStat() : cur.intStat()),
                clampStat(req.refStat() != null ? req.refStat() : cur.refStat()),
                clampStat(req.dexStat() != null ? req.dexStat() : cur.dexStat()),
                clampStat(req.techStat() != null ? req.techStat() : cur.techStat()),
                clampStat(req.coolStat() != null ? req.coolStat() : cur.coolStat()),
                clampStat(req.willStat() != null ? req.willStat() : cur.willStat()),
                clampStat(req.luckStat() != null ? req.luckStat() : cur.luckStat()),
                clampStat(req.moveStat() != null ? req.moveStat() : cur.moveStat()),
                clampStat(req.bodyStat() != null ? req.bodyStat() : cur.bodyStat()),
                emp,
                hum,
                maxHum,
                eddies,
                req.bioSummary() != null ? req.bioSummary().trim() : cur.bioSummary(),
                req.gmNotes() != null ? req.gmNotes().trim() : cur.gmNotes(),
                Instant.now().toString()
        );
        rpgRepository.upsertSheet(updated);
        return updated;
    }

    public void onWorkoutCompleted(User user, Workout workout) {
        RpgSheet cur = ensureSheet(user);
        int totalWorkouts = workoutRepository.countByUser(user.id());
        int eddiesEarned = 80 + (int) Math.min(350, Math.round(workout.totalVolumeKg() / 40.0));

        // Subtle organic progression tied to real gym effort
        int nextBody = cur.bodyStat();
        int nextWill = cur.willStat();
        int nextCool = cur.coolStat();
        if (workout.totalVolumeKg() >= 4000 && nextBody < 10) {
            nextBody = Math.min(10, nextBody + 1);
        }
        if (totalWorkouts % 5 == 0 && nextWill < 10) {
            nextWill = Math.min(10, nextWill + 1);
        }
        if (user.streetCred() >= 3 && nextCool < 10) {
            nextCool = Math.min(10, Math.max(nextCool, 5 + (user.streetCred() / 2)));
        }

        RpgSheet updated = RpgSheet.withDerived(
                user.id(), cur.roleAbility(), cur.roleRank(),
                cur.intStat(), cur.refStat(), cur.dexStat(), cur.techStat(), nextCool,
                nextWill, cur.luckStat(), cur.moveStat(), nextBody, cur.empStat(),
                cur.humanity(), cur.maxHumanity(), cur.eddies() + eddiesEarned,
                cur.bioSummary(), cur.gmNotes(), Instant.now().toString()
        );
        rpgRepository.upsertSheet(updated);
    }

    public CyberwareItem grantCyberware(User user, GrantCyberwareRequest req) {
        if (req.name() == null || req.name().isBlank()) {
            throw new IllegalArgumentException("El nombre del cyberware es obligatorio.");
        }
        RpgSheet cur = ensureSheet(user);
        int hl = req.humanityLoss() != null ? Math.max(0, req.humanityLoss()) : 0;

        CyberwareItem item = new CyberwareItem(
                UUID.randomUUID().toString(),
                user.id(),
                req.name().trim(),
                defaultOr(req.category(), "Neuralware"),
                defaultOr(req.slot(), "General"),
                defaultOr(req.rarity(), "Rare"),
                hl,
                defaultOr(req.effect(), "Mejora táctica en Night City."),
                defaultOr(req.lore(), "Instalado en una clínica clandestina de " + user.district() + "."),
                defaultOr(req.unlockedBy(), "Game Master"),
                req.equipped() == null || req.equipped(),
                Instant.now().toString()
        );
        rpgRepository.insertCyberware(item);

        if (hl > 0 && item.equipped()) {
            int nextHum = Math.max(0, cur.humanity() - hl);
            RpgSheet updated = RpgSheet.withDerived(
                    user.id(), cur.roleAbility(), cur.roleRank(),
                    cur.intStat(), cur.refStat(), cur.dexStat(), cur.techStat(), cur.coolStat(),
                    cur.willStat(), cur.luckStat(), cur.moveStat(), cur.bodyStat(), cur.empStat(),
                    nextHum, cur.maxHumanity(), cur.eddies(),
                    cur.bioSummary(), cur.gmNotes(), Instant.now().toString()
            );
            rpgRepository.upsertSheet(updated);
        }
        return item;
    }

    public boolean toggleCyberwareEquip(String userId, String cyberwareId, boolean equipped) {
        return rpgRepository.toggleCyberwareEquip(userId, cyberwareId, equipped);
    }

    public NightCityGig createGig(User user, CreateGigRequest req) {
        if (req.title() == null || req.title().isBlank() || req.objective() == null || req.objective().isBlank()) {
            throw new IllegalArgumentException("Título y objetivo del Gig son obligatorios.");
        }
        NightCityGig gig = new NightCityGig(
                UUID.randomUUID().toString(),
                user.id(),
                req.title().trim(),
                defaultOr(req.fixer(), "Wakako Okada"),
                defaultOr(req.district(), user.district()),
                defaultOr(req.description(), "Contrato activo en las calles de Night City."),
                req.objective().trim(),
                "ACTIVE",
                req.rewardXp() != null ? Math.max(20, req.rewardXp()) : 150,
                req.rewardEddies() != null ? Math.max(0, req.rewardEddies()) : 300,
                req.rewardItem(),
                Instant.now().toString(),
                null
        );
        rpgRepository.insertGig(gig);
        return gig;
    }

    public NightCityGig updateGigStatus(User user, String gigId, String status) {
        NightCityGig gig = rpgRepository.findGig(user.id(), gigId)
                .orElseThrow(() -> new IllegalArgumentException("Gig no encontrado."));
        String cleanStatus = status == null ? "COMPLETED" : status.trim().toUpperCase();
        String completedAt = "COMPLETED".equals(cleanStatus) ? Instant.now().toString() : null;

        boolean newlyCompleted = !"COMPLETED".equals(gig.status()) && "COMPLETED".equals(cleanStatus);
        rpgRepository.updateGigStatus(user.id(), gigId, cleanStatus, completedAt);

        if (newlyCompleted) {
            userRepository.addXpAndRecalcCred(user.id(), gig.rewardXp());
            RpgSheet cur = ensureSheet(user);
            RpgSheet updated = RpgSheet.withDerived(
                    user.id(), cur.roleAbility(), cur.roleRank(),
                    cur.intStat(), cur.refStat(), cur.dexStat(), cur.techStat(), cur.coolStat(),
                    cur.willStat(), cur.luckStat(), cur.moveStat(), cur.bodyStat(), cur.empStat(),
                    cur.humanity(), cur.maxHumanity(), cur.eddies() + gig.rewardEddies(),
                    cur.bioSummary(), cur.gmNotes(), Instant.now().toString()
            );
            rpgRepository.upsertSheet(updated);
        }

        return rpgRepository.findGig(user.id(), gigId).orElse(gig);
    }

    private int clampStat(int val) {
        return Math.max(1, Math.min(12, val));
    }

    private String defaultOr(String v, String fallback) {
        return (v == null || v.isBlank()) ? fallback : v.trim();
    }

    public record UpdateSheetRequest(
            String roleAbility,
            Integer roleRank,
            Integer intStat,
            Integer refStat,
            Integer dexStat,
            Integer techStat,
            Integer coolStat,
            Integer willStat,
            Integer luckStat,
            Integer moveStat,
            Integer bodyStat,
            Integer empStat,
            Integer humanity,
            Integer eddies,
            Integer eddiesDelta,
            String bioSummary,
            String gmNotes
    ) {}

    public record GrantCyberwareRequest(
            String name,
            String category,
            String slot,
            String rarity,
            Integer humanityLoss,
            String effect,
            String lore,
            String unlockedBy,
            Boolean equipped
    ) {}

    public record CreateGigRequest(
            String title,
            String fixer,
            String district,
            String description,
            String objective,
            Integer rewardXp,
            Integer rewardEddies,
            String rewardItem
    ) {}
}
