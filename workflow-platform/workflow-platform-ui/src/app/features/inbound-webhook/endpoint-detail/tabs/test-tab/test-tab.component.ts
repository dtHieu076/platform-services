import { ChangeDetectionStrategy, Component, computed, inject, input } from '@angular/core';
import { CommonModule } from '@angular/common';
import { Store } from '@ngrx/store';

import { DateRelativePipe } from '../../../../../share/pipes/date-relative.pipe';
import { EndpointDetailActions } from '../../store/endpoint-detail.action';
import { EndpointDetailState } from '../../types/endpoint-detail.state';

@Component({
  selector: 'app-test-tab',
  standalone: true,
  imports: [CommonModule, DateRelativePipe],
  templateUrl: './test-tab.component.html',
  styleUrl: './test-tab.component.scss',
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class TestTabComponent {
  private readonly store = inject(Store<{ endpointDetail: EndpointDetailState }>);

  readonly endpointId = input.required<string>();

  private readonly state = this.store.selectSignal((s) => s.endpointDetail);

  protected readonly status = computed(() => this.state()?.test.status ?? 'idle');
  protected readonly result = computed(() => this.state()?.test.result ?? null);
  protected readonly error = computed(() => this.state()?.test.error ?? null);

  protected onTest(): void {
    this.store.dispatch(EndpointDetailActions.resetTestResult());
    this.store.dispatch(EndpointDetailActions.testEndpoint({ id: this.endpointId() }));
  }
}
