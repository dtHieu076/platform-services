package com.workflowplatform.core.identityaccess.user.service;

import com.workflowplatform.core.identityaccess.user.dto.request.ListUsersRequest;
import com.workflowplatform.core.identityaccess.user.dto.request.LookupUsersRequest;
import com.workflowplatform.core.identityaccess.user.dto.response.UserActivityHistoryResponse;
import com.workflowplatform.core.identityaccess.user.dto.response.UserDetailResponse;
import com.workflowplatform.core.identityaccess.user.dto.response.UserLookupResponse;
import com.workflowplatform.core.identityaccess.user.dto.response.UserPageResponse;
import com.workflowplatform.core.identityaccess.user.dto.response.UserProfileResponse;
import java.util.List;
import java.util.UUID;

public interface UserQueryService {

  UserDetailResponse getById(UUID userId);

  UserPageResponse list(ListUsersRequest request);

  List<UserLookupResponse> lookup(LookupUsersRequest request);

  UserProfileResponse getMyProfile(UUID userId);

  UserActivityHistoryResponse getActivityHistory(UUID userId, int page, int pageSize);
}
