import { Component, ChangeDetectionStrategy, input } from "@angular/core";
import { CommonModule } from "@angular/common";
import { TranslatePipe } from "@ngx-translate/core";
import { Team } from "../data-access/team.model";
import { DateRelativePipe } from "../../../../share/pipes/date-relative.pipe";

@Component({
  selector: "app-team-info-tab",
  standalone: true,
  imports: [CommonModule, TranslatePipe, DateRelativePipe],
  changeDetection: ChangeDetectionStrategy.OnPush,
  template: `
    <div class="grid">
      <section class="card">
        <h3 class="card-title">{{ "team.detail.info.generalTitle" | translate }}</h3>
        <dl class="info-list">
          <div class="row">
            <dt>{{ "team.list.columns.name" | translate }}</dt>
            <dd class="mono">&#64;{{ team().name }}</dd>
          </div>
          <div class="row">
            <dt>ID</dt>
            <dd class="mono muted">{{ team().id }}</dd>
          </div>
          <div class="row">
            <dt>{{ "team.list.columns.description" | translate }}</dt>
            <dd>{{ team().description || "-" }}</dd>
          </div>
          <div class="row">
            <dt>{{ "team.list.columns.createdAt" | translate }}</dt>
            <dd>{{ team().createdAt | dateRelative }}</dd>
          </div>
        </dl>
      </section>

      <section class="card">
        <h3 class="card-title">{{ "team.detail.info.resourceTitle" | translate }}</h3>
        <p class="card-sub">{{ "team.detail.info.resourceSubtitle" | translate }}</p>
        <div class="stats">
          <div class="stat">
            <div class="stat-icon stat-icon-1">
              <svg width="18" height="18" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2">
                <rect x="3" y="3" width="7" height="7"/><rect x="14" y="3" width="7" height="7"/>
                <rect x="14" y="14" width="7" height="7"/><rect x="3" y="14" width="7" height="7"/>
              </svg>
            </div>
            <div class="stat-body">
              <div class="stat-label">{{ "team.detail.info.processCount" | translate }}</div>
              <div class="stat-value">-</div>
            </div>
          </div>
          <div class="stat">
            <div class="stat-icon stat-icon-2">
              <svg width="18" height="18" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2">
                <rect x="2" y="4" width="20" height="16" rx="2"/><line x1="2" y1="10" x2="22" y2="10"/>
              </svg>
            </div>
            <div class="stat-body">
              <div class="stat-label">{{ "team.detail.info.serviceCount" | translate }}</div>
              <div class="stat-value">-</div>
            </div>
          </div>
          <div class="stat">
            <div class="stat-icon stat-icon-3">
              <svg width="18" height="18" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2">
                <circle cx="12" cy="12" r="10"/><path d="M2 12h20"/><path d="M12 2a15.3 15.3 0 0 1 4 10 15.3 15.3 0 0 1-4 10 15.3 15.3 0 0 1-4-10 15.3 15.3 0 0 1 4-10z"/>
              </svg>
            </div>
            <div class="stat-body">
              <div class="stat-label">{{ "team.detail.info.topicCount" | translate }}</div>
              <div class="stat-value">-</div>
            </div>
          </div>
        </div>
        <div class="todo-note">
          <svg width="14" height="14" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2">
            <circle cx="12" cy="12" r="10"/><path d="M12 8v4"/><circle cx="12" cy="16" r="1" fill="currentColor"/>
          </svg>
          <span>{{ "team.detail.info.todoBackend" | translate }}</span>
        </div>
      </section>
    </div>
  `,
  styles: [`
    :host { display: block; }
    .grid { display: grid; gap: 20px; grid-template-columns: 1fr; }
    @media (min-width: 900px) { .grid { grid-template-columns: 1fr 1fr; } }

    .card {
      background: white; border: 1px solid #e5e7eb; border-radius: 16px;
      padding: 20px; display: flex; flex-direction: column; gap: 12px;
    }
    .card-title { font-size: 15px; font-weight: 700; color: #111827; margin: 0; }
    .card-sub { font-size: 12px; color: #6b7280; margin: -8px 0 8px; }

    .info-list { display: flex; flex-direction: column; gap: 10px; margin: 0; }
    .row {
      display: grid; grid-template-columns: 130px 1fr; gap: 12px;
      padding: 8px 0; border-bottom: 1px solid #f3f4f6;
    }
    .row:last-child { border-bottom: none; }
    .row dt { font-size: 12px; color: #6b7280; font-weight: 500; margin: 0; }
    .row dd { font-size: 13px; color: #111827; margin: 0; word-break: break-word; }
    .mono { font-family: "JetBrains Mono", "Fira Code", monospace; font-size: 12px; }
    .muted { color: #9ca3af; }

    .stats { display: flex; flex-direction: column; gap: 10px; }
    .stat {
      display: flex; align-items: center; gap: 12px;
      padding: 12px; background: #f9fafb; border-radius: 12px;
    }
    .stat-icon {
      width: 40px; height: 40px; border-radius: 10px;
      display: flex; align-items: center; justify-content: center;
      color: white; flex-shrink: 0;
    }
    .stat-icon-1 { background: linear-gradient(135deg, #6366f1, #4f46e5); }
    .stat-icon-2 { background: linear-gradient(135deg, #10b981, #059669); }
    .stat-icon-3 { background: linear-gradient(135deg, #f59e0b, #d97706); }
    .stat-body { flex: 1; }
    .stat-label { font-size: 12px; color: #6b7280; }
    .stat-value { font-size: 20px; font-weight: 700; color: #111827; }

    .todo-note {
      display: flex; align-items: center; gap: 8px; padding: 8px 12px;
      background: #fffbeb; border: 1px solid #fde68a; border-radius: 8px;
      color: #92400e; font-size: 12px; margin-top: 4px;
    }
    .todo-note svg { flex-shrink: 0; }
  `]
})
export class TeamInfoTabComponent {
  readonly team = input.required<Team>();
}