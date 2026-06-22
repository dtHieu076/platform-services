import { AdminUser } from '../../shared/types/auth.model';
import { LoadingState } from '../../shared/types/common.model';

export interface AuthState {
  user: AdminUser | null;
  status: LoadingState;
  error: string | null;
}

export const initialAuthState: AuthState = {
  user: null,
  status: 'idle',
  error: null
};
