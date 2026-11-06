import { ChangeDetectionStrategy, Component, OnDestroy, OnInit, computed, inject, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { RouterLink } from '@angular/router';
import { Store } from '@ngrx/store';
import { TranslatePipe } from '@ngx-translate/core';

import { DateRelativePipe } from '../../../../share/pipes/date-relative.pipe';
import { BpmnViewerComponent } from '../../../../share/ui/bpmn-viewer/bpmn-viewer.component';
import { FailureStatusPillComponent } from '../../share/failure-status-pill.component';
import { SeverityBadgeComponent } from '../../share/severity-badge.component';
import { ProcessMapLegendComponent } from './process-map-legend.component';
import { ElementHeatTooltipComponent } from './element-heat-tooltip.component';
import { ProcessMapActions } from '../store/process-map.action';
import { selectProcessMapState } from '../store/process-map.reducer';
import type { ProcessMapState } from '../types/process-map.state';
import type { FailureSeverity } from '../../models';

@Component({
  selector: 'app-process-map',
  standalone: true,
  imports: [
    FormsModule,
    RouterLink,
    TranslatePipe,
    DateRelativePipe,
    BpmnViewerComponent,
    ProcessMapLegendComponent,
    ElementHeatTooltipComponent,
    FailureStatusPillComponent,
    SeverityBadgeComponent,
  ],
  templateUrl: './process-map.component.html',
  styleUrl: './process-map.component.scss',
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class ProcessMapComponent implements OnInit, OnDestroy {
  private readonly store = inject(Store<{ processMap: ProcessMapState }>);
  private readonly state = this.store.selectSignal(selectProcessMapState);

  protected readonly definitions = computed(() => this.state()?.definitions ?? []);
  protected readonly definitionsStatus = computed(() => this.state()?.definitionsStatus ?? 'idle');
  protected readonly selectedProcessDefinitionId = computed(() => this.state()?.selectedProcessDefinitionId ?? '');
  protected readonly from = computed(() => this.state()?.from ?? '');
  protected readonly to = computed(() => this.state()?.to ?? '');
  protected readonly severityFilter = computed(() => this.state()?.severityFilter ?? []);

  protected readonly bpmnXml = computed(() => this.state()?.bpmnXml ?? null);
  protected readonly bpmnStatus = computed(() => this.state()?.bpmnStatus ?? 'idle');
  protected readonly bpmnError = computed(() => this.state()?.bpmnError);

  protected readonly heatmap = computed(() => this.state()?.heatmap ?? new Map());
  protected readonly heatmapStatus = computed(() => this.state()?.heatmapStatus ?? 'idle');

  protected readonly selectedElementId = computed(() => this.state()?.selectedElementId);
  protected readonly elementFailures = computed(() => this.state()?.elementFailures ?? []);
  protected readonly elementFailuresStatus = computed(() => this.state()?.elementFailuresStatus ?? 'idle');
  protected readonly elementFailuresError = computed(() => this.state()?.elementFailuresError);

  // Computed heatmap for BpmnViewer: elementId → intensity 0..1
  protected readonly intensityMap = computed<Map<string, number>>(() => {
    const map = this.heatmap();
    if (map.size === 0) return new Map();

    let maxOpen = 0;
    map.forEach((h) => {
      if (h.openCount > maxOpen) maxOpen = h.openCount;
    });
    if (maxOpen === 0) maxOpen = 1;

    const result = new Map<string, number>();
    map.forEach((h, id) => {
      if (h.openCount > 0) {
        result.set(id, Math.min(1, h.openCount / maxOpen));
      } else if (h.failureCount > 0) {
        result.set(id, 0.2);
      }
    });
    return result;
  });

  protected readonly hoveredElementId = signal<string | null>(null);
  protected readonly hoverPosition = signal({ x: 0, y: 0 });
  protected readonly hoveredHeat = computed(() => {
    const id = this.hoveredElementId();
    return id ? (this.heatmap().get(id) ?? null) : null;
  });

  protected readonly selectedProcessName = computed(() => {
    const id = this.selectedProcessDefinitionId();
    return this.definitions().find((d) => d.id === id)?.processName ?? '';
  });

  private readonly severityOptions: readonly { value: FailureSeverity; labelKey: string }[] = [
    { value: 'LOW', labelKey: 'selfhealing.severity.low' },
    { value: 'MEDIUM', labelKey: 'selfhealing.severity.medium' },
    { value: 'HIGH', labelKey: 'selfhealing.severity.high' },
    { value: 'CRITICAL', labelKey: 'selfhealing.severity.critical' },
  ];

  ngOnInit(): void {
    this.store.dispatch(ProcessMapActions.loadDefinitions());
  }

  ngOnDestroy(): void {
    this.store.dispatch(ProcessMapActions.reset());
  }

  protected severityOptionsList() {
    return this.severityOptions;
  }

  protected isSeverityActive(v: FailureSeverity): boolean {
    return this.severityFilter().includes(v);
  }

  protected onProcessChange(id: string): void {
    this.store.dispatch(ProcessMapActions.selectProcessDefinition({ id }));
  }

  protected onFromChange(v: string): void {
    this.store.dispatch(ProcessMapActions.changeTimeRange({ from: v || null, to: this.to() || null }));
  }

  protected onToChange(v: string): void {
    this.store.dispatch(ProcessMapActions.changeTimeRange({ from: this.from() || null, to: v || null }));
  }

  protected onToggleSeverity(v: FailureSeverity): void {
    const current = this.severityFilter();
    const next = current.includes(v) ? current.filter((s) => s !== v) : [...current, v];
    this.store.dispatch(ProcessMapActions.changeSeverityFilter({ severity: next }));
  }

  protected onRefresh(): void {
    if (this.selectedProcessDefinitionId()) {
      this.store.dispatch(ProcessMapActions.loadHeatmap());
    }
  }

  protected onBpmnElementClick(elementId: string): void {
    this.store.dispatch(ProcessMapActions.selectElement({ elementId }));
  }

  protected onBpmnElementHover(evt: { elementId: string; x: number; y: number } | null): void {
    if (!evt) {
      this.hoveredElementId.set(null);
      return;
    }
    this.hoveredElementId.set(evt.elementId);
    this.hoverPosition.set({ x: evt.x, y: evt.y });
  }

  protected onClosePanel(): void {
    this.store.dispatch(ProcessMapActions.clearSelectedElement());
  }
}
