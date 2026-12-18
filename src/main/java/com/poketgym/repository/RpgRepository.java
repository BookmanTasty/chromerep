package com.poketgym.repository;

import com.poketgym.model.RpgModels.*;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import org.jdbi.v3.core.Jdbi;

import java.util.List;
import java.util.Optional;

@ApplicationScoped
public class RpgRepository {

    @Inject
    Jdbi jdbi;

    public Optional<RpgSheet> findSheet(String userId) {
        return jdbi.withHandle(h -> h.createQuery("""
                        SELECT user_id, role_ability, role_rank, int_stat, ref_stat, dex_stat, tech_stat,
                               cool_stat, will_stat, luck_stat, move_stat, body_stat, emp_stat,
                               humanity, max_humanity, eddies, bio_summary, gm_notes, updated_at
                        FROM rpg_sheets WHERE user_id = :userId
                        """)
                .bind("userId", userId)
                .map((rs, ctx) -> RpgSheet.withDerived(
                        rs.getString("user_id"),
                        rs.getString("role_ability"),
                        rs.getInt("role_rank"),
                        rs.getInt("int_stat"),
                        rs.getInt("ref_stat"),
                        rs.getInt("dex_stat"),
                        rs.getInt("tech_stat"),
                        rs.getInt("cool_stat"),
                        rs.getInt("will_stat"),
                        rs.getInt("luck_stat"),
                        rs.getInt("move_stat"),
                        rs.getInt("body_stat"),
                        rs.getInt("emp_stat"),
                        rs.getInt("humanity"),
                        rs.getInt("max_humanity"),
                        rs.getInt("eddies"),
                        rs.getString("bio_summary"),
                        rs.getString("gm_notes"),
                        rs.getString("updated_at")
                ))
                .findFirst());
    }

    public void upsertSheet(RpgSheet s) {
        jdbi.useHandle(h -> h.createUpdate("""
                        INSERT INTO rpg_sheets (
                            user_id, role_ability, role_rank, int_stat, ref_stat, dex_stat, tech_stat,
                            cool_stat, will_stat, luck_stat, move_stat, body_stat, emp_stat,
                            humanity, max_humanity, eddies, bio_summary, gm_notes, updated_at
                        ) VALUES (
                            :userId, :roleAbility, :roleRank, :intStat, :refStat, :dexStat, :techStat,
                            :coolStat, :willStat, :luckStat, :moveStat, :bodyStat, :empStat,
                            :humanity, :maxHumanity, :eddies, :bioSummary, :gmNotes, :updatedAt
                        )
                        ON CONFLICT(user_id) DO UPDATE SET
                            role_ability = excluded.role_ability,
                            role_rank = excluded.role_rank,
                            int_stat = excluded.int_stat,
                            ref_stat = excluded.ref_stat,
                            dex_stat = excluded.dex_stat,
                            tech_stat = excluded.tech_stat,
                            cool_stat = excluded.cool_stat,
                            will_stat = excluded.will_stat,
                            luck_stat = excluded.luck_stat,
                            move_stat = excluded.move_stat,
                            body_stat = excluded.body_stat,
                            emp_stat = excluded.emp_stat,
                            humanity = excluded.humanity,
                            max_humanity = excluded.max_humanity,
                            eddies = excluded.eddies,
                            bio_summary = excluded.bio_summary,
                            gm_notes = excluded.gm_notes,
                            updated_at = excluded.updated_at
                        """)
                .bind("userId", s.userId())
                .bind("roleAbility", s.roleAbility())
                .bind("roleRank", s.roleRank())
                .bind("intStat", s.intStat())
                .bind("refStat", s.refStat())
                .bind("dexStat", s.dexStat())
                .bind("techStat", s.techStat())
                .bind("coolStat", s.coolStat())
                .bind("willStat", s.willStat())
                .bind("luckStat", s.luckStat())
                .bind("moveStat", s.moveStat())
                .bind("bodyStat", s.bodyStat())
                .bind("empStat", s.empStat())
                .bind("humanity", s.humanity())
                .bind("maxHumanity", s.maxHumanity())
                .bind("eddies", s.eddies())
                .bind("bioSummary", s.bioSummary())
                .bind("gmNotes", s.gmNotes())
                .bind("updatedAt", s.updatedAt())
                .execute());
    }

