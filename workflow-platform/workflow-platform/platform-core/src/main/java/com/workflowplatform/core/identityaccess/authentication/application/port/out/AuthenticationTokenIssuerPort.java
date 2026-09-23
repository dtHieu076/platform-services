package com.workflowplatform.core.identityaccess.authentication.application.port.out;
import com.workflowplatform.core.identityaccess.authentication.application.view.AccessTokenView;
import com.workflowplatform.core.identityaccess.authentication.application.view.TokenRefreshView;
import java.util.Set; import java.util.UUID;
public interface AuthenticationTokenIssuerPort {
 String issue(UUID userId,String email,Set<String> roles,Set<UUID> teamIds);
 TokenRefreshView issueRefresh(UUID userId,String email,Set<String> roles,Set<UUID> teamIds);
 AccessTokenView issueAccess(UUID userId,String email,Set<String> roles,Set<UUID> teamIds,UUID sessionFamilyId);
}
