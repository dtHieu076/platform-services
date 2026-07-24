import { Injectable, inject } from '@angular/core';
import { HttpClient, HttpParams } from '@angular/common/http'; // Nhập HttpParams
import { Observable, map } from 'rxjs';
import { AuditLog } from '../../shared/types/audit-log.model';
import { ApiResponse } from '../../shared/types/common.model';
import { environment } from '../../../environments/environment';

@Injectable({
  providedIn: 'root'
})
export class AuditLogsService {
  private http = inject(HttpClient);
  private apiUrl = environment.apiUrl;

  getLogs(filters?: { actorType?: string; action?: string; from?: string; to?: string }): Observable<AuditLog[]> {
    let params = new HttpParams();

    if (filters?.actorType) params = params.set('actorType', filters.actorType);
    if (filters?.action) params = params.set('action', filters.action);
    if (filters?.from) params = params.set('from', filters.from);
    if (filters?.to) params = params.set('to', filters.to);

    return this.http.get<ApiResponse<any>>(`${this.apiUrl}/api/v1/admin/audit-logs`, { params }).pipe(
      map(res => res.data.items) 
    );
  }
}