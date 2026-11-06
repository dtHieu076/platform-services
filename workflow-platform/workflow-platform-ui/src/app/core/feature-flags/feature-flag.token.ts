import { InjectionToken } from '@angular/core';

export interface FeatureFlags {
  readonly timelineEnabled: boolean;
  readonly interactiveDiagramEnabled: boolean;
  readonly selfhealingEnabled: boolean;
  readonly selfhealingAiEnabled: boolean;
}

export const FEATURE_FLAGS = new InjectionToken<FeatureFlags>('FEATURE_FLAGS');

export const DEFAULT_FEATURE_FLAGS: FeatureFlags = {
  timelineEnabled: true,
  interactiveDiagramEnabled: false,
  selfhealingEnabled: true,
  selfhealingAiEnabled: true,
};
