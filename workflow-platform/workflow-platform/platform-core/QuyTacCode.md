1. Không tạo file vô tội vạ, nghiệp vụ nào chung thì đặt chung class để dễ hiểu, nếu dùng chung nhiều nơi mới có lý do tách class.

=> Tiêu chí quyết định gộp hay tách (Trước khi đi từng cụm, tôi dùng 5 tiêu chí sau:)
1.1. Nên đặt trong Entity khi phương thức
Chỉ thay đổi hoặc kiểm tra trạng thái của chính entity.
Không cần repository.
Không gọi API ngoài.
Không cần lấy thêm entity khác từ DB.
Có thể unit test bằng cách new Entity(...) mà không mock dependency.
Ví dụ:
failure.startRemediation(now);
failure.markResolved(now);
failure.addAffectedInstance(instanceId);
failure.canTransitionTo(FailureStatus.VERIFYING);
1.2. Nên đặt trong Domain Value Object khi
Có nhiều trường luôn phải hợp lệ cùng nhau.
Có logic tính toán hoặc kiểm tra riêng.
Không có định danh và vòng đời độc lập.
Không cần lưu riêng bằng repository.
Ví dụ:
FailureDiagnosis
FailureImpact
AffectedInstances
RemediationScope
VerificationResult
1.3. Nên đặt trong Domain Service khi
Là nghiệp vụ thật nhưng liên quan từ hai aggregate trở lên.
Không thể gán tự nhiên cho một entity.
Vẫn không nên phụ thuộc trực tiếp framework hoặc HTTP.
1.4. Nên đặt trong Application Service khi
Phải load/save repository.
Phối hợp nhiều entity/service.
Điều khiển transaction.
Gọi external port, notification, LLM hoặc API.
Thực hiện use case hoàn chỉnh.
1.5. Nên giữ interface riêng khi
Có từ hai implementation thực tế trở lên.
Là boundary với DB, LLM, Zeebe, HTTP hoặc hệ thống ngoài.
Là Strategy có khả năng mở rộng.
Cần thay thế bằng fake trong test.

2. Luân tuân thủ theo cấu trúc thư mục java như sau: entity/dto,controller,service,impl, repository,...
3. dùng spring boot, tận dụng các anotation để code ngắn hơn
4. Đối với file service- luôn có interface
5. Không được comment
6. Không đặt tên thư mục có kí tự như - _ (ví dụ: bpmn-review).
7. Tất cả response đều bọc trong import com.workflowplatform.core.shared.web.ApiResponse;
ví dụ:
public ResponseEntity<ApiResponse<List<AgentSessionResponse>>> listPending(....);
chi tiết class ApiResponse:
package com.workflowplatform.core.shared.web;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ApiResponse<T> {
  private boolean success;
  private T data;
  private ErrorDetail error;
  private ResponseMeta meta;
  public static <T> ApiResponse<T> success(T data) {
    return ApiResponse.<T>builder().success(true).data(data).meta(ResponseMeta.now()).build();
  }
  public static <T> ApiResponse<T> failure(String code, String message) {
    return ApiResponse.<T>builder()
        .success(false)
        .error(ErrorDetail.builder().code(code).message(message).build())
        .meta(ResponseMeta.now())
        .build();
  }
  public static <T> ApiResponse<T> error(String code, String message) {
    return failure(code, message);
  }
}



# Engineering Coding Standards & Production Guidelines

Tài liệu này quy định các tiêu chuẩn viết code, quản lý hiệu năng, ghi log và thiết kế hệ thống cho các dịch vụ backend chịu tải cao, lấy cảm hứng từ kiến trúc của Apache Kafka, Temporal và Spring Boot.

---

## 1. Quy tắc Ghi Log & Observability (Logging & Metrics)

Nguyên tắc cốt lõi: **Tối đa hóa tỷ lệ Tín hiệu/Nhiễu (Signal-to-Noise Ratio). Không bao giờ để log rác làm chìm sự cố thật hoặc gây tốn chi phí lưu trữ.**

