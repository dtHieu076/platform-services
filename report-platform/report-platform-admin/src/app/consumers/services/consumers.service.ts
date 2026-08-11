import { environment } from '../../../environments/environment';
import { Injectable, inject } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { Observable, map } from 'rxjs';
import { ConsumerRegistration } from '../../shared/types/consumer.model';
import { ApiResponse } from '../../shared/types/common.model';

@Injectable({
  providedIn: 'root'
})
export class ConsumersService {
  private http = inject(HttpClient);
  private apiUrl = environment.apiUrl;

  getConsumers(): Observable<ConsumerRegistration[]> {
    return this.http.get<ApiResponse<any>>(`${this.apiUrl}/api/v1/admin/consumers`).pipe(
      map(res => res.data.items || [])
    );
  }

  register(payload: Partial<ConsumerRegistration>): Observable<ConsumerRegistration & { apiKey: string }> {
    return this.http.post<ApiResponse<any>>(`${this.apiUrl}/api/v1/admin/consumers`, payload).pipe(
      map(res => {
        return {
          ...res.data.consumer,
          apiKey: res.data.rawApiKey,
          rawWebhookSecret: res.data.rawWebhookSecret
        };
      })
    );
  }

  regenerateKey(id: string): Observable<{ apiKey: string; apiKeyPrefix: string }> {
    return this.http.post<ApiResponse<any>>(`${this.apiUrl}/api/v1/admin/consumers/${id}/api-key/rotate`, {}).pipe(
      map(res => {
        return {
          apiKey: res.data.rawApiKey,
          apiKeyPrefix: res.data.consumer.apiKeyPrefix
        };
      })
    );
  }
}