import { TranslocoModule } from '@jsverse/transloco';
import { Component, OnInit, inject, signal, computed, effect } from '@angular/core'; // Bổ sung import 'effect'
import { CommonModule } from '@angular/common';
import { FormsModule } from '@angular/forms';
import { Store } from '@ngrx/store';
import { AuditLogsActions } from '../store/audit-logs.actions';
import { auditLogsFeature } from '../store/audit-logs.reducer';

@Component({
  selector: 'app-audit-logs',
  standalone: true,
  imports: [CommonModule, FormsModule, TranslocoModule],
  templateUrl: './audit-logs.component.html'
})
export class AuditLogsComponent implements OnInit {
  private store = inject(Store);

  logs$ = this.store.select(auditLogsFeature.selectLogs);
  status$ = this.store.select(auditLogsFeature.selectStatus);
  error$ = this.store.select(auditLogsFeature.selectError);

  // Khai báo các tín hiệu bộ lọc (Signals)
  actorFilter = signal('');
  actionFilter = signal('');
  fromFilter = signal('');
  toFilter = signal('');
  todayDate = signal(this.getTodayDateString());

  private getTodayDateString(): string {
    const today = new Date();
    const yyyy = today.getFullYear();
    const mm = String(today.getMonth() + 1).padStart(2, '0');
    const dd = String(today.getDate()).padStart(2, '0');
    return `${yyyy}-${mm}-${dd}`;
  }

  filteredLogs = computed(() => {
    let list: any[] = [];
    this.logs$.subscribe(l => list = l).unsubscribe();

    const actor = this.actorFilter().toUpperCase().trim();
    const action = this.actionFilter().toUpperCase().trim();

    return list.filter(log => {
      return (!actor || log.actorType.toUpperCase().includes(actor)) &&
        (!action || log.action.toUpperCase().includes(action));
    });
  });

  constructor() {
    effect(() => {
      const filters = {
        actorType: this.actorFilter().trim() || undefined,
        action: this.actionFilter().trim() || undefined,
        from: this.fromFilter() ? new Date(this.fromFilter() + 'T00:00:00').toISOString() : undefined,
        to: this.toFilter() ? new Date(this.toFilter() + 'T23:59:59').toISOString() : undefined
      };

      this.store.dispatch(AuditLogsActions.loadLogs({ filters }));
    });
  }

  ngOnInit(): void {
    // Không cần gọi loadLogs() thủ công ở đây nữa vì effect() phía trên sẽ tự động chạy lần đầu tiên
  }
}