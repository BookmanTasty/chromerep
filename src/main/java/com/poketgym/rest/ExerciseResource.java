package com.poketgym.rest;

import com.poketgym.config.AuthContext;
import com.poketgym.model.ApiError;
import com.poketgym.service.ExerciseService;
import jakarta.inject.Inject;
import jakarta.ws.rs.*;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;

import java.util.Map;

@Path("/api/exercises")
@Produces(MediaType.APPLICATION_JSON)
@Consumes(MediaType.APPLICATION_JSON)
public class ExerciseResource {

    @Inject
    AuthContext authContext;

    @Inject
    ExerciseService exerciseService;

    @GET
    public Response search(
            @QueryParam("q") String query,
            @QueryParam("muscle") String muscle,
            @QueryParam("equipment") String equipment,
            @QueryParam("limit") @DefaultValue("40") int limit,
            @QueryParam("offset") @DefaultValue("0") int offset
    ) {
        String userId = authContext.requireUserId();
        var items = exerciseService.search(userId, query, muscle, equipment, limit, offset);
        int total = exerciseService.countTotal(userId);
        return Response.ok(Map.of(
                "items", items,
                "totalCatalog", total
        )).build();
    }

    @GET
    @Path("/catalog-meta")
    public Response catalogMeta() {
        return Response.ok(Map.of(
                "muscles", exerciseService.listMuscles()
        )).build();
    }

    @POST
    public Response createCustom(ExerciseService.CreateExerciseRequest req) {
        try {
            var ex = exerciseService.createCustom(authContext.requireUserId(), req);
            return Response.status(Response.Status.CREATED).entity(ex).build();
        } catch (IllegalArgumentException e) {
            return Response.status(Response.Status.BAD_REQUEST)
                    .entity(new ApiError(e.getMessage(), "VALIDATION_ERROR"))
                    .build();
        }
    }
}
