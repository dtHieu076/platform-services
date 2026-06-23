package com.reportplatform.core.job.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class DeliveryPreference {
    private String webhookUrl;
    private Boolean useKafkaTopic;
    private String defaultKafkaTopic; // THAM SỐ ĐỊNH TUYẾN TOPIC KAFKA
    private Boolean allowPolling;
}
