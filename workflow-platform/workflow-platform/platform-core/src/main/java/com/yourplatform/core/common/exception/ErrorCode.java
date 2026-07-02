package com.yourplatform.core.common.exception;

import org.springframework.http.HttpStatus;

/**
 * Central registry of every business error code used across the platform.
 * Each code carries the HTTP status it must be translated to by
 * {@link GlobalExceptionHandler}. Keep this enum as the single source of
 * truth â€” do not hardcode HTTP status codes anywhere else in the codebase.
 */
public enum ErrorCode {

    // ---------- Process Definition ----------
    BPMN_INVALID_SYNTAX(HttpStatus.BAD_REQUEST),
    BPMN_MISSING_JOB_TYPE(HttpStatus.BAD_REQUEST),
    BPMN_VALIDATION_FAILED(HttpStatus.BAD_REQUEST),
    PROCESS_NOT_FOUND(HttpStatus.NOT_FOUND),
    PROCESS_SUSPENDED(HttpStatus.UNPROCESSABLE_ENTITY),
    PROCESS_ARCHIVED(HttpStatus.UNPROCESSABLE_ENTITY),
    PROCESS_ALREADY_SUSPENDED(HttpStatus.UNPROCESSABLE_ENTITY),
    PROCESS_KEY_OWNER_CONFLICT(HttpStatus.CONFLICT),
    INSTANCE_STILL_RUNNING(HttpStatus.CONFLICT),
    MIGRATION_MAPPING_INCOMPLETE(HttpStatus.UNPROCESSABLE_ENTITY),
    VERSION_NOT_FOUND(HttpStatus.NOT_FOUND),
    TEAM_NOT_FOUND(HttpStatus.NOT_FOUND),

    // ---------- Process Instance ----------
    INSTANCE_NOT_FOUND(HttpStatus.NOT_FOUND),
    INSTANCE_ALREADY_ENDED(HttpStatus.UNPROCESSABLE_ENTITY),
    INSTANCE_NOT_RUNNING(HttpStatus.UNPROCESSABLE_ENTITY),
    CONFIRMATION_REQUIRED(HttpStatus.UNPROCESSABLE_ENTITY),
    INVALID_TARGET_ELEMENT(HttpStatus.UNPROCESSABLE_ENTITY),
    ELEMENT_INSTANCE_NOT_FOUND(HttpStatus.NOT_FOUND),

    // ---------- Job / Incident ----------
    JOB_NOT_FOUND(HttpStatus.NOT_FOUND),
    JOB_DEADLINE_EXCEEDED(HttpStatus.CONFLICT),
    JOB_LOCKED_BY_OTHER(HttpStatus.FORBIDDEN),
    WORKER_NOT_REGISTERED(HttpStatus.BAD_REQUEST),
    INCIDENT_NOT_FOUND(HttpStatus.NOT_FOUND),
    INCIDENT_ALREADY_RESOLVED(HttpStatus.UNPROCESSABLE_ENTITY),

    // ---------- Integration / Service ----------
    SERVICE_NAME_EXISTS(HttpStatus.CONFLICT),
    INVALID_SERVICE_NAME(HttpStatus.BAD_REQUEST),
    KAFKA_TOPIC_REQUIRED(HttpStatus.BAD_REQUEST),
    SERVICE_NOT_AUTHORIZED(HttpStatus.FORBIDDEN),
    SERVICE_NOT_FOUND(HttpStatus.NOT_FOUND),
    INVALID_API_KEY(HttpStatus.UNAUTHORIZED),
    CREDENTIAL_EXPIRED(HttpStatus.UNAUTHORIZED),

    // ---------- System Config ----------
    UNKNOWN_CONFIG_KEY(HttpStatus.BAD_REQUEST),
    CONNECTION_TEST_FAILED(HttpStatus.UNPROCESSABLE_ENTITY),
    RESTORE_FORMAT_INCOMPATIBLE(HttpStatus.UNPROCESSABLE_ENTITY),
    ENVIRONMENT_NAME_EXISTS(HttpStatus.CONFLICT),

    // ---------- User & Access ----------
    PASSWORD_REQUIRED(HttpStatus.BAD_REQUEST),
    CANNOT_REVOKE_OWN_ADMIN_ROLE(HttpStatus.FORBIDDEN),
    OWNER_TEAM_ORPHAN_RISK(HttpStatus.CONFLICT),
    USER_NOT_FOUND(HttpStatus.NOT_FOUND),

    // ---------- Cross-cutting ----------
    VALIDATION_ERROR(HttpStatus.BAD_REQUEST),
    ACCESS_DENIED(HttpStatus.FORBIDDEN),
    UNAUTHENTICATED(HttpStatus.UNAUTHORIZED),
    ENGINE_UNAVAILABLE(HttpStatus.SERVICE_UNAVAILABLE),
    INTERNAL_ERROR(HttpStatus.INTERNAL_SERVER_ERROR);

    private final HttpStatus httpStatus;

    ErrorCode(HttpStatus httpStatus) {
        this.httpStatus = httpStatus;
    }

    public HttpStatus getHttpStatus() {
        return httpStatus;
    }
}
