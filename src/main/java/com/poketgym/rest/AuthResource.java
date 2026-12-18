package com.poketgym.rest;

import com.poketgym.config.AuthContext;
import com.poketgym.config.AuthFilter;
import com.poketgym.model.ApiError;
import com.poketgym.model.User;
import com.poketgym.service.AuthService;
import com.poketgym.service.CyberpunkRulesService;
import com.poketgym.service.EmailService;
import jakarta.inject.Inject;
import jakarta.ws.rs.*;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.NewCookie;
import jakarta.ws.rs.core.Response;
import org.eclipse.microprofile.config.inject.ConfigProperty;

import java.util.Map;

@Path("/api/auth")
@Produces(MediaType.APPLICATION_JSON)
@Consumes(MediaType.APPLICATION_JSON)
public class AuthResource {

    @ConfigProperty(name = "poketgym.public-url", defaultValue = "https://chromerep.bookmantasty.top")
    String publicBaseUrl;

    @Inject
    AuthService authService;

    @Inject
    EmailService emailService;

    @Inject
    CyberpunkRulesService rulesService;

    @Inject
    AuthContext authContext;

    public record RegisterRequest(String email, String password, String handle, String roleClass, String district) {}
    public record LoginRequest(String email, String password) {}
    public record MagicLinkRequest(String email) {}
    public record AuthResponse(User.UserView user, String token) {}

    @POST
    @Path("/register")
    public Response register(RegisterRequest req) {
        try {
            String base = publicBaseUrl.endsWith("/")
                    ? publicBaseUrl.substring(0, publicBaseUrl.length() - 1)
                    : publicBaseUrl;

            // Passwordless Magic Link registration from web: require opening the email link to verify ownership
            if (req.password() == null || req.password().isBlank()) {
                var result = authService.registerFromAgent(req.email(), null, req.handle(), req.roleClass(), req.district());
                String magicLoginUrl = base + "/?magic=" + result.webSessionToken();
                emailService.sendWelcomeEmailAsync(
                        result.user(),
                        rulesService.roleAbilityFor(result.user().roleClass()),
                        magicLoginUrl,
                        null
                );
                return Response.status(Response.Status.CREATED)
                        .entity(Map.of(
                                "magicLinkSent", true,
                                "email", result.user().email(),
                                "message", "¡Ficha creada! Revisa tu correo y haz clic en el Magic Link para entrar a Night City."
                        ))
                        .build();
            }

            var result = authService.register(req.email(), req.password(), req.handle(), req.roleClass(), req.district());
            String magicLoginUrl = base + "/?magic=" + result.token();
            emailService.sendWelcomeEmailAsync(
                    result.user(),
                    rulesService.roleAbilityFor(result.user().roleClass()),
                    magicLoginUrl,
                    null
            );
            return Response.status(Response.Status.CREATED)
                    .cookie(buildSessionCookie(result.token(), 30 * 24 * 3600))
                    .entity(new AuthResponse(result.user().toView(), result.token()))
                    .build();
        } catch (IllegalArgumentException e) {
            return Response.status(Response.Status.BAD_REQUEST)
                    .entity(new ApiError(e.getMessage(), "VALIDATION_ERROR"))
                    .build();
        }
    }

    @POST
    @Path("/magic-link")
    public Response requestMagicLink(MagicLinkRequest req) {
        try {
            String base = publicBaseUrl.endsWith("/")
                    ? publicBaseUrl.substring(0, publicBaseUrl.length() - 1)
                    : publicBaseUrl;
            authService.createMagicLinkSession(req.email()).ifPresent(result -> {
                String magicLoginUrl = base + "/?magic=" + result.token();
                emailService.sendMagicLinkEmailAsync(result.user(), magicLoginUrl);
            });
            return Response.ok(Map.of(
                    "magicLinkSent", true,
                    "message", "Si tu correo está registrado en Night City, recibirás tu Magic Link en unos segundos."
            )).build();
        } catch (IllegalArgumentException e) {
            return Response.status(Response.Status.BAD_REQUEST)
                    .entity(new ApiError(e.getMessage(), "VALIDATION_ERROR"))
                    .build();
        }
    }

    @POST
    @Path("/login")
    public Response login(LoginRequest req) {
        try {
            var result = authService.login(req.email(), req.password());
            return Response.ok(new AuthResponse(result.user().toView(), result.token()))
                    .cookie(buildSessionCookie(result.token(), 30 * 24 * 3600))
                    .build();
        } catch (SecurityException e) {
            return Response.status(Response.Status.UNAUTHORIZED)
                    .entity(new ApiError(e.getMessage(), "INVALID_CREDENTIALS"))
                    .build();
        } catch (IllegalArgumentException e) {
            return Response.status(Response.Status.BAD_REQUEST)
                    .entity(new ApiError(e.getMessage(), "VALIDATION_ERROR"))
                    .build();
        }
    }

    @POST
    @Path("/logout")
    public Response logout() {
        authService.logout(authContext.getRawToken());
        return Response.ok(Map.of("status", "logged_out"))
                .cookie(buildSessionCookie("", 0))
                .build();
    }

    @GET
    @Path("/me")
    public Response me() {
        return Response.ok(authContext.getCurrentUser().toView()).build();
    }

    private NewCookie buildSessionCookie(String value, int maxAgeSeconds) {
        return new NewCookie.Builder(AuthFilter.SESSION_COOKIE)
                .value(value)
                .path("/")
                .httpOnly(true)
                .sameSite(NewCookie.SameSite.LAX)
                .maxAge(maxAgeSeconds)
                .build();
    }
}
