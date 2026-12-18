package com.poketgym.service;

import com.poketgym.model.RpgModels.CreatedMcpKey;
import com.poketgym.model.RpgModels.McpApiKeyView;
import com.poketgym.model.User;
import com.poketgym.repository.McpApiKeyRepository;
import com.poketgym.repository.UserRepository;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.time.Instant;
import java.util.Base64;
import java.util.HexFormat;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

@ApplicationScoped
public class McpKeyService {

    private static final SecureRandom RANDOM = new SecureRandom();
    private final Map<String, String> connectionUserBindings = new ConcurrentHashMap<>();

    @Inject
    McpApiKeyRepository keyRepository;

    @Inject
    UserRepository userRepository;

    public CreatedMcpKey createKey(String userId, String label) {
        byte[] bytes = new byte[28];
        RANDOM.nextBytes(bytes);
        String raw = "pgym_" + Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
        String prefix = raw.substring(0, 12) + "...";
        String hash = sha256Hex(raw);
        String id = UUID.randomUUID().toString();
        String now = Instant.now().toString();
        String cleanLabel = (label == null || label.isBlank()) ? "Agente MCP" : label.trim();

        keyRepository.insert(id, userId, cleanLabel, hash, prefix, now);
        return new CreatedMcpKey(new McpApiKeyView(id, cleanLabel, prefix, null, now), raw);
    }

    public List<McpApiKeyView> listKeys(String userId) {
        return keyRepository.listByUser(userId);
    }

    public boolean revokeKey(String userId, String keyId) {
        return keyRepository.delete(userId, keyId);
    }

    public Optional<User> resolveByApiKey(String rawKey) {
        if (rawKey == null || rawKey.isBlank()) return Optional.empty();
        String cleaned = rawKey.trim();
        if (cleaned.startsWith("Bearer ")) {
            cleaned = cleaned.substring(7).trim();
        }
        return keyRepository.findUserIdByHashAndTouch(sha256Hex(cleaned))
                .flatMap(userRepository::findById);
    }

    public void bindConnection(String connectionId, String userId) {
        if (connectionId != null && !connectionId.isBlank() && userId != null) {
            connectionUserBindings.put(connectionId, userId);
        }
    }

    public Optional<User> resolveForConnection(String connectionId, String optionalApiKey) {
        if (optionalApiKey != null && !optionalApiKey.isBlank()) {
            Optional<User> byKey = resolveByApiKey(optionalApiKey);
            if (byKey.isPresent()) {
                if (connectionId != null) {
                    connectionUserBindings.put(connectionId, byKey.get().id());
                }
                return byKey;
            }
        }
        if (connectionId != null) {
            String boundUserId = connectionUserBindings.get(connectionId);
            if (boundUserId != null) {
                return userRepository.findById(boundUserId);
            }
        }
        return Optional.empty();
    }

    private String sha256Hex(String input) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            return HexFormat.of().formatHex(digest.digest(input.getBytes(StandardCharsets.UTF_8)));
        } catch (Exception e) {
            throw new RuntimeException("SHA-256 unavailable", e);
        }
    }
}
