import {
  ChangeDetectionStrategy,
  Component,
  DestroyRef,
  ElementRef,
  HostListener,
  ViewChild,
  afterRenderEffect,
  computed,
  effect,
  inject,
  signal,
  untracked,
} from '@angular/core';

import { CommonModule, DOCUMENT } from '@angular/common';
import { RouterLink } from '@angular/router';

import { ServiceConnectionStatus, ServiceListItemResponse } from '../../models';

import { ServiceTopologyStore } from '../service-topology.store';

interface Point {
  x: number;
  y: number;
}

interface ServiceTopologyNode extends Point {
  service: ServiceListItemResponse;
}

interface ServiceTopologyLayout {
  size: number;
  center: number;
  platform: Point;
  nodes: ServiceTopologyNode[];
}

interface PositionState {
  environment: string;
  positions: ReadonlyMap<string, Point>;
}
type DragTarget = { kind: 'platform' } | { kind: 'service'; serviceId: string };

interface DragSession {
  environment: string;
  target: DragTarget;
  pointerId: number;
  handle: HTMLElement;
  diagram: HTMLElement;
  offsetX: number;
  offsetY: number;
}

const NODE_WIDTH = 220;
const NODE_HEIGHT = 140;

const FIRST_RING_RADIUS = 360;
const RING_SPACING = 300;
const NODE_ARC_SPACING = 310;
const OUTER_PADDING = 180;

const MIN_ZOOM = 0.25;
const MAX_ZOOM = 1.5;
const ZOOM_STEP = 0.1;

