import { environment } from '../../../environments/environment';
import { Injectable, inject } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { Observable, map } from 'rxjs';
import { ProviderRegistration } from '../../shared/types/provider.model';
import { ApiResponse } from '../../shared/types/common.model';

@Injectable({
  providedIn: 'root'
})
export class ProvidersService {
  private http = inject(HttpClient);
  private apiUrl = environment.apiUrl;

  getProviders(): Observable<ProviderRegistration[]> {
    return this.http.get<ApiResponse<ProviderRegistration[]>>(`${this.apiUrl}/api/v1/admin/providers`).pipe(
      map(res => res.data)
    );
  }

  register(payload: Partial<ProviderRegistration>): Observable<ProviderRegistration & { apiKey: string }> {
    return this.http.post<ApiResponse<ProviderRegistration & { apiKey: string }>>(`${this.apiUrl}/api/v1/admin/providers`, payload).pipe(
      map(res => res.data)
    );
  }

  regenerateKey(id: string): Observable<{ apiKey: string; apiKeyPrefix: string }> {
    return this.http.post<ApiResponse<{ apiKey: string; apiKeyPrefix: string }>>(`${this.apiUrl}/api/v1/admin/providers/${id}/regenerate-key`, {}).pipe(
      map(res => res.data)
    );
  }
}

