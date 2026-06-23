import { environment } from '../../../environments/environment';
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
  private apiUrl = environment.apiUrl;

  getDefinitions(): Observable<ReportDefinition[]> {
    return this.http.get<ApiResponse<ReportDefinition[]>>(`${this.apiUrl}/api/v1/admin/report-definitions`).pipe(
      map(res => res.data)
    );
  }

  create(
    tenantId: string,
    reportCode: string,
    templateId: string,
    schema: SchemaField[],
    deliveryPreference?: any // Bổ sung tham số cấu hình tùy chọn
  ): Observable<ReportDefinition> {
    return this.http.post<ApiResponse<ReportDefinition>>(`${this.apiUrl}/api/v1/admin/report-definitions`, {
      tenantId,
      reportCode,
      templateId,
      schema,
      deliveryPreference
    }).pipe(
      map(res => res.data)
    );
  }

  publishVersion(reportDefId: string, versionId: string): Observable<unknown> {
    return this.http.post<ApiResponse<unknown>>(`${this.apiUrl}/api/v1/admin/report-definitions/${reportDefId}/versions/${versionId}/publish`, {}).pipe(
      map(res => res.data)
    );
  }
}

