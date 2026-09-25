import {
  BpmnServiceTaskResponse
} from '../../models';

export type TopicServiceAssignmentMap =
  Readonly<Record<string, string | null>>;

export interface DetectedTopic {
  topicName: string;
  serviceTasks: BpmnServiceTaskResponse[];
}