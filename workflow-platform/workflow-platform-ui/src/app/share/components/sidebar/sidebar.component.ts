import { Component, HostBinding, OnDestroy, computed, inject, input, output, signal } from '@angular/core';
import { CommonModule } from '@angular/common';
import { NavigationEnd, Router, RouterLink, RouterLinkActive } from '@angular/router';
import { TranslatePipe } from '@ngx-translate/core';
import { Subject, filter, takeUntil } from 'rxjs';
import { SidebarMenuItem } from './sidebar.interface';
import { DEFAULT_SIDEBAR_MENU } from './sidebar.menu.config';
import { APP_ICONS } from '../../icon/icons.token';
import { DEFAULT_FEATURE_FLAGS, FEATURE_FLAGS } from '../../../core/feature-flags/feature-flag.token';
import { UserSessionService } from '../../../core/auth/user-session.service';

@Component({
  selector: 'app-sidebar',
  standalone: true,
  imports: [CommonModule, RouterLink, RouterLinkActive, TranslatePipe],
  templateUrl: './sidebar.component.html',
  styleUrl: './sidebar.component.scss',
})
export class SidebarComponent implements OnDestroy {
  private readonly globalIcons = inject(APP_ICONS, { optional: true }) || {};
  private readonly router = inject(Router);
  private readonly session = inject(UserSessionService);
  private readonly flags = inject(FEATURE_FLAGS, { optional: true }) ?? DEFAULT_FEATURE_FLAGS;

  private readonly destroy$ = new Subject<void>();

  readonly menuItemsInput = input<SidebarMenuItem[]>([]);
  readonly title = input<string>('Nexura');
  readonly logoUrl = input<string | null>(null);

  readonly collapsedChange = output<boolean>();
  readonly mobileOpenChange = output<boolean>();

