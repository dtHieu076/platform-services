package com.reportplatform.core.platformconfig.interfaces.rest.mapper;

import com.reportplatform.core.platformconfig.application.command.CreateConfigCommand;
import com.reportplatform.core.platformconfig.application.command.UpdateConfigCommand;
import com.reportplatform.core.platformconfig.application.view.ConfigView;
import com.reportplatform.core.platformconfig.interfaces.rest.dto.request.CreateConfigRequest;
import com.reportplatform.core.platformconfig.interfaces.rest.dto.request.UpdateConfigRequest;
import com.reportplatform.core.platformconfig.interfaces.rest.dto.response.ConfigResponse;

public final class PlatformConfigRestMapper {
    private PlatformConfigRestMapper() {}

    public static CreateConfigCommand toCommand(CreateConfigRequest r) {
        return new CreateConfigCommand(r.key(), r.rawValue(), r.type(), r.description());
    }

    public static UpdateConfigCommand toCommand(String key, UpdateConfigRequest r) {
        return new UpdateConfigCommand(key, r.rawValue(), r.type());
    }

    public static ConfigResponse toResponse(ConfigView v) {
        return new ConfigResponse(v.id(), v.key(), v.value(), v.type(), v.description(), v.updatedAt());
    }
}
