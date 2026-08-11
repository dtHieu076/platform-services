import { environment } from '../../../environments/environment';
import { Injectable, inject } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { Observable, map } from 'rxjs';
import { Tenant, TenantStatus } from '../../shared/types/tenant.model';
import { ApiResponse } from '../../shared/types/common.model';

interface S3BucketResponse {
  name: string;
}

@Injectable({
  providedIn: 'root'
})
export class TenantsService {
  private http = inject(HttpClient);
  private apiUrl = environment.apiUrl;

  getTenants(): Observable<Tenant[]> {
    return this.http.get<ApiResponse<any>>(`${this.apiUrl}/api/v1/admin/tenants`).pipe(
      map(res => res.data.items || [])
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
    return this.http
      .get<ApiResponse<S3BucketResponse[]>>(
        `${this.apiUrl}/api/v1/admin/storage/s3-buckets`
      )
      .pipe(
        map(res => (res.data || []).map(bucket => bucket.name))
    );
  }

  createBucket(bucketName: string): Observable<S3BucketResponse> {
    return this.http
      .post<ApiResponse<S3BucketResponse>>(
        `${this.apiUrl}/api/v1/admin/storage/s3-buckets`,
        { bucketName }
      )
      .pipe(
      map(res => res.data)
    );
  }

  deleteBucket(bucketName: string): Observable<void> {
    return this.http
      .delete<ApiResponse<void>>(
        `${this.apiUrl}/api/v1/admin/storage/s3-buckets/${encodeURIComponent(bucketName)}`
      )
      .pipe(
        map(() => void 0)
    );
  }
}