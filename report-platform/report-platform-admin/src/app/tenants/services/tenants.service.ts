import { environment } from '../../../environments/environment';
// tenants.service.ts
import { Injectable, inject } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { Observable, map } from 'rxjs';
import { Tenant, TenantStatus } from '../../shared/types/tenant.model';
import { ApiResponse } from '../../shared/types/common.model';

@Injectable({
  providedIn: 'root'
})
export class TenantsService {
  private http = inject(HttpClient);
  private apiUrl = environment.apiUrl;

  getTenants(): Observable<Tenant[]> {
    return this.http.get<ApiResponse<Tenant[]>>(`${this.apiUrl}/api/v1/admin/tenants`).pipe(
      map(res => res.data)
    );
  }

  create(tenantCode: string, name: string, description?: string): Observable<Tenant> {
    return this.http.post<ApiResponse<Tenant>>(`${this.apiUrl}/api/v1/admin/tenants`, { tenantCode, name, description }).pipe(
      map(res => res.data)
    );
  }

  updateStatus(id: string, status: TenantStatus, reason?: string): Observable<Tenant> {
    return this.http.patch<ApiResponse<Tenant>>(`${this.apiUrl}/api/v1/admin/tenants/${id}/status`, { status, reason }).pipe(
      map(res => res.data)
    );
  }
}

