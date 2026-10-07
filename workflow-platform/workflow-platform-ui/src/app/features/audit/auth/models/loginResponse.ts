/**
 * DTO phản ánh chính xác dữ liệu JSON trả về từ Backend
 * sau khi đăng nhập thành công.
 *
 * Không sử dụng Set tại API boundary vì JSON biểu diễn collection
 * dưới dạng array.
 */
export interface LoginResponse {
    readonly token: string;
    readonly userId: string;
    readonly email: string;
    readonly displayName: string;
    readonly roles: string[];
    readonly teamIds: string[];
    readonly mustChangePassword: boolean;
}