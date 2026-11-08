import { Component, signal, inject, ViewChild } from '@angular/core';
import { NavigationEnd, Router, RouterOutlet } from '@angular/router';
import { CommonModule } from '@angular/common';
import { Store } from '@ngrx/store';
import { filter } from 'rxjs';

import { SidebarComponent } from './share/components/sidebar/sidebar.component';
import { TopbarComponent } from './share/components/topbar/topbar.component';
import { TabHistoryComponent } from './share/components/tab-history/components/tab-history.component';
import { selectIsLoggedIn } from './features/audit/auth/store/auth.reducer';
import { WorkerStatusStore } from './features/service/worker-status.store';

const AUTH_ROUTE_PREFIXES = [
  '/login',
  '/register',
  '/verify-email',
  '/accept-invitation',
  '/change-password',
];

@Component({
  selector: 'app-root',
  standalone: true,
  imports: [
    RouterOutlet,
    SidebarComponent,
    TopbarComponent,
    CommonModule,
    TabHistoryComponent,
  ],
  templateUrl: './app.html',
  styleUrl: './app.scss',
})
export class App {
  private readonly store = inject(Store);
  private readonly workerStatus = inject(WorkerStatusStore);
  private readonly router = inject(Router);

  @ViewChild(SidebarComponent) private sidebar?: SidebarComponent;

  protected readonly title = signal('Workflow Suite');
  protected readonly sidebarCollapsed = signal(false);
  protected readonly sidebarMobileOpen = signal(false);
  protected readonly isLoggedIn = this.store.selectSignal(selectIsLoggedIn);

  protected readonly isAuthRoute = signal<boolean>(
    AUTH_ROUTE_PREFIXES.some((p) => this.router.url.startsWith(p)),
  );

  constructor() {
    this.router.events
      .pipe(filter((e): e is NavigationEnd => e instanceof NavigationEnd))
      .subscribe((e) => {
        const url = e.urlAfterRedirects;
        this.isAuthRoute.set(
          AUTH_ROUTE_PREFIXES.some((p) => url.startsWith(p)),
        );
      });
  }

  onSidebarCollapseChange(collapsed: boolean): void {
    this.sidebarCollapsed.set(collapsed);
  }

  onSidebarMobileOpenChange(open: boolean): void {
    this.sidebarMobileOpen.set(open);
  }

  onTopbarMenuToggle(): void {
    this.sidebar?.toggleMobileOpen();
  }
}