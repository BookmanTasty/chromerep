package com.poketgym.rest;

import com.poketgym.config.AuthContext;
import com.poketgym.model.ApiError;
import com.poketgym.service.AiClientService;
import com.poketgym.service.KycService;
import com.poketgym.service.McpKeyService;
import jakarta.inject.Inject;
import jakarta.ws.rs.*;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;

import java.util.Map;

@Path("/api/profile")
@Produces(MediaType.APPLICATION_JSON)
@Consumes(MediaType.APPLICATION_JSON)
public class ProfileResource {

    @Inject
    AuthContext authContext;

    @Inject
    KycService kycService;

    @Inject
    AiClientService aiClientService;

    @Inject
    McpKeyService mcpKeyService;

    public record ProfileUpdateRequest(String handle, String roleClass, String district) {}
    public record AiConfigUpdateRequest(boolean enabled, String provider, String apiUrl, String apiKey, String model) {}
    public record CreateMcpKeyRequest(String label) {}

    @GET
    public Response getProfile() {
        return Response.ok(kycService.getProfile(authContext.requireUserId())).build();
    }

    @PUT
    public Response updateProfile(ProfileUpdateRequest req) {
        try {
            var updated = kycService.updateEdgerunnerProfile(
                    authContext.requireUserId(), req.handle(), req.roleClass(), req.district());
            return Response.ok(updated).build();
        } catch (IllegalArgumentException e) {
            return Response.status(Response.Status.BAD_REQUEST)
                    .entity(new ApiError(e.getMessage(), "VALIDATION_ERROR"))
                    .build();
        }
    }

    @PUT
    @Path("/kyc")
    public Response updateKyc(KycService.KycUpdateRequest req) {
        var kyc = kycService.updateKyc(authContext.requireUserId(), req);
        return Response.ok(kyc).build();
    }

    @GET
    @Path("/ai")
    public Response getAiConfig() {
        return Response.ok(aiClientService.getPublicConfig(authContext.requireUserId())).build();
    }

    @PUT
    @Path("/ai")
    public Response updateAiConfig(AiConfigUpdateRequest req) {
        var cfg = aiClientService.saveUserConfig(
                authContext.requireUserId(),
                req.enabled(),
                req.provider(),
                req.apiUrl(),
                req.apiKey(),
                req.model()
        );
        return Response.ok(cfg).build();
    }

    @POST
    @Path("/ai/test")
    public Response testAiConnection() {
        try {
            String reply = aiClientService.chat(
                    authContext.requireUserId(),
                    "Responde en máximo 12 palabras en español estilo Cyberpunk RED confirmando conexión.",
                    "Prueba de enlace neuronal Night City.",
                    0.5
            );
            return Response.ok(Map.of("ok", true, "reply", reply)).build();
        } catch (Exception e) {
            return Response.status(Response.Status.BAD_REQUEST)
                    .entity(new ApiError("Fallo al conectar IA: " + e.getMessage(), "AI_TEST_FAILED"))
                    .build();
        }
    }

    @GET
    @Path("/mcp-keys")
    public Response listMcpKeys() {
        return Response.ok(Map.of("items", mcpKeyService.listKeys(authContext.requireUserId()))).build();
    }

    @POST
    @Path("/mcp-keys")
    public Response createMcpKey(CreateMcpKeyRequest req) {
        String label = req == null ? "Agente MCP" : req.label();
        return Response.status(Response.Status.CREATED)
                .entity(mcpKeyService.createKey(authContext.requireUserId(), label))
                .build();
    }

    @DELETE
    @Path("/mcp-keys/{id}")
    public Response revokeMcpKey(@PathParam("id") String id) {
        boolean revoked = mcpKeyService.revokeKey(authContext.requireUserId(), id);
        return revoked ? Response.ok(Map.of("revoked", true)).build()
                : Response.status(Response.Status.NOT_FOUND)
                .entity(new ApiError("MCP API Key no encontrada", "NOT_FOUND"))
                .build();
    }
}
