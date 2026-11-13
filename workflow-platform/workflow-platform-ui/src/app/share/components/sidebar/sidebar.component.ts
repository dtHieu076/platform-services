import { Component, HostBinding, computed, inject, input, output, signal } from '@angular/core';
import { CommonModule } from '@angular/common';
import { NavigationEnd, Router, RouterLink, RouterLinkActive } from '@angular/router';
import { SidebarMenuItem } from './sidebar.interface';
import { APP_ICONS } from '../../icon/icons.token';
import { TranslatePipe } from '@ngx-translate/core';
import { filter, Subject, takeUntil } from 'rxjs';
import { FEATURE_FLAGS, DEFAULT_FEATURE_FLAGS } from '../../../core/feature-flags/feature-flag.token';
import { UserSessionService } from '../../../core/auth/user-session.service';
import { DEFAULT_SIDEBAR_MENU } from './sidebar.menu.config';

@Component({
  selector: 'app-sidebar',
  standalone: true,
  imports: [CommonModule, RouterLink, RouterLinkActive, TranslatePipe],
  templateUrl: './sidebar.component.html',
  styleUrl: './sidebar.component.scss',
})
export class SidebarComponent {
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
  readonly expandedItems = signal<Record<string, boolean>>({});

  @HostBinding('class.mobile-open')
  get hostMobileOpen(): boolean {
    return this.mobileOpen();
  }

  readonly menuItems = computed<SidebarMenuItem[]>(() => {
    const userRoles = this.session.readCurrentUser()?.roles ?? [];
    const source = this.menuItemsInput().length > 0 ? this.menuItemsInput() : DEFAULT_SIDEBAR_MENU;

    return source
      .filter((item) => this.hasAccess(item.roles, userRoles) && this.isFlagOn(item.featureFlag))
      .map((item) => ({
        ...item,
        children: item.children?.filter(
          (child) => this.hasAccess(child.roles, userRoles) && this.isFlagOn(child.featureFlag),
        ),
      }))
      .filter((item) => !!item.route || (item.children?.length ?? 0) > 0);
  });

  constructor() {
    this.router.events
      .pipe(
        filter((e) => e instanceof NavigationEnd),
        takeUntil(this.destroy$),
      )
      .subscribe(() => {
        if (this.mobileOpen()) this.setMobileOpen(false);
      });
  }

  ngOnDestroy(): void {
    this.destroy$.next();
    this.destroy$.complete();
  }

  toggleCollapse(): void {
    this.collapsed.update((v) => !v);
    this.collapsedChange.emit(this.collapsed());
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
  }

  toggleSubmenu(item: SidebarMenuItem, event: MouseEvent): void {
    if (!item.children?.length) return;
    event.preventDefault();
    event.stopPropagation();

    if (this.collapsed() && !this.mobileOpen()) {
      const firstChildWithRoute = item.children.find((child) => !!child.route);
      if (firstChildWithRoute?.route) {
        void this.router.navigateByUrl(firstChildWithRoute.route);
      }
      return;
    }

    this.expandedItems.update((prev) => ({ ...prev, [item.id]: !prev[item.id] }));
  }

  isExpanded(item: SidebarMenuItem): boolean {
    return !!this.expandedItems()[item.id];
  }

  getIconPath(iconName?: string): string {
    return iconName ? this.globalIcons[iconName] || '' : '';
  }

  protected routeMatchOptions(mode: SidebarMenuItem['matchMode']): { exact: boolean } {
    return { exact: mode === 'exact' };
  }

  protected hasActiveChild(item: SidebarMenuItem): boolean {
    if (!item.children?.length) return false;
    const url = this.router.url.split(/[?#]/)[0];
    return item.children.some((child) => {
      if (!child.route) return false;
      if (child.matchMode === 'exact') return url === child.route;
      return url === child.route || url.startsWith(`${child.route}/`);
    });
  }

  private hasAccess(required: readonly string[] | undefined, userRoles: readonly string[]): boolean {
    if (!required || required.length === 0) return true;
    return required.some((role) => userRoles.includes(role));
  }

  private isFlagOn(flag: string | undefined): boolean {
    if (!flag) return true;
    return (this.flags as unknown as Record<string, boolean>)[flag] === true;
  }
}
