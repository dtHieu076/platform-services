package com.workflowplatform.core.platform.reporting.api;

import com.workflowplatform.core.platform.reporting.model.GeneratedReportFile;
import java.util.List;
import java.util.Map;

/** Technical file generator for tabular report projections. */
@FunctionalInterface
public interface ReportFileGenerator {
    GeneratedReportFile csv(String fileName, List<Map<String, Object>> rows);
}
