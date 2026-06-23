package com.reportplatform.core.job;

import com.reportplatform.core.job.dto.GenerateReportRequest;
import com.reportplatform.core.job.entity.ReportJobEntity;
import com.reportplatform.core.job.service.ChannelDecisionService;
import com.reportplatform.core.platformconfig.PlatformConfigService;
import com.reportplatform.core.reportdefinition.entity.ReportDefinitionVersionEntity;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
public class ChannelDecisionServiceTest {

    @Mock
    private PlatformConfigService platformConfigService;

    @InjectMocks
    private ChannelDecisionService channelDecisionService;

    private ReportDefinitionVersionEntity version;
    private GenerateReportRequest request;

    @BeforeEach
    void setUp() {
        version = new ReportDefinitionVersionEntity();
        version.setTemplateComplexity(ReportDefinitionVersionEntity.TemplateComplexity.MEDIUM);
        version.setSubReportCount(0);
        version.setChannelDefault(ReportDefinitionVersionEntity.ChannelDefault.SYNC);

        request = GenerateReportRequest.builder()
                .channel(ReportJobEntity.ChannelRequested.AUTO)
                .build();
    }

    @Test
    void testDecide_Signal1_HighRecordCount() {
        request.setExpectedRecordCount(1500);
        when(platformConfigService.getIntValue("channel.threshold.record-count", null)).thenReturn(1000);
        ChannelDecisionService.ChannelDecisionResult result = channelDecisionService.decide(version, request);
        assertEquals(ReportJobEntity.ChannelResolved.ASYNC, result.channel);
        assertEquals("HIGH_RECORD_COUNT", result.reason);
    }

    @Test
    void testDecide_Signal2_ComplexTemplate() {
        version.setTemplateComplexity(ReportDefinitionVersionEntity.TemplateComplexity.HIGH);
        ChannelDecisionService.ChannelDecisionResult result = channelDecisionService.decide(version, request);
        assertEquals(ReportJobEntity.ChannelResolved.ASYNC, result.channel);
        assertEquals("COMPLEX_TEMPLATE", result.reason);
    }

    @Test
    void testDecide_Signal3_ClientTimeoutTooShort() {
        request.setClientTimeoutMs(1000);
        ChannelDecisionService.ChannelDecisionResult result = channelDecisionService.decide(version, request);
        assertEquals(ReportJobEntity.ChannelResolved.ASYNC, result.channel);
        assertEquals("CLIENT_TIMEOUT_TOO_SHORT", result.reason);
    }

    @Test
    void testDecide_Signal4_DefinitionDefaultAsync() {
        version.setChannelDefault(ReportDefinitionVersionEntity.ChannelDefault.ASYNC);
        ChannelDecisionService.ChannelDecisionResult result = channelDecisionService.decide(version, request);
        assertEquals(ReportJobEntity.ChannelResolved.ASYNC, result.channel);
        assertEquals("DEFINITION_DEFAULT_ASYNC", result.reason);
    }

    @Test
    void testDecide_Signal5_FallbackDefaultSync() {
        ChannelDecisionService.ChannelDecisionResult result = channelDecisionService.decide(version, request);
        assertEquals(ReportJobEntity.ChannelResolved.SYNC, result.channel);
        assertEquals("DEFAULT_SYNC", result.reason);
    }
}