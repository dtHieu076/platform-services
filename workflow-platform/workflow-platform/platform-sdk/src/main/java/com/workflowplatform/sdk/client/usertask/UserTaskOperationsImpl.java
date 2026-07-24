package com.workflowplatform.sdk.client.usertask;

import com.workflowplatform.sdk.dto.usertask.AssignUserTaskRequest;
import com.workflowplatform.sdk.dto.usertask.CompleteUserTaskRequest;
import com.workflowplatform.sdk.dto.usertask.UserTaskResponse;
import com.workflowplatform.sdk.transport.HttpClient;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

final class UserTaskOperationsImpl implements UserTaskOperations {

    private final HttpClient http;

    UserTaskOperationsImpl(HttpClient http) {
        this.http = Objects.requireNonNull(http, "http must not be null");
    }

    @Override
    public UserTaskResponse getByZeebeKey(long userTaskKey) {
        // Step 1: Dispatch GET request utilizing the raw Zeebe key on path.
        return http.get("/user-tasks/" + userTaskKey, null, UserTaskResponse.class);
    }

    @Override
    public List<UserTaskResponse> list(String assignee, String candidateGroup, String bpmnProcessId, String state) {
        // Step 1: Collect query-parameter dynamic filter values.
        Map<String, Object> query = new LinkedHashMap<>();
        query.put("assignee", assignee);
        query.put("candidateGroup", candidateGroup);
        query.put("bpmnProcessId", bpmnProcessId);
        query.put("state", state);

        // Step 2: Request the unwrapped dataset array converting it to a standard List.
        UserTaskResponse[] array = http.get("/user-tasks", query, UserTaskResponse[].class);
        return array == null ? List.of() : Arrays.asList(array);
    }

    @Override
    public UserTaskResponse claim(long userTaskKey, AssignUserTaskRequest request) {
        // Step 1: Guard against null request body.
        Objects.requireNonNull(request, "request must not be null");

        // Step 2: Dispatch POST request to the claim action.
        return http.post("/user-tasks/" + userTaskKey + "/claim", request, UserTaskResponse.class);
    }

    @Override
    public UserTaskResponse unclaim(long userTaskKey, AssignUserTaskRequest request) {
        // Step 1: Guard against null request body.
        Objects.requireNonNull(request, "request must not be null");

        // Step 2: Dispatch POST request to the unclaim action.
        return http.post("/user-tasks/" + userTaskKey + "/unclaim", request, UserTaskResponse.class);
    }

    @Override
    public UserTaskResponse complete(long userTaskKey, CompleteUserTaskRequest request) {
        // Step 1: Guard against null request body.
        Objects.requireNonNull(request, "request must not be null");

        // Step 2: Dispatch POST request to the complete action.
        return http.post("/user-tasks/" + userTaskKey + "/complete", request, UserTaskResponse.class);
    }
}