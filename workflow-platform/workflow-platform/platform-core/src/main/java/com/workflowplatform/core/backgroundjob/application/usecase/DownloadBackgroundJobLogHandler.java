package com.workflowplatform.core.backgroundjob.application.usecase;

import com.workflowplatform.core.backgroundjob.application.port.in.DownloadBackgroundJobLogUseCase;
import com.workflowplatform.core.backgroundjob.application.port.out.*;
import com.workflowplatform.core.shared.application.error.*;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
@RequiredArgsConstructor
public class DownloadBackgroundJobLogHandler implements DownloadBackgroundJobLogUseCase {

  private final BackgroundJobRepositoryPort jobs;
  private final BackgroundJobItemQueryPort items;

  public void writeCsv(UUID id, OutputStream out) throws IOException {
    if (jobs.findById(id).isEmpty())
      throw BusinessException.of(ErrorCode.VALIDATION_ERROR, "Không tìm thấy tác vụ chạy nền");

    try (var w = new BufferedWriter(new OutputStreamWriter(out, StandardCharsets.UTF_8));
        var stream = items.streamByJobId(id)) {

      w.write("itemId,itemKey,status,errorMessage,processedAt");
      w.newLine();

      stream.forEach(
          x -> {
            try {
              String err =
                  x.errorMessage() == null
                      ? ""
                      : "\"" + x.errorMessage().replace("\"", "\"\"") + "\"";
              w.write(
                  String.format(
                      "%s,%s,%s,%s,%s", x.id(), x.itemKey(), x.status(), err, x.processedAt()));
              w.newLine();
            } catch (IOException e) {
              throw new UncheckedIOException(e);
            }
          });

      w.flush();
    } catch (UncheckedIOException e) {
      throw e.getCause();
    }
  }
}
