export interface FullPatchAppliedFix {
  findingId: string;
  title: string;
}

export interface FullPatchPendingFix {
  findingId: string;
  title: string;
  severity: string;
  canAutoPatch: boolean;
  suggestedPatch: string | null;
}

export interface FullPatchResponse {
  success: boolean;
  newBpmnXml: string | null;
  appliedFixes: FullPatchAppliedFix[];
  pendingFixes: FullPatchPendingFix[];
  error: string | null;
}
