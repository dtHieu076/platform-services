// features/process-definition/share/ui/pd-team-select/pd-team-select.component.ts
// -----------------------------------------------------------------------------
// Dropdown chọn team từ SharedCacheService.
// Implement ControlValueAccessor để tương thích ReactiveForms + template-driven.
// Auto-load teams qua cache.ensureTeams() — container không cần lo.
// -----------------------------------------------------------------------------

import { ChangeDetectionStrategy, Component, OnInit, forwardRef, inject, input, signal } from '@angular/core';
import { ControlValueAccessor, FormsModule, NG_VALUE_ACCESSOR } from '@angular/forms';
import { TranslatePipe } from '@ngx-translate/core';
import { SharedCacheService } from '../../../../../core/cache/shared-cache.service';

@Component({
    selector: 'pd-team-select',
    standalone: true,
    imports: [FormsModule, TranslatePipe],
    templateUrl: './pd-team-select.component.html',
    styleUrl: './pd-team-select.component.scss',
    changeDetection: ChangeDetectionStrategy.OnPush,
    providers: [
        {
            provide: NG_VALUE_ACCESSOR,
            useExisting: forwardRef(() => PdTeamSelectComponent),
            multi: true,
        },
    ],
})
export class PdTeamSelectComponent implements ControlValueAccessor, OnInit {
    protected readonly cache = inject(SharedCacheService);

    /** Key i18n cho placeholder ("-- Chọn team --"). */
    readonly placeholderKey = input<string>('team.picker.placeholder');

    /** Có cho phép clear (option value="")? */
    readonly allowEmpty = input<boolean>(true);

    /** Disable khi container yêu cầu (VD: edit mode không cho đổi team). */
    readonly disabled = input<boolean>(false);

    /** Value hiện tại (team ID). */
    protected readonly value = signal<string>('');

    /** CVA callbacks — set khi Angular gọi registerOn*. */
    private onChange: (v: string) => void = () => { };
    private onTouched: () => void = () => { };

    ngOnInit(): void {
        // Trigger load teams nếu chưa cache — 1 lần duy nhất toàn app.
        this.cache.ensureTeams().subscribe();
    }

    /** Handler khi user chọn option. */
    protected onSelectChange(newValue: string): void {
        this.value.set(newValue);
        this.onChange(newValue);
        this.onTouched();
    }

    // ==================== ControlValueAccessor ====================

    writeValue(v: string | null): void {
        this.value.set(v ?? '');
    }

    registerOnChange(fn: (v: string) => void): void {
        this.onChange = fn;
    }

    registerOnTouched(fn: () => void): void {
        this.onTouched = fn;
    }

    setDisabledState(_isDisabled: boolean): void {
        // Signal disabled đã bind trong template — no-op, hoặc lưu thêm state nếu cần.
    }
}