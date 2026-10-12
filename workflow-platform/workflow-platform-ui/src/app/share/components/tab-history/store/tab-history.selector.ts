import { createSelector } from '@ngrx/store';
import { selectActiveTabId, selectTabs } from './tab-history.reducer';

export const selectHasTabs = createSelector(selectTabs, (tabs) => tabs.length > 0);

export const selectActiveTab = createSelector(
  selectTabs,
  selectActiveTabId,
  (tabs, activeId) => tabs.find((t) => t.id === activeId) ?? null,
);
