import {
    HttpClient,
    HttpHeaders,
    HttpParams,
} from '@angular/common/http';
import {
    Inject,
    Injectable,
    Optional,
} from '@angular/core';
import { Observable } from 'rxjs';

import { API_BASE_PATH } from './api-base-path.token';

export interface RequestOptions {
    params?: Record<
        string,
        string |
        number |
        boolean |
        string[] |
        undefined
    >;

    environment?: string;

    extraHeaders?: Record<string, string>;

    withCredentials?: boolean;
}

@Injectable({
    providedIn: 'root',
})
export class TypedHttpClient {
    private readonly basePath: string;

    constructor(
        private readonly http: HttpClient,
      @Optional()
      @Inject(API_BASE_PATH)
      basePath?: string | string[],
  ) {
      this.basePath = Array.isArray(basePath)
          ? (basePath[0] ?? '')
          : (basePath ?? '');
  }

    getJson<T>(
        path: string,
        options?: RequestOptions,
    ): Observable<T> {
        return this.http.get<T>(this.url(path), {
        headers: this.buildHeaders(
            'application/json',
            options,
        ),
        params: this.buildParams(options),
        responseType: 'json',
        observe: 'body',
        withCredentials:
            options?.withCredentials ?? false,
    });
  }

    postJson<TResponse, TBody = unknown>(
        path: string,
        body: TBody,
        options?: RequestOptions,
    ): Observable<TResponse> {
        return this.http.post<TResponse>(
            this.url(path),
            body,
            {
                headers: this.buildHeaders(
                    'application/json',
                    options,
                    'application/json',
                ),
                params: this.buildParams(options),
                responseType: 'json',
                observe: 'body',
                withCredentials:
                    options?.withCredentials ?? false,
            },
        );
    }

    putJson<TResponse, TBody = unknown>(
        path: string,
        body: TBody,
        options?: RequestOptions,
    ): Observable<TResponse> {
        return this.http.put<TResponse>(
            this.url(path),
            body,
            {
                headers: this.buildHeaders(
                    'application/json',
                    options,
                    'application/json',
                ),
                params: this.buildParams(options),
                responseType: 'json',
                observe: 'body',
                withCredentials:
                    options?.withCredentials ?? false,
            },
        );
    }

    deleteJson<T>(
        path: string,
        options?: RequestOptions,
    ): Observable<T> {
        return this.http.delete<T>(this.url(path), {
            headers: this.buildHeaders(
                'application/json',
                options,
            ),
            params: this.buildParams(options),
            responseType: 'json',
            observe: 'body',
        withCredentials:
            options?.withCredentials ?? false,
    });
  }

    postFormData<T>(
        path: string,
        body: FormData,
        options?: RequestOptions,
    ): Observable<T> {
        return this.http.post<T>(
            this.url(path),
            body,
            {
                headers: this.buildHeaders(
                    'application/json',
                    options,
                ),
                params: this.buildParams(options),
                responseType: 'json',
                observe: 'body',
                withCredentials:
                    options?.withCredentials ?? false,
            },
        );
    }

    getXml(
        path: string,
        options?: RequestOptions,
    ): Observable<string> {
        return this.http.get(this.url(path), {
        headers: this.buildHeaders(
            'application/xml',
            options,
        ),
        params: this.buildParams(options),
        responseType: 'text',
        observe: 'body',
        withCredentials:
            options?.withCredentials ?? false,
    });
  }

    getCsv(
        path: string,
        options?: RequestOptions,
    ): Observable<Blob> {
        return this.http.get(this.url(path), {
        headers: this.buildHeaders(
            'text/csv',
            options,
        ),
        params: this.buildParams(options),
        responseType: 'blob',
        observe: 'body',
        withCredentials:
            options?.withCredentials ?? false,
    });
  }

    getBinary(
        path: string,
        accept: string,
        options?: RequestOptions,
    ): Observable<Blob> {
        return this.http.get(this.url(path), {
        headers: this.buildHeaders(
            accept,
            options,
        ),
        params: this.buildParams(options),
        responseType: 'blob',
        observe: 'body',
        withCredentials:
            options?.withCredentials ?? false,
    });
  }

    getText(
        path: string,
        options?: RequestOptions,
    ): Observable<string> {
        return this.http.get(this.url(path), {
        headers: this.buildHeaders(
            'text/plain',
            options,
        ),
        params: this.buildParams(options),
        responseType: 'text',
        observe: 'body',
        withCredentials:
            options?.withCredentials ?? false,
    });
  }

    private url(path: string): string {
      return `${this.basePath}${path.startsWith('/') ? path : `/${path}`
          }`;
  }

    private buildHeaders(
        accept: string,
      options?: RequestOptions,
      contentType?: string,
  ): HttpHeaders {
      const environment =
          options?.environment ??
          this.readEnvironment();

      const rawHeaders: Record<string, string> = {
          Accept: accept,
          'X-Environment': environment,
          ...(contentType
              ? { 'Content-Type': contentType }
              : {}),
          ...(options?.extraHeaders ?? {}),
      };

      return new HttpHeaders(rawHeaders);
  }

    private buildParams(
        options?: RequestOptions,
    ): HttpParams {
        let params = new HttpParams();

      if (!options?.params) {
          return params;
      }

      for (const [key, value] of Object.entries(
          options.params,
      )) {
          if (Array.isArray(value)) {
              for (const item of value) {
                  params = params.append(key, item);
              }
          } else if (
              value !== undefined &&
              value !== null
          ) {
              params = params.set(key, String(value));
          }
      }

      return params;
  }

    private readEnvironment(): string {
        try {
            return (
                localStorage.getItem('active_env') ??
                'dev'
            );
        } catch {
            return 'dev';
        }
    }
}