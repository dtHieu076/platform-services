import { environment } from '../../../environments/environment';
// share-permissions.service.ts
import { Injectable, inject } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { Observable, map } from 'rxjs';
import { SharePermission } from '../../shared/types/share-permission.model';
import { ApiResponse } from '../../shared/types/common.model';

@Injectable({
  providedIn: 'root'
})
export class SharePermissionsService {
  private http = inject(HttpClient);
  private apiUrl = environment.apiUrl;

  getPermissions(): Observable<SharePermission[]> {
    return this.http.get<ApiResponse<SharePermission[]>>(`${this.apiUrl}/api/v1/admin/share-permissions`).pipe(
      map(res => res.data)
    );
  }

  grant(ownerTenantId: string, targetTenantId: string, reportCode: string, expiresAt?: string): Observable<SharePermission> {
    return this.http.post<ApiResponse<SharePermission>>(`${this.apiUrl}/api/v1/admin/share-permissions`, { ownerTenantId, targetTenantId, reportCode, expiresAt }).pipe(
      map(res => res.data)
    );
  }
}

