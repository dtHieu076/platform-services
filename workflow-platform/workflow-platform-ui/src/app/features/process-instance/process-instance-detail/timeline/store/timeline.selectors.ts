import { createSelector } from '@ngrx/store';
import { selectTimelineState } from './timeline.reducer';
import { TimelineEvent } from '../../../models';
import { categoryOf, hasError, TimelineFilterCategory } from '../types/timeline.interface';

export const selectTimelineStatus = createSelector(selectTimelineState, (s) => s.status);
export const selectTimelineError = createSelector(selectTimelineState, (s) => s.error);
export const selectExpandedEventIds = createSelector(selectTimelineState, (s) => s.expandedEventIds);
export const selectFilterCategory = createSelector(selectTimelineState, (s) => s.filterCategory);
export const selectOnlyErrors = createSelector(selectTimelineState, (s) => s.onlyErrors);
export const selectSearchQuery = createSelector(selectTimelineState, (s) => s.searchQuery);
export const selectHasMore = createSelector(selectTimelineState, (s) => s.events.length < s.totalItems);
export const selectLoadingMore = createSelector(selectTimelineState, (s) => s.loadingMore);

export const selectFilteredEvents = createSelector(selectTimelineState, (state): TimelineEvent[] => {
  const { events, filterCategory, onlyErrors, searchQuery } = state;

  return events.filter((event) => {
    if (onlyErrors && !hasError(event)) return false;

    if (filterCategory !== 'ALL') {
      const cat: TimelineFilterCategory = categoryOf(event.eventType);
      if (cat !== filterCategory) return false;
    }

    if (searchQuery.trim()) {
      const q = searchQuery.trim().toLowerCase();
      const haystack = [
        event.eventType,
        event.elementId,
        event.elementName,
        event.topicName,
        event.workerInstanceId,
        event.workerServiceName,
        event.errorMessage,
        event.actorId,
      ]
        .filter(Boolean)
        .join(' ')
        .toLowerCase();
      if (!haystack.includes(q)) return false;
    }

    return true;
  });
});
