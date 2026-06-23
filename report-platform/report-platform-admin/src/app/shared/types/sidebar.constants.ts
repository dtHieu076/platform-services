import { ExtendedNavigationItem } from './sidebar.interface';
import { UserRole } from './sidebar.types';

export const ALL_MENU_ITEMS: ExtendedNavigationItem[] = [
  {
    label: 'Dashboard',
    route: '/dashboard',
    icon: 'heroHome',
    roles: [UserRole.SUPER_ADMIN, UserRole.OPERATOR, UserRole.HR_MANAGER],
    exact: true
  },
  {
    label: 'System Governor',
    icon: 'heroShieldCheck',
    roles: [UserRole.SUPER_ADMIN, UserRole.OPERATOR],
    children: [
      { label: 'Tenant Management', route: '/tenants' },
      { label: 'Data Providers', route: '/providers' },
      { label: 'Report Consumers', route: '/consumers' }
    ]
  },
  {
    label: 'Report Manager',
    icon: 'heroDocumentText',
    roles: [UserRole.SUPER_ADMIN, UserRole.OPERATOR],
    children: [
      { label: 'Templates Base', route: '/templates' },
      { label: 'Definitions Engine', route: '/report-definitions' }
    ]
  },
  {
    label: 'Job Monitoring',
    route: '/jobs',
    icon: 'heroComputerDesktop',
    roles: [UserRole.SUPER_ADMIN, UserRole.OPERATOR]
  },
  {
    label: 'Dead Letter Queue',
    route: '/dead-letters',
    icon: 'heroExclamationTriangle',
    roles: [UserRole.SUPER_ADMIN, UserRole.OPERATOR]
  },
  {
    label: 'Share Scope Settings',
    route: '/share-permissions',
    icon: 'heroKey',
    roles: [UserRole.SUPER_ADMIN]
  },
  {
    label: 'Security Audit Trail',
    route: '/audit-logs',
    icon: 'heroClipboardDocumentList',
    roles: [UserRole.SUPER_ADMIN, UserRole.OPERATOR]
  }
];
