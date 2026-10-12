/**
 * Response của GET /api/v1/services/{id}/permissions/topics/grouped.
 *
 * Cấu trúc cây process → topic. Mỗi topic item kèm trạng thái granted (null = chưa cấp)
 * và worker count realtime. Orphan = permission không tham chiếu process nào.
 */
export interface GroupedTopicPermissionsResponse {
  readonly processes: ProcessGroup[];
  readonly orphans: OrphanGroup[];
}

export interface ProcessGroup {
  readonly processDefinitionId: string;
  readonly processKey: string;
  readonly processName: string;
  readonly processStatus: string;
  readonly ownerTeamId: string | null;
  readonly ownerTeamName: string | null;
  readonly latestVersion: number;
  readonly totalTopics: number;
  readonly grantedTopics: number;
  readonly topics: TopicItem[];
}

export interface TopicItem {
  readonly topicId: string;
  readonly topicName: string;
  readonly serviceTasks: ServiceTaskRef[];
  /** null = chưa cấp quyền cho service hiện tại. */
  readonly permission: TopicPermissionEntry | null;
  /** null = chưa xác định (registry fail). 0 = không có worker. >0 = có worker. */
  readonly workerCount: number | null;
}

export interface ServiceTaskRef {
  readonly elementId: string;
  readonly elementName: string | null;
}

export interface TopicPermissionEntry {
  readonly permissionId: string;
  readonly grantedAt: string;
  readonly grantedBy: string | null;
  readonly revokedAt: string | null;
  readonly revokedBy: string | null;
}

export interface OrphanGroup {
  readonly topicId: string;
  readonly topicName: string;
  readonly permission: TopicPermissionEntry;
  readonly workerCount: number | null;
}
