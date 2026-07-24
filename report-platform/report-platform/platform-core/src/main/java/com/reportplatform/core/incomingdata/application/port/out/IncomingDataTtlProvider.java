package com.reportplatform.core.incomingdata.application.port.out;

import java.time.Duration;

/**
 * Port cung cấp TTL cho incoming data. Adapter đọc từ PlatformConfig.
 *
 * <p>§8 — port do incomingdata khai báo. Adapter thuộc incomingdata/infrastructure/config
 * gọi tới platformconfig.application.port.in.GetConfigUseCase — không import trực tiếp domain.
 */
public interface IncomingDataTtlProvider {
    Duration getTtl();
}
