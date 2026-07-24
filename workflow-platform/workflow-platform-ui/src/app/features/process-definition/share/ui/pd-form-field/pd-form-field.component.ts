// features/process-definition/share/ui/pd-form-field/pd-form-field.component.ts
// -----------------------------------------------------------------------------
// Wrapper form field: label + required marker + control slot + hint + error.
// KHÔNG tự tạo <input> — nhận control qua <ng-content> để giữ full control
// cho container (ReactiveForms, template-driven, custom control tự do).
// -----------------------------------------------------------------------------

import { ChangeDetectionStrategy, Component, input, contentChild, computed, ElementRef, afterNextRender, signal } from '@angular/core';
import { TranslatePipe } from '@ngx-translate/core';
import { NgControl } from '@angular/forms';

@Component({
    selector: 'pd-form-field',
    standalone: true,
    imports: [TranslatePipe],
    templateUrl: './pd-form-field.component.html',
    styleUrl: './pd-form-field.component.scss',
    changeDetection: ChangeDetectionStrategy.OnPush,
})
export class PdFormFieldComponent {
    /** Key i18n hoặc text thuần cho label. */
    readonly labelKey = input.required<string>();

    /** Nếu true → dịch labelKey qua translate; false → hiển thị raw. */
    readonly translateLabel = input<boolean>(true);

    /** Đánh dấu required (hiển thị dấu * đỏ). */
    readonly required = input<boolean>(false);

    /** Key i18n cho hint text (chú thích dưới control). */
    readonly hintKey = input<string | undefined>(undefined);

    /** Layout: 'vertical' (mặc định) hay 'horizontal' (label bên trái). */
    readonly layout = input<'vertical' | 'horizontal'>('vertical');

    /**
     * Chiếm full width của grid parent (VD: form-grid 2 cột).
     * Thêm class utility `pd-form-field--full`.
     */
    readonly fullWidth = input<boolean>(false);

    /**
     * NgControl của control con (nếu có ReactiveForms).
     * Được auto-inject qua contentChild.
     * Dùng để hiển thị error state khi touched/invalid.
     */
    private readonly control = contentChild(NgControl);

    /** Trạng thái invalid + touched — để hiển thị border đỏ và error message. */
    protected readonly showError = computed(() => {
        const c = this.control();
        return !!c && !!c.invalid && (!!c.touched || !!c.dirty);
    });

    /** Key error đầu tiên (VD: 'required', 'minlength'). */
    protected readonly firstErrorKey = computed(() => {
        const c = this.control();
        if (!c?.errors) return null;
        return Object.keys(c.errors)[0] ?? null;
    });

    /** Params cho error (VD: minlength → { requiredLength: 10 }). */
    protected readonly errorParams = computed(() => {
        const c = this.control();
        if (!c?.errors) return {};
        const firstKey = Object.keys(c.errors)[0];
        return firstKey ? c.errors[firstKey] : {};
    });
}