import { Component, inject, signal, computed } from '@angular/core';
import { CommonModule } from '@angular/common';
import { RouterLink, RouterLinkActive } from '@angular/router';
import { Store } from '@ngrx/store';
import { NgIconComponent, provideIcons } from '@ng-icons/core';
import { TranslocoModule } from '@jsverse/transloco';
import { 
  heroHome, 
  heroShieldCheck, 
  heroDocumentText, 
  heroComputerDesktop, 
  heroExclamationTriangle, 
  heroKey, 
  heroClipboardDocumentList, 
  heroBars3, 
  heroChevronLeft, 
  heroChevronRight, 
  heroChevronDown, 
  heroArrowLeftOnRectangle 
} from '@ng-icons/heroicons/outline';

import { ExtendedNavigationItem } from '../../types/sidebar.interface';
import { UserRole } from '../../types/sidebar.types';
import { ALL_MENU_ITEMS } from '../../types/sidebar.constants';
import { AuthActions } from '../../../auth/store/auth.actions';
import { AuthService } from '../../services/auth.service';

@Component({
  selector: 'um-sidebar',
  standalone: true,
  imports: [CommonModule, RouterLink, RouterLinkActive, NgIconComponent, TranslocoModule],
  templateUrl: './sidebar.component.html',
  styleUrls: ['./sidebar.component.css'],
  providers: [
    provideIcons({
      heroHome,
      heroShieldCheck,
      heroDocumentText,
      heroComputerDesktop,
      heroExclamationTriangle,
      heroKey,
      heroClipboardDocumentList,
      heroBars3,
      heroChevronLeft,
      heroChevronRight,
      heroChevronDown,
      heroArrowLeftOnRectangle
    })
  ]
})
export class SidebarComponent {
  private store = inject(Store);
  private authService = inject(AuthService);

  isCollapsed = signal<boolean>(false);
  openSubmenus = signal<Record<string, boolean>>({});
  readonly isHovered = signal(false);

  readonly isExpanded = computed(() => !this.isCollapsed() || this.isHovered());
  private hoverTimeout?: number;

  currentUser = computed(() => {
    const user = this.authService.currentUser();
    return {
      name: user ? user.username : 'Operator Admin',
      role: user ? (user.role as UserRole) : UserRole.OPERATOR,
      avatarUrl: 'https://images.unsplash.com/photo-1534528741775-53994a69daeb?w=100&h=100&fit=crop&crop=faces'
    };
  });

  readonly menuItems = computed<ExtendedNavigationItem[]>(() => {
    const user = this.currentUser();
    if (!user) return [];
    return this.filterMenuItems(ALL_MENU_ITEMS, user.role);
  });

  private filterMenuItems(items: ExtendedNavigationItem[], role: UserRole): ExtendedNavigationItem[] {
    const filtered: ExtendedNavigationItem[] = [];

    for (const item of items) {
      if (item.roles && !item.roles.includes(role)) {
        continue;
      }

      const mappedItem: ExtendedNavigationItem = {
        label: item.label,
        route: item.route,
        exact: item.exact,
        icon: item.icon,
        groupHeader: item.groupHeader
      };

      if (item.children && item.children.length > 0) {
        const filteredChildren = this.filterMenuItems(item.children, role);
        if (filteredChildren.length > 0) {
          mappedItem.children = filteredChildren;
          filtered.push(mappedItem);
        }
      } else {
        filtered.push(mappedItem);
      }
    }

    return filtered;
  }

  // Chuyá»ƒn Ä‘á»•i tiÃªu Ä‘á» thÃ´ cá»§a Menu sang mÃ£ Key tÆ°Æ¡ng á»©ng trong file JSON dá»‹ch
  getTranslationKey(label: string): string {
    const translationMap: Record<string, string> = {
      'Dashboard': 'SIDEBAR.DASHBOARD',
      'System Governor': 'SIDEBAR.GOVERNOR',
      'Tenant Management': 'SIDEBAR.TENANTS',
      'Data Providers': 'SIDEBAR.PROVIDERS',
      'Report Consumers': 'SIDEBAR.CONSUMERS',
      'Report Manager': 'SIDEBAR.MANAGER',
      'Templates Base': 'SIDEBAR.TEMPLATES',
      'Definitions Engine': 'SIDEBAR.DEFINITIONS',
      'Job Monitoring': 'SIDEBAR.JOBS',
      'Dead Letter Queue': 'SIDEBAR.DLQ',
      'Share Scope Settings': 'SIDEBAR.SHARE_SCOPE',
      'Security Audit Trail': 'SIDEBAR.AUDIT_TRAIL'
    };
    return translationMap[label] || label;
  }

  onMouseEnter(): void {
    if (!this.isCollapsed()) return;
    this.hoverTimeout = window.setTimeout(() => {
      this.isHovered.set(true);
    }, 250);
  }

  onMouseLeave(): void {
    if (this.hoverTimeout) {
      clearTimeout(this.hoverTimeout);
    }
    this.isHovered.set(false);
  }

  toggleSidebar(): void {
    const nextState = !this.isCollapsed();
    this.isCollapsed.set(nextState);

    if (nextState) {
      this.isHovered.set(false);
      this.openSubmenus.set({});
    }
  }

  toggleSubmenu(item: ExtendedNavigationItem): void {
    if (!item.children || item.children.length === 0) return;
    this.openSubmenus.update(prev => ({
      ...prev,
      [item.label]: !prev[item.label]
    }));
  }

  isSubmenuOpen(item: ExtendedNavigationItem): boolean {
    return !!this.openSubmenus()[item.label];
  }

  logout(): void {
    this.store.dispatch(AuthActions.logout());
  }
}
