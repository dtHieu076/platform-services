import { Component, ElementRef, OnDestroy, afterNextRender, inject, output, viewChild } from '@angular/core';
import { NavigationEnd, Router } from '@angular/router';
import { ApplicationRef } from '@angular/core';
import { Subject, catchError, filter, forkJoin, of, take, takeUntil, timeout } from 'rxjs';
import { SplashService, MorphTarget } from './splash.service';

const MIN_DURATION_MS = 2_500;

@Component({
  selector: 'app-splash-screen',
  standalone: true,
  templateUrl: './splash-screen.component.html',
  styleUrl: './splash-screen.component.scss',
})
export class SplashScreenComponent implements OnDestroy {
  readonly complete = output<void>();

  private readonly canvasRef = viewChild.required<ElementRef<HTMLCanvasElement>>('canvas');
  private readonly dotRef = viewChild.required<ElementRef<SVGCircleElement>>('hubdot');
  private readonly logoRef = viewChild.required<ElementRef<SVGSVGElement>>('logosvg');
  private readonly logoWrapRef = viewChild.required<ElementRef<HTMLDivElement>>('logoWrap');
  private readonly loaderRef = viewChild.required<ElementRef<HTMLDivElement>>('loader');
  private readonly pctRef = viewChild.required<ElementRef<HTMLSpanElement>>('pct');
  private readonly statRef = viewChild.required<ElementRef<HTMLSpanElement>>('stat');
  private readonly containerRef = viewChild.required<ElementRef<HTMLDivElement>>('container');
  private readonly backdropRef = viewChild.required<ElementRef<HTMLDivElement>>('backdrop');
  private readonly irisRef = viewChild.required<ElementRef<HTMLDivElement>>('iris');

  private readonly router = inject(Router);
  private readonly appRef = inject(ApplicationRef);
  private readonly splashService = inject(SplashService);

  private readonly startTime = performance.now();
  private appReadyAt: number | null = null;
  private currentProgress = 0;
  private rafId = 0;
  private finished = false;
  private revealing = false;
  private resizeTimer: number | null = null;
  private readonly reduce = window.matchMedia('(prefers-reduced-motion: reduce)').matches;
  private readonly destroy$ = new Subject<void>();

  private ctx!: CanvasRenderingContext2D;
  private W = 0;
  private H = 0;
  private dpr = 1;
  private L = 120;
  private nodes: Array<{ x: number; y: number; vx: number; vy: number; r: number; ph: number }> = [];
  private hubNodes: typeof this.nodes = [];
  private colorStroke = '#1e293b';
  private colorAccent = '#f97316';

  constructor() {
    afterNextRender(() => this.bootstrap());
  }

  ngOnDestroy(): void {
    cancelAnimationFrame(this.rafId);
    if (this.resizeTimer !== null) window.clearTimeout(this.resizeTimer);
    window.removeEventListener('resize', this.handleResize);
    document.documentElement.classList.remove('splashing');
    this.destroy$.next();
    this.destroy$.complete();
  }

  // ============================================================
  // Bootstrap
  // ============================================================
  private bootstrap(): void {
    this.readColors();
    this.initCanvas();
    window.addEventListener('resize', this.handleResize);
    this.waitForAppReady();
    this.startAnimationLoop();
  }

  private readColors(): void {
    const rootStyle = getComputedStyle(document.documentElement);
    this.colorStroke = rootStyle.getPropertyValue('--stroke').trim() || '#1e293b';
    this.colorAccent = rootStyle.getPropertyValue('--accent').trim() || '#f97316';
  }

  private waitForAppReady(): void {
    // 1. Chờ Router điều hướng xong (tức là chờ authGuard gọi API xong)
    const navDone$ = this.router.events.pipe(
      filter((e): e is NavigationEnd => e instanceof NavigationEnd),
      take(1),
      catchError(() => of(null)),
    );

    // 2. Chờ App ổn định (Angular render xong)
    const stable$ = this.appRef.isStable.pipe(
      filter((stable) => stable),
      take(1),
      catchError(() => of(true)),
    );

    forkJoin([navDone$, stable$])
      .pipe(takeUntil(this.destroy$))
      .subscribe(() => {
        if (this.appReadyAt === null) this.appReadyAt = performance.now();
      });
  }