### 1.1. Phân cấp Log Level nghiêm ngặt
* **`INFO` (Mặc định trên Production):**
  * **Chỉ dùng** cho các sự kiện thay đổi trạng thái nghiệp vụ (State Transitions) hoặc vòng đời hệ thống quan trọng (ví dụ: khởi động service, tạo mới `FailureEntity`, mở lại sự cố `ESCALATED`, hoàn thành một batch **có xử lý dữ liệu**).
  * **Cấm tuyệt đối** ghi `INFO` trong các vòng lặp polling định kỳ khi không có dữ liệu mới (empty poll / heartbeat log). Nếu hệ thống nhàn rỗi, file log `INFO` phải đứng yên.
* **`DEBUG` / `TRACE`:**
  * Dùng cho luồng điều khiển (control flow), chi tiết từng bước quét, giá trị watermark, tham số đầu vào/đầu ra từng hàm.
  * Khi có tham số tốn chi phí tính toán (như stream/map list), bắt buộc bọc trong `if (log.isDebugEnabled())`.
* **`WARN` / `ERROR`:**
  * `WARN`: Lỗi có thể tự phục hồi hoặc lỗi cục bộ ở một item/detector không làm gián đoạn toàn hệ thống.
  * `ERROR`: Lỗi nghiêm trọng cần kỹ sư vận hành can thiệp ngay.
  * **Cấm nuốt Stack Trace:** Luôn truyền biến exception `ex` làm tham số cuối cùng của SLF4J (`log.warn("event_name key={}", val, ex)`), không chỉ in `ex.getMessage()`.

### 1.2. Định dạng Log & Thay thế bằng Metrics
* **Structured Logging (Logfmt):** Sử dụng tên sự kiện dạng `snake_case` ở đầu câu, theo sau là các cặp `key=value` dễ parse trên Datadog/Loki/ELK (ví dụ: `selfhealing_failure_detected failureId={} env={} type={}`).
* **Metrics thay cho Heartbeat Log:** Không ghi log `INFO` để chứng minh scheduler đang chạy. Hãy dùng Micrometer (`Counter`, `Timer`, `Gauge`) để đo số lần chạy, thời gian thực thi và số lượng item xử lý.

---

## 2. Hiệu năng, Bộ nhớ & Độ phức tạp (Performance & GC Pressure)

Trong môi trường JVM chạy liên tục, cấp phát bộ nhớ thừa trong các đường chạy nóng (hot paths) sẽ gây áp lực lên Garbage Collector (GC) và làm tăng độ trễ (latency).

* **Tránh khởi tạo object nặng trong vòng lặp:**
  * Các đối tượng tốn chi phí khởi tạo như `MessageDigest`, `ObjectMapper`, `Pattern` (Regex) phải được khai báo `static final` hoặc tái sử dụng qua `ThreadLocal`.
* **Kiểm soát cấp phát chuỗi (String Allocation):**
  * Dùng `StringBuilder` với dung lượng khởi tạo ước lượng (`new StringBuilder(128)`) khi ghép nhiều trường.
  * Kiểm tra điều kiện biên (như `null`, `isBlank()`, độ dài tối đa) trước khi chạy chuỗi Regex phức tạp.
* **Loại bỏ tính toán và Network I/O thừa:**
  * Không gọi xuống Database hoặc Cache/Redis để lấy dữ liệu nếu biến đó không được sử dụng trong nhánh logic hiện tại.
  * Tránh độ phức tạp $O(N^2)$ khi đối chiếu hai danh sách — luôn chuyển một danh sách sang `Set` hoặc `Map` ($O(1)$ lookup) trước khi duyệt.

---

## 3. Truy cập Database, Transaction & Concurrency

Cơ sở dữ liệu luôn là nút thắt cổ chai lớn nhất. Mọi thao tác I/O phải được thiết kế với giả định hệ thống đang chạy nhiều instance song song.

