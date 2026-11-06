import { createFeatureSelector, createReducer, on } from '@ngrx/store';

import { ErrorCatalogActions } from './error-catalog.action';
import { ErrorCatalogState, initialErrorCatalogState } from '../types/error-catalog.state';

export const errorCatalogReducer = createReducer(
  initialErrorCatalogState,

  // List
  on(ErrorCatalogActions.loadList, (state, { filter }): ErrorCatalogState => ({
    ...state,
    status: 'loading',
    error: null,
    filter: filter ? { ...state.filter, ...filter } : state.filter,
  })),
  on(ErrorCatalogActions.loadListSuccess, (state, { items, pagination }): ErrorCatalogState => ({
    ...state,
    status: 'succeeded',
    items,
    pagination,
    error: null,
  })),
  on(ErrorCatalogActions.loadListFailure, (state, { error }): ErrorCatalogState => ({
    ...state,
    status: 'failed',
    error,
  })),
  on(ErrorCatalogActions.changeFilter, (state, { patch }): ErrorCatalogState => ({
    ...state,
    filter: { ...state.filter, ...patch, page: patch.page ?? 1 },
  })),

  // Detail
  on(ErrorCatalogActions.loadDetail, (state): ErrorCatalogState => ({
    ...state,
    detailStatus: 'loading',
    detailError: null,
  })),
  on(ErrorCatalogActions.loadDetailSuccess, (state, { entry }): ErrorCatalogState => ({
    ...state,
    detailStatus: 'succeeded',
    detail: entry,
  })),
  on(ErrorCatalogActions.loadDetailFailure, (state, { error }): ErrorCatalogState => ({
    ...state,
    detailStatus: 'failed',
    detailError: error,
  })),

  // Form
  on(ErrorCatalogActions.openFormCreate, (state): ErrorCatalogState => ({
    ...state,
    form: { open: true, mode: 'create', editingId: null, status: 'idle', error: null },
  })),
  on(ErrorCatalogActions.openFormEdit, (state, { entry }): ErrorCatalogState => ({
    ...state,
    form: { open: true, mode: 'edit', editingId: entry.id, status: 'idle', error: null },
  })),
  on(ErrorCatalogActions.closeForm, (state): ErrorCatalogState => ({
    ...state,
    form: { ...state.form, open: false },
  })),
  on(ErrorCatalogActions.submitForm, (state): ErrorCatalogState => ({
    ...state,
    form: { ...state.form, status: 'loading', error: null },
  })),
  on(ErrorCatalogActions.submitFormSuccess, (state, { entry, mode }): ErrorCatalogState => ({
    ...state,
    form: { ...state.form, open: false, status: 'succeeded' },
    items: mode === 'create' ? [entry, ...state.items] : state.items.map((e) => (e.id === entry.id ? entry : e)),
    detail: state.detail?.id === entry.id ? entry : state.detail,
  })),
  on(ErrorCatalogActions.submitFormFailure, (state, { error }): ErrorCatalogState => ({
    ...state,
    form: { ...state.form, status: 'failed', error },
  })),

  // Delete
  on(ErrorCatalogActions.deleteEntrySuccess, (state, { id }): ErrorCatalogState => ({
    ...state,
    items: state.items.filter((e) => e.id !== id),
  })),

  // Suggestions
  on(ErrorCatalogActions.loadSuggestions, (state): ErrorCatalogState => ({
    ...state,
    suggestionsStatus: 'loading',
    suggestionsError: null,
  })),
  on(ErrorCatalogActions.loadSuggestionsSuccess, (state, { items }): ErrorCatalogState => ({
    ...state,
    suggestionsStatus: 'succeeded',
    suggestions: items,
  })),
  on(ErrorCatalogActions.loadSuggestionsFailure, (state, { error }): ErrorCatalogState => ({
    ...state,
    suggestionsStatus: 'failed',
    suggestionsError: error,
  })),
  on(ErrorCatalogActions.approveSuggestionSuccess, (state, { id, entry }): ErrorCatalogState => ({
    ...state,
    suggestions: state.suggestions.filter((s) => s.id !== id),
    items: [entry, ...state.items],
  })),
  on(ErrorCatalogActions.rejectSuggestionSuccess, (state, { id }): ErrorCatalogState => ({
    ...state,
    suggestions: state.suggestions.filter((s) => s.id !== id),
  })),

  // Match test
  on(ErrorCatalogActions.runMatchTest, (state): ErrorCatalogState => ({
    ...state,
    matchTest: { status: 'loading', result: null, error: null },
  })),
  on(ErrorCatalogActions.runMatchTestSuccess, (state, { result }): ErrorCatalogState => ({
    ...state,
    matchTest: { status: 'succeeded', result, error: null },
  })),
  on(ErrorCatalogActions.runMatchTestFailure, (state, { error }): ErrorCatalogState => ({
    ...state,
    matchTest: { status: 'failed', result: null, error },
  })),
  on(ErrorCatalogActions.resetMatchTest, (state): ErrorCatalogState => ({
    ...state,
    matchTest: { status: 'idle', result: null, error: null },
  })),

  on(ErrorCatalogActions.reset, (): ErrorCatalogState => ({ ...initialErrorCatalogState })),
);

export const selectErrorCatalogState = createFeatureSelector<ErrorCatalogState>('errorCatalog');
