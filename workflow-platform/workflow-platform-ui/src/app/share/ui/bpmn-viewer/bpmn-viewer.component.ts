import {
  Component,
  ChangeDetectionStrategy,
  DestroyRef,
  ElementRef,
  HostListener,
  afterNextRender,
  effect,
  inject,
  input,
  output,
  signal,
  viewChild,
  OnDestroy,
} from '@angular/core';
import BpmnNavigatedViewer from 'bpmn-js/lib/NavigatedViewer';

@Component({
  selector: 'app-bpmn-viewer',
  standalone: true,
  changeDetection: ChangeDetectionStrategy.OnPush,
  template: `
    <div #wrapper class="bpmn-wrapper" [class.bpmn-wrapper--fullscreen]="isFullscreen()">
      <div #canvas class="bpmn-canvas"></div>

      <div class="bpmn-controls">
        @if (fullscreenEnabled() && canUseFullscreen()) {
          <button
            type="button"
            (click)="toggleFullscreen()"
            [title]="isFullscreen() ? 'Thoát toàn màn hình' : 'Xem toàn màn hình'"
            [attr.aria-label]="isFullscreen() ? 'Thoát toàn màn hình' : 'Xem toàn màn hình'">
            @if (isFullscreen()) {
              <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" width="16" height="16">
                <path d="M8 3v5H3M16 3v5h5M8 21v-5H3M16 21v-5h5" />
              </svg>
            } @else {
              <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" width="16" height="16">
                <path d="M8 3H3v5M16 3h5v5M8 21H3v-5M16 21h5v-5" />
              </svg>
            }
          </button>
        }
        <button type="button" (click)="zoomIn()" title="Phóng to" aria-label="Phóng to">+</button>
        <button type="button" (click)="zoomOut()" title="Thu nhỏ" aria-label="Thu nhỏ">−</button>
        <button type="button" (click)="fitViewport()" title="Vừa khung" aria-label="Vừa khung">⤢</button>
      </div>

      @if (errorMessage) {
        <div class="bpmn-error">{{ errorMessage }}</div>
      }
    </div>
  `,
  styles: [
    `
      :host {
        display: block;
        width: 100%;
        height: 100%;
        min-height: 400px;
        --ink: #15243b;
        --muted: #637083;
        --line: #dce2e9;
        --line-soft: #e9edf2;
        --surface: #ffffff;
        --surface-soft: #f8fafc;
        --surface-hover: #f3f5f8;
        --danger: #b91c1c;
        --danger-soft: #fee2e2;
        --danger-border: #f0caca;
        --font-sans: 'Be Vietnam Pro', sans-serif;
      }

      .bpmn-wrapper {
        position: relative;
        width: 100%;
        height: 100%;
        min-height: 300px;
        background: var(--surface-soft);
        border: 1px solid var(--line);
        border-radius: 12px;
        overflow: hidden;
        display: flex;
        flex-direction: column;
      }
      .bpmn-canvas {
        width: 100%;
        height: 100%;
        min-height: 300px;
        flex: 1;
      }

      .bpmn-wrapper--fullscreen,
      .bpmn-wrapper:fullscreen {
        width: 100vw;
        height: 100vh;
        min-height: 100vh;
        border-radius: 0;
        border: 0;
        background: var(--surface);
      }
      .bpmn-wrapper--fullscreen .bpmn-canvas,
      .bpmn-wrapper:fullscreen .bpmn-canvas {
        min-height: 0;
      }

      .bpmn-controls {
        position: absolute;
        bottom: 12px;
        right: 12px;
        display: flex;
        gap: 4px;
        background: var(--surface);
        padding: 4px;
        border: 1px solid var(--line);
        border-radius: 7px;
        box-shadow: 0 1px 2px rgba(21, 36, 59, 0.04);
        z-index: 10;
      }
      .bpmn-controls button {
        width: 30px;
        height: 30px;
        border: 1px solid transparent;
        background: transparent;
        border-radius: 4px;
        cursor: pointer;
        font-family: var(--font-sans);
        font-size: 15px;
        font-weight: 500;
        color: var(--muted);
        display: flex;
        align-items: center;
        justify-content: center;
        transition: all 150ms cubic-bezier(0.16, 1, 0.3, 1);
      }
      .bpmn-controls button:hover {
        background: var(--surface-hover);
        color: var(--ink);
      }
      .bpmn-controls button:focus-visible {
        outline: 2px solid #b6430e;
        outline-offset: 2px;
      }

      .bpmn-error {
        position: absolute;
        top: 50%;
        left: 50%;
        transform: translate(-50%, -50%);
        padding: 12px 20px;
        background: var(--danger-soft);
        border: 1px solid var(--danger-border);
        border-radius: 7px;
        color: var(--danger);
        font-family: var(--font-sans);
        font-size: 12px;
        max-width: 80%;
        text-align: center;
      }

      /* ── Diagram highlights (giữ nguyên semantic) ─────────── */
      ::ng-deep .highlight-active .djs-visual > rect,
      ::ng-deep .highlight-active .djs-visual > circle,
      ::ng-deep .highlight-active .djs-visual > polygon {
        stroke: #047857 !important;
        stroke-width: 3px !important;
        fill: #ecfdf5 !important;
      }

      ::ng-deep .highlight-selected .djs-visual > rect,
      ::ng-deep .highlight-selected .djs-visual > circle,
      ::ng-deep .highlight-selected .djs-visual > polygon {
        stroke: var(--accent) !important;
        stroke-width: 3px !important;
        fill: color-mix(in srgb, var(--accent) 12%, var(--surface)) !important;
      }

      ::ng-deep .node-heat-1 .djs-visual > rect,
      ::ng-deep .node-heat-1 .djs-visual > circle,
      ::ng-deep .node-heat-1 .djs-visual > polygon {
        stroke: #fbbf24 !important;
        stroke-width: 2px !important;
        fill: #fef3c7 !important;
      }
      ::ng-deep .node-heat-2 .djs-visual > rect,
      ::ng-deep .node-heat-2 .djs-visual > circle,
      ::ng-deep .node-heat-2 .djs-visual > polygon {
        stroke: #fb923c !important;
        stroke-width: 2px !important;
        fill: #fed7aa !important;
      }
      ::ng-deep .node-heat-3 .djs-visual > rect,
      ::ng-deep .node-heat-3 .djs-visual > circle,
      ::ng-deep .node-heat-3 .djs-visual > polygon {
        stroke: #f87171 !important;
        stroke-width: 2px !important;
        fill: #fecaca !important;
      }
      ::ng-deep .node-heat-4 .djs-visual > rect,
      ::ng-deep .node-heat-4 .djs-visual > circle,
      ::ng-deep .node-heat-4 .djs-visual > polygon {
        stroke: #ef4444 !important;
        stroke-width: 3px !important;
        fill: #fca5a5 !important;
      }
      ::ng-deep .node-heat-5 .djs-visual > rect,
      ::ng-deep .node-heat-5 .djs-visual > circle,
      ::ng-deep .node-heat-5 .djs-visual > polygon {
        stroke: #dc2626 !important;
        stroke-width: 3px !important;
        fill: #f87171 !important;
      }

      ::ng-deep .node-running .djs-visual > rect,
      ::ng-deep .node-running .djs-visual > circle,
      ::ng-deep .node-running .djs-visual > polygon {
        stroke: #14284b !important;
        stroke-width: 3px !important;
        fill: #e9edf2 !important;
        animation: node-pulse 2s ease-in-out infinite;
      }

      @keyframes node-pulse {
        0%,
        100% {
          filter: drop-shadow(0 0 0 rgba(20, 40, 75, 0));
        }
        50% {
          filter: drop-shadow(0 0 8px rgba(20, 40, 75, 0.5));
        }
      }

      ::ng-deep .node-completed .djs-visual > rect,
      ::ng-deep .node-completed .djs-visual > circle,
      ::ng-deep .node-completed .djs-visual > polygon {
        stroke: #047857 !important;
        stroke-width: 3px !important;
        fill: #ecfdf5 !important;
      }

      ::ng-deep .node-terminated .djs-visual > rect,
      ::ng-deep .node-terminated .djs-visual > circle,
      ::ng-deep .node-terminated .djs-visual > polygon {
        stroke: #b91c1c !important;
        stroke-width: 3px !important;
        fill: #fef2f2 !important;
      }

      ::ng-deep .node-flash .djs-visual > rect,
      ::ng-deep .node-flash .djs-visual > circle,
      ::ng-deep .node-flash .djs-visual > polygon {
        animation: node-flash 1.5s ease-out;
      }

      @keyframes node-flash {
        0% {
          filter: drop-shadow(0 0 12px rgba(4, 120, 87, 0.9));
          transform: scale(1.03);
          transform-origin: center;
        }
        100% {
          filter: drop-shadow(0 0 0 rgba(4, 120, 87, 0));
          transform: scale(1);
        }
      }
    `,
  ],
})
export class BpmnViewerComponent implements OnDestroy {
  private readonly destroyRef = inject(DestroyRef);

