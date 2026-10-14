import { ChangeDetectionStrategy, Component, inject, input, output } from '@angular/core';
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
  readonly confirm = output<string>();

  protected readonly form = this.fb.nonNullable.group({
    reason: ['', [Validators.maxLength(500)]],
    acknowledged: [false, Validators.requiredTrue],
  });

  protected onSubmit(): void {
    if (this.form.invalid) return;
    this.confirm.emit(this.form.getRawValue().reason);
  }

  protected onCancel(): void {
    this.close.emit();
  }
}