  // ============================================================
  // Animation loop
  // ============================================================
  private startAnimationLoop(): void {
    const loop = (now: number) => {
      if (this.finished) return;
      this.updateProgress(now);
      this.draw(now - this.startTime);
      if (!this.revealing && this.shouldReveal(now)) this.reveal();
      this.rafId = requestAnimationFrame(loop);
    };
    this.rafId = requestAnimationFrame(loop);
  }

  private shouldReveal(now: number): boolean {
    return now - this.startTime >= MIN_DURATION_MS && this.appReadyAt !== null && this.currentProgress >= 0.995;
  }

  private updateProgress(now: number): void {
    let target: number;
    if (this.appReadyAt === null) {
      const elapsed = now - this.startTime;
      const ratio = Math.min(1, elapsed / MIN_DURATION_MS);
      const eased = ratio < 0.5 ? 2 * ratio * ratio : 1 - Math.pow(-2 * ratio + 2, 2) / 2;
      target = Math.min(0.9, eased * 0.9);
    } else {
      const readyElapsed = now - this.appReadyAt;
      const extra = Math.min(1, readyElapsed / 400);
      target = 0.9 + extra * 0.1;
    }
    this.currentProgress += (target - this.currentProgress) * 0.12;
    if (this.currentProgress > 0.999 && this.appReadyAt !== null) this.currentProgress = 1;
    this.paintProgress();
  }

  private paintProgress(): void {
    const loader = this.loaderRef().nativeElement;
    loader.style.setProperty('--p', this.currentProgress.toFixed(4));
    const pct = Math.round(this.currentProgress * 100);
    this.pctRef().nativeElement.textContent = `${pct}%`;
    loader.setAttribute('aria-valuenow', String(pct));
    const status = this.getStatusText();
    const statEl = this.statRef().nativeElement;
    if (statEl.textContent !== status) statEl.textContent = status;
  }

  private getStatusText(): string {
    const p = this.currentProgress;
    const elapsed = performance.now() - this.startTime;
    if (p < 0.25) return 'Khởi tạo hệ thống';
    if (p < 0.55) return 'Kết nối các dịch vụ';
    if (p < 0.9) return 'Nạp giao diện';
    if (this.appReadyAt === null && elapsed >= MIN_DURATION_MS) return 'Đang chờ ứng dụng…';
    if (p < 0.995) return 'Hoàn tất';
    return 'Sẵn sàng';
  }

  // ============================================================
  // Canvas
  // ============================================================
  private initCanvas(): void {
    const canvas = this.canvasRef().nativeElement;
    const ctx = canvas.getContext('2d');
    if (!ctx) return;
    this.ctx = ctx;
    this.build();
  }

  private build(): void {
    const canvas = this.canvasRef().nativeElement;
    const logo = this.logoRef().nativeElement;
    this.W = window.innerWidth;
    this.H = window.innerHeight;
    this.dpr = Math.min(window.devicePixelRatio || 1, 2);
    canvas.width = Math.round(this.W * this.dpr);
    canvas.height = Math.round(this.H * this.dpr);
    this.ctx.setTransform(this.dpr, 0, 0, this.dpr, 0, 0);

    const n = Math.max(36, Math.min(90, Math.round((this.W * this.H) / 16_000)));
    this.L = Math.max(100, Math.min(150, this.W / 9));
    this.nodes = [];
    for (let i = 0; i < n; i++) {
      this.nodes.push({
        x: Math.random() * this.W,
        y: Math.random() * this.H,
        vx: (Math.random() - 0.5) * 24,
        vy: (Math.random() - 0.5) * 24,
        r: 0.8 + Math.random() * 1.4,
        ph: Math.random(),
      });
    }
    const h = this.hub();
    const box = logo.getBoundingClientRect();
    const outside = this.nodes
      .filter((p) => !(p.x > box.left - 20 && p.x < box.right + 20 && p.y > box.top - 30 && p.y < box.bottom + 30))
      .sort((a, b) => this.dist(a, h) - this.dist(b, h));
    const step = Math.max(1, Math.floor(outside.length / 24));
    this.hubNodes = [];
    for (let j = 0; j < outside.length && this.hubNodes.length < 24; j += step) {
      this.hubNodes.push(outside[j]);
    }
  }

