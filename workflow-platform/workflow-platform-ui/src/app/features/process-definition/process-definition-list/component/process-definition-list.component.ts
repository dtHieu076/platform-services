/**
 * 📌 FEATURE LIÊN QUAN: US-002 (Xem danh sách các quy trình nghiệp vụ đã triển khai)
 * Business Rule: BR-002 (Scope theo team), BR-030 (Environment isolation)
 */
import { Component, OnInit, signal, computed, inject } from '@angular/core';
import { CommonModule } from '@angular/common';
import { FormsModule } from '@angular/forms';
import { RouterLink } from '@angular/router';
import { Store } from '@ngrx/store';
import { TranslatePipe } from '@ngx-translate/core';
import { ProcessDefinitionListActions } from '../store/process-definition-list.action';
import { SharedCacheService } from '../../../../core/cache/shared-cache.service';
import { ProcessDefinitionListItemResponse } from '../../../../core/api';
import { PdPageHeaderComponent } from '../../share/ui/pd-page-header/pd-page-header.component';
import { PdLoadingStateComponent } from '../../share/ui/pd-loading-state/pd-loading-state.component';
import { PdErrorBannerComponent } from '../../share/ui/pd-error-banner/pd-error-banner.component';
import { PdEmptyStateComponent } from '../../share/ui/pd-empty-banner/pd-empty-state.component';
import { PdVersionBadgeComponent } from '../../share/ui/pd-version-badge/pd-version-badge.component';
import { PdStatusBadgeComponent } from '../../share/ui/pd-status-badge/pd-status-badge.component';
import { PdTagPillComponent } from '../../share/ui/pd-tag-pill/pd-tag-pill.component';
import { PdFormFieldComponent } from '../../share/ui/pd-form-field/pd-form-field.component';
import { PdTeamSelectComponent } from '../../share/ui/pd-team-select/pd-team-select.component';

@Component({
  selector: 'app-process-definition-list',
  standalone: true,
  imports: [
    CommonModule,
    FormsModule,
    RouterLink,
    TranslatePipe,
    PdPageHeaderComponent,
    PdLoadingStateComponent,
    PdErrorBannerComponent,
    PdEmptyStateComponent,
    PdStatusBadgeComponent,
    PdVersionBadgeComponent,
    PdTagPillComponent,
    PdFormFieldComponent,
    PdTeamSelectComponent,
  ],
  templateUrl: './process-definition-list.component.html',
  styleUrl: './process-definition-list.component.scss'
})
export class ProcessDefinitionListComponent implements OnInit {
  private readonly store = inject(Store);
  protected readonly cache = inject(SharedCacheService);

  private readonly listState = this.store.selectSignal((s: any) => s.processDefinitionList);

  protected readonly items = computed<ProcessDefinitionListItemResponse[]>(() => this.listState()?.items || []);
  protected readonly status = computed(() => this.listState()?.status || 'idle');
  protected readonly pagination = computed(() => this.listState()?.pagination || null);
  protected readonly filter = computed(() => this.listState()?.filter || {});
  protected readonly error = computed(() => this.listState()?.error || null);

  protected readonly searchTerm = signal('');
  protected readonly statusFilter = signal('');
  protected readonly teamFilter = signal('');
  protected readonly selectedTags = signal<string[]>([]);


  ngOnInit(): void {
    this.cache.ensureTeams().subscribe();
    this.cache.ensureTagsMaster().subscribe();
    this.load();
  }

  protected load(): void {
    this.store.dispatch(ProcessDefinitionListActions.loadList({
      filter: {
        page: this.filter().page ?? 1,
        pageSize: this.filter().pageSize ?? 20,
        search: this.searchTerm() || undefined,
        status: this.statusFilter() || undefined,
        teamId: this.teamFilter() || undefined,
        tags: this.selectedTags().length > 0 ? this.selectedTags() : undefined,
        sortBy: 'createdAt',
        sortDir: 'desc'
      }
    }));
  }

  protected onTagToggle(tagName: string): void {
    this.selectedTags.update(curr =>
      curr.includes(tagName) ? curr.filter(t => t !== tagName) : [...curr, tagName]
    );
    this.store.dispatch(ProcessDefinitionListActions.setFilter({
      filter: { tags: this.selectedTags(), page: 1 }
    }));
    this.load();
  }

  protected onClearTags(): void {
    this.selectedTags.set([]);
    this.store.dispatch(ProcessDefinitionListActions.setFilter({
      filter: { tags: undefined, page: 1 }
    }));
    this.load();
  }

  protected onSearch(): void {
    this.store.dispatch(ProcessDefinitionListActions.setFilter({
      filter: { page: 1 }
    }));
    this.load();
  }

  protected onStatusChange(value: string): void {
    this.statusFilter.set(value);
    this.store.dispatch(ProcessDefinitionListActions.setFilter({ filter: { status: value || undefined, page: 1 } }));
    this.load();
  }

  protected onTeamChange(value: string): void {
    this.teamFilter.set(value);
    this.store.dispatch(ProcessDefinitionListActions.setFilter({ filter: { teamId: value || undefined, page: 1 } }));
    this.load();
  }

  protected onPageChange(page: number): void {
    this.store.dispatch(ProcessDefinitionListActions.setPage({ page }));
    this.load();
  }

  protected onRefresh(): void {
    this.store.dispatch(ProcessDefinitionListActions.refresh());
    this.load();
  }
}