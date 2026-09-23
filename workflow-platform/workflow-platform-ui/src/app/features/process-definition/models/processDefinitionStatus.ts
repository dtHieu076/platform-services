export type ProcessDefinitionStatus = 'active' | 'suspended' | 'archived';

export interface ProcessInstanceStats {
  running?: number;
  suspended?: number;
  incident?: number;
  completed?: number;
}
