import { Component, signal, inject } from "@angular/core";
import { RouterOutlet } from "@angular/router";
import { CommonModule } from "@angular/common";
import { Store } from "@ngrx/store";
import { SidebarComponent } from "./share/components/sidebar/sidebar.component";
import { TopbarComponent } from "./share/components/topbar/topbar.component";
import { selectIsLoggedIn } from './features/audit/auth/store/auth.reducer';
import { RealtimeService } from "./core/realtime/realtime.service";
import { WorkerStatusStore } from "./features/service/worker-status.store";
import { TabHistoryComponent } from "./share/components/tab-history/components/tab-history.component";

@Component({
  selector: 'app-root',
  standalone: true,
  imports: [RouterOutlet, SidebarComponent, TopbarComponent, CommonModule, TabHistoryComponent],
  templateUrl: './app.html',
  styleUrl: './app.scss',
})
export class App {
  private readonly store = inject(Store);
  private readonly workerStatus = inject(WorkerStatusStore);

  protected readonly title = signal('Workflow Suite');
  protected readonly sidebarCollapsed = signal(false);
  protected readonly isLoggedIn = this.store.selectSignal(selectIsLoggedIn);
  // protected readonly isLoggedIn = signal(true);

  onSidebarCollapseChange(collapsed: boolean): void {
    this.sidebarCollapsed.set(collapsed);
  }
}