// features/process-definition/process-definition-detail/modals/pd-metadata-modal/pd-metadata-modal.component.ts
// -----------------------------------------------------------------------------
// Modal chỉnh mô tả + tags của process definition.
// Presenter component: nhận initial data qua input, emit save.
// -----------------------------------------------------------------------------

import { ChangeDetectionStrategy, Component, effect, inject, input, output } from '@angular/core';
import { FormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { TranslatePipe } from '@ngx-translate/core';
import { PdModalShellComponent } from '../../../share/ui/pd-modal-shell/pd-modal-shell.component';
import { PdFormFieldComponent } from '../../../share/ui/pd-form-field/pd-form-field.component';

export interface PdMetadataInitial {
    readonly description?: string;
    readonly tags?: readonly string[];
}

export interface PdMetadataSubmit {
    readonly description: string;
    readonly tags: readonly string[];
}

@Component({
    selector: 'pd-metadata-modal',
    standalone: true,
    imports: [
        ReactiveFormsModule,
        TranslatePipe,
        PdModalShellComponent,
        PdFormFieldComponent,
    ],
    templateUrl: './pd-metadata-modal.component.html',
    styleUrl: './pd-metadata-modal.component.scss',
    changeDetection: ChangeDetectionStrategy.OnPush,
})
export class PdMetadataModalComponent {
    private readonly fb = inject(FormBuilder);

    readonly initial = input<PdMetadataInitial | null>(null);

    readonly save = output<PdMetadataSubmit>();
    readonly close = output<void>();

    protected readonly form = this.fb.nonNullable.group({
        description: [''],
        tags: [''],
    });

    constructor() {
        // Auto sync form khi initial thay đổi.
        effect(() => {
            const init = this.initial();
            if (init) {
                this.form.patchValue(
                    {
                        description: init.description ?? '',
                        tags: (init.tags ?? []).join(', '),
                    },
                    { emitEvent: false }
                );
            }
        });
    }

    protected onSubmit(): void {
        if (this.form.invalid) return;
        const raw = this.form.getRawValue();
        const tags = raw.tags
            .split(',')
            .map(t => t.trim())
            .filter(Boolean);
        this.save.emit({ description: raw.description, tags });
    }
}