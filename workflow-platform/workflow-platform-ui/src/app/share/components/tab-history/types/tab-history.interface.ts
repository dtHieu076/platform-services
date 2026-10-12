export interface TabItem {
  /** URL làm unique ID, ví dụ '/process-definitions/pd-123' */
  readonly id: string;
  /** i18n key hoặc text thuần */
  readonly title: string;
  /** Tên icon tra trong APP_ICONS */
  readonly icon?: string;
  /** Nếu true → tab không có nút X, không bị closeOthers/closeAll đóng */
  readonly pinned?: boolean;
  /** Nếu true → title là i18n key, cần pipe translate */
  readonly translateTitle?: boolean;
}

export interface TabHistoryState {
  readonly tabs: readonly TabItem[];
  readonly activeTabId: string | null;
}
