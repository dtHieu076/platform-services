package com.workflowplatform.core.platform.reporting.adapter;

import com.workflowplatform.core.platform.reporting.api.ReportFileGenerator;
import com.workflowplatform.core.platform.reporting.model.GeneratedReportFile;
import java.nio.charset.StandardCharsets;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;

/** RFC-4180-style CSV generator for tabular report projections. */
public final class CsvReportFileGenerator implements ReportFileGenerator {
    private static final String CONTENT_TYPE = "text/csv;charset=UTF-8";
    private static final String DEFAULT_FILE_NAME = "report.csv";
    private static final String CRLF = "\r\n";

    @Override
    public GeneratedReportFile csv(String fileName, List<Map<String, Object>> rows) {
        List<Map<String, Object>> safeRows = rows == null
                ? List.of()
                : rows.stream().map(row -> Map.copyOf(Objects.requireNonNull(row, "row"))).toList();

        LinkedHashSet<String> headers = new LinkedHashSet<>();
        safeRows.forEach(row -> headers.addAll(row.keySet()));

        StringBuilder csv = new StringBuilder("\uFEFF");
        csv.append(headers.stream().map(this::escape).collect(Collectors.joining(","))).append(CRLF);
        for (Map<String, Object> row : safeRows) {
            csv.append(headers.stream()
                    .map(header -> escape(row.get(header)))
                    .collect(Collectors.joining(",")))
                    .append(CRLF);
        }

        return new GeneratedReportFile(
                normalizeFileName(fileName),
                CONTENT_TYPE,
                csv.toString().getBytes(StandardCharsets.UTF_8));
    }

    private String normalizeFileName(String fileName) {
        if (fileName == null || fileName.isBlank()) {
            return DEFAULT_FILE_NAME;
        }
        String normalized = fileName.trim();
        return normalized.toLowerCase(java.util.Locale.ROOT).endsWith(".csv")
                ? normalized
                : normalized + ".csv";
    }

    private String escape(Object value) {
        String text = value == null ? "" : String.valueOf(value);
        String formulaSafe = preventSpreadsheetFormula(text);
        return "\"" + formulaSafe.replace("\"", "\"\"") + "\"";
    }

    private String preventSpreadsheetFormula(String value) {
        if (value.isEmpty()) {
            return value;
        }
        char first = value.charAt(0);
        return first == '=' || first == '+' || first == '-' || first == '@'
                ? "'" + value
                : value;
    }
}
