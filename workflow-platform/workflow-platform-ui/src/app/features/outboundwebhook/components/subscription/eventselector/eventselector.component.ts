import { ChangeDetectionStrategy, Component, computed, input, output, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { JsonPipe } from '@angular/common';
import { OutboundWebhookEventType } from '../../../models/outboundwebhook.model';
@Component({
  selector: 'app-outboundwebhook-eventselector',
  standalone: true,
  imports: [FormsModule, JsonPipe],
  templateUrl: './eventselector.component.html',
  styleUrl: './eventselector.component.scss',
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class EventSelectorComponent {
  readonly eventTypes = input<OutboundWebhookEventType[]>([]);
  readonly selected = input<string[]>([]);
  readonly disabled = input(false);
  readonly selectionChange = output<string[]>();
  readonly search = signal('');
  readonly category = signal('ALL');
  readonly categories = computed(() => ['ALL', ...new Set(this.eventTypes().map((i) => i.category))]);
  readonly previewingEvent = signal<OutboundWebhookEventType | null>(null);
  readonly copied = signal(false);
  openPreview(item: OutboundWebhookEventType, e: MouseEvent): void {
    e.stopPropagation(); 
    this.previewingEvent.set(item);
  }
  closePreview(): void {
    this.previewingEvent.set(null);
    this.copied.set(false);
  }
  async copySampleJson(): Promise<void> {
    const payload = this.previewingEvent()?.samplePayload;
    if (payload) {
      await navigator.clipboard.writeText(JSON.stringify(payload, null, 2));
      this.copied.set(true);
      setTimeout(() => this.copied.set(false), 2000);
    }
  }
  // --- Nhận diện sự kiện lưu lượng cao (High Frequency) ---
  isHighVolume(code: string): boolean {
    const highVolumeKeywords = ['variable', 'activity', 'transition', 'step', 'timer'];
    return highVolumeKeywords.some((kw) => code.toLowerCase().includes(kw));
  }
  // --- Mẫu chọn nhanh (Quick Presets) cho Production ---
  applyPreset(presetKey: 'process' | 'task' | 'incident'): void {
    let matchedCodes: string[] = [];
    if (presetKey === 'process') {
      matchedCodes = this.eventTypes()
        .filter((e) => e.category?.toLowerCase().includes('process') || e.code.includes('process'))
        .map((e) => e.code);
    } else if (presetKey === 'task') {
      matchedCodes = this.eventTypes()
        .filter((e) => e.category?.toLowerCase().includes('task') || e.code.includes('task'))
        .map((e) => e.code);
    } else if (presetKey === 'incident') {
      matchedCodes = this.eventTypes()
        .filter((e) => e.category?.toLowerCase().includes('incident') || e.code.includes('incident'))
        .map((e) => e.code);
    }
    if (matchedCodes.length) {
      const merged = [...new Set([...this.selected(), ...matchedCodes])];
      this.selectionChange.emit(merged);
    }
  }
  readonly filtered = computed(() => {
    const text = this.search().trim().toLowerCase();
    return this.eventTypes().filter(
      (i) =>
        (this.category() === 'ALL' || i.category === this.category()) &&
        (!text || i.name.toLowerCase().includes(text) || i.code.toLowerCase().includes(text)),
    );
  });
  isSelected(code: string): boolean {
    return this.selected().includes(code);
  }
  toggle(code: string): void {
    if (this.disabled()) return;
    this.selectionChange.emit(
      this.isSelected(code) ? this.selected().filter((v) => v !== code) : [...this.selected(), code],
    );
  }
}
