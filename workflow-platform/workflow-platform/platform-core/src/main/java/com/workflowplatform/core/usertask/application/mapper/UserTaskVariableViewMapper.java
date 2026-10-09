package com.workflowplatform.core.usertask.application.mapper;

import com.workflowplatform.core.usertask.application.view.UserTaskVariableView;
import java.util.List;
import java.util.Map;
import org.springframework.stereotype.Component;

@Component
public final class UserTaskVariableViewMapper {
  public List<UserTaskVariableView> toViews(Map<String, Object> variables) {
    if (variables == null || variables.isEmpty()) {
      return List.of();
    }
    return variables.entrySet().stream()
        .map(entry -> new UserTaskVariableView(entry.getKey(), entry.getValue()))
        .toList();
  }
}
