// features/process-definition/share/ui/pd-page-header/pd-page-header.component.ts
import { ChangeDetectionStrategy, Component, input } from '@angular/core';
import { TranslatePipe } from '@ngx-translate/core';

@Component({
    selector: 'pd-page-header',
    standalone: true,
    imports: [TranslatePipe],
    templateUrl: './pd-page-header.component.html',
    styleUrl: './pd-page-header.component.scss',
    changeDetection: ChangeDetectionStrategy.OnPush,
})
export class PdPageHeaderComponent {
    readonly title = input.required<string>();
    readonly subtitle = input<string | undefined>(undefined);

    /**
     * Nếu true → title/subtitle được coi là key i18n và pipe qua translate.
     */
    readonly translateKeys = input<boolean>(true);
}