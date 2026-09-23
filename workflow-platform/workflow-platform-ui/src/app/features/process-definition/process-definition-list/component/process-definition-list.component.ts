import { selectProcessDefinitionListState } from '../store/process-definition-list.reducer';

import { Component, OnInit, signal, computed, inject } from '@angular/core';
import { CommonModule } from '@angular/common';
import { FormsModule } from '@angular/forms';
import { RouterLink } from '@angular/router';
import { Store } from '@ngrx/store';
import { TranslatePipe } from '@ngx-translate/core';
import { ProcessDefinitionListActions } from '../store/process-definition-list.action';
import { SharedCacheService } from '../../../../core/cache/shared-cache.service';
import {
    ProcessDefinitionListItemResponse,
    ProcessDefinitionStatus,
} from '../../models';
import { PdPageHeaderComponent } from '../../share/ui/pd-page-header/pd-page-header.component';
import { PdLoadingStateComponent } from '../../share/ui/pd-loading-state/pd-loading-state.component';
import { PdErrorBannerComponent } from '../../share/ui/pd-error-banner/pd-error-banner.component';
import { PdEmptyStateComponent } from '../../share/ui/pd-empty-banner/pd-empty-state.component';
import { PdVersionBadgeComponent } from '../../share/ui/pd-version-badge/pd-version-badge.component';
import { PdStatusBadgeComponent } from '../../share/ui/pd-status-badge/pd-status-badge.component';
import { PdTagPillComponent } from '../../share/ui/pd-tag-pill/pd-tag-pill.component';
import { PdFormFieldComponent } from '../../share/ui/pd-form-field/pd-form-field.component';
import { PdTeamSelectComponent } from '../../share/ui/pd-team-select/pd-team-select.component';
import {
    ProcessDefinitionListQuery,
    ProcessDefinitionSortField,
} from '../types/process-definition-list.interface';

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

    protected readonly cache =
        inject(SharedCacheService);

    private readonly listState =
        this.store.selectSignal(
            selectProcessDefinitionListState
        );

    protected readonly items =
        computed<ProcessDefinitionListItemResponse[]>(
            () => this.listState().items
        );

    protected readonly status =
        computed(() => this.listState().status);

    protected readonly pagination =
        computed(() => this.listState().pagination);

    protected readonly filter =
        computed(() => this.listState().filter);

    protected readonly error =
        computed(() => this.listState().error);

    protected readonly searchTerm = signal('');
    protected readonly statusFilter =
        signal<ProcessDefinitionStatus | ''>('');

    protected readonly teamFilter = signal('');
    protected readonly selectedTags = signal<string[]>([]);

    ngOnInit(): void {
        const current = this.filter();

        this.searchTerm.set(current.search ?? '');
        this.statusFilter.set(current.status ?? '');
        this.teamFilter.set(current.ownerTeamId ?? '');
        this.selectedTags.set([...(current.tags ?? [])]);

        this.cache.ensureTeams().subscribe();
        this.cache.ensureTagsMaster().subscribe();

        this.load({
            ...current,
            page: 1,
        });
    }

    protected onSearch(): void {
        this.load({
            ...this.filter(),
            page: 1,
            search: this.normalizeText(
                this.searchTerm()
            ),
            status: this.statusFilter() || undefined,
            ownerTeamId:
                this.teamFilter() || undefined,
            tags: [...this.selectedTags()],
        });
    }

    protected onStatusChange(
        value: ProcessDefinitionStatus | ''
    ): void {
        this.statusFilter.set(value);
        this.onSearch();
    }

    protected onTeamChange(value: string): void {
        this.teamFilter.set(value);
        this.onSearch();
    }

    protected onTagToggle(tag: string): void {
        const normalized = tag.trim().toLowerCase();

        this.selectedTags.update((current) =>
            current.includes(normalized)
                ? current.filter(
                    (item) => item !== normalized
                )
                : [...current, normalized]
        );

        this.onSearch();
    }

    protected onClearTags(): void {
        this.selectedTags.set([]);
        this.onSearch();
    }

    protected onPageChange(page: number): void {
        const pagination = this.pagination();
        const totalPages = pagination?.totalPages;

        if (
            page < 1 ||
            (
                totalPages !== undefined &&
                page > totalPages
            )
        ) {
            return;
        }

        this.load({
            ...this.filter(),
            page,
        });
    }

    protected onPageSizeChange(
        pageSize: number
    ): void {
        this.load({
            ...this.filter(),
            page: 1,
            pageSize,
        });
    }

    protected onSort(
        sortBy: ProcessDefinitionSortField
    ): void {
        const current = this.filter();

        const sortDir =
            current.sortBy === sortBy &&
                current.sortDir === 'asc'
                ? 'desc'
                : 'asc';

        this.load({
            ...current,
            page: 1,
            sortBy,
            sortDir,
        });
    }

    protected onRefresh(): void {
        this.store.dispatch(
            ProcessDefinitionListActions.refresh()
        );
    }

    protected onClearFilters(): void {
        this.searchTerm.set('');
        this.statusFilter.set('');
        this.teamFilter.set('');
        this.selectedTags.set([]);

        this.load({
            page: 1,
            pageSize: this.filter().pageSize,
            sortBy: 'createdAt',
            sortDir: 'desc',
        });
    }

    private load(
        filter: ProcessDefinitionListQuery
    ): void {
        this.store.dispatch(
            ProcessDefinitionListActions.loadList({
                filter,
            })
        );
    }

    private normalizeText(
        value: string
    ): string | undefined {
        const normalized = value.trim();
        return normalized || undefined;
    }
}