@Component({
  selector: 'app-service-topology',
  standalone: true,
  imports: [CommonModule, RouterLink],
  providers: [ServiceTopologyStore],
  templateUrl: './service-topology.component.html',
  styleUrl: './service-topology.component.scss',
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class ServiceTopologyComponent {
  protected readonly topology = inject(ServiceTopologyStore);

  private readonly document = inject(DOCUMENT);
  private readonly destroyRef = inject(DestroyRef);

  @ViewChild('panel', { static: true })
  private panel!: ElementRef<HTMLElement>;

  private dragSession: DragSession | null = null;

  private readonly positionState = signal<PositionState>({
    environment: '',
    positions: new Map<string, Point>(),
  });

  protected readonly collapsed = signal(false);
  protected readonly zoom = signal(0.65);
  protected readonly fullscreen = signal(false);
  protected readonly fullscreenBusy = signal(false);
  protected readonly uiError = signal<string | null>(null);
  protected readonly draggingServiceId = signal<string | null>(null);
  // Gốc bố cục được cố định khi người dùng bắt đầu di chuyển node.
  private readonly layoutOrigin = signal<number | null>(null);
  private readonly forceCenter = signal(false);

  // null nghĩa là platform chưa được di chuyển thủ công.
  private readonly platformPosition = signal<Point | null>(null);

  protected readonly nodeWidth = NODE_WIDTH;
  protected readonly nodeHeight = NODE_HEIGHT;
  private viewportDom: HTMLElement | null = null;
  private centeredGeometryKey: string | null = null;

  protected readonly fullscreenSupported =
    typeof this.document.documentElement.requestFullscreen === 'function' && this.document.fullscreenEnabled;

  private readonly baseLayout = computed<ServiceTopologyLayout>(() => this.buildLayout(this.topology.services()));

  // Diện tích cần để chứa bố cục và các vị trí đã kéo.
  // Không phụ thuộc viewport hoặc zoom.
  private readonly contentSize = computed(() => {
    const base = this.baseLayout();
    const state = this.positionState();
    const origin = this.layoutOrigin();
    const platform = this.platformPosition();

    let size = base.size;

    // Khi đã cố định gốc, bảo đảm bố cục mặc định
    // vẫn nằm trong canvas, kể cả khi số service thay đổi.
    if (origin !== null) {
      size = Math.max(size, origin + base.size / 2);
    }

    if (platform !== null) {
      size = Math.max(size, platform.x + 240 / 2 + 28, platform.y + 210 / 2 + 28);
    }

    if (state.environment === this.topology.environment()) {
      for (const node of base.nodes) {
        const saved = state.positions.get(node.service.id);

        if (!saved) {
          continue;
        }

        size = Math.max(size, saved.x + NODE_WIDTH / 2 + 28, saved.y + NODE_HEIGHT / 2 + 28);
      }
    }

    return Math.ceil(size);
  });

  protected readonly layout = computed<ServiceTopologyLayout>(() => {
    const base = this.baseLayout();
    const viewport = this.viewportSize();
    const state = this.positionState();

    const size = Math.ceil(Math.max(this.contentSize(), viewport.width / this.zoom(), viewport.height / this.zoom()));

    // Chưa kéo: gốc nằm giữa canvas hiện tại.
    // Đã kéo: giữ nguyên gốc đã cố định.
    const origin = this.layoutOrigin() ?? size / 2;
    const offset = origin - base.center;

    const positions = state.environment === this.topology.environment() ? state.positions : new Map<string, Point>();

    const savedPlatform = this.platformPosition();

    return {
      size,
      center: origin,

      platform: savedPlatform === null ? { x: origin, y: origin } : this.clampPosition(savedPlatform, size, 240, 210),

      nodes: base.nodes.map((node) => {
        const saved = positions.get(node.service.id);

        const position = saved ?? {
          x: node.x + offset,
          y: node.y + offset,
        };

        return {
          ...node,
          ...this.clampPosition(position, size),
        };
      }),
    };
  });

  protected readonly scaledSize = computed(() => this.layout().size * this.zoom());

  protected readonly canZoomIn = computed(() => this.zoom() < MAX_ZOOM);

  protected readonly canZoomOut = computed(() => this.zoom() > MIN_ZOOM);

  protected onWheel(event: WheelEvent): void {
  // Cho phép scroll ngang / Shift+wheel pan như bình thường
  if (event.shiftKey) return;
  if (Math.abs(event.deltaX) > Math.abs(event.deltaY)) return;

  event.preventDefault();

  const step = event.deltaY > 0 ? -ZOOM_STEP : ZOOM_STEP;
  this.endDrag();
  this.setZoom(this.zoom() + step);
}

  protected readonly hasCustomPositions = computed(() => {
    if (this.platformPosition() !== null) {
      return true;
    }

    const state = this.positionState();

    return (
      state.environment === this.topology.environment() &&
      this.topology.services().some((service) => state.positions.has(service.id))
    );
  });

  // Counter-scale the dot so its screen size remains 18px.
  protected readonly statusDotTransform = computed(() => `scale(${1 / this.zoom()})`);

  constructor() {
    effect(() => {
      const environment = this.topology.environment();

      untracked(() => {
        this.endDrag();

        this.centeredGeometryKey = null;

        this.layoutOrigin.set(null);
        this.platformPosition.set(null);

        this.positionState.set({
          environment,
          positions: new Map<string, Point>(),
        });
      });
    });

    afterRenderEffect({
      mixedReadWrite: () => {
        const status = this.topology.status();
        const viewportSize = this.viewportSize();
        const layout = this.layout();
        const zoom = this.zoom();
        const collapsed = this.collapsed();
        const fullscreen = this.fullscreen();
        const hasCustomPositions = this.hasCustomPositions();
        const environment = this.topology.environment();

        const viewport = this.viewportDom;

        const platform = viewport?.querySelector<HTMLElement>('.platform-node') ?? null;

        const forceCenter = this.forceCenter();
this.forceCenter.set(false); 

const blockedBy: string[] = [];

if (status !== 'ready') {
  blockedBy.push(`status=${status}`);
}

if (collapsed) {
  blockedBy.push('collapsed');
}

// Chỉ block nếu người dùng đã tự sắp xếp VÀ không phải đang yêu cầu "Vừa khung"
if (hasCustomPositions && !forceCenter) {
  blockedBy.push('hasCustomPositions');
}

if (viewportSize.width <= 0 || viewportSize.height <= 0) {
  blockedBy.push('viewportSize=0');
}

if (!viewport) {
  blockedBy.push('viewportDom=null');
}

if (!platform) {
  blockedBy.push('platform-node=null');
}

        if (blockedBy.length > 0 || !viewport || !platform) {
          console.debug('[TopologyCenter] BLOCKED', {
            blockedBy,
            viewportSize,
            platformPosition: layout.platform,
            zoom,
          });

          return;
        }

        const geometryKey = [
          environment,
          fullscreen,
          layout.size,
          layout.platform.x,
          layout.platform.y,
          zoom,
          viewport.clientWidth,
          viewport.clientHeight,
          viewport.scrollWidth,
          viewport.scrollHeight,
        ].join('|');

        if (geometryKey === this.centeredGeometryKey) {
          return;
        }

        const measure = () => {
          const viewportBounds = viewport.getBoundingClientRect();

          const platformBounds = platform.getBoundingClientRect();

          return {
            dx:
              platformBounds.left +
              platformBounds.width / 2 -
              (viewportBounds.left + viewport.clientLeft + viewport.clientWidth / 2),

            dy:
              platformBounds.top +
              platformBounds.height / 2 -
              (viewportBounds.top + viewport.clientTop + viewport.clientHeight / 2),

            scrollLeft: viewport.scrollLeft,
            scrollTop: viewport.scrollTop,

            clientWidth: viewport.clientWidth,
            clientHeight: viewport.clientHeight,

            scrollWidth: viewport.scrollWidth,
            scrollHeight: viewport.scrollHeight,
          };
        };

        const before = measure();

        const maxLeft = Math.max(0, before.scrollWidth - before.clientWidth);

        const maxTop = Math.max(0, before.scrollHeight - before.clientHeight);

        const requestedLeft = Math.min(maxLeft, Math.max(0, before.scrollLeft + before.dx));

        const requestedTop = Math.min(maxTop, Math.max(0, before.scrollTop + before.dy));

        viewport.scrollLeft = requestedLeft;
        viewport.scrollTop = requestedTop;

        const immediate = measure();

        console.log('[TopologyCenter] APPLY', {
          before,
          requestedLeft,
          requestedTop,
          immediate,
          canvasSize: layout.size,
          platformPosition: layout.platform,
          zoom,
        });

        this.centeredGeometryKey = geometryKey;

        this.document.defaultView?.requestAnimationFrame(() => {
          if (this.destroyRef.destroyed || !viewport.isConnected || !platform.isConnected) {
            return;
          }

          console.log('[TopologyCenter] NEXT_FRAME', measure());
        });
      },
    });
    this.destroyRef.onDestroy(() => {
      this.endDrag();

      this.viewportObserver?.disconnect();
      this.viewportObserver = null;
    });
  }

  private viewportObserver: ResizeObserver | null = null;

  private readonly viewportSize = signal({
    width: 0,
    height: 0,
  });

  @ViewChild('viewport')
  private set viewportElement(reference: ElementRef<HTMLElement> | undefined) {
    this.viewportObserver?.disconnect();
    this.viewportObserver = null;
    this.viewportDom = reference?.nativeElement ?? null;
    this.centeredGeometryKey = null;

    if (!reference) {
      return;
    }

    const element = reference.nativeElement;

    const updateSize = (): void => {
      if (this.destroyRef.destroyed) {
        return;
      }

      // Trừ padding 16px mỗi bên của .viewport.
      const width = Math.max(0, element.clientWidth - 32);
      const height = Math.max(0, element.clientHeight - 32);

      this.viewportSize.update((current) => {
        if (current.width === width && current.height === height) {
          return current;
        }

        return { width, height };
      });
    };

    updateSize();

    this.viewportObserver = new ResizeObserver(updateSize);
    this.viewportObserver.observe(element);
  }

  protected toggleCollapsed(): void {
    if (this.fullscreen() || this.fullscreenBusy()) {
      return;
    }

    this.endDrag();
    this.collapsed.update((value) => !value);
  }

  protected zoomIn(): void {
    this.endDrag();
    this.setZoom(this.zoom() + ZOOM_STEP);
  }

  protected zoomOut(): void {
    this.endDrag();
    this.setZoom(this.zoom() - ZOOM_STEP);
  }

protected fit(viewport: HTMLElement): void {
  this.endDrag();

  // Reset gốc layout để platform & các node không kéo được căn giữa lại theo size mới
  this.layoutOrigin.set(null);

  // Cho phép afterRenderEffect bỏ qua điều kiện hasCustomPositions một lần
  this.forceCenter.set(true);

  const availableWidth = Math.max(1, viewport.clientWidth - 32);
  const availableHeight = Math.max(1, viewport.clientHeight - 32);

  this.centeredGeometryKey = null;
  this.zoom.set(Math.min(availableWidth / this.contentSize(), availableHeight / this.contentSize(), MAX_ZOOM));
}

  protected resetLayout(): void {
    this.endDrag();

    this.centeredGeometryKey = null;
    this.layoutOrigin.set(null);
    this.platformPosition.set(null);

    this.positionState.set({
      environment: this.topology.environment(),
      positions: new Map<string, Point>(),
    });
  }

  protected async toggleFullscreen(): Promise<void> {
    if (!this.fullscreenSupported || this.fullscreenBusy()) {
      return;
    }

    this.endDrag();
    this.uiError.set(null);
    this.fullscreenBusy.set(true);

    const element = this.panel.nativeElement;

    try {
      if (this.document.fullscreenElement === element) {
        await this.document.exitFullscreen();
      } else {
        this.collapsed.set(false);
        await element.requestFullscreen();
      }
    } catch {
      this.uiError.set(
        'Không thể chuyển chế độ toàn màn hình. ' + 'Trình duyệt hoặc quyền của trang có thể không cho phép.',
      );
    } finally {
      if (!this.destroyRef.destroyed) {
        this.fullscreen.set(this.document.fullscreenElement === element);
        this.fullscreenBusy.set(false);
      }
    }
  }

  @HostListener('document:fullscreenchange')
  protected onFullscreenChange(): void {
    this.endDrag();

    this.fullscreen.set(this.document.fullscreenElement === this.panel.nativeElement);
  }

  protected startDrag(event: PointerEvent, node: ServiceTopologyNode, diagram: HTMLElement): void {
    this.beginDrag(event, node, diagram, {
      kind: 'service',
      serviceId: node.service.id,
    });
  }

  protected startPlatformDrag(event: PointerEvent, diagram: HTMLElement): void {
    this.beginDrag(event, this.layout().platform, diagram, { kind: 'platform' });
  }

  private beginDrag(event: PointerEvent, position: Point, diagram: HTMLElement, target: DragTarget): void {
    if (!event.isPrimary || event.button !== 0 || this.dragSession !== null) {
      return;
    }

    const handle = event.currentTarget;

    if (!(handle instanceof HTMLElement)) {
      return;
    }

    event.preventDefault();
    event.stopPropagation();

    // Cố định gốc trước khi ghi vị trí kéo.
    this.freezeLayoutOrigin();

    const pointer = this.diagramPoint(event, diagram);

    this.dragSession = {
      environment: this.topology.environment(),
      target,
      pointerId: event.pointerId,
      handle,
      diagram,
      offsetX: pointer.x - position.x,
      offsetY: pointer.y - position.y,
    };

    this.draggingServiceId.set(target.kind === 'service' ? target.serviceId : null);

    handle.setPointerCapture(event.pointerId);
  }

  private freezeLayoutOrigin(): void {
    if (this.layoutOrigin() === null) {
      this.layoutOrigin.set(this.layout().center);
    }
  }

  protected moveDrag(event: PointerEvent): void {
    const session = this.dragSession;

    if (!session || session.pointerId !== event.pointerId) {
      return;
    }

    if (session.environment !== this.topology.environment()) {
      this.endDrag();
      return;
    }

    const target = session.target;

    if (target.kind === 'service' && !this.topology.services().some((service) => service.id === target.serviceId)) {
      this.endDrag();
      return;
    }

    event.preventDefault();

    const pointer = this.diagramPoint(event, session.diagram);

    const position: Point = {
      x: pointer.x - session.offsetX,
      y: pointer.y - session.offsetY,
    };

    if (target.kind === 'platform') {
      this.savePlatformPosition(position);
    } else {
      this.savePosition(target.serviceId, position);
    }
  }

  protected finishDrag(event: PointerEvent): void {
    if (this.dragSession?.pointerId !== event.pointerId) {
      return;
    }

    if (event.type === 'pointerup') {
      this.moveDrag(event);
    }

    this.endDrag();
  }

  protected moveWithKeyboard(event: KeyboardEvent, node: ServiceTopologyNode): void {
    const delta = this.keyboardDelta(event);

    if (delta === null) {
      return;
    }

    event.preventDefault();
    this.endDrag();
    this.freezeLayoutOrigin();

    this.savePosition(node.service.id, {
      x: node.x + delta.x,
      y: node.y + delta.y,
    });
  }

  protected movePlatformWithKeyboard(event: KeyboardEvent): void {
    const delta = this.keyboardDelta(event);

    if (delta === null) {
      return;
    }

    event.preventDefault();
    this.endDrag();
    this.freezeLayoutOrigin();

    const platform = this.layout().platform;

    this.savePlatformPosition({
      x: platform.x + delta.x,
      y: platform.y + delta.y,
    });
  }

  private keyboardDelta(event: KeyboardEvent): Point | null {
    const step = event.shiftKey ? 40 : 10;

    switch (event.key) {
      case 'ArrowLeft':
        return { x: -step, y: 0 };

      case 'ArrowRight':
        return { x: step, y: 0 };

      case 'ArrowUp':
        return { x: 0, y: -step };

      case 'ArrowDown':
        return { x: 0, y: step };

      default:
        return null;
    }
  }

  protected connectionLabel(status: ServiceConnectionStatus): string {
    switch (status) {
      case 'online':
        return 'Online';

      case 'offline':
        return 'Offline';

      case 'unknown':
        return 'Chưa xác định';
    }
  }

  protected nodeTitle(service: ServiceListItemResponse): string {
    const count = service.activeWorkerCount === null ? 'Chưa xác định' : String(service.activeWorkerCount);

    return [
      service.displayName,
      `Service: ${service.serviceId}`,
      `Team: ${service.ownerTeamName ?? 'Chưa có'}`,
      `Kết nối: ${this.connectionLabel(service.connectionStatus)}`,
      `Worker online: ${count}`,
      `Lifecycle: ${service.lifecycleStatus}`,
      `Transport: ${service.communicationMode}`,
    ].join('\n');
  }

  private endDrag(): void {
    const session = this.dragSession;

    this.dragSession = null;
    this.draggingServiceId.set(null);

    if (session && session.handle.hasPointerCapture(session.pointerId)) {
      session.handle.releasePointerCapture(session.pointerId);
    }
  }

  private diagramPoint(event: PointerEvent, diagram: HTMLElement): Point {
    const bounds = diagram.getBoundingClientRect();

    // Bounding rectangle includes zoom and viewport scrolling.
    return {
      x: (event.clientX - bounds.left) / this.zoom(),
      y: (event.clientY - bounds.top) / this.zoom(),
    };
  }

  private savePosition(serviceId: string, position: Point): void {
    this.freezeLayoutOrigin();

    const environment = this.topology.environment();

    const bounded = this.clampPosition(position, this.layout().size);

    this.positionState.update((state) => {
      const positions = state.environment === environment ? new Map(state.positions) : new Map<string, Point>();

      positions.set(serviceId, bounded);

      return {
        environment,
        positions,
      };
    });
  }

  private savePlatformPosition(position: Point): void {
    this.freezeLayoutOrigin();

    this.platformPosition.set(this.clampPosition(position, this.layout().size, 240, 210));
  }

  private clampPosition(
    position: Point,
    size: number,
    width: number = NODE_WIDTH,
    height: number = NODE_HEIGHT,
  ): Point {
    const padding = 28;

    return {
      x: Math.min(size - width / 2 - padding, Math.max(width / 2 + padding, position.x)),
      y: Math.min(size - height / 2 - padding, Math.max(height / 2 + padding, position.y)),
    };
  }

  private setZoom(value: number): void {
    this.zoom.set(Math.round(Math.min(MAX_ZOOM, Math.max(MIN_ZOOM, value)) * 100) / 100);
  }

  private buildLayout(services: readonly ServiceListItemResponse[]): ServiceTopologyLayout {
    if (services.length === 0) {
      return {
        size: 800,
        center: 400,
        platform: { x: 400, y: 400 },
        nodes: [],
      };
    }

    const positions: Array<{
      service: ServiceListItemResponse;
      dx: number;
      dy: number;
    }> = [];

    let offset = 0;
    let ring = 0;
    let outerRadius = FIRST_RING_RADIUS;

    while (offset < services.length) {
      const radius = FIRST_RING_RADIUS + ring * RING_SPACING;

      const capacity = Math.max(1, Math.floor((2 * Math.PI * radius) / NODE_ARC_SPACING));

      const count = Math.min(capacity, services.length - offset);

      const rotation = -Math.PI / 2 + (ring % 2 === 0 ? 0 : Math.PI / count);

      for (let index = 0; index < count; index += 1) {
        const angle = rotation + (2 * Math.PI * index) / count;

        positions.push({
          service: services[offset + index],
          dx: Math.cos(angle) * radius,
          dy: Math.sin(angle) * radius,
        });
      }

      outerRadius = radius;
      offset += count;
      ring += 1;
    }

    const size = Math.ceil((outerRadius + OUTER_PADDING) * 2);
    const center = size / 2;

    return {
      size,
      center,
      platform: { x: center, y: center },
      nodes: positions.map((position) => ({
        service: position.service,
        x: center + position.dx,
        y: center + position.dy,
      })),
    };
  }
}
