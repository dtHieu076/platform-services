/**
 * Request body cho POST /api/v1/services/{id}/permissions/topics/bulk.
 *
 * Cap 100 topic/request ở backend.
 */
export interface BulkGrantTopicPermissionsRequest {
  readonly topicIds: string[];
}
