import { OperationStatus } from '../../../../share/state/operation-status';
import { ApplicationError } from '../../../../core/http/http-error.util';
﻿import { WebhookResponse } from '../models';
import {Pagination} from '../../../../share/contracts/http';

export interface WebhookListState {
  status: OperationStatus;
  items: WebhookResponse[];
  pagination: Pagination | null;
  error: ApplicationError | null;
  actionStatus: OperationStatus;
  actionError: ApplicationError | null;
}

export const initialWebhookListState: WebhookListState = {
  status: "idle",
  items: [],
  pagination: null,
  error: null,
  actionStatus: "idle",
  actionError: null,
};
