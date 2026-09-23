import {
    Injectable,
    computed,
    signal
} from '@angular/core';

import {
    SessionSnapshot,
    SessionUser
} from './session-user.model';

/**
 * Quản lý phiên xác thực trong memory.
 *
 * Access Token không được ghi vào localStorage hoặc sessionStorage.
 * Refresh Token do trình duyệt quản lý thông qua HttpOnly Cookie.
 */
@Injectable({
    providedIn: 'root'
})
export class UserSessionService {

    private readonly accessTokenState =
        signal<string | null>(null);

    private readonly accessTokenExpiresAtState =
        signal<string | null>(null);

    private readonly currentUserState =
        signal<SessionUser | null>(null);

    readonly accessToken =
        this.accessTokenState.asReadonly();

    readonly accessTokenExpiresAt =
        this.accessTokenExpiresAtState.asReadonly();

    readonly currentUser =
        this.currentUserState.asReadonly();

    readonly authenticated = computed(
        () =>
            this.currentUserState() !== null &&
            this.isAccessTokenValid()
    );

    /**
     * Thay thế toàn bộ phiên hiện tại một cách đồng nhất.
     */
    saveSession(snapshot: SessionSnapshot): void {
        this.accessTokenState.set(
            snapshot.accessToken
        );

        this.accessTokenExpiresAtState.set(
            snapshot.accessTokenExpiresAt
        );

        this.currentUserState.set(
            snapshot.currentUser
        );
    }

    /**
     * Xóa toàn bộ thông tin phiên khỏi memory.
     */
    clear(): void {
        this.accessTokenState.set(null);
        this.accessTokenExpiresAtState.set(null);
        this.currentUserState.set(null);
    }

    readAccessToken(): string | null {
        return this.accessTokenState();
    }

    readAccessTokenExpiresAt(): string | null {
        return this.accessTokenExpiresAtState();
    }

    readCurrentUser(): SessionUser | null {
        return this.currentUserState();
    }

    /**
     * Trả về snapshot đầy đủ nếu phiên có đủ Token,
     * thời điểm hết hạn và người dùng.
     */
    snapshot(): SessionSnapshot | null {
        const accessToken =
            this.accessTokenState();

        const accessTokenExpiresAt =
            this.accessTokenExpiresAtState();

        const currentUser =
            this.currentUserState();

        if (
            !accessToken ||
            !accessTokenExpiresAt ||
            !currentUser
        ) {
            return null;
        }

        return {
            accessToken,
            accessTokenExpiresAt,
            currentUser
        };
    }

    /**
     * Kiểm tra Access Token còn hạn với khoảng lệch đồng hồ.
     *
     * Khoảng lệch mặc định 15 giây giúp tránh gửi request bằng
     * Token sắp hết hạn.
     */
    isAccessTokenValid(
        clockSkewSeconds = 15
    ): boolean {

        const accessToken =
            this.accessTokenState();

        const expiresAt =
            this.accessTokenExpiresAtState();

        if (!accessToken || !expiresAt) {
            return false;
        }

        const expiresAtMilliseconds =
            Date.parse(expiresAt);

        if (
            !Number.isFinite(
                expiresAtMilliseconds
            )
        ) {
            return false;
        }

        const clockSkewMilliseconds =
            clockSkewSeconds * 1000;

        return (
            Date.now() + clockSkewMilliseconds <
            expiresAtMilliseconds
        );
    }
}