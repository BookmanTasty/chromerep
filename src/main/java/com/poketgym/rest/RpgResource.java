package com.poketgym.rest;

import com.poketgym.config.AuthContext;
import com.poketgym.model.ApiError;
import com.poketgym.service.CyberpunkRulesService;
import com.poketgym.service.RpgService;
import jakarta.inject.Inject;
import jakarta.ws.rs.*;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;

import java.util.Map;

@Path("/api/rpg")
@Produces(MediaType.APPLICATION_JSON)
@Consumes(MediaType.APPLICATION_JSON)
public class RpgResource {

    @Inject
    AuthContext authContext;

    @Inject
    RpgService rpgService;

    @Inject
    CyberpunkRulesService rulesService;

    public record EquipRequest(boolean equipped) {}
    public record GigStatusRequest(String status) {}

    @GET
    public Response getRpgBundle() {
        return Response.ok(rpgService.getBundle(authContext.getCurrentUser())).build();
    }

    @GET
    @Path("/rules")
    public Response getRules(@QueryParam("section") @DefaultValue("all") String section) {
        return Response.ok(rulesService.getRulesSection(section)).build();
    }

    @PUT
    @Path("/sheet")
    public Response updateSheet(RpgService.UpdateSheetRequest req) {
        return Response.ok(rpgService.updateSheet(authContext.getCurrentUser(), req)).build();
    }

    @POST
    @Path("/cyberware")
    public Response grantCyberware(RpgService.GrantCyberwareRequest req) {
        try {
            return Response.status(Response.Status.CREATED)
                    .entity(rpgService.grantCyberware(authContext.getCurrentUser(), req))
                    .build();
        } catch (IllegalArgumentException e) {
            return Response.status(Response.Status.BAD_REQUEST)
                    .entity(new ApiError(e.getMessage(), "VALIDATION_ERROR"))
                    .build();
        }
    }

    @PATCH
    @Path("/cyberware/{id}/equip")
    public Response toggleEquip(@PathParam("id") String id, EquipRequest req) {
        boolean ok = rpgService.toggleCyberwareEquip(authContext.requireUserId(), id, req.equipped());
        return ok ? Response.ok(Map.of("updated", true)).build()
                : Response.status(Response.Status.NOT_FOUND).entity(new ApiError("Cyberware no encontrado", "NOT_FOUND")).build();
    }

    @POST
    @Path("/gigs")
    public Response createGig(RpgService.CreateGigRequest req) {
        try {
            return Response.status(Response.Status.CREATED)
                    .entity(rpgService.createGig(authContext.getCurrentUser(), req))
                    .build();
        } catch (IllegalArgumentException e) {
            return Response.status(Response.Status.BAD_REQUEST)
                    .entity(new ApiError(e.getMessage(), "VALIDATION_ERROR"))
                    .build();
        }
    }

    @PATCH
    @Path("/gigs/{id}/status")
    public Response updateGigStatus(@PathParam("id") String id, GigStatusRequest req) {
        try {
            return Response.ok(rpgService.updateGigStatus(authContext.getCurrentUser(), id, req.status())).build();
        } catch (IllegalArgumentException e) {
            return Response.status(Response.Status.NOT_FOUND)
                    .entity(new ApiError(e.getMessage(), "NOT_FOUND"))
                    .build();
        }
    }
}
