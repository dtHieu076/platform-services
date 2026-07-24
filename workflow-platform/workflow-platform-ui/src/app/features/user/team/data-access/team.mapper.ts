import { TeamResponse, CreateTeamRequest, UpdateTeamRequest } from "../../../../core/api";
import { Team, CreateTeamDto, UpdateTeamDto } from "./team.model";

/**
 * Chuyển đổi giữa Team domain và API DTO.
 * API dùng camelCase từ generated client (backend Java snake_case đã được serializer convert).
 */
export const TeamMapper = {
  toDomain(res: TeamResponse | undefined | null): Team | null {
    if (!res || !res.id) return null;
    return {
      id: res.id,
      name: res.name ?? "",
      displayName: res.displayName ?? res.name ?? "",
      description: res.description,
      createdAt: res.createdAt
    };
  },

  toDomainList(list: TeamResponse[] | undefined | null): Team[] {
    if (!list) return [];
    return list
      .map(r => TeamMapper.toDomain(r))
      .filter((t): t is Team => t !== null);
  },

  toCreateRequest(dto: CreateTeamDto): CreateTeamRequest {
    return {
      name: dto.name,
      displayName: dto.displayName,
      description: dto.description
    };
  },

  toUpdateRequest(dto: UpdateTeamDto): UpdateTeamRequest {
    return {
      displayName: dto.displayName,
      description: dto.description
    };
  }
};