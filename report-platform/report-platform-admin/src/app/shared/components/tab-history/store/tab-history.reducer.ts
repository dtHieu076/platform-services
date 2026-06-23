import { createReducer, on } from '@ngrx/store';
import { TabHistoryActions } from './tab-history.actions';
import { TabHistoryState } from '../../../types/tab-history.interface';

export const initialTabHistoryState: TabHistoryState = {
  tabs: [],
  activeTabId: null,
  breadcrumb: null
};

export const tabHistoryReducer = createReducer(
  initialTabHistoryState,

  on(TabHistoryActions.upsertTabAndBreadcrumb, (state, { tab, breadcrumb }) => {
    const tabExists = state.tabs.some(t => t.id === tab.id);
    return {
      ...state,
      tabs: tabExists ? state.tabs : [...state.tabs, tab],
      activeTabId: tab.id,
      breadcrumb: breadcrumb
    };
  }),

  on(TabHistoryActions.closeTab, (state, { tabId }) => {
    const updatedTabs = state.tabs.filter(t => t.id !== tabId);
    let newActiveId = state.activeTabId;

    if (state.activeTabId === tabId) {
      const closedTabIndex = state.tabs.findIndex(t => t.id === tabId);
      if (updatedTabs.length > 0) {
        const nextActiveIndex = Math.max(0, closedTabIndex - 1);
        newActiveId = updatedTabs[nextActiveIndex].id;
      } else {
        newActiveId = null;
      }
    }

    return {
      ...state,
      tabs: updatedTabs,
      activeTabId: newActiveId,
      breadcrumb: newActiveId ? state.breadcrumb : null
    };
  }),

  on(TabHistoryActions.togglePinTab, (state, { tabId }) => ({
    ...state,
    tabs: state.tabs.map(t => t.id === tabId ? { ...t, pinned: !t.pinned } : t)
  })),

  on(TabHistoryActions.closeOtherTabs, (state, { activeTabId }) => ({
    ...state,
    tabs: state.tabs.filter(t => t.id === activeTabId || t.pinned),
    activeTabId: activeTabId
  })),

  on(TabHistoryActions.clearAllTabs, (state) => {
    const pinnedTabs = state.tabs.filter(t => t.pinned);
    const newActiveId = pinnedTabs.length > 0 ? pinnedTabs[0].id : null;
    return {
      ...state,
      tabs: pinnedTabs,
      activeTabId: state.tabs.find(t => t.id === state.activeTabId)?.pinned ? state.activeTabId : newActiveId
    };
  })
);
