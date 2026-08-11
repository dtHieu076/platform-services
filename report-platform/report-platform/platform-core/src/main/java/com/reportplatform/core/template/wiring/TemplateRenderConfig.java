package com.reportplatform.core.template.wiring;

import com.reportplatform.core.platform.jasper.JasperCompileService;
import com.reportplatform.core.platform.jasper.JasperExportService;
import com.reportplatform.core.platform.jasper.JasperFillService;
import com.reportplatform.core.platformconfig.application.port.in.GetConfigUseCase;
import com.reportplatform.core.template.application.port.out.TemplatePublishPolicyPort;
import com.reportplatform.core.template.application.port.out.TemplateRenderPort;
import com.reportplatform.core.template.infrastructure.config.PlatformConfigTemplatePublishPolicyAdapter;
import com.reportplatform.core.template.infrastructure.render.JasperTemplateRenderAdapter;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Cross-feature wiring cho US-008/US-009: render engine (platform/jasper) + publish policy
 * (platform_config). Tách riêng để không đụng TemplateAdapterConfig (đã có bean scanner).
 */
@Configuration
class TemplateRenderConfig {

    @Bean
    TemplateRenderPort templateRenderPort(JasperCompileService compile,
                                          JasperFillService fill,
                                          JasperExportService export) {
        return new JasperTemplateRenderAdapter(compile, fill, export);
    }

    @Bean
    TemplatePublishPolicyPort templatePublishPolicyPort(GetConfigUseCase getConfigUseCase) {
        return new PlatformConfigTemplatePublishPolicyAdapter(getConfigUseCase);
    }
}
