// app/share/components/sidebar/sidebar.component.ts

import { Component, computed, inject, input, output, signal } from '@angular/core';
import { CommonModule } from '@angular/common';
import { RouterLink, RouterLinkActive } from '@angular/router';
import { SidebarMenuItem } from './sidebar.interface';
import { APP_ICONS } from '../../icon/icons.token';
import { TranslatePipe } from '@ngx-translate/core'; // 1. Import TranslatePipe

@Component({
    selector: 'app-sidebar',
    standalone: true,
    imports: [CommonModule, RouterLink, RouterLinkActive, TranslatePipe], // 2. Thêm TranslatePipe vào imports
    templateUrl: './sidebar.component.html',
    styleUrl: './sidebar.component.scss'
})
export class SidebarComponent {
    private readonly globalIcons = inject(APP_ICONS, { optional: true }) || {};

    readonly menuItemsInput = input<SidebarMenuItem[]>([]);
    readonly title = input<string>('Workflow Suite');
    readonly logoUrl = input<string | null>(null);

    readonly collapsedChange = output<boolean>();

    readonly collapsed = signal(false);
    readonly expandedItems = signal<Record<string, boolean>>({});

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

    // 3. Thay đổi các nhãn cứng (Label) thành mã khóa dịch dạng "sidebar.*"
    private getDefaultMenuItems(): SidebarMenuItem[] {
        return [
            {
                label: 'sidebar.dashboard',
                route: '/dashboard',
                icon: 'dashboard'
            },
            {
                label: 'sidebar.userManagement',
                icon: 'users',
                children: [
                    { label: 'sidebar.users', route: '/users', icon: 'users' },
                    { label: 'sidebar.teams', route: '/users/teams', icon: 'users' },
                ]
            },
            {
                label: 'sidebar.integration',
                icon: 'services',
                children: [
                    { label: 'sidebar.topics', route: '/topics', icon: 'topics' },
                    { label: 'sidebar.services', route: '/services', icon: 'services' },
                ]
            },
            {
                label: 'sidebar.processes',
                icon: 'processDefinitions',
                children: [
                    { label: 'sidebar.definitions', route: '/process-definitions', icon: 'processDefinitions' },
                    { label: 'sidebar.deployBpmn', route: '/process-definitions/deploy', icon: 'processDefinitions' },
                    { label: 'sidebar.instances', route: '/process-instances', icon: 'processInstances' },
                ]
            },
            {
                label: 'sidebar.operations',
                icon: 'tasks',
                children: [
                    { label: 'sidebar.tasks', route: '/tasks', icon: 'tasks' },
                    { label: 'sidebar.incidents', route: '/incidents', icon: 'incidents' },
                ]
            },
            {
                label: 'sidebar.reportsAndLogs',
                icon: 'reports',
                children: [
                    { label: 'sidebar.reports', route: '/reports', icon: 'reports' },
                    { label: 'sidebar.auditLogs', route: '/audit-logs', icon: 'auditLogs' },
                ]
            },
            {
                label: 'sidebar.settings',
                icon: 'settings',
                children: [
                    { label: 'sidebar.systemSettings', route: '/settings/system-settings', icon: 'settings' },
                    { label: 'sidebar.systemLogs', route: '/settings/system-logs', icon: 'settings' },
                    { label: 'sidebar.authSettings', route: '/settings/auth-settings', icon: 'settings' },
                    { label: 'sidebar.alertingSettings', route: '/settings/alerting-settings', icon: 'settings' },
                    { label: 'sidebar.webhooks', route: '/settings/webhooks', icon: 'settings' },
                    { label: 'sidebar.environments', route: '/settings/environments', icon: 'settings' },
                ]
            }
        ];
    }
}