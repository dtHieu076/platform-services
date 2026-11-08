import { Component, signal, inject, ViewChild } from '@angular/core';
import {
  NavigationCancel,
  NavigationCancellationCode,
  NavigationEnd,
  NavigationError,
  Router,
  RouterOutlet,
} from '@angular/router';
import { CommonModule } from '@angular/common';
import { Store } from '@ngrx/store';
import { filter, take } from 'rxjs';

import { SidebarComponent } from './share/components/sidebar/sidebar.component';
import { TopbarComponent } from './share/components/topbar/topbar.component';
import { TabHistoryComponent } from './share/components/tab-history/components/tab-history.component';
import { SplashScreenComponent } from './share/components/splash-screen/splash-screen.component';
import { SplashService } from './share/components/splash-screen/splash.service';
import { selectIsLoggedIn } from './features/audit/auth/store/auth.reducer';
import { WorkerStatusStore } from './features/service/worker-status.store';

const AUTH_ROUTE_PREFIXES = ['/login', '/register', '/verify-email', '/accept-invitation', '/change-password'];

@Component({
  selector: 'app-root',
  standalone: true,
  imports: [RouterOutlet, SidebarComponent, TopbarComponent, CommonModule, TabHistoryComponent, SplashScreenComponent],
  templateUrl: './app.html',
  styleUrl: './app.scss',
})
export class App {
  private readonly store = inject(Store);
  private readonly workerStatus = inject(WorkerStatusStore);
  private readonly router = inject(Router);
  private readonly splash = inject(SplashService);

  @ViewChild(SidebarComponent) private sidebar?: SidebarComponent;

  protected readonly title = signal('Workflow Suite');
  protected readonly sidebarCollapsed = signal(false);
  protected readonly sidebarMobileOpen = signal(false);
  protected readonly isLoggedIn = this.store.selectSignal(selectIsLoggedIn);
  protected readonly isAuthRoute = signal<boolean>(AUTH_ROUTE_PREFIXES.some((p) => this.router.url.startsWith(p)));

  protected readonly showSplash = signal(true);

  constructor() {
    // Luôn thêm class splashing khi mới khởi động để khóa scroll
    document.documentElement.classList.add('splashing');

    // Điều hướng đầu tiên kết thúc (guard refresh xong: thành công, lỗi hay timeout)
    // -> báo cho splash chạy lên 100%.
    // Bỏ qua NavigationCancel do redirect (guard trả UrlTree), vì sẽ có điều hướng kế tiếp.
    this.router.events
      .pipe(
        filter(
          (e) =>
            e instanceof NavigationEnd ||
            e instanceof NavigationError ||
            (e instanceof NavigationCancel &&
              e.code !== NavigationCancellationCode.Redirect &&
              e.code !== NavigationCancellationCode.SupersededByNewNavigation),
        ),
        take(1),
      )
      .subscribe(() => this.splash.markReady());

    this.router.events.pipe(filter((e): e is NavigationEnd => e instanceof NavigationEnd)).subscribe((e) => {
      const url = e.urlAfterRedirects;
      this.isAuthRoute.set(AUTH_ROUTE_PREFIXES.some((p) => url.startsWith(p)));
    });
  }

  protected onSplashFinished(): void {
    this.showSplash.set(false);
    document.documentElement.classList.remove('splashing');
  }

  protected onSidebarCollapseChange(collapsed: boolean): void {
    this.sidebarCollapsed.set(collapsed);
  }

  protected onSidebarMobileOpenChange(open: boolean): void {
    this.sidebarMobileOpen.set(open);
  }

  protected onTopbarMenuToggle(): void {
    this.sidebar?.toggleMobileOpen();
  }
}
