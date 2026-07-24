// features/process-definition/process-definition-detail/modals/pd-owner-modal/pd-owner-modal.component.ts
// -----------------------------------------------------------------------------
// Modal đổi team sở hữu process.
// -----------------------------------------------------------------------------

import { ChangeDetectionStrategy, Component, effect, inject, input, output } from '@angular/core';
import { FormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { TranslatePipe } from '@ngx-translate/core';
import { PdModalShellComponent } from '../../../share/ui/pd-modal-shell/pd-modal-shell.component';
import { PdFormFieldComponent } from '../../../share/ui/pd-form-field/pd-form-field.component';
import { PdTeamSelectComponent } from '../../../share/ui/pd-team-select/pd-team-select.component';

export interface PdOwnerSubmit {
    readonly ownerTeamId: string;
}

@Component({
    selector: 'pd-owner-modal',
    standalone: true,
    imports: [
        ReactiveFormsModule,
        TranslatePipe,
        PdModalShellComponent,
        PdFormFieldComponent,
        PdTeamSelectComponent,
    ],
    templateUrl: './pd-owner-modal.component.html',
    changeDetection: ChangeDetectionStrategy.OnPush,
})
export class PdOwnerModalComponent {
    private readonly fb = inject(FormBuilder);

    /** Team ID hiện tại (để pre-fill dropdown). */
    readonly currentOwnerId = input<string | null | undefined>(null);

    readonly save = output<PdOwnerSubmit>();
    readonly close = output<void>();

    protected readonly form = this.fb.nonNullable.group({
        ownerTeamId: ['', Validators.required],
    });

    constructor() {
        effect(() => {
            const cur = this.currentOwnerId();
            this.form.patchValue({ ownerTeamId: cur ?? '' }, { emitEvent: false });
        });
    }

    protected onSubmit(): void {
        if (this.form.invalid) return;
        this.save.emit({ ownerTeamId: this.form.getRawValue().ownerTeamId });
    }
}