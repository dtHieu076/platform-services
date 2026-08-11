package com.reportplatform.core.job.infrastructure.usage;

import com.jayway.jsonpath.Configuration;
import com.jayway.jsonpath.JsonPath;
import com.jayway.jsonpath.Option;
import com.reportplatform.core.job.application.port.out.FieldUsageRecorderPort;
import com.reportplatform.core.reportdefinition.application.port.out.ReportDefinitionReadModel;
import com.reportplatform.core.reportdefinition.application.view.ParameterBindingView;
import com.reportplatform.core.reportdefinition.application.view.VersionView;
import com.reportplatform.core.reportdefinition.domain.model.ReportDefinitionId;
import com.reportplatform.core.reportdefinition.domain.model.ReportDefinitionVersionId;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.TransactionDefinition;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import org.springframework.transaction.support.TransactionTemplate;

import java.time.Instant;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

/**
 * §8.1 cross-feature adapter + Z (afterCommit) + REQUIRES_NEW.
 *
 * <p>Fail-safe (b): toàn bộ ghi được bọc catch(RuntimeException) + log WARN — lỗi
 * observability KHÔNG làm gãy render. KHÔNG nuốt Error.
 *
 * <p>Ranh giới: adapter (infra) được phép gọi reportdefinition.ReportDefinitionReadModel
 * (public read-side) và ghi bảng report_job_field_usage (job sở hữu). Eval jsonPath bằng
 * jayway trên payloadJson.
 */
public final class AfterCommitFieldUsageRecorderAdapter implements FieldUsageRecorderPort {

    private static final Logger log = LoggerFactory.getLogger(AfterCommitFieldUsageRecorderAdapter.class);

    private static final String INSERT = """
            INSERT INTO report_job_field_usage
                (id, job_id, definition_id, version_id, field_name, resolved, recorded_at)
            VALUES (?, ?, ?, ?, ?, ?, ?)
            """;

    // JSONPath: không throw khi path thiếu -> trả null; ta tự coi null = không resolve.
    private static final Configuration JP = Configuration.defaultConfiguration()
            .addOptions(Option.SUPPRESS_EXCEPTIONS);

    private final ReportDefinitionReadModel readModel;
    private final JdbcTemplate jdbc;
    private final TransactionTemplate requiresNewTx;

    public AfterCommitFieldUsageRecorderAdapter(ReportDefinitionReadModel readModel,
                                                JdbcTemplate jdbc,
                                                PlatformTransactionManager txManager) {
        this.readModel = Objects.requireNonNull(readModel);
        this.jdbc = Objects.requireNonNull(jdbc);
        TransactionTemplate t = new TransactionTemplate(Objects.requireNonNull(txManager));
        t.setPropagationBehavior(TransactionDefinition.PROPAGATION_REQUIRES_NEW);
        this.requiresNewTx = t;
    }

    @Override
    public void record(UUID jobId, UUID definitionId, UUID versionId, String payloadJson) {
        // Z: nếu đang trong transaction -> hoãn tới AFTER_COMMIT (chỉ ghi khi render commit OK).
        //    nếu không có transaction (an toàn) -> ghi ngay.
        if (TransactionSynchronizationManager.isSynchronizationActive()) {
            TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
                @Override public void afterCommit() {
                    safeRecordInNewTx(jobId, definitionId, versionId, payloadJson);
                }
            });
        } else {
            safeRecordInNewTx(jobId, definitionId, versionId, payloadJson);
        }
    }

    private void safeRecordInNewTx(UUID jobId, UUID definitionId, UUID versionId, String payloadJson) {
        try {
            requiresNewTx.executeWithoutResult(status -> doRecord(jobId, definitionId, versionId, payloadJson));
        } catch (RuntimeException ex) {   // (b) fail-safe: nuốt RuntimeException, KHÔNG nuốt Error
            log.warn("[field-usage] recording failed jobId={} versionId={}: {}",
                    jobId, versionId, ex.getMessage());
        }
    }

    private void doRecord(UUID jobId, UUID definitionId, UUID versionId, String payloadJson) {
        Optional<VersionView> version = readModel.findVersion(
                ReportDefinitionId.of(definitionId), ReportDefinitionVersionId.of(versionId));
        if (version.isEmpty()) return;
        List<ParameterBindingView> bindings = version.get().bindings();
        if (bindings == null || bindings.isEmpty()) return;

        Object doc = (payloadJson == null || payloadJson.isBlank())
                ? null : JsonPath.using(JP).parse(payloadJson).json();

        Instant now = Instant.now();
        for (ParameterBindingView b : bindings) {
            if (b.jsonPath() == null || b.jsonPath().isBlank()) continue;  // default JRXML -> không data-driven
            boolean resolved = false;
            if (doc != null) {
                try {
                    Object val = JsonPath.using(JP).parse(doc).read(b.jsonPath());
                    resolved = (val != null);
                } catch (RuntimeException pathEx) {
                    resolved = false;   // path lỗi/không khớp -> coi như không resolve
                }
            }
            // Ghi mọi field data-driven (resolved true/false) để US-044 phân biệt
            // "field khai báo nhưng KHÔNG được feed" vs "được feed".
            jdbc.update(INSERT, UUID.randomUUID(), jobId, definitionId, versionId,
                    b.jrxmlParamName(), resolved, java.sql.Timestamp.from(now));
        }
    }
}
