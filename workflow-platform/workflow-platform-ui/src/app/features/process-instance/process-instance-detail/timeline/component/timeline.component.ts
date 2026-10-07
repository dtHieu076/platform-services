import { ChangeDetectionStrategy, Component, OnInit, OnDestroy, inject } from '@angular/core';
import { CommonModule } from '@angular/common';
import { FormsModule } from '@angular/forms';
import { Store } from '@ngrx/store';
import { Router } from '@angular/router';
import { TimelineActions } from '../store/timeline.action';
import {
  selectFilteredEvents,
  selectFilterCategory,
  selectOnlyErrors,
  selectSearchQuery,
  selectTimelineError,
  selectTimelineStatus,
  selectExpandedEventIds,
  selectHasMore,
  selectLoadingMore,
} from '../store/timeline.selectors';
import { LinkToDiagramService } from '../link-to-diagram.service';
import { TimelineEntryComponent } from './timeline-entry.component';
import { TimelineFilterCategory } from '../types/timeline.interface';

@Component({
  selector: 'app-process-instance-timeline',
  standalone: true,
  imports: [CommonModule, FormsModule, TimelineEntryComponent],
  templateUrl: './timeline.component.html',
  styleUrl: './timeline.component.scss',
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class TimelineComponent implements OnInit, OnDestroy {
  private readonly store = inject(Store);
  private readonly router = inject(Router);
  private readonly linkToDiagram = inject(LinkToDiagramService);

  protected readonly status = this.store.selectSignal(selectTimelineStatus);
  protected readonly error = this.store.selectSignal(selectTimelineError);
  protected readonly events = this.store.selectSignal(selectFilteredEvents);
  protected readonly expandedEventIds = this.store.selectSignal(selectExpandedEventIds);
  protected readonly filterCategory = this.store.selectSignal(selectFilterCategory);
  protected readonly onlyErrors = this.store.selectSignal(selectOnlyErrors);
  protected readonly searchQuery = this.store.selectSignal(selectSearchQuery);
  protected readonly hasMore = this.store.selectSignal(selectHasMore);
  protected readonly loadingMore = this.store.selectSignal(selectLoadingMore);

  protected instanceId = '';

  protected readonly FILTER_OPTIONS: { value: TimelineFilterCategory; label: string }[] = [
    { value: 'ALL', label: 'Tất cả' },
    { value: 'INSTANCE', label: 'Instance' },
    { value: 'ELEMENT', label: 'Element' },
    { value: 'JOB', label: 'Job' },
    { value: 'INCIDENT', label: 'Incident' },
    { value: 'USER_TASK', label: 'User Task' },
    { value: 'ADMIN', label: 'Admin' },
  ];

  ngOnInit(): void {
    this.instanceId = this.router.url.split('/').filter(Boolean).pop() ?? '';
    if (this.instanceId) {
      this.store.dispatch(TimelineActions.loadTimeline({ instanceId: this.instanceId }));
    }
  }

  ngOnDestroy(): void {
    this.store.dispatch(TimelineActions.reset());
  }

  protected onToggleExpand(eventId: string): void {
    this.store.dispatch(TimelineActions.toggleEventExpand({ eventId }));
  }

  protected onShowOnDiagram(elementInstanceKey: number | null | undefined): void {
    if (elementInstanceKey != null) {
      this.linkToDiagram.requestHighlight(elementInstanceKey);
    }
  }

  protected onViewIncident(incidentId: string): void {
    void this.router.navigate(['/incidents', incidentId]);
  }

  protected onViewJob(jobId: string): void {
    void this.router.navigate(['/jobs'], { queryParams: { id: jobId } });
  }

  protected onSetFilter(category: TimelineFilterCategory): void {
    this.store.dispatch(TimelineActions.setFilterCategory({ category }));
  }

  protected onToggleOnlyErrors(): void {
    this.store.dispatch(TimelineActions.setOnlyErrors({ value: !this.onlyErrors() }));
  }

  protected onSearchChange(value: string): void {
    this.store.dispatch(TimelineActions.setSearchQuery({ query: value }));
  }

  protected onLoadMore(): void {
    this.store.dispatch(TimelineActions.loadMore());
  }

  protected reload(): void {
    if (this.instanceId) {
      this.store.dispatch(TimelineActions.loadTimeline({ instanceId: this.instanceId }));
    }
  }
}
