package com.reportplatform.core.platformconfig.application.port.in;

import com.reportplatform.core.platformconfig.application.query.GetConfigQuery;
import com.reportplatform.core.platformconfig.application.view.ConfigView;

import java.util.Optional;

/**
 * §12 — Không throw khi key không tồn tại (trả Optional.empty). Feature khác gọi
 * qua use case này thường có default fallback, nên throw không hợp lý.
 * REST controller có endpoint riêng dùng GetConfigOrThrowUseCase.
 */
public interface GetConfigUseCase {
    Optional<ConfigView> execute(GetConfigQuery query);
}
