import { ChangeDetectionStrategy, Component, OnInit, computed, inject, signal } from '@angular/core';
import { CommonModule } from '@angular/common';
import { FormsModule } from '@angular/forms';
import { TranslatePipe } from '@ngx-translate/core';

import { ToastService } from '../../../../../share/ui/toast/toast.service';
import { SystemConfigService } from '../../services/system-config.service';
import { BatchConfigView, DeadLetterItem, PartitionAssignmentView, PipelineStatsResponse } from '../../models';

@Component({
  selector: 'app-pipeline-settings',
  standalone: true,
  imports: [CommonModule, FormsModule, TranslatePipe],
  templateUrl: './pipeline-settings.component.html',
  styleUrl: './pipeline-settings.component.scss',
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class PipelineSettingsComponent implements OnInit {
  private readonly api = inject(SystemConfigService);
  private readonly toast = inject(ToastService);

  // ── Stats ──
  protected readonly stats = signal<PipelineStatsResponse | null>(null);
  protected readonly partitions = signal<PartitionAssignmentView | null>(null);
  protected readonly batch = signal<BatchConfigView | null>(null);
  protected readonly deadLetters = signal<DeadLetterItem[]>([]);

  // ── Draft state cho editors ──
  protected readonly draftBatchSize = signal<number>(100);
  protected readonly draftLingerMs = signal<number>(5);
  protected readonly draftMaxBatchBytes = signal<number>(262_144);
  protected readonly draftPhysicalShardCount = signal<number>(16);

  // ── Loading flags ──
  protected readonly loading = signal(false);
  protected readonly savingBatch = signal(false);
  protected readonly resizing = signal(false);

  // ── Error ──
  protected readonly error = signal<string | null>(null);

  // ── Change detection ──
  protected readonly batchChanged = computed(() => {
    const b = this.batch();
    if (!b) return false;
    return (
      this.draftBatchSize() !== b.size ||
      this.draftLingerMs() !== b.lingerMs ||
      this.draftMaxBatchBytes() !== b.maxBatchBytes
    );
  });

  protected readonly partitionChanged = computed(() => {
    const p = this.partitions();
    if (!p) return false;
    return this.draftPhysicalShardCount() !== p.physicalShardCount;
  });

  // ── Derived ──
  protected readonly inflightPct = computed(() => {
    const s = this.stats();
    if (!s || s.maxInflightRecords <= 0) return 0;
    return Math.min(100, (s.inflightRecords / s.maxInflightRecords) * 100);
  });

  ngOnInit(): void {
    this.reloadAll();
  }

  protected reloadAll(): void {
    this.loading.set(true);
    this.error.set(null);

    this.api.pipelineStats().subscribe({
      next: (res) => {
        if (res.data) this.stats.set(res.data);
      },
      error: () => this.error.set('Không tải được pipeline stats'),
    });

    this.api.pipelinePartitions().subscribe({
      next: (res) => {
        if (res.data) {
          this.partitions.set(res.data);
          this.draftPhysicalShardCount.set(res.data.physicalShardCount);
        }
      },
    });

    this.api.batchConfig().subscribe({
      next: (res) => {
        if (res.data) {
          this.batch.set(res.data);
          this.draftBatchSize.set(res.data.size);
          this.draftLingerMs.set(res.data.lingerMs);
          this.draftMaxBatchBytes.set(res.data.maxBatchBytes);
        }
        this.loading.set(false);
      },
      error: () => this.loading.set(false),
    });

    this.api.deadLetters(20).subscribe({
      next: (res) => this.deadLetters.set(res.data ?? []),
    });
  }

  protected resetBatch(): void {
    const b = this.batch();
    if (!b) return;
    this.draftBatchSize.set(b.size);
    this.draftLingerMs.set(b.lingerMs);
    this.draftMaxBatchBytes.set(b.maxBatchBytes);
  }

  protected saveBatch(): void {
    if (!this.batchChanged() || this.savingBatch()) return;

    this.savingBatch.set(true);
    this.api
      .updateBatchConfig({
        size: this.draftBatchSize(),
        lingerMs: this.draftLingerMs(),
        maxBatchBytes: this.draftMaxBatchBytes(),
      })
      .subscribe({
        next: (res) => {
          if (res.data) this.batch.set(res.data);
          this.savingBatch.set(false);
          this.toast.success('Đã cập nhật cấu hình batch');
        },
        error: (err) => {
          this.savingBatch.set(false);
          this.toast.error(err?.error?.message ?? 'Cập nhật thất bại');
        },
      });
  }

  protected resetPartition(): void {
    const p = this.partitions();
    if (!p) return;
    this.draftPhysicalShardCount.set(p.physicalShardCount);
  }

  protected applyResize(): void {
    if (!this.partitionChanged() || this.resizing()) return;

    const target = this.draftPhysicalShardCount();
    this.resizing.set(true);
    this.api.resizePartitions(target).subscribe({
      next: () => {
        this.resizing.set(false);
        this.toast.success(`Đã resize lên ${target} physical shard`);
        this.reloadAll();
      },
      error: (err) => {
        this.resizing.set(false);
        this.toast.error(err?.error?.message ?? 'Resize thất bại');
      },
    });
  }

  protected formatTime(iso: string | null): string {
    if (!iso) return '—';
    try {
      return new Date(iso).toLocaleString('vi-VN');
    } catch {
      return iso;
    }
  }
}
