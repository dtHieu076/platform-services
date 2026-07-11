import { HttpInterceptorFn } from '@angular/common/http';
import { throwError } from 'rxjs';
import { map, catchError } from 'rxjs/operators';

export const authInterceptor: HttpInterceptorFn = (req, next) => {
    // 1. Đọc token và môi trường từ localStorage
    const token = localStorage.getItem('auth_token');
    const env = localStorage.getItem('active_env') || 'dev';

    // 2. Thiết lập Headers chuẩn
    let headers = req.headers
        .set('X-Environment', env)
        .set('Accept', 'application/json');

    if (token) {
        headers = headers.set('Authorization', `Bearer ${token}`);
    }

    // 3. Clone request (GIỮ NGUYÊN responseType nguyên bản của Service tự sinh)
    const authRequest = req.clone({
        headers: headers
    });

    // Logging Request (Giữ nguyên để debug)
    console.log(`%c[HTTP Request] ${req.method} ${req.url}`, 'color: #007bff; font-weight: bold;');
    if (req.params.keys().length > 0) {
        const queryParams: any = {};
        req.params.keys().forEach(k => queryParams[k] = req.params.get(k));
        console.log(' -> Params:', queryParams);
    }
    if (req.body) {
        console.log(' -> Body:', req.body);
    }

    // 4. Xử lý Pipeline Response (Bỏ bớt logic bóc tách Blob lỗi thời)
    return next(authRequest).pipe(
        map((event: any) => {
            if (event && event.status) {
                console.log(`%c[HTTP Response Success] Status: ${event.status}`, 'color: #28a745; font-weight: bold;', event.body);
            }
            return event;
        }),
        catchError((error) => {
            console.error(`%c[HTTP Response Error] Status: ${error.status} ${error.statusText}`, 'color: #dc3545; font-weight: bold;', error);
            if (error.error) {
                console.error(' -> Chi tiết lỗi từ máy chủ:', error.error);
            }
            return throwError(() => error);
        })
    );
};