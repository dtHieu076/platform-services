package com.reportplatform.core.job.service;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import com.reportplatform.core.job.entity.ReportJobEntity;
import com.reportplatform.core.job.repository.ReportJobRepository;
import com.reportplatform.core.job.repository.ReportResultRepository;

@Service
@RequiredArgsConstructor
public class RenderService {

    private final ReportJobRepository reportJobRepository;
    private final ReportResultRepository reportResultRepository;
    // private final JasperCompileService jasperCompileService;
    // private final JasperFillService jasperFillService;
    // private final JasperExportService jasperExportService;
    // private final StorageService storageService;

    /**
     * PRE-CONDITIONS:
     * - Job exists with data resolved
     * - Template exists and compiles
     *
     * STEP 1: Transition job to RENDERING
     * STEP 2: Compile template (use cache if checksum unchanged)
     * STEP 3: Fill report with data
     * STEP 4: Export to output format
     * STEP 5: Upload result to object storage
     * STEP 6: Save report_result with TTL
     * STEP 7: Transition job to SUCCESS
     * STEP 8: Send webhook if configured
     *
     * POST-CONDITIONS:
     * - Result is stored in object storage
     * - Job status is SUCCESS
     *
     * EXCEPTIONS:
     * - RENDER_001: Compile failed (422 RENDER_FAILED)
     * - RENDER_002: Fill failed (422 RENDER_FAILED)
     * - RENDER_003: Export failed (422 RENDER_FAILED)
     * - RENDER_004: Storage upload failed -> triggers retry
     */
    @Transactional
    public void render(ReportJobEntity job) {
        throw new UnsupportedOperationException("pending");
    }
}
