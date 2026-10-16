import { Component } from '@angular/core';
import { TranslatePipe } from '@ngx-translate/core';
import { PipelineSettingsComponent } from './pipeline-settings/pipeline-settings.component';

@Component({
  selector: 'app-system-settings',
  standalone: true,
  imports: [TranslatePipe, PipelineSettingsComponent],
  templateUrl: './system-settings.html',
  styleUrl: './system-settings.scss',
})
export class SystemSettings {}
