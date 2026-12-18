package com.poketgym.config;

import com.poketgym.model.ApiError;
import com.poketgym.model.User;
import com.poketgym.service.AuthService;
import com.poketgym.service.McpKeyService;
import jakarta.annotation.Priority;
import jakarta.inject.Inject;
import jakarta.ws.rs.Priorities;
import jakarta.ws.rs.container.ContainerRequestContext;
import jakarta.ws.rs.container.ContainerRequestFilter;
import jakarta.ws.rs.core.Cookie;
import jakarta.ws.rs.core.HttpHeaders;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;
import jakarta.ws.rs.ext.Provider;

import java.util.Optional;

@Provider
@Priority(Priorities.AUTHENTICATION)
public class AuthFilter implements ContainerRequestFilter {

    public static final String SESSION_COOKIE = "poketgym_session";

    @Inject
    AuthService authService;

    @Inject
    McpKeyService mcpKeyService;

    @Inject
    AuthContext authContext;

    @Override
    public void filter(ContainerRequestContext requestContext) {
        String path = requestContext.getUriInfo().getPath();
        if (!path.startsWith("api/") && !path.startsWith("/api/")) {
            return;
        }
        String normalized = path.startsWith("/") ? path : "/" + path;

        // Public endpoints
        if (normalized.equals("/api/health")
                || normalized.equals("/api/auth/register")
                || normalized.equals("/api/auth/login")
                || normalized.equals("/api/auth/magic-link")
                || normalized.equals("/api/exercises/catalog-meta")
                || normalized.startsWith("/api/cards/")) {
            return;
        }

        String token = extractToken(requestContext);
        if (token == null || token.isBlank()) {
            abortUnauthorized(requestContext);
            return;
        }

        Optional<User> user = token.startsWith("pgym_")
                ? mcpKeyService.resolveByApiKey(token)
                : authService.resolveSession(token);
        if (user.isEmpty()) {
            abortUnauthorized(requestContext);
            return;
        }

        authContext.setCurrentUser(user.get());
        authContext.setRawToken(token);
    }

    private String extractToken(ContainerRequestContext ctx) {
        String authHeader = ctx.getHeaderString(HttpHeaders.AUTHORIZATION);
        if (authHeader != null && authHeader.startsWith("Bearer ")) {
            return authHeader.substring(7).trim();
        }
        Cookie cookie = ctx.getCookies().get(SESSION_COOKIE);
        if (cookie != null && cookie.getValue() != null && !cookie.getValue().isBlank()) {
            return cookie.getValue();
        }
        return null;
    }

    private void abortUnauthorized(ContainerRequestContext ctx) {
        ctx.abortWith(Response.status(Response.Status.UNAUTHORIZED)
                .type(MediaType.APPLICATION_JSON)
                .entity(new ApiError("NET ACCESS DENIED // Inicia sesión primero", "UNAUTHORIZED"))
                .build());
    }
}
