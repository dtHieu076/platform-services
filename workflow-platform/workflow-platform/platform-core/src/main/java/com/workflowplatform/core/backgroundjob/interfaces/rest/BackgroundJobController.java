package com.workflowplatform.core.backgroundjob.interfaces.rest;

import com.workflowplatform.core.backgroundjob.application.command.CreateBackgroundJobCommand;
import com.workflowplatform.core.backgroundjob.application.port.in.CancelBackgroundJobUseCase;
import com.workflowplatform.core.backgroundjob.application.port.in.CreateBackgroundJobUseCase;
import com.workflowplatform.core.backgroundjob.application.port.in.DownloadBackgroundJobLogUseCase;
import com.workflowplatform.core.backgroundjob.application.port.in.GetBackgroundJobUseCase;
import com.workflowplatform.core.backgroundjob.application.port.in.ListBackgroundJobsUseCase;
import com.workflowplatform.core.backgroundjob.application.query.ListBackgroundJobsQuery;
import com.workflowplatform.core.backgroundjob.domain.valueobject.BackgroundJobType;
import com.workflowplatform.core.backgroundjob.interfaces.rest.request.CreateBackgroundJobRequest;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.mvc.method.annotation.StreamingResponseBody;
import java.time.Instant;
import java.util.Map;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/background-jobs")
public class BackgroundJobController {
    private final CreateBackgroundJobUseCase create;
    private final GetBackgroundJobUseCase get;
    private final ListBackgroundJobsUseCase list;
    private final CancelBackgroundJobUseCase cancel;
    private final DownloadBackgroundJobLogUseCase download;

    public BackgroundJobController(
            CreateBackgroundJobUseCase create,
            GetBackgroundJobUseCase get,
            ListBackgroundJobsUseCase list,
            CancelBackgroundJobUseCase cancel,
            DownloadBackgroundJobLogUseCase download) {
        this.create = create;
        this.get = get;
        this.list = list;
        this.cancel = cancel;
        this.download = download;
    }

    @PostMapping
    public ResponseEntity<?> create(@RequestBody CreateBackgroundJobRequest request) {
        var command = new CreateBackgroundJobCommand(
                new BackgroundJobType(request.jobType()),
                request.payload() == null ? Map.of() : request.payload(),
                new UUID(0L, 0L),
                Instant.now());
        return ResponseEntity.status(HttpStatus.CREATED).body(create.create(command));
    }

    @GetMapping("/{id}")
    public ResponseEntity<?> get(@PathVariable UUID id) {
        return ResponseEntity.ok(get.getById(id));
    }

    @GetMapping
    public ResponseEntity<?> list(
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "20") int pageSize,
            @RequestParam(required = false) String status,
            @RequestParam(required = false) String jobType,
            @RequestParam(required = false) String createdByEmail,
            @RequestParam(required = false) Instant createdAfter,
            @RequestParam(required = false) Instant createdBefore,
            @RequestParam(defaultValue = "createdAt") String sortBy,
            @RequestParam(defaultValue = "desc") String sortDir) {
        return ResponseEntity.ok(list.execute(new ListBackgroundJobsQuery(
                page, pageSize, status, jobType, createdByEmail, createdAfter, createdBefore, sortBy, sortDir)));
    }

    @PostMapping("/{id}/cancel")
    public ResponseEntity<?> cancel(@PathVariable UUID id) {
        cancel.cancel(id);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/{id}/log.csv")
    public ResponseEntity<StreamingResponseBody> log(@PathVariable UUID id) {
        StreamingResponseBody body = outputStream -> download.writeCsv(id, outputStream);
        return ResponseEntity.ok().contentType(MediaType.TEXT_PLAIN).body(body);
    }
}
