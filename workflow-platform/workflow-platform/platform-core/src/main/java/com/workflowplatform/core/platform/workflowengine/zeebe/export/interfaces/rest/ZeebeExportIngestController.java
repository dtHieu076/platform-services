package com.workflowplatform.core.platform.workflowengine.zeebe.export.interfaces.rest;

import com.workflowplatform.core.platform.workflowengine.zeebe.export.application.command.IngestZeebeRecordBatchCommand;
import com.workflowplatform.core.platform.workflowengine.zeebe.export.application.port.in.IngestZeebeRecordBatchUseCase;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/ingest")
public class ZeebeExportIngestController {
    private final IngestZeebeRecordBatchUseCase ingest;

    public ZeebeExportIngestController(IngestZeebeRecordBatchUseCase ingest) {
        this.ingest = ingest;
    }

    @PostMapping
    public ResponseEntity<?> ingest(@RequestBody String payload, @RequestHeader(value = "X-Signature", required = false) String signature) {
        return ResponseEntity.accepted().body(ingest.execute(new IngestZeebeRecordBatchCommand(payload, signature)));
    }
}
