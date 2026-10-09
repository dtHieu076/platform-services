package com.workflowplatform.sdk.api.model;

import com.workflowplatform.sdk.api.exception.MissingVariableException;
import com.workflowplatform.sdk.api.exception.VariableTypeException;
import com.workflowplatform.sdk.api.transport.VariableConverter;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;

public final class Job {

  // -----------------------------------------------------------------
  // Các field metadata
  // -----------------------------------------------------------------

  private final JobKey jobKey;
  private final String topicName;
  private final String processInstanceId;
  private final String processKey;
  private final Integer processVersion;
  private final String elementId;
  private final String elementName;
  private final Long elementInstanceKey;
  private final Instant deadline;
  private final Integer retryCount;
  private final String correlationId;
  private final Map<String, Object> variables;
  private final VariableConverter converter;

  // -----------------------------------------------------------------
  // Khởi tạo
  // -----------------------------------------------------------------

  private Job(Builder b) {
    // jobKey và topicName là bắt buộc, thiếu là lỗi ngay.
    this.jobKey = Objects.requireNonNull(b.jobKey, "jobKey must not be null");
    this.topicName = Objects.requireNonNull(b.topicName, "topicName must not be null");
    this.processInstanceId = b.processInstanceId;
    this.processKey = b.processKey;
    this.processVersion = b.processVersion;
    this.elementId = b.elementId;
    this.elementName = b.elementName;
    this.elementInstanceKey = b.elementInstanceKey;
    this.deadline = b.deadline;
    this.retryCount = b.retryCount;
    this.correlationId = b.correlationId;
    // Map biến luôn là immutable và không bao giờ null. Nếu không có biến thì dùng map rỗng.
    this.variables =
        b.variables == null || b.variables.isEmpty()
            ? Collections.emptyMap()
            : Collections.unmodifiableMap(new LinkedHashMap<>(b.variables));
    this.converter = b.converter;
  }

  /** Tạo builder mới để dựng Job. */
  public static Builder builder() {
    return new Builder();
  }

  // -----------------------------------------------------------------
  // Nhóm 1: Metadata định danh job
  // -----------------------------------------------------------------

  /** Trả về JobKey — wrapper an toàn kiểu cho ID job của Zeebe. */
  public JobKey getJobKey() {
    return jobKey;
  }

  /** Trả về topic (còn gọi là job type bên Zeebe) mà job này được kích hoạt. */
  public String getTopicName() {
    return topicName;
  }

  /**
   * Trả về ID process instance do Platform sinh ra, hoặc null nếu job không gắn với instance nào
   * (rất hiếm, thường chỉ gặp trong test).
   */
  public String getProcessInstanceId() {
    return processInstanceId;
  }

  /** Trả về ID process BPMN (ví dụ "order-flow"), hoặc null nếu không biết. */
  public String getProcessKey() {
    return processKey;
  }

  /** Trả về version của process đã deploy, hoặc null nếu không biết. */
  public Integer getProcessVersion() {
    return processVersion;
  }

  /**
   * Trả về ID của element BPMN (Service Task) đã sinh ra job này, ví dụ "Task_ProcessPayment". Với
   * job thật thì field này không bao giờ null.
   */
  public String getElementId() {
    return elementId;
  }

  /** Trả về tên hiển thị của element BPMN, hoặc null nếu BPMN không đặt tên. */
  public String getElementName() {
    return elementName;
  }

  /**
   * Trả về element instance key của Zeebe. Chỉ dùng trong trường hợp nâng cao, ví dụ khi handler
   * muốn ghi đè biến (US-021) ở phạm vi element instance thay vì process instance.
   */
  public Long getElementInstanceKey() {
    return elementInstanceKey;
  }

  // -----------------------------------------------------------------
  // Nhóm 2: Ngữ cảnh thực thi
  // -----------------------------------------------------------------

  /**
   * Trả về hạn chót mà handler phải gọi complete/fail/throwBpmnError. Nếu quá hạn này, Zeebe sẽ
   * giải phóng lock và worker khác có thể nhặt job lên.
   *
   * <p>Handler chạy lâu hơn timeout cấu hình của topic nên phối hợp với heartbeat loop (US-048) để
   * gia hạn deadline.
   */
  public Instant getDeadline() {
    return deadline;
  }

  /** Trả về số lần job này đã bị retry, hoặc null nếu không biết. */
  public Integer getRetryCount() {
    return retryCount;
  }

  /**
   * Trả về correlation ID gắn với job, hoặc null nếu không có.
   *
   * <p>SDK tự động bind giá trị này vào {@link CorrelationContext} trước khi gọi handler, nên đa số
   * trường hợp không cần đọc trực tiếp. Chỉ cần đọc khi handler muốn gắn nó vào một HTTP call không
   * đi qua HTTP client của SDK.
   */
  public String getCorrelationId() {
    return correlationId;
  }

  // -----------------------------------------------------------------
  // Nhóm 3: Biến — truy cập thô
  // -----------------------------------------------------------------

