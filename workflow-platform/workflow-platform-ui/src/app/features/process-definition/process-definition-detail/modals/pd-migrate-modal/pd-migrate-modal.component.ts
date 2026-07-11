// features/process-definition/process-definition-detail/modals/pd-migrate-modal/pd-migrate-modal.component.ts
// -----------------------------------------------------------------------------
// Modal migrate instances sang phiên bản mới (US-E1-011).
// -----------------------------------------------------------------------------

import { ChangeDetectionStrategy, Component, effect, inject, input, output } from '@angular/core';
import { FormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { TranslatePipe } from '@ngx-translate/core';
import { PdModalShellComponent } from '../../../share/ui/pd-modal-shell/pd-modal-shell.component';
import { PdFormFieldComponent } from '../../../share/ui/pd-form-field/pd-form-field.component';
import { ProcessDefinitionVersionResponse } from '../../../../../core/api';

export interface PdMigrateSubmit {
    readonly targetVersion: number;
    readonly reason: string;
}

type LoadingStatus = 'idle' | 'loading' | 'succeeded' | 'failed';

@Component({
    selector: 'pd-migrate-modal',
    standalone: true,
    imports: [
        ReactiveFormsModule,
        TranslatePipe,
        PdModalShellComponent,
        PdFormFieldComponent,
    ],
    templateUrl: './pd-migrate-modal.component.html',
    changeDetection: ChangeDetectionStrategy.OnPush,
})
export class PdMigrateModalComponent {
    private readonly fb = inject(FormBuilder);

    readonly versions = input.required<readonly ProcessDefinitionVersionResponse[]>();
    readonly defaultTargetVersion = input<number | null | undefined>(null);
    readonly status = input<LoadingStatus>('idle');

    readonly submit = output<PdMigrateSubmit>();
    readonly close = output<void>();

    protected readonly form = this.fb.nonNullable.group({
        targetVersion: [null as number | null, Validators.required],
        reason: ['', [Validators.required, Validators.minLength(15)]],
        confirm: [false, Validators.requiredTrue],
    });

    constructor() {
        effect(() => {
            const def = this.defaultTargetVersion();
            this.form.reset({
                targetVersion: def ?? null,
                reason: '',
                confirm: false,
            });
        });
    }

    protected onSubmit(): void {
        if (this.form.invalid) return;
        const raw = this.form.getRawValue();
        this.submit.emit({
            targetVersion: +raw.targetVersion!,
            reason: raw.reason,
        });
    }
}