  private hub(): { x: number; y: number } {
    const r = this.dotRef().nativeElement.getBoundingClientRect();
    return { x: r.left + r.width / 2, y: r.top + r.height / 2 };
  }

  private dist(a: { x: number; y: number }, b: { x: number; y: number }): number {
    return Math.hypot(a.x - b.x, a.y - b.y);
  }

  private draw(t: number): void {
    const ctx = this.ctx;
    if (!ctx) return;
    ctx.clearRect(0, 0, this.W, this.H);
    const fade = Math.min(1, t / 1400);
    const dt = this.reduce ? 0 : 1 / 60;

    for (const a of this.nodes) {
      a.x += a.vx * dt;
      a.y += a.vy * dt;
      if (a.x < -10) a.x = this.W + 10;
      else if (a.x > this.W + 10) a.x = -10;
      if (a.y < -10) a.y = this.H + 10;
      else if (a.y > this.H + 10) a.y = -10;
    }

    ctx.lineWidth = 1;
    ctx.strokeStyle = this.colorStroke;
    for (let i = 0; i < this.nodes.length; i++) {
      const a = this.nodes[i];
      for (let j = i + 1; j < this.nodes.length; j++) {
        const b = this.nodes[j];
        const dx = a.x - b.x;
        const dy = a.y - b.y;
        if (Math.abs(dx) > this.L || Math.abs(dy) > this.L) continue;
        const d = Math.sqrt(dx * dx + dy * dy);
        if (d < this.L) {
          ctx.globalAlpha = (1 - d / this.L) * 0.22 * fade;
          ctx.beginPath();
          ctx.moveTo(a.x, a.y);
          ctx.lineTo(b.x, b.y);
          ctx.stroke();
        }
      }
    }

    ctx.fillStyle = this.colorStroke;
    ctx.globalAlpha = 0.5 * fade;
    for (const a of this.nodes) {
      ctx.beginPath();
      ctx.arc(a.x, a.y, a.r, 0, 6.2832);
      ctx.fill();
    }

    const h = this.hub();
    const live = this.currentProgress * this.hubNodes.length;
    ctx.strokeStyle = this.colorAccent;
    ctx.fillStyle = this.colorAccent;
    for (let i = 0; i < this.hubNodes.length; i++) {
      const k = Math.min(1, live - i);
      if (k <= 0) break;
      const a = this.hubNodes[i];
      ctx.globalAlpha = 0.34 * k * fade;
      ctx.beginPath();
      ctx.moveTo(a.x, a.y);
      ctx.lineTo(h.x, h.y);
      ctx.stroke();
      if (!this.reduce) {
        const u = (t / 1800 + a.ph) % 1;
        ctx.globalAlpha = 0.9 * k;
        ctx.beginPath();
        ctx.arc(a.x + (h.x - a.x) * u, a.y + (h.y - a.y) * u, 1.8, 0, 6.2832);
        ctx.fill();
      }
    }
    ctx.globalAlpha = 1;
  }

  private reveal(): void {
    if (this.revealing) return;
    this.revealing = true;
    this.currentProgress = 1;
    this.paintProgress();

    const target = this.splashService.getTargetLogo();
    if (target) {
      this.revealWithMorph(target);
    } else {
      this.revealWithIris();
    }
  }

