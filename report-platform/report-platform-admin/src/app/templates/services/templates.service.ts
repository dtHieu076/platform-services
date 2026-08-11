// src/app/templates/services/templates.service.ts

import { environment } from '../../../environments/environment';
import { Injectable, inject } from '@angular/core';
import { HttpClient, HttpHeaders } from '@angular/common/http';
import { Observable, map } from 'rxjs';
import { ReportTemplate, OutputFormat } from '../../shared/types/template.model';
import { ApiResponse } from '../../shared/types/common.model';

@Injectable({
  providedIn: 'root'
})
export class TemplatesService {
  private http = inject(HttpClient);
  private apiUrl = environment.apiUrl;

  // Hàm chuyển đổi cấu trúc (Adapter Mapping) từ DTO của Backend sang Interface của Frontend
  private mapTemplate(item: any): any {
    const latestVersion = item.versions && item.versions.length > 0
      ? item.versions[item.versions.length - 1]
      : null;

    return {
      ...item,
      tenantCode: item.tenantCode || item.tenantId, // Fallback mã tenant hiển thị
      fileStorageKey: latestVersion ? latestVersion.storageKey : `${item.templateCode}.jrxml`, // Đảm bảo không bao giờ bị undefined
      jrxmlChecksum: latestVersion ? latestVersion.checksum : 'N/A', // Đảm bảo không bao giờ bị undefined
      outputFormatsSupported: item.outputFormats || [] // Chuyển đổi định dạng outputFormats
    };
  }

  getTemplates(tenantId?: string, page: number = 0, size: number = 20): Observable<any> {
    const queryParams: any = {
      page: page.toString(),
      size: size.toString()
    };

    // Tự động truyền ID phân vùng Tenant vào Header để bảo vệ request đối với SUPER_ADMIN
    const activeTenantId = tenantId || '1dec3298-dcaf-4208-a4e6-6e3c73cac842';
    const headers = new HttpHeaders().set('X-Tenant-Id', activeTenantId);

    return this.http.get<ApiResponse<any>>(`${this.apiUrl}/api/v1/admin/templates`, {
      params: queryParams,
      headers: headers
    }).pipe(
      map(res => {
        // Ánh xạ chuyển đổi định dạng cho toàn bộ danh sách tệp tin mẫu
        if (res.data && res.data.items) {
          res.data.items = res.data.items.map((item: any) => this.mapTemplate(item));
        }
        return res.data;
      })
    );
  }

  upload(tenantId: string, file: File, formats: OutputFormat[]): Observable<ReportTemplate> {
    const templateCode = file.name.replace('.jrxml', '').toLowerCase().replace(/[^a-z0-9_-]/g, '');
    const templateName = file.name.replace('.jrxml', '');

    const metadata = {
      tenantId: tenantId,
      templateCode: templateCode,
      name: templateName,
      description: 'Uploaded via Report Platform Admin Console',
      outputFormats: formats
    };

    const metadataBlob = new Blob([JSON.stringify(metadata)], { type: 'application/json' });
    const formData = new FormData();
    formData.append('metadata', metadataBlob);
    formData.append('file', file);

    const headers = new HttpHeaders().set('X-Tenant-Id', tenantId);

    return this.http.post<ApiResponse<any>>(`${this.apiUrl}/api/v1/admin/templates`, formData, { headers }).pipe(
      // Ánh xạ chuyển đổi định dạng cho tệp tin vừa tải lên thành công
      map(res => this.mapTemplate(res.data))
    );
  }

  testRender(
    id: string,
    sampleData: any,
    outputFormat: string,
    versionId: string = 'default'
  ): Observable<{ previewUrl: string; expiresAt: string }> {
    return this.http.post<ApiResponse<{ previewUrl: string; expiresAt: string }>>(
      `${this.apiUrl}/api/v1/admin/templates/${id}/versions/${versionId}/test-render`,
      { sampleDataJson: JSON.stringify(sampleData), outputFormat }
    ).pipe(
      map(res => res.data)
    );
  }

  getTemplateParameters(id: string): Observable<any> {
    return this.http.get<ApiResponse<any>>(`${this.apiUrl}/api/v1/admin/templates/${id}/parameters`).pipe(
      map(res => res.data)
    );
  }

  deleteTemplate(id: string): Observable<any> {
    return this.http.delete<ApiResponse<any>>(`${this.apiUrl}/api/v1/admin/templates/${id}`).pipe(
      map(res => res.data)
    );
  }
}