import { selectTopicListState } from '../store/topic-list.reducer';

﻿import { Component, OnInit, OnDestroy, signal, computed, inject } from '@angular/core';
import { CommonModule } from '@angular/common';
import { FormsModule, FormBuilder, FormGroup, Validators, ReactiveFormsModule } from '@angular/forms';
import { Store } from '@ngrx/store';
import { TopicListActions } from '../store/topic-list.action';
import { TopicResponse } from '../../models';
@Component({
  selector: 'app-topic-list',
  standalone: true,
  imports: [CommonModule, FormsModule, ReactiveFormsModule],
  templateUrl: './topic-list.component.html',
  styleUrl: './topic-list.component.scss'
})
export class TopicListComponent implements OnInit, OnDestroy {
  private readonly store = inject(Store);
  private readonly fb = inject(FormBuilder);

  private readonly state = this.store.selectSignal(selectTopicListState);
  protected readonly items = computed<TopicResponse[]>(() => this.state()?.items || []);
  protected readonly status = computed(() => this.state()?.status || 'idle');
  protected readonly pagination = computed(() => this.state()?.pagination || null);
  protected readonly filter = computed(() => this.state()?.filter || {});
  protected readonly rowActionStatus = computed(() => this.state()?.rowActionStatus || {});
  protected readonly rowActionError = computed(() => this.state()?.rowActionError || {});

  protected searchTerm = signal('');
  protected showConfigModal = signal(false);
  protected editingTopic = signal<TopicResponse | null>(null);

  protected readonly configForm: FormGroup;

  constructor() {
    this.configForm = this.fb.group({
      lockTimeoutMs: [300000, [Validators.required, Validators.min(1000)]],
      retryMaxCount: [3, [Validators.required, Validators.min(0)]],
      retryBackoffStrategy: ['fixed', Validators.required],
      retryInitialIntervalMs: [1000, [Validators.required, Validators.min(0)]],
      retryBackoffMultiplier: [2],
      retryMaxIntervalMs: [60000]
    });
  }

  ngOnInit(): void { this.load(); }

  ngOnDestroy(): void {
    this.store.dispatch(TopicListActions.reset());
  }

  protected load(): void {
    this.store.dispatch(TopicListActions.loadList({
      filter: {
        page: this.filter().page ?? 1,
        pageSize: this.filter().pageSize ?? 20,
        search: this.searchTerm() || undefined
      }
    }));
  }

  protected onSearch(): void {
    this.store.dispatch(TopicListActions.setSearch({ search: this.searchTerm() }));
    this.load();
  }

  protected onPageChange(page: number): void {
    this.store.dispatch(TopicListActions.setPage({ page }));
    this.load();
  }

  protected onRefresh(): void {
    this.store.dispatch(TopicListActions.refresh());
  }

  protected openConfigModal(topic: TopicResponse): void {
    this.editingTopic.set(topic);
    this.configForm.patchValue({
      lockTimeoutMs: topic.lockTimeoutMs ?? 300000,
      retryMaxCount: topic.retryMaxCount ?? 3,
      retryBackoffStrategy: 'fixed',
      retryInitialIntervalMs: 1000,
      retryBackoffMultiplier: 2,
      retryMaxIntervalMs: 60000
    });
    this.showConfigModal.set(true);
  }

  protected closeConfigModal(): void {
    this.showConfigModal.set(false);
    this.editingTopic.set(null);
  }

  protected onSubmitConfig(): void {
    const topic = this.editingTopic();
    if (!topic || this.configForm.invalid) return;
    this.store.dispatch(TopicListActions.updateConfig({
      id: topic.id!,
      config: this.configForm.value
    }));
    this.closeConfigModal();
  }

  protected getRowStatus(id: string): string {
    return this.rowActionStatus()[id] || 'idle';
  }
}
