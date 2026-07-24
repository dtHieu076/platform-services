import { HttpInterceptorFn } from '@angular/common/http';
import { throwError } from 'rxjs';
import { map, catchError } from 'rxjs/operators';

export const authInterceptor: HttpInterceptorFn = (req, next) => {
    const token = localStorage.getItem('auth_token');
    const env = localStorage.getItem('active_env') || 'dev';

    // Luôn set X-Environment và Authorization
    let headers = req.headers.set('X-Environment', env);
    if (token) {
        headers = headers.set('Authorization', `Bearer ${token}`);
    }

    if (!req.headers.has('Accept')) {
        headers = headers.set('Accept', 'application/json');
    }

    const authRequest = req.clone({ headers });

    // Logging
    console.log(`%c[HTTP Request] ${req.method} ${req.url}`, 'color: #007bff; font-weight: bold;');
    if (req.params.keys().length > 0) {
        const queryParams: any = {};
        req.params.keys().forEach(k => queryParams[k] = req.params.get(k));
        console.log(' -> Params:', queryParams);
    }
    if (req.body) {
        console.log(' -> Body:', req.body);
    }

    return next(authRequest).pipe(
        map((event: any) => {
            if (event && event.status) {
                console.log(
                    `%c[HTTP Response Success] Status: ${event.status}`,
                    'color: #28a745; font-weight: bold;',
                    event.body
                );
            }
            return event;
        }),
        catchError((error) => {
            console.error(
                `%c[HTTP Response Error] Status: ${error.status} ${error.statusText}`,
                'color: #dc3545; font-weight: bold;',
                error
            );
            if (error.error) {
                console.error(' -> Chi tiết lỗi từ máy chủ:', error.error);
            }
            return throwError(() => error);
        })
    );
};