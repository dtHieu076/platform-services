// report-definitions.service.ts
import { Injectable, inject } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { Observable, map } from 'rxjs';
import { ReportDefinition, SchemaField } from '../../shared/types/report-definition.model';
import { ApiResponse } from '../../shared/types/common.model';

@Injectable({
  providedIn: 'root'
})
export class ReportDefinitionsService {
  private http = inject(HttpClient);

  getDefinitions(): Observable<ReportDefinition[]> {
    return this.http.get<ApiResponse<ReportDefinition[]>>('/api/v1/admin/report-definitions').pipe(
      map(res => res.data)
    );
  }

  create(tenantId: string, reportCode: string, templateId: string, schema: SchemaField[]): Observable<ReportDefinition> {
    return this.http.post<ApiResponse<ReportDefinition>>('/api/v1/admin/report-definitions', { tenantId, reportCode, templateId, schema }).pipe(
      map(res => res.data)
    );
  }

  publishVersion(reportDefId: string, versionId: string): Observable<unknown> {
    return this.http.post<ApiResponse<unknown>>(`/api/v1/admin/report-definitions/${reportDefId}/versions/${versionId}/publish`, {}).pipe(
      map(res => res.data)
    );
  }
}
