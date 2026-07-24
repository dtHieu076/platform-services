package com.reportplatform.core.job.domain.service;

import com.reportplatform.core.job.domain.model.ChannelResolved;
import com.reportplatform.core.job.domain.model.JobChannel;

import java.util.Objects;

/**
 * Domain Service — quyết định SYNC/ASYNC khi ChannelDefault = AUTO.
 *
 * <p>§14 — CẤM có field kiểu Port. Nhận thresholds làm THAM SỐ (application service
 * đã resolve threshold từ PlatformConfig trước rồi truyền vào).
 *
 * <p>Rule cho AUTO:
 * <ul>
 *   <li>payloadBytes > thresholdBytes → ASYNC</li>
 *   <li>templateComplexity COMPLEX → ASYNC</li>
 *   <li>ngược lại → SYNC</li>
 * </ul>
 */
public final class ChannelDecisionPolicy {

    public ChannelDecisionPolicy() {}

    /** Complexity truyền dưới dạng int rank để tránh import reportdefinition enum. 0=SIMPLE 1=MEDIUM 2=COMPLEX. */
    public static final int COMPLEXITY_SIMPLE = 0;
    public static final int COMPLEXITY_MEDIUM = 1;
    public static final int COMPLEXITY_COMPLEX = 2;

    /**
     * @param requestedChannelOrdinal 0=SYNC 1=ASYNC 2=AUTO (snapshot từ ChannelDefault)
     * @param payloadBytes            kích thước payload incoming data
     * @param thresholdBytes          ngưỡng để chuyển ASYNC (resolve từ config)
     * @param complexityRank          0..2 (xem hằng số trên)
     */
    public ChannelResolved decide(int requestedChannelOrdinal, long payloadBytes,
                                  long thresholdBytes, int complexityRank) {
        // SYNC/ASYNC tường minh → tôn trọng.
        if (requestedChannelOrdinal == 0) {
            return ChannelResolved.of(JobChannel.SYNC, "explicit SYNC");
        }
        if (requestedChannelOrdinal == 1) {
            return ChannelResolved.of(JobChannel.ASYNC, "explicit ASYNC");
        }
        // AUTO
        if (complexityRank >= COMPLEXITY_COMPLEX) {
            return ChannelResolved.of(JobChannel.ASYNC, "AUTO->ASYNC: complexity=COMPLEX");
        }
        if (payloadBytes > thresholdBytes) {
            return ChannelResolved.of(JobChannel.ASYNC,
                    "AUTO->ASYNC: payloadBytes=" + payloadBytes + " > threshold=" + thresholdBytes);
        }
        return ChannelResolved.of(JobChannel.SYNC,
                "AUTO->SYNC: payloadBytes=" + payloadBytes + " <= threshold=" + thresholdBytes
                        + ", complexityRank=" + complexityRank);
    }

    /** Tiện ích để đảm bảo param được dùng (tránh cảnh báo unused ở 1 số linter). */
    @SuppressWarnings("unused")
    private static void ref() { Objects.hash(0); }
}
