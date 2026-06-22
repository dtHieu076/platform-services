package com.reportplatform.sdk.model.response;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ReportResult {
    private String downloadUrl;
    private String outputFormat;
    private Long fileSizeBytes;
    private String expiresAt;
}
