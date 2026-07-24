import { CanActivateFn, Router } from '@angular/router';
import { inject } from '@angular/core';
import { Store } from '@ngrx/store';
import { selectIsLoggedIn } from '../../features/auth/store/auth.reducer';
import { map, take } from 'rxjs/operators';

export const authGuard: CanActivateFn = (route, state) => {
    const store = inject(Store);
    const router = inject(Router);

    // Thay vì sử dụng Signal, hãy stream trạng thái từ Store thông qua select thông thường
    return store.select(selectIsLoggedIn).pipe(
        take(1), // Ép lấy 1 giá trị duy nhất hiện tại và hoàn thành luồng (complete)
        map((isLoggedIn) => {
            if (isLoggedIn) {
                return true;
            }

            // Nếu chưa đăng nhập, chuyển hướng về trang login và chặn quyền truy cập
            router.navigate(['/login']);
            return false;
        })
    );
};