// features/process-definition/share/ui/pd-back-link/pd-back-link.component.ts
import { ChangeDetectionStrategy, Component, input } from '@angular/core';
import { RouterLink } from '@angular/router';
import { TranslatePipe } from '@ngx-translate/core';

@Component({
    selector: 'pd-back-link',
    standalone: true,
    imports: [RouterLink, TranslatePipe],
    templateUrl: './pd-back-link.component.html',
    styleUrl: './pd-back-link.component.scss',
    changeDetection: ChangeDetectionStrategy.OnPush,
})
export class PdBackLinkComponent {
    /**
     * Đích của routerLink. Có thể là string ('/process-definitions')
     * hoặc mảng ['/process-definitions', 'sub-path'].
     */
    readonly to = input.required<string | readonly (string | number)[]>();

    /** Key i18n cho label. Mặc định "processDefinition.detail.backToList". */
    readonly labelKey = input<string>('processDefinition.detail.backToList');
}