  readonly xml = input<string>('');
  readonly activeElementIds = input<string[]>([]);
  readonly selectedElementId = input<string | null>(null);
  readonly fullscreenEnabled = input<boolean>(true);
  readonly completedElementIds = input<string[]>([]);
  readonly terminatedElementIds = input<string[]>([]);
  readonly flashingElementIds = input<string[]>([]);
  readonly elementHeatmap = input<Map<string, number>>(new Map());

  readonly elementClick = output<string>();
  readonly elementHover = output<{ elementId: string; x: number; y: number } | null>();

  readonly canvasRef = viewChild.required<ElementRef<HTMLDivElement>>('canvas');
  private readonly wrapperRef = viewChild.required<ElementRef<HTMLDivElement>>('wrapper');

  private viewer: any = null;
  private eventBusRegistered = false;
  private appliedActiveIds: string[] = [];
  private appliedSelectedIds: string[] = [];
  private appliedCompletedIds: string[] = [];
  private appliedTerminatedIds: string[] = [];
  private appliedFlashingIds: string[] = [];
  private isImported = false;
  protected errorMessage = '';

  protected readonly isFullscreen = signal(false);
  protected readonly canUseFullscreen = signal(false);
  readonly fullscreenChange = output<boolean>();

  constructor() {
    // Effect 1: import XML + đăng ký click handler
    effect(async () => {
      const el = this.canvasRef().nativeElement;
      const xml = this.xml();
      if (!el || !xml) return;

      if (!this.viewer) {
        this.viewer = new BpmnNavigatedViewer({ container: el });
      }

      try {
        this.errorMessage = '';
        this.isImported = false;
        this.appliedActiveIds = [];
        this.appliedSelectedIds = [];

        const cleanedXml = this.stripProcessName(xml);

        await this.viewer.importXML(cleanedXml);
        this.isImported = true;

        this.registerElementClickHandler();
        this.fitViewport();

        this.highlightActiveNodes();
        this.highlightSelectedNode();
        this.applyHeatmap();
      } catch (err: any) {
        this.errorMessage = 'Không thể render BPMN diagram: ' + (err?.message || String(err));
      }
    });

    // Effect 2: active element đổi
    effect(() => {
      this.activeElementIds();
      if (this.isImported) this.highlightActiveNodes();
    });

    // Effect 3: selected element đổi
    effect(() => {
      this.selectedElementId();
      if (this.isImported) this.highlightSelectedNode();
    });

    // Effect: completed ids
    effect(() => {
      this.completedElementIds();
      if (this.isImported)
        this.applyMarkers('completed', this.completedElementIds(), this.appliedCompletedIds, 'node-completed');
    });

    // Effect: terminated ids
    effect(() => {
      this.terminatedElementIds();
      if (this.isImported)
        this.applyMarkers('terminated', this.terminatedElementIds(), this.appliedTerminatedIds, 'node-terminated');
    });

    // Effect: flashing ids
    effect(() => {
      this.flashingElementIds();
      if (this.isImported) this.applyMarkers('flash', this.flashingElementIds(), this.appliedFlashingIds, 'node-flash');
    });

    // Effect: heatmap overlay
    effect(() => {
      this.elementHeatmap();
      if (this.isImported) this.applyHeatmap();
    });

    // Fullscreen support detection + listener
    afterNextRender(() => {
      this.canUseFullscreen.set(document.fullscreenEnabled === true);
      document.addEventListener('fullscreenchange', this.onFullscreenChange);
      this.destroyRef.onDestroy(() => {
        document.removeEventListener('fullscreenchange', this.onFullscreenChange);
      });
    });
  }

