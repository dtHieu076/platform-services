import { Component, ChangeDetectionStrategy, inject, signal, computed } from "@angular/core";
import { CommonModule } from "@angular/common";
import { FormBuilder, FormGroup, Validators, ReactiveFormsModule } from "@angular/forms";
import { TranslatePipe } from "@ngx-translate/core";
import { DIALOG_DATA, DialogRef } from "@angular/cdk/dialog";
import { TeamFacade } from "../data-access/team.facade";
import { Team } from "../data-access/team.model";
import { slugify } from "../../../../core/utils/slugify";

export interface TeamFormDialogData {
  mode: "create" | "edit";
  team?: Team;
}

@Component({
  selector: "app-team-form-dialog",
  standalone: true,
  imports: [CommonModule, ReactiveFormsModule, TranslatePipe],
  changeDetection: ChangeDetectionStrategy.OnPush,
  template: `
    <div class="dialog">
      <div class="head">
        <div class="head-icon">
          <svg width="22" height="22" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2">
            <path stroke-linecap="round" stroke-linejoin="round" d="M17 20h5v-2a3 3 0 0 0-5.356-1.857M17 20H7m10 0v-2c0-.656-.126-1.283-.356-1.857M7 20H2v-2a3 3 0 0 1 5.356-1.857M7 20v-2c0-.656.126-1.283.356-1.857m0 0a5.002 5.002 0 0 1 9.288 0M15 7a3 3 0 1 1-6 0 3 3 0 0 1 6 0z"/>
          </svg>
        </div>
        <div class="head-text">
          <h2>{{ (data.mode === "create" ? "team.form.createTitle" : "team.form.editTitle") | translate }}</h2>
        </div>
        <button type="button" class="close" (click)="close()" aria-label="close">
          <svg width="18" height="18" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2">
            <path stroke-linecap="round" stroke-linejoin="round" d="M6 18L18 6M6 6l12 12"/>
          </svg>
        </button>
      </div>

      <form [formGroup]="form" (ngSubmit)="submit()" class="body">
        <div class="field">
          <label class="lbl">
            {{ "team.form.displayName.label" | translate }} <span class="req">*</span>
          </label>
          <input
            type="text"
            formControlName="displayName"
            class="inp"
            [placeholder]="'team.form.displayName.placeholder' | translate"
            (input)="onDisplayNameInput($event)"
          />
          <span class="hint">{{ "team.form.displayName.hint" | translate }}</span>
          @if (isInvalid("displayName")) {
            <span class="err">{{ "team.form.errors.required" | translate }}</span>
          }
        </div>

        <div class="field">
          <label class="lbl">
            {{ "team.form.name.label" | translate }} <span class="req">*</span>
            @if (data.mode === "create" && !slugManual()) {
              <span class="badge-auto">AUTO</span>
            }
          </label>
          <div class="slug-row">
            <input
              type="text"
              formControlName="name"
              class="inp mono"
              [placeholder]="'team.form.name.placeholder' | translate"
              [readonly]="data.mode === 'edit'"
              (input)="onSlugManualEdit()"
            />
            @if (data.mode === "create") {
              <button type="button"
                      class="btn-regen"
                      (click)="regenerateSlug()"
                      [title]="'team.form.name.reset' | translate">
                <svg width="16" height="16" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2">
                  <path stroke-linecap="round" stroke-linejoin="round" d="M4 4v5h.582m15.356 2A8.001 8.001 0 0 0 4.582 9m0 0H9m11 11v-5h-.581m0 0a8.003 8.003 0 0 1-15.357-2m15.357 2H15"/>
                </svg>
              </button>
            }
          </div>
          <span class="hint">
            @if (data.mode === "edit") {
              Slug khong the sua sau khi tao
            } @else {
              {{ "team.form.name.hint" | translate }}
            }
          </span>
          @if (isInvalid("name") && form.get("name")?.errors?.["pattern"]) {
            <span class="err">{{ "team.form.name.pattern" | translate }}</span>
          }
          @if (isInvalid("name") && form.get("name")?.errors?.["required"]) {
            <span class="err">{{ "team.form.errors.required" | translate }}</span>
          }
        </div>

        <div class="field">
          <label class="lbl">{{ "team.form.description.label" | translate }}</label>
          <textarea
            formControlName="description"
            rows="3"
            class="txa"
            [placeholder]="'team.form.description.placeholder' | translate"
          ></textarea>
        </div>

        @if (errorMsg()) {
          <div class="alert-error">{{ errorMsg() }}</div>
        }

        <div class="actions">
          <button type="button" class="btn btn-secondary" (click)="close()" [disabled]="facade.saving()">
            {{ "common.actions.cancel" | translate }}
          </button>
          <button type="submit" class="btn btn-primary" [disabled]="form.invalid || facade.saving()">
            @if (facade.saving()) {
              <span class="spinner"></span>
              {{ "common.status.saving" | translate }}
            } @else {
              {{ "common.actions.save" | translate }}
            }
          </button>
        </div>
      </form>
    </div>
  `,
  styles: [`
    .dialog {
      background: white; border-radius: 16px; width: 560px; max-width: 92vw;
      max-height: 90vh; overflow: hidden; display: flex; flex-direction: column;
      box-shadow: 0 25px 50px -12px rgba(0,0,0,0.4);
    }
    .head {
      display: flex; align-items: center; gap: 12px;
      padding: 18px 20px; border-bottom: 1px solid #e5e7eb;
      background: linear-gradient(135deg, #eef2ff, #ffffff);
    }
    .head-icon {
      width: 40px; height: 40px; border-radius: 12px;
      background: linear-gradient(135deg, #6366f1, #8b5cf6); color: white;
      display: flex; align-items: center; justify-content: center;
      box-shadow: 0 4px 12px rgba(99,102,241,0.35);
    }
    .head-text { flex: 1; }
    .head-text h2 { margin: 0; font-size: 17px; font-weight: 700; color: #111827; }
    .close {
      width: 32px; height: 32px; border: none; background: transparent;
      border-radius: 8px; color: #6b7280; cursor: pointer;
      display: flex; align-items: center; justify-content: center;
    }
    .close:hover { background: #f3f4f6; color: #111827; }

    .body { padding: 20px; overflow-y: auto; display: flex; flex-direction: column; gap: 16px; }
    .field { display: flex; flex-direction: column; gap: 6px; }
    .lbl {
      display: flex; align-items: center; gap: 6px;
      font-size: 13px; font-weight: 600; color: #374151;
    }
    .req { color: #dc2626; }
    .badge-auto {
      font-size: 9px; padding: 2px 6px; border-radius: 4px;
      background: #eef2ff; color: #4338ca; font-weight: 700; letter-spacing: 0.05em;
    }
    .inp, .txa {
      padding: 10px 12px; border: 1px solid #d1d5db; border-radius: 10px;
      font-size: 14px; transition: all 0.15s; width: 100%; box-sizing: border-box;
      font-family: inherit;
    }
    .inp:focus, .txa:focus {
      outline: none; border-color: #6366f1;
      box-shadow: 0 0 0 3px rgba(99,102,241,0.15);
    }
    .inp:read-only { background: #f9fafb; color: #6b7280; cursor: not-allowed; }
    .inp.mono { font-family: "JetBrains Mono", "Fira Code", monospace; font-size: 13px; }
    .txa { resize: vertical; min-height: 76px; }
    .hint { font-size: 12px; color: #9ca3af; }
    .err { font-size: 12px; color: #dc2626; margin-top: 2px; }
    .slug-row { display: flex; gap: 8px; }
    .slug-row .inp { flex: 1; }
    .btn-regen {
      width: 40px; height: 40px; border: 1px solid #d1d5db;
      border-radius: 10px; background: white; cursor: pointer;
      display: flex; align-items: center; justify-content: center;
      color: #6b7280; transition: all 0.15s; flex-shrink: 0;
    }
    .btn-regen:hover { background: #eef2ff; border-color: #6366f1; color: #4f46e5; }

    .alert-error {
      padding: 10px 12px; background: #fee2e2; border: 1px solid #fecaca;
      border-radius: 8px; color: #991b1b; font-size: 13px;
    }
    .actions {
      display: flex; justify-content: flex-end; gap: 10px;
      padding-top: 12px; border-top: 1px solid #f3f4f6;
    }
    .btn {
      display: inline-flex; align-items: center; gap: 8px;
      padding: 10px 20px; border-radius: 10px;
      font-weight: 600; font-size: 14px; cursor: pointer;
      transition: all 0.15s; border: none; font-family: inherit;
    }
    .btn-primary {
      background: linear-gradient(135deg, #6366f1, #4f46e5); color: white;
      box-shadow: 0 4px 12px rgba(79,70,229,0.3);
    }
    .btn-primary:hover:not(:disabled) { box-shadow: 0 6px 16px rgba(79,70,229,0.4); transform: translateY(-1px); }
    .btn-primary:disabled { opacity: 0.5; cursor: not-allowed; box-shadow: none; }
    .btn-secondary { background: #f3f4f6; color: #374151; }
    .btn-secondary:hover:not(:disabled) { background: #e5e7eb; }
    .spinner {
      width: 14px; height: 14px; border: 2px solid rgba(255,255,255,0.3);
      border-top-color: white; border-radius: 50%; animation: spin 0.6s linear infinite;
    }
    @keyframes spin { to { transform: rotate(360deg); } }
  `]
})
export class TeamFormDialog {
  private readonly fb = inject(FormBuilder);
  private readonly dialogRef = inject(DialogRef<Team | null>);
  readonly data = inject<TeamFormDialogData>(DIALOG_DATA);
  readonly facade = inject(TeamFacade);

