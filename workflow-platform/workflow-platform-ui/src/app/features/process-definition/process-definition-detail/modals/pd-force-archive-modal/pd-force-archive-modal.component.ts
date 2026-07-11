// features/process-definition/process-definition-detail/modals/pd-force-archive-modal/pd-force-archive-modal.component.ts
// -----------------------------------------------------------------------------
// Modal cưỡng bức lưu trữ (BR-003 / US-007 Scenario 3).
// Yêu cầu gõ đúng BPMN Process ID + tick confirm + lý do >= 20 ký tự.
// -----------------------------------------------------------------------------

import { ChangeDetectionStrategy, Component, computed, effect, inject, input, output } from '@angular/core';
import { FormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { TranslatePipe } from '@ngx-translate/core';
import { PdModalShellComponent } from '../../../share/ui/pd-modal-shell/pd-modal-shell.component';
import { PdFormFieldComponent } from '../../../share/ui/pd-form-field/pd-form-field.component';

export interface PdForceArchiveSubmit {
    readonly bpmnProcessId: string;
    readonly reason: string;
}

@Component({
    selector: 'pd-force-archive-modal',
    standalone: true,
    imports: [
        ReactiveFormsModule,
        TranslatePipe,
        PdModalShellComponent,
        PdFormFieldComponent,
    ],
    templateUrl: './pd-force-archive-modal.component.html',
    styleUrl: './pd-force-archive-modal.component.scss',
    changeDetection: ChangeDetectionStrategy.OnPush,
})
export class PdForceArchiveModalComponent {
    private readonly fb = inject(FormBuilder);

    /** BPMN Process ID chính xác — user phải gõ lại đúng chuỗi này. */
    readonly bpmnProcessId = input.required<string>();

    readonly submit = output<PdForceArchiveSubmit>();
    readonly close = output<void>();

    protected readonly form = this.fb.nonNullable.group({
        bpmnProcessId: ['', Validators.required],
        reason: ['', [Validators.required, Validators.minLength(20)]],
        confirm: [false, Validators.requiredTrue],
    });

    /** True nếu user gõ đúng BPMN ID. */
    protected readonly isBpmnMatched = computed(() => {
        const typed = this.form.controls.bpmnProcessId.value;
        return typed === this.bpmnProcessId();
    });

    constructor() {
        // Reset form khi bpmnProcessId thay đổi (mở modal mới)
        effect(() => {
            this.bpmnProcessId(); // subscribe
            this.form.reset({ bpmnProcessId: '', reason: '', confirm: false });
        });
    }

    protected onSubmit(): void {
        if (this.form.invalid || !this.isBpmnMatched()) return;
        const raw = this.form.getRawValue();
        this.submit.emit({ bpmnProcessId: raw.bpmnProcessId, reason: raw.reason });
    }
}