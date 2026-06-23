package com.reportplatform.sdk.model.response;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import java.time.Instant;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class PushDataResponse {
    private String correlationId;
    private String status;
    private Instant expiresAt;
}
