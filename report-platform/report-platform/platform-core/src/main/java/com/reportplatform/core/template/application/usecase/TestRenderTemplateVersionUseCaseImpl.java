package com.reportplatform.core.template.application.usecase;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.reportplatform.core.template.application.command.TestRenderTemplateVersionCommand;
import com.reportplatform.core.template.application.port.in.TestRenderTemplateVersionUseCase;
import com.reportplatform.core.template.application.port.out.TemplateRenderPort;
import com.reportplatform.core.template.application.port.out.TemplateRepository;
import com.reportplatform.core.template.application.view.TestRenderResultView;
import com.reportplatform.core.template.domain.exception.InvalidSampleDataException;
import com.reportplatform.core.template.domain.exception.SampleDataTooLargeException;
import com.reportplatform.core.template.domain.exception.TemplateNotFoundException;
import com.reportplatform.core.template.domain.exception.TemplateVersionNotFoundException;
import com.reportplatform.core.template.domain.exception.TestRenderFailedException;
import com.reportplatform.core.template.domain.exception.TestRenderTimeoutException;
import com.reportplatform.core.template.domain.model.ReportTemplate;
import com.reportplatform.core.template.domain.model.TemplateId;
import com.reportplatform.core.template.domain.model.TemplateVersion;
import com.reportplatform.core.template.domain.model.TemplateVersionId;

import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.Objects;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;

/**
 * US-008 Test render. Trình tự:
 *   [S7] size check -> [S6] JSON syntax check -> load version ->
 *   [S5] render trong executor có timeout -> [S2/S3] map lỗi engine ->
 *   [S1] thành công: đánh dấu đã test render + save aggregate (KHÔNG lưu ReportResult/quota/storage - S4).
 */
public final class TestRenderTemplateVersionUseCaseImpl implements TestRenderTemplateVersionUseCase {
    private final TemplateRepository repository;
    private final TemplateRenderPort renderPort;
    private final ObjectMapper objectMapper;
    private final long timeoutSeconds;
    private final long maxSampleBytes;

    public TestRenderTemplateVersionUseCaseImpl(TemplateRepository repository, TemplateRenderPort renderPort,
                                                ObjectMapper objectMapper, long timeoutSeconds,
                                                long maxSampleBytes) {
        this.repository = Objects.requireNonNull(repository);
        this.renderPort = Objects.requireNonNull(renderPort);
        this.objectMapper = Objects.requireNonNull(objectMapper);
        if (timeoutSeconds <= 0) throw new IllegalArgumentException("timeoutSeconds must be > 0");
        if (maxSampleBytes <= 0) throw new IllegalArgumentException("maxSampleBytes must be > 0");
        this.timeoutSeconds = timeoutSeconds;
        this.maxSampleBytes = maxSampleBytes;
    }

    @Override
    public TestRenderResultView execute(TestRenderTemplateVersionCommand cmd) {
        Objects.requireNonNull(cmd, "command");
        String sample = cmd.sampleDataJson();

        // [S7] kích thước data mẫu
        if (sample != null) {
            long bytes = sample.getBytes(StandardCharsets.UTF_8).length;
            if (bytes > maxSampleBytes) throw new SampleDataTooLargeException(bytes, maxSampleBytes);
            // [S6] cú pháp JSON
            try {
                objectMapper.readTree(sample);
            } catch (Exception ex) {
                throw new InvalidSampleDataException(ex.getMessage());
            }
        }

        TemplateId templateId = TemplateId.of(cmd.templateId());
        TemplateVersionId versionId = TemplateVersionId.of(cmd.versionId());
        ReportTemplate template = repository.findById(templateId)
                .orElseThrow(() -> new TemplateNotFoundException(templateId));
        TemplateVersion version = template.findVersion(versionId)
                .orElseThrow(() -> new TemplateVersionNotFoundException(templateId, versionId));

        // [S5] render với timeout (sandbox thời gian)
        ExecutorService executor = Executors.newSingleThreadExecutor();
        TemplateRenderPort.Rendered rendered;
        try {
            Future<TemplateRenderPort.Rendered> future = executor.submit(() ->
                    renderPort.render(version.storageKey().value(), sample, cmd.outputFormat()));
            try {
                rendered = future.get(timeoutSeconds, TimeUnit.SECONDS);
            } catch (TimeoutException te) {
                future.cancel(true);
                throw new TestRenderTimeoutException(timeoutSeconds);
            } catch (ExecutionException ee) {
                // [S2] compile lỗi / [S3] thiếu field -> lỗi từ engine.
                Throwable cause = ee.getCause() != null ? ee.getCause() : ee;
                throw new TestRenderFailedException(cause.getMessage());
            } catch (InterruptedException ie) {
                Thread.currentThread().interrupt();
                throw new TestRenderFailedException("bị gián đoạn: " + ie.getMessage());
            }
        } finally {
            executor.shutdownNow();
        }

        // [S1] thành công -> đánh dấu đã test render (cơ sở US-009 S2/S6). [S4] không lưu gì khác.
        template.markVersionTestRendered(versionId, Instant.now());
        repository.save(template);

        return new TestRenderResultView(cmd.outputFormat(), rendered.contentType(), rendered.content());
    }
}
