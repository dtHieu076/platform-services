package com.reportplatform.core.job.application.port.in;

import com.reportplatform.core.job.application.query.GetDownloadUrlQuery;
import com.reportplatform.core.job.application.view.DownloadUrlView;

public interface GetDownloadUrlUseCase {
    DownloadUrlView execute(GetDownloadUrlQuery query);
}
