import { Component, effect, inject, signal } from '@angular/core';
import { RouterLink, RouterLinkActive, RouterOutlet } from '@angular/router';
import { AuthService } from './core/auth.service';

@Component({
  selector: 'app-root',
  imports: [RouterLink, RouterLinkActive, RouterOutlet],
  template: `
    <div [class.shell]="auth.isLoggedIn()">
      @if (auth.isLoggedIn()) {
        <aside class="sidebar">
          <a routerLink="/dashboard" class="logo"><span class="logo-mark">&#9632;</span> Smart Reservation</a>

          <nav class="side-nav">
            <a routerLink="/dashboard" routerLinkActive="active">Dashboard</a>
            <a routerLink="/" routerLinkActive="active" [routerLinkActiveOptions]="{ exact: true }">Resources</a>
            <a routerLink="/reservations" routerLinkActive="active">My reservations</a>
            @if (auth.isAdmin()) {
              <a routerLink="/admin" routerLinkActive="active">Admin</a>
            }
          </nav>

          <div class="side-foot">
            <label class="theme-switch">
              Dark mode
              <input type="checkbox" [checked]="dark()" (change)="toggleTheme($event)" />
            </label>
            <div class="who">
              <span class="avatar">{{ initial() }}</span>
              <div>
                <strong>{{ auth.user()?.fullName }}</strong>
                <span>{{ auth.isAdmin() ? 'Administrator' : 'Member' }}</span>
              </div>
            </div>
            <button class="ghost" (click)="auth.logout()">Log out</button>
          </div>
        </aside>
      } @else {
        <header class="top">
          <a routerLink="/" class="brand">Smart Reservation</a>
          <nav>
            <a routerLink="/">Resources</a>
            <a routerLink="/login">Log in</a>
            <a routerLink="/register">Sign up</a>
          </nav>
        </header>
      }

      <main [class.content]="auth.isLoggedIn()">
        <router-outlet />
      </main>
    </div>
  `,
})
export class App {
  readonly auth = inject(AuthService);
  readonly dark = signal(localStorage.getItem('srms.theme') === 'dark');

  constructor() {
    effect(() => {
      const mode = this.dark() ? 'dark' : 'light';
      document.documentElement.setAttribute('data-theme', mode);
      localStorage.setItem('srms.theme', mode);
    });
  }

  toggleTheme(event: Event): void {
    this.dark.set((event.target as HTMLInputElement).checked);
  }

  initial(): string {
    return (this.auth.user()?.fullName ?? '?').charAt(0).toUpperCase();
  }
}