export const environment = {
    production: true,

    /**
     * LƯU Ý THIẾT KẾ (SENIOR TIP):
     * 
     * - Cách 1 (Khuyên dùng): Nếu FE và BE của bạn được deploy chung một Domain 
     *   (ví dụ thông qua Nginx, AWS CloudFront, Cloudflare API Gateway điều hướng đường dẫn /api sang BE):
     *   Hãy để trống apiUrl: ''
     *   Trình duyệt sẽ tự động gọi trực tiếp tới API cùng domain mà không lo vấn đề CORS hay cấu hình cứng URL.
     * 
     * - Cách 2: Nếu FE và BE deploy độc lập hoàn toàn ở 2 Domain khác nhau:
     *   apiUrl: 'https://api.reportplatform.com' // Thay thế bằng URL API chạy thực tế của bạn
     */
    apiUrl: '',
    envName: 'production'
};