// features/process-definition/share/ui/pd-status-badge/pd-status-badge.component.ts
// -----------------------------------------------------------------------------
// Badge hiển thị trạng thái process: active | suspended | archived.
// Icon + label được i18n hoá từ processDefinition.status.*.
// -----------------------------------------------------------------------------

import { ChangeDetectionStrategy, Component, input } from '@angular/core';
import { TranslatePipe } from '@ngx-translate/core';
import { ProcessDefinitionStatus } from '../../../models/processDefinitionStatus';

@Component({
    selector: 'pd-status-badge',
    standalone: true,
    imports: [TranslatePipe],
    templateUrl: './pd-status-badge.component.html',
    styleUrl: './pd-status-badge.component.scss',
    changeDetection: ChangeDetectionStrategy.OnPush,
})
export class PdStatusBadgeComponent {
    /** Giá trị status. Bắt buộc truyền để đảm bảo type-safety. */
    readonly status = input.required<ProcessDefinitionStatus>();

    /**
     * Nếu true → hiển thị full label từ i18n (có emoji icon + text).
     * Nếu false → chỉ hiển thị dot icon (compact, dùng trong bảng dày).
     */
    readonly showLabel = input<boolean>(true);
}