import { Component, ChangeDetectionStrategy, OnInit, inject, signal, computed } from "@angular/core";
import { CommonModule } from "@angular/common";
import { FormsModule } from "@angular/forms";
import { TranslatePipe, TranslateService } from "@ngx-translate/core";
import { Dialog } from "@angular/cdk/dialog";
import { TeamFacade } from "../data-access/team.facade";
import { Team } from "../data-access/team.model";
import { TeamCardComponent } from "../ui/team-card.component";
import { TeamFormDialog, TeamFormDialogData } from "./team-form.dialog";
import { EmptyStateComponent } from "../../../../share/ui/empty-state/empty-state.component";
import { SkeletonComponent } from "../../../../share/ui/skeleton/skeleton.component";
import { ConfirmDialogService } from "../../../../share/ui/confirm-dialog/confirm-dialog.service";

@Component({
  selector: "app-team-list-page",
  standalone: true,
  imports: [CommonModule, FormsModule, TranslatePipe, TeamCardComponent, EmptyStateComponent, SkeletonComponent],
  changeDetection: ChangeDetectionStrategy.OnPush,
  template: `
    <div class="page">
      <header class="page-head">
        <div class="head-text">
          <h1 class="title">{{ "team.list.title" | translate }}</h1>
          <p class="subtitle">{{ "team.list.subtitle" | translate }}</p>
        </div>
        <button type="button" class="btn-primary" (click)="openCreate()">
          <svg width="18" height="18" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2.5">
            <path stroke-linecap="round" stroke-linejoin="round" d="M12 4v16m8-8H4"/>
          </svg>
          {{ "team.list.createButton" | translate }}
        </button>
      </header>

      <div class="toolbar">
        <div class="search">
          <svg width="16" height="16" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2">
            <circle cx="11" cy="11" r="8"/><path d="m21 21-4.35-4.35"/>
          </svg>
          <input
            type="text"
            [(ngModel)]="searchTerm"
            (input)="onSearchInput()"
            [placeholder]="'team.list.searchPlaceholder' | translate"
          />
          @if (searchTerm) {
            <button type="button" class="clear" (click)="clearSearch()" aria-label="clear">
              <svg width="14" height="14" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2">
                <path stroke-linecap="round" stroke-linejoin="round" d="M6 18L18 6M6 6l12 12"/>
              </svg>
            </button>
          }
        </div>
        <div class="count-info">
          {{ filtered().length }} / {{ teams().length }}
        </div>
      </div>

      @if (facade.loading() && teams().length === 0) {
        <div class="grid">
          @for (i of [1,2,3,4,5,6]; track i) {
            <div class="skeleton-card">
              <app-skeleton width="52px" height="52px"></app-skeleton>
              <div style="flex:1; display:flex; flex-direction:column; gap:8px">
                <app-skeleton width="60%" height="16px"></app-skeleton>
                <app-skeleton width="40%" height="12px"></app-skeleton>
                <app-skeleton width="100%" height="12px"></app-skeleton>
              </div>
            </div>
          }
        </div>
      } @else if (filtered().length === 0 && searchTerm) {
        <app-empty-state
          [title]="'common.picker.noResult' | translate"
          [message]="searchTerm">
        </app-empty-state>
      } @else if (facade.isEmpty()) {
        <app-empty-state
          [title]="'team.list.empty.title' | translate"
          [message]="'team.list.empty.message' | translate">
          <button type="button" class="btn-primary" (click)="openCreate()">
            {{ "team.list.createButton" | translate }}
          </button>
        </app-empty-state>
      } @else {
        <div class="grid">
          @for (t of filtered(); track t.id) {
            <app-team-card
              [team]="t"
              (edit)="openEdit($event)"
              (delete)="onDelete($event)">
            </app-team-card>
          }
        </div>
      }
    </div>
  `,
  styles: [`
    .page { display: flex; flex-direction: column; gap: 20px; max-width: 1400px; }
    .page-head {
      display: flex; align-items: flex-start; justify-content: space-between;
      gap: 16px; padding-bottom: 20px; border-bottom: 1px solid #e5e7eb;
    }
    .head-text { flex: 1; }
    .title {
      margin: 0; font-size: 24px; font-weight: 800; color: #111827;
      letter-spacing: -0.02em;
    }
    .subtitle { margin: 4px 0 0; color: #6b7280; font-size: 14px; }

    .btn-primary {
      display: inline-flex; align-items: center; gap: 8px;
      padding: 10px 20px; border-radius: 10px; border: none;
      background: linear-gradient(135deg, #6366f1, #4f46e5);
      color: white; font-weight: 600; font-size: 14px; cursor: pointer;
      box-shadow: 0 4px 12px rgba(79,70,229,0.3);
      transition: all 0.15s;
    }
    .btn-primary:hover { box-shadow: 0 6px 16px rgba(79,70,229,0.4); transform: translateY(-1px); }

    .toolbar {
      display: flex; align-items: center; justify-content: space-between; gap: 16px;
    }
    .search {
      flex: 1; max-width: 420px; position: relative;
      display: flex; align-items: center; gap: 8px;
      padding: 10px 14px; background: white;
      border: 1px solid #e5e7eb; border-radius: 12px;
      transition: all 0.15s;
    }
    .search:focus-within { border-color: #6366f1; box-shadow: 0 0 0 3px rgba(99,102,241,0.15); }
    .search svg { color: #9ca3af; flex-shrink: 0; }
    .search input {
      flex: 1; border: none; outline: none; font-size: 14px;
      background: transparent; font-family: inherit;
    }
    .clear {
      width: 22px; height: 22px; border: none; border-radius: 6px;
      background: #f3f4f6; color: #6b7280; cursor: pointer;
      display: flex; align-items: center; justify-content: center;
    }
    .clear:hover { background: #e5e7eb; }
    .count-info { font-size: 13px; color: #6b7280; font-weight: 500; }

    .grid {
      display: grid; gap: 16px;
      grid-template-columns: repeat(auto-fill, minmax(320px, 1fr));
    }
    .skeleton-card {
      background: white; border: 1px solid #e5e7eb; border-radius: 16px;
      padding: 20px; display: flex; gap: 16px;
    }
  `]
})
export class TeamListPage implements OnInit {
  protected readonly facade = inject(TeamFacade);
  private readonly dialog = inject(Dialog);
  private readonly translate = inject(TranslateService);
  private readonly confirmDialog = inject(ConfirmDialogService);

