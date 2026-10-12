export interface RecentFailureItemResponse {
  readonly jobId: string;
  readonly zeebeJobKey: number | null;
  readonly topicName: string | null;
  readonly processInstanceId: string | null;
  readonly elementId: string | null;
  readonly elementName: string | null;
  readonly errorMessage: string | null;
  readonly completedAt: string | null;
}
