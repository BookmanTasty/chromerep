package com.poketgym.rest;

import com.poketgym.config.AuthContext;
import com.poketgym.model.ApiError;
import com.poketgym.service.MeasurementService;
import jakarta.inject.Inject;
import jakarta.ws.rs.*;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;

import java.util.Map;

@Path("/api/measurements")
@Produces(MediaType.APPLICATION_JSON)
@Consumes(MediaType.APPLICATION_JSON)
public class MeasurementResource {

    @Inject
    AuthContext authContext;

    @Inject
    MeasurementService measurementService;

    @GET
    public Response list(@QueryParam("limit") @DefaultValue("60") int limit) {
        var items = measurementService.listMeasurements(authContext.requireUserId(), limit);
        return Response.ok(Map.of("items", items)).build();
    }

    @POST
    public Response create(MeasurementService.CreateMeasurementRequest req) {
        try {
            var created = measurementService.recordMeasurement(authContext.requireUserId(), req);
            return Response.status(Response.Status.CREATED).entity(created).build();
        } catch (IllegalArgumentException e) {
            return Response.status(Response.Status.BAD_REQUEST)
                    .entity(new ApiError(e.getMessage(), "VALIDATION_ERROR"))
                    .build();
        }
    }

    @DELETE
    @Path("/{id}")
    public Response delete(@PathParam("id") String id) {
        boolean deleted = measurementService.deleteMeasurement(authContext.requireUserId(), id);
        if (!deleted) {
            return Response.status(Response.Status.NOT_FOUND)
                    .entity(new ApiError("Registro de medidas no encontrado.", "NOT_FOUND"))
                    .build();
        }
        return Response.ok(Map.of("deleted", true)).build();
    }
}
