package com.workflowplatform.core.incident.infrastructure.persistence.adapter;

import com.workflowplatform.core.incident.application.port.out.*;
import com.workflowplatform.core.incident.application.query.ListIncidentCommentsQuery;
import com.workflowplatform.core.incident.application.view.IncidentCommentView;
import com.workflowplatform.core.incident.infrastructure.persistence.repository.IncidentCommentSpringDataRepository;
import java.util.*;

public final class JpaIncidentCommentQueryAdapter implements IncidentCommentQueryPort {
    private final IncidentCommentSpringDataRepository repo; private final IdentityLookupPort identities;
    public JpaIncidentCommentQueryAdapter(IncidentCommentSpringDataRepository repo, IdentityLookupPort identities){this.repo=repo;this.identities=identities;}
    public List<IncidentCommentView> list(ListIncidentCommentsQuery query){return repo.findByIncidentIdOrderByCreatedAtAsc(query.incidentId()).stream().map(e -> new IncidentCommentView(e.getId(),e.getIncidentId(),e.getContent(),e.getCreatedBy(),identities.displayName(e.getCreatedBy()),e.getCreatedAt())).toList();}
}
