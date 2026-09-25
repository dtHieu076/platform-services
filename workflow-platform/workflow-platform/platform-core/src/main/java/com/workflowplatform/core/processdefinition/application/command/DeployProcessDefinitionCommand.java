package com.workflowplatform.core.processdefinition.application.command;

import java.util.List;
import java.util.Objects;
import java.util.UUID;

public record DeployProcessDefinitionCommand(
        UUID environmentId,
        String bpmnContent,
        String fileName,
        String name,
        String deploySource,
        String migrationPolicy,
        UUID ownerTeamId,
        UUID actorId,
        String changeSummary,
        List<TopicServiceAssignment> topicAssignments
        ) {

    public DeployProcessDefinitionCommand {
        Objects.requireNonNull(
                environmentId,
                "environmentId is required"
        );

        Objects.requireNonNull(
                bpmnContent,
                "bpmnContent is required"
        );

        Objects.requireNonNull(
                name,
                "name is required"
        );

        Objects.requireNonNull(
                ownerTeamId,
                "ownerTeamId is required"
        );

        Objects.requireNonNull(
                actorId,
                "actorId is required"
        );

        name = name.trim();

        if (name.isBlank()) {
            throw new IllegalArgumentException(
                    "name must not be blank"
            );
        }

        fileName = fileName == null
                || fileName.isBlank()
                ? "process.bpmn"
                : fileName.trim();

        deploySource = deploySource == null
                || deploySource.isBlank()
                ? "MANUAL"
                : deploySource.trim();

        migrationPolicy = migrationPolicy == null
                || migrationPolicy.isBlank()
                ? "KEEP_OLD"
                : migrationPolicy.trim();

        changeSummary = changeSummary == null
                ? null
                : changeSummary.trim();

        if (changeSummary != null
                && changeSummary.isBlank()) {
            changeSummary = null;
        }

        topicAssignments
                = topicAssignments == null
                        ? List.of()
                        : List.copyOf(topicAssignments);
    }
}