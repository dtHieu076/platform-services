// features/process-definition/process-definition-detail/modals/pd-diff-modal/pd-diff-modal.component.ts
// -----------------------------------------------------------------------------
// Modal so sánh 2 phiên bản BPMN. Nhận danh sách version + kết quả diff từ container.
// -----------------------------------------------------------------------------

import { ChangeDetectionStrategy, Component, inject, input, output } from '@angular/core';
import { FormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { TranslatePipe } from '@ngx-translate/core';
import { PdModalShellComponent } from '../../../share/ui/pd-modal-shell/pd-modal-shell.component';
import { PdLoadingStateComponent } from '../../../share/ui/pd-loading-state/pd-loading-state.component';
import { ProcessDefinitionVersionResponse, VersionDiffResponse } from '../../../../../core/api';

export interface PdDiffSubmit {
    readonly fromVersion: number;
    readonly toVersion: number;
}

type LoadingStatus = 'idle' | 'loading' | 'succeeded' | 'failed';

@Component({
    selector: 'pd-diff-modal',
    standalone: true,
    imports: [
        ReactiveFormsModule,
        TranslatePipe,
        PdModalShellComponent,
        PdLoadingStateComponent,
    ],
    templateUrl: './pd-diff-modal.component.html',
    styleUrl: './pd-diff-modal.component.scss',
    changeDetection: ChangeDetectionStrategy.OnPush,
})
export class PdDiffModalComponent {
    private readonly fb = inject(FormBuilder);

    readonly versions = input.required<readonly ProcessDefinitionVersionResponse[]>();
    readonly result = input<VersionDiffResponse | null | undefined>(null);
    readonly status = input<LoadingStatus>('idle');

    readonly compare = output<PdDiffSubmit>();
    readonly close = output<void>();

    protected readonly form = this.fb.group({
        fromVersion: [null as number | null, Validators.required],
        toVersion: [null as number | null, Validators.required],
    });

    protected onSubmit(): void {
        if (this.form.invalid) return;
        const { fromVersion, toVersion } = this.form.getRawValue();
        this.compare.emit({ fromVersion: +fromVersion!, toVersion: +toVersion! });
    }

    protected hasAnyDiff(diff: VersionDiffResponse): boolean {
        return !!(
            diff.addedElements?.length ||
            diff.removedElements?.length ||
            diff.modifiedElements?.length
        );
    }
}