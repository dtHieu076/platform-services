// audit-logs.service.ts
import { Injectable, inject } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { Observable, map } from 'rxjs';
import { AuditLog } from '../../shared/types/audit-log.model';
import { ApiResponse } from '../../shared/types/common.model';

@Injectable({
  providedIn: 'root'
})
export class AuditLogsService {
  private http = inject(HttpClient);

  getLogs(): Observable<AuditLog[]> {
    return this.http.get<ApiResponse<AuditLog[]>>('/api/v1/admin/audit-logs').pipe(
      map(res => res.data)
    );
  }
}
