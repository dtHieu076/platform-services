import { OperationStatus } from '../../../../share/state/operation-status';
import { ApplicationError } from '../../../../core/http/http-error.util';
﻿import { IncidentDetailResponse } from '../../models/incident.models';

export interface IncidentDetailState {
  status: OperationStatus;
  detail: IncidentDetailResponse | null;
  error: ApplicationError | null;
  lastLoadId: string | null;

  actionStatus: OperationStatus;
  actionError: ApplicationError | null;

  commentStatus: OperationStatus;
  commentError: ApplicationError | null;

  confirmingAction: 'retry' | 'resolve' | null;
}

export const initialIncidentDetailState: IncidentDetailState = {
  status: 'idle',
  detail: null,
  error: null,
  lastLoadId: null,
  actionStatus: 'idle',
  actionError: null,
  commentStatus: 'idle',
  commentError: null,
  confirmingAction: null,
};
