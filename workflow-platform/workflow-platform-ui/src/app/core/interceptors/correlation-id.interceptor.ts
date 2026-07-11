import { HttpInterceptorFn } from '@angular/common/http';

function generateShortCorrelationId(): string {
    // Sinh mã định danh ngắn gọn nhưng vẫn đảm bảo tính duy nhất cho phiên làm việc
    const timestamp = Date.now();
    const uuid = crypto.randomUUID().substring(0, 8);
    return `REQ-FE-${timestamp}-${uuid}`;
}

export const correlationIdInterceptor: HttpInterceptorFn = (req, next) => {
    const correlationId = generateShortCorrelationId();

    // Clone request và đính kèm header X-Correlation-ID
    const clonedRequest = req.clone({
        setHeaders: {
            'X-Correlation-ID': correlationId
        }
    });

    return next(clonedRequest);
};