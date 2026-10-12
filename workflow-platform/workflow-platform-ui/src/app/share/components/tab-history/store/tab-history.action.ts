import { createActionGroup, emptyProps, props } from '@ngrx/store';
import { TabItem } from '../types/tab-history.interface';

export const TabHistoryActions = createActionGroup({
  source: 'Tab History',
  events: {
    'Upsert Tab': props<{ tab: TabItem }>(),
    'Close Tab': props<{ tabId: string }>(),
    'Close Other Tabs': props<{ keepTabId: string }>(),
    'Close All Tabs': emptyProps(),
    'Toggle Pin Tab': props<{ tabId: string }>(),
    'Clear All': emptyProps(),
  },
});
