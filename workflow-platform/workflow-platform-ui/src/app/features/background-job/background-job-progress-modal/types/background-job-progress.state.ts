import { BackgroundJobResponse } from '../../../../core/api';

export interface BackgroundJobProgressState {
    pollingStatus: 'idle' | 'polling' | 'stopped';
    job: BackgroundJobResponse | null;
    pollError: any | null;
    cancelStatus: 'idle' | 'loading' | 'succeeded' | 'failed';
    cancelError: any | null;
}

export const initialBackgroundJobProgressState: BackgroundJobProgressState = {
    pollingStatus: 'idle',
    job: null,
    pollError: null,
    cancelStatus: 'idle',
    cancelError: null
};