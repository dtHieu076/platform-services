import { createReducer, on } from "@ngrx/store";
import { WebhookListState, initialWebhookListState } from "../types/webhook-list.state";
import { WebhookListActions } from "./webhook-list.action";

export const webhookListReducer = createReducer(
  initialWebhookListState,
  on(WebhookListActions.loadList, (state) => ({
    ...state,
    status: "loading",
    error: null,
  })),
  on(WebhookListActions.loadListSuccess, (state, { response }) => ({
    ...state,
    status: "succeeded",
    items: response.data || [],
    pagination: response.pagination || null,
  })),
  on(WebhookListActions.loadListFailure, (state, { error }) => ({
    ...state,
    status: "failed",
    error,
  })),
  on(WebhookListActions.create, (state) => ({
    ...state,
    actionStatus: "loading",
    actionError: null,
  })),
  on(WebhookListActions.createSuccess, (state, { response }) => ({
    ...state,
    actionStatus: "succeeded",
    items: [response, ...state.items],
  })),
  on(WebhookListActions.createFailure, (state, { error }) => ({
    ...state,
    actionStatus: "failed",
    actionError: error,
  })),
  on(WebhookListActions.deleteSuccess, (state, { id }) => ({
    ...state,
    actionStatus: "succeeded",
    items: state.items.filter((item) => item.id !== id),
  })),
  on(WebhookListActions.reset, () => ({
    ...initialWebhookListState,
  })),
);
