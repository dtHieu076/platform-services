import { createFeatureSelector, createSelector } from '@ngrx/store';
import { TabHistoryState } from '../../../types/tab-history.interface';

export const selectTabHistoryState = createFeatureSelector<TabHistoryState>('tabHistory');

export const selectAllTabs = createSelector(
  selectTabHistoryState,
  (state) => state.tabs
);

export const selectActiveTabId = createSelector(
  selectTabHistoryState,
  (state) => state.activeTabId
);

export const selectBreadcrumb = createSelector(
  selectTabHistoryState,
  (state) => state.breadcrumb
);
