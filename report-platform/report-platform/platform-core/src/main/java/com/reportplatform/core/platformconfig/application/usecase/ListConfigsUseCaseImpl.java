package com.reportplatform.core.platformconfig.application.usecase;

import com.reportplatform.core.platformconfig.application.port.in.ListConfigsUseCase;
import com.reportplatform.core.platformconfig.application.port.out.PlatformConfigReadModel;
import com.reportplatform.core.platformconfig.application.query.ListConfigsQuery;
import com.reportplatform.core.platformconfig.application.view.ConfigView;
import com.reportplatform.core.platformconfig.application.view.PageView;

import java.util.Objects;

public final class ListConfigsUseCaseImpl implements ListConfigsUseCase {

    private final PlatformConfigReadModel readModel;

    public ListConfigsUseCaseImpl(PlatformConfigReadModel rm) {
        this.readModel = Objects.requireNonNull(rm);
    }

    @Override
    public PageView<ConfigView> execute(ListConfigsQuery q) {
        return readModel.search(Objects.requireNonNull(q, "query"));
    }
}
