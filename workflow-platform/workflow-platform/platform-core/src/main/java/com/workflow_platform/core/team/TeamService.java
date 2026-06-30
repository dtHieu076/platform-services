package com.workflow_platform.core.team;

import java.util.List;
import java.util.UUID;

public interface TeamService {
    Object createTeam(Object dto);
    List<Object> listTeams();
}
