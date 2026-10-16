import { Component, OnDestroy, OnInit, inject } from '@angular/core';
import { CommonModule } from '@angular/common';
import { TranslatePipe } from '@ngx-translate/core';

import { QueueMonitorComponent } from './queue-monitor/queue-monitor.component';
import { PipelineStatsStore } from '../store/pipeline-status.store';

@Component({
  selector: 'app-dashboard',
  standalone: true,
  imports: [CommonModule, TranslatePipe, QueueMonitorComponent],
  templateUrl: './dashboard.component.html',
  styleUrl: './dashboard.component.scss',
})
export class DashboardComponent implements OnInit, OnDestroy {
  private readonly pipelineStore = inject(PipelineStatsStore);

  ngOnInit(): void {
    this.pipelineStore.connect();
  }

  ngOnDestroy(): void {
    // RealtimeService là singleton, WS connection giữ nguyên.
    // Không cần unsubscribe — store chỉ ngừng nhận update khi tab đóng.
  }
}