* **Giữ Transaction ngắn nhất có thể:**
  * Chỉ bọc `TransactionTemplate` hoặc `@Transactional` quanh các thao tác ghi DB. Tuyệt đối không đặt các lời gọi HTTP API bên ngoài, sleep, hoặc tính toán nặng bên trong transaction.
* **Tránh mẫu N+1 Queries & N Transactions:**
  * Khi xử lý danh sách lớn, ưu tiên gom nhóm (batching) để query `WHERE id IN (...)` một lần thay vì query lẻ tẻ từng phần tử.
* **An toàn khi chạy đa tiến trình (Multi-node Concurrency):**
  * Mọi `@Scheduled` job phải được bảo vệ bằng **Distributed Lock** (ví dụ: ShedLock) để đảm bảo tại một thời điểm chỉ có một pod thực thi.
  * **Idempotency (Tính lũy đẳng):** Không chỉ dựa vào kiểm tra `if (exists)` ở tầng code Java để chống trùng dữ liệu. Luôn kết hợp ràng buộc `UNIQUE` ở tầng Database để ngăn chặn Race Condition.

---

## 4. Cô lập lỗi & Khả năng phục hồi (Fault Isolation & Resilience)

Một thành phần phụ bị lỗi không được phép làm sập toàn bộ chu kỳ xử lý của hệ thống.

* **Fault Isolation:** Khi duyệt qua danh sách các thành phần độc lập (như từng `Environment` hoặc từng `SignalDetector`), phải cô lập `try-catch` cho từng phần tử. Lỗi ở một phần tử chỉ ghi log cảnh báo và bỏ qua để các phần tử khác tiếp tục chạy.
* **Bảo vệ mốc tiến trình (Watermark Safety):**
  * Watermark chỉ được cập nhật tiến tới (`maxOccurredAt >= since`), không bao giờ được lùi.
  * Áp dụng khoảng chồng lấn an toàn (Overlap Safety Window, ví dụ lùi lại 5 phút) khi đọc dữ liệu incremental để bù đắp độ trễ nhất quán cuối cùng (eventual consistency) từ các worker ghi dữ liệu muộn.

---

## 5. Cấu trúc Code & Tính dễ đọc (Clean Code & Maintainability)

Code được viết một lần nhưng được đọc hàng trăm lần. Cấu trúc code phải giảm thiểu tải nhận thức (Cognitive Load) cho người bảo trì.

* **Nguyên lý Đơn nhiệm (Single Responsibility) & Độ sâu lồng nhau:**
  * Mỗi hàm chỉ làm một việc ở một tầng trừu tượng.
  * Giữ độ sâu lồng nhau (`if` / `for` / `try`) **$\le 2$ cấp**. Nếu sâu hơn, hãy tách thành các hàm `private` có tên diễn đạt rõ ý nghĩa nghiệp vụ (ví dụ: `findExistingActiveFailure`, `reopenEscalatedFailure`).
* **Comment giải thích "TẠI SAO" (Why), không giải thích "CÁI GÌ" (What):**
  * **Không viết** comment mô tả lại cú pháp code hiển nhiên (ví dụ: `// Tìm theo fingerprint`).
  * **Bắt buộc viết** comment giải thích các quyết định thiết kế, các con số cấu hình đặc biệt (magic numbers), hoặc các ràng buộc nghiệp vụ ngầm (ví dụ: giải thích *tại sao* phải lùi watermark 5 phút).
* **Không hardcode chi tiết của tầng dưới vào tầng điều phối:**
  * Class điều phối (Orchestrator) chỉ làm việc qua interface chung (`SignalDetector`), không được tham chiếu trực tiếp đến enum hay logic riêng lẻ của một implementation cụ thể.

---

## Checklist tự kiểm tra trước khi tạo Pull Request (PR)

