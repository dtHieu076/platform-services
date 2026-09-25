import {
    ChangeDetectionStrategy,
    Component,
    DestroyRef,
    ElementRef,
    afterNextRender,
    inject,
    input,
    signal,
    viewChild
} from '@angular/core';

import { TranslatePipe } from '@ngx-translate/core';

import { BpmnViewerComponent } from '../../../../../share/ui/bpmn-viewer/bpmn-viewer.component';

import { PdLoadingStateComponent } from '../pd-loading-state/pd-loading-state.component';
import { PdEmptyStateComponent } from '../pd-empty-banner/pd-empty-state.component';

export type PdBpmnViewerHeight = 'sm' | 'md' | 'lg' | 'full';

@Component({
    selector: 'pd-bpmn-viewer-panel',

    standalone: true,

    imports: [
        TranslatePipe,
        BpmnViewerComponent,
        PdLoadingStateComponent,
        PdEmptyStateComponent
    ],

    templateUrl: './pd-bpmn-viewer-panel.component.html',
    styleUrl: './pd-bpmn-viewer-panel.component.scss',

    changeDetection: ChangeDetectionStrategy.OnPush
})
export class PdBpmnViewerPanelComponent {
    private readonly destroyRef = inject(DestroyRef);
    private readonly panelElement = viewChild.required<ElementRef<HTMLElement>>('panelElement');
    private readonly bpmnViewer = viewChild<BpmnViewerComponent>(BpmnViewerComponent);

    // XML string để render. null/undefined/empty sẽ hiển thị empty state.
    readonly xml = input<string | null | undefined>(null);

    // Hiển thị loading overlay.
    readonly loading = input<boolean>(false);

    // Chiều cao bình thường của panel.
    readonly height = input<PdBpmnViewerHeight>('md');

    // Hiển thị border của canvas.
    readonly bordered = input<boolean>(true);

    // Tiêu đề của panel.
    readonly title = input<string>('processDefinition.deploy.previewTitle');

    // Nếu true, title được coi là translation key.
    readonly translateTitle = input<boolean>(true);

    // Cho phép hiện nút fullscreen.
    readonly fullscreenEnabled = input<boolean>(true);

    protected readonly isFullscreen = signal(false);
    protected readonly canUseFullscreen = signal(false);

    constructor() {
        afterNextRender(() => {
            this.canUseFullscreen.set(document.fullscreenEnabled === true);

            const handleFullscreenChange = (): void => {
                const panel = this.panelElement().nativeElement;
                const wasFullscreen = this.isFullscreen();
                const isPanelFullscreen = document.fullscreenElement === panel;

                this.isFullscreen.set(isPanelFullscreen);

                // Chỉ reset khi panel vừa thoát fullscreen.
                // Không reset lúc vào fullscreen để người dùng có thể giữ trạng thái xem hiện tại.
                if (wasFullscreen && !isPanelFullscreen) {
                    this.resetViewerAfterResize();
                }
            };

            document.addEventListener('fullscreenchange', handleFullscreenChange);

            this.destroyRef.onDestroy(() => {
                document.removeEventListener('fullscreenchange', handleFullscreenChange);
            });
        });
    }

    private resetViewerAfterResize(): void {
        /*
         * Chờ hai frame:
         *
         * Frame 1:
         * browser thoát fullscreen và restore DOM.
         *
         * Frame 2:
         * container sm/md/lg có kích thước ổn định.
         */
        requestAnimationFrame(() => {
            requestAnimationFrame(() => {
                this.bpmnViewer()
                    ?.resetViewport();
            });
        });
    }

    protected async toggleFullscreen(): Promise<void> {
        const panel = this.panelElement().nativeElement;

        try {
            if (document.fullscreenElement === panel) {
                await document.exitFullscreen();
                return;
            }

            if (document.fullscreenElement) {
                await document.exitFullscreen();
            }

            await panel.requestFullscreen({ navigationUI: 'hide' });
        } catch (error) {
            console.error('Unable to toggle BPMN fullscreen mode', error);
        }
    }
}