  /**
   * Trả về toàn bộ map biến (không bao giờ null, có thể rỗng, luôn immutable). Nên dùng các helper
   * type-safe bên dưới khi cần lấy biến theo tên.
   */
  public Map<String, Object> getVariables() {
    return variables;
  }

  /** Trả về true nếu job có biến này, kể cả khi giá trị của nó là null. */
  public boolean hasVariable(String name) {
    return variables.containsKey(name);
  }

  // -----------------------------------------------------------------
  // Nhóm 4: Biến — bắt buộc (thiếu là throw)
  // -----------------------------------------------------------------

  public String getStringRequired(String name) {
    return getVariableRequired(name, String.class);
  }

  public Long getLongRequired(String name) {
    return getVariableRequired(name, Long.class);
  }

  public Integer getIntegerRequired(String name) {
    return getVariableRequired(name, Integer.class);
  }

  public Boolean getBooleanRequired(String name) {
    return getVariableRequired(name, Boolean.class);
  }

  public BigDecimal getBigDecimalRequired(String name) {
    return getVariableRequired(name, BigDecimal.class);
  }

  public Instant getInstantRequired(String name) {
    return getVariableRequired(name, Instant.class);
  }

  public LocalDate getLocalDateRequired(String name) {
    return getVariableRequired(name, LocalDate.class);
  }

  public LocalDateTime getLocalDateTimeRequired(String name) {
    return getVariableRequired(name, LocalDateTime.class);
  }

  /**
   * Trả về biến theo tên đã được ép sang kiểu chỉ định, throw nếu biến không tồn tại hoặc ép kiểu
   * thất bại. Đây là điểm mở rộng mà mọi helper {@code getXxxRequired} gọi vào; gọi trực tiếp khi
   * cần enum hoặc kiểu khác không có sẵn shortcut.
   */
  public <T> T getVariableRequired(String name, Class<T> type) {
    Objects.requireNonNull(name, "variable name must not be null");
    Objects.requireNonNull(type, "type must not be null");
    if (!variables.containsKey(name)) {
      throw new MissingVariableException(
          name,
          /* handlerName */ null,
          /* parameterName */ null,
          variables.keySet().stream().toList(),
          jobKey.asLong(),
          "Required variable '"
              + name
              + "' is missing on job "
              + jobKey.asLong()
              + ". Available: "
              + variables.keySet());
    }
    Object raw = variables.get(name);
    return coerce(name, raw, type);
  }

  // -----------------------------------------------------------------
  // Nhóm 5: Biến — tùy chọn (thiếu thì dùng default)
  // -----------------------------------------------------------------

  public String getString(String name, String defaultValue) {
    return getVariable(name, String.class, defaultValue);
  }

  public Long getLong(String name, Long defaultValue) {
    return getVariable(name, Long.class, defaultValue);
  }

  public Integer getInteger(String name, Integer defaultValue) {
    return getVariable(name, Integer.class, defaultValue);
  }

  public Boolean getBoolean(String name, Boolean defaultValue) {
    return getVariable(name, Boolean.class, defaultValue);
  }

  public BigDecimal getBigDecimal(String name, BigDecimal defaultValue) {
    return getVariable(name, BigDecimal.class, defaultValue);
  }

  /**
   * Trả về biến theo tên đã ép sang kiểu chỉ định, hoặc trả default nếu biến không tồn tại. Nếu
   * biến có mặt nhưng ép kiểu thất bại thì vẫn throw {@link VariableTypeException} — default chỉ áp
   * dụng cho trường hợp biến bị thiếu.
   */
  public <T> T getVariable(String name, Class<T> type, T defaultValue) {
    Objects.requireNonNull(name, "variable name must not be null");
    Objects.requireNonNull(type, "type must not be null");
    if (!variables.containsKey(name)) {
      return defaultValue;
    }
    Object raw = variables.get(name);
    if (raw == null) {
      return defaultValue;
    }
    return coerce(name, raw, type);
  }

  // -----------------------------------------------------------------
  // Nhóm 6: Biến — deserialize thành POJO
  // -----------------------------------------------------------------

  /**
   * Deserialize toàn bộ map biến thành instance của class POJO chỉ định (US-055).
   *
   * <p>Cần có {@link VariableConverter} đã được đăng ký trên job (SDK tự làm việc này với job thật;
   * unit test muốn dùng method này thì phải tự cấp converter qua {@link
   * Builder#converter(VariableConverter)}).
   *
   * @throws IllegalStateException nếu chưa có converter nào được đăng ký
   * @throws VariableTypeException nếu map không thể chuyển đổi được
   */
  public <T> T getAs(Class<T> pojoType) {
    Objects.requireNonNull(pojoType, "pojoType must not be null");
    requireConverter();
    try {
      return converter.convert(variables, pojoType);
    } catch (RuntimeException ex) {
      throw new VariableTypeException(
          /* variableName */ "<root>",
          /* receivedValue */ variables,
          /* expectedType */ pojoType,
          /* handlerName */ null,
          jobKey.asLong(),
          "Cannot deserialize variables to "
              + pojoType.getSimpleName()
              + " on job "
              + jobKey.asLong()
              + ": "
              + ex.getMessage(),
          ex);
    }
  }

