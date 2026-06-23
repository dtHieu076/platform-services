import { environment } from '../../../environments/environment';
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
  private apiUrl = environment.apiUrl;

  getTemplates(): Observable<ReportTemplate[]> {
    return this.http.get<ApiResponse<ReportTemplate[]>>(`${this.apiUrl}/api/v1/admin/templates`).pipe(
      map(res => res.data)
    );
  }

  upload(tenantId: string, file: File, formats: OutputFormat[]): Observable<ReportTemplate> {
    const formData = new FormData();
    formData.append('tenantId', tenantId);
    formData.append('file', file);

    // Append từng phần tử riêng lẻ thay vì dùng JSON.stringify
    if (formats && formats.length > 0) {
      formats.forEach(format => {
        formData.append('outputFormatsSupported', format);
      });
    }

    // =========================================================================
    // ĐOẠN MÃ GHI LOG KIỂM TRA PHÍA FRONTEND (IN RA F12 CONSOLE)
    // =========================================================================
    console.log("=== DIAGNOSTIC LOG FOR TEMPLATE UPLOAD ===");
    formData.forEach((value, key) => {
      console.log(`Trường dữ liệu -> ${key}:`, value, `(Kiểu dữ liệu: ${typeof value})`);
    });
    console.log("==========================================");
    // =========================================================================

    return this.http.post<ApiResponse<ReportTemplate>>(`${this.apiUrl}/api/v1/admin/templates`, formData).pipe(
      map(res => res.data)
    );
  }

  testRender(id: string, sampleData: any, outputFormat: string): Observable<{ previewUrl: string; expiresAt: string }> {
    return this.http.post<ApiResponse<{ previewUrl: string; expiresAt: string }>>(`${this.apiUrl}/api/v1/admin/templates/${id}/test-render`, { sampleData, outputFormat }).pipe(
      map(res => res.data)
    );
  }

  // Thêm phương thức gọi API lấy danh sách tham số động của tệp tin JRXML
  getTemplateParameters(id: string): Observable<any[]> {
    return this.http.get<ApiResponse<any[]>>(`${this.apiUrl}/api/v1/admin/templates/${id}/parameters`).pipe(
      map(res => res.data)
    );
  }
}



