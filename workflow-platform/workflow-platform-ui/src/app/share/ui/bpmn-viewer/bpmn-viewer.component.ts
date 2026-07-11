import {
    Component, ChangeDetectionStrategy, ElementRef,
    input, viewChild, OnDestroy, effect
} from '@angular/core';
import BpmnNavigatedViewer from 'bpmn-js/lib/NavigatedViewer';

@Component({
    selector: 'app-bpmn-viewer',
    standalone: true,
    changeDetection: ChangeDetectionStrategy.OnPush,
    template: `
    <div class="bpmn-wrapper">
      <div #canvas class="bpmn-canvas"></div>
      <div class="bpmn-controls">
        <button type="button" (click)="zoomIn()" title="Phóng to">+</button>
        <button type="button" (click)="zoomOut()" title="Thu nhỏ">−</button>
        <button type="button" (click)="fitViewport()" title="Vừa khung">⤢</button>
      </div>
      @if (errorMessage) {
        <div class="bpmn-error">{{ errorMessage }}</div>
      }
    </div>
  `,
    styles: [`
    :host { display: block; width: 100%; height: 100%; min-height: 400px; }
    .bpmn-wrapper {
      position: relative; width: 100%; height: 100%;
      min-height: 400px; background: #fafafa;
      border: 1px solid #e5e7eb; border-radius: 8px; overflow: hidden;
    }
    .bpmn-canvas { width: 100%; height: 100%; min-height: 400px; }
    .bpmn-controls {
      position: absolute; bottom: 12px; right: 12px;
      display: flex; gap: 4px; background: white;
      padding: 4px; border-radius: 8px;
      box-shadow: 0 2px 8px rgba(0,0,0,0.15);
      z-index: 10;
    }
    .bpmn-controls button {
      width: 32px; height: 32px; border: 1px solid #e5e7eb;
      background: white; border-radius: 6px; cursor: pointer;
      font-size: 16px; font-weight: 600; color: #4b5563;
      display: flex; align-items: center; justify-content: center;
    }
    .bpmn-controls button:hover { background: #f3f4f6; color: #111827; }
    .bpmn-error {
      position: absolute; top: 50%; left: 50%;
      transform: translate(-50%, -50%);
      padding: 12px 20px; background: #fef2f2;
      border: 1px solid #fecaca; border-radius: 8px;
      color: #dc2626; font-size: 13px; max-width: 80%;
      text-align: center;
    }
  `]
})
export class BpmnViewerComponent implements OnDestroy {
    readonly xml = input<string>('');
    readonly canvasRef = viewChild.required<ElementRef<HTMLDivElement>>('canvas');

    private viewer: any = null;
    protected errorMessage = '';

    constructor() {
        // Lazy-init viewer khi có canvas + import XML mỗi khi input đổi
        effect(async () => {
            const el = this.canvasRef().nativeElement;
            const xml = this.xml();
            if (!el || !xml) return;

            if (!this.viewer) {
                this.viewer = new BpmnNavigatedViewer({ container: el });
            }

            try {
                this.errorMessage = '';
                await this.viewer.importXML(xml);
                this.fitViewport();
            } catch (err: any) {
                this.errorMessage = 'Không thể render BPMN diagram: ' + (err?.message || String(err));
            }
        });
    }

    zoomIn(): void { this.viewer?.get('zoomScroll')?.stepZoom(1); }
    zoomOut(): void { this.viewer?.get('zoomScroll')?.stepZoom(-1); }
    fitViewport(): void { this.viewer?.get('canvas')?.zoom('fit-viewport'); }

    ngOnDestroy(): void {
        this.viewer?.destroy();
        this.viewer = null;
    }
}
