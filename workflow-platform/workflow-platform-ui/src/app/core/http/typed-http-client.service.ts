// app/core/http/typed-http-client.service.ts
import { HttpClient, HttpHeaders, HttpParams } from '@angular/common/http';
import { Inject, Injectable, Optional } from '@angular/core';
import { Observable } from 'rxjs';
import { BASE_PATH } from '../api/variables';

export interface RequestOptions {
    /** Query params */
    params?: Record<string, string | number | boolean | undefined>;
    /** Header X-Environment override (default lấy từ localStorage). */
    environment?: string;
    /** Header bổ sung. KHÔNG bao gồm Accept — dùng method riêng cho từng content-type. */
    extraHeaders?: Record<string, string>;
}

/**
 * Wrapper HTTP client phân loại rõ theo response content-type.
 *
 * Nguyên tắc thiết kế:
 *   1. Mỗi method tự chọn responseType đúng — caller không cần biết chi tiết.
 *   2. Trả về Observable với generic type đúng — TypeScript enforce ở compile time.
 *   3. Không phụ thuộc vào OpenAPI generator quirks.
 */
@Injectable({ providedIn: 'root' })
export class TypedHttpClient {

    private readonly basePath: string;

    constructor(
        private readonly http: HttpClient,
        @Optional() @Inject(BASE_PATH) basePath?: string | string[],
    ) {
        this.basePath = Array.isArray(basePath) ? (basePath[0] ?? '') : (basePath ?? '');
    }

    // ========================================================================
    // JSON — envelope chuẩn {success, data, meta}
    // ========================================================================
    getJson<T>(path: string, opts?: RequestOptions): Observable<T> {
        return this.http.get<T>(this.url(path), {
            headers: this.buildHeaders('application/json', opts),
            params: this.buildParams(opts),
            responseType: 'json',
            observe: 'body',
        });
    }

    postJson<TRes, TBody = unknown>(path: string, body: TBody, opts?: RequestOptions): Observable<TRes> {
        return this.http.post<TRes>(this.url(path), body, {
            headers: this.buildHeaders('application/json', opts, 'application/json'),
            params: this.buildParams(opts),
            responseType: 'json',
            observe: 'body',
        });
    }

    // ========================================================================
    // XML — BPMN, DMN, config files
    //   Trả về string thô, không parse.
    // ========================================================================
    getXml(path: string, opts?: RequestOptions): Observable<string> {
        return this.http.get(this.url(path), {
            headers: this.buildHeaders('application/xml', opts),
            params: this.buildParams(opts),
            responseType: 'text',   // 👈 mấu chốt: text, không blob
            observe: 'body',
        });
    }

    // ========================================================================
    // CSV — export
    //   Trả về Blob để download.
    // ========================================================================
    getCsv(path: string, opts?: RequestOptions): Observable<Blob> {
        return this.http.get(this.url(path), {
            headers: this.buildHeaders('text/csv', opts),
            params: this.buildParams(opts),
            responseType: 'blob',
            observe: 'body',
        });
    }

    // ========================================================================
    // Binary — PDF, Excel, download tuỳ ý
    // ========================================================================
    getBinary(path: string, accept: string, opts?: RequestOptions): Observable<Blob> {
        return this.http.get(this.url(path), {
            headers: this.buildHeaders(accept, opts),
            params: this.buildParams(opts),
            responseType: 'blob',
            observe: 'body',
        });
    }

    // ========================================================================
    // Plain text
    // ========================================================================
    getText(path: string, opts?: RequestOptions): Observable<string> {
        return this.http.get(this.url(path), {
            headers: this.buildHeaders('text/plain', opts),
            params: this.buildParams(opts),
            responseType: 'text',
            observe: 'body',
        });
    }

    // ========================================================================
    // Helpers
    // ========================================================================
    private url(path: string): string {
        return `${this.basePath}${path.startsWith('/') ? path : `/${path}`}`;
    }

    private buildHeaders(
        accept: string,
        opts?: RequestOptions,
        contentType?: string,
    ): HttpHeaders {
        const env = opts?.environment ?? localStorage.getItem('active_env') ?? 'dev';
        const raw: Record<string, string> = {
            'Accept': accept,
            'X-Environment': env,
            ...(contentType ? { 'Content-Type': contentType } : {}),
            ...(opts?.extraHeaders ?? {}),
        };
        return new HttpHeaders(raw);
    }

    private buildParams(opts?: RequestOptions): HttpParams {
        let params = new HttpParams();
        if (!opts?.params) return params;
        for (const [key, value] of Object.entries(opts.params)) {
            if (value !== undefined && value !== null) {
                params = params.set(key, String(value));
            }
        }
        return params;
    }
}