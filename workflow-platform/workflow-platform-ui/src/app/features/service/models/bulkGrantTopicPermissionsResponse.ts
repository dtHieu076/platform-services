/**
 * Response của POST /api/v1/services/{id}/permissions/topics/bulk.
 *
 * Partial success:
 *  - granted: cấp mới thành công
 *  - skipped: đã có quyền active từ trước
 *  - failed:  không cấp được (topic not found / inactive)
 */
export interface BulkGrantTopicPermissionsResponse {
  readonly granted: string[];
  readonly skipped: string[];
  readonly failed: FailedGrant[];
}

export interface FailedGrant {
  readonly topicId: string;
  readonly reason: string;
}
