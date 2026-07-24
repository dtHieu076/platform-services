// features/process-definition/process-definition-detail/modals/pd-unarchive-modal/pd-unarchive-modal.component.ts
// -----------------------------------------------------------------------------
// Modal khôi phục quy trình đã lưu trữ trong grace-period 30 ngày (US-E1-014).
// -----------------------------------------------------------------------------

import { ChangeDetectionStrategy, Component, computed, effect, inject, input, output } from '@angular/core';
import { FormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { TranslatePipe } from '@ngx-translate/core';
import { PdModalShellComponent } from '../../../share/ui/pd-modal-shell/pd-modal-shell.component';
import { PdFormFieldComponent } from '../../../share/ui/pd-form-field/pd-form-field.component';

export interface PdUnarchiveSubmit {
    readonly bpmnProcessId: string;
    readonly reason: string;
    readonly confirm: boolean;
}

@Component({
    selector: 'pd-unarchive-modal',
    standalone: true,
    imports: [
        ReactiveFormsModule,
        TranslatePipe,
        PdModalShellComponent,
        PdFormFieldComponent,
    ],
    templateUrl: './pd-unarchive-modal.component.html',
    styleUrl: './pd-unarchive-modal.component.scss',
    changeDetection: ChangeDetectionStrategy.OnPush,
})
export class PdUnarchiveModalComponent {
    private readonly fb = inject(FormBuilder);

    readonly bpmnProcessId = input.required<string>();

    readonly submit = output<PdUnarchiveSubmit>();
    readonly close = output<void>();

    protected readonly form = this.fb.nonNullable.group({
        bpmnProcessId: ['', Validators.required],
        reason: ['', [Validators.required, Validators.minLength(20)]],
        confirm: [false, Validators.requiredTrue],
    });

    protected readonly isBpmnMatched = computed(() => {
        return this.form.controls.bpmnProcessId.value === this.bpmnProcessId();
    });

    constructor() {
        effect(() => {
            this.bpmnProcessId();
            this.form.reset({ bpmnProcessId: '', reason: '', confirm: false });
        });
    }

    protected onSubmit(): void {
        if (this.form.invalid || !this.isBpmnMatched()) return;
        this.submit.emit(this.form.getRawValue());
    }
}