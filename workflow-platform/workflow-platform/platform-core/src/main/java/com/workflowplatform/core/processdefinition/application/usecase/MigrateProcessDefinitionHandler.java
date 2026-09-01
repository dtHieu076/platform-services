package com.workflowplatform.core.processdefinition.application.usecase;

import com.workflowplatform.core.processdefinition.application.command.MigrateProcessDefinitionCommand;
import com.workflowplatform.core.processdefinition.application.port.in.MigrateProcessDefinitionUseCase;
import com.workflowplatform.core.processdefinition.application.port.out.*;
import com.workflowplatform.core.processdefinition.application.view.MigrationRequestView;
import com.workflowplatform.core.processdefinition.domain.policy.ProcessMigrationPolicy;

public final class MigrateProcessDefinitionHandler implements MigrateProcessDefinitionUseCase {
 private final BackgroundJobPort jobs; private final ProcessDefinitionAuditPort audit; private final ProcessMigrationPolicy policy;
 public MigrateProcessDefinitionHandler(BackgroundJobPort jobs, ProcessDefinitionAuditPort audit, ProcessMigrationPolicy policy) { this.jobs=jobs; this.audit=audit; this.policy=policy; }
 public MigrationRequestView execute(MigrateProcessDefinitionCommand input) { policy.validate(true, input.confirmed()); var jobId=jobs.enqueueMigration(input.processDefinitionId(), input.targetVersion(), input.reason(), input.actorId()); audit.migrationRequested(input.actorId(), input.processDefinitionId(), input.targetVersion()); return new MigrationRequestView(jobId, "queued"); }
}
