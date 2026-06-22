import { createActionGroup, props, emptyProps } from '@ngrx/store';
import { TabItem, BreadcrumbState } from '../../../types/tab-history.interface';

export const TabHistoryActions = createActionGroup({
  source: 'Tab History',
  events: {
    'Upsert Tab And Breadcrumb': props<{ tab: TabItem; breadcrumb: BreadcrumbState }>(),
    'Close Tab': props<{ tabId: string }>(),
    'Close Other Tabs': props<{ activeTabId: string }>(),
    'Toggle Pin Tab': props<{ tabId: string }>(),
    'Clear All Tabs': emptyProps()
  }
});
