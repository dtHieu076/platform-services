import { WebhookResponse, Pagination } from "../../../../core/api";

export interface WebhookListState {
  status: "idle" | "loading" | "succeeded" | "failed";
  items: WebhookResponse[];
  pagination: Pagination | null;
  error: any | null;
  actionStatus: "idle" | "loading" | "succeeded" | "failed";
  actionError: any | null;
}

export const initialWebhookListState: WebhookListState = {
  status: "idle",
  items: [],
  pagination: null,
  error: null,
  actionStatus: "idle",
  actionError: null,
};
