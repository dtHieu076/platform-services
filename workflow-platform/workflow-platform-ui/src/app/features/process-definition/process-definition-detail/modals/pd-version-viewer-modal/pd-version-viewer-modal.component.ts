// features/process-definition/process-definition-detail/modals/pd-version-viewer-modal/pd-version-viewer-modal.component.ts
// -----------------------------------------------------------------------------
// Modal xem BPMN XML full-screen của 1 version cụ thể.
// Sử dụng PdModalShell (size xl) + PdBpmnViewerPanel (height full, no border).
// -----------------------------------------------------------------------------

import { ChangeDetectionStrategy, Component, input, output } from '@angular/core';
import { TranslatePipe } from '@ngx-translate/core';
import { PdModalShellComponent } from '../../../share/ui/pd-modal-shell/pd-modal-shell.component';
import { PdBpmnViewerPanelComponent } from '../../../share/ui/pd-bpmn-viewer-panel/pd-bpmn-viewer-panel.component';

@Component({
    selector: 'pd-version-viewer-modal',
    standalone: true,
    imports: [
        TranslatePipe,
        PdModalShellComponent,
        PdBpmnViewerPanelComponent,
    ],
    templateUrl: './pd-version-viewer-modal.component.html',
    styleUrl: './pd-version-viewer-modal.component.scss',
    changeDetection: ChangeDetectionStrategy.OnPush,
})
export class PdVersionViewerModalComponent {
    readonly version = input.required<number>();
    readonly xml = input<string | null | undefined>(null);
    readonly loading = input<boolean>(false);

    readonly close = output<void>();
}