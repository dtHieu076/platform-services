package com.workflowplatform.core.integration.application.port.out;

import com.workflowplatform.core.integration.application.view.ServiceProcessReferenceView;
import java.util.Collection;
import java.util.List;
import java.util.UUID;

public interface ServiceProcessParticipationPort {
    List<ServiceProcessReferenceView> findLatestReferences(
            UUID environmentId,
            Collection<UUID> topicIds
    );
}