  private appliedHeatIds: string[] = [];

  private applyHeatmap(): void {
    if (!this.viewer) return;
    let canvas: any;
    try {
      canvas = this.viewer.get('canvas');
    } catch {
      return;
    }

    for (const cls of ['node-heat-1', 'node-heat-2', 'node-heat-3', 'node-heat-4', 'node-heat-5']) {
      this.appliedHeatIds.forEach((id) => {
        try {
          canvas.removeMarker(id, cls);
        } catch {}
      });
    }
    this.appliedHeatIds = [];

    const map = this.elementHeatmap();
    if (!map || map.size === 0) return;

    map.forEach((intensity, elementId) => {
      if (!elementId || intensity <= 0) return;
      const bucket = Math.min(5, Math.max(1, Math.ceil(intensity * 5)));
      try {
        canvas.addMarker(elementId, `node-heat-${bucket}`);
        this.appliedHeatIds.push(elementId);
      } catch {}
    });
  }

  /**
   * Xoá attribute `name` khỏi tất cả thẻ <bpmn:process> trong XML.
   *
   * Lý do: khi <bpmn:process> có attribute `name`, bpmn-js tự render
   * bullet + tên process (ví dụ "• Order Fulfillment") rời rạc bên dưới
   * diagram. Attribute này không cần thiết cho việc visualize luồng,
   * nên tước trước khi import để tránh bị render.
   *
   * Dùng DOMParser/XMLSerializer để an toàn với:
   *  - Attribute xuống dòng
   *  - Entity escape
   *  - Nhiều thẻ <bpmn:process>
   *  - Namespace prefix khác (bpmn2:, bpmn:, v.v.)
   */
  private stripProcessName(xml: string): string {
    try {
      const parser = new DOMParser();
      const doc = parser.parseFromString(xml, 'application/xml');

      // DOMParser có thể trả về <parsererror> nếu XML hỏng → để effect
      // tự ném lỗi cho catch block xử lý như bình thường.
      if (doc.querySelector('parsererror')) {
        return xml;
      }

      const BPMN_NS = 'http://www.omg.org/spec/BPMN/20100524/MODEL';
      const processEls = doc.getElementsByTagNameNS(BPMN_NS, 'process');

      for (let i = 0; i < processEls.length; i++) {
        processEls[i].removeAttribute('name');
      }

      return new XMLSerializer().serializeToString(doc);
    } catch (err) {
      console.warn('Không tước được process name khỏi XML', err);
      return xml;
    }
  }

