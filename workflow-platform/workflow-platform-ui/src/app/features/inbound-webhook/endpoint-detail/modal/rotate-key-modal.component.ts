import { ChangeDetectionStrategy, Component, inject, input, output, signal } from '@angular/core';
import { CommonModule } from '@angular/common';
import { FormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';

@Component({
  selector: 'app-rotate-key-modal',
  standalone: true,
  imports: [CommonModule, ReactiveFormsModule],
  templateUrl: './rotate-key-modal.component.html',
  styleUrl: './rotate-key-modal.component.scss',
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class RotateKeyModalComponent {
  private readonly fb = inject(FormBuilder);

  readonly loading = input<boolean>(false);
  readonly close = output<void>();
  readonly confirm = output<{ newChecksumKey: string; reason: string }>();

  protected readonly form = this.fb.nonNullable.group({
    newChecksumKey: ['', [Validators.required, Validators.minLength(8), Validators.maxLength(500)]],
    reason: ['', [Validators.maxLength(500)]],
    acknowledged: [false, Validators.requiredTrue],
  });

  protected readonly showNewKey = signal(false);
  protected toggleNewKeyVisibility(): void {
    this.showNewKey.update((v) => !v);
  }

  protected onSubmit(): void {
    if (this.form.invalid) return;
    const value = this.form.getRawValue();
    this.confirm.emit({
      newChecksumKey: value.newChecksumKey.trim(),
      reason: value.reason,
    });
  }

  protected onCancel(): void {
    this.close.emit();
  }
}