  private revealWithMorph(target: MorphTarget): void {
    const container = this.containerRef().nativeElement;
    const backdrop = this.backdropRef().nativeElement;
    const canvas = this.canvasRef().nativeElement;
    const logoWrap = this.logoWrapRef().nativeElement;
    const loader = this.loaderRef().nativeElement;
    const glow = container.querySelector('.glow') as HTMLElement | null;
    const flare = container.querySelector('.flare') as HTMLElement | null;

    const hideNow = (el: HTMLElement | SVGElement | null): void => {
      if (!el) return;
      el.getAnimations().forEach((a) => a.cancel());
      (el as HTMLElement).style.opacity = '0';
      (el as HTMLElement).style.visibility = 'hidden';
      (el as HTMLElement).style.pointerEvents = 'none';
    };

    hideNow(loader);
    hideNow(flare);

    logoWrap.querySelectorAll<SVGElement>('.fl, .ring, .sheen').forEach(hideNow);

    target.style.opacity = '0';
    target.style.pointerEvents = 'none';
    const fadeOut = (el: HTMLElement | null, duration: number, easing: string): void => {
      if (!el) return;
      const current = parseFloat(getComputedStyle(el).opacity) || 0;
      if (current <= 0.001) {
        el.style.opacity = '0';
        return;
      }
      el.animate([{ opacity: current }, { opacity: 0 }], {
        duration,
        easing,
        fill: 'forwards',
      });
    };

    const sceneEase = 'cubic-bezier(0.22, 1, 0.36, 1)';
    const decorEase = 'cubic-bezier(0.4, 0, 0.6, 1)';

    fadeOut(backdrop, 900, sceneEase);
    fadeOut(canvas, 900, sceneEase);
    fadeOut(glow, 600, decorEase);

    const sourceRect = logoWrap.getBoundingClientRect();
    const targetRect = target.getBoundingClientRect();

    if (sourceRect.width === 0 || targetRect.width === 0) {
      target.style.opacity = '';
      target.style.pointerEvents = '';
      this.revealWithIris();
      return;
    }

    const dx = targetRect.left - sourceRect.left;
    const dy = targetRect.top - sourceRect.top;
    const scaleX = targetRect.width / sourceRect.width;
    const scaleY = targetRect.height / sourceRect.height;
    const useUniform = Math.abs(scaleX - scaleY) / Math.max(scaleX, scaleY) < 0.01;
    const sx = useUniform ? (scaleX + scaleY) / 2 : scaleX;
    const sy = useUniform ? (scaleX + scaleY) / 2 : scaleY;

    logoWrap.style.transformOrigin = '0 0';
    logoWrap.style.transform = 'translate3d(0, 0, 0) scale(1, 1)';
    logoWrap.style.willChange = 'transform';
    void logoWrap.getBoundingClientRect();

    const anim = logoWrap.animate(
      [
        { transform: 'translate3d(0, 0, 0) scale(1, 1)' },
        { transform: `translate3d(${dx}px, ${dy}px, 0) scale(${sx}, ${sy})` },
      ],
      { duration: 900, easing: 'cubic-bezier(0.22, 1, 0.36, 1)', fill: 'forwards' },
    );

    anim.onfinish = () => {
      logoWrap.style.visibility = 'hidden';
      logoWrap.style.opacity = '0';
      target.style.opacity = '';
      target.style.pointerEvents = '';
      this.finish();
    };
  }
  private revealWithIris(): void {
    const container = this.containerRef().nativeElement;
    const h = this.hub();
    const W = window.innerWidth;
    const H = window.innerHeight;
    const R = Math.hypot(Math.max(h.x, W - h.x), Math.max(h.y, H - h.y)) + 10;

    if (this.reduce || !container.animate) {
      container.style.transition = 'opacity 400ms ease';
      container.style.opacity = '0';
      window.setTimeout(() => this.finish(), 400);
      return;
    }

    const iris = this.irisRef().nativeElement;
    iris.style.left = `${h.x}px`;
    iris.style.top = `${h.y}px`;
    iris.hidden = false;
    iris.animate(
      [
        { width: '0px', height: '0px', opacity: 1 },
        { width: `${R * 1.6}px`, height: `${R * 1.6}px`, opacity: 0.85, offset: 0.8 },
        { width: `${R * 2}px`, height: `${R * 2}px`, opacity: 0 },
      ],
      { duration: 1400, easing: 'cubic-bezier(.7,0,.2,1)', fill: 'forwards' },
    );

    const anim = container.animate(
      [{ clipPath: `circle(${R}px at ${h.x}px ${h.y}px)` }, { clipPath: `circle(0px at ${h.x}px ${h.y}px)` }],
      { duration: 1400, easing: 'cubic-bezier(.7,0,.2,1)', fill: 'forwards' },
    );
    anim.onfinish = () => this.finish();
  }

  private finish(): void {
    if (this.finished) return;
    this.finished = true;
    cancelAnimationFrame(this.rafId);
    document.documentElement.classList.remove('splashing');
    this.complete.emit();
  }

  private readonly handleResize = (): void => {
    if (this.finished) return;
    if (this.resizeTimer !== null) window.clearTimeout(this.resizeTimer);
    this.resizeTimer = window.setTimeout(() => this.build(), 150);
  };
}
