import { OperationStatus } from '../../../../share/state/operation-status';
import { ApplicationError } from '../../../../core/http/http-error.util';
import { BackgroundJobResponse } from '../../models/index';

export interface BackgroundJobProgressState {
    pollingStatus: 'idle' | 'polling' | 'stopped';
    job: BackgroundJobResponse | null;
    pollError: ApplicationError | null;
    cancelStatus: OperationStatus;
    cancelError: ApplicationError | null;
}

export const initialBackgroundJobProgressState: BackgroundJobProgressState = {
    pollingStatus: 'idle',
    job: null,
    pollError: null,
    cancelStatus: 'idle',
    cancelError: null
};
