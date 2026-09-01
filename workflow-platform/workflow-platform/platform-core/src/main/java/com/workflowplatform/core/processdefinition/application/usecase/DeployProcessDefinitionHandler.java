package com.workflowplatform.core.processdefinition.application.usecase;

import com.workflowplatform.core.processdefinition.application.command.DeployProcessDefinitionCommand;
import com.workflowplatform.core.processdefinition.application.mapper.ProcessDefinitionVersionViewMapper;
import com.workflowplatform.core.processdefinition.application.mapper.ProcessDefinitionViewMapper;
import com.workflowplatform.core.processdefinition.application.port.in.DeployProcessDefinitionUseCase;
import com.workflowplatform.core.processdefinition.application.port.out.*;
import com.workflowplatform.core.processdefinition.application.view.ProcessDefinitionDetailView;
import com.workflowplatform.core.processdefinition.domain.model.ProcessDefinition;
import com.workflowplatform.core.processdefinition.domain.model.ProcessDefinitionVersion;
import com.workflowplatform.core.processdefinition.domain.policy.ProcessDeploymentPolicy;

import java.time.Clock;
import java.time.Instant;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

/**
 * Handler điều phối toàn bộ luồng triển khai BPMN:
 * 1. Tiền kiểm cấu trúc, cú pháp FEEL & Service Task Topic qua
 * BpmnValidatorPort.
 * 2. Trích xuất metadata & topics qua BpmnParserPort.
 * 3. Kiểm tra xung đột chủ sở hữu giữa các team (Cross-team Conflict).
 * 4. Deploy lên Workflow Engine (Zeebe) qua ProcessDefinitionDeploymentPort.
 * 5. Lưu trữ ProcessDefinition (Tạo mới v1 hoặc Nâng cấp version N+1).
 * 6. Lưu trữ ProcessDefinitionVersion, đồng bộ Topics/Tags và ghi Audit Log.
 */
public final class DeployProcessDefinitionHandler implements DeployProcessDefinitionUseCase {

    private final ProcessDefinitionRepositoryPort definitions;
    private final ProcessDefinitionVersionRepositoryPort versions;
    private final ProcessTagRepositoryPort tags;
    private final BpmnParserPort parser;
    private final BpmnValidatorPort validator;
    private final BpmnHashPort hash;
    private final ProcessDefinitionDeploymentPort deployment;
    private final ProcessDefinitionAuditPort audit;
    private final ProcessDeploymentPolicy policy;
    private final ProcessDefinitionViewMapper mapper;
    private final ProcessDefinitionVersionViewMapper versionMapper;
    private final TeamLookupPort teams;
    private final Clock clock;

    public DeployProcessDefinitionHandler(
            ProcessDefinitionRepositoryPort definitions,
            ProcessDefinitionVersionRepositoryPort versions,
            ProcessTagRepositoryPort tags,
            BpmnParserPort parser,
            BpmnValidatorPort validator,
            BpmnHashPort hash,
            ProcessDefinitionDeploymentPort deployment,
            ProcessDefinitionAuditPort audit,
            ProcessDeploymentPolicy policy,
            ProcessDefinitionViewMapper mapper,
            ProcessDefinitionVersionViewMapper versionMapper,
            TeamLookupPort teams,
            Clock clock) {
        this.definitions = Objects.requireNonNull(definitions, "definitions");
        this.versions = Objects.requireNonNull(versions, "versions");
        this.tags = Objects.requireNonNull(tags, "tags");
        this.parser = Objects.requireNonNull(parser, "parser");
        this.validator = Objects.requireNonNull(validator, "validator");
        this.hash = Objects.requireNonNull(hash, "hash");
        this.deployment = Objects.requireNonNull(deployment, "deployment");
        this.audit = Objects.requireNonNull(audit, "audit");
        this.policy = Objects.requireNonNull(policy, "policy");
        this.mapper = Objects.requireNonNull(mapper, "mapper");
        this.versionMapper = Objects.requireNonNull(versionMapper, "versionMapper");
        this.teams = Objects.requireNonNull(teams, "teams");
        this.clock = Objects.requireNonNull(clock, "clock");
    }

    @Override
    public ProcessDefinitionDetailView execute(DeployProcessDefinitionCommand input) {
        // 1. Kiểm tra tính hợp lệ của tệp BPMN (Dry-run validation)
        var validationResult = validator.validate(input.bpmnContent());
        policy.validateParseResult(validationResult.valid(), validationResult.errors());

        // 2. Trích xuất thông tin cấu trúc và danh sách topics
        var parsed = parser.parse(input.bpmnContent());
        Instant now = clock.instant();

        // 3. Tìm kiếm định nghĩa quy trình hiện có theo bpmn_process_id
        Optional<ProcessDefinition> existingOpt = definitions.findByEnvironmentAndBpmnProcessId(
                input.environmentId(),
                parsed.bpmnProcessId());

        ProcessDefinition definition;
        int versionNumber;

        if (existingOpt.isPresent()) {
            ProcessDefinition existing = existingOpt.get();

            // Kiểm tra xung đột quản lý giữa các team
            UUID existingTeamId = existing.ownerTeamId() != null ? existing.ownerTeamId().value() : null;
            policy.validateCrossTeamConflict(existingTeamId, input.ownerTeamId());

            // Nâng cấp version
            definition = definitions.save(existing.bumpVersion(now));
            versionNumber = definition.latestVersion().value();
        } else {
            // Triển khai quy trình hoàn toàn mới
            definition = definitions.save(ProcessDefinition.createNew(
                    input.environmentId(),
                    parsed.bpmnProcessId(),
                    parsed.processName(),
                    null,
                    input.ownerTeamId(),
                    input.actorId(),
                    now));
            versionNumber = 1;
        }

        // 4. Gửi lệnh triển khai lên Workflow Engine (Zeebe Broker)
        var deployResult = deployment.deploy(input.bpmnContent(), input.fileName());

        // 5. Lưu bản ghi lịch sử phiên bản (ProcessDefinitionVersion)
        String contentHash = hash.sha256(input.bpmnContent());
        var version = versions.save(ProcessDefinitionVersion.createNew(
                definition.id().value(),
                versionNumber,
                deployResult.workflowDeploymentKey(),
                deployResult.workflowProcessDefinitionKey(),
                input.bpmnContent(),
                contentHash,
                input.deploySource(),
                input.migrationPolicy(),
                input.actorId(),
                now,
                input.changeSummary()));

        // 6. Đồng bộ các topics được tham chiếu vào bảng tags/topics
        tags.replaceTags(definition.id().value(), parsed.referencedTopics());

        // 7. Ghi nhận Audit Log
        audit.deployed(input.actorId(), definition.id().value(), versionNumber);

        String ownerTeamName = definition.ownerTeamId() != null
                ? teams.displayName(definition.ownerTeamId().value())
                : null;

        return mapper.toDetail(
                definition,
                ownerTeamName,
                parsed.referencedTopics(),
                List.of(versionMapper.toView(version, null, false)),
                0,
                0);
    }
}