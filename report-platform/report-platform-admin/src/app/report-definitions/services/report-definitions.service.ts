import { environment } from '../../../environments/environment';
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
    complexity: 'LOW' | 'MEDIUM' | 'HIGH',
    defaultFormat: string,
    subReportCount: number,
    resultTtlSeconds: number,
    deliveryPreference?: any,
    deliveryPipeline?: any
  ): Observable<ReportDefinition> {
    return this.http.post<ApiResponse<ReportDefinition>>(`${this.apiUrl}/api/v1/admin/report-definitions`, {
      tenantId,
      reportCode,
      templateId,
      schema,
      templateComplexity: complexity,
      defaultOutputFormat: defaultFormat,
      subReportCount,
      resultTtlSeconds,
      deliveryPreference,
      deliveryPipeline
    }).pipe(
      map(res => res.data)
    );
  }

  publishVersion(reportDefId: string, versionId: string): Observable<unknown> {
    return this.http.post<ApiResponse<unknown>>(`${this.apiUrl}/api/v1/admin/report-definitions/${reportDefId}/versions/${versionId}/publish`, {}).pipe(
      map(res => res.data)
    );
  }

  getVersions(definitionId: string): Observable<any[]> {
    return this.http.get<ApiResponse<any[]>>(`${this.apiUrl}/api/v1/admin/report-definitions/${definitionId}/versions`).pipe(
      map(res => res.data)
    );
  }

  createDraftVersion(definitionId: string, payload: any): Observable<any> {
    return this.http.post<ApiResponse<any>>(`${this.apiUrl}/api/v1/admin/report-definitions/${definitionId}/versions`, payload).pipe(
      map(res => res.data)
    );
  }
}