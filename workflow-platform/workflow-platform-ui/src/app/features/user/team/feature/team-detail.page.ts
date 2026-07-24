import { Component, ChangeDetectionStrategy, OnInit, OnDestroy, inject, signal, computed } from "@angular/core";
import { CommonModule } from "@angular/common";
import { ActivatedRoute, Router, RouterLink } from "@angular/router";
import { TranslatePipe, TranslateService } from "@ngx-translate/core";
import { Dialog } from "@angular/cdk/dialog";
import { TeamFacade } from "../data-access/team.facade";
import { TeamFormDialog, TeamFormDialogData } from "./team-form.dialog";
import { TeamInfoTabComponent } from "../ui/team-info-tab.component";
import { TeamOwnedResourcesTabComponent } from "../ui/team-owned-resources-tab.component";
import { ConfirmDialogService } from "../../../../share/ui/confirm-dialog/confirm-dialog.service";
import { SkeletonComponent } from "../../../../share/ui/skeleton/skeleton.component";
import { Team } from "../data-access/team.model";

type TabKey = "info" | "processes" | "services" | "topics";

@Component({
  selector: "app-team-detail-page",
  standalone: true,
  imports: [
    CommonModule, RouterLink, TranslatePipe,
    TeamInfoTabComponent, TeamOwnedResourcesTabComponent, SkeletonComponent
  ],
  changeDetection: ChangeDetectionStrategy.OnPush,
  template: `
    @if (facade.loading() && !team()) {
      <div class="skel-hero">
        <app-skeleton width="80px" height="80px"></app-skeleton>
        <div style="flex:1; display:flex; flex-direction:column; gap:8px">
          <app-skeleton width="40%" height="24px"></app-skeleton>
          <app-skeleton width="25%" height="14px"></app-skeleton>
        </div>
      </div>
    } @else if (team()) {
      <div class="page">
        <a routerLink="/users/teams" class="back">
          <svg width="16" height="16" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2">
            <path stroke-linecap="round" stroke-linejoin="round" d="M15 19l-7-7 7-7"/>
          </svg>
          {{ "team.detail.backToList" | translate }}
        </a>

        <header class="hero">
          <div class="hero-bg" [style.background]="gradient()"></div>
          <div class="hero-content">
            <div class="hero-avatar" [style.background]="gradient()">
              {{ initial() }}
            </div>
            <div class="hero-text">
              <h1 class="hero-name">{{ team()!.displayName }}</h1>
              <div class="hero-slug">&#64;{{ team()!.name }}</div>
              @if (team()!.description) {
                <p class="hero-desc">{{ team()!.description }}</p>
              }
            </div>
            <div class="hero-actions">
              <button type="button" class="btn btn-secondary" (click)="openEdit()">
                <svg width="16" height="16" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2">
                  <path stroke-linecap="round" stroke-linejoin="round" d="M11 5H6a2 2 0 0 0-2 2v11a2 2 0 0 0 2 2h11a2 2 0 0 0 2-2v-5"/>
                  <path stroke-linecap="round" stroke-linejoin="round" d="M18.5 2.5a2.121 2.121 0 1 1 3 3L12 15l-4 1 1-4 9.5-9.5z"/>
                </svg>
                {{ "common.actions.edit" | translate }}
              </button>
              <button type="button" class="btn btn-danger" (click)="onDelete()">
                <svg width="16" height="16" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2">
                  <polyline stroke-linecap="round" stroke-linejoin="round" points="3 6 5 6 21 6"/>
                  <path stroke-linecap="round" stroke-linejoin="round" d="M19 6l-2 14a2 2 0 0 1-2 2H9a2 2 0 0 1-2-2L5 6"/>
                </svg>
                {{ "common.actions.delete" | translate }}
              </button>
            </div>
          </div>
        </header>

        <nav class="tabs" role="tablist">
          @for (t of tabs; track t.key) {
            <button
              type="button"
              role="tab"
              class="tab"
              [class.active]="activeTab() === t.key"
              [attr.aria-selected]="activeTab() === t.key"
              (click)="setTab(t.key)">
              {{ t.i18n | translate }}
            </button>
          }
        </nav>

        <div class="tab-content">
          @switch (activeTab()) {
            @case ("info") {
              <app-team-info-tab [team]="team()!"></app-team-info-tab>
            }
            @case ("processes") {
              <app-team-owned-resources-tab [teamId]="team()!.id" type="processes"></app-team-owned-resources-tab>
            }
            @case ("services") {
              <app-team-owned-resources-tab [teamId]="team()!.id" type="services"></app-team-owned-resources-tab>
            }
            @case ("topics") {
              <app-team-owned-resources-tab [teamId]="team()!.id" type="topics"></app-team-owned-resources-tab>
            }
          }
        </div>
      </div>
    }
  `,
  styles: [`
    :host { display: block; }
    .page { display: flex; flex-direction: column; gap: 20px; max-width: 1400px; }

    .back {
      display: inline-flex; align-items: center; gap: 6px;
      color: #6b7280; text-decoration: none; font-size: 13px; font-weight: 600;
      width: fit-content; padding: 6px 12px; border-radius: 8px;
      transition: all 0.15s;
    }
    .back:hover { background: #f3f4f6; color: #111827; }

    .hero {
      position: relative; border-radius: 20px; overflow: hidden;
      background: white; border: 1px solid #e5e7eb;
    }
    .hero-bg {
      position: absolute; inset: 0; opacity: 0.08;
    }
    .hero-content {
      position: relative; padding: 24px 28px;
      display: flex; align-items: flex-start; gap: 20px; flex-wrap: wrap;
    }
    .hero-avatar {
      width: 80px; height: 80px; border-radius: 20px;
      display: flex; align-items: center; justify-content: center;
      color: white; font-weight: 800; font-size: 34px;
      box-shadow: 0 8px 24px rgba(0,0,0,0.15); flex-shrink: 0;
      letter-spacing: -0.02em;
    }
    .hero-text { flex: 1; min-width: 220px; }
    .hero-name {
      margin: 0; font-size: 24px; font-weight: 800; color: #111827;
      letter-spacing: -0.02em; line-height: 1.2;
    }
    .hero-slug {
      font-family: "JetBrains Mono", monospace; font-size: 13px;
      color: #6b7280; margin-top: 4px;
    }
    .hero-desc {
      margin: 10px 0 0; color: #4b5563; font-size: 14px; line-height: 1.5;
      max-width: 720px;
    }
    .hero-actions { display: flex; gap: 8px; align-items: center; }
    .btn {
      display: inline-flex; align-items: center; gap: 6px;
      padding: 8px 16px; border-radius: 10px; border: none;
      font-weight: 600; font-size: 13px; cursor: pointer;
      transition: all 0.15s; font-family: inherit;
    }
    .btn-secondary { background: white; color: #374151; border: 1px solid #e5e7eb; }
    .btn-secondary:hover { background: #f9fafb; border-color: #d1d5db; }
    .btn-danger { background: white; color: #dc2626; border: 1px solid #fecaca; }
    .btn-danger:hover { background: #fee2e2; border-color: #f87171; }

    .tabs {
      display: flex; gap: 4px; padding: 4px;
      background: white; border: 1px solid #e5e7eb; border-radius: 12px;
      width: fit-content; box-shadow: 0 1px 3px rgba(0,0,0,0.05);
    }
    .tab {
      padding: 8px 16px; border: none; background: transparent;
      border-radius: 8px; font-size: 13px; font-weight: 600;
      color: #6b7280; cursor: pointer; transition: all 0.15s;
      font-family: inherit;
    }
    .tab:hover { color: #111827; background: #f9fafb; }
    .tab.active {
      background: linear-gradient(135deg, #6366f1, #4f46e5);
      color: white;
      box-shadow: 0 2px 8px rgba(79,70,229,0.35);
    }

    .tab-content { min-height: 200px; }

    .skel-hero {
      display: flex; gap: 20px; padding: 24px;
      background: white; border-radius: 20px; border: 1px solid #e5e7eb;
    }
  `]
})
export class TeamDetailPage implements OnInit, OnDestroy {
  protected readonly facade = inject(TeamFacade);
  private readonly route = inject(ActivatedRoute);
  private readonly router = inject(Router);
  private readonly dialog = inject(Dialog);
  private readonly translate = inject(TranslateService);
  private readonly confirmDialog = inject(ConfirmDialogService);

