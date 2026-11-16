import { ChangeDetectionStrategy, Component, computed, input, output, signal } from '@angular/core';
import { copyText } from '../outboundwebhook.util';

@Component({
  selector: 'app-outboundwebhook-secretdialog',
  standalone: true,
  templateUrl: './secretdialog.component.html',
  styleUrl: './secretdialog.component.scss',
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class SecretDialogComponent {
  readonly secret = input.required<string>();
  readonly title = input('Khóa xác thực đã được tạo');
  readonly description = input(
    'Khóa này chỉ được hiển thị một lần. Hãy lưu khóa vào hệ thống nhận trước khi đóng cửa sổ.',
  );
  readonly close = output<void>();
  readonly confirmed = output<void>();
  readonly copied = signal(false);
  readonly copyFailed = signal(false);
  readonly saved = signal(false);
  readonly canConfirm = computed(() => this.saved());

  async copy(): Promise<void> {
    this.copyFailed.set(false);
    try {
      await copyText(this.secret());
      this.copied.set(true);
      setTimeout(() => this.copied.set(false), 2000);
    } catch {
      this.copied.set(false);
      this.copyFailed.set(true);
    }
  }

  setSaved(event: Event): void {
    this.saved.set((event.target as HTMLInputElement).checked);
  }

  confirm(): void {
    if (this.canConfirm()) this.confirmed.emit();
  }
}
