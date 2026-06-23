import { TranslocoModule } from '@jsverse/transloco';
import { Component, OnInit, inject, signal, computed } from '@angular/core';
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

  // Filters State Signals
  actorFilter = signal('');
  actionFilter = signal('');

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

  ngOnInit(): void {
    this.store.dispatch(AuditLogsActions.loadLogs());
  }
}

