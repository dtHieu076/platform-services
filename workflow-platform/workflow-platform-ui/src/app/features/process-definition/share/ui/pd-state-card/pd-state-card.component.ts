// features/process-definition/share/ui/pd-state-card/pd-state-card.component.ts
// -----------------------------------------------------------------------------
// Card feedback ngang: icon variant (spinner/check/error) + title + desc + slot chi tiết.
// Phân biệt PdErrorBanner (compact, inline) vs PdStateCard (nổi bật, block full width).
// -----------------------------------------------------------------------------

import { ChangeDetectionStrategy, Component, input } from '@angular/core';
import { TranslatePipe } from '@ngx-translate/core';

export type PdStateCardVariant = 'loading' | 'success' | 'failed' | 'info' | 'warning';

@Component({
    selector: 'pd-state-card',
    standalone: true,
    imports: [TranslatePipe],
    templateUrl: './pd-state-card.component.html',
    styleUrl: './pd-state-card.component.scss',
    changeDetection: ChangeDetectionStrategy.OnPush,
})
export class PdStateCardComponent {
    /** Loại state — quyết định màu nền, viền, icon. */
    readonly variant = input.required<PdStateCardVariant>();

    /** Key i18n hoặc text thuần cho tiêu đề card. */
    readonly title = input.required<string>();

    /** Key i18n hoặc text thuần cho mô tả phụ. Không truyền → ẩn. */
    readonly description = input<string | undefined>(undefined);

    /** Nếu true → title/description dịch qua translate pipe. */
    readonly translateKeys = input<boolean>(true);
}