import { Injectable, signal } from '@angular/core';

export type MorphTarget = HTMLElement | SVGElement;

@Injectable({ providedIn: 'root' })
export class SplashService {
  private targetLogo: MorphTarget | null = null;

  /** true khi điều hướng đầu tiên (kể cả refresh lỗi/timeout) đã kết thúc. */
  readonly appReady = signal(false);

  markReady(): void {
    this.appReady.set(true);
  }

  registerTargetLogo(el: MorphTarget | null): void {
    this.targetLogo = el;
  }

  getTargetLogo(): MorphTarget | null {
    return this.targetLogo;
  }
}
