package com.poketgym.model;

import java.util.List;

public final class RpgModels {

    private RpgModels() {}

    public record RpgSheet(
            String userId,
            String roleAbility,
            int roleRank,
            int intStat,
            int refStat,
            int dexStat,
            int techStat,
            int coolStat,
            int willStat,
            int luckStat,
            int moveStat,
            int bodyStat,
            int empStat,
            int humanity,
            int maxHumanity,
            int eddies,
            String bioSummary,
            String gmNotes,
            String updatedAt,
            // Derived official Cyberpunk RED stats
            int maxHp,
            int seriouslyWoundedThreshold,
            int deathSave,
            int effectiveEmp
    ) {
        public static RpgSheet withDerived(
                String userId, String roleAbility, int roleRank,
                int intStat, int refStat, int dexStat, int techStat, int coolStat,
                int willStat, int luckStat, int moveStat, int bodyStat, int empStat,
                int humanity, int maxHumanity, int eddies,
                String bioSummary, String gmNotes, String updatedAt
        ) {
            int avgBodyWill = (int) Math.ceil((bodyStat + willStat) / 2.0);
            int maxHp = 10 + (5 * avgBodyWill);
            int seriouslyWounded = (int) Math.ceil(maxHp / 2.0);
            int deathSave = bodyStat;
            int effectiveEmp = Math.max(0, humanity / 10);
            return new RpgSheet(
                    userId, roleAbility, roleRank,
                    intStat, refStat, dexStat, techStat, coolStat,
                    willStat, luckStat, moveStat, bodyStat, empStat,
                    humanity, maxHumanity, eddies, bioSummary, gmNotes, updatedAt,
                    maxHp, seriouslyWounded, deathSave, effectiveEmp
            );
        }
    }

    public record CyberwareItem(
            String id,
            String userId,
            String name,
            String category,
            String slot,
            String rarity,
            int humanityLoss,
            String effect,
            String lore,
            String unlockedBy,
            boolean equipped,
            String createdAt
    ) {}

    public record NightCityGig(
            String id,
            String userId,
            String title,
            String fixer,
            String district,
            String description,
            String objective,
            String status,
            int rewardXp,
            int rewardEddies,
            String rewardItem,
            String createdAt,
            String completedAt
    ) {}

    public record RpgBundle(
            RpgSheet sheet,
            List<CyberwareItem> cyberware,
            List<NightCityGig> gigs
    ) {}

    public record AvatarProfile(
            String userId,
            String genderPresentation,
            String buildDescription,
            String hair,
            String eyes,
            String clothingStyle,
            String cyberwareVisuals,
            String visualStyle,
            String backgroundScene,
            String extraTraits,
            String updatedAt
    ) {}

    public record AvatarPrompt(
            String id,
            String userId,
            String title,
            String promptText,
            String negativePrompt,
            String stylePreset,
            String createdBy,
            String createdAt
    ) {}

    public record AvatarBundle(
            AvatarProfile profile,
            List<AvatarPrompt> prompts
    ) {}

    public record McpApiKeyView(
            String id,
            String label,
            String keyPrefix,
            String lastUsedAt,
            String createdAt
    ) {}

    public record CreatedMcpKey(
            McpApiKeyView key,
            String rawApiKey
    ) {}
}
