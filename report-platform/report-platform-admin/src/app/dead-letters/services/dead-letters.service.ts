import { environment } from '../../../environments/environment';
import { Injectable, inject } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { Observable, map } from 'rxjs';
import { DeadLetterRecord } from '../../shared/types/dead-letter.model';
import { ApiResponse } from '../../shared/types/common.model';

@Injectable({
    providedIn: 'root'
})
export class DeadLettersService {
    private http = inject(HttpClient);
    private apiUrl = environment.apiUrl;

    getDLQ(): Observable<DeadLetterRecord[]> {
        return this.http.get<ApiResponse<any>>(`${this.apiUrl}/api/v1/admin/dead-letters`).pipe(
            map(res => res.data.items)
        );
    }

    retry(id: string): Observable<unknown> {
        return this.http.post<ApiResponse<unknown>>(`${this.apiUrl}/api/v1/admin/dead-letters/${id}/requeue`, {}).pipe(
            map(res => res.data)
        );
    }

    discard(id: string, reason: string): Observable<unknown> {
        return this.http.delete<ApiResponse<unknown>>(`${this.apiUrl}/api/v1/admin/dead-letters/${id}`).pipe(
            map(res => res.data)
        );
    }
}