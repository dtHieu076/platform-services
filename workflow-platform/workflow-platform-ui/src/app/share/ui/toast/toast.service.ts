import { Injectable, signal } from '@angular/core';

export type ToastType = 'success' | 'error' | 'info' | 'warning';

export interface Toast {
    id: string;
    type: ToastType;
    message: string;
}

@Injectable({ providedIn: 'root' })
export class ToastService {
    readonly toasts = signal<Toast[]>([]);

    private readonly DURATION: Record<ToastType, number> = {
        success: 4000,
        info: 4000,
        warning: 5000,
        error: 6000
    };

    show(message: string, type: ToastType = 'info'): void {
        const id = crypto.randomUUID();
        this.toasts.update(list => [...list, { id, type, message }]);
        setTimeout(() => this.dismiss(id), this.DURATION[type]);
    }

    success(message: string): void { this.show(message, 'success'); }
    error(message: string): void { this.show(message, 'error'); }
    info(message: string): void { this.show(message, 'info'); }
    warning(message: string): void { this.show(message, 'warning'); }

    dismiss(id: string): void {
        this.toasts.update(list => list.filter(t => t.id !== id));
    }
}