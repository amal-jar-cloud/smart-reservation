import { Component, inject } from '@angular/core';
import { RouterLink, RouterOutlet } from '@angular/router';
import { AuthService } from './core/auth.service';

@Component({
  selector: 'app-root',
  imports: [RouterLink, RouterOutlet],
  template: `
    <header class="top">
      <a routerLink="/" class="brand">Smart Reservation</a>
      <nav>
        <a routerLink="/">Resources</a>
        @if (auth.isLoggedIn()) {
          <a routerLink="/reservations">My reservations</a>
          @if (auth.isAdmin()) { <a routerLink="/admin">Admin</a> }
          <span>{{ auth.user()?.fullName }}</span>
          <button class="ghost" (click)="auth.logout()">Log out</button>
        } @else {
          <a routerLink="/login">Log in</a>
          <a routerLink="/register">Sign up</a>
        }
      </nav>
    </header>
    <main>
      <router-outlet />
    </main>
  `,
})
export class App {
  readonly auth = inject(AuthService);
}
