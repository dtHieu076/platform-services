import { Component, inject } from '@angular/core';
import { CommonModule } from '@angular/common';
import { FormsModule } from '@angular/forms';
import { Store } from '@ngrx/store';
import { AuthActions } from '../store/auth.actions';
import { authFeature } from '../store/auth.reducer';

@Component({
  selector: 'app-auth',
  standalone: true,
  imports: [CommonModule, FormsModule],
  templateUrl: './auth.component.html'
})
export class AuthComponent {
  private store = inject(Store);
  
  username = '';
  password = '';
  
  status$ = this.store.select(authFeature.selectStatus);
  error$ = this.store.select(authFeature.selectError);

  onSubmit(): void {
    if (this.username.trim() && this.password.trim()) {
      this.store.dispatch(AuthActions.login({ username: this.username, password: this.password }));
    }
  }
}
