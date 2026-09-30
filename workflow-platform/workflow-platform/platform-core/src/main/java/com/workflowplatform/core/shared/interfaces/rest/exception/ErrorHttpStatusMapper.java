package com.workflowplatform.core.shared.interfaces.rest.exception;

import com.workflowplatform.core.shared.application.error.ErrorCode;
import org.springframework.http.HttpStatus;

public final class ErrorHttpStatusMapper {

    private ErrorHttpStatusMapper() {
    }

    public static HttpStatus toStatus(ErrorCode code) {
        if (code == null) {
            return HttpStatus.INTERNAL_SERVER_ERROR;
        }
        return switch (code) {
            case VALIDATION_ERROR,
                 BPMN_INVALID_SYNTAX,
                 BPMN_MISSING_JOB_TYPE,
                 BPMN_VALIDATION_FAILED,
                 INVALID_TARGET_ELEMENT,
                 INVALID_SERVICE_NAME,
                 INVALID_SERVICE_ID,
                 SERVICE_ID_REQUIRED,
                 INVALID_LOAD_LIMIT,
                 INVALID_TRANSPORT_CONFIG,
                 PASSWORD_REQUIRED,
                 CONFIRMATION_REQUIRED,
                 RESTORE_FORMAT_INCOMPATIBLE,
                 USE_CHANGE_PASSWORD_INSTEAD,
                 CURRENT_PASSWORD_MISMATCH,
                 PASSWORD_CONFIRMATION_MISMATCH,
                 PASSWORD_POLICY_VIOLATION,
                 PASSWORD_HISTORY_VIOLATION,
                 INVALID_TEAM_NAME,
                 INVALID_TEAM_DESCRIPTION,
                 INVALID_TEAM_SLUG,
                 INVALID_HIGH_RISK_CONFIRMATION,
                 NO_LOCAL_PASSWORD -> HttpStatus.BAD_REQUEST;

            case UNAUTHENTICATED,
                 INVALID_API_KEY,
                 CREDENTIAL_EXPIRED -> HttpStatus.UNAUTHORIZED;

            case ACCESS_DENIED,
                 SERVICE_NOT_AUTHORIZED,
                 CANNOT_DISABLE_SELF,
                 CANNOT_REMOVE_LAST_ADMIN,
                 CANNOT_REVOKE_OWN_ADMIN_ROLE -> HttpStatus.FORBIDDEN;

            case PROCESS_NOT_FOUND,
                 VERSION_NOT_FOUND,
                 TEAM_NOT_FOUND,
                 TEAM_NOT_FOUND_OR_DELETED,
                 INSTANCE_NOT_FOUND,
                 ELEMENT_INSTANCE_NOT_FOUND,
                 JOB_NOT_FOUND,
                 INCIDENT_NOT_FOUND,
                 SERVICE_NOT_FOUND,
                 USER_NOT_FOUND -> HttpStatus.NOT_FOUND;

            case EMAIL_ALREADY_EXISTS,
                 PROCESS_KEY_OWNER_CONFLICT,
                    SERVICE_ID_ALREADY_EXISTS,
                         INCIDENT_ALREADY_RESOLVED,
                 PROCESS_ALREADY_SUSPENDED,
                 INSTANCE_ALREADY_ENDED,
                 INSTANCE_NOT_RUNNING,
                 INSTANCE_STILL_RUNNING,
                 OWNER_TEAM_ORPHAN_RISK,
                 TEAM_ALREADY_DELETED,
                 TEAM_SLUG_ALREADY_EXISTS,
                 TEAM_SLUG_IMMUTABLE,
                 UNKNOWN_CONFIG_KEY -> HttpStatus.CONFLICT;

            case UNARCHIVE_GRACE_PERIOD_EXCEEDED -> HttpStatus.UNPROCESSABLE_ENTITY;

            case TOO_MANY_REQUESTS -> HttpStatus.TOO_MANY_REQUESTS;

            case ENGINE_UNAVAILABLE,
                 CONNECTION_TEST_FAILED -> HttpStatus.SERVICE_UNAVAILABLE;

            default -> HttpStatus.INTERNAL_SERVER_ERROR;
        };
    }
}
