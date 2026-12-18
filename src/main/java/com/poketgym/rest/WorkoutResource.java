package com.poketgym.rest;

import com.poketgym.config.AuthContext;
import com.poketgym.model.ApiError;
import com.poketgym.service.WorkoutParserService;
import com.poketgym.service.WorkoutService;
import jakarta.inject.Inject;
import jakarta.ws.rs.*;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;

import java.util.Map;

@Path("/api/workouts")
@Produces(MediaType.APPLICATION_JSON)
@Consumes(MediaType.APPLICATION_JSON)
public class WorkoutResource {

    @Inject
    AuthContext authContext;

    @Inject
    WorkoutService workoutService;

    @Inject
    WorkoutParserService parserService;

    public record ParsePreviewRequest(String rawText, boolean preferAi) {}

    @GET
    public Response list(@QueryParam("limit") @DefaultValue("50") int limit) {
        String userId = authContext.requireUserId();
        var list = workoutService.listWorkouts(userId, limit);
        return Response.ok(Map.of(
                "items", list,
                "aiAvailable", parserService.isAiAvailable(userId)
        )).build();
    }

    @POST
    @Path("/parse")
    public Response previewParse(ParsePreviewRequest req) {
        var result = workoutService.previewParse(authContext.requireUserId(), req.rawText(), req.preferAi());
        return Response.ok(result).build();
    }

    @POST
    public Response create(WorkoutService.CreateWorkoutRequest req) {
        try {
            var response = workoutService.createWorkout(authContext.getCurrentUser(), req);
            return Response.status(Response.Status.CREATED).entity(response).build();
        } catch (IllegalArgumentException e) {
            return Response.status(Response.Status.BAD_REQUEST)
                    .entity(new ApiError(e.getMessage(), "VALIDATION_ERROR"))
                    .build();
        }
    }

    @DELETE
    @Path("/{id}")
    public Response delete(@PathParam("id") String id) {
        boolean deleted = workoutService.deleteWorkout(authContext.requireUserId(), id);
        if (!deleted) {
            return Response.status(Response.Status.NOT_FOUND)
                    .entity(new ApiError("Entrenamiento no encontrado.", "NOT_FOUND"))
                    .build();
        }
        return Response.ok(Map.of("deleted", true)).build();
    }
}
