package com.reportplatform.core.platformconfig.application.usecase;

import com.reportplatform.core.platformconfig.application.port.in.GetConfigOrThrowUseCase;
import com.reportplatform.core.platformconfig.application.port.in.GetConfigUseCase;
import com.reportplatform.core.platformconfig.application.query.GetConfigQuery;
import com.reportplatform.core.platformconfig.application.view.ConfigView;
import com.reportplatform.core.platformconfig.domain.exception.ConfigKeyNotFoundException;
import com.reportplatform.core.platformconfig.domain.model.ConfigKey;

import java.util.Objects;

/**
 * Wrap GetConfigUseCase và throw nếu không tồn tại. Dùng ở REST controller.
 */
public final class GetConfigOrThrowUseCaseImpl implements GetConfigOrThrowUseCase {

    private final GetConfigUseCase getConfigUseCase;

    public GetConfigOrThrowUseCaseImpl(GetConfigUseCase getConfigUseCase) {
        this.getConfigUseCase = Objects.requireNonNull(getConfigUseCase);
    }

    @Override
    public ConfigView execute(GetConfigQuery q) {
        Objects.requireNonNull(q, "query");
        return getConfigUseCase.execute(q)
                .orElseThrow(() -> new ConfigKeyNotFoundException(ConfigKey.of(q.key())));
    }
}
