package com.poketgym.config;

import com.poketgym.service.McpKeyService;
import io.vertx.core.http.HttpServerRequest;
import io.vertx.ext.web.Router;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.enterprise.event.Observes;
import jakarta.inject.Inject;

@ApplicationScoped
public class McpHttpAuthFilter {

    public static final String MCP_API_KEY_ATTR = "chromerep.mcp.apiKey";

    @Inject
    McpKeyService mcpKeyService;

    void registerRoute(@Observes Router router) {
        router.route("/mcp*").order(-100).handler(rc -> {
            String apiKey = extractApiKey(rc.request());
            if (apiKey != null && !apiKey.isBlank()) {
                rc.put(MCP_API_KEY_ATTR, apiKey);
                String sessionId = rc.request().getHeader("Mcp-Session-Id");
                if (sessionId != null && !sessionId.isBlank()) {
                    mcpKeyService.resolveByApiKey(apiKey)
                            .ifPresent(user -> mcpKeyService.bindConnection(sessionId, user.id()));
                }
            }
            rc.next();
        });
    }

    public static String extractApiKey(HttpServerRequest request) {
        if (request == null) {
            return null;
        }
        String auth = request.getHeader("Authorization");
        if (auth != null && auth.regionMatches(true, 0, "Bearer ", 0, 7)) {
            String token = auth.substring(7).trim();
            if (!token.isBlank()) {
                return token;
            }
        }
        String xApiKey = request.getHeader("X-API-Key");
        if (xApiKey != null && !xApiKey.isBlank()) {
            return xApiKey.trim();
        }
        String qApiKey = request.getParam("apiKey");
        if (qApiKey != null && !qApiKey.isBlank()) {
            return qApiKey.trim();
        }
        String qKey = request.getParam("key");
        if (qKey != null && !qKey.isBlank()) {
            return qKey.trim();
        }
        return null;
    }
}