  protected readonly teams = this.facade.teams;
  private readonly _search = signal("");

  get searchTerm2() { return this._search(); }

  protected readonly filtered = computed<Team[]>(() => {
    const term = this._search().trim().toLowerCase();
    const list = this.teams();
    if (!term) return list;
    return list.filter(t =>
      t.displayName.toLowerCase().includes(term) ||
      t.name.toLowerCase().includes(term) ||
      (t.description ?? "").toLowerCase().includes(term)
    );
  });

  // ngModel proxy
  set searchTerm(v: string) { this._search.set(v); }
  get searchTerm() { return this._search(); }

  ngOnInit(): void {
    this.facade.loadTeams({ page: 1, pageSize: 100 }).subscribe();
  }

  protected onSearchInput(): void { /* signal auto reacts */ }
  protected clearSearch(): void { this._search.set(""); }

  protected openCreate(): void {
    const ref = this.dialog.open<Team | null, TeamFormDialogData>(TeamFormDialog, {
      data: { mode: "create" },
      backdropClass: "app-dialog-backdrop",
      panelClass: "app-dialog-panel"
    });
    ref.closed.subscribe(created => {
      if (created) {/* facade da tu update list */}
    });
  }

  protected openEdit(team: Team): void {
    this.dialog.open<Team | null, TeamFormDialogData>(TeamFormDialog, {
      data: { mode: "edit", team },
      backdropClass: "app-dialog-backdrop",
      panelClass: "app-dialog-panel"
    });
  }

  protected onDelete(team: Team): void {
    this.confirmDialog.confirm({
      title: this.translate.instant("team.delete.title", { name: team.displayName }),
      message: this.translate.instant("team.delete.message"),
      confirmLabel: this.translate.instant("team.delete.confirmLabel"),
      cancelLabel: this.translate.instant("common.actions.cancel"),
      danger: true
    }).subscribe(ok => {
      if (ok) this.facade.deleteTeam(team.id).subscribe();
    });
  }
}