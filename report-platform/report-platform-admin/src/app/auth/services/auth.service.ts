import { Injectable, inject } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { Observable, map } from 'rxjs';
import { AuthService as CoreAuthService } from '../../shared/services/auth.service';
import { ApiResponse } from '../../shared/types/common.model';
import { environment } from '../../../environments/environment';

// Định nghĩa Interface khớp cấu trúc phẳng mới từ Java Backend
interface BackendLoginResponse {
  adminId: string;
  username: string;
  role: 'SUPER_ADMIN' | 'OPERATOR';
  tenantId: string | null;
  accessToken: string;
  expiresAt: string;
}

@Injectable({
  providedIn: 'root'
})
export class AuthService {
  private http = inject(HttpClient);
  private coreAuth = inject(CoreAuthService);
  private apiUrl = environment.apiUrl;

  login(username: string, password: string): Observable<any> {
    // SỬA ĐỔI 1: Gửi 'rawPassword' thay vì 'password' để vượt qua kiểm duyệt dữ liệu của Java Backend
    return this.http.post<ApiResponse<BackendLoginResponse>>(
      `${this.apiUrl}/api/v1/admin/auth/login`,
      { username, rawPassword: password }
    ).pipe(
      map(res => {
        const data = res.data;

        // SỬA ĐỔI 2: Ánh xạ (Map) dữ liệu phẳng từ Backend Java sang cấu trúc lồng nhau mà Angular đang dùng
        const mappedResponse = {
          accessToken: data.accessToken,
          expiresIn: 3600,
          adminUser: {
            id: data.adminId,
            username: data.username,
            role: data.role,
            status: 'ACTIVE' as const,
            createdAt: new Date().toISOString()
          }
        };

        // Lưu phiên đăng nhập an toàn xuống localStorage
        this.coreAuth.saveSession(mappedResponse.accessToken, mappedResponse.adminUser);

        return mappedResponse;
      })
    );
  }
}