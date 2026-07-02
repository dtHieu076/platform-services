import { createActionGroup, emptyProps, props } from "@ngrx/store";
import {
  CreateWebhookRequest,
  PageResponseWebhookResponse,
  WebhookResponse
} from "../../../../core/api";

export interface WebhookFilter {
  page?: number;
  pageSize?: number;
}

export const WebhookListActions = createActionGroup({
  source: "WebhookList",
  events: {
    "Load List": props<{ filter: WebhookFilter }>(),
    "Load List Success": props<{ response: PageResponseWebhookResponse }>(),
    "Load List Failure": props<{ error: any }>(),
    "Create": props<{ request: CreateWebhookRequest }>(),
    "Create Success": props<{ response: WebhookResponse }>(),
    "Create Failure": props<{ error: any }>(),
    "Delete": props<{ id: string }>(),
    "Delete Success": props<{ id: string }>(),
    "Delete Failure": props<{ error: any }>(),
    "Reset": emptyProps(),
  },
});
