package com.yourplatform.core.systemconfig.dto;

import lombok.*;
import java.util.Map;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ExportConfigResponse {
    private Map<String, Object> config;
}