  protected readonly slugManual = signal(false);
  protected readonly errorMsg = signal<string | null>(null);

  protected readonly form: FormGroup;

  constructor() {
    const t = this.data.team;
    this.form = this.fb.group({
      displayName: [t?.displayName ?? "", [Validators.required, Validators.maxLength(120)]],
      name: [t?.name ?? "", [Validators.required, Validators.pattern(/^[a-z0-9_-]+$/), Validators.maxLength(64)]],
      description: [t?.description ?? "", Validators.maxLength(500)]
    });
    if (this.data.mode === "edit") this.slugManual.set(true);
  }

  protected isInvalid(ctrl: string): boolean {
    const c = this.form.get(ctrl);
    return !!(c && c.invalid && (c.dirty || c.touched));
  }

  protected onDisplayNameInput(event: Event): void {
    if (this.data.mode !== "create" || this.slugManual()) return;
    const value = (event.target as HTMLInputElement).value;
    this.form.patchValue({ name: slugify(value) }, { emitEvent: false });
  }

  protected onSlugManualEdit(): void {
    if (this.data.mode === "create") this.slugManual.set(true);
  }

  protected regenerateSlug(): void {
    const dn = this.form.get("displayName")?.value ?? "";
    this.form.patchValue({ name: slugify(dn) });
    this.slugManual.set(false);
  }

  submit(): void {
    if (this.form.invalid) {
      this.form.markAllAsTouched();
      return;
    }
    this.errorMsg.set(null);
    const val = this.form.value;

    const obs = this.data.mode === "create"
      ? this.facade.createTeam({ name: val.name, displayName: val.displayName, description: val.description })
      : this.facade.updateTeam(this.data.team!.id, { displayName: val.displayName, description: val.description });

    obs.subscribe({
      next: team => this.dialogRef.close(team),
      error: err => {
        const msg = err?.error?.error?.message
          ?? (this.data.mode === "create" ? "team.form.errors.createFailed" : "team.form.errors.updateFailed");
        this.errorMsg.set(msg);
      }
    });
  }

  close(): void { this.dialogRef.close(null); }
}