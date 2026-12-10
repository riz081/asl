package com.inspection.logging;

import java.util.UUID;

import org.jboss.logging.Logger;
import org.jboss.logging.MDC;

import jakarta.ws.rs.container.ContainerRequestContext;
import jakarta.ws.rs.container.ContainerRequestFilter;
import jakarta.ws.rs.container.ContainerResponseContext;
import jakarta.ws.rs.container.ContainerResponseFilter;
import jakarta.ws.rs.ext.Provider;

/**
 * Log request/response JSON dengan request id. Id diambil dari header
 * X-Request-Id bila ada (agar bisa dilacak lintas service) atau dibuat baru.
 */
@Provider
public class RequestLoggingFilter implements ContainerRequestFilter, ContainerResponseFilter {

    private static final Logger LOG = Logger.getLogger("http");

    static final String REQUEST_ID = "request_id";
    private static final String START_NANOS = "request.start.nanos";
    private static final String REQUEST_ID_HEADER = "X-Request-Id";

    @Override
    public void filter(ContainerRequestContext request) {
        String requestId = request.getHeaderString(REQUEST_ID_HEADER);
        if (requestId == null || requestId.isBlank()) {
            requestId = UUID.randomUUID().toString();
        }
        request.setProperty(REQUEST_ID, requestId);
        request.setProperty(START_NANOS, System.nanoTime());
        MDC.put(REQUEST_ID, requestId);
        LOG.infov("request received method={0} path={1}", request.getMethod(),
                request.getUriInfo().getPath());
    }

    @Override
    public void filter(ContainerRequestContext request, ContainerResponseContext response) {
        Object requestId = request.getProperty(REQUEST_ID);
        Object startNanos = request.getProperty(START_NANOS);
        long durationMs = startNanos == null ? 0 : (System.nanoTime() - (long) startNanos) / 1_000_000;

        if (requestId != null) {
            response.getHeaders().add(REQUEST_ID_HEADER, requestId.toString());
        }
        LOG.infov("request completed method={0} path={1} status={2} duration_ms={3}",
                request.getMethod(), request.getUriInfo().getPath(), response.getStatus(), durationMs);
        MDC.remove(REQUEST_ID);
    }
}