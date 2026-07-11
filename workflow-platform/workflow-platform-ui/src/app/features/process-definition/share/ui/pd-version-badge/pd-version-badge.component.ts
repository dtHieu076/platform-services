// features/process-definition/share/ui/pd-version-badge/pd-version-badge.component.ts
// -----------------------------------------------------------------------------
// Badge hiển thị số phiên bản dạng "v1", "v2"... với nền mono xám.
// Có tuỳ chọn nổi bật (variant primary) để đánh dấu version đang chọn.
// -----------------------------------------------------------------------------

import { ChangeDetectionStrategy, Component, input } from '@angular/core';

export type PdVersionBadgeVariant = 'default' | 'primary' | 'latest';

@Component({
    selector: 'pd-version-badge',
    standalone: true,
    templateUrl: './pd-version-badge.component.html',
    styleUrl: './pd-version-badge.component.scss',
    changeDetection: ChangeDetectionStrategy.OnPush,
})
export class PdVersionBadgeComponent {
    /** Số phiên bản (integer). */
    readonly version = input.required<number>();

    /**
     * default: nền xám (mặc định).
     * primary: viền primary color (đang chọn/highlight).
     * latest: nền xanh nhạt (đánh dấu bản mới nhất).
     */
    readonly variant = input<PdVersionBadgeVariant>('default');
}