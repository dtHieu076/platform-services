/**
 * Filter cho grouped topic permissions view.
 *
 * - search: server-side, LIKE trên topicName (case-insensitive).
 * - worker: client-side, filter topic items trong cây process theo worker count.
 * - showOrphans: client-side, ẩn/hiện nhóm orphan.
 */
export type GroupedPermissionWorkerFilter = 'all' | 'has' | 'no';

export interface GroupedTopicPermissionsFilter {
  readonly search?: string;
  readonly worker?: GroupedPermissionWorkerFilter;
}