  private onFullscreenChange = (): void => {
    const wrapper = this.wrapperRef().nativeElement;
    const wasFullscreen = this.isFullscreen();
    const isNowFullscreen = document.fullscreenElement === wrapper;

    this.isFullscreen.set(isNowFullscreen);
    this.fullscreenChange.emit(isNowFullscreen);

    if (wasFullscreen && !isNowFullscreen) {
      // Reset viewport sau khi thoát fullscreen (2 frame để DOM ổn định)
      requestAnimationFrame(() => {
        requestAnimationFrame(() => this.resetViewport());
      });
    }
  };

  private registerElementClickHandler(): void {
    if (this.eventBusRegistered || !this.viewer) return;
    try {
      const eventBus = this.viewer.get('eventBus');

      eventBus.on('element.click', (event: any) => {
        const element = event?.element;
        if (!element?.id) return;
        if (element.type === 'bpmn:Process' || element.type === 'bpmn:Definitions') return;
        if (element.labelTarget) return;
        this.elementClick.emit(element.id);
      });

      // MỚI: hover
      eventBus.on('element.hover', (event: any) => {
        const element = event?.element;
        if (!element?.id) return;
        if (element.type === 'bpmn:Process' || element.type === 'bpmn:Definitions') return;
        if (element.labelTarget) return;

        // Lấy vị trí con trỏ tương đối với wrapper
        const wrapper = this.wrapperRef().nativeElement;
        const rect = wrapper.getBoundingClientRect();
        const originalEvent = event?.originalEvent as MouseEvent | undefined;
        const x = originalEvent ? originalEvent.clientX - rect.left : 0;
        const y = originalEvent ? originalEvent.clientY - rect.top : 0;

        this.elementHover.emit({ elementId: element.id, x, y });
      });

      eventBus.on('element.out', () => {
        this.elementHover.emit(null);
      });

      this.eventBusRegistered = true;
    } catch (e) {
      console.warn('Không đăng ký được element handler', e);
    }
  }

