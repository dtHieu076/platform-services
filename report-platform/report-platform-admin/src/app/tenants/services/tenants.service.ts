import { environment } from '../../../environments/environment';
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

  create(
    tenantCode: string,
    name: string,
    description?: string,
    requestRateLimitPerMin?: number,
    maxConcurrentJobs?: number,
    maxJobsPerDay?: number,
    s3Bucket?: string
  ): Observable<Tenant> {
    return this.http.post<ApiResponse<Tenant>>(`${this.apiUrl}/api/v1/admin/tenants`, {
      tenantCode,
      name,
      description,
      requestRateLimitPerMin,
      maxConcurrentJobs,
      maxJobsPerDay,
      s3Bucket
    }).pipe(
      map(res => res.data)
    );
  }

  updateStatus(id: string, status: TenantStatus, reason?: string): Observable<Tenant> {
    return this.http.patch<ApiResponse<Tenant>>(`${this.apiUrl}/api/v1/admin/tenants/${id}/status`, { status, reason }).pipe(
      map(res => res.data)
    );
  }

  getAvailableBuckets(): Observable<string[]> {
    return this.http.get<ApiResponse<string[]>>(`${this.apiUrl}/api/v1/admin/tenants/s3-buckets`).pipe(
      map(res => res.data)
    );
  }

  createBucket(bucketName: string): Observable<string> {
    return this.http.post<ApiResponse<string>>(`${this.apiUrl}/api/v1/admin/storage/buckets?bucketName=${bucketName}`, {}).pipe(
      map(res => res.data)
    );
  }

  deleteBucket(bucketName: string): Observable<string> {
    return this.http.delete<ApiResponse<string>>(`${this.apiUrl}/api/v1/admin/storage/buckets/${bucketName}`).pipe(
      map(res => res.data)
    );
  }
}