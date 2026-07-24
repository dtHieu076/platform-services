import { environment } from '../../../environments/environment';
// dead-letters.service.ts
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
        return this.http.post<ApiResponse<unknown>>(`${this.apiUrl}/api/v1/admin/dead-letters/${id}/retry`, {}).pipe(
            map(res => res.data)
        );
    }

    discard(id: string, reason: string): Observable<unknown> {
        return this.http.post<ApiResponse<unknown>>(`${this.apiUrl}/api/v1/admin/dead-letters/${id}/discard`, { discardReason: reason }).pipe(
            map(res => res.data)
        );
    }
}

