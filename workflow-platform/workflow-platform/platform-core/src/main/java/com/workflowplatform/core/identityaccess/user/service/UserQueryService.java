package com.workflowplatform.core.identityaccess.user.service;

import com.workflowplatform.core.identityaccess.user.dto.UserContracts.ListUsersRequest;
import com.workflowplatform.core.identityaccess.user.dto.UserContracts.LookupUsersRequest;
import com.workflowplatform.core.identityaccess.user.dto.UserContracts.UserActivityHistoryResponse;
import com.workflowplatform.core.identityaccess.user.dto.UserContracts.UserDetailResponse;
import com.workflowplatform.core.identityaccess.user.dto.UserContracts.UserLookupResponse;
import com.workflowplatform.core.identityaccess.user.dto.UserContracts.UserPageResponse;
import com.workflowplatform.core.identityaccess.user.dto.UserContracts.UserProfileResponse;
import com.workflowplatform.core.identityaccess.user.dto.UserContracts.UserResponse;
import com.workflowplatform.core.identityaccess.user.entity.UserEntity;
import com.workflowplatform.core.identityaccess.user.mapper.UserMapper;
import com.workflowplatform.core.identityaccess.user.repository.UserRepository;
import com.workflowplatform.core.identityaccess.user.repository.UserRoleRepository;
import com.workflowplatform.core.identityaccess.user.repository.UserTeamScopeRepository;
import com.workflowplatform.core.shared.error.BusinessException;
import com.workflowplatform.core.shared.error.ErrorCode;
import com.workflowplatform.core.shared.security.ActorContextPort;
import com.workflowplatform.core.shared.security.ActorPrincipal;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class UserQueryService {

    private final UserRepository users;
    private final UserRoleRepository roles;
    private final UserTeamScopeRepository scopes;
    private final ActorContextPort actorContext;

    public UserDetailResponse getById(UUID userId) {
        UserEntity user = loadOrThrow(userId);
        return UserMapper.toDetail(
                user, roles.findRoleNamesByUserId(userId), scopes.findTeamIdsByUserId(userId), Map.of());
    }

    public UserPageResponse list(ListUsersRequest request) {
        UUID orgId = actorContext.requireCurrentOrganizationId();
        PageRequest pageable = PageRequest.of(request.safePage() - 1, request.safePageSize());
        Page<UserEntity> page = users.findAllByOrganization(orgId, pageable);
        List<UserResponse> items = page.getContent().stream()
                .map(
                        e -> UserMapper.toResponse(
                                e, roles.findRoleNamesByUserId(e.getId()), scopes.findTeamIdsByUserId(e.getId())))
                .toList();
        return new UserPageResponse(
                items, page.getTotalElements(), request.safePage(), request.safePageSize());
    }

    public List<UserLookupResponse> lookup(LookupUsersRequest request) {
        int limit = request.safeLimit();
        return users.findAll(PageRequest.of(0, limit)).stream().map(UserMapper::toLookup).toList();
    }

    public UserProfileResponse getMyProfile() {
        UUID userId = requireCurrentUserId();
        UserEntity user = loadOrThrow(userId);
        return UserMapper.toProfile(
                user, roles.findRoleNamesByUserId(userId), scopes.findTeamIdsByUserId(userId));
    }

    public UserActivityHistoryResponse getActivityHistory(UUID userId, int page, int pageSize) {
        // Placeholder — chưa wire activity history.
        return new UserActivityHistoryResponse(List.of(), 0, page, pageSize);
    }

    private UUID requireCurrentUserId() {
        ActorPrincipal actor = actorContext.requireCurrentActor();
        if (!actor.isUser()) {
            throw BusinessException.of(
                    ErrorCode.UNAUTHENTICATED, "Chỉ tài khoản người dùng mới truy cập được");
        }
        return actor.id();
    }

    private UserEntity loadOrThrow(UUID userId) {
        return users
                .findById(userId)
                .orElseThrow(
                        () -> BusinessException.of(ErrorCode.USER_NOT_FOUND, "Không tìm thấy người dùng"));
    }
}