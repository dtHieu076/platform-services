// app/features/process-instance/process-instance-detail/service/process-instance-detail.service.ts
// -----------------------------------------------------------------------------
// Wrapper cho các endpoint mà OpenAPI generated không xử lý đúng
// (ví dụ: BPMN XML trả về application/xml).
//
// Nguyên tắc:
//   - Dùng CHUNG basePath với OpenAPI Configuration → tránh URL sai.
//   - Gọi HttpClient trực tiếp với responseType 'text' cho XML.
//   - Interceptor phải additive-only (không ghi đè Accept).
// -----------------------------------------------------------------------------

import { HttpClient, HttpHeaders } from '@angular/common/http';
import { inject, Injectable } from '@angular/core';
import { Observable } from 'rxjs';

import { Configuration } from '../../../../core/api/configuration';

@Injectable({ providedIn: 'root' })
export class ProcessInstanceDetailService {

    private readonly http = inject(HttpClient);
    private readonly configuration = inject(Configuration);

    /**
     * US-019 MR: Lấy BPMN XML thô của process instance.
     *
     * Không dùng OpenAPI generated ProcessInstanceService.getBpmnXml() vì
     * generator map sai application/xml → responseType='blob' → trả Blob
     * thay vì string.
     */
    getBpmnXml(id: string, environment: string): Observable<string> {
        if (!id) {
            throw new Error('ProcessInstanceDetailService.getBpmnXml: id is required');
        }
        if (!environment) {
            throw new Error('ProcessInstanceDetailService.getBpmnXml: environment is required');
        }

        // Lấy basePath từ Configuration — cùng nguồn với OpenAPI generated services.
        // Nhờ vậy URL sẽ là http://localhost:8080/api/v1/... (đúng backend),
        // không phải /api/v1/... (đi vào dev server 4200).
        const basePath = this.resolveBasePath();
        const url = `${basePath}/api/v1/process-instances/${encodeURIComponent(id)}/bpmn`;

        const headers = new HttpHeaders({
            'X-Environment': environment,
            'Accept': 'application/xml',
        });

        return this.http.get(url, {
            headers,
            responseType: 'text',   // 👈 mấu chốt: string, không phải Blob
            observe: 'body',
        });
    }

    // ========================================================================
    // Helpers
    // ========================================================================
    private resolveBasePath(): string {
        const raw = this.configuration.basePath;
        if (Array.isArray(raw)) {
            return raw[0] ?? '';
        }
        return raw ?? '';
    }
}