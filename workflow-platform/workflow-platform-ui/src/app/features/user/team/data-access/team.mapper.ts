import { TeamResponse, CreateTeamRequest, UpdateTeamRequest } from "../../../../core/api";
import { Team, CreateTeamDto, UpdateTeamDto } from "./team.model";

/**
 * Chuyá»ƒn Ä‘á»•i giá»¯a Team domain vÃ  API DTO.
 * API dÃ¹ng camelCase tá»« generated client (backend Java snake_case Ä‘Ã£ Ä‘Æ°á»£c serializer convert).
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