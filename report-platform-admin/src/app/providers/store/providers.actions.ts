import { createActionGroup, emptyProps, props } from '@ngrx/store';
import { ProviderRegistration } from '../../shared/types/provider.model';

export const ProviderActions = createActionGroup({
  source: 'Providers',
  events: {
    'Load Providers': emptyProps(),
    'Load Providers Success': props<{ providers: ProviderRegistration[] }>(),
    'Load Providers Failure': props<{ error: string }>(),
    'Register Provider': props<{ payload: Partial<ProviderRegistration> }>(),
    'Register Provider Success': props<{ provider: ProviderRegistration & { apiKey: string } }>(),
    'Register Provider Failure': props<{ error: string }>(),
    'Regenerate Key': props<{ id: string }>(),
    'Regenerate Key Success': props<{ id: string; apiKey: string; apiKeyPrefix: string }>(),
    'Regenerate Key Failure': props<{ error: string }>()
  }
});
