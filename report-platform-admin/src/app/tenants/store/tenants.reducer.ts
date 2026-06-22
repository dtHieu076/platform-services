import { createFeature, createReducer, on } from '@ngrx/store';
import { TenantActions } from './tenants.actions';
import { initialTenantState } from '../types/tenant.state';

export const tenantsFeature = createFeature({
  name: 'tenants',
  reducer: createReducer(
    initialTenantState,
    on(TenantActions.loadTenants, (state) => ({ ...state, status: 'loading' as const })),
    on(TenantActions.loadTenantsSuccess, (state, { tenants }) => ({ ...state, status: 'success' as const, tenants })),
    on(TenantActions.loadTenantsFailure, (state, { error }) => ({ ...state, status: 'error' as const, error })),
    on(TenantActions.createTenantSuccess, (state, { tenant }) => ({ ...state, tenants: [tenant, ...state.tenants] })),
    on(TenantActions.updateStatusSuccess, (state, { tenant }) => ({
      ...state,
      tenants: state.tenants.map(t => t.id === tenant.id ? tenant : t)
    }))
  )
});
