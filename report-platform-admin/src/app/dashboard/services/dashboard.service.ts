// dashboard.service.ts
import { Injectable, inject } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { Observable, map } from 'rxjs';
import { DashboardStats } from '../../shared/types/dashboard.model';
import { ReportJob } from '../../shared/types/job.model';
import { ApiResponse } from '../../shared/types/common.model';

interface DashboardSummaryPayload {
    stats: DashboardStats;
    recentJobs: ReportJob[];
}

@Injectable({
    providedIn: 'root'
})
export class DashboardService {
    private http = inject(HttpClient);

    getDashboardData(): Observable<DashboardSummaryPayload> {
        return this.http.get<ApiResponse<DashboardSummaryPayload>>('/api/v1/admin/dashboard-summary').pipe(
            map(res => res.data)
        );
    }
}
