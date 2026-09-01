package com.workflowplatform.core.incident.application.port.out;

import com.workflowplatform.core.incident.application.query.ListIncidentCommentsQuery;
import com.workflowplatform.core.incident.application.view.IncidentCommentView;
import java.util.List;

public interface IncidentCommentQueryPort { List<IncidentCommentView> list(ListIncidentCommentsQuery query); }
