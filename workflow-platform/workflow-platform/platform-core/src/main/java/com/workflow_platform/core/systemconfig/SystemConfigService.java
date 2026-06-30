package com.workflow_platform.core.systemconfig;

import com.workflow_platform.core.systemconfig.dto.*;
import java.util.List;

public interface SystemConfigService {
    SystemConfigResponse updateConfigs(UpdateSystemConfigsRequest request);
    ExportConfigsResponse exportConfigs();
    void restoreConfigs(RestoreConfigsRequest request);
    List<SystemLogResponse> queryLogs(String level, String module, String from, String to, String search, int page, int pageSize);
}