package io.github.corbetteweb.psisandbox.service;

/**
 * Service-level result for the hello vertical slice.
 * <p>
 * Deliberately independent of any web-layer DTO so the service can be
 * reused by non-HTTP callers without pulling in {@code api} package types.
 */
public record HelloInfo(String message, String service, String status, String version) {}
