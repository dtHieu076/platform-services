import { Injectable } from '@angular/core';

export type MorphTarget = HTMLElement | SVGElement;

@Injectable({ providedIn: 'root' })
export class SplashService {
  private targetLogo: MorphTarget | null = null;

  registerTargetLogo(el: MorphTarget | null): void {
    this.targetLogo = el;
  }

  getTargetLogo(): MorphTarget | null {
    return this.targetLogo;
  }
}