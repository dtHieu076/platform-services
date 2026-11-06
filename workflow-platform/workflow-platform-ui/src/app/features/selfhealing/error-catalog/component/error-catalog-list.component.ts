import { ChangeDetectionStrategy, Component, OnDestroy, OnInit, computed, inject, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { RouterLink } from '@angular/router';
import { Store } from '@ngrx/store';
import { TranslatePipe } from '@ngx-translate/core';

import { SharedCacheService } from '../../../../core/cache/shared-cache.service';
import { ConfirmDialogService } from '../../../../share/ui/confirm-dialog/confirm-dialog.service';
import { DateRelativePipe } from '../../../../share/pipes/date-relative.pipe';
import { SeverityBadgeComponent } from '../../share/severity-badge.component';
import { SourceLabelComponent } from '../../share/source-label.component';
import { CatalogEntryFormModalComponent } from '../modal/catalog-entry-form-modal.component';
import { ErrorCatalogActions } from '../store/error-catalog.action';
import { selectErrorCatalogState } from '../store/error-catalog.reducer';
import type { ErrorCatalogState } from '../types/error-catalog.state';
import type { CatalogSource, ErrorCatalogEntry } from '../../models';
import type { ErrorCatalogWritePayload } from '../../services/error-catalog.service';

@Component({
  selector: 'app-error-catalog-list',
  standalone: true,
  imports: [
    FormsModule,
    RouterLink,
    TranslatePipe,
    DateRelativePipe,
    SeverityBadgeComponent,
    SourceLabelComponent,
    CatalogEntryFormModalComponent,
  ],
  templateUrl: './error-catalog-list.component.html',
  styleUrl: './error-catalog-list.component.scss',
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class ErrorCatalogListComponent implements OnInit, OnDestroy {
  private readonly store = inject(Store<{ errorCatalog: ErrorCatalogState }>);
  private readonly cache = inject(SharedCacheService);
  private readonly confirm = inject(ConfirmDialogService);

  private readonly state = this.store.selectSignal(selectErrorCatalogState);

  protected readonly items = computed(() => this.state()?.items ?? []);
  protected readonly status = computed(() => this.state()?.status ?? 'idle');
  protected readonly error = computed(() => this.state()?.error);
  protected readonly pagination = computed(() => this.state()?.pagination);
  protected readonly filter = computed(() => this.state()?.filter);
  protected readonly form = computed(() => this.state()?.form);
  protected readonly users = this.cache.users;

  protected readonly searchInput = signal('');
  protected readonly scopeFilter = signal('');
  protected readonly sourceFilter = signal<CatalogSource | ''>('');

  ngOnInit(): void {
    this.cache.ensureUsers().subscribe();
    this.store.dispatch(ErrorCatalogActions.loadList({}));
  }

  ngOnDestroy(): void {
    this.store.dispatch(ErrorCatalogActions.reset());
  }

  protected onSearch(): void {
    this.store.dispatch(ErrorCatalogActions.changeFilter({ patch: { search: this.searchInput() || undefined } }));
  }

  protected onScopeChange(): void {
    this.store.dispatch(
      ErrorCatalogActions.changeFilter({
        patch: { scope: this.scopeFilter() || undefined },
      }),
    );
  }

  protected onSourceChange(): void {
    this.store.dispatch(
      ErrorCatalogActions.changeFilter({
        patch: { source: (this.sourceFilter() || undefined) as CatalogSource | undefined },
      }),
    );
  }

  protected onClearFilters(): void {
    this.searchInput.set('');
    this.scopeFilter.set('');
    this.sourceFilter.set('');
    this.store.dispatch(
      ErrorCatalogActions.changeFilter({
        patch: { search: undefined, scope: undefined, source: undefined },
      }),
    );
  }

  protected onPageChange(page: number): void {
    const p = this.pagination();
    if (!p) return;
    const totalPages = p.totalPages ?? 1;
    if (page < 1 || page > totalPages) return;
    this.store.dispatch(ErrorCatalogActions.changeFilter({ patch: { page } }));
  }

  protected onNewEntry(): void {
    this.store.dispatch(ErrorCatalogActions.openFormCreate());
  }

  protected onEditEntry(entry: ErrorCatalogEntry, event: MouseEvent): void {
    event.stopPropagation();
    event.preventDefault();
    this.store.dispatch(ErrorCatalogActions.openFormEdit({ entry }));
  }

  protected async onDeleteEntry(entry: ErrorCatalogEntry, event: MouseEvent): Promise<void> {
    event.stopPropagation();
    event.preventDefault();
    const ok = await this.confirm
      .confirm({
        title: 'Xóa catalog entry?',
        message: `Entry "${entry.code}" sẽ bị xóa khỏi catalog. Các failure đã match trước đó vẫn được giữ lại.`,
        confirmLabel: 'Xóa',
        danger: true,
      })
      .toPromise();
    if (!ok) return;
    this.store.dispatch(ErrorCatalogActions.deleteEntry({ id: entry.id }));
  }

  protected onCloseForm(): void {
    this.store.dispatch(ErrorCatalogActions.closeForm());
  }

  protected onSubmitForm(payload: Partial<ErrorCatalogWritePayload>): void {
    const f = this.form();
    if (!f) return;
    this.store.dispatch(
      ErrorCatalogActions.submitForm({
        mode: f.mode,
        id: f.editingId,
        payload,
      }),
    );
  }
}
