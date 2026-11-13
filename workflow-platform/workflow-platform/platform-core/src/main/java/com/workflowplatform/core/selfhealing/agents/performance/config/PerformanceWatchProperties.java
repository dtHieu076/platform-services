package com.workflowplatform.core.selfhealing.agents.performance.config;

import com.workflowplatform.core.selfhealing.domain.performance.vo.SignalSnapshot;
import java.time.Duration;
import java.util.EnumMap;
import java.util.Map;
import lombok.Getter;
import lombok.Setter;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

@Component
@ConfigurationProperties(prefix = "platform.selfhealing.performance")
@Getter
@Setter
public class PerformanceWatchProperties {

  /**
   * Cửa sổ observation. PHẢI khớp (>=) bucket duration của StatBucketRecorder (60 phút), nếu không
   * query window sẽ rỗng 75% thời gian. Xem fix bug #2.
   */
  private Duration watchWindow = Duration.ofMinutes(60);

  /** Chu kỳ chạy watch — FE hiển thị "next run in X" dựa vào giá trị này. */
  private long watchIntervalMs = 900_000L;

  /** Initial delay trước lần chạy đầu tiên sau khi app start. */
  private long initialDelayMs = 60_000L;

  private Duration baselineLookback = Duration.ofDays(14);
  private Duration correlationWindow = Duration.ofMinutes(60);
  private double minCorrelationScore = 0.5;
  private int baselineMinSamples = 20;

  /**
   * Số giờ tối thiểu kể từ bucket đầu tiên để coi element "ready". Với bucket hourly, 72h = 72
   * bucket. Dùng đơn vị giờ để message cho user tự nhiên hơn ("còn 2 ngày" thay vì "cần 48
   * bucket").
   */
  private int learningMinHours = 72;

  /**
   * Số bucket tối thiểu để phần nào tin cậy — chặn trường hợp 1 bucket vừa tạo nhưng first==now →
   * hours=0 → learning; điều này đúng, nhưng khi count=1 và first có giá trị cũ (>72h), ta vẫn
   * không muốn OK vì 1 bucket không đủ để detect. Số này nhỏ (3-5).
   */
  private int learningMinBuckets = 3;

  /**
   * Ngưỡng STALE — sau X giờ không có bucket mới. 2h = 2 chu kỳ bucket (worker off sẽ hiện STALE
   * sau 2h, chấp nhận được).
   */
  private int staleAfterHours = 2;

  private Map<SignalSnapshot.Signal, Double> signalWeights = defaultWeights();

  private static Map<SignalSnapshot.Signal, Double> defaultWeights() {
    Map<SignalSnapshot.Signal, Double> m = new EnumMap<>(SignalSnapshot.Signal.class);
    for (SignalSnapshot.Signal s : SignalSnapshot.Signal.values()) {
      m.put(s, s.getDefaultWeight());
    }
    return m;
  }
}
