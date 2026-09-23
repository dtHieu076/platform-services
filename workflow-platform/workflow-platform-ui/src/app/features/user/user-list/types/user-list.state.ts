import { OperationStatus } from '../../../../share/state/operation-status';
import { ApplicationError } from '../../../../core/http/http-error.util';
﻿import { UserResponse } from '../../models/index';
import {Pagination} from '../../../../share/contracts/http';

export interface UserListState {
  status: OperationStatus;
  items: UserResponse[];
  pagination: Pagination | null;
  error: ApplicationError | null;
  actionStatus: OperationStatus;
  actionError: ApplicationError | null;
}

export const initialUserListState: UserListState = {
  status: 'idle',
  items: [],
  pagination: null,
  error: null,
  actionStatus: 'idle',
  actionError: null,
};
