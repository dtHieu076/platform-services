// features/process-definition/share/ui/pd-tag-badge/pd-tag-badge.component.ts
// -----------------------------------------------------------------------------
// Tag read-only để hiển thị nhãn (VD: metadata tags của process).
// KHÔNG có state active/interaction — dùng PdTagPill cho case đó.
// -----------------------------------------------------------------------------

import { ChangeDetectionStrategy, Component, input } from '@angular/core';

@Component({
    selector: 'pd-tag-badge',
    standalone: true,
    templateUrl: './pd-tag-badge.component.html',
    styleUrl: './pd-tag-badge.component.scss',
    changeDetection: ChangeDetectionStrategy.OnPush,
})
export class PdTagBadgeComponent {
    /** Nội dung tag (text thuần, không dịch qua translate). */
    readonly label = input.required<string>();
}