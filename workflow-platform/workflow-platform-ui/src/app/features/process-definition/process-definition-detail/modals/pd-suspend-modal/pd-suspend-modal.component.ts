// features/process-definition/process-definition-detail/modals/pd-suspend-modal/pd-suspend-modal.component.ts
// -----------------------------------------------------------------------------
// Modal tạm ngưng process definition (US-005).
// Có checkbox tùy chọn suspend cả instances đang chạy → warning + tăng minLength.
// -----------------------------------------------------------------------------

import { ChangeDetectionStrategy, Component, computed, inject, output } from '@angular/core';
import { toSignal } from '@angular/core/rxjs-interop';
import { FormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { TranslatePipe } from '@ngx-translate/core';
import { PdModalShellComponent } from '../../../share/ui/pd-modal-shell/pd-modal-shell.component';
import { PdFormFieldComponent } from '../../../share/ui/pd-form-field/pd-form-field.component';

export interface PdSuspendSubmit {
    readonly reason: string;
    readonly suspendRunningInstances: boolean;
}

@Component({
    selector: 'pd-suspend-modal',
    standalone: true,
    imports: [
        ReactiveFormsModule,
        TranslatePipe,
        PdModalShellComponent,
        PdFormFieldComponent,
    ],
    templateUrl: './pd-suspend-modal.component.html',
    styleUrl: './pd-suspend-modal.component.scss',
    changeDetection: ChangeDetectionStrategy.OnPush,
})
export class PdSuspendModalComponent {
    private readonly fb = inject(FormBuilder);

    readonly submit = output<PdSuspendSubmit>();
    readonly close = output<void>();

    protected readonly form = this.fb.nonNullable.group({
        reason: ['', [Validators.required, Validators.minLength(10)]],
        suspendRunningInstances: [false],
    });

    /** Signal reactive theo `suspendRunningInstances` để hiện warning UI. */
    protected readonly suspendRunning = toSignal(
        this.form.controls.suspendRunningInstances.valueChanges,
        { initialValue: false }
    );

    protected onSubmit(): void {
        if (this.form.invalid) return;
        this.submit.emit(this.form.getRawValue());
    }
}