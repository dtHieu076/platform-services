// features/process-definition/share/ui/pd-bpmn-viewer-panel/pd-bpmn-viewer-panel.component.ts
// -----------------------------------------------------------------------------
// Wrapper cho <app-bpmn-viewer>:
//   - Loading state khi đang fetch XML
//   - Empty state khi chưa có XML
//   - @defer lazy load bpmn-js bundle (chỉ tải khi viewport visible)
//   - Height configurable qua input (sm/md/lg/custom)
// -----------------------------------------------------------------------------

import { ChangeDetectionStrategy, Component, input } from '@angular/core';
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
        PdEmptyStateComponent,
    ],
    templateUrl: './pd-bpmn-viewer-panel.component.html',
    styleUrl: './pd-bpmn-viewer-panel.component.scss',
    changeDetection: ChangeDetectionStrategy.OnPush,
})
export class PdBpmnViewerPanelComponent {
    /** XML string để render. null/undefined/empty → empty state. */
    readonly xml = input<string | null | undefined>(null);

    /** True → hiển thị loading overlay (đang fetch XML). */
    readonly loading = input<boolean>(false);

    /**
     * Chiều cao panel:
     * - sm (250px): preview trong form Deploy
     * - md (400px): canvas trong Detail
     * - lg (560px): full page
     * - full: 100% chiều cao parent (dùng trong modal có flex layout)
     */
    readonly height = input<PdBpmnViewerHeight>('md');

    /** Key i18n cho empty message. */
    readonly emptyMessageKey = input<string>('processDefinition.detail.versions.empty');

    /** Key i18n cho loading text. */
    readonly loadingMessageKey = input<string>('processDefinition.modal.bpmnViewer.loading');

    /** True → hiện border + background của panel. False → bare (dùng trong modal). */
    readonly bordered = input<boolean>(true);

    /** True → có tiêu đề header phía trên (dùng khi cần tách canvas). */
    readonly title = input<string | undefined>(undefined);

    /** True → dịch title qua translate. */
    readonly translateTitle = input<boolean>(true);
}