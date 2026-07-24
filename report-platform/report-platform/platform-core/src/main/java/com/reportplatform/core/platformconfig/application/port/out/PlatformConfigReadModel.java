package com.reportplatform.core.platformconfig.application.port.out;

import com.reportplatform.core.platformconfig.application.query.ListConfigsQuery;
import com.reportplatform.core.platformconfig.application.view.ConfigView;
import com.reportplatform.core.platformconfig.application.view.PageView;
import com.reportplatform.core.platformconfig.domain.model.ConfigKey;

import java.util.Optional;

public interface PlatformConfigReadModel {
    Optional<ConfigView> findByKey(ConfigKey key);
    PageView<ConfigView> search(ListConfigsQuery query);
}
