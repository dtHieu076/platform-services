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

  // Cập nhật phương thức hỗ trợ nhận các tham số truy vấn phân trang tùy chọn
  getTemplates(tenantId?: string, page: number = 0, size: number = 20): Observable<any> {
    let queryParams: any = {
      page: page.toString(),
      size: size.toString()
    };

    if (tenantId) {
      queryParams.tenantId = tenantId;
    }

    return this.http.get<ApiResponse<any>>(`${this.apiUrl}/api/v1/admin/templates`, { params: queryParams }).pipe(
      map(res => res.data) // Trả về đối tượng PageResponse chứa thông tin phân trang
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