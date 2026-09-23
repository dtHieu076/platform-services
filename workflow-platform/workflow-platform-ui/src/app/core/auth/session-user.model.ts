/**
 * Thông tin người dùng của phiên xác thực.
 *
 * Kiểu này không chứa Access Token và có thể được lưu trong
 * NgRx State.
 */
export interface SessionUser {
    readonly userId: string;
    readonly email: string;
    readonly displayName: string;
    readonly roles: readonly string[];
    readonly teamIds: readonly string[];
    readonly mustChangePassword: boolean;
}

/**
 * Toàn bộ phiên xác thực đang hoạt động trên Frontend.
 *
 * Access Token chỉ được lưu trong memory thông qua
 * UserSessionService. Không đưa object này vào NgRx Action
 * hoặc NgRx State.
 */
export interface SessionSnapshot {
    readonly accessToken: string;
    readonly accessTokenExpiresAt: string;
    readonly currentUser: SessionUser;
}