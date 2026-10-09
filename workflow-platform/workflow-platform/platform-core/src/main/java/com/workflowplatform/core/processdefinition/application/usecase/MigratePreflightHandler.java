package com.workflowplatform.core.processdefinition.application.usecase;

import com.workflowplatform.core.processdefinition.application.port.in.MigratePreflightUseCase;
import com.workflowplatform.core.processdefinition.application.query.MigratePreflightQuery;
import com.workflowplatform.core.processdefinition.application.view.MigrationPreflightView;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
@RequiredArgsConstructor
public final class MigratePreflightHandler implements MigratePreflightUseCase {
  public MigrationPreflightView execute(MigratePreflightQuery input) {
    return new MigrationPreflightView(true, List.of(), List.of());
  }
}
