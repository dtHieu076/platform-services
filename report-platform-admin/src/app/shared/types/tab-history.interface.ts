export interface TabItem {
  id: string;        // Target URL acting as unique identifier
  title: string;
  icon?: string;
  pinned?: boolean;
}

export interface BreadcrumbParent {
  label: string;
  url?: string;
}

export interface BreadcrumbState {
  parents: BreadcrumbParent[];
  current: string;
  icon?: string;
}

export interface TabHistoryState {
  tabs: TabItem[];
  activeTabId: string | null;
  breadcrumb: BreadcrumbState | null;
}
