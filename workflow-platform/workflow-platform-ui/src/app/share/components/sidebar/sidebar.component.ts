import { Component, computed, inject, input, output, signal } from '@angular/core';
import { CommonModule } from '@angular/common';
import { RouterLink, RouterLinkActive } from '@angular/router';
import { SidebarMenuItem } from './sidebar.interface';
import { APP_ICONS } from '../../icon/icons.token';


@Component({
    selector: 'app-sidebar',
    standalone: true,
    imports: [CommonModule, RouterLink, RouterLinkActive],
    templateUrl: './sidebar.component.html',
    styleUrl: './sidebar.component.scss'
})
export class SidebarComponent {
    // Tiêm (inject) danh sách icon đã đăng ký toàn cục từ app.config
    private readonly globalIcons = inject(APP_ICONS, { optional: true }) || {};

    // Các Inputs cấu hình từ bên ngoài
    readonly menuItemsInput = input<SidebarMenuItem[]>([]);
    readonly title = input<string>('Workflow Suite');
    readonly logoUrl = input<string | null>(null);

    // Phát tín hiệu ra ngoài khi Sidebar thu gọn/mở rộng
    readonly collapsedChange = output<boolean>();

    // Quản lý trạng thái nội bộ của Sidebar
    readonly collapsed = signal(false);
    readonly expandedItems = signal<Record<string, boolean>>({});

    // Nếu không truyền menuItemsInput, dùng Menu mặc định theo cấu trúc app.routes.ts
    readonly menuItems = computed(() => {
        const inputItems = this.menuItemsInput();
        return inputItems.length > 0 ? inputItems : this.getDefaultMenuItems();
    });

    toggleCollapse(): void {
        this.collapsed.update(val => !val);
        this.collapsedChange.emit(this.collapsed());
    }

    toggleSubmenu(item: SidebarMenuItem, event: MouseEvent): void {
        if (item.children && item.children.length > 0) {
            event.preventDefault();
            event.stopPropagation();
            const label = item.label;
            this.expandedItems.update(prev => ({
                ...prev,
                [label]: !prev[label]
            }));
        }
    }

    isExpanded(item: SidebarMenuItem): boolean {
        return !!this.expandedItems()[item.label];
    }

    getIconPath(iconName?: string): string {
        if (!iconName) return '';
        return this.globalIcons[iconName] || '';
    }

    private getDefaultMenuItems(): SidebarMenuItem[] {
        return [
            { label: 'Dashboard', route: '/dashboard', icon: 'dashboard' },
            { label: 'Process Definitions', route: '/process-definitions', icon: 'processDefinitions' },
            { label: 'Process Instances', route: '/process-instances', icon: 'processInstances' },
            { label: 'Tasks', route: '/tasks', icon: 'tasks' },
            { label: 'Incidents', route: '/incidents', icon: 'incidents' },
            { label: 'Topics', route: '/topics', icon: 'topics' },
            { label: 'Services', route: '/services', icon: 'services' },
            { label: 'Users', route: '/users', icon: 'users' },
            {
                label: 'Reports & Logs',
                icon: 'reports',
                children: [
                    { label: 'Reports', route: '/reports', icon: 'reports' },
                    { label: 'Audit Logs', route: '/audit-logs', icon: 'auditLogs' }
                ]
            },
            {
                label: 'Settings',
                icon: 'settings',
                children: [
                    { label: 'System Settings', route: '/settings/system-settings', icon: 'settings' },
                    { label: 'Auth Settings', route: '/settings/auth-settings', icon: 'settings' },
                    { label: 'Alerting Settings', route: '/settings/alerting-settings', icon: 'settings' },
                    { label: 'Environments', route: '/settings/environments', icon: 'settings' },
                    { label: 'Webhooks', route: '/settings/webhooks', icon: 'settings' }
                ]
            }
        ];
    }
}