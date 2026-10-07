export interface VariableHistoryItem {
  variableName: string;
  oldValue: unknown;
  newValue: unknown;
  changeReason: string | null;
  changedBy: string | null;
  changedAt: string;
  scopeElementInstanceKey: number | null;
  sourceElementId: string | null;
}
