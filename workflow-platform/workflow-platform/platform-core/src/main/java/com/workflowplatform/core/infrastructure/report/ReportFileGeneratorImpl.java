package com.workflowplatform.core.infrastructure.report;

import com.workflowplatform.core.common.exception.BusinessException;
import com.workflowplatform.core.common.exception.ErrorCode;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.io.BufferedWriter;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Instant;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/** Default implementation of {@link ReportFileGenerator} writing plain CSV files to a configured directory. */
@Service
public class ReportFileGeneratorImpl implements ReportFileGenerator {

    private final Path outputDirectory;

    public ReportFileGeneratorImpl(@Value("${platform.reports.output-dir:/tmp/platform-reports}") String outputDir) {
        this.outputDirectory = Path.of(outputDir);
    }

    @Override
    public String generateCsv(String fileNamePrefix, List<Map<String, Object>> rows) {
        try {
            // Step 1: ensure the output directory exists
            Files.createDirectories(outputDirectory);

            // Step 2: build the file path with a unique timestamp suffix
            String fileName = fileNamePrefix + "-" + Instant.now().toEpochMilli() + ".csv";
            Path filePath = outputDirectory.resolve(fileName);

            // Step 3: collect the union of all column headers, preserving first-seen order
            Set<String> headers = new LinkedHashSet<>();
            rows.forEach(row -> headers.addAll(row.keySet()));

            // Step 4: write the header row followed by one row per record
            try (BufferedWriter writer = Files.newBufferedWriter(filePath)) {
                writer.write(String.join(",", headers));
                writer.newLine();
                for (Map<String, Object> row : rows) {
                    StringBuilder line = new StringBuilder();
                    boolean first = true;
                    for (String header : headers) {
                        if (!first) line.append(',');
                        Object value = row.get(header);
                        line.append(escapeCsv(value == null ? "" : value.toString()));
                        first = false;
                    }
                    writer.write(line.toString());
                    writer.newLine();
                }
            }

            return filePath.toAbsolutePath().toString();
        } catch (IOException ex) {
            throw BusinessException.of(ErrorCode.INTERNAL_ERROR, "Failed to generate report file: " + ex.getMessage());
        }
    }

    private String escapeCsv(String value) {
        // Step 1: quote any value containing a comma, quote or newline, doubling embedded quotes
        if (value.contains(",") || value.contains("\"") || value.contains("\n")) {
            return "\"" + value.replace("\"", "\"\"") + "\"";
        }
        return value;
    }
}
