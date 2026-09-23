import { selectIncidentDetailState } from '../store/incident-detail.reducer';

﻿import { Component, OnInit, OnDestroy, signal, computed, inject } from '@angular/core';
import { CommonModule } from '@angular/common';
import { FormBuilder, FormGroup, Validators, ReactiveFormsModule } from '@angular/forms';
import { ActivatedRoute, RouterLink } from '@angular/router';
import { Store } from '@ngrx/store';
import { firstValueFrom } from 'rxjs';
import { IncidentDetailActions } from '../store/incident-detail.action';
import { ConfirmDialogService } from '../../../../share/ui/confirm-dialog/confirm-dialog.service';
@Component({
  selector: 'app-incident-detail',
  standalone: true,
  imports: [CommonModule, ReactiveFormsModule, RouterLink],
  templateUrl: './incident-detail.component.html',
  styleUrl: './incident-detail.component.scss'
})
export class IncidentDetailComponent implements OnInit, OnDestroy {
  private readonly store = inject(Store);
  private readonly route = inject(ActivatedRoute);
  private readonly fb = inject(FormBuilder);
  private readonly confirm = inject(ConfirmDialogService);

  private incidentId!: string;

  private readonly state = this.store.selectSignal(selectIncidentDetailState);
  protected readonly detail = computed(() => this.state()?.detail || null);
  protected readonly status = computed(() => this.state()?.status || 'idle');
  protected readonly actionStatus = computed(() => this.state()?.actionStatus || 'idle');
  protected readonly actionError = computed(() => this.state()?.actionError || null);
  protected readonly commentStatus = computed(() => this.state()?.commentStatus || 'idle');
  protected readonly commentError = computed(() => this.state()?.commentError || null);

  protected showResolveModal = signal(false);
  protected readonly resolveForm: FormGroup;
  protected readonly commentForm: FormGroup;

  constructor() {
    this.resolveForm = this.fb.group({ resolutionNote: ['', Validators.required] });
    this.commentForm = this.fb.group({ content: ['', Validators.required] });
  }

  ngOnInit(): void {
    this.incidentId = this.route.snapshot.paramMap.get('id') || '';
    if (this.incidentId) {
      this.store.dispatch(IncidentDetailActions.loadDetail({ id: this.incidentId }));
    }
  }

  ngOnDestroy(): void {
    this.store.dispatch(IncidentDetailActions.reset());
  }

  protected async onRetry(): Promise<void> {
    const ok = await firstValueFrom(this.confirm.confirm({
      title: 'Thử lại incident?',
      message: 'Engine sẽ thử lại task bị lỗi. Nếu incident không gắn với job, hệ thống sẽ gọi ResolveIncidentCommand.',
      confirmLabel: 'Thử lại'
    }));
    if (!ok) return;
    this.store.dispatch(IncidentDetailActions.retry({ id: this.incidentId }));
  }

  protected openResolveModal(): void {
    this.resolveForm.reset();
    this.showResolveModal.set(true);
  }

  protected closeResolveModal(): void {
    this.showResolveModal.set(false);
  }

  protected onSubmitResolve(): void {
    if (this.resolveForm.invalid) return;
    this.store.dispatch(IncidentDetailActions.resolve({
      id: this.incidentId,
      resolutionNote: this.resolveForm.value.resolutionNote
    }));
    this.closeResolveModal();
  }

  protected onSubmitComment(): void {
    if (this.commentForm.invalid) return;
    this.store.dispatch(IncidentDetailActions.addComment({
      id: this.incidentId,
      content: this.commentForm.value.content
    }));
    this.commentForm.reset();
  }

  protected onDeleteComment(commentId: string): void {
    this.store.dispatch(IncidentDetailActions.deleteComment({
      incidentId: this.incidentId,
      commentId
    }));
  }

  protected canRetry(): boolean {
    return this.detail()?.status === 'open';
  }

  protected canResolve(): boolean {
    return this.detail()?.status === 'open';
  }

  protected getIncidentTypeLabel(type?: string): string {
    const map: Record<string, string> = {
      JOB_NO_RETRIES: 'Hết retry',
      IO_MAPPING_ERROR: 'Lỗi mapping',
      UNHANDLED_ERROR_EVENT: 'Lỗi chưa xử lý',
      CONDITION_ERROR: 'Lỗi điều kiện'
    };
    return map[type || ''] || type || '—';
  }
}
