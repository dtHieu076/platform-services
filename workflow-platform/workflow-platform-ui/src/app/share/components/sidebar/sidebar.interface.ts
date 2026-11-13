export interface SidebarMenuItem {
  readonly id: string;
  readonly labelKey: string;
  readonly route?: string;
  readonly icon?: string;
  readonly matchMode?: 'exact' | 'prefix' | 'auto';
  readonly roles?: readonly string[];
  readonly featureFlag?: string;
  readonly children?: readonly SidebarMenuItem[];
}