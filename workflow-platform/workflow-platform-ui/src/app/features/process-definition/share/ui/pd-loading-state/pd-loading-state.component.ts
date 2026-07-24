// features/process-definition/share/ui/pd-loading-state/pd-loading-state.component.ts
import { ChangeDetectionStrategy, Component, input } from '@angular/core';
import { TranslatePipe } from '@ngx-translate/core';

export type PdLoadingSize = 'sm' | 'md' | 'lg';

@Component({
    selector: 'pd-loading-state',
    standalone: true,
    imports: [TranslatePipe],
    templateUrl: './pd-loading-state.component.html',
    styleUrl: './pd-loading-state.component.scss',
    changeDetection: ChangeDetectionStrategy.OnPush,
})
export class PdLoadingStateComponent {
    readonly messageKey = input<string>('common.status.loading');
    readonly size = input<PdLoadingSize>('md');
    readonly block = input<boolean>(true);
}