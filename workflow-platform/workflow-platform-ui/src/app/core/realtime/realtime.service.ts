import { Injectable, inject, signal, OnDestroy } from '@angular/core';
import { Subject, timer, Subscription } from 'rxjs';
import { filter, takeUntil } from 'rxjs/operators';
import { UserSessionService } from '../auth/user-session.service';
import { EnvContextService } from '../context/env-context.service';

export interface RealtimeEvent {
  type: 'event';
  topic: string;
  payload: Record<string, unknown>;
  occurredAt: string;
}

const RECONNECT_BASE_MS = 1_000;
const RECONNECT_MAX_MS = 30_000;
const PING_INTERVAL_MS = 25_000;

@Injectable({ providedIn: 'root' })
export class RealtimeService implements OnDestroy {

  private readonly session = inject(UserSessionService);
  private readonly env = inject(EnvContextService);

  private ws: WebSocket | null = null;
  private reconnectDelay = RECONNECT_BASE_MS;
  private pingSub?: Subscription;
  private readonly destroy$ = new Subject<void>();

  /** Trạng thái kết nối WS (khác với trạng thái nghiệp vụ của worker). */
  readonly connected = signal(false);

  /** Topic đã subscribe thành công. */
  private readonly subscribedTopics = signal<Set<string>>(new Set());

  /** Stream tất cả event nhận được. */
  private readonly events$ = new Subject<RealtimeEvent>();

  /** Topic đang chờ subscribe (retry sau reconnect). */
  private readonly pendingSubscribe = new Set<string>();

  // ============================================================
  // PUBLIC API
  // ============================================================

  connect(): void {
    console.log('[WS] connect() called');

    if (this.ws && (this.ws.readyState === WebSocket.OPEN || this.ws.readyState === WebSocket.CONNECTING)) {
      console.log('[WS] already open/connecting');
      return;
    }

    const token = this.session.readAccessToken();
    console.log('[WS] token present?', !!token);
    if (!token) return;

    const protocol = location.protocol === 'https:' ? 'wss' : 'ws';
    const url =
      `${protocol}://${location.host}/api/v1/ui/ws` +
      `?access_token=${encodeURIComponent(token)}` +
      `&environment=${encodeURIComponent(this.env.current())}`;
    console.log('[WS] connecting to', url.replace(token, '***'));

    this.ws = new WebSocket(url);
    this.ws.onopen = () => {
      console.log('[WS] OPEN');
      this.handleOpen();
    };
    this.ws.onmessage = (ev) => this.handleMessage(ev);
    this.ws.onclose = (ev) => {
      console.log('[WS] CLOSE', ev.code, ev.reason);
      this.handleClose();
    };
    this.ws.onerror = (ev) => console.log('[WS] ERROR', ev);
  }

  disconnect(): void {
    this.pingSub?.unsubscribe();
    this.pingSub = undefined;
    this.ws?.close(1000, 'client-disconnect');
    this.ws = null;
    this.connected.set(false);
  }

  /** Subscribe 1 topic — idempotent. */
  subscribe(topic: string): void {
    if (this.subscribedTopics().has(topic)) return;
    this.pendingSubscribe.add(topic);
    this.sendSubscribe([topic]);
  }

  /** Event stream đã filter theo topic. Caller tự unsubscribe qua takeUntil. */
  on<T = Record<string, unknown>>(topic: string) {
    return this.events$.pipe(
      filter((e) => e.topic === topic),
      takeUntil(this.destroy$),
    ) as unknown as import('rxjs').Observable<RealtimeEvent & { payload: T }>;
  }

  // ============================================================
  // INTERNALS
  // ============================================================

  private handleOpen(): void {
    this.connected.set(true);
    this.reconnectDelay = RECONNECT_BASE_MS;

    // Re-subscribe mọi topic đang chờ (sau reconnect)
    if (this.pendingSubscribe.size > 0) {
      this.sendSubscribe([...this.pendingSubscribe]);
    }

    this.pingSub = timer(PING_INTERVAL_MS, PING_INTERVAL_MS).subscribe(() => {
      this.ws?.send(JSON.stringify({ type: 'ping' }));
    });
  }

  private handleMessage(ev: MessageEvent): void {
    let msg: any;
    try {
      msg = JSON.parse(ev.data);
    } catch {
      return;
    }

    if (msg.type === 'subscribed') {
      const next = new Set(this.subscribedTopics());
      (msg.topics as string[]).forEach((t) => next.add(t));
      this.subscribedTopics.set(next);
      return;
    }
    if (msg.type === 'pong') return;

    if (msg.type === 'event') {
      this.events$.next(msg as RealtimeEvent);
    }
  }

  private handleClose(): void {
    this.connected.set(false);
    this.pingSub?.unsubscribe();
    this.pingSub = undefined;
    this.ws = null;

    // Reconnect với exponential backoff
    const delay = this.reconnectDelay;
    this.reconnectDelay = Math.min(this.reconnectDelay * 2, RECONNECT_MAX_MS);
    setTimeout(() => this.connect(), delay);
  }

  private sendSubscribe(topics: string[]): void {
    if (!this.ws || this.ws.readyState !== WebSocket.OPEN) {
      return;
    }

    if (topics.length === 0) {
      return;
    }

    this.ws.send(
      JSON.stringify({
        type: 'subscribe',
        topics,
      }),
    );
  }

  ngOnDestroy(): void {
    this.destroy$.next();
    this.destroy$.complete();
    this.disconnect();
  }
}
