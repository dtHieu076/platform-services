import { createReducer, on } from '@ngrx/store';
import { TopicListState, initialTopicListState } from '../types/topic-list.state';
import { TopicListActions } from './topic-list.action';

export const topicListReducer = createReducer(
  initialTopicListState,
  on(TopicListActions.loadList, (state) => ({
    ...state,
    status: 'loading',
    error: null,
  })),
  on(TopicListActions.loadListSuccess, (state, { response }) => ({
    ...state,
    status: 'succeeded',
    items: response.data || [],
    pagination: response.pagination || null,
  })),
  on(TopicListActions.loadListFailure, (state, { error }) => ({
    ...state,
    status: 'failed',
    error,
  })),
  on(TopicListActions.updateConfig, (state) => ({
    ...state,
    actionStatus: 'loading',
    actionError: null,
  })),
  on(TopicListActions.updateConfigSuccess, (state, { response }) => ({
    ...state,
    actionStatus: 'succeeded',
    items: state.items.map((item) =>
      item.id === response.id ? { ...item, ...response } : item
    ),
  })),
  on(TopicListActions.updateConfigFailure, (state, { error }) => ({
    ...state,
    actionStatus: 'failed',
    actionError: error,
  })),
  on(TopicListActions.reset, () => ({
    ...initialTopicListState,
  })),
);
