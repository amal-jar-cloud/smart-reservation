import { Component, inject, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { Router, RouterLink } from '@angular/router';
import { AuthService } from '../core/auth.service';
import { errorText } from '../core/errors';

@Component({
  selector: 'app-register',
  imports: [FormsModule, RouterLink],
  template: `
    <section class="card narrow">
      <h2>Create an account</h2>
      <label>Full name <input [(ngModel)]="fullName" /></label>
      <label>Email <input type="email" [(ngModel)]="email" /></label>
      <label>I am a
        <select [(ngModel)]="category">
          <option value="STUDENT">Student</option>
          <option value="STAFF">Staff (teacher or researcher)</option>
          <option value="ADMINISTRATION">Administration</option>
        </select>
      </label>
      <label>Password (8 characters or more) <input type="password" [(ngModel)]="password" /></label>
      <label>Confirm password <input type="password" [(ngModel)]="confirm" /></label>
      @if (error()) { <p class="error-text">{{ error() }}</p> }
      <button class="primary" [disabled]="busy()" (click)="submit()">Sign up</button>
      <p class="muted">Already registered? <a routerLink="/login">Log in</a></p>
    </section>
  `,
})
export class RegisterComponent {
  private auth = inject(AuthService);
  private router = inject(Router);

  fullName = '';
  email = '';
  category = 'STUDENT';
  password = '';
  confirm = '';
  error = signal('');
  busy = signal(false);

  submit(): void {
    if (!this.fullName.trim()) return this.error.set('Please enter your name.');
    if (!this.email.includes('@')) return this.error.set('Please enter a valid email.');
    if (this.password.length < 8) return this.error.set('Password must be at least 8 characters.');
    if (this.password !== this.confirm) return this.error.set('Passwords do not match.');

    this.busy.set(true);
    this.error.set('');
    this.auth.register(this.fullName.trim(), this.email.trim(), this.password, this.category).subscribe({
      next: () => this.router.navigateByUrl('/reservations'),
      error: e => {
        this.busy.set(false);
        this.error.set(errorText(e));
      },
    });
  }
}