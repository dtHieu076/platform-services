import { UserRole } from './sidebar.types';

export interface NavigationItem {
  label: string;
  route?: string;
  exact?: boolean;
  icon?: string;
  children?: NavigationItem[];
}

export interface ExtendedNavigationItem extends NavigationItem {
  roles?: UserRole[];
  groupHeader?: string;
  children?: ExtendedNavigationItem[];
}
