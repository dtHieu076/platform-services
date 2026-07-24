package com.workflowplatform.core.systemconfig;

import com.workflowplatform.core.systemconfig.dto.ExportConfigRequest;
import com.workflowplatform.core.systemconfig.dto.ExportConfigResponse;
import com.workflowplatform.core.systemconfig.dto.RestoreConfigRequest;
import com.workflowplatform.core.systemconfig.dto.SystemConfigResponse;
import com.workflowplatform.core.systemconfig.dto.UpdateSystemConfigRequest;

import java.util.Map;

/**
 * Service contract for System Configuration use cases (UC-41, UC-42, UC-43, UC-45, UC-46).
 * Implementation validates keys against a whitelist, tests the Zeebe Gateway connection
 * (TopologyCommand) before saving infrastructure changes, and hot-reloads dependent clients.
 */
public interface SystemConfigService {

    // UC-41 / UC-42 / UC-43: update infrastructure/engine/security configuration keys
    SystemConfigResponse update(String environment, UpdateSystemConfigRequest request);

    // UC-45: export current configuration (excludes operational data such as instances/incidents)
    ExportConfigResponse export(String environment, ExportConfigRequest request);

    // UC-46: restore configuration from a backup file (dry-run supported, async apply for large payloads)
    Map<String, Object> restore(String environment, RestoreConfigRequest request);
}
