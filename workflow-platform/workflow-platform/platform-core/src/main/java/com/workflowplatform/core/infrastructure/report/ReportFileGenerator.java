package com.workflowplatform.core.infrastructure.report;

import java.util.List;
import java.util.Map;

/** Generates downloadable CSV report files from tabular data (UC-58). */
public interface ReportFileGenerator {

    /**
     * Writes rows to a CSV file on local disk and returns the absolute path.
     * Each map key is used as the column header on the first row.
     */
    String generateCsv(String fileNamePrefix, List<Map<String, Object>> rows);
}
