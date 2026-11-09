package com.workflowplatform.core.incident.integration.adapter;

import com.workflowplatform.core.identityaccess.lookup.LookupContracts.IdentityResponse;
import com.workflowplatform.core.identityaccess.lookup.LookupService;
import com.workflowplatform.core.incident.dto.IncidentContracts.RelatedJobResponse;
import com.workflowplatform.core.incident.integration.port.IncidentLookupPort;
import com.workflowplatform.core.job.repository.JobProjectionRepository;
import com.workflowplatform.core.processdefinition.repository.ProcessDefinitionRepository;
import com.workflowplatform.core.processinstance.repository.ProcessInstanceRepository;
import com.workflowplatform.core.topic.repository.TopicRepository;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class IncidentLookupAdapter implements IncidentLookupPort {

    private final LookupService identityLookup;
    private final ProcessDefinitionRepository processDefinitions;
    private final ProcessInstanceRepository processInstances;
    private final TopicRepository topics;
    private final JobProjectionRepository jobs;

    @Override
    public String identityDisplayName(UUID actorId) {
        if (actorId == null)
            return null;
        return identityLookup
                .findIdentityById(actorId)
                .map(IdentityResponse::displayName)
                .orElse(null);
    }

    @Override
    public String processName(UUID processDefinitionId) {
        if (processDefinitionId == null)
            return null;
        return processDefinitions
                .findById(processDefinitionId)
                .map(entity -> entity.getName())
                .orElse(null);
    }

    @Override
    public boolean processInstanceBelongsToEnvironment(
            UUID processInstanceId, UUID environmentId) {
        if (processInstanceId == null || environmentId == null)
            return false;
        return processInstances
                .findById(processInstanceId)
                .filter(entity -> environmentId.equals(entity.getEnvironmentId()))
                .isPresent();
    }

    @Override
    public String topicName(UUID topicId) {
        if (topicId == null)
            return null;
        return topics.findById(topicId).map(topic -> topic.getName()).orElse(null);
    }

    @Override
    public RelatedJobResponse relatedJobByZeebeKey(Long zeebeJobKey) {
        if (zeebeJobKey == null)
            return null;
        return jobs.findByZeebeKey(zeebeJobKey)
                .map(
                        j -> new RelatedJobResponse(
                                null, j.getZeebeKey(), j.getTopicName(), j.getStatus(), j.getWorkerInstanceId()))
                .orElse(null);
    }
}