import { BpmnServiceTaskResponse } from "../../models/bpmnServiceTaskResponse";


export interface DetectedTopic {
  topicName: string;
  serviceTasks: BpmnServiceTaskResponse[];
}