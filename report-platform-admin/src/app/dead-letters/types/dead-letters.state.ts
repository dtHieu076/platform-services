import { DeadLetterRecord } from '../../shared/types/dead-letter.model';
import { LoadingState } from '../../shared/types/common.model';

export interface DeadLettersState {
  records: DeadLetterRecord[];
  status: LoadingState;
  error: string | null;
}

export const initialDeadLettersState: DeadLettersState = {
  records: [],
  status: 'idle',
  error: null
};
