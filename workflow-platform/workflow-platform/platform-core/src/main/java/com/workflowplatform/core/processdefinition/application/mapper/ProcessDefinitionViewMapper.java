package com.workflowplatform.core.processdefinition.application.mapper;

import com.workflowplatform.core.processdefinition.application.view.*;
import com.workflowplatform.core.processdefinition.domain.model.ProcessDefinition;
import java.util.List;

public final class ProcessDefinitionViewMapper {
    public ProcessDefinitionView toView(ProcessDefinition d, String ownerTeamName, List<String> tags, int running, int incidents) {
        return new ProcessDefinitionView(d.id().value(), d.bpmnProcessId().value(), d.name().value(), d.description().value(), d.status().name().toLowerCase(), d.latestVersion().value(), d.ownerTeamId()==null?null:d.ownerTeamId().value(), ownerTeamName, tags, running, incidents, d.createdAt(), d.updatedAt());
    }
    public ProcessDefinitionDetailView toDetail(ProcessDefinition d, String ownerTeamName, List<String> tags, List<ProcessDefinitionVersionView> versions, int running, int incidents) {
        return new ProcessDefinitionDetailView(d.id().value(), d.bpmnProcessId().value(), d.name().value(), d.description().value(), d.status().name().toLowerCase(), d.latestVersion().value(), d.ownerTeamId()==null?null:d.ownerTeamId().value(), ownerTeamName, tags, versions, running, incidents, d.createdAt(), d.updatedAt());
    }
}
