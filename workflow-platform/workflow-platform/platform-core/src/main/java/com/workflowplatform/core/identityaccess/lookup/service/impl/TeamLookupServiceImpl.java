package com.workflowplatform.core.identityaccess.lookup.service.impl;

import com.workflowplatform.core.identityaccess.lookup.dto.response.TeamLookupResponse;
import com.workflowplatform.core.identityaccess.lookup.service.TeamLookupService;
import com.workflowplatform.core.identityaccess.team.repository.TeamRepository;
import java.util.Optional;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class TeamLookupServiceImpl implements TeamLookupService {

  private final TeamRepository teams;

  /**
   * Trả về team kể cả khi đã bị soft-delete — giữ hành vi cũ để không
   * phá vỡ lịch sử hiển thị (ví dụ: audit log cũ trỏ tới team đã xoá).
   *
   * <p>Caller muốn check "team còn hợp lệ để gán không" cần tự filter
   * bằng {@code response} hoặc gọi {@code TeamQueryService}.
   */
  @Override
  public Optional<TeamLookupResponse> findById(UUID id) {
    if (id == null) {
      return Optional.empty();
    }
    return teams
        .findById(id)
        .map(team -> new TeamLookupResponse(team.getId(), team.getName(), team.getDisplayName()));
  }
}
