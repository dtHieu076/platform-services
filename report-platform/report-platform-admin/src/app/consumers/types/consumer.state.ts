import { ConsumerRegistration } from '../../shared/types/consumer.model';
import { LoadingState } from '../../shared/types/common.model';

export interface ConsumerState {
  consumers: ConsumerRegistration[];
  status: LoadingState;
  error: string | null;
}

export const initialConsumerState: ConsumerState = {
  consumers: [],
  status: 'idle',
  error: null
};
