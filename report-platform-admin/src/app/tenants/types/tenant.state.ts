import { Tenant } from '../../shared/types/tenant.model';
import { LoadingState } from '../../shared/types/common.model';

export interface TenantState {
  tenants: Tenant[];
  selectedTenant: Tenant | null;
  status: LoadingState;
  error: string | null;
}

export const initialTenantState: TenantState = {
  tenants: [],
  selectedTenant: null,
  status: 'idle',
  error: null
};
