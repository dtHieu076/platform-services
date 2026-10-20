import { ChangeDetectionStrategy, Component, OnInit, computed, inject, input, output, signal } from '@angular/core';
import { CommonModule } from '@angular/common';
import { FormsModule } from '@angular/forms';

import { TypedHttpClient } from '../../../../../core/http/typed-http-client.service';
import { EnvContextService } from '../../../../../core/context/env-context.service';
import { PageResponse } from '../../../../../share/contracts/http';

interface ProcessOption {
  readonly id: string;
  readonly name: string;
  readonly bpmnProcessId: string;
  readonly latestVersion: number;
  readonly status: string;
}

interface SubmitPayload {
  readonly processDefinitionIds: string[];
  readonly reason: string;
}

/**
 * Modal chọn Process để cấp quyền khởi tạo.
 *
 * - Tự load danh sách process active trong environment.
 * - Pre-check những process đã được cấp quyền (qua input `currentGrantedProcessIds`).
 * - Submit qua PUT replace-all (backend `PUT /permissions/processes`).
 */
@Component({
  selector: 'app-process-grant-modal',
  standalone: true,
  imports: [CommonModule, FormsModule],
  templateUrl: './process-grant-modal.component.html',
  styleUrl: './process-grant-modal.component.scss',
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class ProcessGrantModalComponent implements OnInit {
  private readonly http = inject(TypedHttpClient);
  private readonly env = inject(EnvContextService);

  readonly currentGrantedProcessIds = input.required<readonly string[]>();
  readonly submitting = input<boolean>(false);

  readonly submit = output<SubmitPayload>();
  readonly cancel = output<void>();

  protected readonly loading = signal(true);
  protected readonly loadError = signal<string | null>(null);
  protected readonly options = signal<ProcessOption[]>([]);
  protected readonly selectedIds = signal<ReadonlySet<string>>(new Set());
  protected readonly reason = signal('');
  protected readonly reasonError = signal<string | null>(null);

  protected readonly selectedCount = computed(() => this.selectedIds().size);

  protected readonly hasChanged = computed(() => {
    const current = new Set(this.currentGrantedProcessIds());
    const next = this.selectedIds();
    if (current.size !== next.size) return true;
    for (const id of next) {
      if (!current.has(id)) return true;
    }
    return false;
  });

  protected readonly canSubmit = computed(
    () => this.reason().trim().length >= 10 && this.hasChanged() && !this.submitting() && !this.loading(),
  );

  ngOnInit(): void {
    this.selectedIds.set(new Set(this.currentGrantedProcessIds()));
    this.loadOptions();
  }

  private loadOptions(): void {
    this.loading.set(true);
    this.loadError.set(null);

    this.http
      .getJson<PageResponse<ProcessOption>>('/api/v1/process-definitions', {
        environment: this.env.current(),
        params: { page: 1, pageSize: 500 },
      })
      .subscribe({
        next: (res) => {
          this.options.set((res.data ?? []) as ProcessOption[]);
          this.loading.set(false);
        },
        error: () => {
          this.loadError.set('Không tải được danh sách process. Vui lòng thử lại.');
          this.loading.set(false);
        },
      });
  }

  protected isSelected(id: string): boolean {
    return this.selectedIds().has(id);
  }

  protected onToggle(id: string): void {
    this.selectedIds.update((prev) => {
      const next = new Set(prev);
      if (next.has(id)) next.delete(id);
      else next.add(id);
      return next;
    });
  }

  protected onReasonChange(value: string): void {
    this.reason.set(value);
    if (this.reasonError()) this.reasonError.set(null);
  }

  protected onSubmit(): void {
    const trimmed = this.reason().trim();
    if (trimmed.length < 10) {
      this.reasonError.set('Lý do phải có ít nhất 10 ký tự.');
      return;
    }
    this.submit.emit({
      processDefinitionIds: Array.from(this.selectedIds()),
      reason: trimmed,
    });
  }

  protected onCancel(): void {
    this.cancel.emit();
  }

  protected onOverlayClick(event: MouseEvent): void {
    if (this.submitting()) return;
    if (event.target === event.currentTarget) {
      this.onCancel();
    }
  }
}
