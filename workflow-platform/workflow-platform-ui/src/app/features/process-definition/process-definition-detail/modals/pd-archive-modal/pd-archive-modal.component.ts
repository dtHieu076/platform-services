// features/process-definition/process-definition-detail/modals/pd-archive-modal/pd-archive-modal.component.ts
// -----------------------------------------------------------------------------
// Modal lưu trữ thường (US-007 Scenario 1).
// Dùng khi process không còn instance đang chạy.
// -----------------------------------------------------------------------------

import { ChangeDetectionStrategy, Component, inject, input, output } from '@angular/core';
import { FormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { TranslatePipe } from '@ngx-translate/core';
import { PdModalShellComponent } from '../../../share/ui/pd-modal-shell/pd-modal-shell.component';
import { PdFormFieldComponent } from '../../../share/ui/pd-form-field/pd-form-field.component';

export interface PdArchiveSubmit {
    readonly reason: string;
}

@Component({
    selector: 'pd-archive-modal',
    standalone: true,
    imports: [
        ReactiveFormsModule,
        TranslatePipe,
        PdModalShellComponent,
        PdFormFieldComponent,
    ],
    templateUrl: './pd-archive-modal.component.html',
    styleUrl: './pd-archive-modal.component.scss',
    changeDetection: ChangeDetectionStrategy.OnPush,
})
export class PdArchiveModalComponent {
    private readonly fb = inject(FormBuilder);

    /** Trạng thái loading action từ container. */
    readonly loading = input<boolean>(false);

    readonly submit = output<PdArchiveSubmit>();
    readonly close = output<void>();

    protected readonly form = this.fb.nonNullable.group({
        reason: [
            '',
            [Validators.required, Validators.minLength(10), Validators.maxLength(500)],
        ],
    });

    protected onSubmit(): void {
        if (this.form.invalid) return;
        this.submit.emit(this.form.getRawValue());
    }
}