- [ ] Có dòng `log.info` nào nằm trong vòng lặp chạy định kỳ khi không có dữ liệu mới không?
- [ ] Tất cả các khối `catch` có truyền đủ biến exception `ex` để giữ nguyên stack trace không?
- [ ] Có lời gọi DB/Cache nào bị lặp lại vô ích hoặc nằm trong vòng lặp N+1 không?
- [ ] Các object nặng (`MessageDigest`, `Pattern`...) đã được tái sử dụng thay vì khởi tạo mới liên tục chưa?
- [ ] Độ sâu lồng nhau của các hàm có vượt quá 2–3 cấp không? Các con số đặc biệt đã có comment giải thích lý do chưa?
- [ ] Code này có an toàn nếu 2 server chạy đồng thời cùng một mili-giây không?


Hãy giúp tôi đóng gói tất cả
thành MỘT file HTML duy nhất có thể tải xuống dưới dạng .zip.

Yêu cầu kỹ thuật (BẮT BUỘC tuân thủ):
1. Dùng thư viện JSZip qua CDN:
   https://cdnjs.cloudflare.com/ajax/libs/jszip/3.10.1/jszip.min.js
2. Trong HTML có 1 object JS tên là `files` với:
   - key   = đường dẫn tương đối (VD: "Ten/A.java")
   - value = nội dung đầy đủ của file (dùng template literal `...`,
             escape ký tự ` và ${ nếu có).
3. Một nút bấm "Download <tên-project>.zip" để đóng gói và tải về.
   Bên trong ZIP phải có thư mục gốc là `<tên-project>/`.
4. Giao diện đơn giản, hiển thị danh sách file trước khi tải.
5. KHÔNG bỏ sót file nào, KHÔNG cắt gọt nội dung — tôi cần đầy đủ
   100% nội dung của từng file.

Hãy xuất ra đúng 1 khối code HTML hoàn chỉnh, không giải thích thêm.





package com.workflowplatform.core.selfhealing.agents.incident.detector;

import com.workflowplatform.core.selfhealing.domain.incident.entity.FailureEntity;
import com.workflowplatform.core.selfhealing.domain.incident.entity.FailureInstanceEntity;
import com.workflowplatform.core.selfhealing.domain.incident.entity.FailureTransitionEntity;
import com.workflowplatform.core.selfhealing.domain.incident.enums.FailureStatus;
import com.workflowplatform.core.selfhealing.domain.incident.enums.FailureType;
import com.workflowplatform.core.selfhealing.domain.incident.vo.DetectionSignal;
import com.workflowplatform.core.selfhealing.repository.FailureInstanceRepository;
import com.workflowplatform.core.selfhealing.repository.FailureRepository;
import com.workflowplatform.core.selfhealing.repository.FailureTransitionRepository;
import com.workflowplatform.core.shared.port.CachePort;
import com.workflowplatform.core.shared.port.ClockPort;
import com.workflowplatform.core.systemconfig.entity.EnvironmentEntity;
import com.workflowplatform.core.systemconfig.repository.EnvironmentRepository;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.time.Duration;
import java.time.Instant;
import java.util.HexFormat;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.regex.Pattern;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionTemplate;

@Slf4j
@Service
@RequiredArgsConstructor
public class FailureDetector {

  private static final List<FailureStatus> ACTIVE_STATUSES =
      List.of(
          FailureStatus.DETECTED,
          FailureStatus.INVESTIGATING,
          FailureStatus.AWAITING_APPROVAL,
          FailureStatus.REMEDIATING,
          FailureStatus.VERIFYING,
          FailureStatus.ESCALATED);

  private static final Duration WATERMARK_OVERLAP_SAFETY_WINDOW = Duration.ofMinutes(5);
  private static final Duration WATERMARK_TTL = Duration.ofHours(24);
  private static final int MAX_NORMALIZED_LENGTH = 500;

  private static final Pattern UUID_PATTERN =
      Pattern.compile(
          "[0-9a-fA-F]{8}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{12}");
  private static final Pattern ISO_TIMESTAMP_PATTERN =
      Pattern.compile(
          "\\d{4}-\\d{2}-\\d{2}[T ]\\d{2}:\\d{2}:\\d{2}(\\.\\d+)?(Z|[+-]\\d{2}:?\\d{2})?");
  private static final Pattern UNIX_TS_PATTERN = Pattern.compile("\\b1[6-9]\\d{11}\\b");
  private static final Pattern ABSOLUTE_PATH_PATTERN = Pattern.compile("(/[\\w.\\-]+){3,}");
  private static final Pattern LONG_NUMBER_PATTERN = Pattern.compile("\\b\\d{4,}\\b");
  private static final Pattern WHITESPACE_PATTERN = Pattern.compile("\\s+");

  /**
   * Tái sử dụng instance MessageDigest trên từng Thread để tránh chi phí tra cứu
   * Security Provider (có khóa đồng bộ synchronized bên trong JDK) ở đường chạy nóng.
   */
  private static final ThreadLocal<MessageDigest> SHA256_DIGEST =
      ThreadLocal.withInitial(
          () -> {
            try {
              return MessageDigest.getInstance("SHA-256");
            } catch (Exception e) {
              throw new IllegalStateException("FINGERPRINT_HASH_UNAVAILABLE", e);
            }
          });

  private final List<SignalDetector> detectors;
  private final FailureRepository failures;
  private final FailureInstanceRepository instances;
  private final FailureTransitionRepository transitions;
  private final TransactionTemplate txTemplate;
  private final CachePort cache;
  private final ClockPort clock;
  private final EnvironmentRepository environments;

  @Value("${platform.selfhealing.detection.lookback-minutes:30}")
  private int lookbackMinutes;

  /**
   * Quét định kỳ tất cả môi trường để phát hiện và gom nhóm sự cố.
   *
   * <p>Lưu ý vận hành: Nếu triển khai nhiều pod/instance chạy song song, cần bọc method này
   * bằng Distributed Lock (ví dụ ShedLock) để tránh race condition khi cập nhật watermark
   * hoặc tạo trùng bản ghi FailureEntity.
   */
  @Scheduled(fixedDelayString = "${platform.selfhealing.detection.poll-interval-ms:60000}")
  public void runOnce() {
    var envs = environments.findAll();
    if (envs.isEmpty()) {
      return;
    }

    if (log.isDebugEnabled()) {
      log.debug("selfhealing_detection_start now={} envCount={}", clock.now(), envs.size());
    }

    int totalSignalsProcessed = 0;
    for (EnvironmentEntity env : envs) {
      try {
        totalSignalsProcessed += detectForEnvironment(env.getId());
      } catch (RuntimeException ex) {
        log.error("selfhealing_detection_env_failed env={}", env.getId(), ex);
      }
    }

    // Chỉ ghi INFO khi chu kỳ quét thực sự xử lý được dữ liệu, giữ log Production sạch sẽ
    if (totalSignalsProcessed > 0) {
      log.info(
          "selfhealing_detection_completed envCount={} signalsProcessed={}",
          envs.size(),
          totalSignalsProcessed);
    }
  }

  private int detectForEnvironment(UUID envId) {
    Instant now = clock.now();
    int envSignalsProcessed = 0;

    for (SignalDetector detector : detectors) {
      envSignalsProcessed += runSingleDetector(envId, detector, now);
    }
    return envSignalsProcessed;
  }

  private int runSingleDetector(UUID envId, SignalDetector detector, Instant now) {
    try {
      Instant since = resolveSince(envId, detector.type(), now);
      log.trace("selfhealing_detector_scan env={} type={} since={}", envId, detector.type(), since);

      List<DetectionSignal> signals = detector.detect(envId, since);
      if (signals.isEmpty()) {
        updateWatermark(envId, detector.type(), since);
        return 0;
      }

      int successCount = 0;
      Instant maxOccurredAt = since;

      for (DetectionSignal signal : signals) {
        try {
          ingestSignal(signal, now);
          successCount++;

          if (signal.occurredAt() != null && signal.occurredAt().isAfter(maxOccurredAt)) {
            maxOccurredAt = signal.occurredAt();
          }
        } catch (RuntimeException ex) {
          // Lỗi 1 signal không chặn các signal còn lại trong cùng batch
          log.warn(
              "selfhealing_group_signal_failed env={} type={} instanceId={}",
              envId,
              detector.type(),
              signal.processInstanceId(),
              ex);
        }
      }

      // Đảm bảo watermark chỉ tiến tới hoặc giữ nguyên, không bao giờ lùi
      updateWatermark(envId, detector.type(), maxOccurredAt);
      return successCount;

    } catch (RuntimeException ex) {
      // Fault isolation: Lỗi ở 1 detector không làm gián đoạn các detector khác
      log.warn("selfhealing_detector_failed env={} type={}", envId, detector.type(), ex);
      return 0;
    }
  }

  // ─────────────────────────────────────────────────────────────
  // Signal Ingestion & Grouping
  // ─────────────────────────────────────────────────────────────

  private void ingestSignal(DetectionSignal signal, Instant now) {
    String fp = fingerprint(signal);

    txTemplate.executeWithoutResult(
        status -> {
          FailureEntity failure =
              findExistingActiveFailure(signal, fp)
                  .orElseGet(() -> createNewFailure(signal, fp, now));

          if (failure.getStatus() == FailureStatus.ESCALATED) {
            reopenEscalatedFailure(failure, fp, now);
          }

          attachAffectedInstance(failure, signal, now);
        });
  }

  private Optional<FailureEntity> findExistingActiveFailure(DetectionSignal signal, String fp) {
    // Ưu tiên 1: Gom nhóm theo cùng chữ ký lỗi (fingerprint)
    Optional<FailureEntity> byFp =
        failures.findFirstByFingerprintAndStatusInOrderByDetectedAtDesc(fp, ACTIVE_STATUSES);
    if (byFp.isPresent()) {
      return byFp;
    }

    // Ưu tiên 2: Nếu không khớp fingerprint, gom theo cùng (env, processInstance, element)
    if (signal.processInstanceId() == null) {
      return Optional.empty();
    }

    return failures
        .findActiveByInstanceAndElement(
            signal.environmentId(),
            signal.processInstanceId(),
            signal.elementId(),
            ACTIVE_STATUSES)
        .stream()
        .findFirst();
  }

  private FailureEntity createNewFailure(DetectionSignal signal, String fp, Instant now) {
    FailureEntity created =
        failures.save(
            FailureEntity.createNew(
                signal.environmentId(),
                fp,
                signal.type(),
                signal.severity(),
                signal.processDefinitionId(),
                signal.processDefinitionVersion(),
                signal.elementId(),
                signal.jobType(),
                signal.errorCode(),
                signal.rawErrorMessage(),
                null,
                null,
                null,
                now));

    transitions.save(
        FailureTransitionEntity.create(
            created.getId(),
            null,
            FailureStatus.DETECTED,
            "auto-detected " + signal.type(),
            null,
            "SYSTEM",
            now));

    log.info(
        "selfhealing_failure_detected failureId={} env={} type={} severity={} elementId={} fingerprint={}",
        created.getId(),
        signal.environmentId(),
        signal.type(),
        signal.severity(),
        signal.elementId(),
        fp);

    return created;
  }

  private void reopenEscalatedFailure(FailureEntity failure, String fp, Instant now) {
    failure.reopen(now);
    failures.save(failure);
    transitions.save(
        FailureTransitionEntity.create(
            failure.getId(),
            FailureStatus.ESCALATED,
            FailureStatus.DETECTED,
            "new signal for escalated failure -> re-triage",
            null,
            "SYSTEM",
            now));

    log.info(
        "selfhealing_failure_reopened failureId={} env={} fingerprint={} reason=new_signal",
        failure.getId(),
        failure.getEnvironmentId(),
        fp);
  }

  private void attachAffectedInstance(FailureEntity failure, DetectionSignal signal, Instant now) {
    if (signal.processInstanceId() == null) {
      failures.save(failure);
      return;
    }

    failure.addAffectedInstance(signal.processInstanceId());
    failures.save(failure);

    instances
        .findByFailureIdAndProcessInstanceId(failure.getId(), signal.processInstanceId())
        .orElseGet(
            () ->
                instances.save(
                    FailureInstanceEntity.create(
                        failure.getId(),
                        signal.processInstanceId(),
                        signal.evidenceSummary(),
                        now)));
  }

  // ─────────────────────────────────────────────────────────────
  // Fingerprint — Chuẩn hóa và băm SHA-256 định danh lỗi
  // ─────────────────────────────────────────────────────────────

  private static String fingerprint(DetectionSignal s) {
    StringBuilder sb = new StringBuilder(128);
    sb.append(s.environmentId()).append('|');
    sb.append(s.type()).append('|');
    sb.append(nullSafe(s.elementId())).append('|');
    sb.append(nullSafe(s.jobType())).append('|');
    sb.append(nullSafe(s.processDefinitionId())).append('|');
    sb.append(nullSafe(s.processDefinitionVersion())).append('|');
    sb.append(nullSafe(s.normalizedErrorClass())).append('|');
    sb.append(normalizeMessage(s.rawErrorMessage()));
    return sha256Hex(sb.toString());
  }

  /**
   * Loại bỏ các thành phần biến động động (UUID, timestamp, đường dẫn tuyệt đối, số dài)
   * để các lỗi cùng bản chất gom về cùng một fingerprint.
   */
  private static String normalizeMessage(String rawMessage) {
    if (rawMessage == null || rawMessage.isBlank()) {
      return "";
    }
    String s = rawMessage;
    s = UUID_PATTERN.matcher(s).replaceAll("<UUID>");
    s = ISO_TIMESTAMP_PATTERN.matcher(s).replaceAll("<TS>");
    s = UNIX_TS_PATTERN.matcher(s).replaceAll("<TS>");
    s = ABSOLUTE_PATH_PATTERN.matcher(s).replaceAll("<PATH>");
    s = LONG_NUMBER_PATTERN.matcher(s).replaceAll("<N>");
    s = WHITESPACE_PATTERN.matcher(s).replaceAll(" ").trim();
    return s.length() > MAX_NORMALIZED_LENGTH ? s.substring(0, MAX_NORMALIZED_LENGTH) : s;
  }

  private static String nullSafe(Object v) {
    return v == null ? "" : String.valueOf(v);
  }

  private static String sha256Hex(String input) {
    MessageDigest digest = SHA256_DIGEST.get();
    digest.reset();
    byte[] hash = digest.digest(input.getBytes(StandardCharsets.UTF_8));
    return HexFormat.of().formatHex(hash);
  }

  // ─────────────────────────────────────────────────────────────
  // Watermark — Mốc quét incremental theo (env, detector type)
  // ─────────────────────────────────────────────────────────────

  private Instant resolveSince(UUID envId, FailureType type, Instant now) {
    return cache
        .get(watermarkKey(envId, type), String.class)
        .map(Instant::parse)
        // Lùi lại 5 phút (overlap window) để bù đắp độ trễ ghi dữ liệu (eventual consistency)
        // từ các worker, tránh bỏ sót các signal đến muộn sát mốc watermark.
        .map(t -> t.minus(WATERMARK_OVERLAP_SAFETY_WINDOW))
        .orElseGet(() -> now.minusSeconds((long) lookbackMinutes * 60L));
  }

  private void updateWatermark(UUID envId, FailureType type, Instant watermark) {
    cache.put(watermarkKey(envId, type), watermark.toString(), WATERMARK_TTL);
  }

  private static String watermarkKey(UUID envId, FailureType type) {
    return "selfhealing:watermark:" + envId + ":" + type;
  }
}