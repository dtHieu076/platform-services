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
    return this.http.get<ApiResponse<any>>(`${this.apiUrl}/api/v1/admin/report-definitions`).pipe(
      map(res => res.data.items || [])
    );
  }

  // SỬA ĐỔI: Ánh xạ lại chính xác payload theo CreateReportDefinitionRequest trên Java mới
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

    // Ánh xạ schema thô của FE thành cấu trúc ParameterBindingRequest
    const bindings = schema.map(field => ({
      jrxmlParamName: field.name,
      jsonPath: `$.${field.name}`,
      required: field.required,
      declaredType: this.mapFrontendTypeToDeclaredType(field.type)
    }));

    const payload = {
      tenantId,
      reportCode,
      name: reportCode.replace(/_/g, ' '),
      description: 'Configured from Report Platform Admin Console',
      templateId,
      channelDefault: complexity === 'HIGH' ? 'ASYNC' : 'SYNC',
      templateComplexity: complexity === 'HIGH' ? 'COMPLEX' : complexity === 'MEDIUM' ? 'MEDIUM' : 'SIMPLE',
      bindings: bindings,
      providerId: null, // Sẽ lấy mặc định hoặc cập nhật sau
      supportedFormats: ['PDF', 'XLSX', 'HTML'],
      defaultFormat: defaultFormat
    };

    return this.http.post<ApiResponse<ReportDefinition>>(`${this.apiUrl}/api/v1/admin/report-definitions`, payload).pipe(
      map(res => res.data)
    );
  }

  // Tiện ích tự động quy đổi kiểu dữ liệu thô sang các Enum hợp lệ trên Backend
  private mapFrontendTypeToDeclaredType(type: string): string {
    const map: Record<string, string> = {
      'string': 'STRING',
      'number': 'INTEGER',
      'boolean': 'BOOLEAN',
      'date': 'DATE'
    };
    return map[type] || 'STRING';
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