import { EnvContextService } from '../../../../core/context/env-context.service';
import { Component, ChangeDetectionStrategy, OnInit, inject, input, signal } from "@angular/core"; import { CommonModule } from "@angular/common"; import { RouterLink } from "@angular/router"; import { TranslatePipe } from "@ngx-translate/core"; import { ProcessDefinitionService } from '../../../process-definition/services/process-definition.service';
import { IntegrationService } from '../../../service/services/integration.service';
import { TopicService } from '../../../topic/services/topic.service';
import { ProcessDefinitionListItemResponse } from '../../../process-definition/models';
import { ServiceResponse } from '../../../service/models';
import { TopicResponse } from '../../../topic/models';
import { EmptyStateComponent } from "../../../../share/ui/empty-state/empty-state.component";
import { SkeletonComponent } from "../../../../share/ui/skeleton/skeleton.component";
import { StatusBadgeComponent } from "../../../../share/ui/status-badge/status-badge.component";
import { ProcessDefinitionListQuery } from '../../../process-definition/process-definition-list/types/process-definition-list.interface';

export type ResourceType = "processes" | "services" | "topics";

interface RowVM {
    id: string;
    title: string;
    subtitle?: string;
    meta?: string;
    status?: string;
    link: string;
}

@Component({
    selector: "app-team-owned-resources-tab",
    standalone: true,
    imports: [CommonModule, RouterLink, EmptyStateComponent, SkeletonComponent, StatusBadgeComponent],
    changeDetection: ChangeDetectionStrategy.OnPush,
    template: `
    @if (loading()) {
      <div class="skeleton-list">
        @for (i of [1,2,3,4]; track i) {
          <div class="skeleton-row">
            <app-skeleton width="40px" height="40px" [rounded]="true"></app-skeleton>
            <div class="skeleton-text">
              <app-skeleton width="60%" height="14px"></app-skeleton>
              <app-skeleton width="40%" height="12px"></app-skeleton>
            </div>
          </div>
        }
      </div>
    } @else if (rows().length === 0) {
      <app-empty-state></app-empty-state>
    } @else {
      <ul class="list">
        @for (row of rows(); track row.id) {
          <li class="row">
            <a [routerLink]="row.link" class="row-body">
              <div class="row-icon">
                <ng-content select="[icon]"></ng-content>
              </div>
              <div class="row-info">
                <div class="row-title">{{ row.title }}</div>
                @if (row.subtitle) { <div class="row-sub">{{ row.subtitle }}</div> }
              </div>
              <div class="row-meta">
                @if (row.status) { <app-status-badge [variant]="statusVariant(row.status)">{{ row.status }}</app-status-badge> }
                @if (row.meta) { <span class="meta-text">{{ row.meta }}</span> }
                <svg width="16" height="16" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2">
                  <path stroke-linecap="round" stroke-linejoin="round" d="M9 5l7 7-7 7"/>
                </svg>
              </div>
            </a>
          </li>
        }
      </ul>
    }
  `,
    styles: [`
    :host { display: block; }
    .list { list-style: none; margin: 0; padding: 0; display: flex; flex-direction: column; gap: 8px; }
    .row {
      background: white; border: 1px solid #e5e7eb; border-radius: 12px;
      transition: all 0.15s;
    }
    .row:hover { border-color: #c7d2fe; box-shadow: 0 4px 12px rgba(0,0,0,0.05); }
    .row-body {
      display: flex; align-items: center; gap: 12px;
      padding: 14px 16px; text-decoration: none; color: inherit;
    }
    .row-icon {
      width: 36px; height: 36px; border-radius: 10px;
      background: #eef2ff; color: #4f46e5;
      display: flex; align-items: center; justify-content: center;
      flex-shrink: 0;
    }
    .row-info { flex: 1; min-width: 0; }
    .row-title { font-size: 14px; font-weight: 600; color: #111827; }
    .row-sub {
      font-size: 12px; color: #6b7280; margin-top: 2px;
      font-family: "JetBrains Mono", "Fira Code", monospace;
    }
    .row-meta {
      display: flex; align-items: center; gap: 8px;
      color: #9ca3af; flex-shrink: 0;
    }
    .meta-text { font-size: 12px; color: #6b7280; }

    .skeleton-list { display: flex; flex-direction: column; gap: 8px; }
    .skeleton-row {
      display: flex; align-items: center; gap: 12px;
      padding: 14px 16px; background: white;
      border: 1px solid #e5e7eb; border-radius: 12px;
    }
    .skeleton-text { flex: 1; display: flex; flex-direction: column; gap: 8px; }
  `]
})
export class TeamOwnedResourcesTabComponent implements OnInit {
    private readonly processApi = inject(ProcessDefinitionService);
    private readonly serviceApi = inject(IntegrationService);
    private readonly topicApi = inject(TopicService);
    private readonly env = inject(EnvContextService);

    readonly teamId = input.required<string>();
    readonly type = input.required<ResourceType>();

    protected readonly rows = signal<RowVM[]>([]);
    protected readonly loading = signal(false);

    ngOnInit(): void { this.load(); }

    private load(): void {
        this.loading.set(true);
        const id = this.teamId();
        switch (this.type()) {
            case "processes":
                const query: ProcessDefinitionListQuery = {
                    page: 1,
                    pageSize: 100,
                    ownerTeamId: id,
                    sortBy: 'createdAt',
                    sortDir: 'desc',
                };

                this.processApi.processDefinitionList(
                    this.env.current(),
                    query
                ).subscribe({
                    next: res => {
                        this.rows.set((res.data ?? []).map((p: ProcessDefinitionListItemResponse) => ({
                            id: p.id ?? "",
                            title: p.name ?? "-",
                            subtitle: p.bpmnProcessId,
                            meta: "v" + (p.latestVersion ?? "?"),
                            status: p.status,
                            link: "/process-definitions/" + (p.id ?? "")
                        })));
                        this.loading.set(false);
                    },
                    error: () => this.loading.set(false)
                });
                break;
            case "services":
                this.serviceApi.integrationList(this.env.current(), 1, 100, undefined, id).subscribe({
                    next: res => {
                        this.rows.set((res.data ?? []).map((s: ServiceResponse) => ({
                            id: s.id ?? "",
                            title: s.displayName ?? s.name ?? "-",
                            subtitle: s.name,
                            meta: s.communicationMode,
                            status: s.connectionStatus,
                            link: "/services/" + (s.id ?? "")
                        })));
                        this.loading.set(false);
                    },
                    error: () => this.loading.set(false)
                });
                break;
            case "topics":
                this.topicApi.list(1, 100, undefined, id).subscribe({
                    next: res => {
                        this.rows.set((res.data ?? []).map((t: TopicResponse) => ({
                            id: t.id ?? "",
                            title: t.name ?? "-",
                            subtitle: t.description,
                            meta: (t.usedByProcessCount ?? 0) + " process",
                            link: "/topics"
                        })));
                        this.loading.set(false);
                    },
                    error: () => this.loading.set(false)
                });
                break;
        }
    }

    protected statusVariant(status: string): "success" | "warning" | "danger" | "neutral" {
        const s = (status || "").toLowerCase();
        if (["active", "online", "running"].includes(s)) return "success";
        if (["suspended", "offline"].includes(s)) return "warning";
        if (["archived", "failed", "error"].includes(s)) return "danger";
        return "neutral";
    }
}