import { Injectable, signal } from '@angular/core';

/**
 * Cầu nối 2 chiều giữa Timeline và Diagram.
 * Component detail subscribe để chuyển tab + highlight element.
 */
@Injectable({ providedIn: 'root' })
export class LinkToDiagramService {
  private readonly _pending = signal<number | null>(null);

  readonly pending = this._pending.asReadonly();

  requestHighlight(elementInstanceKey: number): void {
    this._pending.set(elementInstanceKey);
  }

  consume(): number | null {
    const value = this._pending();
    if (value !== null) this._pending.set(null);
    return value;
  }
}
