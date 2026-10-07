import { ChangeDetectionStrategy, Component, EventEmitter, Input, Output } from '@angular/core';
import { CommonModule } from '@angular/common';
import { DateRelativePipe } from '../../../../../share/pipes/date-relative.pipe';
import { TimelineEvent } from '../../../models';
import { EVENT_TYPE_ICON, hasError, categoryOf } from '../types/timeline.interface';
import { formatDuration, variableCount } from '../store/timeline.utils';

@Component({
  selector: 'app-timeline-entry',
  standalone: true,
  imports: [CommonModule, DateRelativePipe],
  templateUrl: './timeline-entry.component.html',
  styleUrl: './timeline-entry.component.scss',
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class TimelineEntryComponent {
  @Input({ required: true }) event!: TimelineEvent;
  @Input() expanded = false;

  @Output() toggleExpand = new EventEmitter<void>();
  @Output() showOnDiagram = new EventEmitter<number>();
  @Output() viewIncident = new EventEmitter<string>();
  @Output() viewJob = new EventEmitter<string>();

  protected readonly icon = (): string => EVENT_TYPE_ICON[this.event.eventType] ?? '•';
  protected readonly isError = (): boolean => hasError(this.event);
  protected readonly category = (): string => categoryOf(this.event.eventType);
  protected readonly receivedCount = (): number => variableCount(this.event.variablesReceived);
  protected readonly emittedCount = (): number => variableCount(this.event.variablesEmitted);
  protected readonly durationLabel = (): string | null => {
    if (this.event.durationMs == null) return null;
    return formatDuration(this.event.durationMs);
  };

  protected onToggle(): void {
    this.toggleExpand.emit();
  }

  protected onShowOnDiagram(): void {
    if (this.event.elementInstanceKey != null) {
      this.showOnDiagram.emit(this.event.elementInstanceKey);
    }
  }

  protected onViewIncident(): void {
    // Incident id = metadata.incidentId (do adapter ghi vào metadata)
    const incidentId = this.event.metadata?.['incidentId'];
    if (typeof incidentId === 'string') this.viewIncident.emit(incidentId);
  }

  protected onViewJob(): void {
    if (this.event.jobKey != null) {
      this.viewJob.emit(String(this.event.jobKey));
    }
  }

  protected prettyJson(value: unknown): string {
    if (value == null) return '—';
    try {
      return JSON.stringify(value, null, 2);
    } catch {
      return String(value);
    }
  }
}
