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

  getProviders(): Observable<ProviderRegistration[]> {
    return this.http.get<ApiResponse<ProviderRegistration[]>>('/api/v1/admin/providers').pipe(
      map(res => res.data)
    );
  }

  register(payload: Partial<ProviderRegistration>): Observable<ProviderRegistration & { apiKey: string }> {
    return this.http.post<ApiResponse<ProviderRegistration & { apiKey: string }>>('/api/v1/admin/providers', payload).pipe(
      map(res => res.data)
    );
  }

  regenerateKey(id: string): Observable<{ apiKey: string; apiKeyPrefix: string }> {
    return this.http.post<ApiResponse<{ apiKey: string; apiKeyPrefix: string }>>(`/api/v1/admin/providers/${id}/regenerate-key`, {}).pipe(
      map(res => res.data)
    );
  }
}