    public List<CyberwareItem> listCyberware(String userId) {
        return jdbi.withHandle(h -> h.createQuery("""
                        SELECT id, user_id, name, category, slot, rarity, humanity_loss,
                               effect, lore, unlocked_by, equipped, created_at
                        FROM user_cyberware
                        WHERE user_id = :userId
                        ORDER BY equipped DESC, created_at DESC
                        """)
                .bind("userId", userId)
                .map((rs, ctx) -> new CyberwareItem(
                        rs.getString("id"),
                        rs.getString("user_id"),
                        rs.getString("name"),
                        rs.getString("category"),
                        rs.getString("slot"),
                        rs.getString("rarity"),
                        rs.getInt("humanity_loss"),
                        rs.getString("effect"),
                        rs.getString("lore"),
                        rs.getString("unlocked_by"),
                        rs.getInt("equipped") == 1,
                        rs.getString("created_at")
                ))
                .list());
    }

    public void insertCyberware(CyberwareItem c) {
        jdbi.useHandle(h -> h.createUpdate("""
                        INSERT INTO user_cyberware (
                            id, user_id, name, category, slot, rarity, humanity_loss,
                            effect, lore, unlocked_by, equipped, created_at
                        ) VALUES (
                            :id, :userId, :name, :category, :slot, :rarity, :humanityLoss,
                            :effect, :lore, :unlockedBy, :equipped, :createdAt
                        )
                        """)
                .bind("id", c.id())
                .bind("userId", c.userId())
                .bind("name", c.name())
                .bind("category", c.category())
                .bind("slot", c.slot())
                .bind("rarity", c.rarity())
                .bind("humanityLoss", c.humanityLoss())
                .bind("effect", c.effect())
                .bind("lore", c.lore())
                .bind("unlockedBy", c.unlockedBy())
                .bind("equipped", c.equipped() ? 1 : 0)
                .bind("createdAt", c.createdAt())
                .execute());
    }

    public boolean toggleCyberwareEquip(String userId, String id, boolean equipped) {
        return jdbi.withHandle(h -> h.createUpdate("""
                        UPDATE user_cyberware SET equipped = :equipped
                        WHERE id = :id AND user_id = :userId
                        """)
                .bind("equipped", equipped ? 1 : 0)
                .bind("id", id)
                .bind("userId", userId)
                .execute()) > 0;
    }

    public List<NightCityGig> listGigs(String userId) {
        return jdbi.withHandle(h -> h.createQuery("""
                        SELECT id, user_id, title, fixer, district, description, objective,
                               status, reward_xp, reward_eddies, reward_item, created_at, completed_at
                        FROM user_gigs
                        WHERE user_id = :userId
                        ORDER BY CASE WHEN status = 'ACTIVE' THEN 0 ELSE 1 END, created_at DESC
                        """)
                .bind("userId", userId)
                .map((rs, ctx) -> new NightCityGig(
                        rs.getString("id"),
                        rs.getString("user_id"),
                        rs.getString("title"),
                        rs.getString("fixer"),
                        rs.getString("district"),
                        rs.getString("description"),
                        rs.getString("objective"),
                        rs.getString("status"),
                        rs.getInt("reward_xp"),
                        rs.getInt("reward_eddies"),
                        rs.getString("reward_item"),
                        rs.getString("created_at"),
                        rs.getString("completed_at")
                ))
                .list());
    }

    public Optional<NightCityGig> findGig(String userId, String gigId) {
        return listGigs(userId).stream().filter(g -> g.id().equals(gigId)).findFirst();
    }

    public void insertGig(NightCityGig g) {
        jdbi.useHandle(h -> h.createUpdate("""
                        INSERT INTO user_gigs (
                            id, user_id, title, fixer, district, description, objective,
                            status, reward_xp, reward_eddies, reward_item, created_at, completed_at
                        ) VALUES (
                            :id, :userId, :title, :fixer, :district, :description, :objective,
                            :status, :rewardXp, :rewardEddies, :rewardItem, :createdAt, :completedAt
                        )
                        """)
                .bind("id", g.id())
                .bind("userId", g.userId())
                .bind("title", g.title())
                .bind("fixer", g.fixer())
                .bind("district", g.district())
                .bind("description", g.description())
                .bind("objective", g.objective())
                .bind("status", g.status())
                .bind("rewardXp", g.rewardXp())
                .bind("rewardEddies", g.rewardEddies())
                .bind("rewardItem", g.rewardItem())
                .bind("createdAt", g.createdAt())
                .bind("completedAt", g.completedAt())
                .execute());
    }

    public void updateGigStatus(String userId, String gigId, String status, String completedAt) {
        jdbi.useHandle(h -> h.createUpdate("""
                        UPDATE user_gigs SET status = :status, completed_at = :completedAt
                        WHERE id = :id AND user_id = :userId
                        """)
                .bind("status", status)
                .bind("completedAt", completedAt)
                .bind("id", gigId)
                .bind("userId", userId)
                .execute());
    }
}