  readonly collapsed = signal(false);
  readonly mobileOpen = signal(false);
  /**
   * Trạng thái mở/đóng cho cả menu cấp 1 và cấp 2.
   *
   * Ví dụ:
   * {
   *   services: true,
   *   'outbound-wh': true
   * }
   */
  readonly expandedItems = signal<Record<string, boolean>>({});
  @HostBinding('class.mobile-open')
  get hostMobileOpen(): boolean {
    return this.mobileOpen();
  }
  /**
   * Lọc menu theo role và feature flag một cách đệ quy.
   *
   * Trước đây chỉ lọc cấp 1 và cấp 2. Nếu menu cấp 3 có role hoặc featureFlag,
   * nó sẽ không được xử lý đúng. Bản này lọc toàn bộ cây menu.
   */
  readonly menuItems = computed<SidebarMenuItem[]>(() => {
    const userRoles = this.session.readCurrentUser()?.roles ?? [];
    const source = this.menuItemsInput().length > 0 ? this.menuItemsInput() : DEFAULT_SIDEBAR_MENU;
    return this.filterMenuItems(source, userRoles);
  });
  constructor() {
    this.router.events
      .pipe(
        filter((event): event is NavigationEnd => event instanceof NavigationEnd),
        takeUntil(this.destroy$),
      )
      .subscribe(() => {
        this.expandActiveBranches();
        if (this.mobileOpen()) {
          this.setMobileOpen(false);
        }
      });
    /**
     * Xử lý trường hợp sidebar được tạo sau khi router đã điều hướng xong.
     */
    queueMicrotask(() => {
      this.expandActiveBranches();
    });
  }
  ngOnDestroy(): void {
    this.destroy$.next();
    this.destroy$.complete();
    if (typeof document !== 'undefined') {
      document.body.style.overflow = '';
    }
  }
  toggleCollapse(): void {
    this.collapsed.update((value) => !value);
    this.collapsedChange.emit(this.collapsed());
    /**
     * Khi mở rộng lại sidebar, mở các nhánh chứa URL hiện tại.
     */
    if (!this.collapsed()) {
      this.expandActiveBranches();
    }
  }
  toggleMobileOpen(): void {
    this.setMobileOpen(!this.mobileOpen());
  }
  setMobileOpen(open: boolean): void {
    this.mobileOpen.set(open);
    this.mobileOpenChange.emit(open);
    if (typeof document !== 'undefined') {
      document.body.style.overflow = open ? 'hidden' : '';
    }
    if (open) {
      this.expandActiveBranches();
    }
  }
  /**
   * Dùng chung cho menu cấp 1 và menu cấp 2 có children.
   */
  toggleSubmenu(item: SidebarMenuItem, event: MouseEvent): void {
    if (!item.children?.length) {
      return;
    }
    event.preventDefault();
    event.stopPropagation();
    /**
     * Khi sidebar desktop đang thu gọn, không thể hiển thị submenu.
     * Điều hướng tới route đầu tiên trong toàn bộ nhánh.
     *
     * Với Services:
     * route đầu tiên là /services.
     *
     * Với Outbound Webhook:
     * route đầu tiên là /outbound-webhooks/overview.
     */
    if (this.collapsed() && !this.mobileOpen()) {
      const firstRoute = this.findFirstRoute(item);
      if (firstRoute) {
        void this.router.navigateByUrl(firstRoute);
      }
      return;
    }
    this.expandedItems.update((current) => ({
      ...current,
      [item.id]: !current[item.id],
    }));
  }
  isExpanded(item: SidebarMenuItem): boolean {
    return Boolean(this.expandedItems()[item.id]);
  }
  /**
   * Trả về true nếu item hoặc bất kỳ descendant nào đang active.
   */
  isBranchActive(item: SidebarMenuItem): boolean {
    if (item.route && this.isRouteActive(item)) {
      return true;
    }
    return item.children?.some((child) => this.isBranchActive(child)) ?? false;
  }
  /**
   * Giữ tên method cũ để template hoặc code khác vẫn tương thích.
   */
  hasActiveChild(item: SidebarMenuItem): boolean {
    return item.children?.some((child) => this.isBranchActive(child)) ?? false;
  }
  isRouteActive(item: SidebarMenuItem): boolean {
    if (!item.route) {
      return false;
    }
    const currentUrl = this.normalizedCurrentUrl();
    const route = this.normalizeRoute(item.route);
    if (item.matchMode === 'exact') {
      return currentUrl === route;
    }
    return currentUrl === route || currentUrl.startsWith(`${route}/`);
  }
  getIconPath(iconName?: string): string {
    return iconName ? this.globalIcons[iconName] || '' : '';
  }
  protected routeMatchOptions(mode: SidebarMenuItem['matchMode']): { exact: boolean } {
    return {
      exact: mode === 'exact',
    };
  }
  /**
   * Tự mở menu cha chứa route hiện tại.
   *
   * Ví dụ URL:
   * /outbound-webhooks/endpoints
   *
   * Kết quả:
   * services = true
   * outbound-wh = true
   */
  private expandActiveBranches(): void {
    const expanded = {
      ...this.expandedItems(),
    };
    this.markActiveBranches(this.menuItems(), expanded);
    this.expandedItems.set(expanded);
  }
  private markActiveBranches(items: readonly SidebarMenuItem[], expanded: Record<string, boolean>): boolean {
    let containsActiveRoute = false;
    for (const item of items) {
      const selfActive = item.route ? this.isRouteActive(item) : false;
      const childActive = item.children?.length ? this.markActiveBranches(item.children, expanded) : false;
      if (childActive && item.children?.length) {
        expanded[item.id] = true;
      }
      if (selfActive || childActive) {
        containsActiveRoute = true;
      }
    }
    return containsActiveRoute;
  }
  private filterMenuItems(items: readonly SidebarMenuItem[], userRoles: readonly string[]): SidebarMenuItem[] {
    return items
      .filter((item) => this.hasAccess(item.roles, userRoles) && this.isFlagOn(item.featureFlag))
      .map((item) => {
        const children = item.children?.length ? this.filterMenuItems(item.children, userRoles) : undefined;
        return {
          ...item,
          children,
        };
      })
      .filter((item) => Boolean(item.route) || Boolean(item.children?.length));
  }
  private findFirstRoute(item: SidebarMenuItem): string | null {
    if (item.route) {
      return item.route;
    }
    for (const child of item.children ?? []) {
      const route = this.findFirstRoute(child);
      if (route) {
        return route;
      }
    }
    return null;
  }
  private normalizedCurrentUrl(): string {
    return this.normalizeRoute(this.router.url.split(/[?#]/)[0]);
  }
  private normalizeRoute(route: string): string {
    if (!route) {
      return '/';
    }
    const normalized = route.startsWith('/') ? route : `/${route}`;
    if (normalized.length > 1 && normalized.endsWith('/')) {
      return normalized.slice(0, -1);
    }
    return normalized;
  }
  private hasAccess(required: readonly string[] | undefined, userRoles: readonly string[]): boolean {
    if (!required?.length) {
      return true;
    }
    return required.some((role) => userRoles.includes(role));
  }
  private isFlagOn(flag: string | undefined): boolean {
    if (!flag) {
      return true;
    }
    return (this.flags as unknown as Record<string, boolean>)[flag] === true;
  }
}
