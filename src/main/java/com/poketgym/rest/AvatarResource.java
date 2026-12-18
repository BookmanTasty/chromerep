package com.poketgym.rest;

import com.poketgym.config.AuthContext;
import com.poketgym.model.ApiError;
import com.poketgym.service.AvatarService;
import jakarta.inject.Inject;
import jakarta.ws.rs.*;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;

import java.util.Map;

@Path("/api/avatar")
@Produces(MediaType.APPLICATION_JSON)
@Consumes(MediaType.APPLICATION_JSON)
public class AvatarResource {

    @Inject
    AuthContext authContext;

    @Inject
    AvatarService avatarService;

    @GET
    public Response getBundle() {
        return Response.ok(avatarService.getBundle(authContext.getCurrentUser())).build();
    }

    @PUT
    @Path("/profile")
    public Response updateProfile(AvatarService.UpdateAvatarProfileRequest req) {
        return Response.ok(avatarService.updateProfile(authContext.getCurrentUser(), req)).build();
    }

    @POST
    @Path("/prompts/generate")
    public Response generatePrompt(AvatarService.GeneratePromptRequest req) {
        var safeReq = req == null
                ? new AvatarService.GeneratePromptRequest(null, null, null, null, null)
                : req;
        return Response.status(Response.Status.CREATED)
                .entity(avatarService.generateAndSavePrompt(authContext.getCurrentUser(), safeReq, "web"))
                .build();
    }

    @DELETE
    @Path("/prompts/{id}")
    public Response deletePrompt(@PathParam("id") String id) {
        boolean deleted = avatarService.deletePrompt(authContext.requireUserId(), id);
        return deleted ? Response.ok(Map.of("deleted", true)).build()
                : Response.status(Response.Status.NOT_FOUND)
                .entity(new ApiError("Prompt no encontrado", "NOT_FOUND"))
                .build();
    }
}
