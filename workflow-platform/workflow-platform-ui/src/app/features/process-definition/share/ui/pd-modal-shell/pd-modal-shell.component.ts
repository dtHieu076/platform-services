// features/process-definition/share/ui/pd-modal-shell/pd-modal-shell.component.ts
// -----------------------------------------------------------------------------
// Wrapper chung cho tất cả modal Detail:
//   - Overlay + click outside → close
//   - Header (title + close button)
//   - Focus trap qua CDK A11y
//   - ESC key → close
//   - Body scroll khi content dài
// Không tự quản state open/close — container dùng @if bên ngoài.
// -----------------------------------------------------------------------------

import { ChangeDetectionStrategy, Component, HostListener, input, output } from '@angular/core';
import { A11yModule } from '@angular/cdk/a11y';
import { TranslatePipe } from '@ngx-translate/core';

export type PdModalSize = 'sm' | 'md' | 'lg' | 'xl';

@Component({
    selector: 'pd-modal-shell',
    standalone: true,
    imports: [A11yModule, TranslatePipe],
    templateUrl: './pd-modal-shell.component.html',
    styleUrl: './pd-modal-shell.component.scss',
    changeDetection: ChangeDetectionStrategy.OnPush,
})
export class PdModalShellComponent {
    /** Key i18n hoặc text thuần cho tiêu đề modal. */
    readonly title = input.required<string>();

    /** Nếu true → title dịch qua translate. */
    readonly translateTitle = input<boolean>(true);

    /**
     * Kích thước modal:
     * - sm (400px): confirm đơn giản
     * - md (560px): mặc định, form thông thường
     * - lg (720px): form phức tạp (Diff, Migrate)
     * - xl (90vw): full-screen (BPMN viewer)
     */
    readonly size = input<PdModalSize>('md');

    /** Nếu true → title có màu đỏ (dùng cho force/danger action). */
    readonly danger = input<boolean>(false);

    /** Emit khi user muốn đóng modal (click overlay, click X, ESC). */
    readonly close = output<void>();

    /** Đóng khi ESC — chỉ khi shell được focus/mount. */
    @HostListener('document:keydown.escape')
    protected onEscape(): void {
        this.close.emit();
    }

    protected onOverlayClick(): void {
        this.close.emit();
    }

    protected onContentClick(event: MouseEvent): void {
        event.stopPropagation();
    }
}