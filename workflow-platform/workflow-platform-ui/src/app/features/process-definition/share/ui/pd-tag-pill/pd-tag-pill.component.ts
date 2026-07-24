// features/process-definition/share/ui/pd-tag-pill/pd-tag-pill.component.ts
// -----------------------------------------------------------------------------
// Pill togglable dùng cho filter (VD: filter list theo tag).
// Two-way binding qua model() để state active tự sync với container.
// -----------------------------------------------------------------------------

import { ChangeDetectionStrategy, Component, input, model } from '@angular/core';

@Component({
    selector: 'pd-tag-pill',
    standalone: true,
    templateUrl: './pd-tag-pill.component.html',
    styleUrl: './pd-tag-pill.component.scss',
    changeDetection: ChangeDetectionStrategy.OnPush,
})
export class PdTagPillComponent {
    /** Nhãn hiển thị. */
    readonly label = input.required<string>();

    /**
     * Trạng thái active (two-way).
     * Container có thể:
     *   - Read-only: [active]="isSelected"
     *   - Two-way:   [(active)]="isSelected"
     *   - Event:     (activeChange)="onToggle($event)"
     */
    readonly active = model<boolean>(false);

    /** Nếu true → không thể toggle. */
    readonly disabled = input<boolean>(false);

    protected onToggle(): void {
        if (this.disabled()) return;
        this.active.update(v => !v);
    }
}