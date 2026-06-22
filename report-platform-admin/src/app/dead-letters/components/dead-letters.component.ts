import { TranslocoModule } from '@jsverse/transloco';
import { Component, OnInit, inject, signal } from '@angular/core';
import { CommonModule } from '@angular/common';
import { FormsModule } from '@angular/forms';
import { Store } from '@ngrx/store';
import { DeadLettersActions } from '../store/dead-letters.actions';
import { deadLettersFeature } from '../store/dead-letters.reducer';

@Component({
  selector: 'app-dead-letters',
  standalone: true,
  imports: [CommonModule, FormsModule, TranslocoModule],
  templateUrl: './dead-letters.component.html'
})
export class DeadLettersComponent implements OnInit {
  private store = inject(Store);

  records$ = this.store.select(deadLettersFeature.selectRecords);
  status$ = this.store.select(deadLettersFeature.selectStatus);
  error$ = this.store.select(deadLettersFeature.selectError);

  // Modal State Signals
  isDiscardModalOpen = signal(false);
  discardRecordId = '';
  discardReason = '';

  ngOnInit(): void {
    this.store.dispatch(DeadLettersActions.loadRecords());
  }

  onRetry(id: string): void {
    this.store.dispatch(DeadLettersActions.retryRecord({ id }));
  }

  openDiscard(id: string): void {
    this.discardRecordId = id;
    this.discardReason = '';
    this.isDiscardModalOpen.set(true);
  }

  closeDiscard(): void {
    this.isDiscardModalOpen.set(false);
  }

  submitDiscard(): void {
    if (this.discardRecordId && this.discardReason.trim()) {
      this.store.dispatch(DeadLettersActions.discardRecord({
        id: this.discardRecordId,
        reason: this.discardReason.trim()
      }));
      this.closeDiscard();
    }
  }
}

