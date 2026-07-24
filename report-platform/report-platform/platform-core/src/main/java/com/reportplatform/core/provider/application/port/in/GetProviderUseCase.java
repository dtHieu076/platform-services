package com.reportplatform.core.provider.application.port.in;

import com.reportplatform.core.provider.application.query.GetProviderQuery;
import com.reportplatform.core.provider.application.view.ProviderView;

public interface GetProviderUseCase {
    ProviderView execute(GetProviderQuery query);
}
