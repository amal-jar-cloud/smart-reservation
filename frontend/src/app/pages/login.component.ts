import { Component, inject, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { ActivatedRoute, Router, RouterLink } from '@angular/router';
import { AuthService } from '../core/auth.service';
import { errorText } from '../core/errors';

@Component({
  selector: 'app-login',
  imports: [FormsModule, RouterLink],
  template: `
    <section class="card narrow">
      <h2>Log in</h2>
      <label>Email <input type="email" [(ngModel)]="email" /></label>
      <label>Password <input type="password" [(ngModel)]="password" (keyup.enter)="submit()" /></label>
      @if (error()) { <p class="error-text">{{ error() }}</p> }
      <button class="primary" [disabled]="busy()" (click)="submit()">Log in</button>
      <p class="muted">No account? <a routerLink="/register">Sign up</a></p>
    </section>
  `,
})
export class LoginComponent {
  private auth = inject(AuthService);
  private router = inject(Router);
  private route = inject(ActivatedRoute);

  email = '';
  password = '';
  error = signal('');
  busy = signal(false);

  submit(): void {
    this.busy.set(true);
    this.error.set('');
    this.auth.login(this.email, this.password).subscribe({
      next: () => {
        const back = this.route.snapshot.queryParamMap.get('returnUrl');
        this.router.navigateByUrl(back ?? (this.auth.isAdmin() ? '/admin' : '/reservations'));
      },
      error: e => {
        this.busy.set(false);
        this.error.set(errorText(e));
      },
    });
  }
}
