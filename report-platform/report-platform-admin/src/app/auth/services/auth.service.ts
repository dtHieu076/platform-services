// auth.service.ts
import { Injectable, inject } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { Observable, map } from 'rxjs';
import { LoginResponse } from '../../shared/types/auth.model';
import { AuthService as CoreAuthService } from '../../shared/services/auth.service';
import { ApiResponse } from '../../shared/types/common.model';
import { environment } from '../../../environments/environment';

@Injectable({
  providedIn: 'root'
})
export class AuthService {
  private http = inject(HttpClient);
  private coreAuth = inject(CoreAuthService);
  private apiUrl = environment.apiUrl;

  login(username: string, password: string): Observable<LoginResponse> {
    return this.http.post<ApiResponse<LoginResponse>>(`${this.apiUrl}/api/v1/admin/auth/login`, { username, password }).pipe(
      map(res => {
        this.coreAuth.saveSession(res.data.accessToken, res.data.adminUser);
        return res.data;
      })
    );
  }
}
