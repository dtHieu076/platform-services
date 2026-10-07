export interface IncidentHistoryItem {
  incidentId: string;
  incidentType: string;
  incidentMessage: string;
  status: string;
  retryAttempts: number | null;
  resolvedAt: string | null;
  resolutionNote: string | null;
  elementInstanceKey: number | null;
  elementId: string | null;
  elementName: string | null;
}
