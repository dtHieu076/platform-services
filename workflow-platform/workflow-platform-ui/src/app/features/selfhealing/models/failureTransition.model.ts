import type { FailureStatus } from './failure.model';

export type TransitionActorType = 'USER' | 'SYSTEM' | 'POLICY';

export interface FailureTransition {
  readonly id: string;
  readonly failureId: string;
  readonly fromStatus: FailureStatus | null;
  readonly toStatus: FailureStatus;
  readonly reason: string | null;
  readonly actorType: TransitionActorType;
  readonly actorId: string | null;
  readonly actorName: string | null;
  readonly occurredAt: string;
}
