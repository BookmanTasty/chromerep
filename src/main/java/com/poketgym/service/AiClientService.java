package com.poketgym.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.poketgym.repository.AiSettingsRepository;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import org.eclipse.microprofile.config.inject.ConfigProperty;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Optional;

@ApplicationScoped
public class AiClientService {

    @ConfigProperty(name = "poketgym.ai.enabled", defaultValue = "false")
    boolean globalAiEnabled;

    @ConfigProperty(name = "poketgym.ai.api-url", defaultValue = "https://generativelanguage.googleapis.com/v1beta/openai/chat/completions")
    String globalApiUrl;

    @ConfigProperty(name = "poketgym.ai.api-key")
    Optional<String> globalApiKey;

    @ConfigProperty(name = "poketgym.ai.model", defaultValue = "gemini-2.0-flash")
    String globalModel;

    @Inject
    AiSettingsRepository aiSettingsRepository;

    @Inject
    ObjectMapper objectMapper;

    private final HttpClient httpClient = HttpClient.newBuilder()
            .connectTimeout(Duration.ofSeconds(10))
            .build();

    public record EffectiveConfig(boolean enabled, String provider, String apiUrl, String apiKey, String model) {
        public boolean isReady() {
            if (!enabled || apiUrl == null || apiUrl.isBlank()) return false;
            // Ollama local doesn't require an API key
            if ("ollama".equalsIgnoreCase(provider)) return true;
            return apiKey != null && !apiKey.isBlank();
        }
    }

    public record PublicAiConfig(
            boolean enabled,
            boolean ready,
            String provider,
            String apiUrl,
            String model,
            boolean hasApiKey
    ) {}

    public EffectiveConfig resolveConfig(String userId) {
        if (userId != null) {
            var userCfg = aiSettingsRepository.findByUserId(userId);
            if (userCfg.isPresent()) {
                var c = userCfg.get();
                return new EffectiveConfig(c.enabled(), c.provider(), c.apiUrl(), c.apiKey(), c.model());
            }
        }
        return new EffectiveConfig(
                globalAiEnabled,
                "custom",
                globalApiUrl,
                globalApiKey.orElse(""),
                globalModel
        );
    }

    public PublicAiConfig getPublicConfig(String userId) {
        EffectiveConfig cfg = resolveConfig(userId);
        return new PublicAiConfig(
                cfg.enabled(),
                cfg.isReady(),
                cfg.provider(),
                cfg.apiUrl(),
                cfg.model(),
                cfg.apiKey() != null && !cfg.apiKey().isBlank()
        );
    }

    public PublicAiConfig saveUserConfig(String userId, boolean enabled, String provider,
                                         String apiUrl, String apiKey, String model) {
        String cleanProvider = (provider == null || provider.isBlank()) ? "gemini" : provider.trim().toLowerCase();
        String cleanUrl = (apiUrl == null || apiUrl.isBlank()) ? defaultUrlFor(cleanProvider) : apiUrl.trim();
        String cleanModel = (model == null || model.isBlank()) ? defaultModelFor(cleanProvider) : model.trim();
        String cleanKey = (apiKey == null || apiKey.isBlank()) ? null : apiKey.trim();

        aiSettingsRepository.upsert(new AiSettingsRepository.AiSettings(
                userId,
                enabled,
                cleanProvider,
                cleanUrl,
                cleanKey,
                cleanModel,
                Instant.now().toString()
        ));
        return getPublicConfig(userId);
    }

    public String chat(String userId, String systemPrompt, String userPrompt, double temperature) throws Exception {
        EffectiveConfig cfg = resolveConfig(userId);
        if (!cfg.isReady()) {
            throw new IllegalStateException("IA no configurada o desactivada.");
        }

        Map<String, Object> body = Map.of(
                "model", cfg.model(),
                "temperature", temperature,
                "messages", List.of(
                        Map.of("role", "system", "content", systemPrompt),
                        Map.of("role", "user", "content", userPrompt)
                )
        );

        HttpRequest.Builder reqBuilder = HttpRequest.newBuilder()
                .uri(URI.create(cfg.apiUrl()))
                .timeout(Duration.ofSeconds(20))
                .header("Content-Type", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString(objectMapper.writeValueAsString(body)));

        if (cfg.apiKey() != null && !cfg.apiKey().isBlank()) {
            reqBuilder.header("Authorization", "Bearer " + cfg.apiKey());
        }

        HttpResponse<String> response = httpClient.send(reqBuilder.build(), HttpResponse.BodyHandlers.ofString());
        if (response.statusCode() < 200 || response.statusCode() >= 300) {
            throw new IllegalStateException("AI endpoint HTTP " + response.statusCode() + ": " + response.body());
        }

        JsonNode root = objectMapper.readTree(response.body());
        return root.path("choices").path(0).path("message").path("content").asText("").trim();
    }

    private String defaultUrlFor(String provider) {
        return switch (provider) {
            case "gemini" -> "https://generativelanguage.googleapis.com/v1beta/openai/chat/completions";
            case "openai" -> "https://api.openai.com/v1/chat/completions";
            case "groq" -> "https://api.groq.com/openai/v1/chat/completions";
            case "openrouter" -> "https://openrouter.ai/api/v1/chat/completions";
            case "ollama" -> "http://127.0.0.1:11434/v1/chat/completions";
            default -> globalApiUrl;
        };
    }

    private String defaultModelFor(String provider) {
        return switch (provider) {
            case "gemini" -> "gemini-2.0-flash";
            case "openai" -> "gpt-4o-mini";
            case "groq" -> "llama-3.3-70b-versatile";
            case "openrouter" -> "google/gemini-2.0-flash-001";
            case "ollama" -> "llama3.2";
            default -> globalModel;
        };
    }
}
