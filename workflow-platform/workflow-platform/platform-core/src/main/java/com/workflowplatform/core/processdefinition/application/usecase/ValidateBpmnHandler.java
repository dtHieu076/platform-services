package com.workflowplatform.core.processdefinition.application.usecase;

import com.workflowplatform.core.processdefinition.application.command.ValidateBpmnCommand;
import com.workflowplatform.core.processdefinition.application.port.in.ValidateBpmnUseCase;
import com.workflowplatform.core.processdefinition.application.port.out.*;
import com.workflowplatform.core.processdefinition.application.view.ValidateBpmnView;
import com.workflowplatform.core.processdefinition.domain.policy.BpmnValidationPolicy;

/**
 * Use Case Handler điều phối quá trình kiểm tra BPMN (Dry-run).
 * Hoàn toàn không ghi DB, chỉ kiểm tra và ghi audit log.
 */
public final class ValidateBpmnHandler implements ValidateBpmnUseCase {

    private final BpmnValidatorPort validator;
    private final ProcessDefinitionAuditPort audit;
    private final BpmnValidationPolicy policy;

    public ValidateBpmnHandler(BpmnValidatorPort validator, ProcessDefinitionAuditPort audit, BpmnValidationPolicy policy) {
        this.validator = validator;
        this.audit = audit;
        this.policy = policy;
    }

    @Override
    public ValidateBpmnView execute(ValidateBpmnCommand input) {
        policy.validateContentNotEmpty(input.bpmnContent());

        // Thực thi kiểm tra cấu trúc kỹ thuật và FEEL expression
        ValidateBpmnView result = validator.validate(input.bpmnContent());

        // Ghi nhận Audit Log hành vi kiểm tra
        audit.validated(input.actorId(), result.bpmnProcessId(), result.valid());

        return result;
    }
}