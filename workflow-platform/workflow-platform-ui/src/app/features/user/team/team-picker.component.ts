import { Component, ChangeDetectionStrategy, OnInit, inject, input, model, computed } from "@angular/core";
import { CommonModule } from "@angular/common";
import { TranslatePipe } from "@ngx-translate/core";
import { EntityPickerComponent } from "../../../share/ui/entity-picker/entity-picker.component";
import { SharedCacheService } from "../../../core/cache/shared-cache.service";
import { TeamResponse } from "../../../core/api";

/**
 * Team Picker duy nhat cho toan he thong.
 * Dung o form CreateService, DeployBPMN, CreateUser, AssignOwner...
 * Auto load qua SharedCacheService (TTL 5 phut).
 */
@Component({
  selector: "app-team-picker",
  standalone: true,
  imports: [CommonModule, TranslatePipe, EntityPickerComponent],
  changeDetection: ChangeDetectionStrategy.OnPush,
  template: `
    <app-entity-picker
      [items]="teams()"
      [labelFn]="labelFn"
      [valueFn]="valueFn"
      [(value)]="value"
      [placeholder]="placeholderText()">
    </app-entity-picker>
  `
})
export class TeamPickerComponent implements OnInit {
  private readonly cache = inject(SharedCacheService);
  readonly placeholder = input<string>("");
  readonly value = model<string | null>(null);

  protected readonly teams = this.cache.teams;
  protected readonly placeholderText = computed(() => this.placeholder() || "");

  protected readonly labelFn = (t: TeamResponse) => t.displayName || t.name || "";
  protected readonly valueFn = (t: TeamResponse) => t.id || "";

  ngOnInit(): void {
    this.cache.ensureTeams().subscribe();
  }
}