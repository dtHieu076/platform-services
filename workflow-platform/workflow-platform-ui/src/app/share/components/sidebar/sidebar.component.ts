// app/share/components/sidebar/sidebar.component.ts

import { Component, computed, HostBinding, inject, input, output, signal } from '@angular/core';
import { CommonModule } from '@angular/common';
import { NavigationEnd, Router, RouterLink, RouterLinkActive } from '@angular/router';
import { SidebarMenuItem } from './sidebar.interface';
import { APP_ICONS } from '../../icon/icons.token';
import { TranslatePipe } from '@ngx-translate/core';
import { filter, Subject, takeUntil } from 'rxjs';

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
  private readonly destroy$ = new Subject<void>();

  readonly menuItemsInput = input<SidebarMenuItem[]>([]);
  readonly title = input<string>('Workflow Suite');
  readonly logoUrl = input<string | null>(null);

  readonly collapsedChange = output<boolean>();
  readonly mobileOpenChange = output<boolean>();

  readonly collapsed = signal(false);
  readonly mobileOpen = signal(false);
  readonly expandedItems = signal<Record<string, boolean>>({});

  @HostBinding('class.mobile-open')
  get hostMobileOpen() {
    return this.mobileOpen();
  }

  readonly menuItems = computed(() => {
    const inputItems = this.menuItemsInput();
    return inputItems.length > 0 ? inputItems : this.getDefaultMenuItems();
  });

  constructor() {
    // Auto-close drawer khi đổi route (mobile)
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
    // Khóa scroll body khi drawer mở
    if (typeof document !== 'undefined') {
      document.body.style.overflow = open ? 'hidden' : '';
    }
  }

  toggleSubmenu(item: SidebarMenuItem, event: MouseEvent): void {
    if (item.children?.length) {
      event.preventDefault();
      event.stopPropagation();
      const label = item.label;
      this.expandedItems.update((prev) => ({ ...prev, [label]: !prev[label] }));
    }
  }

  isExpanded(item: SidebarMenuItem): boolean {
    return !!this.expandedItems()[item.label];
  }

  getIconPath(iconName?: string): string {
    return iconName ? this.globalIcons[iconName] || '' : '';
  }

  // 3. Thay đổi các nhãn cứng (Label) thành mã khóa dịch dạng "sidebar.*"
  private getDefaultMenuItems(): SidebarMenuItem[] {
    return [
      // === Dashboard - Entry point ===
      {
        label: 'sidebar.dashboard',
        route: '/dashboard',
        icon: 'dashboard',
      },

      // ============================================
      // ① SETUP - Thiết lập ban đầu (làm trước tiên)
      // ============================================
      {
        label: 'sidebar.section.setup',
        icon: 'users',
        children: [
          { label: 'sidebar.organizationSettings', route: '/organizations', icon: 'organizations' },
          { label: 'sidebar.teams', route: '/users/teams', icon: 'users' },
          { label: 'sidebar.users', route: '/users', icon: 'users' },
          { label: 'sidebar.services', route: '/services', icon: 'services' },
        ],
      },

      // ============================================
      // ② MODELING - Định nghĩa quy trình
      // ============================================
      {
        label: 'sidebar.section.modeling',
        icon: 'processDefinitions',
        children: [
          { label: 'sidebar.definitions', route: '/process-definitions', icon: 'processDefinitions' },
          { label: 'sidebar.topics', route: '/topics', icon: 'topics' },
        ],
      },

      // ============================================
      // ③ RUNTIME - Giám sát vận hành (dùng hàng ngày)
      // ============================================
      {
        label: 'sidebar.section.runtime',
        icon: 'processInstances',
        children: [
          { label: 'sidebar.instances', route: '/process-instances', icon: 'processInstances' },
          { label: 'sidebar.incidents', route: '/incidents', icon: 'incidents' },
          { label: 'sidebar.jobs', route: '/tasks', icon: 'tasks' },
          { label: 'sidebar.workers', route: '/services/workers', icon: 'workers' },
        ],
      },

      {
        label: 'sidebar.section.selfhealing',
        icon: 'selfhealing',
        children: [
          { label: 'sidebar.selfhealing.failures', route: '/selfhealing', icon: 'incidents' },
          { label: 'sidebar.selfhealing.approvals', route: '/selfhealing/approvals', icon: 'tasks' },
          { label: 'sidebar.selfhealing.processMap', route: '/selfhealing/process-map', icon: 'processDefinitions' },
          { label: 'sidebar.selfhealing.catalog', route: '/selfhealing/catalog', icon: 'topics' },
          { label: 'sidebar.selfhealing.analytics', route: '/selfhealing/analytics', icon: 'reports' },
          { label: 'sidebar.selfhealing.config', route: '/selfhealing/config', icon: 'settings' },
        ],
      },

      // ============================================
      // ④ ANALYSIS - Phân tích & Kiểm toán
      // ============================================
      {
        label: 'sidebar.section.analysis',
        icon: 'reports',
        children: [
          { label: 'sidebar.reports', route: '/reports', icon: 'reports' },
          { label: 'sidebar.auditLogs', route: '/audit-logs', icon: 'auditLogs' },
        ],
      },

      {
        label: 'menu.inboundWebhook.list',
        icon: 'webhook',
        route: '/inbound-webhooks',
      },

      // ============================================
      // ⑤ SYSTEM - Cấu hình hạ tầng (chỉ Admin)
      // ============================================
      {
        label: 'sidebar.section.system',
        icon: 'settings',
        children: [
          { label: 'sidebar.systemSettings', route: '/settings/system-settings', icon: 'settings' },
          { label: 'sidebar.environments', route: '/settings/environments', icon: 'settings' },
          { label: 'sidebar.authSettings', route: '/settings/auth-settings', icon: 'settings' },
          { label: 'sidebar.alertingSettings', route: '/settings/alerting-settings', icon: 'settings' },
          { label: 'sidebar.webhooks', route: '/settings/webhooks', icon: 'settings' },
          { label: 'sidebar.systemLogs', route: '/settings/system-logs', icon: 'settings' },
        ],
      },
    ];
  }
}
