package com.workflowplatform.sdk.dto.message;

import com.fasterxml.jackson.annotation.JsonInclude;

import java.time.Duration;
import java.util.Map;

/**
 * Request body for {@code POST /api/v1/messages/publish} (US-073).
 *
 * <p>
 * <b>NOTE:</b> the backend endpoint is not yet implemented at the time
 * this DTO was designed. When the backend adds
 * {@code MessageController.publish}, its request DTO MUST match the
 * field names/types below exactly.
 *
 * <p>
 * {@link #getTimeToLive()} is serialized as ISO-8601 duration
 * (e.g. {@code "PT10M"}). Zeebe accepts null → uses the engine default
 * (1 hour).
 */
@JsonInclude(JsonInclude.Include.NON_NULL)
public class PublishMessageRequest {

    private String name;
    private String correlationKey;
    private Map<String, Object> variables;
    private Duration timeToLive;
    private String messageId;

    public PublishMessageRequest() {
    }

    public PublishMessageRequest(String name, String correlationKey,
            Map<String, Object> variables, Duration timeToLive,
            String messageId) {
        this.name = name;
        this.correlationKey = correlationKey;
        this.variables = variables;
        this.timeToLive = timeToLive;
        this.messageId = messageId;
    }

    public static Builder builder() {
        return new Builder();
    }

    public static final class Builder {
        private String name;
        private String correlationKey;
        private Map<String, Object> variables;
        private Duration timeToLive;
        private String messageId;

        public Builder name(String v) {
            this.name = v;
            return this;
        }

        public Builder correlationKey(String v) {
            this.correlationKey = v;
            return this;
        }

        public Builder variables(Map<String, Object> v) {
            this.variables = v;
            return this;
        }

        public Builder timeToLive(Duration v) {
            this.timeToLive = v;
            return this;
        }

        public Builder messageId(String v) {
            this.messageId = v;
            return this;
        }

        public PublishMessageRequest build() {
            return new PublishMessageRequest(name, correlationKey, variables, timeToLive, messageId);
        }
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getCorrelationKey() {
        return correlationKey;
    }

    public void setCorrelationKey(String correlationKey) {
        this.correlationKey = correlationKey;
    }

    public Map<String, Object> getVariables() {
        return variables;
    }

    public void setVariables(Map<String, Object> variables) {
        this.variables = variables;
    }

    public Duration getTimeToLive() {
        return timeToLive;
    }

    public void setTimeToLive(Duration timeToLive) {
        this.timeToLive = timeToLive;
    }

    public String getMessageId() {
        return messageId;
    }

    public void setMessageId(String messageId) {
        this.messageId = messageId;
    }
}