import { createActionGroup, emptyProps, props } from '@ngrx/store';
import { ConsumerRegistration } from '../../shared/types/consumer.model';

export const ConsumerActions = createActionGroup({
  source: 'Consumers',
  events: {
    'Load Consumers': emptyProps(),
    'Load Consumers Success': props<{ consumers: ConsumerRegistration[] }>(),
    'Load Consumers Failure': props<{ error: string }>(),
    'Register Consumer': props<{ payload: Partial<ConsumerRegistration> }>(),
    'Register Consumer Success': props<{ consumer: ConsumerRegistration & { apiKey: string } }>(),
    'Register Consumer Failure': props<{ error: string }>(),
    'Regenerate Key': props<{ id: string }>(),
    'Regenerate Key Success': props<{ id: string; apiKey: string; apiKeyPrefix: string }>(),
    'Regenerate Key Failure': props<{ error: string }>()
  }
});