  // -----------------------------------------------------------------
  // Helper nội bộ
  // -----------------------------------------------------------------

  private <T> T coerce(String name, Object raw, Class<T> type) {
    // Đường nhanh: giá trị đã đúng kiểu rồi thì không cần convert.
    if (raw != null && type.isInstance(raw)) {
      return type.cast(raw);
    }
    // Các trường hợp khác giao cho converter đã đăng ký xử lý.
    requireConverter();
    try {
      return converter.convertValue(raw, type);
    } catch (RuntimeException ex) {
      throw new VariableTypeException(
          name,
          raw,
          type,
          /* handlerName */ null,
          jobKey.asLong(),
          "Cannot convert variable '"
              + name
              + "' to "
              + type.getSimpleName()
              + " on job "
              + jobKey.asLong()
              + ". Received: "
              + describeValue(raw),
          ex);
    }
  }

  private void requireConverter() {
    if (converter == null) {
      throw new IllegalStateException(
          "No VariableConverter is registered on this Job. Real jobs receive one"
              + " automatically from the SDK; unit tests must supply one via"
              + " Job.builder().converter(...).");
    }
  }

  private static String describeValue(Object v) {
    if (v == null) {
      return "null";
    }
    return "'" + v + "' (type: " + v.getClass().getSimpleName() + ")";
  }

  // -----------------------------------------------------------------
  // Hợp đồng Object (equals/hashCode/toString)
  // -----------------------------------------------------------------

  @Override
  public boolean equals(Object o) {
    if (this == o) return true;
    if (!(o instanceof Job)) return false;
    Job j = (Job) o;
    // Hai Job được coi là bằng nhau nếu cùng trỏ tới một job Zeebe, bất kể các metadata
    // phụ có thể được SDK enrich thêm sau này.
    return Objects.equals(jobKey, j.jobKey);
  }

  @Override
  public int hashCode() {
    return Objects.hash(jobKey);
  }

  @Override
  public String toString() {
    return "Job[jobKey="
        + jobKey
        + ", topic="
        + topicName
        + ", processInstanceId="
        + processInstanceId
        + ", elementId="
        + elementId
        + ", variableCount="
        + variables.size()
        + "]";
  }

  // -----------------------------------------------------------------
  // Builder
  // -----------------------------------------------------------------

  /**
   * Builder kiểu fluent cho {@link Job}. SDK dùng nội bộ trong vòng lặp fetch, và module
   * test-support ({@code platform-sdk-test}) dùng ở bên ngoài.
   *
   * <p>Không thread-safe; mỗi job nên tạo một builder mới.
   */
  public static final class Builder {

    private JobKey jobKey;
    private String topicName;
    private String processInstanceId;
    private String processKey;
    private Integer processVersion;
    private String elementId;
    private String elementName;
    private Long elementInstanceKey;
    private Instant deadline;
    private Integer retryCount;
    private String correlationId;
    private Map<String, Object> variables;
    private VariableConverter converter;

    private Builder() {}

    public Builder jobKey(JobKey jobKey) {
      this.jobKey = jobKey;
      return this;
    }

    /** Overload tiện dụng: tự bọc số long thành {@link JobKey}. */
    public Builder jobKey(long jobKey) {
      this.jobKey = JobKey.of(jobKey);
      return this;
    }

    public Builder topicName(String topicName) {
      this.topicName = topicName;
      return this;
    }

    public Builder processInstanceId(String processInstanceId) {
      this.processInstanceId = processInstanceId;
      return this;
    }

    public Builder processKey(String processKey) {
      this.processKey = processKey;
      return this;
    }

    public Builder processVersion(Integer processVersion) {
      this.processVersion = processVersion;
      return this;
    }

    public Builder elementId(String elementId) {
      this.elementId = elementId;
      return this;
    }

    public Builder elementName(String elementName) {
      this.elementName = elementName;
      return this;
    }

    public Builder elementInstanceKey(Long elementInstanceKey) {
      this.elementInstanceKey = elementInstanceKey;
      return this;
    }

    public Builder deadline(Instant deadline) {
      this.deadline = deadline;
      return this;
    }

    public Builder retryCount(Integer retryCount) {
      this.retryCount = retryCount;
      return this;
    }

    public Builder correlationId(String correlationId) {
      this.correlationId = correlationId;
      return this;
    }

    public Builder variables(Map<String, Object> variables) {
      this.variables = variables;
      return this;
    }

    public Builder converter(VariableConverter converter) {
      this.converter = converter;
      return this;
    }

    public Job build() {
      return new Job(this);
    }
  }
}
