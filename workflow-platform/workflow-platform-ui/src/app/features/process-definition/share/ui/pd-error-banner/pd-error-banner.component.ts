// features/process-definition/share/ui/pd-error-banner/pd-error-banner.component.ts
import { ChangeDetectionStrategy, Component, computed, input } from '@angular/core';
import { TranslatePipe } from '@ngx-translate/core';

export interface PdErrorLike {
    readonly message?: string;
    readonly error?: {
        readonly message?: string;
        readonly code?: string;
    };
}

@Component({
    selector: 'pd-error-banner',
    standalone: true,
    imports: [TranslatePipe],
    templateUrl: './pd-error-banner.component.html',
    styleUrl: './pd-error-banner.component.scss',
    changeDetection: ChangeDetectionStrategy.OnPush,
})
export class PdErrorBannerComponent {
    readonly error = input<PdErrorLike | null | undefined>(undefined);
    readonly fallbackKey = input<string>('common.status.error');
    protected readonly displayMessage = computed(() => {
        const e = this.error();
        return e?.error?.message ?? e?.message ?? null;
    });
}