package com.workflowplatform.core.processdefinition.application.usecase;

import com.workflowplatform.core.processdefinition.application.command.ValidateBpmnCommand;
import com.workflowplatform.core.processdefinition.application.port.in.ValidateBpmnUseCase;
import com.workflowplatform.core.processdefinition.application.port.out.BpmnParserPort;
import com.workflowplatform.core.processdefinition.application.port.out.BpmnValidatorPort;
import com.workflowplatform.core.processdefinition.application.port.out.ProcessDefinitionAuditPort;
import com.workflowplatform.core.processdefinition.application.view.BpmnServiceTaskView;
import com.workflowplatform.core.processdefinition.application.view.ValidateBpmnView;
import com.workflowplatform.core.processdefinition.domain.policy.BpmnValidationPolicy;

import java.util.List;
import java.util.Objects;

/**
 * Use Case Handler điều phối quá trình kiểm tra và phân tích BPMN theo cơ chế dry-run.
 *
 * Handler không ghi dữ liệu nghiệp vụ vào database.
 * Audit log là side effect duy nhất được giữ lại.
 */
public final class ValidateBpmnHandler implements ValidateBpmnUseCase {

    private final BpmnValidatorPort validator;
    private final BpmnParserPort parser;
    private final ProcessDefinitionAuditPort audit;
    private final BpmnValidationPolicy policy;

    public ValidateBpmnHandler(
            BpmnValidatorPort validator,
            BpmnParserPort parser,
            ProcessDefinitionAuditPort audit,
            BpmnValidationPolicy policy
    ) {
        this.validator = Objects.requireNonNull(validator, "validator");
        this.parser = Objects.requireNonNull(parser, "parser");
        this.audit = Objects.requireNonNull(audit, "audit");
        this.policy = Objects.requireNonNull(policy, "policy");
    }

    @Override
    public ValidateBpmnView execute(ValidateBpmnCommand input) {
        Objects.requireNonNull(input, "input is required");

        /*
         * Bước 1: Kiểm tra nội dung đầu vào trước khi gọi adapter.
         */
        policy.validateContentNotEmpty(input.bpmnContent());

        /*
         * Bước 2: Kiểm tra cú pháp XML, cấu trúc BPMN, Service Task Topic, Sequence Flow và FEEL.
         */
        ValidateBpmnView validationResult = validator.validate(input.bpmnContent());

        /*
         * Nếu BPMN không hợp lệ, không tiếp tục parse danh sách Service Task.
         */
        if (!validationResult.valid()) {
            audit.validated(
                    input.actorId(),
                    validationResult.bpmnProcessId(),
                    false
            );

            return validationResult;
        }

        /*
         * Bước 3: BPMN đã hợp lệ nên có thể phân tích metadata và danh sách Service Task một cách chính thức.
         */
        BpmnParserPort.ParsedBpmn parsedBpmn = parser.parse(input.bpmnContent());

        List<BpmnServiceTaskView> serviceTasks = parsedBpmn.serviceTasks()
                .stream()
                .map(serviceTask -> new BpmnServiceTaskView(
                        serviceTask.elementId(),
                        serviceTask.elementName(),
                        serviceTask.topicName()
                ))
                .toList();

        /*
         * Bước 4: Kết hợp kết quả validation với kết quả phân tích.
         *
         * Process ID lấy từ parser sau khi BPMN đã hợp lệ
         * để response sử dụng cùng nguồn dữ liệu với deploy.
         */
        ValidateBpmnView result = ValidateBpmnView.success(
                parsedBpmn.bpmnProcessId(),
                validationResult.warnings(),
                serviceTasks
        );

        /*
         * Bước 5: Ghi nhận audit cho kết quả cuối cùng.
         */
        audit.validated(
                input.actorId(),
                result.bpmnProcessId(),
                true
        );

        return result;
    }
}