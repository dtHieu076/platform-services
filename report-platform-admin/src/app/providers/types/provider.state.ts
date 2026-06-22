import { ProviderRegistration } from '../../shared/types/provider.model';
import { LoadingState } from '../../shared/types/common.model';

export interface ProviderState {
  providers: ProviderRegistration[];
  status: LoadingState;
  error: string | null;
}

export const initialProviderState: ProviderState = {
  providers: [],
  status: 'idle',
  error: null
};
