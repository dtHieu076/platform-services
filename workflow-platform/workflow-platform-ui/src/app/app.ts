import { Component, signal, inject } from "@angular/core";
import { RouterOutlet } from "@angular/router";
import { CommonModule } from "@angular/common";
import { Store } from "@ngrx/store";
import { SidebarComponent } from "./share/components/sidebar/sidebar.component";
import { TopbarComponent } from "./share/components/topbar/topbar.component";
import { selectIsLoggedIn } from './features/audit/auth/store/auth.reducer';

@Component({
    selector: "app-root",
    standalone: true,
    imports: [RouterOutlet, SidebarComponent, TopbarComponent, CommonModule],
    templateUrl: "./app.html",
    styleUrl: "./app.scss"
})
export class App {
    private readonly store = inject(Store);
    protected readonly title = signal("Workflow Suite");
    protected readonly sidebarCollapsed = signal(false);
    protected readonly isLoggedIn = this.store.selectSignal(selectIsLoggedIn);
    // protected readonly isLoggedIn = signal(true);

    onSidebarCollapseChange(collapsed: boolean): void {
        this.sidebarCollapsed.set(collapsed);
    }
}