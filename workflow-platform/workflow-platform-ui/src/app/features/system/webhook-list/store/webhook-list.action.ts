import { ApplicationError } from '../../../../core/http/http-error.util';
import { Pagination } from '../../../../share/contracts/http';
﻿import { createActionGroup, emptyProps, props } from "@ngrx/store";
import { CreateWebhookRequest, WebhookResponse } from '../models';
import { WebhookFilter } from '../types/webhook-list.interface';

export const WebhookListActions = createActionGroup({
  source: "WebhookList",
  events: {
    "Load List": props<{ filter: WebhookFilter }>(),
    "Load List Success": props<{ items: Array<WebhookResponse>; pagination: Pagination | null }>(),
    "Load List Failure": props<{ error: ApplicationError }>(),
    "Create": props<{ request: CreateWebhookRequest }>(),
    "Create Success": props<{ response: WebhookResponse }>(),
    "Create Failure": props<{ error: ApplicationError }>(),
    "Delete": props<{ id: string }>(),
    "Delete Success": props<{ id: string }>(),
    "Delete Failure": props<{ error: ApplicationError }>(),
    "Reset": emptyProps(),
  },
});
