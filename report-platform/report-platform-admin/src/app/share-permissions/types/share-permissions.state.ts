import { SharePermission } from '../../shared/types/share-permission.model';
import { LoadingState } from '../../shared/types/common.model';

export interface SharePermissionsState {
  permissions: SharePermission[];
  status: LoadingState;
  error: string | null;
}

export const initialSharePermissionsState: SharePermissionsState = {
  permissions: [],
  status: 'idle',
  error: null
};
