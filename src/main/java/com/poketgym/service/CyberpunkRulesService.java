package com.poketgym.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.annotation.PostConstruct;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;

import java.io.InputStream;
import java.util.Map;

@ApplicationScoped
public class CyberpunkRulesService {

    private static final Map<String, String> ROLE_ABILITIES = Map.of(
            "Solo", "Combat Awareness",
            "Netrunner", "Interface",
            "Tech", "Maker",
            "Medtech", "Medicine",
            "Rockerboy", "Charismatic Impact",
            "Media", "Credibility",
            "Exec", "Teamwork",
            "Lawman", "Backup",
            "Fixer", "Operator",
            "Nomad", "Moto"
    );

    @Inject
    ObjectMapper objectMapper;

    private JsonNode rulesRoot;

    @PostConstruct
    void load() {
        try (InputStream is = getClass().getClassLoader().getResourceAsStream("db/cyberpunk_red_rules.json")) {
            if (is != null) {
                rulesRoot = objectMapper.readTree(is);
            }
        } catch (Exception e) {
            throw new RuntimeException("Failed to load cyberpunk_red_rules.json", e);
        }
    }

    public String roleAbilityFor(String roleClass) {
        if (roleClass == null) return "Combat Awareness";
        return ROLE_ABILITIES.getOrDefault(roleClass.trim(), "Combat Awareness");
    }

    public JsonNode getRulesSection(String section) {
        if (rulesRoot == null) return objectMapper.createObjectNode();
        if (section == null || section.isBlank() || "all".equalsIgnoreCase(section)) {
            return rulesRoot;
        }
        return switch (section.trim().toLowerCase()) {
            case "roles" -> rulesRoot.path("roles");
            case "stats" -> rulesRoot.path("stats");
            case "cyberware" -> rulesRoot.path("cyberwareCategories");
            case "districts" -> rulesRoot.path("districts");
            default -> rulesRoot;
        };
    }
}
