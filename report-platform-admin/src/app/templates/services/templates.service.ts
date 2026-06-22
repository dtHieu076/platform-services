import { Injectable, inject } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { Observable, map } from 'rxjs';
import { ReportTemplate, OutputFormat } from '../../shared/types/template.model';
import { ApiResponse } from '../../shared/types/common.model';

@Injectable({
  providedIn: 'root'
})
export class TemplatesService {
  private http = inject(HttpClient);

  getTemplates(): Observable<ReportTemplate[]> {
    return this.http.get<ApiResponse<ReportTemplate[]>>('/api/v1/admin/templates').pipe(
      map(res => res.data)
    );
  }

  upload(tenantId: string, file: File, formats: OutputFormat[]): Observable<ReportTemplate> {
    const formData = new FormData();
    formData.append('tenantId', tenantId);
    formData.append('file', file);
    formData.append('outputFormatsSupported', JSON.stringify(formats));
    return this.http.post<ApiResponse<ReportTemplate>>('/api/v1/admin/templates', formData).pipe(
      map(res => res.data)
    );
  }

  testRender(id: string, sampleData: any, outputFormat: string): Observable<{ previewUrl: string; expiresAt: string }> {
    return this.http.post<ApiResponse<{ previewUrl: string; expiresAt: string }>>(`/api/v1/admin/templates/${id}/test-render`, { sampleData, outputFormat }).pipe(
      map(res => res.data)
    );
  }
}