  protected readonly team = this.facade.currentTeam;
  protected readonly activeTab = signal<TabKey>("info");

  protected readonly tabs: { key: TabKey; i18n: string }[] = [
    { key: "info", i18n: "team.detail.tabs.info" },
    { key: "processes", i18n: "team.detail.tabs.processes" },
    { key: "services", i18n: "team.detail.tabs.services" },
    { key: "topics", i18n: "team.detail.tabs.topics" }
  ];

  private static readonly GRADIENTS = [
    "linear-gradient(135deg, #6366f1, #8b5cf6)",
    "linear-gradient(135deg, #ec4899, #f43f5e)",
    "linear-gradient(135deg, #10b981, #059669)",
    "linear-gradient(135deg, #f59e0b, #ef4444)",
    "linear-gradient(135deg, #06b6d4, #3b82f6)",
    "linear-gradient(135deg, #a855f7, #d946ef)"
  ];

  ngOnInit(): void {
    const id = this.route.snapshot.paramMap.get("id");
    if (id) this.facade.loadTeamById(id).subscribe();
  }

  ngOnDestroy(): void { this.facade.clearCurrent(); }

  protected initial(): string {
    const t = this.team();
    return (t?.displayName || t?.name || "?").charAt(0).toUpperCase();
  }
  protected gradient(): string {
    const id = this.team()?.id ?? "";
    const hash = Array.from(id).reduce((s, c) => s + c.charCodeAt(0), 0);
    return TeamDetailPage.GRADIENTS[hash % TeamDetailPage.GRADIENTS.length];
  }

  setTab(key: TabKey): void { this.activeTab.set(key); }

  openEdit(): void {
    const t = this.team();
    if (!t) return;
    this.dialog.open<Team | null, TeamFormDialogData>(TeamFormDialog, {
      data: { mode: "edit", team: t },
      backdropClass: "app-dialog-backdrop",
      panelClass: "app-dialog-panel"
    });
  }

  onDelete(): void {
    const t = this.team();
    if (!t) return;
    this.confirmDialog.confirm({
      title: this.translate.instant("team.delete.title", { name: t.displayName }),
      message: this.translate.instant("team.delete.message"),
      confirmLabel: this.translate.instant("team.delete.confirmLabel"),
      cancelLabel: this.translate.instant("common.actions.cancel"),
      danger: true
    }).subscribe(ok => {
      if (ok) this.facade.deleteTeam(t.id).subscribe(() => this.router.navigate(["/users/teams"]));
    });
  }
}