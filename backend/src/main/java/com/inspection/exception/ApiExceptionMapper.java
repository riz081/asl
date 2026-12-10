package com.inspection.exception;

import java.util.List;

import com.fasterxml.jackson.databind.JsonMappingException;
import com.fasterxml.jackson.databind.exc.MismatchedInputException;
import com.inspection.dto.ApiError;
import com.inspection.dto.ApiResponse;

import jakarta.ws.rs.core.Response;
import jakarta.ws.rs.WebApplicationException;
import jakarta.ws.rs.ext.ExceptionMapper;
import jakarta.ws.rs.ext.Provider;

/** Mapper terpusat: seluruh error API keluar dengan envelope yang sama. */
@Provider
public class ApiExceptionMapper implements ExceptionMapper<Exception> {

    @Override
    public Response toResponse(Exception exception) {
        if (exception instanceof ApiException api) {
            return build(api.status(), api.getMessage(), api.errors());
        }
        if (exception instanceof WebApplicationException webException) {
            int status = webException.getResponse().getStatus();
            String message = switch (status) {
                case 400 -> "Bad request";
                case 404 -> "Resource not found";
                default -> "Request failed";
            };
            return build(status, message, List.of());
        }
        if (exception instanceof MismatchedInputException mismatch) {
            return build(400, "Invalid request body", List.of(fieldError(mismatch)));
        }
        if (exception instanceof JsonMappingException mapping) {
            return build(400, "Invalid request body", List.of(fieldError(mapping)));
        }
        return build(500, "Internal server error", List.of());
    }

    private ApiError fieldError(JsonMappingException exception) {
        String field = exception.getPath().isEmpty()
                ? "body"
                : exception.getPath().get(exception.getPath().size() - 1).getFieldName();
        return new ApiError(field, "Invalid value");
    }

    private Response build(int status, String message, List<ApiError> errors) {
        return Response.status(status).entity(ApiResponse.failed(message, errors)).build();
    }
}
