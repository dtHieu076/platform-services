import { environment } from '../../../environments/environment';
// jobs.service.ts
import { Injectable, inject } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { Observable, map } from 'rxjs';
import { ReportJob } from '../../shared/types/job.model';
import { ApiResponse } from '../../shared/types/common.model';

@Injectable({
  providedIn: 'root'
})
export class JobsService {
  private http = inject(HttpClient);
  private apiUrl = environment.apiUrl;

  getJobs(): Observable<ReportJob[]> {
    return this.http.get<ApiResponse<any>>(`${this.apiUrl}/api/v1/admin/jobs`).pipe(
      map(res => res.data.items || [])
    );
  }

  forceCancel(jobId: string, reason: string): Observable<unknown> {
    return this.http.post<ApiResponse<unknown>>(`${this.apiUrl}/api/v1/admin/jobs/${jobId}/force-cancel`, { reason }).pipe(
      map(res => res.data)
    );
  }
}