  private highlightActiveNodes(): void {
    this.applyMarkers('active', this.activeElementIds(), this.appliedActiveIds, 'node-running');
  }
  //  Helper generic để apply/remove marker theo list
  private applyMarkers(_kind: string, next: string[], applied: string[], cssClass: string): void {
    if (!this.viewer) return;
    let canvas: any;
    try {
      canvas = this.viewer.get('canvas');
    } catch {
      return;
    }

    // Remove old
    applied.forEach((id) => {
      try {
        canvas.removeMarker(id, cssClass);
      } catch {}
    });
    applied.length = 0;

    // Add new
    (next ?? []).forEach((id) => {
      if (!id) return;
      try {
        canvas.addMarker(id, cssClass);
        applied.push(id);
      } catch {}
    });
  }

  private highlightSelectedNode(): void {
    if (!this.viewer) return;
    let canvas: any;
    try {
      canvas = this.viewer.get('canvas');
    } catch {
      return;
    }

    this.appliedSelectedIds.forEach((id) => {
      try {
        canvas.removeMarker(id, 'highlight-selected');
      } catch {}
    });
    this.appliedSelectedIds = [];

    const id = this.selectedElementId();
    if (!id) return;

    try {
      canvas.addMarker(id, 'highlight-selected');
      this.appliedSelectedIds.push(id);
    } catch (e) {
      console.warn(`Không thể highlight selected element "${id}"`, e);
    }
  }

  public resetViewport(): void {
    const canvas = this.viewer?.get('canvas') as
      | {
          resized?: () => void;
          zoom: (level: number | 'fit-viewport') => void;
        }
      | undefined;
    if (!canvas) return;
    canvas.resized?.();
    canvas.zoom('fit-viewport');
  }

  protected async toggleFullscreen(): Promise<void> {
    const wrapper = this.wrapperRef().nativeElement;
    try {
      if (document.fullscreenElement === wrapper) {
        await document.exitFullscreen();
        return;
      }
      if (document.fullscreenElement) {
        await document.exitFullscreen();
      }
      await wrapper.requestFullscreen({ navigationUI: 'hide' });
    } catch (err) {
      console.error('Không thể bật/tắt toàn màn hình', err);
    }
  }

  @HostListener('document:keydown.escape')
  protected onEscape(): void {
    if (this.isFullscreen()) {
      void document.exitFullscreen();
    }
  }

  zoomIn(): void {
    this.viewer?.get('zoomScroll')?.stepZoom(1);
  }
  zoomOut(): void {
    this.viewer?.get('zoomScroll')?.stepZoom(-1);
  }
  fitViewport(): void {
    this.viewer?.get('canvas')?.zoom('fit-viewport');
  }

  ngOnDestroy(): void {
    this.viewer?.destroy();
    this.viewer = null;
  }
}
