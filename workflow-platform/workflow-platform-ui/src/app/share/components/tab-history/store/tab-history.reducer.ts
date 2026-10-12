import { createFeature, createReducer, on } from '@ngrx/store';
import { TabHistoryActions } from './tab-history.action';
import { TabHistoryState } from '../types/tab-history.interface';

const initialState: TabHistoryState = {
  tabs: [],
  activeTabId: null,
};

export const tabHistoryFeature = createFeature({
  name: 'tabHistory',
  reducer: createReducer(
    initialState,

    on(TabHistoryActions.upsertTab, (state, { tab }): TabHistoryState => {
      const exists = state.tabs.some((t) => t.id === tab.id);
      return {
        tabs: exists ? state.tabs : [...state.tabs, tab],
        activeTabId: tab.id,
      };
    }),

    on(TabHistoryActions.closeTab, (state, { tabId }): TabHistoryState => {
      const closedIndex = state.tabs.findIndex((t) => t.id === tabId);
      const remaining = state.tabs.filter((t) => t.id !== tabId);

      if (state.activeTabId !== tabId) {
        return { ...state, tabs: remaining };
      }

      if (remaining.length === 0) {
        return { tabs: [], activeTabId: null };
      }

      // Ưu tiên tab bên trái tab vừa đóng; nếu đóng tab đầu thì lấy tab kế tiếp
      const nextIndex = Math.max(0, closedIndex - 1);
      return { tabs: remaining, activeTabId: remaining[nextIndex].id };
    }),

    on(TabHistoryActions.closeOtherTabs, (state, { keepTabId }): TabHistoryState => ({
      ...state,
      tabs: state.tabs.filter((t) => t.id === keepTabId || t.pinned),
    })),

    on(TabHistoryActions.closeAllTabs, (state): TabHistoryState => {
      const pinned = state.tabs.filter((t) => t.pinned);
      return {
        tabs: pinned,
        activeTabId: pinned[0]?.id ?? null,
      };
    }),

    on(TabHistoryActions.togglePinTab, (state, { tabId }): TabHistoryState => ({
      ...state,
      tabs: state.tabs.map((t) => (t.id === tabId ? { ...t, pinned: !t.pinned } : t)),
    })),

    on(TabHistoryActions.clearAll, (): TabHistoryState => initialState),
  ),
});

// Export destructured — giữ API quen thuộc
export const {
  name: tabHistoryFeatureKey,
  reducer: tabHistoryReducer,
  selectTabs,
  selectActiveTabId,
} = tabHistoryFeature;
