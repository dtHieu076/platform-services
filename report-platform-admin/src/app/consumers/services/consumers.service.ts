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

  getConsumers(): Observable<ConsumerRegistration[]> {
    return this.http.get<ApiResponse<ConsumerRegistration[]>>('/api/v1/admin/consumers').pipe(
      map(res => res.data)
    );
  }

  register(payload: Partial<ConsumerRegistration>): Observable<ConsumerRegistration & { apiKey: string }> {
    return this.http.post<ApiResponse<ConsumerRegistration & { apiKey: string }>>('/api/v1/admin/consumers', payload).pipe(
      map(res => res.data)
    );
  }

  regenerateKey(id: string): Observable<{ apiKey: string; apiKeyPrefix: string }> {
    return this.http.post<ApiResponse<{ apiKey: string; apiKeyPrefix: string }>>(`/api/v1/admin/consumers/${id}/regenerate-key`, {}).pipe(
      map(res => res.data)
    );
  }
}
