package com.workflowplatform.core.identityaccess.user.application.port.out;

import com.workflowplatform.core.identityaccess.user.application.view.SessionRefreshView;
import java.util.UUID;

public interface UserSessionPort {
    SessionRefreshView refresh(String refreshToken);
    void invalidate(String refreshToken);
    void invalidateAllSessions(UUID userId);
}
