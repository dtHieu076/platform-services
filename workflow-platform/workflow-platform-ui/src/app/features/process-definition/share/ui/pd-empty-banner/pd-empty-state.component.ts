// features/process-definition/share/ui/pd-empty-state/pd-empty-state.component.ts
// -----------------------------------------------------------------------------
// Trạng thái danh sách rỗng: icon minh họa + title + message + CTA slot.
// Có 3 variant icon dựng sẵn (box/list/document), hoặc slot custom SVG.
// -----------------------------------------------------------------------------

import { ChangeDetectionStrategy, Component, input } from '@angular/core';
import { TranslatePipe } from '@ngx-translate/core';

export type PdEmptyIcon = 'box' | 'list' | 'document' | 'none';

@Component({
    selector: 'pd-empty-state',
    standalone: true,
    imports: [TranslatePipe],
    templateUrl: './pd-empty-state.component.html',
    styleUrl: './pd-empty-state.component.scss',
    changeDetection: ChangeDetectionStrategy.OnPush,
})
export class PdEmptyStateComponent {
    readonly titleKey = input<string>('common.emptyState.defaultTitle');
    readonly messageKey = input<string>('common.emptyState.defaultMessage');
    readonly icon = input<PdEmptyIcon>('box');
    readonly compact = input<boolean>(false);
}